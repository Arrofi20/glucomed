package com.group2.glucomed

import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.domain.cdss.MesinAturanKlinis
import com.group2.glucomed.domain.model.TargetIndividual
import com.group2.glucomed.domain.model.TingkatPrioritas
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MesinAturanKlinisTest {

    private val mesin = MesinAturanKlinis()

    private fun millisUsia(tahun: Int): Long =
        LocalDate.now().minusYears(tahun.toLong())
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun kasus1_dmt2DewasaHba1cTinggiTanpaTargetIndividual_picuR1Informasi() {
        val pasien = Pasien(1, 1, "ID-000001", null, "Budi", millisUsia(55), "Laki-laki", "DMT2 Dewasa")
        val kunjungan = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 110.0, "Puasa", hba1c = 8.2))
        val hasil = mesin.evaluasiPasien(pasien, kunjungan, emptyList(), emptyList(), glinidAktif = false)
        assertTrue(hasil.any { it.kodeAturan == "R1" && it.tingkatPrioritas == TingkatPrioritas.INFORMASI })
    }

    @Test
    fun kasus2_dmt2DewasaDenganTargetIndividual75_hasil72TidakPicuR1() {
        val ind = TargetIndividual(true, "HbA1c", null, null, 7.5, "Usia lanjut risiko hipoglikemia").toJson()
        val pasien = Pasien(1, 1, "ID-000001", null, "Budi", millisUsia(72), "Laki-laki", "DMT2 Dewasa", targetIndividualAktif = ind)
        val kunjungan = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 110.0, "Puasa", hba1c = 7.2))
        val hasil = mesin.evaluasiPasien(pasien, kunjungan, emptyList(), emptyList(), glinidAktif = false)
        assertFalse(hasil.any { it.kodeAturan == "R1" })
    }

    @Test
    fun kasus3_hipoglikemia64_picuR2PerhatianDanR1Informasi() {
        val pasien = Pasien(1, 1, "ID-000001", null, "Budi", millisUsia(50), "Laki-laki", "DMT2 Dewasa")
        val kunjungan = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 64.0, "Puasa"))
        val hasil = mesin.evaluasiPasien(pasien, kunjungan, emptyList(), emptyList(), glinidAktif = false)
        assertTrue(hasil.any { it.kodeAturan == "R2" && it.tingkatPrioritas == TingkatPrioritas.PERHATIAN })
        assertTrue(hasil.any { it.kodeAturan == "R1" })
    }

    @Test
    fun kasus4_alergiMetforminTerkonfirmasi_picuR3Kritis() {
        val pasien = Pasien(1, 1, "ID-000001", null, "Siti", millisUsia(48), "Perempuan", "DMT2 Dewasa", daftarAlergiObat = "Metformin")
        val kunjungan = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 120.0, "Puasa", daftarObatSaatIni = "Metformin", statusKelengkapanObat = "LENGKAP"))
        val hasil = mesin.evaluasiPasien(pasien, kunjungan, emptyList(), emptyList(), glinidAktif = false)
        assertEquals("R3", hasil.first().kodeAturan)
        assertEquals(TingkatPrioritas.KRITIS, hasil.first().tingkatPrioritas)
    }

    @Test
    fun kasus5_dan_6_metforminDenganEgfr24DanEgfr45() {
        val pasien = Pasien(1, 1, "ID-000001", null, "Budi", millisUsia(60), "Laki-laki", "DMT2 Dewasa")
        val k24 = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 120.0, "Puasa", egfr = 24.0, daftarObatSaatIni = "Metformin", statusKelengkapanObat = "LENGKAP"))
        val hasil24 = mesin.evaluasiPasien(pasien, k24, emptyList(), emptyList(), false)
        assertTrue(hasil24.any { it.kodeAturan == "R4" && it.tingkatPrioritas == TingkatPrioritas.KRITIS })

        val k45 = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 120.0, "Puasa", egfr = 45.0, daftarObatSaatIni = "Metformin", statusKelengkapanObat = "LENGKAP"))
        val hasil45 = mesin.evaluasiPasien(pasien, k45, emptyList(), emptyList(), false)
        assertTrue(hasil45.any { it.kodeAturan == "R5" && it.tingkatPrioritas == TingkatPrioritas.PERHATIAN })
    }

    @Test
    fun kasus7_glinidEgfr25_aktifVsNonaktif() {
        val pasien = Pasien(1, 1, "ID-000001", null, "Budi", millisUsia(62), "Laki-laki", "DMT2 Dewasa")
        val k = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 120.0, "Puasa", egfr = 25.0, daftarObatSaatIni = "Repaglinid", statusKelengkapanObat = "LENGKAP"))
        assertFalse(mesin.evaluasiPasien(pasien, k, emptyList(), emptyList(), glinidAktif = false).any { it.kodeAturan == "R6" })
        assertTrue(mesin.evaluasiPasien(pasien, k, emptyList(), emptyList(), glinidAktif = true).any { it.kodeAturan == "R6" })
    }

    @Test
    fun kasus8_dan_9_dmt1TanpaInsulinDanDmgObatOral() {
        val dmt1 = Pasien(1, 1, "ID-000001", null, "Raka", millisUsia(22), "Laki-laki", "DMT1 Dewasa")
        val kDmt1 = listOf(Kunjungan(1, 1, System.currentTimeMillis(), 115.0, "Puasa", daftarObatSaatIni = "Metformin", statusKelengkapanObat = "LENGKAP"))
        assertTrue(mesin.evaluasiPasien(dmt1, kDmt1, emptyList(), emptyList(), false).any { it.kodeAturan == "R7" })

        val dmg = Pasien(2, 1, "ID-000002", null, "Aminah", millisUsia(29), "Perempuan", "Gestasional (DMG)")
        val kDmg = listOf(Kunjungan(1, 2, System.currentTimeMillis(), 102.0, "Puasa", daftarObatSaatIni = "Metformin", statusKelengkapanObat = "LENGKAP"))
        val resDmg = mesin.evaluasiPasien(dmg, kDmg, emptyList(), emptyList(), false)
        assertTrue(resDmg.any { it.kodeAturan == "R1" })
        assertTrue(resDmg.any { it.kodeAturan == "R8" })
    }

    @Test
    fun kasus10_11_12_katabolik_berulang_dan_remajaTidakDinilai() {
        val dmt2 = Pasien(1, 1, "ID-000001", null, "Budi", millisUsia(50), "Laki-laki", "DMT2 Dewasa")
        val kKatabolik = listOf(Kunjungan(1, 1, 1000L, 240.0, "Puasa", hba1c = 8.5, kondisiKatabolik = "YA"))
        assertTrue(mesin.evaluasiPasien(dmt2, kKatabolik, emptyList(), emptyList(), false).any { it.kodeAturan == "R9" })

        val kBerulang = listOf(
            Kunjungan(1, 1, 1000L, 65.0, "Puasa", hba1c = 8.0),
            Kunjungan(2, 1, 2000L, 62.0, "Puasa", hba1c = 8.2)
        )
        val resBerulang = mesin.evaluasiPasien(dmt2, kBerulang, emptyList(), emptyList(), false)
        assertTrue(resBerulang.any { it.kodeAturan == "R10" })
        assertTrue(resBerulang.any { it.kodeAturan == "R11" })

        val status2JamRemaja = mesin.cekStatusPenilaianWaktu("DMT2 Anak/Remaja", "2 jam PP")
        assertFalse(status2JamRemaja.dinilai)
    }
}
