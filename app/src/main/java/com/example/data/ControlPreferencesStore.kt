package com.example.data

import android.content.Context
import com.example.model.DisplayProfile
import com.example.model.SavedTvDevice
import com.example.model.SettingsSnapshot
import org.json.JSONArray
import org.json.JSONObject

object ControlPreferencesStore {
    private const val PREFS_NAME = "whale_control_store"
    private const val KEY_LAST_IP = "last_adb_ip"
    private const val KEY_LAST_PORT = "last_adb_port"
    private const val KEY_SAVED_DEVICES = "saved_tv_devices"
    private const val KEY_DEBLOAT_HISTORY = "last_debloated_packages"
    private const val KEY_FAVORITE_MACROS = "favorite_adb_macros"
    private const val KEY_DISPLAY_PROFILES = "custom_display_profiles"
    private const val KEY_SETTINGS_SNAPSHOTS = "settings_snapshots"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastAdbEndpoint(context: Context): Pair<String?, String> {
        val p = prefs(context)
        return p.getString(KEY_LAST_IP, null) to (p.getString(KEY_LAST_PORT, "5555") ?: "5555")
    }

    fun saveLastAdbEndpoint(context: Context, ip: String, port: String) {
        prefs(context).edit()
            .putString(KEY_LAST_IP, ip.trim())
            .putString(KEY_LAST_PORT, port.trim().ifEmpty { "5555" })
            .apply()
    }

