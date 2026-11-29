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

package com.tsinho.link.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tsinho.link.data.download.DownloadManager
import com.tsinho.link.data.network.ShareLinkParser
import com.tsinho.link.data.network.SharePlatform
import com.tsinho.link.data.publicparse.PublicParseApi
import com.tsinho.link.data.publicparse.PublicParseChannel
import com.tsinho.link.data.publicparse.SharedPasswordStore
import kotlinx.coroutines.launch

/**
 * 公益解析通道页面的状态机。
 *
 * 与主解析流程（ResolveViewModel）完全隔离：那条链路走的是「登录态 + 官方接口」，
 * 这条走「第三方公共解析站 + 共享解析密码」，两者的失败语义和 UI 引导都不一样，混在一起会很乱。
 *
 * 密码共享的流转（本功能的核心）：
 * ```
 * 解析 → 取密码（用户填的 > 本机缓存 > 云端）→ 站点接受 ⇒ 用于解析，并把用户填的密码提交共享
 *                                       → 站点拒绝(20016) ⇒ 露出"取密码"引导，用户填一次即入库
 * ```
 * ★ 只有站点真的解析成功才会提交共享，所以共享库里的密码天然是「已验过」的。
 */
class PublicParseViewModel(
    app: Application,
    private val downloadManager: DownloadManager,
) : AndroidViewModel(app) {

    /** 内置通道（站点换域名走远程下发，见 PublicParseChannel 注释） */
    val channels: List<PublicParseChannel> = PublicParseChannel.BUILT_IN

    var channel by mutableStateOf(channels.first())
        private set

    /** 用户粘贴的分享链接（可带提取码） */
    var inputText by mutableStateOf("")

    /** 分享提取码（链接里带了就自动填） */
    var extractCode by mutableStateOf("")

    /** 解析密码输入框（用户从站点取到的当天密码） */
    var parsePasswordInput by mutableStateOf("")

    var isBusy by mutableStateOf(false)
        private set

    /** 出错信息（红字/提示条） */
    var error by mutableStateOf<String?>(null)
        private set

    /** 中性提示（成功、复制成功等） */
    var notice by mutableStateOf<String?>(null)
        private set

    /** 站点要求解析密码（收到 20016）：UI 据此展开「取密码」引导区 */
    var needPassword by mutableStateOf(false)
        private set

    /** 解析出来的文件列表；null = 还没解析 */
    var fileList by mutableStateOf<PublicParseApi.FileList?>(null)
        private set

    /** 正在取直链的文件 fsId（按钮转圈） */
    var downloadingFsId by mutableStateOf<String?>(null)
        private set

    fun selectChannel(c: PublicParseChannel) {
        if (channel == c) return
        channel = c
        fileList = null
        needPassword = false
        error = null
        notice = null
    }

    fun onInputChange(text: String) {
        inputText = text
        // 链接里自带 ?pwd=xxxx 时顺手填进提取码，省一次手输
        Regex("[?&]pwd=([A-Za-z0-9]{4})").find(text)?.let { extractCode = it.groupValues[1] }
    }

    fun consumeMessages() {
        error = null
        notice = null
    }

    /**
     * 从输入文本里抽出**干净的分享 URL**。
     *
     * ★ 必须做这一步：用户粘贴的原文常常带前缀/说明（"PC:https://…"、"复制这段内容…"），
     *   直接把原文当 url 发给站点，百度的 list 接口会返回
     *   `errno:-130 errtype:surl 错误` —— 这是最容易踩的坑。
     */
    private fun extractShareUrl(text: String): String? =
        Regex("""https?://[^\s"'<>]+""").find(text)?.value
            ?.trimEnd('。', '，', ',', '；', ';', ')', ']', '}', '"', '\'')

    /**
     * 取百度分享 ID（**保留开头的 1**）。
     *
     * ★ 关键差异：百度官方接口的 surl 要去掉开头的 "1"（见 ShareLinkParser），
     *   但这套公共解析站的 surl 字段要的是**完整 shareId**（带 1）。
     *   2026-10-27 实测：传 `0E3u4...` → 站点报 `errno:-130 errtype:surl 错误`；
     *   传 `10E3u4...` → 200 正常返回文件列表。所以这里不能复用 ShareLinkParser 的 shareId。
     */
    private fun extractBaiduShareId(url: String): String? =
        Regex("""pan\.baidu\.com/s/([A-Za-z0-9_-]+)""").find(url)?.groupValues?.getOrNull(1)

    /** 是否已有解析结果（true = 首页切到「分享内容」详情页） */
    val hasResult: Boolean get() = fileList != null

    /** 清空结果、回到输入态（详情页返回时调） */
    fun clearResult() {
        fileList = null
        currentDir = "/"
        needPassword = false
        error = null
        notice = null
    }

    /**
     * 只「选中」通道，不发起解析。
     * ★ 通道是首页的一个**选项**（跟点击"开始解析"配合），不是一个独立的解析按钮——
     *   用户点通道后仍要点「开始解析」才走这条链路。
     */
    fun selectChannel(siteId: String) {
        channels.firstOrNull { it.siteId == siteId }?.let {
            if (channel == it) return
            channel = it
            clearResult()
        }
    }

    /** 首页点「开始解析」时调用：把当前输入与选中通道带进来，随后由调用方触发 [parse] */
    fun prepare(siteId: String, link: String, pwd: String) {
        channels.firstOrNull { it.siteId == siteId }?.let { channel = it }
        onInputChange(link)
        if (pwd.isNotBlank()) extractCode = pwd
        fileList = null
        currentDir = "/"
        needPassword = false
        error = null
        notice = null
    }

    /** 当前所在目录（站点支持带 dir 列子目录 —— 2026-10-27 实测可通过 dir 进入子目录并取到直链） */
    var currentDir by mutableStateOf("/")
        private set

    /** 解析当前输入（从根目录开始）。已有请求在飞时直接忽略，避免连点并发打爆站点配额 */
    fun parse() {
        if (isBusy) return
        loadDir("/")
    }

    /** 进入子目录（站点不支持浏览文件夹分享的根层，只能逐层点进去） */
    fun openFolder(file: PublicParseApi.FileEntry) {
        if (!file.isDir) return
        val dir = if (file.path.startsWith("/")) file.path
        else currentDir.trimEnd('/') + "/" + file.name
        loadDir(dir)
    }

    /** 返回上级目录（已在根目录时不动） */
    fun goUpDir() {
        if (currentDir == "/" || currentDir.isBlank()) return
        val parent = currentDir.trimEnd('/').substringBeforeLast('/', "")
        loadDir(parent.ifBlank { "/" })
    }

    private fun loadDir(dir: String) {
        if (isBusy) return
        val parsed = ShareLinkParser.parse(inputText) ?: run {
            error = "链接格式不认识，请粘贴网盘分享链接（目前公益通道只支持百度网盘）"
            return
        }
        if (parsed.platform != SharePlatform.BAIDU) {
            error = "公益通道目前只支持百度网盘链接；其他网盘请回主界面用官方链路解析"
            return
        }
        val shareUrl = extractShareUrl(inputText) ?: inputText.trim()
        val userPwd = parsePasswordInput.trim()

        viewModelScope.launch {
            isBusy = true
            error = null
            notice = null
            try {
                // 用户手填的优先（他要验证的正是这个），否则去本地/云端取共享密码
                val pwd = userPwd.ifBlank {
                    SharedPasswordStore.resolve(getApplication(), channel.host).orEmpty()
                }
                when (val r = PublicParseApi.listFiles(
                    channel = channel,
                    shareUrl = shareUrl,
                    surl = extractBaiduShareId(shareUrl) ?: parsed.shareId,
                    pwd = extractCode.trim().ifBlank { parsed.pwd.orEmpty() },
                    dir = dir,
                    parsePassword = pwd,
                )) {
                    is PublicParseApi.Result.Success -> {
                        fileList = r.data
                        currentDir = dir
                        needPassword = false
                        // 站点接受了这个密码：如果这次用的是用户手填的，就提交共享（已验证过才提交）
                        if (userPwd.isNotBlank()) {
                            SharedPasswordStore.contribute(getApplication(), channel.host, userPwd)
                        }
                        notice = "共 ${r.data.files.size} 项"
                    }
                    PublicParseApi.Result.PasswordRejected -> {
                        needPassword = true
                        // ★ 密码被拒必须清掉输入框里的旧值：否则用户"重新填"时看到的还是过期密码，
                        //   点提交仍在用错误的那个（2026-10-28 用户报"无法输入新密码"）
                        if (userPwd.isNotBlank()) parsePasswordInput = ""
                        // 共享库里存的也是过期的：一并作废，避免下一次又被它带跑
                        SharedPasswordStore.invalidate(getApplication(), channel.host)
                        error = if (userPwd.isBlank())
                            "这个通道需要解析密码（共享库里没有可用的密码）"
                        else
                            "解析密码已失效（通道1 每天 0 点重置 / 通道2 每 60 分钟更新），请重新获取"
                    }
                    is PublicParseApi.Result.Failure -> {
                        error = r.message
                        // ★ 失败也弹框：首页没有显示公益通道错误的位置，只写 error 用户就是"点了没反应"
                        needPassword = true
                    }
                }
            } finally {
                isBusy = false
            }
        }
    }

    /** 下载成功=该去下载页看进度（由界面消费后复位，避免重复跳转） */
    var requestOpenDownloads by mutableStateOf(false)
        private set

    fun consumeOpenDownloads() {
        requestOpenDownloads = false
    }

    /**
     * 取某个文件的直链并交给下载器。
     *
     * ★ 2026-10-28：入队前先 `probeDlink` 探一次，不可用就回源重取（最多 3 轮）。
     *   站点共用 SVIP 账号发链，直链有时效、并发高时还会给死链 —— 直接入队就是
     *   用户看到的「不管文件多大都失败 HTTP 403」。探测 + 重取是目前唯一能根治的做法。
     */
    fun download(file: PublicParseApi.FileEntry) {
        val list = fileList ?: return
        val parsed = ShareLinkParser.parse(inputText) ?: return
        val shareUrl = extractShareUrl(inputText) ?: inputText.trim()
        viewModelScope.launch {
            downloadingFsId = file.fsId
            error = null
            notice = null
            try {
                val pwd = parsePasswordInput.trim().ifBlank {
                    SharedPasswordStore.resolve(getApplication(), channel.host).orEmpty()
                }
                val surl = extractBaiduShareId(shareUrl) ?: parsed.shareId
                val sharePwd = extractCode.trim().ifBlank { parsed.pwd.orEmpty() }

                var usable: String? = null
                var lastFailure: String? = null
                for (round in 1..3) {
                    if (round > 1) notice = "直链失效，正在重新获取（第 $round 次）…"
                    when (val r = PublicParseApi.downloadLinks(
                        channel = channel,
                        state = list.state,
                        shareUrl = shareUrl,
                        surl = surl,
                        pwd = sharePwd,
                        dir = currentDir,
                        fsId = file.fsId,
                        parsePassword = pwd,
                        // 通道2 必须回传列表里的 dlink，否则站点报「参数错误」
                        dlink = file.dlink,
                    )) {
                        is PublicParseApi.Result.Success -> {
                            usable = r.data.firstOrNull { PublicParseApi.probeDlink(it) }
                            if (usable != null) break
                            lastFailure = "站点返回的直链不可用（HTTP 403/已过期）"
                        }
                        PublicParseApi.Result.PasswordRejected -> {
                            needPassword = true
                            parsePasswordInput = ""
                            SharedPasswordStore.invalidate(getApplication(), channel.host)
                            error = "解析密码已失效，请重新获取后再试"
                            return@launch
                        }
                        is PublicParseApi.Result.Failure -> {
                            error = r.message
                            return@launch
                        }
                    }
                }
                if (usable == null) {
                    error = lastFailure ?: "多次重取直链仍失败，请稍后再试"
                    return@launch
                }
                downloadManager.enqueue(
                    url = usable,
                    fileName = file.name,
                    headers = mapOf("User-Agent" to PublicParseApi.DOWNLOAD_UA),
                    size = file.size.takeIf { it > 0 } ?: -1L,
                    // 直链来自 baidupcs，按「百度」平台的线程设置走；
                    // 传空串会落到通用平台（默认 512 线程），对免费直链太猛容易被限流
                    platform = com.tsinho.link.data.download.DownloadPlatform.BAIDU,
                )
                notice = "已加入下载：${file.name}"
                // 用户要求：下载后直接去下载页看进度，不要停在文件页只提示一句
                requestOpenDownloads = true
            } finally {
                downloadingFsId = null
            }
        }
    }

    companion object {
        fun factory(app: Application, downloadManager: DownloadManager): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(PublicParseViewModel::class.java))
                    return PublicParseViewModel(app, downloadManager) as T
                }
            }
    }
}
