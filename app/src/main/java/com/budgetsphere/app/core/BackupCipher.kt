package com.budgetsphere.app.core

import java.io.*
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Versioned, bounded PBKDF2-SHA256 + AES-256-GCM envelope. Header is authenticated. */
class BackupCipher {
    companion object {
        const val MAX_BYTES = 80 * 1024 * 1024
        private const val ITERATIONS = 600000
    }

    fun encrypt(plaintext: ByteArray, passphrase: CharArray): ByteArray {
        val output = ByteArrayOutputStream(plaintext.size + 72)
        encryptTo(plaintext, output, passphrase)
        return output.toByteArray()
    }

    fun decrypt(encrypted: ByteArray, passphrase: CharArray): ByteArray {
        val output = ByteArrayOutputStream(encrypted.size)
        decryptTo(ByteArrayInputStream(encrypted), output, passphrase)
        return output.toByteArray()
    }

    /** Encrypts without creating a second full-size ciphertext in memory. */
    fun encryptTo(plaintext: ByteArray, output: OutputStream, passphrase: CharArray) {
        try {
            require(passphrase.size in 12..256) { "Use a backup passphrase with 12–256 characters" }
            require(plaintext.size <= MAX_BYTES)
            val random = SecureRandom()
            val salt = ByteArray(32).also(random::nextBytes)
            val nonce = ByteArray(12).also(random::nextBytes)
            val header = header(salt, nonce)
            val key = PasswordHasher().derive(passphrase, salt, ITERATIONS)
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.ENCRYPT_MODE,
                    SecretKeySpec(key, "AES"),
                    GCMParameterSpec(128, nonce),
                )
                cipher.updateAAD(header)
                output.write(header)
                var offset = 0
                while (offset < plaintext.size) {
                    val end = minOf(offset + 8192, plaintext.size)
                    cipher.update(plaintext, offset, end - offset)?.let(output::write)
                    offset = end
                }
                cipher.doFinal()?.let(output::write)
            } finally {
                key.fill(0)
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    /** Decrypts into a temporary destination so ciphertext and plaintext need not coexist in RAM. */
    fun decryptTo(input: InputStream, output: OutputStream, passphrase: CharArray) {
        try {
            require(passphrase.size in 12..256)
            val header = ByteArray(56).also { readFullyBounded(input, it) }
            require(String(header, 0, 4, Charsets.US_ASCII) == "BSPH") {
                "Unsupported backup format"
            }
            val headerInput = DataInputStream(ByteArrayInputStream(header))
            headerInput.skipBytes(4)
            require(headerInput.readInt() == 1) { "Unsupported backup format" }
            val iterations = headerInput.readInt()
            require(iterations == ITERATIONS) { "Unsupported backup key settings" }
            val salt = ByteArray(32).also(headerInput::readFully)
            val nonce = ByteArray(12).also(headerInput::readFully)
            val key = PasswordHasher().derive(passphrase, salt, iterations)
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    SecretKeySpec(key, "AES"),
                    GCMParameterSpec(128, nonce),
                )
                cipher.updateAAD(header)
                val buffer = ByteArray(8192)
                var total = header.size
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_BYTES + 72) { "Invalid or oversized backup" }
                    cipher.update(buffer, 0, count)?.let(output::write)
                }
                require(total >= 72) { "Invalid or truncated backup" }
                cipher.doFinal()?.let(output::write)
            } finally {
                key.fill(0)
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    private fun header(salt: ByteArray, nonce: ByteArray): ByteArray =
        ByteArrayOutputStream(56).also {
            DataOutputStream(it).use { out ->
                out.writeBytes("BSPH")
                out.writeInt(1)
                out.writeInt(ITERATIONS)
                out.write(salt)
                out.write(nonce)
            }
        }.toByteArray()

    private fun readFullyBounded(input: InputStream, bytes: ByteArray) {
        var offset = 0
        while (offset < bytes.size) {
            val count = input.read(bytes, offset, bytes.size - offset)
            require(count >= 0) { "Invalid or truncated backup" }
            offset += count
        }
    }
}
