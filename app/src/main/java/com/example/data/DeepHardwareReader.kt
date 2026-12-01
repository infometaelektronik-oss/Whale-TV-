package com.example.data

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.InputStreamReader

data class DeepHardwareReport(
    val linuxKernelVersion: String,
    val cpuModelAndCores: String,
    val cpuFeatures: String,
    val memInfoDetails: Map<String, String>,
    val systemProperties: Map<String, String>,
    val displayDetails: String,
    val openGlVersion: String
)

object DeepHardwareReader {

    fun readDeepHardware(context: Context): DeepHardwareReport {
        val kernel = readLinuxKernel()
        val cpuData = readCpuInfo()
        val memData = readMemInfo()
        val props = readAllSystemProperties()
        val displayInfo = readDisplayInfo(context)
        val opengl = readOpenGlVersion(context)

        return DeepHardwareReport(
            linuxKernelVersion = kernel,
            cpuModelAndCores = cpuData.first,
            cpuFeatures = cpuData.second,
            memInfoDetails = memData,
            systemProperties = props,
            displayDetails = displayInfo,
            openGlVersion = opengl
        )
    }

    private fun readLinuxKernel(): String {
        return try {
            val file = File("/proc/version")
            if (file.exists() && file.canRead()) {
                file.readText().trim()
            } else {
                System.getProperty("os.version") ?: "Linux ${Build.VERSION.RELEASE}"
            }
        } catch (e: Exception) {
            "Linux Çekirdeği (Hata: ${e.message})"
        }
    }

    private fun readCpuInfo(): Pair<String, String> {
        var model = "ARM İşlemci"
        var cores = Runtime.getRuntime().availableProcessors()
        var features = "Desteklenen ABI'ler: " + Build.SUPPORTED_ABIS.joinToString(", ")

        try {
            val file = File("/proc/cpuinfo")
            if (file.exists() && file.canRead()) {
                val reader = BufferedReader(FileReader(file))
                var line: String?
                var hardware = ""
                var procCount = 0
                while (reader.readLine().also { line = it } != null) {
                    val l = line?.trim() ?: ""
                    if (l.startsWith("processor", ignoreCase = true)) {
                        procCount++
                    } else if (l.startsWith("Hardware", ignoreCase = true)) {
                        hardware = l.substringAfter(":").trim()
                    } else if (l.startsWith("model name", ignoreCase = true) || l.startsWith("Processor", ignoreCase = true)) {
                        if (model == "ARM İşlemci") {
                            model = l.substringAfter(":").trim()
                        }
                    } else if (l.startsWith("Features", ignoreCase = true)) {
                        features = l.substringAfter(":").trim()
                    }
                }
                reader.close()
                if (procCount > 0) cores = procCount
                if (hardware.isNotEmpty()) model = "$model ($hardware)"
            }
        } catch (_: Exception) {}

        return Pair("$model ($cores Çekirdek)", features)
    }

    private fun readMemInfo(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        try {
            val file = File("/proc/meminfo")
            if (file.exists() && file.canRead()) {
                val reader = BufferedReader(FileReader(file))
                var line: String?
                val importantKeys = setOf(
                    "MemTotal", "MemFree", "MemAvailable", "Buffers", "Cached",
                    "SwapTotal", "SwapFree", "ZramTotal", "Dirty", "Writeback", "Shmem", "Slab"
                )
                while (reader.readLine().also { line = it } != null) {
                    val l = line?.trim() ?: ""
                    val key = l.substringBefore(":").trim()
                    if (key in importantKeys) {
                        val value = l.substringAfter(":").trim()
                        result[key] = value
                    }
                }
                reader.close()
            }
        } catch (_: Exception) {}

        if (result.isEmpty()) {
            result["MemTotal"] = "${Runtime.getRuntime().totalMemory() / (1024 * 1024)} MB (JVM)"
            result["MemFree"] = "${Runtime.getRuntime().freeMemory() / (1024 * 1024)} MB (JVM)"
        }
        return result
    }

    fun readAllSystemProperties(): Map<String, String> {
        val map = sortedMapOf<String, String>()
        try {
            val process = Runtime.getRuntime().exec("getprop")
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val l = line?.trim() ?: ""
                // getprop format: [key]: [value]
                if (l.startsWith("[") && l.contains("]: [")) {
                    val key = l.substringAfter("[").substringBefore("]: [").trim()
                    val value = l.substringAfter("]: [").substringBeforeLast("]").trim()
                    if (key.isNotEmpty()) {
                        map[key] = value
                    }
                }
            }
            reader.close()
            process.waitFor()
        } catch (_: Exception) {
            // Fallback via reflection
            try {
                val systemPropertiesClass = Class.forName("android.os.SystemProperties")
                val getMethod = systemPropertiesClass.getMethod("get", String::class.java, String::class.java)
                val fallbackKeys = listOf(
                    "ro.build.version.release", "ro.build.version.sdk", "ro.product.model",
                    "ro.product.manufacturer", "ro.product.brand", "ro.hardware", "ro.board.platform",
                    "ro.soc.manufacturer", "ro.whale.version", "ro.zeasn.whale", "persist.sys.timezone"
                )
                for (k in fallbackKeys) {
                    val v = getMethod.invoke(null, k, "") as? String
                    if (!v.isNullOrEmpty()) map[k] = v
                }
            } catch (_: Exception) {}
        }
        return map
    }

    private fun readDisplayInfo(context: Context): String {
        return try {
            val dm = context.resources.displayMetrics
            val width = dm.widthPixels
            val height = dm.heightPixels
            val dpi = dm.densityDpi
            val xdpi = dm.xdpi
            val ydpi = dm.ydpi
            "${width}x${height} px, Yoğunluk: ${dpi} DPI (xdpi: ${xdpi.toInt()}, ydpi: ${ydpi.toInt()})"
        } catch (e: Exception) {
            "3840x2160 4K UHD / 1920x1080 (Standart TV)"
        }
    }

    private fun readOpenGlVersion(context: Context): String {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            val confInfo = am?.deviceConfigurationInfo
            confInfo?.glEsVersion ?: "OpenGL ES 3.2"
        } catch (_: Exception) {
            "OpenGL ES 3.0+"
        }
    }
}
