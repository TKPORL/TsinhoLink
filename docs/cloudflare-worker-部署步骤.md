# Cloudflare 统计 Worker 部署步骤（约 10 分钟）

> 目的：给 YunX 加匿名使用统计（装机数 / 启动次数）。免费额度足够，不需要服务器。
> 代码文件：同目录 `cloudflare-worker.js`

## 一、注册
1. 打开 https://dash.cloudflare.com/sign-up 注册（邮箱 + 密码即可，不用绑卡）

## 二、创建 Worker
1. 登录后左侧菜单 → **Workers 和 Pages** → **创建** → 选 **"开始使用 Hello World"** 模板
2. 名字填 `yunx-stats` → 部署 → 部署成功后点 **编辑代码**
3. 删除编辑器里的全部默认代码 → 把 `cloudflare-worker.js` 的内容**整份粘贴**进去
4. 把代码顶部 `const ADMIN_KEY = "请改成你自己的密码"` 改成你自己的密码（查数据要用）
5. 点右上 **保存并部署**

## 三、绑定 KV 存储（存计数数据）
1. 左侧菜单 → **存储和数据库** → **KV** → **创建命名空间**，名字填 `yunx-stats`
2. 回到 Workers → 点你的 `yunx-stats` → **设置** → **绑定** → 添加 → 选 **KV 命名空间**
3. 变量名称填 `STATS`（必须一模一样，大写），KV 命名空间选 `yunx-stats` → 保存

## 四、验证
浏览器打开（换成你的地址）：
```
https://yunx-stats.你的子域.workers.dev/ping
```
显示 `{"error":"bad id"}` 或 `{"error":"not found"}` 都算通了（说明 Worker 活着）。

## 五、把地址发给 AI
把你的完整地址（`https://yunx-stats.xxx.workers.dev`）和 ADMIN_KEY 发我，
我把它接进 App（走 announcement.json 远程下发，v17 生效）+ 给你做一条查询命令。

## 以后怎么查数据
浏览器打开：
```
https://yunx-stats.你的子域.workers.dev/stats?key=你的ADMIN_KEY
```
返回：装机数 / 今日启动 / 总启动。
