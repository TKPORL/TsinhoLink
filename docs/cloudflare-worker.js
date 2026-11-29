/**
 * YunX 匿名使用统计 Worker v2（Cloudflare Workers + KV，免费额度）
 *
 * 端点：
 *   POST /ping                        body: {"id":"<随机UUID>"}   App 心跳（装机数/启动次数）
 *   GET  /dashboard?key=<ADMIN_KEY>   可视化数据面板（浏览器打开这个）
 *   GET  /stats?key=<ADMIN_KEY>       JSON 原始数据（程序用）
 *   GET  /reset?key=<ADMIN_KEY>       清零所有计数（重新开始统计）
 *   GET  /pwd?site=<host>             取共享解析密码（当天有效；无则 {pwd:null}）
 *   POST /pwd  body:{"site":"<host>","pwd":"<密码>"}  提交密码（他人验证通过后写入）
 *   GET  /pwd/purge?key=<ADMIN_KEY>   清掉所有共享密码（密码被人乱填污染时用）
 *
 * 部署：Cloudflare Dashboard → Workers → yunx-stats → 编辑代码 → 全选替换本文件 → 保存部署。
 * 隐私：只收本地随机 UUID，不收任何设备信息。
 */

const ADMIN_KEY = "请改成你自己的密码"; // ★ 与你已部署版本保持一致

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const KV = env.STATS;
    if (!KV) return json({ error: "未绑定 KV 命名空间 STATS" }, 500);

    // ---- 心跳 ----
    if (url.pathname === "/ping" && request.method === "POST") {
      let id = "";
      try { id = (await request.json()).id || ""; } catch (e) { /* 空 body */ }
      if (!/^[a-f0-9-]{10,64}$/i.test(id)) return json({ error: "bad id" }, 400);

      const total = parseInt((await KV.get("stats:total")) || "0") + 1;
      const today = new Date().toISOString().slice(0, 10);
      const daily = parseInt((await KV.get("stats:d:" + today)) || "0") + 1;

      let devices = parseInt((await KV.get("stats:devices")) || "0");
      const known = await KV.get("dev:" + id);
      if (!known) { devices += 1; }

      await Promise.all([
        KV.put("stats:total", String(total)),
        KV.put("stats:d:" + today, String(daily), { expirationTtl: 86400 * 400 }),
        KV.put("stats:devices", String(devices)),
        KV.put("dev:" + id, "1", { expirationTtl: 86400 * 400 }),
      ]);
      return json({ ok: true });
    }

    // ---- 共享解析密码：取 ----
    // 密码按「站点 + 北京时间日期」存，天然日更失效（站点密码每天 0 点换）。
    if (url.pathname === "/pwd" && request.method === "GET") {
      const site = (url.searchParams.get("site") || "").toLowerCase();
      // 不带 site、带正确 key → 一次看全部通道今天的密码（省得开两条链接）
      if (!site) {
        if (url.searchParams.get("key") !== ADMIN_KEY) return json({ error: "missing site" }, 400);
        return json({ date: bjDate(), items: await todayPasswords(KV) });
      }
      if (!SITE_RE.test(site)) return json({ error: "bad site" }, 400);
      const pwd = await KV.get(pwdKey(site));
      return json({ site, pwd: pwd || null, date: bjDate() });
    }

    // ---- 共享解析密码：提交（App 端已验证接口返回成功才会提交，脏数据概率很低）----
    if (url.pathname === "/pwd" && request.method === "POST") {
      let body = {};
      try { body = await request.json(); } catch (e) { /* 空 body */ }
      const site = String(body.site || "").toLowerCase();
      const pwd = String(body.pwd || "").trim();
      if (!SITE_RE.test(site)) return json({ error: "bad site" }, 400);
      if (!PWD_RE.test(pwd)) return json({ error: "bad pwd" }, 400);
      const key = pwdKey(site);
      const old = await KV.get(key);
      // 同一天内已有不同密码：以最近一次成功验证的为准（密码被站点临时改过时跟最新）
      await KV.put(key, pwd, { expirationTtl: 86400 * 2 });
      return json({ ok: true, changed: old !== pwd, date: bjDate() });
    }

    // ---- 共享解析密码：清空（管理用）----
    if (url.pathname === "/pwd/purge" && request.method === "GET") {
      if (url.searchParams.get("key") !== ADMIN_KEY) return json({ error: "forbidden" }, 403);
      let deleted = 0, done = false, cursor = undefined;
      while (!done) {
        const page = await KV.list({ prefix: "pwd:", cursor });
        await Promise.all(page.keys.map(k => KV.delete(k.name)));
        deleted += page.keys.length;
        done = page.list_complete;
        cursor = page.cursor;
      }
      return json({ ok: true, deleted });
    }

    // ---- 可视化面板 ----
    if (url.pathname === "/dashboard" && request.method === "GET") {
      if (url.searchParams.get("key") !== ADMIN_KEY) return html(forbiddenPage(), 403);
      const today = new Date().toISOString().slice(0, 10);
      const [total, devices, daily, pwds] = await Promise.all([
        KV.get("stats:total"), KV.get("stats:devices"), KV.get("stats:d:" + today),
        todayPasswords(KV),
      ]);
      return html(dashboardPage(
        parseInt(devices || "0"), parseInt(daily || "0"), parseInt(total || "0"), pwds
      ));
    }

    // ---- JSON 数据 ----
    if (url.pathname === "/stats" && request.method === "GET") {
      if (url.searchParams.get("key") !== ADMIN_KEY) return json({ error: "forbidden" }, 403);
      const today = new Date().toISOString().slice(0, 10);
      const [total, devices, daily] = await Promise.all([
        KV.get("stats:total"), KV.get("stats:devices"), KV.get("stats:d:" + today),
      ]);
      return json({ 装机数: parseInt(devices || "0"), 今日启动: parseInt(daily || "0"), 总启动: parseInt(total || "0") });
    }

    // ---- 清零 ----
    if (url.pathname === "/reset" && request.method === "GET") {
      if (url.searchParams.get("key") !== ADMIN_KEY) return json({ error: "forbidden" }, 403);
      // 删掉所有计数与设备键（KV list 按前缀）
      for (const prefix of ["stats:", "dev:"]) {
        let done = false, cursor = undefined;
        while (!done) {
          const page = await KV.list({ prefix, cursor });
          await Promise.all(page.keys.map(k => KV.delete(k.name)));
          done = page.list_complete;
          cursor = page.cursor;
        }
      }
      return json({ ok: true, message: "已清零" });
    }

    return json({ error: "not found" }, 404);
  },
};

