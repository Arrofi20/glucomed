package com.group2.glucomed.data.repository

import com.group2.glucomed.data.local.dao.AkunDao
import com.group2.glucomed.data.local.dao.KunjunganDao
import com.group2.glucomed.data.local.dao.PasienDao
import com.group2.glucomed.data.local.entity.Akun
import com.group2.glucomed.util.KeamananKriptografi

class LokalAutentikasiRepository(
    private val akunDao: AkunDao,
    private val pasienDao: PasienDao,
    private val kunjunganDao: KunjunganDao
) : AutentikasiRepository {

    override suspend fun registrasiAkun(akun: Akun): Result<Akun> {
        return runCatching {
            val existing = akunDao.cariByIdentitas(akun.identitasLogin)
            require(existing == null) { "Identitas STR / Kode Aktivasi sudah terdaftar secara lokal." }
            val newId = akunDao.insertAkun(akun)
            akun.copy(id = newId)
        }
    }

    override suspend fun verifikasiLogin(identitas: String, sandi: String): Result<Akun> {
        return runCatching {
            val trimmed = identitas.trim()
            val akunDokter = akunDao.cariByIdentitas(trimmed)
            val akunPakar = akunDao.cariByIdentitas(KeamananKriptografi.hashIdentitasPakar(trimmed))
            val targetAkun = akunDokter ?: akunPakar
                ?: throw IllegalArgumentException("Akun tidak ditemukan di perangkat ini.")

            val hashInput = KeamananKriptografi.hashSha256DenganSalt(sandi, targetAkun.salt)
            require(hashInput == targetAkun.hashKataSandi) { "Kata sandi tidak sesuai." }
            targetAkun
        }
    }

    override suspend fun verifikasiPin(akunId: Long, pin: String): Boolean {
        val akun = akunDao.cariById(akunId) ?: return false
        val hashPinInput = KeamananKriptografi.hashSha256DenganSalt(pin, akun.salt)
        return hashPinInput == akun.hashPIN
    }

    override suspend fun validasiKodeAktivasiPakar(kode: String): Boolean =
        KeamananKriptografi.validasiKodeAktivasiPakar(kode)

    override suspend fun aturUlangKataSandi(identitas: String, pin: String, sandiBaru: String): Result<Unit> {
        return runCatching {
            val trimmed = identitas.trim()
            val akun = akunDao.cariByIdentitas(trimmed)
                ?: akunDao.cariByIdentitas(KeamananKriptografi.hashIdentitasPakar(trimmed))
                ?: throw IllegalArgumentException("Akun tidak ditemukan.")

            val hashPin = KeamananKriptografi.hashSha256DenganSalt(pin, akun.salt)
            require(hashPin == akun.hashPIN) { "PIN keamanan 6 digit tidak sesuai." }

            val saltBaru = KeamananKriptografi.buatSalt()
            val hashSandiBaru = KeamananKriptografi.hashSha256DenganSalt(sandiBaru, saltBaru)
            val hashPinBaru = KeamananKriptografi.hashSha256DenganSalt(pin, saltBaru)
            akunDao.updateAkun(akun.copy(salt = saltBaru, hashKataSandi = hashSandiBaru, hashPIN = hashPinBaru))
        }
    }

    override suspend fun ambilAkunById(id: Long): Akun? = akunDao.cariById(id)

    override suspend fun hapusSemuaDataLokal(): Result<Unit> = runCatching {
        kunjunganDao.hapusSemua()
        pasienDao.hapusSemua()
        akunDao.hapusSemua()
    }
}
