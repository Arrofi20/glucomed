package com.group2.glucomed.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object KeamananKriptografi {

    // Disimpan dalam bentuk Hash SHA-256 agar tidak terbaca di repositori Public
    private val HASH_KODE_AKTIVASI_PAKAR = setOf(
        "ba367343286dee959b416992e6684849b942b77120647559b300503474bbb6de",
        "42eacb2f83fc4731940e8601535c27fc191e5da5d45036a42294f7cfe7faaeab",
        "5edf34484460ed27b7457cb3fbc8f87880a549167c263f2ecc6670b688200b73"
    )

    /**
     * Menghasilkan salt acak 16-byte dalam format Base64 untuk setiap akun pengguna.
     */
    fun buatSalt(): String {
        val random = SecureRandom()
        val saltBytes = ByteArray(16)
        random.nextBytes(saltBytes)
        return Base64.getEncoder().encodeToString(saltBytes)
    }

    /**
     * Menghitung nilai hash SHA-256 dari teks mentah (mengembalikan hex 64 karakter).
     */
    fun hashSha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Menghitung hash SHA-256 yang digabungkan dengan salt (untuk kata sandi & PIN 6 digit).
     */
    fun hashDenganSalt(input: String, salt: String): String {
        return hashSha256("$salt:$input")
    }

    /**
     * Memverifikasi apakah input pengguna cocok dengan hash tersimpan di database.
     */
    fun verifikasiHash(input: String, salt: String, hashTersimpan: String): Boolean {
        if (input.isBlank() || salt.isBlank() || hashTersimpan.isBlank()) return false
        val hashHasil = hashDenganSalt(input, salt)
        return MessageDigest.isEqual(
            hashHasil.toByteArray(Charsets.UTF_8),
            hashTersimpan.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Memvalidasi kode aktivasi Pakar dengan mencocokkan nilai hash SHA-256 input.
     */
    fun validasiKodeAktivasiPakar(kodeInput: String): Boolean {
        val normalisasi = kodeInput.trim().uppercase()
        if (normalisasi.isEmpty()) return false
        val hashInput = hashSha256(normalisasi)
        return hashInput in HASH_KODE_AKTIVASI_PAKAR
    }
}