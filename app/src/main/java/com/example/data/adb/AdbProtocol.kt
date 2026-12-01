package com.example.data.adb

import android.content.Context
import android.util.Base64
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

object AdbProtocol {
    const val A_SYNC = 0x434e5953
    const val A_CNXN = 0x4e584e43
    const val A_OPEN = 0x4e45504f
    const val A_OKAY = 0x59414b4f
    const val A_CLSE = 0x45534c43
    const val A_WRTE = 0x45545257
    const val A_AUTH = 0x48545541

    const val A_VERSION = 0x01000000
    const val MAX_DATA = 4096

    const val ADB_AUTH_TOKEN = 1
    const val ADB_AUTH_SIGNATURE = 2
    const val ADB_AUTH_RSAPUBLICKEY = 3

    fun writeMessage(output: OutputStream, message: AdbMessage) {
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        header.putInt(message.command)
        header.putInt(message.arg0)
        header.putInt(message.arg1)
        header.putInt(message.payload.size)
        header.putInt(calculateChecksum(message.payload))
        header.putInt(message.command xor -1)

        output.write(header.array())
        if (message.payload.isNotEmpty()) {
            output.write(message.payload)
        }
        output.flush()
    }

    fun readMessage(input: InputStream): AdbMessage {
        val headerBytes = ByteArray(24)
        readFully(input, headerBytes)

        val header = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
        val command = header.int
        val arg0 = header.int
        val arg1 = header.int
        val dataLength = header.int
        val dataCheck = header.int
        val magic = header.int

        if (command != (magic xor -1)) {
            throw IllegalStateException("Geçersiz ADB Paket Başlığı: magic uyumsuzluğu")
        }

        if (dataLength < 0 || dataLength > 1024 * 1024) {
            throw IllegalStateException("Geçersiz ADB veri uzunluğu: $dataLength")
        }

        val payload = if (dataLength > 0) {
            val data = ByteArray(dataLength)
            readFully(input, data)
            val computedCheck = calculateChecksum(data)
            if (computedCheck != dataCheck) {
                throw IllegalStateException("ADB Sağlama (Checksum) Hatası")
            }
            data
        } else {
            ByteArray(0)
        }

        return AdbMessage(command, arg0, arg1, payload)
    }

    private fun readFully(input: InputStream, buffer: ByteArray) {
        var bytesRead = 0
        while (bytesRead < buffer.size) {
            val count = input.read(buffer, bytesRead, buffer.size - bytesRead)
            if (count < 0) {
                throw java.io.EOFException("ADB Soket bağlantısı beklenmedik şekilde kesildi")
            }
            bytesRead += count
        }
    }

    fun calculateChecksum(data: ByteArray): Int {
        var sum = 0
        for (b in data) {
            sum += (b.toInt() and 0xFF)
        }
        return sum
    }

    data class AdbMessage(
        val command: Int,
        val arg0: Int,
        val arg1: Int,
        val payload: ByteArray = ByteArray(0)
    )
}

object AdbKeyHelper {
    private const val PREFS_NAME = "adb_key_prefs"
    private const val KEY_PRIV = "adb_rsa_private"
    private const val KEY_PUB = "adb_rsa_public"
    private const val KEY_BYTES = 256 // 2048-bit RSA
    private const val KEY_WORDS = KEY_BYTES / 4 // 64 words

    // Standard ASN.1 DigestInfo header for SHA-1 expected by Android adbd RSA_verify(NID_sha1, ...)
    private val SHA1_DIGEST_INFO_PREFIX = byteArrayOf(
        0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2B, 0x0E,
        0x03, 0x02, 0x1A, 0x05, 0x00, 0x04, 0x14
    )

