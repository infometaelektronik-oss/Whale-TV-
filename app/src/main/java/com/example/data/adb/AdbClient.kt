package com.example.data.adb

import android.content.Context
import com.example.model.DiscoveredAdbDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AdbClient(private val context: Context) {

    data class AdbExecutionResult(
        val isSuccess: Boolean,
        val output: String,
        val errorMessage: String? = null
    )

    private class AdbSession(
        val socket: Socket,
        val input: InputStream,
        val output: OutputStream
    ) : AutoCloseable {
        override fun close() {
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }

    fun getLocalDeviceIp(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            var candidateIp = "127.0.0.1"
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        if (iface.name.contains("wlan") || iface.name.contains("eth")) {
                            return host
                        }
                        candidateIp = host
                    }
                }
            }
            candidateIp
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }

    suspend fun scanLanForAdbDevices(port: Int = 5555): List<DiscoveredAdbDevice> = withContext(Dispatchers.IO) {
        if (port !in 1..65535) return@withContext emptyList()

        val targets = linkedSetOf("127.0.0.1")
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val parts = ip.split('.')
                        if (parts.size == 4) {
                            val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
                            for (hostOctet in 1..254) {
                                targets.add("$prefix.$hostOctet")
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        val semaphore = Semaphore(28)
        coroutineScope {
            targets.map { ip ->
                async {
                    semaphore.withPermit {
                        if (isPortOpen(ip, port, timeoutMs = 320)) {
                            val label = if (ip == "127.0.0.1") {
                                "Yerel Cihaz (Loopback TV)"
                            } else {
                                val resolved = try {
                                    InetAddress.getByName(ip).hostName
                                } catch (_: Exception) {
                                    ip
                                }
                                if (resolved.isNotBlank() && resolved != ip) {
                                    "$resolved ($ip)"
                                } else {
                                    "Ağ Android TV / Box ($ip)"
                                }
                            }
                            DiscoveredAdbDevice(
                                ip = ip,
                                port = port,
                                hostLabel = label,
                                isLoopback = ip == "127.0.0.1"
                            )
                        } else {
                            null
                        }
                    }
                }
            }.awaitAll().filterNotNull().sortedWith(
                compareByDescending<DiscoveredAdbDevice> { it.isLoopback }.thenBy { it.ip }
            )
        }
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { s ->
                s.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun testConnection(host: String, port: Int = 5555): AdbExecutionResult {
        val res = executeCommand(
            host,
            port,
            "echo MODEL:$(getprop ro.product.model) | echo ANDROID:$(getprop ro.build.version.release) | echo SDK:$(getprop ro.build.version.sdk)"
        )
        return if (res.isSuccess) {
            AdbExecutionResult(
                isSuccess = true,
                output = "Bağlantı Başarılı ($host:$port)\n${res.output}"
            )
        } else {
            res
        }
    }

    private fun openAuthenticatedSession(cleanHost: String, port: Int): Result<AdbSession> {
        var socket: Socket? = null
        return try {
            socket = Socket()
            socket.connect(InetSocketAddress(cleanHost, port), 8000)
            socket.soTimeout = 25000

            val input = socket.getInputStream()
            val output = socket.getOutputStream()
            val keyPair = AdbKeyHelper.getOrCreateKeyPair(context)

            val cnxnPayload = "host::WhaleOSControl\u0000".toByteArray(Charsets.UTF_8)
            AdbProtocol.writeMessage(
                output,
                AdbProtocol.AdbMessage(
                    command = AdbProtocol.A_CNXN,
                    arg0 = AdbProtocol.A_VERSION,
                    arg1 = AdbProtocol.MAX_DATA,
                    payload = cnxnPayload
                )
            )

            var response = AdbProtocol.readMessage(input)
            if (response.command == AdbProtocol.A_AUTH && response.arg0 == AdbProtocol.ADB_AUTH_TOKEN) {
                val token = response.payload
                try {
                    val signature = AdbKeyHelper.signToken(token, keyPair)
                    AdbProtocol.writeMessage(
                        output,
                        AdbProtocol.AdbMessage(
                            command = AdbProtocol.A_AUTH,
                            arg0 = AdbProtocol.ADB_AUTH_SIGNATURE,
                            arg1 = 0,
                            payload = signature
                        )
                    )
                    response = AdbProtocol.readMessage(input)
                } catch (_: Exception) {
                }

                if (response.command == AdbProtocol.A_AUTH) {
                    val pubPayload = AdbKeyHelper.getPublicKeyPayload(keyPair)
                    AdbProtocol.writeMessage(
                        output,
                        AdbProtocol.AdbMessage(
                            command = AdbProtocol.A_AUTH,
                            arg0 = AdbProtocol.ADB_AUTH_RSAPUBLICKEY,
                            arg1 = 0,
                            payload = pubPayload
                        )
                    )
                    response = AdbProtocol.readMessage(input)
                }
            }

            if (response.command != AdbProtocol.A_CNXN) {
                socket.close()
                return Result.failure(
                    Exception(
                        "ADB Bağlantısı reddedildi (0x${Integer.toHexString(response.command)}). " +
                            "TV ekranında 'USB hata ayıklamaya izin ver' penceresini kumandayla onaylayın."
                    )
                )
            }

            Result.success(AdbSession(socket, input, output))
        } catch (e: Exception) {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
            Result.failure(
                Exception(
                    "Bağlantı Hatası: ${e.localizedMessage ?: "Hedef IP/Port yanıt vermiyor ($cleanHost:$port)."}"
                )
            )
        }
    }

    suspend fun executeCommand(host: String, port: Int = 5555, command: String): AdbExecutionResult {
        return withContext(Dispatchers.IO) {
            val cleanHost = host.trim()
            if (cleanHost.isEmpty()) {
                return@withContext AdbExecutionResult(
                    isSuccess = false,
                    output = "",
                    errorMessage = "Geçersiz IP adresi. Lütfen TV IP adresini veya 127.0.0.1 girin."
                )
            }
            if (port !in 1..65535) {
                return@withContext AdbExecutionResult(
                    isSuccess = false,
                    output = "",
                    errorMessage = "Geçersiz port numarası ($port). Varsayılan ADB portu 5555'tir."
                )
            }

            val session = openAuthenticatedSession(cleanHost, port).getOrElse { err ->
                return@withContext AdbExecutionResult(
                    isSuccess = false,
                    output = "",
                    errorMessage = err.message
                )
            }

            session.use { s ->
                try {
                    val localId = 1
                    val shellPayload = "shell:$command\u0000".toByteArray(Charsets.UTF_8)
                    AdbProtocol.writeMessage(
                        s.output,
                        AdbProtocol.AdbMessage(
                            command = AdbProtocol.A_OPEN,
                            arg0 = localId,
                            arg1 = 0,
                            payload = shellPayload
                        )
                    )

                    val openResponse = AdbProtocol.readMessage(s.input)
                    if (openResponse.command != AdbProtocol.A_OKAY) {
                        return@withContext AdbExecutionResult(
                            isSuccess = false,
                            output = "",
                            errorMessage = "ADB Shell akışı açılamadı (Yanıt: 0x${Integer.toHexString(openResponse.command)})"
                        )
                    }

                    val remoteId = openResponse.arg0
                    val outputBuilder = StringBuilder()

                    var streamActive = true
                    var iterations = 0
                    while (streamActive && iterations < 2500) {
                        iterations++
                        val msg = try {
                            AdbProtocol.readMessage(s.input)
                        } catch (_: java.io.EOFException) {
                            break
                        }

                        when (msg.command) {
                            AdbProtocol.A_WRTE -> {
                                outputBuilder.append(String(msg.payload, Charsets.UTF_8))
                                AdbProtocol.writeMessage(
                                    s.output,
                                    AdbProtocol.AdbMessage(
                                        command = AdbProtocol.A_OKAY,
                                        arg0 = localId,
                                        arg1 = remoteId
                                    )
                                )
                            }
                            AdbProtocol.A_OKAY -> {
                                // Ek akış kontrol paketi, görmezden gel
                            }
                            AdbProtocol.A_CLSE -> {
                                AdbProtocol.writeMessage(
                                    s.output,
                                    AdbProtocol.AdbMessage(
                                        command = AdbProtocol.A_CLSE,
                                        arg0 = localId,
                                        arg1 = remoteId
                                    )
                                )
                                streamActive = false
                            }
                        }
                    }

                    val fullOutput = outputBuilder.toString().trim()
                    AdbExecutionResult(
                        isSuccess = true,
                        output = if (fullOutput.isEmpty()) "[Komut başarıyla çalıştırıldı (çıktı boş)]" else fullOutput
                    )
                } catch (e: Exception) {
                    AdbExecutionResult(
                        isSuccess = false,
                        output = "",
                        errorMessage = "Shell İletişim Hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}"
                    )
                }
            }
        }
    }

    suspend fun pushFileAndInstallApk(
        host: String,
        port: Int = 5555,
        apkFileName: String,
        inputStreamProvider: () -> InputStream?,
        onProgress: (String) -> Unit
    ): AdbExecutionResult = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty() || port !in 1..65535) {
            return@withContext AdbExecutionResult(false, "", "Geçersiz hedef TV IP/Port.")
        }

        val safeName = apkFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
        val remoteApkPath = "/data/local/tmp/$safeName"

        val inputStream = inputStreamProvider()
            ?: return@withContext AdbExecutionResult(false, "", "Seçilen APK dosyası açılamadı.")

        onProgress("TV'ye ADB SYNC bağlantısı kuruluyor...")
        val pushRes = inputStream.use { stream ->
            pushStreamViaSync(cleanHost, port, stream, remoteApkPath, onProgress)
        }
        if (!pushRes.isSuccess) {
            return@withContext pushRes
        }

        onProgress("APK hedef cihaza aktarıldı. 'pm install' çalıştırılıyor...")
        val installRes = executeCommand(
            cleanHost,
            port,
            "pm install -r -d \"$remoteApkPath\" ; rm -f \"$remoteApkPath\""
        )
        if (installRes.isSuccess && installRes.output.contains("Success", ignoreCase = true)) {
            AdbExecutionResult(true, "APK Kurulumu Başarılı ($safeName):\n${installRes.output}")
        } else if (installRes.isSuccess) {
            AdbExecutionResult(
                isSuccess = !installRes.output.contains("Failure", ignoreCase = true),
                output = "Kurulum Yanıtı ($safeName):\n${installRes.output}",
                errorMessage = if (installRes.output.contains("Failure", ignoreCase = true)) installRes.output else null
            )
        } else {
            installRes
        }
    }

    private fun pushStreamViaSync(
        cleanHost: String,
        port: Int,
        sourceStream: InputStream,
        remotePath: String,
        onProgress: (String) -> Unit
    ): AdbExecutionResult {
        val session = openAuthenticatedSession(cleanHost, port).getOrElse {
            return AdbExecutionResult(false, "", it.message)
        }

        return session.use { s ->
            try {
                s.socket.soTimeout = 45000
                val localId = 2
                AdbProtocol.writeMessage(
                    s.output,
                    AdbProtocol.AdbMessage(
                        command = AdbProtocol.A_OPEN,
                        arg0 = localId,
                        arg1 = 0,
                        payload = "sync:\u0000".toByteArray(Charsets.UTF_8)
                    )
                )

                val openResp = AdbProtocol.readMessage(s.input)
                if (openResp.command != AdbProtocol.A_OKAY) {
                    return AdbExecutionResult(false, "", "ADB SYNC akışı açılamadı.")
                }
                val remoteId = openResp.arg0

                fun writeSyncPacket(bytes: ByteArray) {
                    AdbProtocol.writeMessage(
                        s.output,
                        AdbProtocol.AdbMessage(
                            command = AdbProtocol.A_WRTE,
                            arg0 = localId,
                            arg1 = remoteId,
                            payload = bytes
                        )
                    )
                    while (true) {
                        val ack = AdbProtocol.readMessage(s.input)
                        if (ack.command == AdbProtocol.A_OKAY) break
                        if (ack.command == AdbProtocol.A_CLSE) {
                            throw IllegalStateException("Cihaz SYNC akışını erken kapattı.")
                        }
                    }
                }

                // 1. SEND + mode
                val sendTarget = "$remotePath,0644".toByteArray(Charsets.UTF_8)
                val sendHeader = ByteBuffer.allocate(8 + sendTarget.size).order(ByteOrder.LITTLE_ENDIAN)
                sendHeader.put("SEND".toByteArray(Charsets.US_ASCII))
                sendHeader.putInt(sendTarget.size)
                sendHeader.put(sendTarget)
                writeSyncPacket(sendHeader.array())

                // 2. DATA chunks (her biri 4096'dan küçük kalacak şekilde 3900 bayt)
                val buffer = ByteArray(3900)
                var totalBytes = 0L
                var lastReportedMb = -1L
                while (true) {
                    val read = sourceStream.read(buffer)
                    if (read <= 0) break
                    val dataPacket = ByteBuffer.allocate(8 + read).order(ByteOrder.LITTLE_ENDIAN)
                    dataPacket.put("DATA".toByteArray(Charsets.US_ASCII))
                    dataPacket.putInt(read)
                    dataPacket.put(buffer, 0, read)
                    writeSyncPacket(dataPacket.array())

                    totalBytes += read
                    val mb = totalBytes / (1024 * 1024)
                    if (mb > lastReportedMb) {
                        lastReportedMb = mb
                        onProgress("APK aktarılıyor: $mb MB gönderildi...")
                    }
                }

                // 3. DONE + timestamp
                val doneHeader = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                doneHeader.put("DONE".toByteArray(Charsets.US_ASCII))
                doneHeader.putInt((System.currentTimeMillis() / 1000L).toInt())
                writeSyncPacket(doneHeader.array())

                // 4. Sync sonucunu oku ("OKAY" veya "FAIL")
                val statusBuf = ByteArrayOutputStream()
                var replyReceived = false
                while (!replyReceived) {
                    val msg = AdbProtocol.readMessage(s.input)
                    when (msg.command) {
                        AdbProtocol.A_WRTE -> {
                            statusBuf.write(msg.payload)
                            AdbProtocol.writeMessage(
                                s.output,
                                AdbProtocol.AdbMessage(AdbProtocol.A_OKAY, localId, remoteId)
                            )
                            val raw = statusBuf.toByteArray()
                            if (raw.size >= 8) {
                                val tag = String(raw, 0, 4, Charsets.US_ASCII)
                                val len = ByteBuffer.wrap(raw, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                                if (tag == "OKAY") {
                                    replyReceived = true
                                } else if (tag == "FAIL" && raw.size >= 8 + len) {
                                    val errTxt = String(raw, 8, len, Charsets.UTF_8)
                                    return AdbExecutionResult(false, "", "SYNC Hatası: $errTxt")
                                }
                            }
                        }
                        AdbProtocol.A_CLSE -> replyReceived = true
                    }
                }

                AdbProtocol.writeMessage(
                    s.output,
                    AdbProtocol.AdbMessage(AdbProtocol.A_CLSE, localId, remoteId)
                )
                AdbExecutionResult(true, "Aktarım tamamlandı ($totalBytes bayt).")
            } catch (e: Exception) {
                AdbExecutionResult(false, "", "APK Aktarım Hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
            }
        }
    }

    suspend fun backupAppApk(
        host: String,
        port: Int = 5555,
        packageName: String,
        outputStream: OutputStream,
        onProgress: (String) -> Unit
    ): AdbExecutionResult = withContext(Dispatchers.IO) {
        val cleanPkg = packageName.trim()
        if (!Regex("^[a-zA-Z0-9._]+$").matches(cleanPkg)) {
            return@withContext AdbExecutionResult(false, "", "Geçersiz paket adı: $cleanPkg")
        }

        onProgress("Hedef TV'de APK yolu aranıyor ($cleanPkg)...")
        val pathRes = executeCommand(host, port, "pm path $cleanPkg")
        if (!pathRes.isSuccess) return@withContext pathRes

        val remoteApkPath = pathRes.output.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("package:") }
            ?.removePrefix("package:")
            ?.trim()

        if (remoteApkPath.isNullOrBlank()) {
            return@withContext AdbExecutionResult(false, "", "'$cleanPkg' için APK yolu bulunamadı:\n${pathRes.output}")
        }

        onProgress("APK yedekleniyor: $remoteApkPath")
        pullRemoteFile(host, port, remoteApkPath, outputStream, onProgress)
    }

    suspend fun captureScreenshot(
        host: String,
        port: Int = 5555,
        outputStream: OutputStream,
        onProgress: (String) -> Unit
    ): AdbExecutionResult = withContext(Dispatchers.IO) {
        val remoteShot = "/data/local/tmp/whale_tv_shot.png"
        onProgress("TV ekran görüntüsü alınıyor...")
        val shotRes = executeCommand(host, port, "screencap -p $remoteShot")
        if (!shotRes.isSuccess) return@withContext shotRes

        onProgress("Ekran görüntüsü indiriliyor...")
        val pullRes = pullRemoteFile(host, port, remoteShot, outputStream, onProgress)
        executeCommand(host, port, "rm -f $remoteShot")
        pullRes
    }

    suspend fun pullRemoteFile(
        host: String,
        port: Int = 5555,
        remotePath: String,
        targetOutputStream: OutputStream,
        onProgress: (String) -> Unit
    ): AdbExecutionResult = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        val session = openAuthenticatedSession(cleanHost, port).getOrElse {
            return@withContext AdbExecutionResult(false, "", it.message)
        }

        session.use { s ->
            try {
                s.socket.soTimeout = 45000
                val localId = 3
                AdbProtocol.writeMessage(
                    s.output,
                    AdbProtocol.AdbMessage(
                        command = AdbProtocol.A_OPEN,
                        arg0 = localId,
                        arg1 = 0,
                        payload = "sync:\u0000".toByteArray(Charsets.UTF_8)
                    )
                )

                val openResp = AdbProtocol.readMessage(s.input)
                if (openResp.command != AdbProtocol.A_OKAY) {
                    return@withContext AdbExecutionResult(false, "", "ADB RECV kanalı açılamadı.")
                }
                val remoteId = openResp.arg0

                val pathBytes = remotePath.toByteArray(Charsets.UTF_8)
                val recvHeader = ByteBuffer.allocate(8 + pathBytes.size).order(ByteOrder.LITTLE_ENDIAN)
                recvHeader.put("RECV".toByteArray(Charsets.US_ASCII))
                recvHeader.putInt(pathBytes.size)
                recvHeader.put(pathBytes)
                AdbProtocol.writeMessage(
                    s.output,
                    AdbProtocol.AdbMessage(
                        command = AdbProtocol.A_WRTE,
                        arg0 = localId,
                        arg1 = remoteId,
                        payload = recvHeader.array()
                    )
                )

                val incoming = ByteArrayOutputStream()
                var readOffset = 0
                var totalPulled = 0L
                var done = false

                fun available(): Int = incoming.size() - readOffset
                fun compactIfNeeded() {
                    if (readOffset > 65536) {
                        val all = incoming.toByteArray()
                        val remaining = all.copyOfRange(readOffset, all.size)
                        incoming.reset()
                        incoming.write(remaining)
                        readOffset = 0
                    }
                }

                fun ensureBytes(needed: Int): Boolean {
                    while (available() < needed) {
                        val msg = try {
                            AdbProtocol.readMessage(s.input)
                        } catch (_: java.io.EOFException) {
                            return false
                        }
                        when (msg.command) {
                            AdbProtocol.A_OKAY -> Unit
                            AdbProtocol.A_WRTE -> {
                                incoming.write(msg.payload)
                                AdbProtocol.writeMessage(
                                    s.output,
                                    AdbProtocol.AdbMessage(AdbProtocol.A_OKAY, localId, remoteId)
                                )
                            }
                            AdbProtocol.A_CLSE -> return available() >= needed
                        }
                    }
                    return true
                }

                while (!done) {
                    if (!ensureBytes(8)) break
                    val all = incoming.toByteArray()
                    val tag = String(all, readOffset, 4, Charsets.US_ASCII)
                    val len = ByteBuffer.wrap(all, readOffset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                    readOffset += 8

                    when (tag) {
                        "DATA" -> {
                            if (len < 0 || !ensureBytes(len)) {
                                return@withContext AdbExecutionResult(false, "", "Eksik SYNC veri paketi.")
                            }
                            val latest = incoming.toByteArray()
                            targetOutputStream.write(latest, readOffset, len)
                            readOffset += len
                            totalPulled += len
                            compactIfNeeded()
                            if (totalPulled % (512 * 1024) < len) {
                                onProgress("İndiriliyor: ${totalPulled / 1024} KB...")
                            }
                        }
                        "DONE" -> {
                            done = true
                        }
                        "FAIL" -> {
                            val errMsg = if (len > 0 && ensureBytes(len)) {
                                val latest = incoming.toByteArray()
                                String(latest, readOffset, len, Charsets.UTF_8)
                            } else {
                                "Uzak dosya okunamadı."
                            }
                            return@withContext AdbExecutionResult(false, "", "ADB RECV Hatası: $errMsg")
                        }
                        else -> {
                            return@withContext AdbExecutionResult(false, "", "Beklenmeyen SYNC yanıtı: $tag")
                        }
                    }
                }

                targetOutputStream.flush()
                AdbProtocol.writeMessage(s.output, AdbProtocol.AdbMessage(AdbProtocol.A_CLSE, localId, remoteId))
                AdbExecutionResult(true, "Başarıyla indirildi ($totalPulled bayt): $remotePath")
            } catch (e: Exception) {
                AdbExecutionResult(false, "", "İndirme Hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}")
            }
        }
    }
}
