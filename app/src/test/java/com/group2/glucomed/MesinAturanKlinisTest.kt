package com.group2.glucomed

import com.group2.glucomed.data.local.entity.AturanPeringatan
import com.group2.glucomed.data.local.entity.AturanTarget
import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.domain.cdss.MesinAturanKlinis
import com.group2.glucomed.domain.model.KondisiKatabolik
import com.group2.glucomed.domain.model.StatusKelengkapanObat
import com.group2.glucomed.domain.model.TargetIndividual
import com.group2.glucomed.domain.model.TingkatPrioritas
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MesinAturanKlinisTest {

    private val mesin = MesinAturanKlinis()

    private fun millisOf(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun defaultTargets(): List<AturanTarget> = listOf(
        AturanTarget(1, "DMT2 Dewasa", "DEWASA", "HbA1c", "Umum", null, 7.0, "%", "PNPK 2026"),
        AturanTarget(2, "DMT2 Dewasa", "DEWASA", "Glukosa", "Puasa", 80.0, 130.0, "mg/dL", "PNPK 2026"),
        AturanTarget(3, "DMT2 Dewasa", "DEWASA", "Glukosa", "2 jam PP", null, 180.0, "mg/dL", "PNPK 2026"),
        AturanTarget(4, "DMT2 Anak/Remaja", "ANAK_REMAJA", "HbA1c", "Umum", null, 7.0, "%", "PNPK Anak 2024"),
        AturanTarget(5, "DMT2 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Puasa", 70.0, 130.0, "mg/dL", "PNPK Anak 2024"),
        AturanTarget(6, "DMT1 Anak/Remaja", "ANAK_REMAJA", "HbA1c", "Umum", null, 7.0, "%", "ISPAD"),
        AturanTarget(7, "DMT1 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Sebelum makan", 70.0, 130.0, "mg/dL", "ISPAD"),
        AturanTarget(10, "DMT1 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Sesudah makan", 90.0, 180.0, "mg/dL", "ISPAD"),
        AturanTarget(11, "DMT1 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Sebelum tidur", 80.0, 140.0, "mg/dL", "ISPAD"),
        AturanTarget(8, "DMT1 Dewasa", "DEWASA", "HbA1c", "Umum", null, 7.0, "%", "PERKENI 2021"),
        AturanTarget(12, "DMT1 Dewasa", "DEWASA", "Glukosa", "Puasa", 80.0, 130.0, "mg/dL", "PERKENI 2021"),
        AturanTarget(13, "DMT1 Dewasa", "DEWASA", "Glukosa", "2 jam PP", null, 180.0, "mg/dL", "PERKENI 2021"),
        AturanTarget(9, "Gestasional (DMG)", "DEWASA", "Glukosa", "Puasa", null, 95.0, "mg/dL", "PERKENI 2021"),
        AturanTarget(14, "Gestasional (DMG)", "DEWASA", "Glukosa", "1 jam PP", null, 140.0, "mg/dL", "PERKENI 2021"),
        AturanTarget(15, "Gestasional (DMG)", "DEWASA", "Glukosa", "2 jam PP", null, 120.0, "mg/dL", "PERKENI 2021")
    )

    private fun defaultRules(): List<AturanPeringatan> = listOf(
        AturanPeringatan("R1", "Di luar target", "TargetAcuan", "INFORMASI", "", "PNPK"),
        AturanPeringatan("R2", "Hipo", "70", "PERHATIAN", "", "PERKENI"),
        AturanPeringatan("R3", "Alergi", "AlergiCocok", "KRITIS", "", "GlucoMed"),
        AturanPeringatan("R4", "Metformin <30", "30", "KRITIS", "", "PNPK"),
        AturanPeringatan("R5", "Metformin 30-59", "30|60", "PERHATIAN", "", "PNPK"),
        AturanPeringatan("R6", "Glinid <30", "30", "PERHATIAN", "", "PNPK", statusAktif = false),
        AturanPeringatan("R7", "DMT1 tanpa insulin", "TanpaInsulin", "PERHATIAN", "", "PERKENI"),
        AturanPeringatan("R8", "DMG oral", "ObatOralDMG", "PERHATIAN", "", "PERKENI"),
        AturanPeringatan("R9", "Hiperglikemia tinggi", "9.0|300", "PERHATIAN", "", "PNPK"),
        AturanPeringatan("R10", "Hipo berulang", "70", "PERHATIAN", "", "PERKENI"),
        AturanPeringatan("R11", "HbA1c 2x", "2", "PERHATIAN", "", "PNPK")
    )

    @Test
    fun usiaDanKelompokUsia_akurat() {
        val ref = LocalDate.of(2026, 12, 21)
        assertEquals("ANAK_REMAJA", mesin.hitungKelompokUsia(millisOf(2010, 5, 1), ref))
        assertEquals("DEWASA", mesin.hitungKelompokUsia(millisOf(2008, 12, 21), ref))
        assertEquals(18, mesin.hitungUsiaTahun(millisOf(2008, 12, 21), ref))
        assertEquals(17, mesin.hitungUsiaTahun(millisOf(2008, 12, 22), ref))
    }

    @Test
    fun hba1cTidakDinilai_untukDmgDanDmt1UsiaTransisi() {
        val dmg = Pasien(1, 1, "ID-000001", null, "Ibu A", millisOf(1995, 1, 1), "Perempuan", "Gestasional (DMG)")
        assertTrue(mesin.isHba1cTidakDinilai(dmg))

        val dmt1Transisi = Pasien(2, 1, "ID-000002", null, "Raka", millisOf(2008, 1, 1), "Laki-laki", "DMT1 Dewasa")
        assertTrue(mesin.isHba1cTidakDinilai(dmt1Transisi))

        val denganTargetInd = dmt1Transisi.copy(
            targetIndividualAktif = TargetIndividual(
                aktif = true, parameter = "HbA1c", batasAtas = 7.5, alasanKlinis = "Transisi"
            ).toJson()
        )
        assertFalse(mesin.isHba1cTidakDinilai(denganTargetInd))
    }

    @Test
    fun statusWaktuDinamis_mengikutiPerubahanPakar() {
        val customTargets = defaultTargets().map {
            if (it.tipeDiabetes == "DMT2 Dewasa" && it.jenisWaktuAcuan == "Puasa") {
                it.copy(batasBawah = 85.0, batasAtas = 120.0)
            } else it
        }
        val status = mesin.cekStatusPenilaianWaktu("DMT2 Dewasa", "Puasa", customTargets)
        assertTrue(status.dinilai)
        assertEquals("Target: 85–120 mg/dL", status.keteranganTarget)

        val dmt2AnakPp = mesin.cekStatusPenilaianWaktu("DMT2 Anak/Remaja", "2 jam PP", defaultTargets())
        assertFalse(dmt2AnakPp.dinilai)
    }

    @Test
    fun evaluasiDinamis_r4MetforminEgfrKritisDanAlergi() {
        val pasien = Pasien(
            1, 1, "ID-000001", null, "Budi", millisOf(1970, 1, 1), "Laki-laki", "DMT2 Dewasa",
            daftarAlergiObat = "Metformin"
        )
        val kunj = Kunjungan(
            1, 1, millisOf(2026, 12, 20), glukosaKapiler = 110.0, jenisWaktu = "Puasa",
            hba1c = 6.5, egfr = 25.0, daftarObatSaatIni = "Metformin",
            statusKelengkapanObat = StatusKelengkapanObat.LENGKAP.name,
            kondisiKatabolik = KondisiKatabolik.TIDAK.name
        )
        val alerts = mesin.evaluasiPasien(pasien, listOf(kunj), defaultTargets(), defaultRules(), glinidAktif = false)
        assertEquals(2, alerts.size)
        assertTrue(alerts.all { it.tingkatPrioritas == TingkatPrioritas.KRITIS })
        assertTrue(alerts.any { it.kodeAturan == "R3" })
        assertTrue(alerts.any { it.kodeAturan == "R4" })
    }

    @Test
    fun evaluasiDinamis_r9MengikutiAmbangGlukosaDanHba1cKustom() {
        val pasien = Pasien(1, 1, "ID-000001", null, "Siti", millisOf(1980, 1, 1), "Perempuan", "DMT2 Dewasa")
        val kunj = Kunjungan(
            1, 1, millisOf(2026, 12, 20), glukosaKapiler = 260.0, jenisWaktu = "2 jam PP",
            hba1c = 8.2, egfr = 80.0, daftarObatSaatIni = "Glimepirid",
            statusKelengkapanObat = StatusKelengkapanObat.LENGKAP.name,
            kondisiKatabolik = KondisiKatabolik.TIDAK.name
        )
        // Default R9 threshold = 9.0% | 300 mg/dL -> R9 NOT triggered
        val alertsDefault = mesin.evaluasiPasien(pasien, listOf(kunj), defaultTargets(), defaultRules(), false)
        assertFalse(alertsDefault.any { it.kodeAturan == "R9" })

        // Custom R9 threshold = 8.0% | 250 mg/dL -> R9 IS triggered
        val customRules = defaultRules().map {
            if (it.kode == "R9") it.copy(parameterAmbang = "8.0|250") else it
        }
        val alertsCustom = mesin.evaluasiPasien(pasien, listOf(kunj), defaultTargets(), customRules, false)
        assertTrue(alertsCustom.any { it.kodeAturan == "R9" })
    }

    @Test
    fun evaluasiDinamis_glinidHanyaAktifSaatPakarMengaktifkan() {
        val pasien = Pasien(1, 1, "ID-000001", null, "Ani", millisOf(1965, 1, 1), "Perempuan", "DMT2 Dewasa")
        val kunj = Kunjungan(
            1, 1, millisOf(2026, 12, 20), glukosaKapiler = 110.0, jenisWaktu = "Puasa",
            egfr = 20.0, daftarObatSaatIni = "Repaglinid",
            statusKelengkapanObat = StatusKelengkapanObat.LENGKAP.name
        )
        val off = mesin.evaluasiPasien(pasien, listOf(kunj), defaultTargets(), defaultRules(), glinidAktif = false)
        assertFalse(off.any { it.kodeAturan == "R6" })

        val on = mesin.evaluasiPasien(pasien, listOf(kunj), defaultTargets(), defaultRules(), glinidAktif = true)
        assertTrue(on.any { it.kodeAturan == "R6" })
    }
}
