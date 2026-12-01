package com.example.data.adb

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

class AdbClient(private val context: Context) {

    data class AdbExecutionResult(
        val isSuccess: Boolean,
        val output: String,
        val errorMessage: String? = null
    )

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

    suspend fun executeCommand(host: String, port: Int = 5555, command: String): AdbExecutionResult {
        return withContext(Dispatchers.IO) {
            var socket: Socket? = null
            try {
                socket = Socket()
                socket.connect(InetSocketAddress(host, port), 8000)
                socket.soTimeout = 12000

                val input = socket.getInputStream()
                val output = socket.getOutputStream()
                val keyPair = AdbKeyHelper.getOrCreateKeyPair(context)

                // 1. Send CNXN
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

                // 2. Read Response
                var response = AdbProtocol.readMessage(input)

                // Handle Auth if requested by device
                if (response.command == AdbProtocol.A_AUTH) {
                    if (response.arg0 == AdbProtocol.ADB_AUTH_TOKEN) {
                        val token = response.payload
                        // First attempt: try signed token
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
                            // Proceed to send public key
                        }

                        // If still demanding AUTH, send RSA Public Key (triggers TV authorization dialog)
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
                            // Device will show dialog on TV. Wait for user to click OK.
                            response = AdbProtocol.readMessage(input)
                        }
                    }
                }

                if (response.command != AdbProtocol.A_CNXN) {
                    return@withContext AdbExecutionResult(
                        isSuccess = false,
                        output = "",
                        errorMessage = "ADB Bağlantısı kurulamadı (Cihaz yanıtı: 0x${Integer.toHexString(response.command)}). TV ekranında 'USB hata ayıklamaya izin ver' uyarısını kumandayla onaylayın."
                    )
                }

                // 3. Open Shell Stream
                val localId = 1
                val shellPayload = "shell:$command\u0000".toByteArray(Charsets.UTF_8)
                AdbProtocol.writeMessage(
                    output,
                    AdbProtocol.AdbMessage(
                        command = AdbProtocol.A_OPEN,
                        arg0 = localId,
                        arg1 = 0,
                        payload = shellPayload
                    )
                )

                val openResponse = AdbProtocol.readMessage(input)
                if (openResponse.command != AdbProtocol.A_OKAY) {
                    return@withContext AdbExecutionResult(
                        isSuccess = false,
                        output = "",
                        errorMessage = "ADB Shell akışı açılamadı (Yanıt: 0x${Integer.toHexString(openResponse.command)})"
                    )
                }

                val remoteId = openResponse.arg0
                val outputBuilder = StringBuilder()

                // 4. Read output data
                var streamActive = true
                var iterations = 0
                while (streamActive && iterations < 150) {
                    iterations++
                    val msg = try {
                        AdbProtocol.readMessage(input)
                    } catch (_: java.io.EOFException) {
                        break
                    }

                    when (msg.command) {
                        AdbProtocol.A_WRTE -> {
                            val chunk = String(msg.payload, Charsets.UTF_8)
                            outputBuilder.append(chunk)
                            // Acknowledge chunk
                            AdbProtocol.writeMessage(
                                output,
                                AdbProtocol.AdbMessage(
                                    command = AdbProtocol.A_OKAY,
                                    arg0 = localId,
                                    arg1 = remoteId
                                )
                            )
                        }
                        AdbProtocol.A_CLSE -> {
                            // Shell finished
                            AdbProtocol.writeMessage(
                                output,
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
                    errorMessage = "Bağlantı Hatası: ${e.localizedMessage ?: "Hedef IP/Port yanıt vermiyor. TV ve cihazın aynı Wi-Fi/LAN ağında olduğundan ve port 5555'in açık olduğundan emin olun."}"
                )
            } finally {
                try {
                    socket?.close()
                } catch (_: Exception) {}
            }
        }
    }
}
