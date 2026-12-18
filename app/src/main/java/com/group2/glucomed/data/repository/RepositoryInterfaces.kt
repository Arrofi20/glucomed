package com.group2.glucomed.data.repository

import android.net.Uri
import com.group2.glucomed.data.local.entity.*
import kotlinx.coroutines.flow.Flow

interface AutentikasiRepository {
    suspend fun registrasiAkun(akun: Akun): Result<Akun>
    suspend fun verifikasiLogin(identitas: String, sandi: String): Result<Akun>
    suspend fun verifikasiPin(akunId: Long, pin: String): Boolean
    suspend fun validasiKodeAktivasiPakar(kode: String): Boolean
    suspend fun aturUlangKataSandi(identitas: String, pin: String, sandiBaru: String): Result<Unit>
    suspend fun ambilAkunById(id: Long): Akun?
    suspend fun hapusSemuaDataLokal(): Result<Unit>
}

interface PasienRepository {
    fun amatiPasienByDokter(dokterId: Long): Flow<List<Pasien>>
    suspend fun simpanPasien(pasien: Pasien): Long
    suspend fun simpanKunjungan(kunjungan: Kunjungan): Long
    fun amatiKunjunganPasien(pasienId: Long): Flow<List<Kunjungan>>
    suspend fun ambilPasienById(pasienId: Long): Pasien?
    suspend fun ambilKunjunganPasien(pasienId: Long): List<Kunjungan>
    suspend fun hitungTotalPasien(): Long
}

interface AturanRepository {
    fun amatiAturanTargetLokal(): Flow<List<AturanTarget>>
    fun amatiAturanPeringatanLokal(): Flow<List<AturanPeringatan>>
    suspend fun inisialisasiAturanBawaanJikaKosong()
    suspend fun ubahAturanTarget(target: AturanTarget)
    suspend fun ubahAturanPeringatan(peringatan: AturanPeringatan)
    suspend fun cekPembaruanAturanCloud(): Result<PaketAturanCloud?>
    suspend fun terapkanAturanLokal(paket: PaketAturanCloud): Result<Unit>
    suspend fun terbitkanAturanPakar(paket: PaketAturanCloud): Result<Unit>
}

sealed class HasilAnalisisCadangan {
    data class SiapImporLangsung(val rawJson: String, val jumlahPasien: Int, val jumlahAkun: Int) : HasilAnalisisCadangan()
    data class DitolakLintasPeran(val alasan: String) : HasilAnalisisCadangan()
    data class ButuhKonfirmasiAlihStr(
        val rawJson: String,
        val namaPemilikAsal: String,
        val strPemilikAsal: String,
        val jumlahPasien: Int
    ) : HasilAnalisisCadangan()
}

interface CadanganRepository {
    suspend fun eksporCadanganLokal(uri: Uri, akunAktif: Akun): Result<Unit>
    suspend fun analisisBerkasCadangan(uri: Uri, akunAktif: Akun?): Result<HasilAnalisisCadangan>
    suspend fun eksekusiImporCadangan(rawJson: String, akunAktif: Akun?, alihkanKeDokterAktif: Boolean): Result<String>
}

data class PaketAturanCloud(
    val versi: String,
    val sumberPedoman: String,
    val catatanPerubahan: String,
    val glinidAktif: Boolean,
    val daftarTarget: List<AturanTarget>,
    val daftarPeringatan: List<AturanPeringatan>
)
