package com.group2.glucomed.data.repository

import com.group2.glucomed.data.local.dao.KunjunganDao
import com.group2.glucomed.data.local.dao.PasienDao
import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import kotlinx.coroutines.flow.Flow

class LokalPasienRepository(
    private val pasienDao: PasienDao,
    private val kunjunganDao: KunjunganDao
) : PasienRepository {

    override fun amatiPasienByDokter(dokterId: Long): Flow<List<Pasien>> =
        pasienDao.amatiPasienByDokter(dokterId)

    override suspend fun simpanPasien(pasien: Pasien): Long =
        pasienDao.simpanPasien(pasien)

    override suspend fun simpanKunjungan(kunjungan: Kunjungan): Long =
        kunjunganDao.simpanKunjungan(kunjungan)

    override fun amatiKunjunganPasien(pasienId: Long): Flow<List<Kunjungan>> =
        kunjunganDao.amatiKunjunganPasien(pasienId)

    override suspend fun ambilPasienById(pasienId: Long): Pasien? =
        pasienDao.ambilPasienById(pasienId)

    override suspend fun ambilKunjunganPasien(pasienId: Long): List<Kunjungan> =
        kunjunganDao.ambilKunjunganPasien(pasienId)

    override suspend fun hitungTotalPasien(): Long =
        pasienDao.hitungTotalPasien()
}
