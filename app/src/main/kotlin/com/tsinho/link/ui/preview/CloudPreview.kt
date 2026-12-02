/*
 * TsinhoLink - 网盘分享解析与高速下载（基于 YunX 二改）
 * 本文件移植自上游 CYQawa/YunX 1.3.1（commit 648a16d）的 ui/preview/CloudPreview.kt
 */

package com.tsinho.link.ui.preview

import com.tsinho.link.data.network.model.ShareFile

/**
 * 云盘浏览页（各网盘「我的网盘」目录）的在线预览入口。
 *
 * 与分享解析页走的是同一条路：各云盘的图片/视频**只能通过取链拿原始直链**，没有统一的公开预览接口 ——
 * 所以先把下载直链取出来，再把直链与请求头交给全局预览页 [PreviewLauncher]。
 * 取链本身留在各云盘 ViewModel（凭证、token、Cookie 各不相同，UI 层无法统一）。
 *
 * ★ 为什么放开到「图片 / 视频 / 音频 / 文本」：视频/音频是**流式播放**（ExoPlayer 按 Range 边下边播，
 *   不整段下载），文本只读前 512KB（见 `PreviewTextLoader`），代价与「点开看一眼」相称。
 * ★ 各平台直链都支持 Range：内置下载器的分片/断点续传本来就依赖它。真遇到某平台播放失败，
 *   先排查取链与请求头（下载能通、预览 403 几乎都是少 Referer/Cookie/UA）。
 * ★ 文本走 [PreviewLauncher.openText]，它与媒体列表是两条渲染路径，塞进媒体列表只会得到
 *   一句「请用文本预览打开」。
 */
internal object CloudPreview {

    /** 云盘页是否给该文件「在线预览」入口：文件夹与 [PreviewTypes] 不认识的后缀一律不给 */
    fun canPreview(file: ShareFile): Boolean =
        !file.isdir && PreviewTypes.kindOf(file.fname) != null

    /**
     * 取链成功后打开预览。
     *
     * @param headers 必须与下载**完全相同**的那一份（Cookie / Referer / UA）：
     *   网盘 CDN 少一个头就 403，而下载能通、预览白屏的差别往往就在这里。
     * @param isHls 直链是不是 m3u8（UC 的 video_preview 回退链路会下转发码流）：
     *   这类地址不一定带 `.m3u8` 后缀，播放器无法靠后缀识别，必须显式告诉它。
     */
    fun open(
        file: ShareFile,
        url: String,
        headers: Map<String, String>,
        isHls: Boolean = false
    ) {
        if (url.isBlank()) return
        val kind = PreviewTypes.kindOf(file.fname) ?: return
        if (kind == PreviewKind.TEXT) {
            PreviewLauncher.openText(url = url, fileName = file.fname, headers = headers, title = file.fname)
            return
        }
        PreviewLauncher.openMedia(
            items = listOf(
                PreviewMedia(
                    url = url,
                    kind = kind,
                    title = file.fname,
                    headers = headers,
                    isHls = isHls
                )
            ),
            title = file.fname
        )
    }
}
