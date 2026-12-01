package com.example.model

/**
 * Otomatik tespit edilen cihaz ve donanım bilgileri.
 */
data class DeviceInfo(
    val model: String,
    val manufacturer: String,
    val brand: String,
    val hardware: String,
    val board: String,
    val product: String,
    val device: String,
    val androidRelease: String,
    val apiLevel: Int,
    val securityPatch: String,
    val buildId: String,
    val buildIncremental: String,
    val cpuArch: String,
    val supportedAbis: List<String>,
    val availableProcessors: Int,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val isLowRamDevice: Boolean,
    val ramUsagePercent: Int,
    val displayResolution: String,
    val screenDensityDpi: Int,
    val refreshRate: Float,
    val supportedHdrTypes: List<String>,
    val isWideColorGamut: Boolean,
    val supportedDisplayModesCount: Int,
    val isTv: Boolean,
    val isLeanback: Boolean,
    val hasEthernet: Boolean,
    val hasWifi: Boolean,
    val hasBluetooth: Boolean,
    val uptimeHours: String,
    val whaleProperties: Map<String, String>
)

/**
 * Geliştirici seçenekleri ve ADB durumu.
 */
data class DevOptionsStatus(
    val isEnabled: Boolean,
    val isAdbEnabled: Boolean,
    val directSettingsAction: String,
    val isDirectSettingsResolvable: Boolean,
    val targetPackage: String?,
    val notes: String
)

/**
 * Sistem izin incelemesi veri modeli.
 */
enum class PermissionCategory {
    SPECIAL_ACCESS,
    RUNTIME,
    SYSTEM_RESTRICTED,
    DEVICE_ADMIN
}

enum class PermissionState {
    GRANTED,
    DENIED,
    NOT_AVAILABLE
}

data class PermissionItem(
    val id: String,
    val name: String,
    val description: String,
    val category: PermissionCategory,
    val status: PermissionState,
    val intentAction: String?,
    val canRequest: Boolean
)

/**
 * Ayar ekranı ve gizli aktivite modeli.
 */
enum class SettingsCategory {
    STANDARD,
    TV_SYSTEM,
    VENDOR_HIDDEN,
    ENGINEERING
}

data class SettingsTarget(
    val id: String,
    val title: String,
    val category: SettingsCategory,
    val description: String,
    val intentAction: String,
    val targetPackage: String? = null,
    val targetActivity: String? = null,
    val isResolvable: Boolean = false,
    val resolvedComponent: String? = null,
    val isVendorOrHidden: Boolean = false
)

/**
 * Televizyon özelliği sınıflandırması.
 */
enum class TvFeatureClassification {
    ACCESSIBLE,            // Şu anda doğrudan erişilebilir ve kullanılabilir
    HIDDEN_EXPOSED,        // Gizli sistem menüsü / parametresi ortaya çıkarıldı
    REQUIRES_PERM,         // Donanım/OS destekliyor ancak özel izin gerektiriyor
    FIRMWARE_LOCKED,       // Whale OS / Üretici yazılımı tarafından kilitli
    HARDWARE_UNSUPPORTED,  // Donanım düzeyinde bulunmuyor
    UNKNOWN                // Durum doğrulanamadı
}

data class TvFeatureItem(
    val id: String,
    val name: String,
    val category: String, // Görüntü, Ses, Ağ, Sistem, Girişler
    val classification: TvFeatureClassification,
    val currentValue: String,
    val hardwareStatus: String,
    val firmwareStatus: String,
    val requiredPermission: String? = null,
    val actionLabel: String? = null,
    val actionId: String? = null
)

/**
 * Yetki seviyesi ve çalışma modu modeli.
 */
data class PrivilegeInfo(
    val isStandardApp: Boolean,
    val isDeviceOwner: Boolean,
    val isProfileOwner: Boolean,
    val isSystemApp: Boolean,
    val isPrivilegedApp: Boolean,
    val hasWriteSettings: Boolean,
    val hasUsageStats: Boolean,
    val hasOverlay: Boolean,
    val appPackageName: String,
    val appSigner: String,
    val adbOwnerCommand: String,
    val adbGrantCommands: List<String>
)

/**
 * Kullanıcı yetki seviyesi sınıflandırması.
 */
enum class UserExecutionLevel(val label: String, val description: String) {
    NORMAL_USER("Normal Kullanıcı", "Sıradan 3. parti uygulama yetkisi. Temel izinler ve ayarları açma."),
    DEVICE_ADMIN("Cihaz Yöneticisi (Device Admin)", "Klasik BIND_DEVICE_ADMIN yetkisi. Ekran kilitleme, şifre kısıtlamaları."),
    DEVICE_OWNER("Cihaz Sahibi (Device Owner - FULL)", "Tam sistem yönetimi. Sessiz APK kurulumu, Kiosk modu, arka plan engelleme, izin zorlama."),
    SYSTEM_APP("Sistem / ROM Uygulaması", "/system/priv-app veya Whale OS platform anahtarı ile imzalanmış ROM seviyesi.")
}

/**
 * Device Owner uygunluk ve derinlemesine inceleme modeli.
 */
data class DeviceOwnerAnalysis(
    val currentLevel: UserExecutionLevel,
    val isDeviceOwner: Boolean,
    val isProfileOwner: Boolean,
    val isDeviceAdmin: Boolean,
    val isSystemApp: Boolean,
    val isPrivilegedApp: Boolean,
    val isProvisioned: Boolean,
    val userCount: Int,
    val accountCount: Int,
    val detectedAccountTypes: List<String>,
    val isDeviceOwnerEligible: Boolean,
    val blockers: List<String>,
    val dpmAdbCommand: String,
    val localLoopbackAdbGuide: String,
    val capabilitiesUnlocked: List<Pair<String, Boolean>>,
    val verificationLog: String
)

