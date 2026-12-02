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

package com.tsinho.link.data.announcement

import android.util.Log
import com.tsinho.link.data.network.HttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * 应用内公告客户端（远程公告系统 v1.0.0）。
 *
 * 只用到两个**公开**接口（管理端 `/api/v1/admin/` 系列接口需要 ADMIN_TOKEN，客户端一律不碰）：
 * - `GET /api/v1/announcements?page=&pageSize=`：列表，**不含正文**；
 * - `GET /api/v1/announcements/{id}`：详情，含正文，且会让 `viewCount` +1（属于预期行为）。
 *
 * 三条硬约定（接口文档 §1.1 / §4 / §6）：
 * 1. 成功与否看响应体的 `success` 字段，**不要只看 HTTP 状态码**（业务失败与 HTTP 错误码是分离的）；
 * 2. 列表接口有副作用：每次成功调用都计入服务端当日「客户端启动数」，所以**不要轮询** ——
 *    只在启动检查与用户手动刷新/翻页时调用；
 * 3. 详情会让浏览量 +1，因此详情结果在 ViewModel 里按 id 缓存，避免重组 / 返回时重复请求。
 *
 * `content` 支持 Markdown / HTML（渲染交给 mikepenz 的 GFM 渲染器，与 README 预览同一套，
 * 不注入 WebView ⇒ 不存在脚本执行面）。
 */
object AnnouncementApi {

    /**
     * 公告服务地址。当前改为 **Apifox Mock 接口**（免费、无自建服务器）：
     *   BASE_URL = "https://tsinho.apifox.cn/mock/<项目ID>"
     * 接口路径沿用 `request()` 里拼的 `/api/v1/announcements…`，所以 Apifox 里按同样路径建接口即可。
     *
     * ★ 留空 = 关闭公告功能：`request()` 会直接返回失败，不发任何网络请求，也不打错误日志。
     *   填上地址即恢复，界面（公告列表 / 未读角标 / 启动弹窗）不用改。
     *
     * ★ 用 HTTPS 就不需要 network_security_config 里的明文例外；若换成 http 服务，
     *   记得那边单独加一条 <domain-config>（见该文件注释）。
     */
    const val BASE_URL = ""

    /**
     * 静态 JSON 公告源（推荐：Gitee 公开仓库的 raw 地址，国内直连、地址稳定、零成本）。
     *
     * 格式：`{ "list": [ { 公告对象... } ] }`，字段与接口模式完全一致（列表里可带 content 正文）。
     * 示例：`https://gitee.com/你的用户名/tsinholink-announcement/raw/master/announcement.json`
     *
     * ★ 非空时优先走静态文件；留空则回退到 [BASE_URL] 接口模式；两者都空 = 公告功能关闭。
     */
    const val JSON_URL = "https://gitee.com/Tihox/tsinho-link/raw/master/announcement.json"

    /**
     * 列表分页大小 = 接口上限 100。
     * 启动时一次取满，于是「未读角标」「启动弹窗候选」的口径就是**全部公告**，而不是前 20 条；
     * 只有公告总数超过 100 条时列表页才需要「加载更多」翻第二页（仍用同一个 pageSize，分页口径一致）。
     */
    const val PAGE_SIZE = 100

    /**
     * 强制更新配置（2026-10-22 新增）：静态 JSON 的**顶层可选字段**，与 `list` 平级：
     * ```
     * {
     *   "forceUpdate": true,            // 总开关：false / 缺省 = 不拦截
     *   "minVersionCode": 15,           // 强制线：versionCode 低于它就被拦
     *   "updateUrl": "https://…apk",    // 「立刻更新」跳的下载地址
     *   "updateMsg": "旧版本已停止服务", // 弹窗提示语（可省）
     *   "list": [ ... ]
     * }
     * ```
     * 每次拉到公告就刷新 [forceUpdateConfig]；拉取失败保留旧值（弱网时上次配置仍生效）。
     */
    data class ForceUpdateConfig(
        val minVersionCode: Long,
        val updateUrl: String,
        val message: String?,
        /**
         * 多下载源（顶层 `updateUrls`，按优先级排列，已把 [updateUrl] 去重合并进来）。
         * 为什么需要：Gitee 的 raw 大文件对部分网络不可达，用户只能开代理下载；
         * 给两条源（Gitee + GitHub Release）由 App 现场探测挑一条能通的。
         */
        val updateUrls: List<String> = emptyList()
    )

    /** 当前生效的强制更新配置；null = 未配置 / 开关关闭 / 还没拉到过公告 */
    val forceUpdateConfig = MutableStateFlow<ForceUpdateConfig?>(null)

