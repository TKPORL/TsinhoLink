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

/**
 * 公益解析通道 = 一个第三方公共解析站（不是我们自己解析）。
 *
 * 这类站点用它们自己的手段把网盘分享变成直链，用户**不需要登录网盘**；
 * 代价是站点会挂、要解析密码、稳定性不由我们掌控（站点自己都公告"随缘"）。
 *
 * ★ 这里只放"能跑通"的通道，不追求数量：2026-10-25 实测 10 个候选域名里只有
 *   jx.xdown8.top 与 mf.dg22.top 存活，其余（mf.dp.wpurl.cc / qulink.* / baiduwp.com …）
 *   全是死链。加通道前先 curl 它的 /api/v1/user/parse/config 确认活着。
 */
data class PublicParseChannel(
    /** 站点标识，用于日志/密码缓存键（同时是 Cloudflare Worker 里的 pwd:<site> 键） */
    val siteId: String,
    /** 界面上显示的名字 */
    val name: String,
    /** 接口域名（https://<host>/api/v1/user/parse/…） */
    val host: String,
    /** 站点是否要求解析密码（决定 UI 是否提示"去获取密码"） */
    val needPassword: Boolean = true,
    /**
     * 「获取解析密码」的页面地址（各站不同，别混用）。
     * 空 = 该通道没有可跳转的获取页（只能靠别人共享）。
     */
    val passwordUrl: String = "",
    /** 一句话获取方法（显示在密码输入框上方，各站机制不同必须分开写） */
    val passwordHint: String = "",
) {
    val baseUrl: String get() = "https://$host"

    /** 两步接口地址（各站同一套路径，这是这套开源站群的统一约定） */
    val listUrl: String get() = "$baseUrl/api/v1/user/parse/get_file_list"
    val downloadUrl: String get() = "$baseUrl/api/v1/user/parse/get_download_links"

    companion object {
        /**
         * 内置通道（安全默认值，写死在包里）。
         *
         * 两条通道都是「第三方公共解析站」，但**密码获取机制完全不同**，所以 passwordUrl /
         * passwordHint 必须逐条写清（换错页面用户会取不到密码）：
         * - 站1：每 60 分钟换一次密码，取法与站2 完全不同；
         * - 站2：要装快手极速版看短剧台词。
         *
         * 显示名按用户要求统一成「通道1 / 通道2」（站点自己的编号容易让人对不上）。
         */
        val BUILT_IN: List<PublicParseChannel> = listOf(
            PublicParseChannel(
                siteId = "xdown8",
                name = "通道1",
                host = "jx.xdown8.top",
                passwordUrl = "https://mmm.wyun38.top/?id=3",
                // ★ 通道1 的口径是「每天 0 点重置」（站点公告），不要跟通道2 的 60 分钟搞混
                passwordHint = "密码每天 0 点重置一次。打开获取页按指引领取（页面打不开可稍后再试，" +
                    "或用手机浏览器打开）。",
            ),
            PublicParseChannel(
                siteId = "dg22",
                name = "通道2",
                host = "mf.dg22.top",
                passwordUrl = "https://mmhq.dg22.top/",
                // ★ 通道2 是「每 60 分钟自动更新」（它的官方文档原话），与通道1 规则不同
                passwordHint = "密码每 60 分钟自动更新。需要用 UC 浏览器打开获取页：复制页面顶部的 UC 口令 " +
                    "→ 转存进网盘 → 重命名为 .txt 打开，第一行等号中间的中文就是密码。",
            ),
        )
    }
}
