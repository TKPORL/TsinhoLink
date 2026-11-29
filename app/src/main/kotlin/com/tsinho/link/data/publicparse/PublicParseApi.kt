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

import android.util.Log
import com.tsinho.link.data.network.HttpClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * 公益解析通道客户端（第三方公共解析站，两步接口）。
 *
 * 协议（这套站群统一约定，逆向自公开的开源 Android 客户端得到的公开接口形态）：
 * 1. `POST /api/v1/user/parse/get_file_list`  → 拿到文件列表 + 后续要用的 state
 *    body: { url, surl, pwd, dir, parse_password }
 * 2. `POST /api/v1/user/parse/get_download_links` → 拿到真实直链
 *    body: { uk, shareid, randsk, fs_id:[], surl, dir, pwd, token:"guest", download_folder:0, parse_password }
 *
 * 统一响应信封：`{ "code": 200, "message": "...", "data": {...} }`
 * - `code == 200` 成功；
 * - `code == 20016` **解析密码不正确**（→ [Result.PasswordRejected]，UI 引导用户去取密码）；
 * - 其他 code 一律原样带 message。
 *
 * ★ 这里不缓存、不重试：站点本来就脆，失败原因必须原样反馈给用户，别吞。
 */
object PublicParseApi {

    private const val TAG = "YunX-PublicParse"

    /** 站点要求伪装成它自己的 App 客户端，否则接口直接拒绝 */
    private const val UA = "Dart/3.13 (dart:io)"

    /** 站点返回码：解析密码不正确 */
    const val CODE_PASSWORD_REJECTED = 20016

    /** 下载直链要用的 UA（与下载器保持一致；探测也用这个，否则探测结果没意义） */
    const val DOWNLOAD_UA = "Mozilla/5.0 (Linux; Android 15) Chrome/134.0 Mobile"