    /**
     * 远程功能开关（2026-10-24 新增）：静态 JSON 顶层 `disabledPlatforms`（字符串数组，元素为
     * 平台枚举名如 "UC"/"QUARK"）+ `disabledMessage`（可选提示语）。
     * 命中的平台解析入口直接报维护提示——某平台接口失效时可远程停用，不用发版。
     */
    data class FeatureFlags(
        val disabledPlatforms: List<String>,
        val message: String?,
        /** 匿名使用统计心跳地址（2026-10-24 新增，远程下发；空 = 关闭统计） */
        val statsUrl: String? = null
    )

    val featureFlags = MutableStateFlow(FeatureFlags(disabledPlatforms = emptyList(), message = null))

    /**
     * 匿名使用统计：UUID 提供者（由 YunXApp 注入——本地随机生成持久化的装机标识，
     * 不收任何设备信息）+ 本进程已发标记（每次冷启动最多一跳）。
     * statsUrl 为空 / 拉取失败 / 已发过 → 不发。
     */
    @Volatile
    var deviceIdProvider: (() -> String)? = null

    @Volatile
    private var pingedThisProcess = false

    /** 公告相关日志统一走这个标签，失败原因一律 E 级打印，方便直接看 logcat 定位 */
    private const val TAG = "YunX-Announce"

    /** 发布者（服务端 `publisher` 对象） */
    data class Publisher(val name: String, val avatarUrl: String?)

    /**
     * 公告对象（公开字段，见接口文档 §2.4）。
     * [content] 只有详情接口返回；[coverImage] / [images] / [publisher.avatarUrl] 都是**完整直链**，可直接加载。
     */
    data class Announcement(
        val id: String,
        val title: String,
        val summary: String,
        val content: String?,
        val coverImage: String?,
        val images: List<String>,
        val publishAt: String?,
        val author: String,
        val viewCount: Long,
        val publisher: Publisher,
        val isPinned: Boolean,
        val pinnedAt: String?,
        val pinExpireAt: String?,
        val sortOrder: Int,
        val createdAt: String,
        val updatedAt: String,
    ) {
        /** 生效时间（毫秒）：`publishAt` 为空表示「立即发布」，退回 createdAt；两者都解析不出来才是 0 */
        val effectiveMillis: Long get() = parseIsoMillis(publishAt) ?: parseIsoMillis(createdAt) ?: 0L
    }

    /** 分页结果（接口文档 §1.3）：`hasMore` 等价于 `page * pageSize < total` */
    data class Page(
        val total: Int,
        val page: Int,
        val pageSize: Int,
        val totalPages: Int,
        val hasMore: Boolean,
        val list: List<Announcement>,
    )

    /** 请求结果：失败带上可直接展示的原因（服务端 `message` / HTTP 码 / 异常信息） */
    sealed interface Result<out T> {
        data class Success<T>(val data: T) : Result<T>
        data class Failure(val message: String) : Result<Nothing>
    }

    /** 获取公告列表；[page] 从 1 开始。配置了 [JSON_URL] 时改读静态文件并按页切片 */
    suspend fun fetchPage(page: Int = 1, pageSize: Int = PAGE_SIZE): Result<Page> {
        if (JSON_URL.isNotBlank()) {
            return when (val r = fetchStaticList()) {
                is Result.Failure -> r
                is Result.Success -> {
                    val all = r.data
                    val from = (page - 1) * pageSize
                    val slice = if (from >= all.size) emptyList() else all.drop(from).take(pageSize)
                    Result.Success(
                        Page(
                            total = all.size,
                            page = page,
                            pageSize = pageSize,
                            totalPages = if (all.isEmpty()) 0 else (all.size + pageSize - 1) / pageSize,
                            hasMore = from + slice.size < all.size,
                            list = slice
                        )
                    )
                }
            }
        }
        return request("/api/v1/announcements?page=$page&pageSize=$pageSize") { data ->
            Page(
                total = data.optInt("total"),
                page = data.optInt("page", page),
                pageSize = data.optInt("pageSize", pageSize),
                totalPages = data.optInt("totalPages"),
                hasMore = data.optBoolean("hasMore"),
                list = data.optJSONArray("list")?.let { parseAnnouncementArray(it) } ?: emptyList()
            )
        }
    }

