/*
 * YunX (云析) - A network drive share-link parser and high-speed downloader for Android.
 * Copyright (C) 2026 CYQawa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.tsinho.link.data.publicparse

import android.content.Context
import android.util.Log
import com.tsinho.link.data.announcement.AnnouncementApi
import com.tsinho.link.data.network.HttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 公益站解析密码的「互助共享」仓库。
 *
 * 背景：这类站点的解析密码每天 0 点更换，官方给的获取方式（看直播/短剧里的台词）没法程序化取得。
 * 于是改成**用户互助**：
 * - 谁手里有当天正确的密码、并且用它解析成功了 → 自动提交到云端（一条，不重复提交）；
 * - 其他人解析时先自动取云端密码，能拿到就直接用，**全程无感**；
 * - 密码错了（站点返回 20016）→ 引导用户去站点取一次，填进来验证通过后即入库，全网当天受益。
 *
 * 云端用与匿名统计同一个 Cloudflare Worker（`announcement.json` 的 `statsUrl`，加 `/pwd` 端点）：
 * 不新增服务、不新增域名。地址为空时自动退化为「仅本机缓存」。
 *
 * 隐私：只上传「站点域名 + 密码串 + 日期」，不带任何设备/用户标识。
 */
object SharedPasswordStore {

    private const val TAG = "YunX-SharedPwd"
    private const val PREFS = "yunx_public_parse"

    /** 云端地址：复用匿名统计那个 Worker（同一个域名，加 /pwd 端点） */
    private fun cloudBase(): String? =
        AnnouncementApi.featureFlags.value.statsUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotBlank() }

    /**
     * 取云端地址；拿不到就**主动补拉一次公告**再试。
     *
     * 为什么必须这样：云端地址是 announcement.json 下发的，而公告只在启动检查 / 用户点公告页时拉。
     * 启动那次网络失败（或用户没走启动检查）时 featureFlags 里就是空的 —— 此时若直接放弃，
     * 用户填的密码会**静默不上传**，别人永远拿不到，正是"共享看起来没生效"的根源。
     */
    private suspend fun cloudBaseOrFetch(): String? {
        cloudBase()?.let { return it }
        runCatching { AnnouncementApi.fetchPage(page = 1, pageSize = 1) }
            .onFailure { Log.w(TAG, "补拉公告失败：${it.javaClass.simpleName}: ${it.message}") }
        return cloudBase()
    }

    /** 北京时间日期：站点密码按北京 0 点更换，跨天必须视为"没有密码" */
    private fun today(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
        return fmt.format(Date())
    }

    private fun localKey(site: String) = "pwd_${site}_${today()}"

    /** 本机缓存的当天密码（当天用过/填过的才会命中） */
    fun localGet(context: Context, site: String): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(localKey(site), null)
            ?.takeIf { it.isNotBlank() }

    /**
     * 作废某站点当天缓存（本机 + 云端）。
     * 触发点：站点回了「解析密码不正确」——说明存着的那个已经过期（通道1 每天 0 点重置 /
     * 通道2 每 60 分钟更新）。不作废的话，下一次解析还会自动带上过期密码，用户永远进不到手填那一步。
     */
    fun invalidate(context: Context, site: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(localKey(site)).apply()
        // 云端不动：Worker 只有整体清空接口，且别人的有效密码不该被顺手删掉，
        // 下一个拿到新密码的用户会自然覆盖同一个键
        Log.i(TAG, "本机密码已作废：$site")
    }

    private fun localPut(context: Context, site: String, pwd: String) {
        // 只保留当天的：跨天后旧键自然不会再被读到，顺手清掉更早的键
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prefix = "pwd_${site}_"
        val todayKey = localKey(site)
        prefs.edit().apply {
            prefs.all.keys.filter { it.startsWith(prefix) && it != todayKey }.forEach { remove(it) }
            putString(todayKey, pwd)
        }.apply()
    }

    /**
     * 取当天可用的密码：本地优先（最快），没有再问云端并回写本地。
     * 云端失败一律返回 null（不在这一步打扰用户，交给解析流程报 20016 再引导）。
     */
    suspend fun resolve(context: Context, site: String): String? {
        localGet(context, site)?.let { return it }
        val base = cloudBaseOrFetch() ?: return null
        val remote = fetchRemote(base, site)
        if (remote != null) localPut(context, site, remote)
        return remote
    }

    /**
     * 提交密码（用户填的、且已经用它解析成功过才会被调用）。
     * 先写本地立刻可用，再异步推云端；云端失败只记日志，不影响本次解析。
     */
    suspend fun contribute(context: Context, site: String, pwd: String) {
        localPut(context, site, pwd)
        val base = cloudBaseOrFetch() ?: return
        val ok = pushRemote(base, site, pwd)
        Log.i(TAG, "密码共享($site)：云端${if (ok) "已写入" else "写入失败"}")
    }

    /** GET /pwd?site=<host> → { pwd: "..." | null } */
    private suspend fun fetchRemote(base: String, site: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$base/pwd?site=$site")
                    .header("Accept", "application/json")
                    .header("User-Agent", "TsinhoLink")
                    .get()
                    .build()
                HttpClients.apiClient().newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful || text.isBlank()) return@use null
                    JSONObject(text).let { if (it.isNull("pwd")) null else it.optString("pwd").takeIf(String::isNotBlank) }
                }
            }.onFailure { Log.w(TAG, "取云端密码失败($site)：${it.javaClass.simpleName}: ${it.message}") }
                .getOrNull()
        }

    /** POST /pwd  body:{site,pwd} */
    private suspend fun pushRemote(base: String, site: String, pwd: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().put("site", site).put("pwd", pwd).toString()
                val req = Request.Builder()
                    .url("$base/pwd")
                    .header("User-Agent", "TsinhoLink")
                    .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                HttpClients.apiClient().newCall(req).execute().use { it.isSuccessful }
            }.onFailure { Log.w(TAG, "提交云端密码失败($site)：${it.javaClass.simpleName}: ${it.message}") }
                .getOrDefault(false)
        }
}
