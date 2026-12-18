package com.group2.glucomed.data.repository

import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Implementasi konkret #2 dari PasienRepository (in-memory fake untuk unit testing & simulasi klinis).
 */
class PalsuPasienRepository : PasienRepository {
    private val daftarPasien = MutableStateFlow<List<Pasien>>(emptyList())
    private val daftarKunjungan = MutableStateFlow<List<Kunjungan>>(emptyList())

    override fun amatiPasienByDokter(dokterId: Long): Flow<List<Pasien>> =
        daftarPasien.map { list -> list.filter { it.dokterId == dokterId } }

    override suspend fun simpanPasien(pasien: Pasien): Long {
        val idBaru = if (pasien.id == 0L) (daftarPasien.value.size + 1).toLong() else pasien.id
        val tersimpan = pasien.copy(id = idBaru)
        daftarPasien.value = daftarPasien.value.filterNot { it.id == idBaru } + tersimpan
        return idBaru
    }

    override suspend fun simpanKunjungan(kunjungan: Kunjungan): Long {
        val idBaru = if (kunjungan.id == 0L) (daftarKunjungan.value.size + 1).toLong() else kunjungan.id
        val tersimpan = kunjungan.copy(id = idBaru)
        daftarKunjungan.value = daftarKunjungan.value.filterNot { it.id == idBaru } + tersimpan
        return idBaru
    }

    override fun amatiKunjunganPasien(pasienId: Long): Flow<List<Kunjungan>> =
        daftarKunjungan.map { list -> list.filter { it.pasienId == pasienId }.sortedBy { it.tanggal } }

    override suspend fun ambilPasienById(pasienId: Long): Pasien? =
        daftarPasien.value.find { it.id == pasienId }

    override suspend fun ambilKunjunganPasien(pasienId: Long): List<Kunjungan> =
        daftarKunjungan.value.filter { it.pasienId == pasienId }.sortedBy { it.tanggal }

    override suspend fun hitungTotalPasien(): Long =
        daftarPasien.value.size.toLong()
}
