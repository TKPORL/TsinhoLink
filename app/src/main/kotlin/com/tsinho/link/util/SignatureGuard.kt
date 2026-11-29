/*
 * TsinhoLink - 网盘 / 视频分享链接解析与高速下载工具
 *
 * 运行时签名校验：APK 被第三方用自签名密钥重打包后，签名指纹必然变化，
 * 校验不过即按篡改处理（走 CrashHandler.terminate，与包名校验同一处置）。
 */

package com.tsinho.link.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * 签名指纹白名单（keytool 实测，换签名密钥时必须同步这里）：
 * - release：.tools/keystore/tsinho-link-release.jks（alias tsinho，2026-10-22 生成）
 * - debug：仓库根 debug.keystore（alias androiddebugkey，开发/测试装机用）
 */
object SignatureGuard {

    private val ALLOWED = setOf(
        // release · .tools/keystore/tsinho-link-release-v2.jks（alias tsinho，2026-10-22 生成）
        "40afe4c701a43e8e2b21528da883a8fcbd65d0a0e31a7f3fc8ec28cc0c27dbb5",
        // debug · debug.keystore
        "054f28ea644d50815bd5213d8f4c9d57c86f2329867c20ca38e6b31643d939c6"
    )

    /** true = 当前 APK 的签名不在白名单里（被重打包） */
    fun isTampered(context: Context): Boolean = !allowed(context)

    private fun allowed(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val sigs: Array<android.content.pm.Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners ?: emptyArray()
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures ?: emptyArray()
        }
        sigs.any { sig ->
            val sha = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
            sha.joinToString("") { "%02x".format(it) } in ALLOWED
        }
        // 拿不到签名 / 空签名一律按篡改处理（fail-closed，不给绕过留口子）
    }.getOrDefault(false)
}
