package com.example.model

enum class DebloatSafetyLevel {
    SAFE_BLOAT,
    OPTIONAL_USER,
    CRITICAL_LOCKED
}

data class TvAppEntry(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val safetyLevel: DebloatSafetyLevel,
    val safetyReason: String
)

data class DebloatPreset(
    val id: String,
    val title: String,
    val description: String,
    val badge: String,
    val targetPackages: List<String>
)

data class SavedTvDevice(
    val id: String,
    val name: String,
    val ip: String,
    val port: Int = 5555,
    val lastConnectedMs: Long = 0L
)

data class DiscoveredAdbDevice(
    val ip: String,
    val port: Int = 5555,
    val hostLabel: String,
    val isLoopback: Boolean = false
)

data class DisplayProfile(
    val id: String,
    val title: String,
    val description: String,
    val dpi: Int?, // null = reset to default
    val animationScale: String,
    val sleepTimeoutMs: Long,
    val overscan: String = "0,0,0,0", // Android <= 10 TV Box only
    val applyOverscan: Boolean = false,
    val isBuiltIn: Boolean = false
)

data class AdbMacro(
    val id: String,
    val title: String,
    val category: String,
    val command: String,
    val description: String,
    val isFavorite: Boolean = false
)

data class SettingsSnapshot(
    val id: String,
    val title: String,
    val createdAtFormatted: String,
    val targetDeviceLabel: String,
    val globalValues: Map<String, String>,
    val secureValues: Map<String, String>,
    val systemValues: Map<String, String>
) {
    val totalKeys: Int get() = globalValues.size + secureValues.size + systemValues.size
}
