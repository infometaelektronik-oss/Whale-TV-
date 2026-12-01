package com.example.data

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.example.model.PrivilegeInfo
import java.security.MessageDigest

object PrivilegeAnalyzer {

    fun analyze(context: Context): PrivilegeInfo {
        val pkg = context.packageName
        val pm = context.packageManager
        val appInfo = context.applicationInfo

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val isDeviceOwner = dpm?.isDeviceOwnerApp(pkg) ?: false
        val isProfileOwner = dpm?.isProfileOwnerApp(pkg) ?: false

        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        val isPrivileged = isSystem || appInfo.sourceDir.contains("/priv-app/")

        val canWriteSettings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(context)
        } else true

        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true

        val signerFingerprint = getAppSignerSha256(context)

        val adbOwnerCmd = "adb shell dpm set-device-owner $pkg/.TvAdminReceiver"

        val adbGrants = listOf(
            "adb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS",
            "adb shell pm grant $pkg android.permission.DUMP",
            "adb shell appops set $pkg GET_USAGE_STATS allow",
            "adb shell appops set $pkg SYSTEM_ALERT_WINDOW allow",
            "adb shell pm grant $pkg android.permission.PACKAGE_USAGE_STATS"
        )

        return PrivilegeInfo(
            isStandardApp = !isSystem && !isDeviceOwner,
            isDeviceOwner = isDeviceOwner,
            isProfileOwner = isProfileOwner,
            isSystemApp = isSystem,
            isPrivilegedApp = isPrivileged,
            hasWriteSettings = canWriteSettings,
            hasUsageStats = pm.checkPermission("android.permission.PACKAGE_USAGE_STATS", pkg) == PackageManager.PERMISSION_GRANTED,
            hasOverlay = hasOverlay,
            appPackageName = pkg,
            appSigner = signerFingerprint,
            adbOwnerCommand = adbOwnerCmd,
            adbGrantCommands = adbGrants
        )
    }

    private fun getAppSignerSha256(context: Context): String {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val packageInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signatures = packageInfo.signingInfo?.apkContentsSigners
                signatures?.firstOrNull()?.let { sig ->
                    val md = MessageDigest.getInstance("SHA-256")
                    val digest = md.digest(sig.toByteArray())
                    digest.joinToString(":") { "%02X".format(it) }
                } ?: "İmza Bulunamadı"
            } else {
                @Suppress("DEPRECATION")
                val packageInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                val signatures = packageInfo.signatures
                signatures?.firstOrNull()?.let { sig ->
                    val md = MessageDigest.getInstance("SHA-256")
                    val digest = md.digest(sig.toByteArray())
                    digest.joinToString(":") { "%02X".format(it) }
                } ?: "İmza Bulunamadı"
            }
        } catch (e: Exception) {
            "İmza Alınamadı: ${e.message}"
        }
    }
}