function json(obj, status = 200) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8" },
  });
}

/* ---------------- 共享解析密码：键与校验 ---------------- */

/** 站点标识：只允许域名形态（jx.xdown8.top / mf.dg22.top …） */
const SITE_RE = /^[a-z0-9][a-z0-9.-]{2,60}$/;

/** 密码：站点密码一般是 4 个汉字或短串，限 1-32 字符、拒空白与控制字符 */
const PWD_RE = /^[^\s\u0000-\u001f]{1,32}$/u;

/** 北京时间日期（YYYY-MM-DD）：站点密码按北京 0 点更换 */
function bjDate() {
  return new Date(Date.now() + 8 * 3600 * 1000).toISOString().slice(0, 10);
}

/**
 * 取出「今天」所有站点的共享密码（面板与 /pwd?key= 共用）。
 * ★ 键格式是 `pwd:<站点>:<北京日期>`（日期在**尾部**，见 pwdKey），所以不能按日期做前缀查，
 *   只能按 `pwd:` 前缀列全部再按结尾日期过滤（KV 的 list 只支持前缀，不支持后缀）。
 */
async function todayPasswords(KV) {
  const suffix = ":" + bjDate();
  const items = [];
  let cursor = undefined;
  let done = false;
  while (!done) {
    const page = await KV.list({ prefix: "pwd:", cursor });
    for (const k of page.keys) {
      if (!k.name.endsWith(suffix)) continue;
      const site = k.name.slice("pwd:".length, k.name.length - suffix.length);
      if (!site) continue;
      const pwd = await KV.get(k.name);
      if (pwd) items.push({ site, pwd });
    }
    done = page.list_complete;
    cursor = page.cursor;
  }
  return items.sort((a, b) => a.site.localeCompare(b.site));
}

