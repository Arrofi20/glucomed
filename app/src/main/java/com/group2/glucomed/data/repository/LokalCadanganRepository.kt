package com.group2.glucomed.data.repository

import android.content.Context
import android.net.Uri
import com.group2.glucomed.data.local.dao.AkunDao
import com.group2.glucomed.data.local.dao.KunjunganDao
import com.group2.glucomed.data.local.dao.PasienDao
import com.group2.glucomed.data.local.entity.Akun
import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.domain.model.PeranAkun
import org.json.JSONArray
import org.json.JSONObject

class LokalCadanganRepository(
    private val context: Context,
    private val akunDao: AkunDao,
    private val pasienDao: PasienDao,
    private val kunjunganDao: KunjunganDao
) : CadanganRepository {

    override suspend fun eksporCadanganLokal(uri: Uri, akunAktif: Akun): Result<Unit> {
        return runCatching {
            val semuaAkun = akunDao.ambilSemuaAkun()
            val pasienList = if (akunAktif.role == PeranAkun.DOKTER.name) {
                pasienDao.ambilPasienByDokter(akunAktif.id)
            } else {
                emptyList()
            }

            val root = JSONObject().apply {
                put("appVersion", "GlucoMed v1.0.0")
                put("ownerRole", akunAktif.role)
                put("ownerStr", akunAktif.identitasLogin)
                put("ownerName", akunAktif.namaLengkap)
                put("accounts", JSONArray().apply {
                    semuaAkun.forEach { acc ->
                        put(JSONObject().apply {
                            put("namaLengkap", acc.namaLengkap)
                            put("gelar", acc.gelar ?: "")
                            put("role", acc.role)
                            put("identitasLogin", acc.identitasLogin)
                            put("hashKataSandi", acc.hashKataSandi)
                            put("hashPIN", acc.hashPIN)
                            put("salt", acc.salt)
                        })
                    }
                })
                put("patients", JSONArray().apply {
                    pasienList.forEach { p ->
                        val kunjList = kunjunganDao.ambilKunjunganPasien(p.id)
                        put(JSONObject().apply {
                            put("dokterStr", akunAktif.identitasLogin)
                            put("idPasienOtomatis", p.idPasienOtomatis)
                            put("nomorRmFaskes", p.nomorRmFaskes ?: "")
                            put("nama", p.nama)
                            put("tanggalLahir", p.tanggalLahir)
                            put("jenisKelamin", p.jenisKelamin)
                            put("tipeDiabetes", p.tipeDiabetes)
                            put("daftarAlergiObat", p.daftarAlergiObat)
                            put("targetIndividualAktif", p.targetIndividualAktif ?: "")
                            put("kunjungan", JSONArray().apply {
                                kunjList.forEach { k ->
                                    put(JSONObject().apply {
                                        put("tanggal", k.tanggal)
                                        put("glukosaKapiler", k.glukosaKapiler)
                                        put("jenisWaktu", k.jenisWaktu)
                                        put("hba1c", k.hba1c ?: JSONObject.NULL)
                                        put("egfr", k.egfr ?: JSONObject.NULL)
                                        put("daftarObatSaatIni", k.daftarObatSaatIni)
                                        put("statusKelengkapanObat", k.statusKelengkapanObat)
                                        put("kondisiKatabolik", k.kondisiKatabolik)
                                        put("catatan", k.catatan ?: "")
                                    })
                                }
                            })
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Gagal membuka berkas keluaran SAF.")
        }
    }

    override suspend fun analisisBerkasCadangan(uri: Uri, akunAktif: Akun?): Result<HasilAnalisisCadangan> {
        return runCatching {
            val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Gagal membaca berkas cadangan SAF.")
            val root = JSONObject(rawText)
            require(root.has("patients")) { "Format berkas cadangan JSON tidak valid." }

            val patientsArr = root.optJSONArray("patients") ?: JSONArray()
            val accountsArr = root.optJSONArray("accounts") ?: JSONArray()

            // Jika dari Layar Login (belum masuk), langsung siap impor akun & pasien
            if (akunAktif == null) {
                return@runCatching HasilAnalisisCadangan.SiapImporLangsung(
                    rawJson = rawText,
                    jumlahPasien = patientsArr.length(),
                    jumlahAkun = accountsArr.length()
                )
            }

            val detectedRole = root.optString("ownerRole").takeIf { it.isNotBlank() }
                ?: if (patientsArr.length() > 0) PeranAkun.DOKTER.name else null

            // Validasi Isolasi Peran (DOKTER <-> PAKAR)
            if (detectedRole != null && detectedRole != akunAktif.role) {
                val alasan = if (akunAktif.role == PeranAkun.PAKAR.name) {
                    "Akun Pakar tidak diizinkan memulihkan berkas cadangan milik Dokter demi menjaga isolasi hak akses dan privasi rekam medis pasien."
                } else {
                    "Berkas cadangan ini berasal dari akun Pakar dan tidak dapat dipulihkan ke dalam akun Dokter."
                }
                return@runCatching HasilAnalisisCadangan.DitolakLintasPeran(alasan)
            }

            // Cek Perbedaan Identitas STR Dokter
            val currentStr = akunAktif.identitasLogin.trim().lowercase()
            val rawOwnerStr = root.optString("ownerStr").trim()
            val isDifferentDoctor = akunAktif.role == PeranAkun.DOKTER.name &&
                ((rawOwnerStr.isNotEmpty() && rawOwnerStr.lowercase() != currentStr) ||
                    (rawOwnerStr.isEmpty() && patientsArr.length() > 0))

            if (isDifferentDoctor) {
                val ownerName = root.optString("ownerName").takeIf { it.isNotBlank() } ?: "Dokter Lain"
                return@runCatching HasilAnalisisCadangan.ButuhKonfirmasiAlihStr(
                    rawJson = rawText,
                    namaPemilikAsal = ownerName,
                    strPemilikAsal = rawOwnerStr.ifBlank { "Tidak Tercantum" },
                    jumlahPasien = patientsArr.length()
                )
            }

            HasilAnalisisCadangan.SiapImporLangsung(
                rawJson = rawText,
                jumlahPasien = patientsArr.length(),
                jumlahAkun = accountsArr.length()
            )
        }
    }

    override suspend fun eksekusiImporCadangan(
        rawJson: String,
        akunAktif: Akun?,
        alihkanKeDokterAktif: Boolean
    ): Result<String> {
        return runCatching {
            val root = JSONObject(rawJson)
            val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
            val patientsArr = root.optJSONArray("patients") ?: JSONArray()

            // 1. Pulihkan akun lokal yang belum ada
            var akunDipulihkan = 0
            for (i in 0 until accountsArr.length()) {
                val aObj = accountsArr.getJSONObject(i)
                val idLogin = aObj.optString("identitasLogin")
                if (idLogin.isNotBlank() && akunDao.cariByIdentitas(idLogin) == null) {
                    akunDao.insertAkun(
                        Akun(
                            namaLengkap = aObj.optString("namaLengkap", "Pengguna"),
                            gelar = aObj.optString("gelar").takeIf { it.isNotBlank() },
                            role = aObj.optString("role", PeranAkun.DOKTER.name),
                            identitasLogin = idLogin,
                            hashKataSandi = aObj.optString("hashKataSandi"),
                            hashPIN = aObj.optString("hashPIN"),
                            salt = aObj.optString("salt")
                        )
                    )
                    akunDipulihkan++
                }
            }

            // 2. Pulihkan data pasien & kunjungan
            var pasienDipulihkan = 0
            val defaultOwnerStr = root.optString("ownerStr")

            for (i in 0 until patientsArr.length()) {
                val pObj = patientsArr.getJSONObject(i)
                val targetDokterId: Long? = when {
                    alihkanKeDokterAktif && akunAktif?.role == PeranAkun.DOKTER.name -> akunAktif.id
                    akunAktif?.role == PeranAkun.DOKTER.name -> akunAktif.id
                    else -> {
                        val strAsal = pObj.optString("dokterStr").ifBlank { defaultOwnerStr }
                        akunDao.cariByIdentitas(strAsal)?.id
                            ?: akunDao.ambilSemuaAkun().firstOrNull { it.role == PeranAkun.DOKTER.name }?.id
                    }
                }

                if (targetDokterId != null) {
                    val urutan = pasienDao.hitungTotalPasien() + 1
                    val newPasienId = pasienDao.simpanPasien(
                        Pasien(
                            dokterId = targetDokterId,
                            idPasienOtomatis = Pasien.formatIdOtomatis(urutan),
                            nomorRmFaskes = pObj.optString("nomorRmFaskes").takeIf { it.isNotBlank() },
                            nama = pObj.getString("nama"),
                            tanggalLahir = pObj.getLong("tanggalLahir"),
                            jenisKelamin = pObj.getString("jenisKelamin"),
                            tipeDiabetes = pObj.getString("tipeDiabetes"),
                            daftarAlergiObat = pObj.optString("daftarAlergiObat"),
                            targetIndividualAktif = pObj.optString("targetIndividualAktif").takeIf { it.isNotBlank() }
                        )
                    )
                    val kunjArr = pObj.optJSONArray("kunjungan") ?: JSONArray()
                    for (j in 0 until kunjArr.length()) {
                        val kObj = kunjArr.getJSONObject(j)
                        kunjunganDao.simpanKunjungan(
                            Kunjungan(
                                pasienId = newPasienId,
                                tanggal = kObj.getLong("tanggal"),
                                glukosaKapiler = kObj.getDouble("glukosaKapiler"),
                                jenisWaktu = kObj.getString("jenisWaktu"),
                                hba1c = if (kObj.isNull("hba1c")) null else kObj.getDouble("hba1c"),
                                egfr = if (kObj.isNull("egfr")) null else kObj.getDouble("egfr"),
                                daftarObatSaatIni = kObj.optString("daftarObatSaatIni"),
                                statusKelengkapanObat = kObj.optString("statusKelengkapanObat", "TIDAK_DIKETAHUI"),
                                kondisiKatabolik = kObj.optString("kondisiKatabolik", "TIDAK"),
                                catatan = kObj.optString("catatan").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                    pasienDipulihkan++
                }
            }

            if (akunAktif == null) {
                "Pemulihan berhasil ($akunDipulihkan akun baru & $pasienDipulihkan pasien). Silakan masuk memakai STR/Kode Anda."
            } else {
                "$pasienDipulihkan data pasien berhasil dipulihkan ke akun Anda."
            }
        }
    }
}
