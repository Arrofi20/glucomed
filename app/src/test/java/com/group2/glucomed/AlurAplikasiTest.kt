package com.group2.glucomed

import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.data.repository.PalsuPasienRepository
import com.group2.glucomed.domain.model.MasterObatDiabetes
import com.group2.glucomed.domain.model.TargetIndividual
import com.group2.glucomed.util.KeamananKriptografi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AlurAplikasiTest {

    @Test
    fun ujiIsolasiDokterDanHashingKredensial(): Unit = runBlocking {
        val repo = PalsuPasienRepository()
        repo.simpanPasien(
            Pasien(
                1,
                dokterId = 10L,
                idPasienOtomatis = "ID-000001",
                nama = "Pasien Dokter A",
                tanggalLahir = 0L,
                jenisKelamin = "L",
                tipeDiabetes = "DMT2 Dewasa"
            )
        )
        repo.simpanPasien(
            Pasien(
                2,
                dokterId = 20L,
                idPasienOtomatis = "ID-000002",
                nama = "Pasien Dokter B",
                tanggalLahir = 0L,
                jenisKelamin = "P",
                tipeDiabetes = "DMT2 Dewasa"
            )
        )

        assertEquals(2L, repo.hitungTotalPasien())
        assertTrue(KeamananKriptografi.validasiKodeAktivasiPakar("PAKAR-2026"))
        assertFalse(KeamananKriptografi.validasiKodeAktivasiPakar("KODE-SEMBARANG"))

        val salt = KeamananKriptografi.buatSalt()
        val hash1 = KeamananKriptografi.hashDenganSalt("123456", salt)
        val hash2 = KeamananKriptografi.hashDenganSalt("123456", salt)
        assertEquals(hash1, hash2)
    }

    @Test
    fun ujiSerialisasiTargetIndividualDanMaster9GolonganObat() {
        val target = TargetIndividual(
            aktif = true,
            parameter = "HbA1c",
            batasAtas = 7.5,
            alasanKlinis = "Pasien lansia dengan risiko hipoglikemia"
        )
        val parsed = TargetIndividual.fromJson(target.toJson())
        assertNotNull(parsed)
        assertEquals(7.5, parsed!!.batasAtas, 0.01)

        assertEquals(9, MasterObatDiabetes.sembilanGolongan.size)
        val glinid = MasterObatDiabetes.sembilanGolongan.first { it.id == "glinid" }
        assertFalse(glinid.aktifBawaan)
    }
}