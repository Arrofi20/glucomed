package com.group2.glucomed.domain.cdss

import com.group2.glucomed.data.local.entity.AturanPeringatan
import com.group2.glucomed.data.local.entity.AturanTarget
import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.domain.model.*
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

class MesinAturanKlinis {

    fun hitungKelompokUsia(tanggalLahirMillis: Long, tanggalReferensi: LocalDate = LocalDate.now()): String {
        val usia = hitungUsiaTahun(tanggalLahirMillis, tanggalReferensi)
        return if (usia >= 18) "DEWASA" else "ANAK_REMAJA"
    }

    fun hitungUsiaTahun(tanggalLahirMillis: Long, tanggalReferensi: LocalDate = LocalDate.now()): Int {
        val tglLahir = Instant.ofEpochMilli(tanggalLahirMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return maxOf(0, Period.between(tglLahir, tanggalReferensi).years)
    }

    fun cekStatusPenilaianWaktu(tipeDiabetes: String, jenisWaktu: String): StatusPenilaianWaktu {
        val tipe = TipeDiabetes.fromLabel(tipeDiabetes)
        val waktu = JenisWaktuGlukosa.fromLabel(jenisWaktu)

        return when (tipe) {
            TipeDiabetes.DMT2_DEWASA -> when (waktu) {
                JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                    StatusPenilaianWaktu(true, "Target: 80–130 mg/dL (PNPK DMT2 2026 hlm. 64)")
                JenisWaktuGlukosa.SATU_JAM_PP, JenisWaktuGlukosa.DUA_JAM_PP ->
                    StatusPenilaianWaktu(true, "Target: < 180 mg/dL (PNPK DMT2 2026 hlm. 64)")
                else ->
                    StatusPenilaianWaktu(false, "Tidak Dinilai (disimpan sebagai catatan)")
            }
            TipeDiabetes.DMT1_DEWASA -> when (waktu) {
                JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                    StatusPenilaianWaktu(true, "Target: 80–130 mg/dL (PERKENI Terapi Insulin 2021)")
                JenisWaktuGlukosa.SATU_JAM_PP, JenisWaktuGlukosa.DUA_JAM_PP ->
                    StatusPenilaianWaktu(true, "Target: < 180 mg/dL (PERKENI Terapi Insulin 2021)")
                else ->
                    StatusPenilaianWaktu(false, "Tidak Dinilai (disimpan sebagai catatan)")
            }
            TipeDiabetes.DMT2_ANAK_REMAJA -> when (waktu) {
                JenisWaktuGlukosa.PUASA ->
                    StatusPenilaianWaktu(true, "Target: 70–130 mg/dL (PNPK DM Anak 2024 hlm. 103–104)")
                else ->
                    StatusPenilaianWaktu(false, "Tidak Dinilai (PNPK Anak 2024 hanya menilai Puasa & HbA1c)")
            }
            TipeDiabetes.DMT1_ANAK_REMAJA -> when (waktu) {
                JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                    StatusPenilaianWaktu(true, "Target: 70–130 mg/dL (PNPK Anak 2024 Kolom ISPAD)")
                JenisWaktuGlukosa.SATU_JAM_PP, JenisWaktuGlukosa.DUA_JAM_PP ->
                    StatusPenilaianWaktu(true, "Target: 90–180 mg/dL (PNPK Anak 2024 Kolom ISPAD)")
                JenisWaktuGlukosa.SEBELUM_TIDUR ->
                    StatusPenilaianWaktu(true, "Target: 80–140 mg/dL (PNPK Anak 2024 Kolom ISPAD)")
                JenisWaktuGlukosa.SEWAKTU ->
                    StatusPenilaianWaktu(false, "Tidak Dinilai (Sewaktu)")
            }
            TipeDiabetes.GESTASIONAL -> when (waktu) {
                JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                    StatusPenilaianWaktu(true, "Target: < 95 mg/dL (PERKENI Kehamilan 2021)")
                JenisWaktuGlukosa.SATU_JAM_PP ->
                    StatusPenilaianWaktu(true, "Target: < 140 mg/dL (PERKENI Kehamilan 2021)")
                JenisWaktuGlukosa.DUA_JAM_PP ->
                    StatusPenilaianWaktu(true, "Target: < 120 mg/dL (PERKENI Kehamilan 2021)")
                else ->
                    StatusPenilaianWaktu(false, "Tidak Dinilai")
            }
        }
    }

    fun isHba1cTidakDinilai(pasien: Pasien): Boolean {
        val tipe = TipeDiabetes.fromLabel(pasien.tipeDiabetes)
        if (tipe == TipeDiabetes.GESTASIONAL) return true
        val usia = hitungUsiaTahun(pasien.tanggalLahir)
        val ind = TargetIndividual.fromJson(pasien.targetIndividualAktif)
        val punyaTargetA1c = ind?.aktif == true && ind.parameter.equals("HbA1c", ignoreCase = true)
        return tipe == TipeDiabetes.DMT1_DEWASA && (usia in 18..19) && !punyaTargetA1c
    }

    fun evaluasiPasien(
        pasien: Pasien,
        riwayat: List<Kunjungan>,
        targetList: List<AturanTarget>,
        peringatanList: List<AturanPeringatan>,
        glinidAktif: Boolean
    ): List<HasilPeringatan> {
        if (riwayat.isEmpty()) return emptyList()

        val urutKunjungan = riwayat.sortedBy { it.tanggal }
        val terbaru = urutKunjungan.last()
        val sebelumnya = if (urutKunjungan.size >= 2) urutKunjungan[urutKunjungan.size - 2] else null
        val daftarObat = terbaru.daftarObatSaatIni
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val obatLengkap = terbaru.statusKelengkapanObat == StatusKelengkapanObat.LENGKAP.name
        val daftarAlergi = pasien.daftarAlergiObat
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val tipe = TipeDiabetes.fromLabel(pasien.tipeDiabetes)
        val versiAktif = peringatanList.firstOrNull()?.versi ?: "v1.0.0"

        val aturanMap = peringatanList.associateBy { it.kode }
        val hasil = mutableListOf<HasilPeringatan>()

        fun ambangNumerik(kode: String, fallback: Double): Double =
            aturanMap[kode]?.parameterAmbang?.toDoubleOrNull() ?: fallback

        // R3: Alergi Obat (KRITIS)
        if (obatLengkap && daftarAlergi.isNotEmpty() && (aturanMap["R3"]?.statusAktif != false)) {
            val cocok = daftarObat.filter { obat ->
                daftarAlergi.any { alergi ->
                    obat.contains(alergi, ignoreCase = true) || alergi.contains(obat, ignoreCase = true)
                }
            }
            if (cocok.isNotEmpty()) {
                hasil.add(
                    HasilPeringatan(
                        kodeAturan = "R3",
                        namaPeringatan = "Alergi Obat Tercatat (${cocok.joinToString(", ")})",
                        tingkatPrioritas = TingkatPrioritas.KRITIS,
                        ringkasan = "Pasien memiliki riwayat alergi terhadap ${cocok.joinToString(", ")}.",
                        detailKlinis = "Daftar obat aktif yang terkonfirmasi lengkap memuat ${cocok.joinToString(", ")} yang cocok dengan daftar alergi pasien.",
                        sumberPedoman = aturanMap["R3"]?.sumberPedoman ?: "Aturan Keselamatan Klinis GlucoMed",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R4 & R5: Metformin & eGFR (KRITIS / PERHATIAN)
        val adaMetformin = daftarObat.any { it.contains("metformin", ignoreCase = true) }
        terbaru.egfr?.let { egfrVal ->
            if (obatLengkap && adaMetformin) {
                val batasKritis = ambangNumerik("R4", 30.0)
                val batasTinjau = ambangNumerik("R5", 60.0)
                if (egfrVal < batasKritis && (aturanMap["R4"]?.statusAktif != false)) {
                    hasil.add(
                        HasilPeringatan(
                            kodeAturan = "R4",
                            namaPeringatan = "Kontraindikasi Metformin (eGFR ${egfrVal.toInt()} mL/menit)",
                            tingkatPrioritas = TingkatPrioritas.KRITIS,
                            ringkasan = "Metformin tercatat dengan eGFR < ${batasKritis.toInt()} mL/menit/1,73 m².",
                            detailKlinis = "Metformin dikontraindikasikan pada LFG/eGFR < ${batasKritis.toInt()} mL/menit/1,73 m² karena risiko asidosis laktat.",
                            sumberPedoman = aturanMap["R4"]?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)",
                            versiAturan = versiAktif
                        )
                    )
                } else if (egfrVal >= batasKritis && egfrVal < batasTinjau && (aturanMap["R5"]?.statusAktif != false)) {
                    hasil.add(
                        HasilPeringatan(
                            kodeAturan = "R5",
                            namaPeringatan = "Peninjauan Dosis Metformin (eGFR ${egfrVal.toInt()} mL/menit)",
                            tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                            ringkasan = "eGFR berada pada rentang ${batasKritis.toInt()}–${batasTinjau.toInt() - 1} mL/menit/1,73 m².",
                            detailKlinis = "Penggunaan metformin pada eGFR ${batasKritis.toInt()} sampai < ${batasTinjau.toInt()} mL/menit/1,73 m² memerlukan peninjauan penyesuaian dosis.",
                            sumberPedoman = aturanMap["R5"]?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)",
                            versiAturan = versiAktif
                        )
                    )
                }
            }
        }

        // R6: Glinid & eGFR < 30 (jika diaktifkan Pakar)
        val adaGlinid = daftarObat.any {
            it.contains("repaglinid", ignoreCase = true) || it.contains("nateglinid", ignoreCase = true)
        }
        terbaru.egfr?.let { egfrVal ->
            val batasGlinid = ambangNumerik("R6", 30.0)
            if (glinidAktif && obatLengkap && adaGlinid && egfrVal < batasGlinid) {
                hasil.add(
                    HasilPeringatan(
                        kodeAturan = "R6",
                        namaPeringatan = "Perhatian Glinid pada eGFR ${egfrVal.toInt()} mL/menit",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = "Golongan glinid digunakan pada eGFR < ${batasGlinid.toInt()} mL/menit.",
                        detailKlinis = "Terapi repaglinid/nateglinid pada gangguan fungsi ginjal berat memerlukan titrasi dosis ketat untuk mencegah hipoglikemia.",
                        sumberPedoman = aturanMap["R6"]?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 36–37)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R7: DM Tipe 1 tanpa Insulin
        if (obatLengkap && (tipe == TipeDiabetes.DMT1_DEWASA || tipe == TipeDiabetes.DMT1_ANAK_REMAJA) &&
            (aturanMap["R7"]?.statusAktif != false)
        ) {
            val adaInsulin = daftarObat.any { it.contains("insulin", ignoreCase = true) }
            if (!adaInsulin) {
                hasil.add(
                    HasilPeringatan(
                        kodeAturan = "R7",
                        namaPeringatan = "DM Tipe 1 Tanpa Terapi Insulin",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = "Daftar obat lengkap tidak memuat sediaan insulin.",
                        detailKlinis = "Pasien DM Tipe 1 memerlukan terapi insulin eksogen berkelanjutan.",
                        sumberPedoman = aturanMap["R7"]?.sumberPedoman ?: "PERKENI Terapi Insulin pada Pasien DM 2021, Bagian C.1 (hlm. 10–12)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R8: DMG & Obat Oral
        if (obatLengkap && tipe == TipeDiabetes.GESTASIONAL && (aturanMap["R8"]?.statusAktif != false)) {
            val obatOral = daftarObat.filter { !it.contains("insulin", ignoreCase = true) }
            if (obatOral.isNotEmpty()) {
                hasil.add(
                    HasilPeringatan(
                        kodeAturan = "R8",
                        namaPeringatan = "DM Gestasional dengan Obat Antidiabetes Oral",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = "Tercatat terapi oral (${obatOral.joinToString(", ")}) pada kehamilan.",
                        detailKlinis = "Insulin merupakan terapi farmakologis utama pada hiperglikemia dalam kehamilan.",
                        sumberPedoman = aturanMap["R8"]?.sumberPedoman ?: "PERKENI Hiperglikemia dalam Kehamilan 2021 (hlm. 23–24)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R2: Hipoglikemia Kapiler < 70 mg/dL
        val ambangHipo = ambangNumerik("R2", 70.0)
        if (terbaru.glukosaKapiler < ambangHipo && (aturanMap["R2"]?.statusAktif != false)) {
            hasil.add(
                HasilPeringatan(
                    kodeAturan = "R2",
                    namaPeringatan = "Glukosa Darah Rendah (${terbaru.glukosaKapiler.toInt()} mg/dL)",
                    tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                    ringkasan = "Hasil glukometer < ${ambangHipo.toInt()} mg/dL.",
                    detailKlinis = "Kadar glukosa kapiler < ${ambangHipo.toInt()} mg/dL menandakan kejadian hipoglikemia akut.",
                    sumberPedoman = aturanMap["R2"]?.sumberPedoman ?: "PERKENI PGDM 2021 (hlm. 24)",
                    versiAturan = versiAktif
                )
            )
        }

        // R9: Hiperglikemia Tinggi / Kondisi Katabolik (DMT2 Dewasa)
        if (tipe == TipeDiabetes.DMT2_DEWASA && (aturanMap["R9"]?.statusAktif != false)) {
            val ambangA1cTinggi = ambangNumerik("R9", 9.0)
            val a1cTinggi = (terbaru.hba1c ?: 0.0) > ambangA1cTinggi
            val glukTinggi = terbaru.glukosaKapiler >= 300.0
            val katabolikYa = terbaru.kondisiKatabolik == KondisiKatabolik.YA.name
            if (a1cTinggi || glukTinggi || katabolikYa) {
                val alasan = buildList {
                    if (a1cTinggi) add("HbA1c ${terbaru.hba1c}% (> $ambangA1cTinggi%)")
                    if (glukTinggi) add("Glukosa ${terbaru.glukosaKapiler.toInt()} mg/dL (≥ 300 mg/dL)")
                    if (katabolikYa) add("Kondisi katabolik = Ya")
                }
                hasil.add(
                    HasilPeringatan(
                        kodeAturan = "R9",
                        namaPeringatan = "Hiperglikemia Tinggi / Kondisi Katabolik",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = alasan.joinToString(" • "),
                        detailKlinis = "Ditemukan indikator hiperglikemia berat atau kondisi katabolik (${alasan.joinToString(", ")}). Pertimbangkan inisiasi terapi insulin.",
                        sumberPedoman = aturanMap["R9"]?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 42)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R10: Hipoglikemia Berulang (>= 2 dari 3 kunjungan terbaru < 70 mg/dL)
        val tigaTerakhir = urutKunjungan.takeLast(3)
        val jumlahHipo = tigaTerakhir.count { it.glukosaKapiler < ambangHipo }
        if (jumlahHipo >= 2 && (aturanMap["R10"]?.statusAktif != false)) {
            hasil.add(
                HasilPeringatan(
                    kodeAturan = "R10",
                    namaPeringatan = "Hipoglikemia Berulang (< ${ambangHipo.toInt()} mg/dL)",
                    tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                    ringkasan = "$jumlahHipo dari ${tigaTerakhir.size} kunjungan terakhir di bawah ${ambangHipo.toInt()} mg/dL.",
                    detailKlinis = "Terjadi glukosa kapiler < ${ambangHipo.toInt()} mg/dL pada ≥ 2 dari 3 pemantauan valid terbaru.",
                    sumberPedoman = aturanMap["R10"]?.sumberPedoman ?: "PERKENI PGDM 2021 (hlm. 24)",
                    versiAturan = versiAktif
                )
            )
        }

        // Target Individual & Standar
        val ind = TargetIndividual.fromJson(pasien.targetIndividualAktif)
        val targetA1cDb = targetList.find {
            TipeDiabetes.fromLabel(it.tipeDiabetes) == tipe && it.parameter.equals("HbA1c", ignoreCase = true)
        }?.batasAtas ?: 7.0
        val batasAtasA1c = if (ind?.aktif == true && ind.parameter.equals("HbA1c", ignoreCase = true)) {
            ind.batasAtas
        } else {
            targetA1cDb
        }

        // R11: HbA1c di Atas Target Berturut-turut (2x berturut-turut)
        if (!isHba1cTidakDinilai(pasien) && terbaru.hba1c != null && sebelumnya?.hba1c != null &&
            (aturanMap["R11"]?.statusAktif != false)
        ) {
            if (terbaru.hba1c >= batasAtasA1c && sebelumnya.hba1c >= batasAtasA1c) {
                hasil.add(
                    HasilPeringatan(
                        kodeAturan = "R11",
                        namaPeringatan = "HbA1c di Atas Target (< $batasAtasA1c%) Berturut-turut",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = "HbA1c dua pemeriksaan berturut-turut: ${sebelumnya.hba1c}% dan ${terbaru.hba1c}%.",
                        detailKlinis = "HbA1c berada di atas target berlaku pada 2 pemeriksaan valid berturut-turut.",
                        sumberPedoman = aturanMap["R11"]?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026, Tabel 14 (hlm. 64)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R1: Di Luar Target Glikemik / HbA1c (INFORMASI)
        val statusWaktu = cekStatusPenilaianWaktu(pasien.tipeDiabetes, terbaru.jenisWaktu)
        val waktu = JenisWaktuGlukosa.fromLabel(terbaru.jenisWaktu)
        val g = terbaru.glukosaKapiler
        var glukDiLuarTarget = false
        var ketGluk = ""

        if (statusWaktu.dinilai) {
            if (ind?.aktif == true && ind.parameter.equals("Glukosa", ignoreCase = true) &&
                ind.jenisWaktu.equals(terbaru.jenisWaktu, ignoreCase = true)
            ) {
                val bawah = ind.batasBawah ?: 0.0
                val atas = ind.batasAtas
                if (g < bawah || g > atas) {
                    glukDiLuarTarget = true
                    ketGluk = "Glukosa ${terbaru.jenisWaktu.lowercase()} ${g.toInt()} mg/dL (target individual ${bawah.toInt()}–${atas.toInt()} mg/dL)"
                }
            } else {
                when (tipe) {
                    TipeDiabetes.DMT2_DEWASA, TipeDiabetes.DMT1_DEWASA -> {
                        if ((waktu == JenisWaktuGlukosa.PUASA || waktu == JenisWaktuGlukosa.SEBELUM_MAKAN) && (g < 80 || g > 130)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa ${terbaru.jenisWaktu.lowercase()} ${g.toInt()} mg/dL (target 80–130 mg/dL)"
                        } else if ((waktu == JenisWaktuGlukosa.SATU_JAM_PP || waktu == JenisWaktuGlukosa.DUA_JAM_PP) && g >= 180) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa ${terbaru.jenisWaktu} ${g.toInt()} mg/dL (target < 180 mg/dL)"
                        }
                    }
                    TipeDiabetes.DMT2_ANAK_REMAJA -> {
                        if (waktu == JenisWaktuGlukosa.PUASA && (g < 70 || g > 130)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa puasa ${g.toInt()} mg/dL (target 70–130 mg/dL)"
                        }
                    }
                    TipeDiabetes.DMT1_ANAK_REMAJA -> {
                        if ((waktu == JenisWaktuGlukosa.PUASA || waktu == JenisWaktuGlukosa.SEBELUM_MAKAN) && (g < 70 || g > 130)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa sebelum makan ${g.toInt()} mg/dL (target 70–130 mg/dL)"
                        } else if ((waktu == JenisWaktuGlukosa.SATU_JAM_PP || waktu == JenisWaktuGlukosa.DUA_JAM_PP) && (g < 90 || g > 180)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa sesudah makan ${g.toInt()} mg/dL (target 90–180 mg/dL)"
                        } else if (waktu == JenisWaktuGlukosa.SEBELUM_TIDUR && (g < 80 || g > 140)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa sebelum tidur ${g.toInt()} mg/dL (target 80–140 mg/dL)"
                        }
                    }
                    TipeDiabetes.GESTASIONAL -> {
                        if ((waktu == JenisWaktuGlukosa.PUASA || waktu == JenisWaktuGlukosa.SEBELUM_MAKAN) && g >= 95) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa puasa ${g.toInt()} mg/dL (target < 95 mg/dL)"
                        } else if (waktu == JenisWaktuGlukosa.SATU_JAM_PP && g >= 140) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa 1 jam PP ${g.toInt()} mg/dL (target < 140 mg/dL)"
                        } else if (waktu == JenisWaktuGlukosa.DUA_JAM_PP && g >= 120) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa 2 jam PP ${g.toInt()} mg/dL (target < 120 mg/dL)"
                        }
                    }
                }
            }
        }

        val a1cDiLuarTarget = !isHba1cTidakDinilai(pasien) && (terbaru.hba1c ?: 0.0) >= batasAtasA1c
        if ((glukDiLuarTarget || a1cDiLuarTarget) && (aturanMap["R1"]?.statusAktif != false)) {
            val bagian = buildList {
                if (glukDiLuarTarget) add(ketGluk)
                if (a1cDiLuarTarget) add("HbA1c ${terbaru.hba1c}% (target < $batasAtasA1c%)")
            }
            hasil.add(
                HasilPeringatan(
                    kodeAturan = "R1",
                    namaPeringatan = "Hasil di Luar Target Glikemik",
                    tingkatPrioritas = TingkatPrioritas.INFORMASI,
                    ringkasan = bagian.joinToString(" • "),
                    detailKlinis = "Parameter pemeriksaan berada di luar target untuk ${pasien.tipeDiabetes}: ${bagian.joinToString("; ")}.",
                    sumberPedoman = if (ind?.aktif == true) {
                        "Target Individual Dokter (${ind.alasanKlinis})"
                    } else {
                        "Pedoman Nasional Pelayanan Kedokteran (PNPK) & PERKENI"
                    },
                    versiAturan = versiAktif
                )
            )
        }

        return hasil.sortedBy { it.tingkatPrioritas.urutan }
    }
}