    /**
     * 获取公告详情（含正文）。
     * 静态文件模式：直接在列表里按 id 找（列表项本身带 content）；
     * 接口模式：公告不存在 / 草稿 / 已下架 / 定时未到统一是 `404` + `code 40401`。
     */
    suspend fun fetchDetail(id: String): Result<Announcement> {
        if (JSON_URL.isNotBlank()) {
            return when (val r = fetchStaticList()) {
                is Result.Failure -> r
                is Result.Success -> r.data.firstOrNull { it.id == id }
                    ?.let { Result.Success(it) }
                    ?: Result.Failure("公告不存在")
            }
        }
        return request("/api/v1/announcements/${encodeId(id)}") { data -> parseAnnouncement(data) }
    }

    /** 拉取并解析静态 JSON 公告文件（[JSON_URL]），失败一律返回 [Result.Failure] */
    private suspend fun fetchStaticList(): Result<List<Announcement>> =
        withContext(Dispatchers.IO) {
            val body = try {
                val call = Request.Builder()
                    .url(JSON_URL)
                    .header("Accept", "application/json")
                    .header("User-Agent", "TsinhoLink")
                    .get()
                    .build()
                HttpClients.apiClient().newCall(call).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (text.isBlank()) {
                        Log.e(TAG, "公告 JSON 为空（HTTP ${resp.code}，$JSON_URL）")
                        return@withContext Result.Failure("响应为空（HTTP ${resp.code}）")
                    }
                    text
                }
            } catch (e: Exception) {
                Log.e(TAG, "公告 JSON 请求异常（$JSON_URL）：${e.javaClass.simpleName}: ${e.message}", e)
                return@withContext Result.Failure("${e.javaClass.simpleName}: ${e.message ?: "网络异常"}")
            }
            val json = try {
                JSONObject(body)
            } catch (e: Exception) {
                Log.e(TAG, "公告 JSON 不是合法对象（前 200 字=${body.take(200)}）", e)
                return@withContext Result.Failure("JSON 格式异常")
            }
            val arr = json.optJSONArray("list") ?: JSONArray()
            // 强制更新配置：顶层可选字段；开关关着/字段缺失 → 置 null（不拦截），
            // 解析失败不打断公告主流程（强制更新配置拉不到就维持现状）
            forceUpdateConfig.value = if (json.optBoolean("forceUpdate")) {
                run {
                    val primary = json.optString("updateUrl").trim()
                    val extra = json.optJSONArray("updateUrls")
                        ?.let { parseStringArray(it) }
                        .orEmpty()
                    ForceUpdateConfig(
                        minVersionCode = json.optLong("minVersionCode"),
                        updateUrl = primary,
                        message = json.optString("updateMsg").takeIf { it.isNotBlank() },
                        // 主链接排最前，其余按 JSON 顺序；去重后交给弹窗逐条探测
                        updateUrls = (listOf(primary) + extra)
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinct()
                    )
                }
            } else {
                null
            }
            // 远程功能开关：disabledPlatforms 数组 + 可选 disabledMessage（缺省 = 全部可用）
            val disabledArr = json.optJSONArray("disabledPlatforms")
            val statsUrl = json.optString("statsUrl").takeIf { it.isNotBlank() }
            featureFlags.value = FeatureFlags(
                disabledPlatforms = if (disabledArr != null) parseStringArray(disabledArr) else emptyList(),
                message = json.optString("disabledMessage").takeIf { it.isNotBlank() },
                statsUrl = statsUrl
            )
            // ★ 匿名使用统计心跳：本进程只发一次（装机数 +1 / 启动次数 +1，只带本地随机 UUID）
            if (!pingedThisProcess && !statsUrl.isNullOrBlank() && deviceIdProvider != null) {
                pingedThisProcess = true
                runCatching {
                    val body = okhttp3.RequestBody.create(
                        "application/json; charset=utf-8".toMediaType(),
                        """{"id":"${deviceIdProvider?.invoke()}"}""".toByteArray()
                    )
                    val req = Request.Builder()
                        .url(statsUrl.trimEnd('/') + "/ping")
                        .header("User-Agent", "TsinhoLink")
                        .post(body)
                        .build()
                    HttpClients.apiClient().newCall(req).enqueue(object : okhttp3.Callback {
                        override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
                        override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                            response.close()
                        }
                    })
                }
            }
            Result.Success(parseAnnouncementArray(arr))
        }

    /** 发 GET 请求并解析统一响应结构；所有失败路径都返回 [Result.Failure]（不抛异常） */
    private suspend fun <T> request(path: String, fromData: (JSONObject) -> T): Result<T> =
        withContext(Dispatchers.IO) {
            // 未配置公告服务地址时直接返回，不发任何网络请求（也不打错日志）
            if (BASE_URL.isBlank()) return@withContext Result.Failure("公告服务未配置")
            val url = BASE_URL + path
            val body = try {
                val call = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "TsinhoLink")
                    .get()
                    .build()
                HttpClients.apiClient().newCall(call).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (text.isBlank()) {
                        // 服务端异常时可能连 JSON 都没有：这里只留 HTTP 码，够定位
                        Log.e(TAG, "公告响应为空（HTTP ${resp.code}，$url）")
                        return@withContext Result.Failure("响应为空（HTTP ${resp.code}）")
                    }
                    // ★ 非 2xx 也可能带合法 JSON（业务失败），所以先取 body 再交给 parseEnvelope 判 success
                    text
                }
            } catch (e: Exception) {
                Log.e(TAG, "公告请求异常（$url）：${e.javaClass.simpleName}: ${e.message}", e)
                return@withContext Result.Failure("${e.javaClass.simpleName}: ${e.message ?: "网络异常"}")
            }
            parseEnvelope(body, url, fromData)
        }

    /** 解析统一响应结构：`success` 为 false 时把服务端 message 原样带回（接口文档 §1.2） */
    private fun <T> parseEnvelope(body: String, url: String, fromData: (JSONObject) -> T): Result<T> {
        val json = try {
            JSONObject(body)
        } catch (e: Exception) {
            Log.e(TAG, "公告响应不是合法 JSON（前 200 字=${body.take(200)}）", e)
            return Result.Failure("响应格式异常")
        }
        if (!json.optBoolean("success")) {
            val code = json.optInt("code")
            val message = json.stringOrNull("message") ?: "请求失败"
            Log.e(TAG, "公告接口业务失败：[$code] $message（$url）")
            return Result.Failure(message)
        }
        val data = json.optJSONObject("data") ?: return Result.Failure("响应数据为空")
        return try {
            Result.Success(fromData(data))
        } catch (e: Exception) {
            Log.e(TAG, "公告数据解析失败（$url）：${e.message}", e)
            Result.Failure("数据解析失败")
        }
    }

    private fun parseAnnouncementArray(arr: JSONArray): List<Announcement> {
        val out = ArrayList<Announcement>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val parsed = parseAnnouncement(item)
            // ★ id 是列表 key（LazyColumn 的 key 必须唯一）与已读记录的键：空 id 直接丢掉，
            //   否则一条脏数据就会让整个列表抛 "Key was already used"。
            if (parsed.id.isEmpty()) {
                Log.w(TAG, "公告列表第 $i 条缺少 id，已跳过（title=${parsed.title.take(30)}）")
                continue
            }
            out.add(parsed)
        }
        return out
    }

    private fun parseStringArray(arr: JSONArray): List<String> {
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            if (arr.isNull(i)) continue
            val text = arr.optString(i).trim()
            if (text.isNotEmpty()) out.add(text)
        }
        return out
    }

    private fun parseAnnouncement(json: JSONObject): Announcement = Announcement(
        id = json.stringOrNull("id").orEmpty(),
        title = json.stringOrNull("title").orEmpty(),
        summary = json.stringOrNull("summary").orEmpty(),
        content = json.stringOrNull("content"),
        coverImage = json.stringOrNull("coverImage"),
        images = json.optJSONArray("images")?.let { parseStringArray(it) } ?: emptyList(),
        publishAt = json.stringOrNull("publishAt"),
        author = json.stringOrNull("author").orEmpty(),
        viewCount = json.optLong("viewCount"),
        publisher = json.optJSONObject("publisher")?.let { p ->
            Publisher(
                name = p.stringOrNull("name").orEmpty(),
                avatarUrl = p.stringOrNull("avatarUrl")
            )
        } ?: Publisher(name = "", avatarUrl = null),
        isPinned = json.optBoolean("isPinned"),
        pinnedAt = json.stringOrNull("pinnedAt"),
        pinExpireAt = json.stringOrNull("pinExpireAt"),
        sortOrder = json.optInt("sortOrder"),
        createdAt = json.stringOrNull("createdAt").orEmpty(),
        updatedAt = json.stringOrNull("updatedAt").orEmpty()
    )

    /** 公告 ID 长度 <= 128 且允许客户端自定义，进路径前统一编码（正常 ann_xxx 编码后原样） */
    private fun encodeId(id: String): String = URLEncoder.encode(id.trim(), "UTF-8")
}

/**
 * `optString` 遇到 JSON null 会返回字符串 `"null"`（不是空串），可空字段一律走这里。
 * 「字段缺失」与「字段为 null」在接口里是两种含义（如 publishAt = null 表示立即发布），
 * 所以这里只做「取不到 / 为 null ⇒ null」，空串也算没值（避免把 "" 当时间/图片地址用）。
 */
private fun JSONObject.stringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }
