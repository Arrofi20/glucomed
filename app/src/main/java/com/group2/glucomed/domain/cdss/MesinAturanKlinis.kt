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

    private fun cariTarget(
        targetList: List<AturanTarget>,
        tipe: TipeDiabetes,
        parameter: String,
        jenisWaktu: String
    ): AturanTarget? = targetList.find {
        TipeDiabetes.fromLabel(it.tipeDiabetes) == tipe &&
                it.parameter.equals(parameter, ignoreCase = true) &&
                it.jenisWaktuAcuan.equals(jenisWaktu, ignoreCase = true)
    }

    fun formatAngkaRingkas(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()

    fun parseAmbangR9(raw: String?): Pair<Double, Double> {
        if (raw.isNullOrBlank()) return 9.0 to 300.0
        val parts = raw.split("|", ",", ";").mapNotNull { it.trim().toDoubleOrNull() }
        return when {
            parts.size >= 2 -> parts[0] to parts[1]
            parts.size == 1 -> parts[0] to 300.0
            else -> 9.0 to 300.0
        }
    }

    fun parseAmbangR5(raw: String?): Pair<Double, Double> {
        if (raw.isNullOrBlank()) return 30.0 to 60.0
        val parts = raw.split("|", "-", ",", ";").mapNotNull { it.trim().toDoubleOrNull() }
        return when {
            parts.size >= 2 -> parts[0] to parts[1]
            parts.size == 1 -> 30.0 to parts[0]
            else -> 30.0 to 60.0
        }
    }

    fun ambilTargetHba1cStandar(tipeDiabetes: String, targetList: List<AturanTarget>): Double {
        val tipe = TipeDiabetes.fromLabel(tipeDiabetes)
        return cariTarget(targetList, tipe, "HbA1c", "Umum")?.batasAtas ?: 7.0
    }

    fun ambilTargetGlukosaGrafik(
        pasien: Pasien,
        targetList: List<AturanTarget>
    ): Double {
        val ind = TargetIndividual.fromJson(pasien.targetIndividualAktif)
        if (ind?.aktif == true && ind.parameter.equals("Glukosa", ignoreCase = true)) {
            return ind.batasAtas
        }
        return when (TipeDiabetes.fromLabel(pasien.tipeDiabetes)) {
            TipeDiabetes.GESTASIONAL ->
                cariTarget(targetList, TipeDiabetes.GESTASIONAL, "Glukosa", "Puasa")?.batasAtas ?: 95.0
            TipeDiabetes.DMT2_ANAK_REMAJA ->
                cariTarget(targetList, TipeDiabetes.DMT2_ANAK_REMAJA, "Glukosa", "Puasa")?.batasAtas ?: 130.0
            TipeDiabetes.DMT1_ANAK_REMAJA ->
                cariTarget(targetList, TipeDiabetes.DMT1_ANAK_REMAJA, "Glukosa", "Sebelum makan")?.batasAtas ?: 130.0
            TipeDiabetes.DMT1_DEWASA ->
                cariTarget(targetList, TipeDiabetes.DMT1_DEWASA, "Glukosa", "Puasa")?.batasAtas ?: 130.0
            TipeDiabetes.DMT2_DEWASA ->
                cariTarget(targetList, TipeDiabetes.DMT2_DEWASA, "Glukosa", "Puasa")?.batasAtas ?: 130.0
        }
    }

    fun cekStatusPenilaianWaktu(
        tipeDiabetes: String,
        jenisWaktu: String,
        targetList: List<AturanTarget> = emptyList()
    ): StatusPenilaianWaktu {
        val tipe = TipeDiabetes.fromLabel(tipeDiabetes)
        val waktu = JenisWaktuGlukosa.fromLabel(jenisWaktu)

        return when (tipe) {
            TipeDiabetes.DMT2_DEWASA -> {
                val puasa = cariTarget(targetList, tipe, "Glukosa", "Puasa")
                val pp = cariTarget(targetList, tipe, "Glukosa", "2 jam PP")
                val pMin = formatAngkaRingkas(puasa?.batasBawah ?: 80.0)
                val pMax = formatAngkaRingkas(puasa?.batasAtas ?: 130.0)
                val ppMax = formatAngkaRingkas(pp?.batasAtas ?: 180.0)
                when (waktu) {
                    JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                        StatusPenilaianWaktu(true, "Target: $pMin–$pMax mg/dL")
                    JenisWaktuGlukosa.SATU_JAM_PP, JenisWaktuGlukosa.DUA_JAM_PP ->
                        StatusPenilaianWaktu(true, "Target: < $ppMax mg/dL")
                    else ->
                        StatusPenilaianWaktu(false, "Tidak Dinilai (disimpan sebagai catatan)")
                }
            }
            TipeDiabetes.DMT1_DEWASA -> {
                val puasa = cariTarget(targetList, tipe, "Glukosa", "Puasa")
                val pp = cariTarget(targetList, tipe, "Glukosa", "2 jam PP")
                val pMin = formatAngkaRingkas(puasa?.batasBawah ?: 80.0)
                val pMax = formatAngkaRingkas(puasa?.batasAtas ?: 130.0)
                val ppMax = formatAngkaRingkas(pp?.batasAtas ?: 180.0)
                when (waktu) {
                    JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                        StatusPenilaianWaktu(true, "Target: $pMin–$pMax mg/dL")
                    JenisWaktuGlukosa.SATU_JAM_PP, JenisWaktuGlukosa.DUA_JAM_PP ->
                        StatusPenilaianWaktu(true, "Target: < $ppMax mg/dL")
                    else ->
                        StatusPenilaianWaktu(false, "Tidak Dinilai (disimpan sebagai catatan)")
                }
            }
            TipeDiabetes.DMT2_ANAK_REMAJA -> {
                val puasa = cariTarget(targetList, tipe, "Glukosa", "Puasa")
                val pMin = formatAngkaRingkas(puasa?.batasBawah ?: 70.0)
                val pMax = formatAngkaRingkas(puasa?.batasAtas ?: 130.0)
                when (waktu) {
                    JenisWaktuGlukosa.PUASA ->
                        StatusPenilaianWaktu(true, "Target: $pMin–$pMax mg/dL (PNPK Anak 2024)")
                    else ->
                        StatusPenilaianWaktu(false, "Tidak Dinilai (PNPK Anak 2024 hanya menilai Puasa & HbA1c)")
                }
            }
            TipeDiabetes.DMT1_ANAK_REMAJA -> {
                val pre = cariTarget(targetList, tipe, "Glukosa", "Sebelum makan")
                val pp = cariTarget(targetList, tipe, "Glukosa", "Sesudah makan")
                val tidur = cariTarget(targetList, tipe, "Glukosa", "Sebelum tidur")
                val preMin = formatAngkaRingkas(pre?.batasBawah ?: 70.0)
                val preMax = formatAngkaRingkas(pre?.batasAtas ?: 130.0)
                val ppMin = formatAngkaRingkas(pp?.batasBawah ?: 90.0)
                val ppMax = formatAngkaRingkas(pp?.batasAtas ?: 180.0)
                val tMin = formatAngkaRingkas(tidur?.batasBawah ?: 80.0)
                val tMax = formatAngkaRingkas(tidur?.batasAtas ?: 140.0)
                when (waktu) {
                    JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                        StatusPenilaianWaktu(true, "Target: $preMin–$preMax mg/dL (ISPAD)")
                    JenisWaktuGlukosa.SATU_JAM_PP, JenisWaktuGlukosa.DUA_JAM_PP ->
                        StatusPenilaianWaktu(true, "Target: $ppMin–$ppMax mg/dL (ISPAD)")
                    JenisWaktuGlukosa.SEBELUM_TIDUR ->
                        StatusPenilaianWaktu(true, "Target: $tMin–$tMax mg/dL (ISPAD)")
                    JenisWaktuGlukosa.SEWAKTU ->
                        StatusPenilaianWaktu(false, "Tidak Dinilai (Sewaktu)")
                }
            }
            TipeDiabetes.GESTASIONAL -> {
                val puasa = cariTarget(targetList, tipe, "Glukosa", "Puasa")
                val pp1 = cariTarget(targetList, tipe, "Glukosa", "1 jam PP")
                val pp2 = cariTarget(targetList, tipe, "Glukosa", "2 jam PP")
                val pMax = formatAngkaRingkas(puasa?.batasAtas ?: 95.0)
                val pp1Max = formatAngkaRingkas(pp1?.batasAtas ?: 140.0)
                val pp2Max = formatAngkaRingkas(pp2?.batasAtas ?: 120.0)
                when (waktu) {
                    JenisWaktuGlukosa.PUASA, JenisWaktuGlukosa.SEBELUM_MAKAN ->
                        StatusPenilaianWaktu(true, "Target: < $pMax mg/dL")
                    JenisWaktuGlukosa.SATU_JAM_PP ->
                        StatusPenilaianWaktu(true, "Target: < $pp1Max mg/dL")
                    JenisWaktuGlukosa.DUA_JAM_PP ->
                        StatusPenilaianWaktu(true, "Target: < $pp2Max mg/dL")
                    else ->
                        StatusPenilaianWaktu(false, "Tidak Dinilai")
                }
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
                        detailKlinis = "Daftar obat saat ini yang terkonfirmasi lengkap memuat ${cocok.joinToString(", ")}, yang tercatat dalam riwayat alergi pasien.",
                        sumberPedoman = aturanMap["R3"]?.sumberPedoman ?: "Aturan keselamatan klinis GlucoMed",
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
                val (r5Min, r5Max) = parseAmbangR5(aturanMap["R5"]?.parameterAmbang)
                if (egfrVal < batasKritis && (aturanMap["R4"]?.statusAktif != false)) {
                    hasil.add(
                        HasilPeringatan(
                            kodeAturan = "R4",
                            namaPeringatan = "Kontraindikasi Metformin (eGFR ${egfrVal.toInt()} mL/menit)",
                            tingkatPrioritas = TingkatPrioritas.KRITIS,
                            ringkasan = "Metformin tercatat dengan eGFR < ${formatAngkaRingkas(batasKritis)} mL/menit/1,73 m².",
                            detailKlinis = "Metformin dikontraindikasikan pada pasien dengan LFG / eGFR < ${formatAngkaRingkas(batasKritis)} mL/menit/1,73 m² karena peningkatan risiko asidosis laktat.",
                            sumberPedoman = aturanMap["R4"]?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)",
                            versiAturan = versiAktif
                        )
                    )
                } else if (egfrVal >= r5Min && egfrVal < r5Max && (aturanMap["R5"]?.statusAktif != false)) {
                    hasil.add(
                        HasilPeringatan(
                            kodeAturan = "R5",
                            namaPeringatan = "Tinjau Dosis Metformin (eGFR ${egfrVal.toInt()} mL/menit)",
                            tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                            ringkasan = "eGFR berada pada rentang ${formatAngkaRingkas(r5Min)}–${formatAngkaRingkas(r5Max - 1)} mL/menit/1,73 m².",
                            detailKlinis = "Pada pasien dengan eGFR ${formatAngkaRingkas(r5Min)} sampai < ${formatAngkaRingkas(r5Max)} mL/menit/1,73 m², penggunaan metformin memerlukan peninjauan penyesuaian dosis maksimal dan pemantauan fungsi ginjal berkala.",
                            sumberPedoman = aturanMap["R5"]?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)",
                            versiAturan = versiAktif
                        )
                    )
                }
            }
        }

        // R6: Glinid & eGFR < ambang (jika diaktifkan Pakar)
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
                        ringkasan = "Penggunaan golongan glinid pada eGFR < ${formatAngkaRingkas(batasGlinid)} mL/menit memerlukan kehati-hatian.",
                        detailKlinis = "Terapi repaglinid/nateglinid pada gangguan fungsi ginjal berat (eGFR < ${formatAngkaRingkas(batasGlinid)} mL/menit) perlu evaluasi titrasi dosis ketat untuk mencegah hipoglikemia.",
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
                        detailKlinis = "Pasien dengan Diabetes Melitus Tipe 1 memerlukan terapi insulin eksogen berkelanjutan. Pastikan kelengkapan pencatatan regimen insulin pasien.",
                        sumberPedoman = aturanMap["R7"]?.sumberPedoman ?: "PERKENI Petunjuk Praktis Terapi Insulin pada Pasien DM 2021, Bagian C.1 (hlm. 10–12)",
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
                        namaPeringatan = "Obat Antidiabetes Oral pada DM Gestasional",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = "Tercatat terapi oral (${obatOral.joinToString(", ")}) selama kehamilan.",
                        detailKlinis = "Pada penatalaksanaan hiperglikemia dalam kehamilan / DM Gestasional, insulin merupakan pilihan utama apabila terapi nutrisi medis belum mencapai target glikemik.",
                        sumberPedoman = aturanMap["R8"]?.sumberPedoman ?: "PERKENI Diagnosis dan Penatalaksanaan Hiperglikemia dalam Kehamilan 2021 (hlm. 23–24)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R2: Hipoglikemia Kapiler < ambang hipoglikemia (PERHATIAN)
        val ambangHipo = ambangNumerik("R2", 70.0)
        if (terbaru.glukosaKapiler < ambangHipo && (aturanMap["R2"]?.statusAktif != false)) {
            hasil.add(
                HasilPeringatan(
                    kodeAturan = "R2",
                    namaPeringatan = "Glukosa Darah Rendah (${terbaru.glukosaKapiler.toInt()} mg/dL)",
                    tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                    ringkasan = "Hasil glukometer berada di bawah ambang hipoglikemia (< ${formatAngkaRingkas(ambangHipo)} mg/dL).",
                    detailKlinis = "Kadar glukosa darah kapiler ${terbaru.glukosaKapiler.toInt()} mg/dL (< ${formatAngkaRingkas(ambangHipo)} mg/dL) menandakan kejadian hipoglikemia yang memerlukan evaluasi gejala, asupan karbohidrat, serta penyesuaian regimen terapi.",
                    sumberPedoman = aturanMap["R2"]?.sumberPedoman ?: "PERKENI Pemantauan Glukosa Darah Mandiri (PGDM) 2021 (hlm. 24)",
                    versiAturan = versiAktif
                )
            )
        }

        // R9: Hiperglikemia Tinggi / Kondisi Katabolik (DMT2 Dewasa)
        if (tipe == TipeDiabetes.DMT2_DEWASA && (aturanMap["R9"]?.statusAktif != false)) {
            val (ambangA1cTinggi, ambangGlukTinggi) = parseAmbangR9(aturanMap["R9"]?.parameterAmbang)
            val a1cTinggi = (terbaru.hba1c ?: 0.0) > ambangA1cTinggi
            val glukTinggi = terbaru.glukosaKapiler >= ambangGlukTinggi
            val katabolikYa = terbaru.kondisiKatabolik == KondisiKatabolik.YA.name
            if (a1cTinggi || glukTinggi || katabolikYa) {
                val alasan = buildList {
                    if (a1cTinggi) add("HbA1c ${terbaru.hba1c}% (> ${formatAngkaRingkas(ambangA1cTinggi)}%)")
                    if (glukTinggi) add("Glukosa ${terbaru.glukosaKapiler.toInt()} mg/dL (≥ ${formatAngkaRingkas(ambangGlukTinggi)} mg/dL)")
                    if (katabolikYa) add("Tanda klinis kondisi katabolik = Ya")
                }
                hasil.add(
                    HasilPeringatan(
                        kodeAturan = "R9",
                        namaPeringatan = "Hiperglikemia Tinggi / Kondisi Katabolik",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = alasan.joinToString(" • "),
                        detailKlinis = "Ditemukan indikator hiperglikemia berat atau katabolik (${alasan.joinToString(", ")}). Pertimbangkan inisiasi terapi insulin sesuai alur tata laksana klinis.",
                        sumberPedoman = aturanMap["R9"]?.sumberPedoman ?: "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026 (hlm. 42)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R10: Hipoglikemia Berulang (>= 2 dari 3 kunjungan terbaru < ambang hipoglikemia)
        val tigaTerakhir = urutKunjungan.takeLast(3)
        val jumlahHipo = tigaTerakhir.count { it.glukosaKapiler < ambangHipo }
        if (jumlahHipo >= 2 && (aturanMap["R10"]?.statusAktif != false)) {
            hasil.add(
                HasilPeringatan(
                    kodeAturan = "R10",
                    namaPeringatan = "Hipoglikemia Berulang (< ${formatAngkaRingkas(ambangHipo)} mg/dL)",
                    tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                    ringkasan = "$jumlahHipo dari ${tigaTerakhir.size} kunjungan terakhir di bawah ${formatAngkaRingkas(ambangHipo)} mg/dL.",
                    detailKlinis = "Terjadi episode glukosa kapiler < ${formatAngkaRingkas(ambangHipo)} mg/dL sebanyak $jumlahHipo kali dalam 3 pemantauan valid terakhir. Evaluasi pola makan dan dosis obat pemicu hipoglikemia.",
                    sumberPedoman = aturanMap["R10"]?.sumberPedoman ?: "PERKENI Pemantauan Glukosa Darah Mandiri (PGDM) 2021 (hlm. 24)",
                    versiAturan = versiAktif
                )
            )
        }

        // Target Individual & Standar Dinamis
        val ind = TargetIndividual.fromJson(pasien.targetIndividualAktif)
        val targetA1cDb = ambilTargetHba1cStandar(pasien.tipeDiabetes, targetList)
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
                        namaPeringatan = "HbA1c di Atas Target (< ${formatAngkaRingkas(batasAtasA1c)}%) Berturut-turut",
                        tingkatPrioritas = TingkatPrioritas.PERHATIAN,
                        ringkasan = "HbA1c dua kunjungan terakhir: ${sebelumnya.hba1c}% dan ${terbaru.hba1c}%.",
                        detailKlinis = "Pemeriksaan HbA1c berada di atas target yang berlaku (< ${formatAngkaRingkas(batasAtasA1c)}%) pada dua kunjungan valid berturut-turut. Pertimbangkan evaluasi kepatuhan atau intensifikasi terapi.",
                        sumberPedoman = aturanMap["R11"]?.sumberPedoman ?: "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026, Tabel 14 (hlm. 64)",
                        versiAturan = versiAktif
                    )
                )
            }
        }

        // R1: Di Luar Target Glikemik / HbA1c (INFORMASI) — dinamis membaca targetList
        val statusWaktu = cekStatusPenilaianWaktu(pasien.tipeDiabetes, terbaru.jenisWaktu, targetList)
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
                    ketGluk = "Glukosa ${terbaru.jenisWaktu.lowercase()} ${g.toInt()} mg/dL (target individual ${formatAngkaRingkas(bawah)}–${formatAngkaRingkas(atas)} mg/dL)"
                }
            } else {
                when (tipe) {
                    TipeDiabetes.DMT2_DEWASA, TipeDiabetes.DMT1_DEWASA -> {
                        val puasa = cariTarget(targetList, tipe, "Glukosa", "Puasa")
                        val pp = cariTarget(targetList, tipe, "Glukosa", "2 jam PP")
                        val pMin = puasa?.batasBawah ?: 80.0
                        val pMax = puasa?.batasAtas ?: 130.0
                        val ppMax = pp?.batasAtas ?: 180.0
                        if ((waktu == JenisWaktuGlukosa.PUASA || waktu == JenisWaktuGlukosa.SEBELUM_MAKAN) && (g < pMin || g > pMax)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa ${terbaru.jenisWaktu.lowercase()} ${g.toInt()} mg/dL (target ${formatAngkaRingkas(pMin)}–${formatAngkaRingkas(pMax)} mg/dL)"
                        } else if ((waktu == JenisWaktuGlukosa.SATU_JAM_PP || waktu == JenisWaktuGlukosa.DUA_JAM_PP) && g >= ppMax) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa ${terbaru.jenisWaktu} ${g.toInt()} mg/dL (target < ${formatAngkaRingkas(ppMax)} mg/dL)"
                        }
                    }
                    TipeDiabetes.DMT2_ANAK_REMAJA -> {
                        val puasa = cariTarget(targetList, tipe, "Glukosa", "Puasa")
                        val pMin = puasa?.batasBawah ?: 70.0
                        val pMax = puasa?.batasAtas ?: 130.0
                        if (waktu == JenisWaktuGlukosa.PUASA && (g < pMin || g > pMax)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa puasa ${g.toInt()} mg/dL (target ${formatAngkaRingkas(pMin)}–${formatAngkaRingkas(pMax)} mg/dL)"
                        }
                    }
                    TipeDiabetes.DMT1_ANAK_REMAJA -> {
                        val pre = cariTarget(targetList, tipe, "Glukosa", "Sebelum makan")
                        val pp = cariTarget(targetList, tipe, "Glukosa", "Sesudah makan")
                        val tidur = cariTarget(targetList, tipe, "Glukosa", "Sebelum tidur")
                        val preMin = pre?.batasBawah ?: 70.0
                        val preMax = pre?.batasAtas ?: 130.0
                        val ppMin = pp?.batasBawah ?: 90.0
                        val ppMax = pp?.batasAtas ?: 180.0
                        val tMin = tidur?.batasBawah ?: 80.0
                        val tMax = tidur?.batasAtas ?: 140.0
                        if ((waktu == JenisWaktuGlukosa.PUASA || waktu == JenisWaktuGlukosa.SEBELUM_MAKAN) && (g < preMin || g > preMax)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa sebelum makan ${g.toInt()} mg/dL (target ${formatAngkaRingkas(preMin)}–${formatAngkaRingkas(preMax)} mg/dL)"
                        } else if ((waktu == JenisWaktuGlukosa.SATU_JAM_PP || waktu == JenisWaktuGlukosa.DUA_JAM_PP) && (g < ppMin || g > ppMax)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa sesudah makan ${g.toInt()} mg/dL (target ${formatAngkaRingkas(ppMin)}–${formatAngkaRingkas(ppMax)} mg/dL)"
                        } else if (waktu == JenisWaktuGlukosa.SEBELUM_TIDUR && (g < tMin || g > tMax)) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa sebelum tidur ${g.toInt()} mg/dL (target ${formatAngkaRingkas(tMin)}–${formatAngkaRingkas(tMax)} mg/dL)"
                        }
                    }
                    TipeDiabetes.GESTASIONAL -> {
                        val puasa = cariTarget(targetList, tipe, "Glukosa", "Puasa")
                        val pp1 = cariTarget(targetList, tipe, "Glukosa", "1 jam PP")
                        val pp2 = cariTarget(targetList, tipe, "Glukosa", "2 jam PP")
                        val pMax = puasa?.batasAtas ?: 95.0
                        val pp1Max = pp1?.batasAtas ?: 140.0
                        val pp2Max = pp2?.batasAtas ?: 120.0
                        if ((waktu == JenisWaktuGlukosa.PUASA || waktu == JenisWaktuGlukosa.SEBELUM_MAKAN) && g >= pMax) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa puasa ${g.toInt()} mg/dL (target < ${formatAngkaRingkas(pMax)} mg/dL)"
                        } else if (waktu == JenisWaktuGlukosa.SATU_JAM_PP && g >= pp1Max) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa 1 jam PP ${g.toInt()} mg/dL (target < ${formatAngkaRingkas(pp1Max)} mg/dL)"
                        } else if (waktu == JenisWaktuGlukosa.DUA_JAM_PP && g >= pp2Max) {
                            glukDiLuarTarget = true
                            ketGluk = "Glukosa 2 jam PP ${g.toInt()} mg/dL (target < ${formatAngkaRingkas(pp2Max)} mg/dL)"
                        }
                    }
                }
            }
        }

        val a1cDiLuarTarget = !isHba1cTidakDinilai(pasien) && (terbaru.hba1c ?: 0.0) >= batasAtasA1c
        if ((glukDiLuarTarget || a1cDiLuarTarget) && (aturanMap["R1"]?.statusAktif != false)) {
            val bagian = buildList {
                if (glukDiLuarTarget) add(ketGluk)
                if (a1cDiLuarTarget) add("HbA1c ${terbaru.hba1c}% (target < ${formatAngkaRingkas(batasAtasA1c)}%)")
            }
            hasil.add(
                HasilPeringatan(
                    kodeAturan = "R1",
                    namaPeringatan = "Hasil di Luar Target Glikemik",
                    tingkatPrioritas = TingkatPrioritas.INFORMASI,
                    ringkasan = bagian.joinToString(" • "),
                    detailKlinis = "Parameter pemeriksaan berada di luar rentang target acuan untuk kelompok ${pasien.tipeDiabetes}: ${bagian.joinToString("; ")}.",
                    sumberPedoman = if (ind?.aktif == true) {
                        "Target Individual Dokter (${ind.alasanKlinis})"
                    } else {
                        "Pedoman Nasional Pelayanan Kedokteran (PNPK) & Konsensus PERKENI"
                    },
                    versiAturan = versiAktif
                )
            )
        }

        return hasil.sortedBy { it.tingkatPrioritas.urutan }
    }
}
