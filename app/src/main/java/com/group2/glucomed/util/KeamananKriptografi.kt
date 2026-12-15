package com.group2.glucomed.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object KeamananKriptografi {
    // Daftar hash kode aktivasi resmi Pakar yang ditanam secara lokal
    private val KODE_AKTIVASI_PAKAR_RESMI = setOf("PAKAR-2026", "GM-PAKAR-01", "PAKAR-KLINIS")

    fun buatSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashSha256DenganSalt(teks: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest("$salt:$teks".toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun hashIdentitasPakar(kodeAktivasi: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val normalized = kodeAktivasi.trim().uppercase()
        val hashBytes = digest.digest("GLUCOMED_PAKAR:$normalized".toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun validasiKodeAktivasiPakar(kode: String): Boolean =
        KODE_AKTIVASI_PAKAR_RESMI.contains(kode.trim().uppercase())
}
