package com.example.data

import android.accounts.AccountManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import com.example.model.DeviceOwnerAnalysis
import com.example.model.UserExecutionLevel
import com.aistudio.whalecontrol.sqtv.TvAdminReceiver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DeviceOwnerManager {

    fun getAdminReceiverComponent(context: Context): ComponentName {
        return ComponentName(context, TvAdminReceiver::class.java)
    }

    /**
     * Cihazın Device Owner (Cihaz Sahibi) uygunluğunu, hesap durumunu ve mevcut yetki seviyesini analiz eder.
     */
    fun analyze(context: Context): DeviceOwnerAnalysis {
        val pkg = context.packageName
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminReceiver = getAdminReceiverComponent(context)

        val isDeviceOwner = dpm?.isDeviceOwnerApp(pkg) ?: false
        val isProfileOwner = dpm?.isProfileOwnerApp(pkg) ?: false
        val isDeviceAdmin = dpm?.isAdminActive(adminReceiver) ?: false

        val appInfo = context.applicationInfo
        val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isPrivileged = isSystemApp || appInfo.sourceDir.contains("/priv-app/")

        val currentLevel = when {
            isDeviceOwner -> UserExecutionLevel.DEVICE_OWNER
            isSystemApp -> UserExecutionLevel.SYSTEM_APP
            isDeviceAdmin -> UserExecutionLevel.DEVICE_ADMIN
            else -> UserExecutionLevel.NORMAL_USER
        }

        // Cihazdaki hesapları incele (#1 Device Owner engelleyicisi)
        val detectedAccounts = mutableListOf<String>()
        try {
            val accountManager = AccountManager.get(context)
            val accounts = accountManager.accounts
            accounts.forEach { acc ->
                detectedAccounts.add("${acc.type} (${acc.name.take(3)}***)")
            }
        } catch (_: Exception) {
            // İzin verilmemişse sessiz geç
        }

        // Kullanıcı Sayısı
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val userCount = try {
            userManager?.userProfiles?.size ?: 1
        } catch (_: Exception) {
            1
        }

        // Kurulum (Provisioned) Durumu
        val isProvisioned = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVICE_PROVISIONED, 0) == 1
        } catch (_: Exception) {
            true
        }

        // Blocker listesi
        val blockers = mutableListOf<String>()
        if (isDeviceOwner) {
            // Engel yok, zaten device owner
        } else {
            if (detectedAccounts.isNotEmpty()) {
                blockers.add("Cihazda aktif hesaplar tespit edildi (${detectedAccounts.size} adet). Android güvenlik kuralı gereği 'dpm set-device-owner' komutundan önce Ayarlar > Hesaplar menüsünden tüm hesaplar geçici olarak kaldırılmalıdır.")
            }
            if (userCount > 1) {
                blockers.add("Cihazda birden fazla kullanıcı profili mevcut ($userCount profil). Yalnızca birincil kullanıcı (Kullanıcı 0) desteklenir.")
            }
            val existingOwner = try {
                val method = dpm?.javaClass?.getMethod("getDeviceOwner")
                method?.invoke(dpm) as? String
            } catch (_: Exception) { null }
            if (existingOwner != null && existingOwner != pkg) {
                blockers.add("Başka bir Cihaz Sahibi zaten atanmış: $existingOwner")
            }
        }

        val isEligible = blockers.isEmpty() && !isDeviceOwner

        val adbCmd = "adb shell dpm set-device-owner $pkg/.TvAdminReceiver"

        val localGuide = """
            TV İÇİNDEN YEREL (LOOPBACK) ADB YÖNTEMİ:
            1. Geliştirici Seçenekleri'nden 'Ağ Üzerinden ADB' (Kablosuz Hata Ayıklama) özelliğini açın (Port: 5555).
            2. Televizyonunuza LADB veya Termux kurarak TV'nin kendi içinden 'adb connect 127.0.0.1:5555' yapabilirsiniz.
            3. Alternatif olarak aynı Wi-Fi'deki Android telefon/tabletten 'Bugjaeger' uygulamasıyla TV IP'sine bağlanıp komutu tek tıkla gönderebilirsiniz:
               $adbCmd
        """.trimIndent()

        val capabilities = listOf(
            "Sessiz / Onaysız APK Kurulumu & Güncelleme" to isDeviceOwner,
            "Tam Kiosk (LockTask) TV Modu & Tuş Kilidi" to isDeviceOwner,
            "Tüm Çalışma Zamanı İzinlerini Sessizce Zorlama (Grant All)" to isDeviceOwner,
            "Durum Çubuğunu ve Bildirimleri Devre Dışı Bırakma" to isDeviceOwner,
            "TV'yi Doğrudan Yeniden Başlatma (dpm.reboot)" to isDeviceOwner,
            "İstenmeyen Uygulamaları Gizleme (setApplicationHidden)" to isDeviceOwner,
            "Sistem Güncelleme Politikasını Yönetme" to isDeviceOwner,
            "Ekran Kilitleme ve Güvenlik İlkeleri" to (isDeviceAdmin || isDeviceOwner)
        )

        val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val verificationLog = if (isDeviceOwner) {
            "[${dateFormat.format(Date())}] DOĞRULANDI: DevicePolicyManager.isDeviceOwnerApp($pkg) == TRUE. Cihaz Sahibi tam yetkisi aktif!"
        } else if (isDeviceAdmin) {
            "[${dateFormat.format(Date())}] KISMİ YETKİ: DevicePolicyManager.isAdminActive() == TRUE. Cihaz Yöneticisi aktif, ancak henüz Device Owner değil."
        } else {
            "[${dateFormat.format(Date())}] STANDART MOD: Cihaz Sahibi veya Yöneticisi yetkisi henüz atanmamış. Normal kullanıcı alanı."
        }

        return DeviceOwnerAnalysis(
            currentLevel = currentLevel,
            isDeviceOwner = isDeviceOwner,
            isProfileOwner = isProfileOwner,
            isDeviceAdmin = isDeviceAdmin,
            isSystemApp = isSystemApp,
            isPrivilegedApp = isPrivileged,
            isProvisioned = isProvisioned,
            userCount = userCount,
            accountCount = detectedAccounts.size,
            detectedAccountTypes = detectedAccounts,
            isDeviceOwnerEligible = isEligible,
            blockers = blockers,
            dpmAdbCommand = adbCmd,
            localLoopbackAdbGuide = localGuide,
            capabilitiesUnlocked = capabilities,
            verificationLog = verificationLog
        )
    }

    /**
     * Device Owner Yetkisi ile TV'yi Doğrudan Yeniden Başlatma
     */
    fun rebootDevice(context: Context): Result<String> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminReceiver = getAdminReceiverComponent(context)
        return try {
            if (dpm?.isDeviceOwnerApp(context.packageName) == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    dpm.reboot(adminReceiver)
                    Result.success("Yeniden başlatma komutu iletildi.")
                } else {
                    Result.failure(Exception("Android sürümü dpm.reboot desteklemiyor (Min Android 7.0)."))
                }
            } else {
                Result.failure(Exception("Yetki Reddedildi: Uygulama Device Owner (Cihaz Sahibi) olarak atanmamış."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Tüm çalışma zamanı izinlerini sessizce onaylama (Permission Grant State)
     */
    fun grantAllPermissionsSilently(context: Context): Result<String> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminReceiver = getAdminReceiverComponent(context)
        val pkg = context.packageName

        return try {
            if (dpm?.isDeviceOwnerApp(pkg) == true) {
                val perms = listOf(
                    "android.permission.ACCESS_FINE_LOCATION",
                    "android.permission.RECORD_AUDIO",
                    "android.permission.BLUETOOTH_CONNECT"
                )
                var count = 0
                for (p in perms) {
                    val success = dpm.setPermissionGrantState(
                        adminReceiver,
                        pkg,
                        p,
                        DevicePolicyManager.PERMISSION_GRANT_STATE_GRANTED
                    )
                    if (success) count++
                }
                Result.success("Device Owner Yetkisiyle $count izin sessizce onaylandı.")
            } else {
                Result.failure(Exception("Yetki Reddedildi: setPermissionGrantState yalnızca Device Owner tarafından kullanılabilir."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Durum çubuğunu devre dışı bırakma veya açma
     */
    fun setStatusBarDisabled(context: Context, disabled: Boolean): Result<String> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminReceiver = getAdminReceiverComponent(context)
        return try {
            if (dpm?.isDeviceOwnerApp(context.packageName) == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val success = dpm.setStatusBarDisabled(adminReceiver, disabled)
                    if (success) {
                        Result.success(if (disabled) "Durum Çubuğu Kilitlendi." else "Durum Çubuğu Açıldı.")
                    } else {
                        Result.failure(Exception("Durum çubuğu politikası uygulanamadı."))
                    }
                } else {
                    Result.failure(Exception("Android 6.0+ gereklidir."))
                }
            } else {
                Result.failure(Exception("Device Owner yetkisi bulunmuyor."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Uygulama gizleme (setApplicationHidden)
     */
    fun setAppHidden(context: Context, targetPkg: String, hidden: Boolean): Result<String> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminReceiver = getAdminReceiverComponent(context)
        return try {
            if (dpm?.isDeviceOwnerApp(context.packageName) == true) {
                val success = dpm.setApplicationHidden(adminReceiver, targetPkg, hidden)
                if (success) {
                    Result.success("Paket $targetPkg gizlilik durumu: $hidden")
                } else {
                    Result.failure(Exception("Paket durumu değiştirilemedi."))
                }
            } else {
                Result.failure(Exception("Device Owner yetkisi bulunmuyor."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
