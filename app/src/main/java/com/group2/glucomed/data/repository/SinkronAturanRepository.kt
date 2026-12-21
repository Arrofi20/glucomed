package com.group2.glucomed.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.group2.glucomed.data.local.PreferensiSesiDataStore
import com.group2.glucomed.data.local.dao.AturanDao
import com.group2.glucomed.data.local.entity.AturanPeringatan
import com.group2.glucomed.data.local.entity.AturanTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

/**
 * Sinkronisasi aturan klinis otomatis dari Pakar ke Dokter melalui Firestore (rules/latest)
 * tanpa menyertakan data pasien maupun identitas akun.
 */
class SinkronAturanRepository(
    private val aturanDao: AturanDao,
    private val preferensi: PreferensiSesiDataStore,
    private val firestoreProvider: () -> FirebaseFirestore? = {
        runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    }
) : AturanRepository {

    override fun amatiAturanTargetLokal(): Flow<List<AturanTarget>> =
        aturanDao.amatiAturanTarget()

    override fun amatiAturanPeringatanLokal(): Flow<List<AturanPeringatan>> =
        aturanDao.amatiAturanPeringatan()

    override suspend fun inisialisasiAturanBawaanJikaKosong() {
        val existingTargets = aturanDao.ambilSemuaAturanTarget()
        val existingKeys = existingTargets.map {
            "${it.tipeDiabetes.lowercase()}|${it.parameter.lowercase()}|${it.jenisWaktuAcuan.lowercase()}"
        }.toSet()
        val missingTargets = aturanTargetBawaan().filter {
            "${it.tipeDiabetes.lowercase()}|${it.parameter.lowercase()}|${it.jenisWaktuAcuan.lowercase()}" !in existingKeys
        }
        if (missingTargets.isNotEmpty()) {
            aturanDao.simpanSemuaTarget(missingTargets)
        }

        val existingPeringatan = aturanDao.ambilSemuaAturanPeringatan()
        val existingKodes = existingPeringatan.map { it.kode }.toSet()
        val missingPeringatan = aturanPeringatanBawaan().filter { it.kode !in existingKodes }
        if (missingPeringatan.isNotEmpty()) {
            aturanDao.simpanSemuaPeringatan(missingPeringatan)
        }
    }

    override suspend fun ubahAturanTarget(target: AturanTarget) {
        aturanDao.updateAturanTarget(target.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun ubahAturanPeringatan(peringatan: AturanPeringatan) {
        aturanDao.updateAturanPeringatan(peringatan.copy(updatedAt = System.currentTimeMillis()))
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun cekPembaruanAturanCloud(): Result<PaketAturanCloud?> {
        return runCatching {
            val db = firestoreProvider() ?: return@runCatching null
            val snapshot = db.collection("rules").document("latest").get().await()
            if (!snapshot.exists()) return@runCatching null

            val cloudVersi = snapshot.getString("versi") ?: return@runCatching null
            val sesi = preferensi.sesiFlow.first()
            if (cloudVersi == sesi.versiAturanLokal) return@runCatching null

            val rawTargets = snapshot.get("daftarTarget") as? List<Map<String, Any?>>
            val daftarTargetCloud = if (!rawTargets.isNullOrEmpty()) {
                rawTargets.mapIndexed { idx, m ->
                    AturanTarget(
                        id = (m["id"] as? Number)?.toLong() ?: (idx + 1L),
                        tipeDiabetes = m["tipeDiabetes"] as? String ?: "",
                        kelompokUsia = m["kelompokUsia"] as? String ?: "DEWASA",
                        parameter = m["parameter"] as? String ?: "Glukosa",
                        jenisWaktuAcuan = m["jenisWaktuAcuan"] as? String ?: "Puasa",
                        batasBawah = (m["batasBawah"] as? Number)?.toDouble(),
                        batasAtas = (m["batasAtas"] as? Number)?.toDouble() ?: 130.0,
                        satuan = m["satuan"] as? String ?: "mg/dL",
                        sumberPedoman = m["sumberPedoman"] as? String ?: "PNPK & PERKENI",
                        catatanPerubahan = m["catatanPerubahan"] as? String,
                        versi = cloudVersi
                    )
                }
            } else {
                aturanDao.ambilSemuaAturanTarget().map { it.copy(versi = cloudVersi) }
            }

            val rawPeringatan = snapshot.get("daftarPeringatan") as? List<Map<String, Any?>>
            val daftarPeringatanCloud = if (!rawPeringatan.isNullOrEmpty()) {
                rawPeringatan.map { m ->
                    AturanPeringatan(
                        kode = m["kode"] as? String ?: "R1",
                        namaPeringatan = m["namaPeringatan"] as? String ?: "",
                        parameterAmbang = m["parameterAmbang"] as? String ?: "",
                        tingkatPrioritas = m["tingkatPrioritas"] as? String ?: "PERHATIAN",
                        pesanPeringatan = m["pesanPeringatan"] as? String ?: "",
                        sumberPedoman = m["sumberPedoman"] as? String ?: "PNPK & PERKENI",
                        statusAktif = m["statusAktif"] as? Boolean ?: true,
                        catatanPerubahan = m["catatanPerubahan"] as? String,
                        versi = cloudVersi
                    )
                }
            } else {
                aturanDao.ambilSemuaAturanPeringatan().map { it.copy(versi = cloudVersi) }
            }

            PaketAturanCloud(
                versi = cloudVersi,
                sumberPedoman = snapshot.getString("sumberPedoman") ?: "PNPK & PERKENI",
                catatanPerubahan = snapshot.getString("catatanPerubahan") ?: "Pembaruan parameter klinis.",
                glinidAktif = snapshot.getBoolean("glinidAktif") ?: false,
                daftarTarget = daftarTargetCloud,
                daftarPeringatan = daftarPeringatanCloud
            )
        }
    }

    override suspend fun terapkanAturanLokal(paket: PaketAturanCloud): Result<Unit> {
        return runCatching {
            aturanDao.simpanSemuaTarget(paket.daftarTarget)
            aturanDao.simpanSemuaPeringatan(paket.daftarPeringatan)
            preferensi.simpanVersiAturanLokal(paket.versi, paket.glinidAktif)
            preferensi.setVersiDitunda(null)
        }
    }

    override suspend fun terbitkanAturanPakar(paket: PaketAturanCloud): Result<Unit> {
        return runCatching {
            val targetTerbaru = paket.daftarTarget.ifEmpty { aturanDao.ambilSemuaAturanTarget() }
                .map { it.copy(versi = paket.versi, updatedAt = System.currentTimeMillis()) }
            val peringatanTerbaru = paket.daftarPeringatan.ifEmpty { aturanDao.ambilSemuaAturanPeringatan() }
                .map {
                    val aktif = if (it.kode == "R6") paket.glinidAktif else it.statusAktif
                    it.copy(statusAktif = aktif, versi = paket.versi, updatedAt = System.currentTimeMillis())
                }

            aturanDao.simpanSemuaTarget(targetTerbaru)
            aturanDao.simpanSemuaPeringatan(peringatanTerbaru)
            preferensi.simpanVersiAturanLokal(paket.versi, paket.glinidAktif)

            val db = firestoreProvider()
            if (db != null) {
                val payload = mapOf(
                    "versi" to paket.versi,
                    "sumberPedoman" to paket.sumberPedoman,
                    "catatanPerubahan" to paket.catatanPerubahan,
                    "glinidAktif" to paket.glinidAktif,
                    "updatedAt" to System.currentTimeMillis(),
                    "daftarTarget" to targetTerbaru.map { t ->
                        mapOf(
                            "id" to t.id,
                            "tipeDiabetes" to t.tipeDiabetes,
                            "kelompokUsia" to t.kelompokUsia,
                            "parameter" to t.parameter,
                            "jenisWaktuAcuan" to t.jenisWaktuAcuan,
                            "batasBawah" to t.batasBawah,
                            "batasAtas" to t.batasAtas,
                            "satuan" to t.satuan,
                            "sumberPedoman" to t.sumberPedoman,
                            "catatanPerubahan" to t.catatanPerubahan
                        )
                    },
                    "daftarPeringatan" to peringatanTerbaru.map { p ->
                        mapOf(
                            "kode" to p.kode,
                            "namaPeringatan" to p.namaPeringatan,
                            "parameterAmbang" to p.parameterAmbang,
                            "tingkatPrioritas" to p.tingkatPrioritas,
                            "pesanPeringatan" to p.pesanPeringatan,
                            "sumberPedoman" to p.sumberPedoman,
                            "statusAktif" to p.statusAktif,
                            "catatanPerubahan" to p.catatanPerubahan
                        )
                    }
                )
                db.collection("rules").document("latest").set(payload).await()
            }
        }
    }

    private fun aturanTargetBawaan(): List<AturanTarget> = listOf(
        // DMT2 Dewasa
        AturanTarget(1, "DMT2 Dewasa", "DEWASA", "HbA1c", "Umum", null, 7.0, "%", "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026, Tabel 14 (hlm. 64); PERKENI DMT2 2024, Tabel 7 (hlm. 31–32)"),
        AturanTarget(2, "DMT2 Dewasa", "DEWASA", "Glukosa", "Puasa", 80.0, 130.0, "mg/dL", "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026, Tabel 14 (hlm. 64); PERKENI DMT2 2024, Tabel 7 (hlm. 31–32)"),
        AturanTarget(3, "DMT2 Dewasa", "DEWASA", "Glukosa", "2 jam PP", null, 180.0, "mg/dL", "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026, Tabel 14 (hlm. 64); PERKENI DMT2 2024, Tabel 7 (hlm. 31–32)"),
        // DMT2 Anak/Remaja
        AturanTarget(4, "DMT2 Anak/Remaja", "ANAK_REMAJA", "HbA1c", "Umum", null, 7.0, "%", "PNPK DM pada Anak 2024, Monitoring DM Tipe-2 (hlm. 103–104)"),
        AturanTarget(5, "DMT2 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Puasa", 70.0, 130.0, "mg/dL", "PNPK DM pada Anak 2024, Monitoring DM Tipe-2 (hlm. 103–104)"),
        // DMT1 Anak/Remaja (Kolom ISPAD)
        AturanTarget(6, "DMT1 Anak/Remaja", "ANAK_REMAJA", "HbA1c", "Umum", null, 7.0, "%", "PNPK DM pada Anak 2024, hlm. 51 & Tabel 7 hlm. 52 (Kolom ISPAD)"),
        AturanTarget(7, "DMT1 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Sebelum makan", 70.0, 130.0, "mg/dL", "PNPK DM pada Anak 2024, hlm. 51 & Tabel 7 hlm. 52 (Kolom ISPAD)"),
        AturanTarget(10, "DMT1 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Sesudah makan", 90.0, 180.0, "mg/dL", "PNPK DM pada Anak 2024, hlm. 51 & Tabel 7 hlm. 52 (Kolom ISPAD)"),
        AturanTarget(11, "DMT1 Anak/Remaja", "ANAK_REMAJA", "Glukosa", "Sebelum tidur", 80.0, 140.0, "mg/dL", "PNPK DM pada Anak 2024, hlm. 51 & Tabel 7 hlm. 52 (Kolom ISPAD)"),
        // DMT1 Dewasa
        AturanTarget(8, "DMT1 Dewasa", "DEWASA", "HbA1c", "Umum", null, 7.0, "%", "PERKENI Terapi Insulin pada Pasien DM 2021, Tabel III.2 (hlm. 14); PERKENI PGDM 2021, Tabel 1 (hlm. 8)"),
        AturanTarget(12, "DMT1 Dewasa", "DEWASA", "Glukosa", "Puasa", 80.0, 130.0, "mg/dL", "PERKENI Terapi Insulin pada Pasien DM 2021, Tabel III.2 (hlm. 14); PERKENI PGDM 2021, Tabel 1 (hlm. 8)"),
        AturanTarget(13, "DMT1 Dewasa", "DEWASA", "Glukosa", "2 jam PP", null, 180.0, "mg/dL", "PERKENI Terapi Insulin pada Pasien DM 2021, Tabel III.2 (hlm. 14); PERKENI PGDM 2021, Tabel 1 (hlm. 8)"),
        // Gestasional (DMG)
        AturanTarget(9, "Gestasional (DMG)", "DEWASA", "Glukosa", "Puasa", null, 95.0, "mg/dL", "PERKENI Hiperglikemia dalam Kehamilan 2021 (hlm. 21 & 27); PERKENI PGDM 2021, Tabel 3 (hlm. 9)"),
        AturanTarget(14, "Gestasional (DMG)", "DEWASA", "Glukosa", "1 jam PP", null, 140.0, "mg/dL", "PERKENI Hiperglikemia dalam Kehamilan 2021 (hlm. 21 & 27); PERKENI PGDM 2021, Tabel 3 (hlm. 9)"),
        AturanTarget(15, "Gestasional (DMG)", "DEWASA", "Glukosa", "2 jam PP", null, 120.0, "mg/dL", "PERKENI Hiperglikemia dalam Kehamilan 2021 (hlm. 21 & 27); PERKENI PGDM 2021, Tabel 3 (hlm. 9)")
    )

    private fun aturanPeringatanBawaan(): List<AturanPeringatan> = listOf(
        AturanPeringatan("R1", "Di luar target", "TargetAcuan", "INFORMASI", "Glukosa kapiler atau HbA1c di luar target acuan.", "AturanTarget / TargetIndividual"),
        AturanPeringatan("R2", "Ambang Hipoglikemia Kapiler & Berulang", "70", "PERHATIAN", "Glukosa < 70 mg/dL (tunggal maupun ≥ 2 dari 3 kunjungan terakhir).", "PERKENI PGDM 2021 (hlm. 24)"),
        AturanPeringatan("R3", "Kontraindikasi Alergi Obat Tercatat", "AlergiCocok", "KRITIS", "Obat aktif terkonfirmasi lengkap cocok dengan riwayat alergi pasien.", "Aturan keselamatan klinis GlucoMed"),
        AturanPeringatan("R4", "Kontraindikasi Metformin pada eGFR < 30", "30", "KRITIS", "Metformin aktif & eGFR terbaru < 30 mL/menit/1,73 m².", "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)"),
        AturanPeringatan("R5", "Peninjauan Dosis Metformin pada eGFR 30–59", "30|60", "PERHATIAN", "Metformin aktif & eGFR terbaru 30 sampai < 60 mL/menit/1,73 m².", "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)"),
        AturanPeringatan("R6", "Perhatian Glinid pada eGFR < 30 (Bila Diaktifkan)", "30", "PERHATIAN", "Repaglinid/Nateglinid aktif & eGFR terbaru < 30 mL/menit.", "PNPK DMT2 Dewasa 2026 (hlm. 36–37); Nonaktif bawaan (PERKENI 2024 hlm. 65)", statusAktif = false),
        AturanPeringatan("R7", "DM Tipe 1 Tanpa Terapi Insulin", "TanpaInsulin", "PERHATIAN", "Pasien DM Tipe 1 dengan daftar obat terkonfirmasi lengkap tanpa insulin.", "PERKENI Petunjuk Praktis Terapi Insulin pada Pasien DM 2021, Bagian C.1 (hlm. 10–12)"),
        AturanPeringatan("R8", "DM Gestasional dengan Obat Antidiabetes Oral", "ObatOralDMG", "PERHATIAN", "Pasien DMG dengan daftar obat terkonfirmasi lengkap memuat obat oral.", "PERKENI Diagnosis dan Penatalaksanaan Hiperglikemia dalam Kehamilan 2021 (hlm. 23–24)"),
        AturanPeringatan("R9", "Hiperglikemia Tinggi & Kondisi Katabolik (DMT2)", "9.0|300", "PERHATIAN", "HbA1c > 9% ATAU Glukosa ≥ 300 mg/dL ATAU Kondisi Katabolik = Ya.", "PNPK DMT2 Dewasa 2026 (hlm. 42)"),
        AturanPeringatan("R10", "Glukosa <70 berulang", "70", "PERHATIAN", "Glukosa kapiler <70 mg/dL pada ≥2 dari 3 kunjungan valid terbaru.", "PERKENI PGDM 2021 (hlm. 24)"),
        AturanPeringatan("R11", "HbA1c di Atas Target 2 Kali Berturut-turut", "2", "PERHATIAN", "HbA1c melampaui target berlaku pada 2 pemeriksaan valid berturut-turut.", "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026, Tabel 14 (hlm. 64)")
    )
}