    /**
     * 探测直链是否真的能下载（`Range: bytes=0-0` 只取 1 字节）。
     *
     * 为什么要探：站点共用账号发链，直链有时效、也会因并发额度给出死链——直接入队就是
     * 用户看到的「下载失败 HTTP 403」。入队前先探一次，不行就回源重取。
     */
    suspend fun probeDlink(url: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DOWNLOAD_UA)
                .header("Range", "bytes=0-0")
                .get()
                .build()
            HttpClients.apiClient().newCall(req).execute().use { resp ->
                val ok = resp.isSuccessful
                val isHtml = resp.header("Content-Type").orEmpty().contains("text/html", true)
                Log.i(TAG, "probeDlink code=${resp.code} html=$isHtml")
                ok && !isHtml
            }
        }.onFailure { Log.w(TAG, "probeDlink 异常：${it.javaClass.simpleName}: ${it.message}") }
            .getOrDefault(false)
    }

    /** 一次解析得到的会话态，download 步骤需原样带回 */
    data class ParseState(
        val uk: String,
        val shareId: String,
        val randSk: String,
    )

    /** 列表里的一个文件/文件夹 */
    data class FileEntry(
        val fsId: String,
        val name: String,
        val isDir: Boolean,
        val size: Long,
        val path: String,
        /**
         * 站点给的下载凭据（通道2 的 download 接口**必须**把它原样回传，否则报"参数错误"）。
         * 通道1 不返回该字段 → 空串，回传时自动省略。
         */
        val dlink: String = "",
    )

    /** get_file_list 的结果：标题 + 文件 + 会话态 */
    data class FileList(
        val title: String,
        val files: List<FileEntry>,
        val state: ParseState,
    )

    sealed interface Result<out T> {
        data class Success<T>(val data: T) : Result<T>

        /** 解析密码不对：UI 该引导用户去站点取当天密码并提交共享 */
        data object PasswordRejected : Result<Nothing>

        data class Failure(val message: String) : Result<Nothing>
    }

    /**
     * 第一步：列出分享里的文件。
     *
     * @param surl 百度分享 ID（`pan.baidu.com/s/1AbCdEfGh` → `AbCdEfGh`，去掉了开头的 1）
     * @param pwd  分享本身的提取码（可为空）
     * @param dir  目录（根目录传 "/"）
     * @param parsePassword 站点的解析密码（共享来的，可为空——那样会拿到 PasswordRejected）
     */
    suspend fun listFiles(
        channel: PublicParseChannel,
        shareUrl: String,
        surl: String,
        pwd: String,
        dir: String,
        parsePassword: String,
    ): Result<FileList> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("url", shareUrl)
            .put("surl", surl)
            .put("pwd", pwd)
            .put("dir", dir)
            .put("parse_password", parsePassword)

        when (val r = post(channel, channel.listUrl, body)) {
            is Result.Failure -> r
            Result.PasswordRejected -> Result.PasswordRejected
            is Result.Success -> {
                val data = r.data.optJSONObject("data")
                    ?: return@withContext Result.Failure("站点返回数据为空")
                val files = ArrayList<FileEntry>()
                val arr = data.optJSONArray("list") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    // 字段名各站略有差异（fs_id/fsid、server_filename/filename），逐个兜底
                    val fsId = item.optString("fs_id").ifBlank { item.optString("fsid") }
                    val name = item.optString("server_filename").ifBlank { item.optString("filename") }
                    if (fsId.isBlank() || name.isBlank()) continue
                    files.add(
                        FileEntry(
                            fsId = fsId,
                            name = name,
                            isDir = item.optBoolean("isdir") || item.optBoolean("is_dir"),
                            size = item.optLong("size"),
                            path = item.optString("path", "/$name"),
                            dlink = item.optString("dlink"),
                        )
                    )
                }
                Result.Success(
                    FileList(
                        title = data.optString("title").ifBlank { "分享文件" },
                        files = files,
                        state = ParseState(
                            uk = data.optString("uk"),
                            shareId = data.optString("shareid"),
                            randSk = data.optString("randsk"),
                        ),
                    )
                )
            }
        }
    }

    /**
     * 第二步：把指定文件换成直链。
     *
     * @return 直链列表（通常 1 条；多 CDN 备用时会有多条，下载器可换链重试）
     */
    suspend fun downloadLinks(
        channel: PublicParseChannel,
        state: ParseState,
        shareUrl: String,
        surl: String,
        pwd: String,
        dir: String,
        fsId: String,
        parsePassword: String,
        /** 列表里的 dlink（通道2 必传，包成数组回传；通道1 为空则不带） */
        dlink: String = "",
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("randsk", state.randSk)
            .put("uk", state.uk)
            .put("shareid", state.shareId)
            .put("fs_id", JSONArray().put(fsId.toLongOrNull() ?: fsId.toDoubleOrNull() ?: fsId))
            .put("surl", surl)
            .put("dir", dir)
            .put("pwd", pwd)
            .put("token", "guest")
            .put("download_folder", 0)
            .put("parse_password", parsePassword)
        // ★ 通道2（mf.dg22.top）的 get_download_links 要求 `dlink: [<列表里的 dlink>]`，
        //   缺了会直接报「参数错误」；通道1 不返回 dlink，此时不传这个字段
        if (dlink.isNotBlank()) body.put("dlink", JSONArray().put(dlink))

        when (val r = post(channel, channel.downloadUrl, body)) {
            is Result.Failure -> r
            Result.PasswordRejected -> Result.PasswordRejected
            is Result.Success -> {
                // data 可能是单对象（单文件）也可能是数组（批量），两种都兜住
                val dataObj = r.data.optJSONObject("data")
                val dataArr = r.data.optJSONArray("data")
                val urls = ArrayList<String>()
                when {
                    dataObj != null -> collectUrls(dataObj.optJSONArray("urls"), urls)
                    dataArr != null && dataArr.length() > 0 ->
                        collectUrls(dataArr.optJSONObject(0)?.optJSONArray("urls"), urls)
                }
                if (urls.isEmpty()) Result.Failure("站点未返回直链（可能该文件过大或需会员）")
                else Result.Success(urls)
            }
        }
    }

    private fun collectUrls(arr: JSONArray?, out: MutableList<String>) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val u = arr.optString(i).trim()
            if (u.startsWith("http")) out.add(u)
        }
    }

    /** POST 并解析统一信封；所有失败路径都返回 Result，不抛异常 */
    private fun post(
        channel: PublicParseChannel,
        url: String,
        body: JSONObject,
    ): Result<JSONObject> {
        val text = try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", UA)
                .header("Accept", "application/json")
                .header("Origin", channel.baseUrl)
                .header("Referer", channel.baseUrl + "/user/parse")
                .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            HttpClients.apiClient().newCall(req).execute().use { resp ->
                val t = resp.body?.string().orEmpty()
                if (t.isBlank()) {
                    Log.e(TAG, "空响应（HTTP ${resp.code}，$url）")
                    return Result.Failure("站点无响应（HTTP ${resp.code}）")
                }
                t
            }
        } catch (e: Exception) {
            // 站点挂掉 / 域名被墙 / 证书问题都落这里：原样上报，不静默重试
            Log.e(TAG, "请求异常（$url）：${e.javaClass.simpleName}: ${e.message}", e)
            return Result.Failure("${e.javaClass.simpleName}: ${e.message ?: "网络异常"}")
        }

        return try {
            val json = JSONObject(text)
            when (val code = json.optInt("code")) {
                200 -> Result.Success(json)
                CODE_PASSWORD_REJECTED -> Result.PasswordRejected
                else -> Result.Failure(json.optString("message").ifBlank { "站点返回错误码 $code" })
            }
        } catch (e: Exception) {
            Log.e(TAG, "响应非 JSON（前 200 字=${text.take(200)}）", e)
            Result.Failure("站点响应格式异常")
        }
    }
}