/** KV 键：pwd:<站点>:<北京日期> —— 跨天后旧键自然读不到，TTL 兜底清理 */
function pwdKey(site) {
  return "pwd:" + site + ":" + bjDate();
}

function html(body, status = 200) {
  return new Response(body, {
    status,
    headers: { "Content-Type": "text/html; charset=utf-8" },
  });
}

function forbiddenPage() {
  return `<!DOCTYPE html><html lang="zh"><head><meta charset="utf-8"><title>拒绝访问</title></head>
<body style="display:flex;align-items:center;justify-content:center;height:100vh;margin:0;background:#111;color:#eee;font-family:system-ui">
<div style="text-align:center"><div style="font-size:48px">🔒</div><p>密钥不对，检查 ?key= 参数</p></div></body></html>`;
}

/** HTML 转义：密码是用户提交的内容，直接拼进页面会有注入风险 */
function escapeHtml(v) {
  return String(v).replace(/[&<>"']/g, (c) => (
    { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]
  ));
}

function dashboardPage(devices, daily, total, pwds = []) {
  const now = new Date().toLocaleString("zh-CN", { timeZone: "Asia/Shanghai" });
  const card = (label, value, emoji, accent) => `
    <div style="flex:1;min-width:180px;background:#1b1b22;border-radius:16px;padding:28px 24px;text-align:center;border:1px solid #2c2c36">
      <div style="font-size:34px">${emoji}</div>
      <div style="font-size:52px;font-weight:700;color:${accent};line-height:1.2">${value.toLocaleString()}</div>
      <div style="color:#9a9aa8;margin-top:6px;font-size:15px">${label}</div>
    </div>`;
  return `<!DOCTYPE html><html lang="zh"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>YunX 使用统计</title></head>
<body style="margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;background:#121218;font-family:system-ui,'Microsoft YaHei',sans-serif">
<div style="width:min(760px,92vw);padding:36px 0">
  <h1 style="color:#eef;text-align:center;font-weight:600;font-size:24px;margin:0 0 6px">📡 YunX 使用统计</h1>
  <p style="color:#777;text-align:center;font-size:13px;margin:0 0 28px">更新于 ${now}（北京时间）</p>
  <div style="display:flex;gap:18px;flex-wrap:wrap">
    ${card("装机数（去重设备）", devices, "📱", "#7c9cff")}
    ${card("今日启动", daily, "⚡", "#4fd08c")}
    ${card("累计启动", total, "🚀", "#ffb454")}
  </div>
  <h2 style="color:#ccd;font-size:16px;font-weight:600;margin:30px 0 10px">🔑 共享解析密码（今天）</h2>
  <div style="background:#1b1b22;border-radius:16px;border:1px solid #2c2c36;overflow:hidden">
    ${pwds.length
      ? pwds.map((p) => `
      <div style="display:flex;justify-content:space-between;align-items:center;padding:14px 18px;border-bottom:1px solid #262630">
        <span style="color:#9a9aa8;font-size:13px">${escapeHtml(p.site)}</span>
        <span style="font-size:22px;font-weight:700;color:#7c9cff;letter-spacing:2px">${escapeHtml(p.pwd)}</span>
      </div>`).join("")
      : `<p style="color:#666;text-align:center;padding:22px;font-size:14px">今天还没有人提交密码</p>`}
  </div>
  <p style="color:#555;text-align:center;font-size:12px;margin-top:10px">
    用户填对一次就会自动进这里；过期后会在下次解析时被新密码覆盖
  </p>
  <p style="color:#555;text-align:center;font-size:12px;margin-top:26px">
    数据来自 App 匿名心跳 · 本页链接含密钥，请勿外传
  </p>
</div></body></html>`;
}