    fun loadSavedDevices(context: Context): List<SavedTvDevice> {
        val raw = prefs(context).getString(KEY_SAVED_DEVICES, null)
        if (raw.isNullOrBlank()) {
            return listOf(
                SavedTvDevice(
                    id = "default_loopback",
                    name = "Senna SQ80 TV (Yerel Loopback)",
                    ip = "127.0.0.1",
                    port = 5555,
                    lastConnectedMs = 0L
                )
            )
        }
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SavedTvDevice>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    SavedTvDevice(
                        id = obj.optString("id", "dev_$i"),
                        name = obj.optString("name", obj.optString("ip")),
                        ip = obj.optString("ip", "127.0.0.1"),
                        port = obj.optInt("port", 5555),
                        lastConnectedMs = obj.optLong("lastConnectedMs", 0L)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsertSavedDevice(context: Context, device: SavedTvDevice): List<SavedTvDevice> {
        val current = loadSavedDevices(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.ip == device.ip && it.port == device.port }
        if (existingIdx >= 0) {
            current[existingIdx] = device
        } else {
            current.add(0, device)
        }
        val trimmed = current.take(12)
        persistSavedDevices(context, trimmed)
        return trimmed
    }

    fun removeSavedDevice(context: Context, deviceId: String): List<SavedTvDevice> {
        val updated = loadSavedDevices(context).filterNot { it.id == deviceId }
        persistSavedDevices(context, updated)
        return updated
    }

    private fun persistSavedDevices(context: Context, list: List<SavedTvDevice>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("name", d.name)
                    put("ip", d.ip)
                    put("port", d.port)
                    put("lastConnectedMs", d.lastConnectedMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_SAVED_DEVICES, arr.toString()).apply()
    }

    fun recordDebloatedPackages(context: Context, packages: List<String>) {
        if (packages.isEmpty()) return
        val existing = loadDebloatHistory(context).toMutableSet()
        existing.addAll(packages)
        prefs(context).edit().putStringSet(KEY_DEBLOAT_HISTORY, existing).apply()
    }

    fun removeFromDebloatHistory(context: Context, packageName: String) {
        val existing = loadDebloatHistory(context).toMutableSet()
        existing.remove(packageName)
        prefs(context).edit().putStringSet(KEY_DEBLOAT_HISTORY, existing).apply()
    }

    fun clearDebloatHistory(context: Context) {
        prefs(context).edit().remove(KEY_DEBLOAT_HISTORY).apply()
    }

    fun loadDebloatHistory(context: Context): List<String> {
        return (prefs(context).getStringSet(KEY_DEBLOAT_HISTORY, emptySet()) ?: emptySet()).sorted()
    }

    fun loadFavoriteMacroIds(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_FAVORITE_MACROS, setOf("macro_meminfo", "macro_trim_cache"))
            ?: emptySet()
    }

    fun toggleFavoriteMacro(context: Context, macroId: String): Set<String> {
        val current = loadFavoriteMacroIds(context).toMutableSet()
        if (!current.add(macroId)) {
            current.remove(macroId)
        }
        prefs(context).edit().putStringSet(KEY_FAVORITE_MACROS, current).apply()
        return current
    }

    fun loadCustomDisplayProfiles(context: Context): List<DisplayProfile> {
        val raw = prefs(context).getString(KEY_DISPLAY_PROFILES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<DisplayProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val dpiVal = obj.optInt("dpi", -1)
                list.add(
                    DisplayProfile(
                        id = obj.optString("id", "custom_$i"),
                        title = obj.optString("title", "Özel Profil"),
                        description = obj.optString("description", "Kullanıcı tanımlı görüntü ve hız profili"),
                        dpi = if (dpiVal > 0) dpiVal else null,
                        animationScale = obj.optString("animationScale", "0.5"),
                        sleepTimeoutMs = obj.optLong("sleepTimeoutMs", 1800000L),
                        overscan = obj.optString("overscan", "0,0,0,0"),
                        applyOverscan = obj.optBoolean("applyOverscan", false),
                        isBuiltIn = false
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomDisplayProfile(context: Context, profile: DisplayProfile): List<DisplayProfile> {
        val current = loadCustomDisplayProfiles(context).filterNot { it.id == profile.id }.toMutableList()
        current.add(0, profile.copy(isBuiltIn = false))
        val arr = JSONArray()
        current.take(15).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("description", p.description)
                    put("dpi", p.dpi ?: -1)
                    put("animationScale", p.animationScale)
                    put("sleepTimeoutMs", p.sleepTimeoutMs)
                    put("overscan", p.overscan)
                    put("applyOverscan", p.applyOverscan)
                }
            )
        }
        prefs(context).edit().putString(KEY_DISPLAY_PROFILES, arr.toString()).apply()
        return current.take(15)
    }

    fun deleteCustomDisplayProfile(context: Context, id: String): List<DisplayProfile> {
        val remaining = loadCustomDisplayProfiles(context).filterNot { it.id == id }
        val arr = JSONArray()
        remaining.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("description", p.description)
                    put("dpi", p.dpi ?: -1)
                    put("animationScale", p.animationScale)
                    put("sleepTimeoutMs", p.sleepTimeoutMs)
                    put("overscan", p.overscan)
                    put("applyOverscan", p.applyOverscan)
                }
            )
        }
        prefs(context).edit().putString(KEY_DISPLAY_PROFILES, arr.toString()).apply()
        return remaining
    }

    fun loadSnapshots(context: Context): List<SettingsSnapshot> {
        val raw = prefs(context).getString(KEY_SETTINGS_SNAPSHOTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SettingsSnapshot>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    SettingsSnapshot(
                        id = obj.optString("id", "snap_$i"),
                        title = obj.optString("title", "Sistem Yedeği"),
                        createdAtFormatted = obj.optString("createdAtFormatted", ""),
                        targetDeviceLabel = obj.optString("targetDeviceLabel", "TV"),
                        globalValues = jsonToMap(obj.optJSONObject("globalValues")),
                        secureValues = jsonToMap(obj.optJSONObject("secureValues")),
                        systemValues = jsonToMap(obj.optJSONObject("systemValues"))
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSnapshot(context: Context, snapshot: SettingsSnapshot): List<SettingsSnapshot> {
        val current = loadSnapshots(context).filterNot { it.id == snapshot.id }.toMutableList()
        current.add(0, snapshot)
        val trimmed = current.take(10)
        persistSnapshots(context, trimmed)
        return trimmed
    }

    fun deleteSnapshot(context: Context, id: String): List<SettingsSnapshot> {
        val remaining = loadSnapshots(context).filterNot { it.id == id }
        persistSnapshots(context, remaining)
        return remaining
    }

    private fun persistSnapshots(context: Context, list: List<SettingsSnapshot>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("createdAtFormatted", s.createdAtFormatted)
                    put("targetDeviceLabel", s.targetDeviceLabel)
                    put("globalValues", mapToJson(s.globalValues))
                    put("secureValues", mapToJson(s.secureValues))
                    put("systemValues", mapToJson(s.systemValues))
                }
            )
        }
        prefs(context).edit().putString(KEY_SETTINGS_SNAPSHOTS, arr.toString()).apply()
    }

    private fun mapToJson(map: Map<String, String>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj
    }

    private fun jsonToMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val result = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            result[k] = obj.optString(k, "")
        }
        return result
    }
}
