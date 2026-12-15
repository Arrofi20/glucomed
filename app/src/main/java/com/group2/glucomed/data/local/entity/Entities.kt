package com.group2.glucomed.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "akun",
    indices = [Index(value = ["identitasLogin"], unique = true)]
)
data class Akun(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val namaLengkap: String,
    val gelar: String? = null,
    val role: String, // "DOKTER" atau "PAKAR"
    val identitasLogin: String, // nomorSTR untuk Dokter; hashKodeAktivasi untuk Pakar
    val hashKataSandi: String,
    val hashPIN: String,
    val salt: String,
    val statusAktif: Boolean = true
)

@Entity(
    tableName = "pasien",
    foreignKeys = [
        ForeignKey(
            entity = Akun::class,
            parentColumns = ["id"],
            childColumns = ["dokterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dokterId"), Index(value = ["idPasienOtomatis"], unique = true)]
)
data class Pasien(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dokterId: Long,
    val idPasienOtomatis: String, // Format: ID-000001
    val nomorRmFaskes: String? = null,
    val nama: String,
    val tanggalLahir: Long,
    val jenisKelamin: String,
    val tipeDiabetes: String,
    val daftarAlergiObat: String = "",
    val targetIndividualAktif: String? = null
) {
    companion object {
        fun formatIdOtomatis(urutan: Long): String = "ID-%06d".format(urutan)
    }
}

@Entity(
    tableName = "kunjungan",
    foreignKeys = [
        ForeignKey(
            entity = Pasien::class,
            parentColumns = ["id"],
            childColumns = ["pasienId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("pasienId")]
)
data class Kunjungan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pasienId: Long,
    val tanggal: Long,
    val glukosaKapiler: Double,
    val jenisWaktu: String,
    val hba1c: Double? = null,
    val egfr: Double? = null,
    val daftarObatSaatIni: String = "",
    val statusKelengkapanObat: String = "TIDAK_DIKETAHUI",
    val kondisiKatabolik: String = "TIDAK",
    val catatan: String? = null
)

@Entity(tableName = "aturan_target")
data class AturanTarget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipeDiabetes: String,
    val kelompokUsia: String,
    val parameter: String,
    val jenisWaktuAcuan: String,
    val batasBawah: Double? = null,
    val batasAtas: Double,
    val satuan: String,
    val sumberPedoman: String,
    val catatanPerubahan: String? = null,
    val versi: String = "v1.0.0",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "aturan_peringatan")
data class AturanPeringatan(
    @PrimaryKey val kode: String, // R1 - R11
    val namaPeringatan: String,
    val parameterAmbang: String,
    val tingkatPrioritas: String, // KRITIS, PERHATIAN, INFORMASI
    val pesanPeringatan: String,
    val sumberPedoman: String,
    val statusAktif: Boolean = true,
    val catatanPerubahan: String? = null,
    val versi: String = "v1.0.0",
    val updatedAt: Long = System.currentTimeMillis()
)
