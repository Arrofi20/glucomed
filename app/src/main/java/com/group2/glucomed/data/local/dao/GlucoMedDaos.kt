package com.group2.glucomed.data.local.dao

import androidx.room.*
import com.group2.glucomed.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AkunDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAkun(akun: Akun): Long

    @Update
    suspend fun updateAkun(akun: Akun)

    @Query("SELECT * FROM akun WHERE identitasLogin = :identitas LIMIT 1")
    suspend fun cariByIdentitas(identitas: String): Akun?

    @Query("SELECT * FROM akun WHERE id = :id LIMIT 1")
    suspend fun cariById(id: Long): Akun?

    @Query("SELECT * FROM akun")
    suspend fun ambilSemuaAkun(): List<Akun>

    @Query("DELETE FROM akun")
    suspend fun hapusSemua()
}

@Dao
interface PasienDao {
    @Query("SELECT * FROM pasien WHERE dokterId = :dokterId ORDER BY id DESC")
    fun amatiPasienByDokter(dokterId: Long): Flow<List<Pasien>>

    @Query("SELECT * FROM pasien WHERE dokterId = :dokterId")
    suspend fun ambilPasienByDokter(dokterId: Long): List<Pasien>

    @Query("SELECT * FROM pasien WHERE id = :id LIMIT 1")
    suspend fun ambilPasienById(id: Long): Pasien?

    @Query("SELECT COUNT(*) FROM pasien")
    suspend fun hitungTotalPasien(): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanPasien(pasien: Pasien): Long

    @Query("DELETE FROM pasien")
    suspend fun hapusSemua()
}

@Dao
interface KunjunganDao {
    @Query("SELECT * FROM kunjungan WHERE pasienId = :pasienId ORDER BY tanggal ASC")
    fun amatiKunjunganPasien(pasienId: Long): Flow<List<Kunjungan>>

    @Query("SELECT * FROM kunjungan WHERE pasienId = :pasienId ORDER BY tanggal ASC")
    suspend fun ambilKunjunganPasien(pasienId: Long): List<Kunjungan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanKunjungan(kunjungan: Kunjungan): Long

    @Query("DELETE FROM kunjungan")
    suspend fun hapusSemua()
}

@Dao
interface AturanDao {
    @Query("SELECT * FROM aturan_target")
    fun amatiAturanTarget(): Flow<List<AturanTarget>>

    @Query("SELECT * FROM aturan_target")
    suspend fun ambilSemuaAturanTarget(): List<AturanTarget>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanSemuaTarget(list: List<AturanTarget>)

    @Update
    suspend fun updateAturanTarget(target: AturanTarget)

    @Query("SELECT * FROM aturan_peringatan")
    fun amatiAturanPeringatan(): Flow<List<AturanPeringatan>>

    @Query("SELECT * FROM aturan_peringatan")
    suspend fun ambilSemuaAturanPeringatan(): List<AturanPeringatan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanSemuaPeringatan(list: List<AturanPeringatan>)

    @Update
    suspend fun updateAturanPeringatan(peringatan: AturanPeringatan)
}