    fun getOrCreateKeyPair(context: Context): KeyPair {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val privStr = prefs.getString(KEY_PRIV, null)
        val pubStr = prefs.getString(KEY_PUB, null)

        if (!privStr.isNullOrEmpty() && !pubStr.isNullOrEmpty()) {
            try {
                val kf = KeyFactory.getInstance("RSA")
                val privBytes = Base64.decode(privStr, Base64.NO_WRAP)
                val pubBytes = Base64.decode(pubStr, Base64.NO_WRAP)
                val privKey = kf.generatePrivate(PKCS8EncodedKeySpec(privBytes))
                val pubKey = kf.generatePublic(X509EncodedKeySpec(pubBytes))
                return KeyPair(pubKey, privKey)
            } catch (_: Exception) {
                // Restore failed, regenerate
            }
        }

        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val keyPair = kpg.generateKeyPair()

        val privEncoded = Base64.encodeToString(keyPair.private.encoded, Base64.NO_WRAP)
        val pubEncoded = Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP)

        prefs.edit()
            .putString(KEY_PRIV, privEncoded)
            .putString(KEY_PUB, pubEncoded)
            .apply()

        return keyPair
    }

    /**
     * Signs the 20-byte ADB challenge token with SHA-1 DigestInfo + PKCS#1 v1.5 padding
     * as expected by AOSP adbd (adb_auth_host / RSA_verify(NID_sha1)).
     */
    fun signToken(token: ByteArray, keyPair: KeyPair): ByteArray {
        val digestInfo = ByteArray(SHA1_DIGEST_INFO_PREFIX.size + token.size)
        System.arraycopy(SHA1_DIGEST_INFO_PREFIX, 0, digestInfo, 0, SHA1_DIGEST_INFO_PREFIX.size)
        System.arraycopy(token, 0, digestInfo, SHA1_DIGEST_INFO_PREFIX.size, token.size)

        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, keyPair.private)
        return cipher.doFinal(digestInfo)
    }

    /**
     * Encodes the RSA public key into Android AOSP RSAPublicKey 524-byte struct
     * (modulus_size_words, n0inv, little-endian modulus[256], little-endian rr[256], exponent),
     * then Base64-encodes it with " whalecontrol@sqtv\0".
     */
    fun getPublicKeyPayload(keyPair: KeyPair): ByteArray {
        val structBytes = encodeAndroidAdbPublicKey(keyPair.public as RSAPublicKey)
        val encodedKey = Base64.encodeToString(structBytes, Base64.NO_WRAP)
        val fullString = "$encodedKey whalecontrol@sqtv\u0000"
        return fullString.toByteArray(Charsets.UTF_8)
    }

    fun encodeAndroidAdbPublicKey(rsaPubKey: RSAPublicKey): ByteArray {
        val modulus = rsaPubKey.modulus
        val exponent = rsaPubKey.publicExponent

        val r32 = BigInteger.ONE.shiftLeft(32)
        val n0 = modulus.mod(r32)
        val n0Inv = r32.subtract(n0.modInverse(r32)).toLong()

        val r = BigInteger.ONE.shiftLeft(KEY_BYTES * 8)
        val rr = r.multiply(r).mod(modulus)

        val buffer = ByteBuffer.allocate(4 + 4 + KEY_BYTES + KEY_BYTES + 4)
            .order(ByteOrder.LITTLE_ENDIAN)

        buffer.putInt(KEY_WORDS)
        buffer.putInt(n0Inv.toInt())
        buffer.put(bigIntegerToLittleEndianPadded(modulus, KEY_BYTES))
        buffer.put(bigIntegerToLittleEndianPadded(rr, KEY_BYTES))
        buffer.putInt(exponent.toInt())

        return buffer.array()
    }

    private fun bigIntegerToLittleEndianPadded(value: BigInteger, length: Int): ByteArray {
        val out = ByteArray(length)
        val bigEndian = value.toByteArray()
        // Strip leading sign byte if present
        val start = if (bigEndian.size > 1 && bigEndian[0].toInt() == 0) 1 else 0
        val count = minOf(bigEndian.size - start, length)
        for (i in 0 until count) {
            out[i] = bigEndian[bigEndian.size - 1 - i]
        }
        return out
    }
}
