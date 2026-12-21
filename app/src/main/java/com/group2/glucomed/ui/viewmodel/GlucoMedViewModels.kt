package com.group2.glucomed.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.group2.glucomed.data.local.PreferensiSesiDataStore
import com.group2.glucomed.data.local.entity.*
import com.group2.glucomed.data.repository.*
import com.group2.glucomed.domain.cdss.MesinAturanKlinis
import com.group2.glucomed.domain.model.HasilPeringatan
import com.group2.glucomed.domain.model.PeranAkun
import com.group2.glucomed.domain.model.TargetIndividual
import com.group2.glucomed.domain.model.TingkatPrioritas
import com.group2.glucomed.util.EksporPdfKlinis
import com.group2.glucomed.util.KeamananKriptografi
import kotlinx.coroutines.flow.*

data class AutentikasiUiState(
    val akunAktif: Akun? = null,
    val layarTerkunci: Boolean = false,
    val sesiSiap: Boolean = false
)

class AutentikasiViewModel(
    private val authRepo: AutentikasiRepository,
    private val preferensi: PreferensiSesiDataStore
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(AutentikasiUiState())
    val uiState: StateFlow<AutentikasiUiState> = _uiState.asStateFlow()

    suspend fun pulihkanSesiAwal(): String {
        val sesi = preferensi.sesiFlow.first()
        val akunId = sesi.akunId
        if (akunId != null) {
            val akun = authRepo.ambilAkunById(akunId)
            if (akun != null) {
                _uiState.value = AutentikasiUiState(
                    akunAktif = akun,
                    layarTerkunci = sesi.layarTerkunci,
                    sesiSiap = true
                )
                return when {
                    sesi.layarTerkunci -> "buka_kunci_pin"
                    akun.role == PeranAkun.PAKAR.name -> "beranda_pakar"
                    else -> "beranda_dokter"
                }
            }
        }
        _uiState.value = AutentikasiUiState(sesiSiap = true)
        return "login"
    }

    fun registrasiDokter(nama: String, gelar: String, noStr: String, sandi: String, pin: String) {
        jalankanTugasAman {
            require(nama.isNotBlank()) { "Nama lengkap wajib diisi." }
            require(noStr.isNotBlank()) { "Nomor STR wajib diisi." }
            require(sandi.length >= 6) { "Kata sandi minimal 6 karakter." }
            require(pin.length == 6 && pin.all(Char::isDigit)) { "PIN keamanan harus berupa 6 digit angka." }

            val salt = KeamananKriptografi.buatSalt()
            val akun = Akun(
                namaLengkap = nama.trim(),
                gelar = gelar.trim().takeIf { it.isNotBlank() },
                role = PeranAkun.DOKTER.name,
                identitasLogin = noStr.trim(),
                hashKataSandi = KeamananKriptografi.hashDenganSalt(sandi, salt),
                hashPIN = KeamananKriptografi.hashDenganSalt(pin, salt),
                salt = salt
            )
            val tersimpan = authRepo.registrasiAkun(akun).getOrThrow()
            preferensi.simpanSesiLogin(tersimpan.id, PeranAkun.DOKTER.name)
            _uiState.update { it.copy(akunAktif = tersimpan, layarTerkunci = false) }
            kirimEvent(UiEvent.TampilkanPesan("Akun Dokter berhasil didaftarkan secara lokal."))
            kirimEvent(UiEvent.NavigasiKe("beranda_dokter"))
        }
    }

    fun registrasiPakar(nama: String, kodeAktivasi: String, sandi: String, pin: String) {
        jalankanTugasAman {
            require(nama.isNotBlank()) { "Nama lengkap wajib diisi." }
            require(kodeAktivasi.isNotBlank()) { "Kode Aktivasi Pakar wajib diisi." }
            require(authRepo.validasiKodeAktivasiPakar(kodeAktivasi)) {
                "Kode Aktivasi tidak valid. Gunakan kode resmi tim (contoh: PAKAR-2026)."
            }
            require(sandi.length >= 6) { "Kata sandi minimal 6 karakter." }
            require(pin.length == 6 && pin.all(Char::isDigit)) { "PIN keamanan harus berupa 6 digit angka." }

            val salt = KeamananKriptografi.buatSalt()
            val akun = Akun(
                namaLengkap = nama.trim(),
                role = PeranAkun.PAKAR.name,
                identitasLogin = KeamananKriptografi.hashSha256(kodeAktivasi.trim().uppercase()),
                hashKataSandi = KeamananKriptografi.hashDenganSalt(sandi, salt),
                hashPIN = KeamananKriptografi.hashDenganSalt(pin, salt),
                salt = salt
            )
            val tersimpan = authRepo.registrasiAkun(akun).getOrThrow()
            preferensi.simpanSesiLogin(tersimpan.id, PeranAkun.PAKAR.name)
            _uiState.update { it.copy(akunAktif = tersimpan, layarTerkunci = false) }
            kirimEvent(UiEvent.TampilkanPesan("Akun Pakar berhasil didaftarkan secara lokal."))
            kirimEvent(UiEvent.NavigasiKe("beranda_pakar"))
        }
    }

    fun loginTerpadu(identitas: String, kataSandi: String) {
        jalankanTugasAman {
            require(identitas.isNotBlank() && kataSandi.isNotBlank()) {
                "Masukkan Nomor STR / Kode Aktivasi dan Kata Sandi."
            }
            val akun = authRepo.verifikasiLogin(identitas, kataSandi).getOrThrow()
            preferensi.simpanSesiLogin(akun.id, akun.role)
            _uiState.update { it.copy(akunAktif = akun, layarTerkunci = false) }
            val namaTampil = if (!akun.gelar.isNullOrBlank()) "${akun.namaLengkap}, ${akun.gelar}" else akun.namaLengkap
            kirimEvent(UiEvent.TampilkanPesan("Selamat datang, $namaTampil."))
            val tujuan = if (akun.role == PeranAkun.PAKAR.name) "beranda_pakar" else "beranda_dokter"
            kirimEvent(UiEvent.NavigasiKe(tujuan))
        }
    }

    fun kunciLayar() {
        jalankanTugasAman {
            preferensi.setLayarTerkunci(true)
            _uiState.update { it.copy(layarTerkunci = true) }
        }
    }

    fun bukaKunciPin(pin: String) {
        jalankanTugasAman {
            require(pin.length == 6 && pin.all(Char::isDigit)) { "Masukkan 6 digit angka PIN keamanan." }
            val akun = _uiState.value.akunAktif ?: throw IllegalStateException("Sesi akun tidak ditemukan.")
            require(authRepo.verifikasiPin(akun.id, pin)) { "PIN keamanan tidak sesuai." }
            preferensi.setLayarTerkunci(false)
            _uiState.update { it.copy(layarTerkunci = false) }
            val tujuan = if (akun.role == PeranAkun.PAKAR.name) "beranda_pakar" else "beranda_dokter"
            kirimEvent(UiEvent.NavigasiKe(tujuan))
        }
    }

    fun aturUlangKataSandi(identitas: String, pin: String, sandiBaru: String) {
        jalankanTugasAman {
            require(identitas.isNotBlank() && pin.isNotBlank() && sandiBaru.isNotBlank()) {
                "Lengkapi semua kolom verifikasi lokal."
            }
            require(sandiBaru.length >= 6) { "Kata sandi baru minimal 6 karakter." }
            authRepo.aturUlangKataSandi(identitas, pin, sandiBaru).getOrThrow()
            kirimEvent(UiEvent.TampilkanPesan("Kata sandi lokal berhasil diperbarui."))
            kirimEvent(UiEvent.NavigasiKe("login"))
        }
    }

    fun logout() {
        jalankanTugasAman {
            preferensi.hapusSesi()
            _uiState.value = AutentikasiUiState(sesiSiap = true)
            kirimEvent(UiEvent.TampilkanPesan("Anda telah keluar dari sesi lokal."))
            kirimEvent(UiEvent.NavigasiKe("login"))
        }
    }

    fun aturUlangAplikasi() {
        jalankanTugasAman {
            authRepo.hapusSemuaDataLokal().getOrThrow()
            preferensi.hapusSesi()
            _uiState.value = AutentikasiUiState(sesiSiap = true)
            kirimEvent(UiEvent.TampilkanPesan("Seluruh data lokal dihapus dan aplikasi diatur ulang."))
            kirimEvent(UiEvent.NavigasiKe("login"))
        }
    }
}

data class RingkasanKartuPasien(
    val pasien: Pasien,
    val jumlahKunjungan: Int,
    val peringatan: List<HasilPeringatan>
)

data class PasienUiState(
    val daftarKartuPasien: List<RingkasanKartuPasien> = emptyList(),
    val pasienTerpilih: Pasien? = null,
    val riwayatKunjungan: List<Kunjungan> = emptyList(),
    val peringatanAktif: List<HasilPeringatan> = emptyList(),
    val daftarTargetAktif: List<AturanTarget> = emptyList(),
    val daftarPeringatanAturan: List<AturanPeringatan> = emptyList(),
    val idPasienBerikutnya: String = "ID-000001"
) {
    val totalPasien: Int get() = daftarKartuPasien.size
    val totalPeringatan: Int get() = daftarKartuPasien.sumOf { it.peringatan.size }
    val jumlahKritis: Int
        get() = daftarKartuPasien.sumOf { k ->
            k.peringatan.count { it.tingkatPrioritas == TingkatPrioritas.KRITIS }
        }
}

class PasienViewModel(
    private val pasienRepo: PasienRepository,
    private val aturanRepo: AturanRepository,
    private val mesinKlinis: MesinAturanKlinis = MesinAturanKlinis()
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(PasienUiState())
    val uiState: StateFlow<PasienUiState> = _uiState.asStateFlow()

    fun muatDaftarPasienDokter(dokterId: Long, glinidAktif: Boolean) {
        jalankanTugasAman {
            val targetList = aturanRepo.amatiAturanTargetLokal().first()
            val peringatanList = aturanRepo.amatiAturanPeringatanLokal().first()
            val nextId = Pasien.formatIdOtomatis(pasienRepo.hitungTotalPasien() + 1)
            _uiState.update {
                it.copy(
                    daftarTargetAktif = targetList,
                    daftarPeringatanAturan = peringatanList,
                    idPasienBerikutnya = nextId
                )
            }
            pasienRepo.amatiPasienByDokter(dokterId).collect { listPasien ->
                val latestTargets = aturanRepo.amatiAturanTargetLokal().first()
                val latestRules = aturanRepo.amatiAturanPeringatanLokal().first()
                val kartu = listPasien.map { p ->
                    val riwayat = pasienRepo.ambilKunjunganPasien(p.id)
                    val alerts = mesinKlinis.evaluasiPasien(p, riwayat, latestTargets, latestRules, glinidAktif)
                    RingkasanKartuPasien(p, riwayat.size, alerts)
                }
                val totalAll = pasienRepo.hitungTotalPasien()
                _uiState.update {
                    it.copy(
                        daftarKartuPasien = kartu,
                        daftarTargetAktif = latestTargets,
                        daftarPeringatanAturan = latestRules,
                        idPasienBerikutnya = Pasien.formatIdOtomatis(totalAll + 1)
                    )
                }
            }
        }
    }

    suspend fun muatIdPasienBerikutnya(): String {
        val id = Pasien.formatIdOtomatis(pasienRepo.hitungTotalPasien() + 1)
        _uiState.update { it.copy(idPasienBerikutnya = id) }
        return id
    }

    suspend fun ambilPasienUntukEdit(pasienId: Long): Pasien? =
        pasienRepo.ambilPasienById(pasienId)

    suspend fun ambilKunjunganTerakhir(pasienId: Long): Kunjungan? =
        pasienRepo.ambilKunjunganPasien(pasienId).maxByOrNull { it.tanggal }

    fun simpanPasien(pasien: Pasien) {
        jalankanTugasAman {
            require(pasien.nama.isNotBlank()) { "Nama lengkap pasien wajib diisi." }
            val finalPasien = if (pasien.id == 0L) {
                val urutan = pasienRepo.hitungTotalPasien() + 1
                pasien.copy(idPasienOtomatis = Pasien.formatIdOtomatis(urutan))
            } else {
                pasien
            }
            val savedId = pasienRepo.simpanPasien(finalPasien)
            val msg = if (pasien.id == 0L) {
                "Pasien baru tersimpan (${finalPasien.idPasienOtomatis})."
            } else {
                "Data pasien berhasil diperbarui."
            }
            kirimEvent(UiEvent.TampilkanPesan(msg))
            kirimEvent(UiEvent.NavigasiKe("ringkasan_pasien/$savedId"))
        }
    }

    fun simpanKunjungan(kunjungan: Kunjungan) {
        jalankanTugasAman {
            require(kunjungan.glukosaKapiler in 20.0..1000.0) {
                "Nilai glukosa harus berada pada rentang 20–1000 mg/dL."
            }
            kunjungan.hba1c?.let {
                require(it in 3.0..20.0) { "Nilai HbA1c harus berada pada rentang 3–20%." }
            }
            kunjungan.egfr?.let {
                require(it in 1.0..200.0) { "Nilai eGFR harus berada pada rentang 1–200 mL/menit." }
            }
            pasienRepo.simpanKunjungan(kunjungan)
            kirimEvent(UiEvent.TampilkanPesan("Kunjungan berhasil disimpan & dievaluasi."))
            kirimEvent(UiEvent.NavigasiKe("ringkasan_pasien/${kunjungan.pasienId}"))
        }
    }

    fun simpanTargetIndividual(pasienId: Long, target: TargetIndividual?, glinidAktif: Boolean) {
        jalankanTugasAman {
            val pasien = pasienRepo.ambilPasienById(pasienId) ?: return@jalankanTugasAman
            val updated = pasien.copy(targetIndividualAktif = target?.toJson())
            pasienRepo.simpanPasien(updated)
            evaluasiRingkasanPasien(pasienId, glinidAktif)
            val msg = if (target != null) {
                if (target.parameter.equals("HbA1c", ignoreCase = true)) {
                    "Target individual HbA1c < ${mesinKlinis.formatAngkaRingkas(target.batasAtas)}% diterapkan."
                } else {
                    "Target individual Glukosa ${target.jenisWaktu ?: ""} diterapkan."
                }
            } else {
                "Kembali menggunakan target standar pedoman."
            }
            kirimEvent(UiEvent.TampilkanPesan(msg))
        }
    }

    fun evaluasiRingkasanPasien(pasienId: Long, glinidAktif: Boolean) {
        jalankanTugasAman {
            val pasien = pasienRepo.ambilPasienById(pasienId) ?: return@jalankanTugasAman
            val riwayat = pasienRepo.ambilKunjunganPasien(pasienId)
            val targetList = aturanRepo.amatiAturanTargetLokal().first()
            val peringatanList = aturanRepo.amatiAturanPeringatanLokal().first()
            val alerts = mesinKlinis.evaluasiPasien(pasien, riwayat, targetList, peringatanList, glinidAktif)
            _uiState.update {
                it.copy(
                    pasienTerpilih = pasien,
                    riwayatKunjungan = riwayat,
                    peringatanAktif = alerts,
                    daftarTargetAktif = targetList,
                    daftarPeringatanAturan = peringatanList
                )
            }
        }
    }

    fun eksporPdfRingkasanPasien(context: Context, dokter: Akun, pasienId: Long, uri: Uri, versiAturan: String) {
        jalankanTugasAman {
            val pasien = pasienRepo.ambilPasienById(pasienId) ?: return@jalankanTugasAman
            val riwayat = pasienRepo.ambilKunjunganPasien(pasienId)
            val alerts = _uiState.value.peringatanAktif
            EksporPdfKlinis.buatPdfSatuHalaman(context, uri, dokter, pasien, riwayat, alerts, versiAturan).getOrThrow()
            kirimEvent(UiEvent.TampilkanPesan("PDF ringkasan pasien 1 halaman berhasil diekspor."))
        }
    }
}

data class PakarUiState(
    val daftarTarget: List<AturanTarget> = emptyList(),
    val daftarPeringatan: List<AturanPeringatan> = emptyList(),
    val glinidAktif: Boolean = false,
    val versiAturan: String = "v1.0.0"
) {
    /**
     * Jumlah item pedoman terpadu yang tampil di layar Kurator:
     * 5 Target Glikemik + 9 Aturan Keselamatan/Kewaspadaan (8 bila Glinid nonaktif)
     */
    val jumlahItemPedomanAktif: Int
        get() = if (glinidAktif) 14 else 13
}

class PakarViewModel(
    private val aturanRepo: AturanRepository,
    private val preferensi: PreferensiSesiDataStore
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(PakarUiState())
    val uiState: StateFlow<PakarUiState> = _uiState.asStateFlow()

    fun muatAturanKlinis() {
        jalankanTugasAman {
            val sesi = preferensi.sesiFlow.first()
            val targets = aturanRepo.amatiAturanTargetLokal().first()
            val peringatans = aturanRepo.amatiAturanPeringatanLokal().first()
            _uiState.update {
                it.copy(
                    daftarTarget = targets,
                    daftarPeringatan = peringatans,
                    glinidAktif = sesi.glinidAktif,
                    versiAturan = sesi.versiAturanLokal
                )
            }
        }
    }

    fun ubahGrupTarget(targets: List<AturanTarget>) {
        jalankanTugasAman {
            targets.forEach { aturanRepo.ubahAturanTarget(it) }
            muatAturanKlinis()
            kirimEvent(UiEvent.TampilkanPesan("Parameter numerik disimpan & langsung terhubung ke SPK."))
        }
    }

    fun ubahAturanTarget(target: AturanTarget) {
        jalankanTugasAman {
            aturanRepo.ubahAturanTarget(target)
            muatAturanKlinis()
            kirimEvent(UiEvent.TampilkanPesan("Parameter numerik disimpan & langsung terhubung ke SPK."))
        }
    }

    fun ubahAturanPeringatan(peringatan: AturanPeringatan) {
        jalankanTugasAman {
            aturanRepo.ubahAturanPeringatan(peringatan)
            // Sinkronkan ambang hipoglikemia berulang R10 jika R2 diubah
            if (peringatan.kode == "R2") {
                val r10 = _uiState.value.daftarPeringatan.find { it.kode == "R10" }
                if (r10 != null) {
                    aturanRepo.ubahAturanPeringatan(
                        r10.copy(
                            parameterAmbang = peringatan.parameterAmbang,
                            sumberPedoman = peringatan.sumberPedoman,
                            catatanPerubahan = peringatan.catatanPerubahan
                        )
                    )
                }
            }
            muatAturanKlinis()
            kirimEvent(UiEvent.TampilkanPesan("Parameter numerik disimpan & langsung terhubung ke SPK."))
        }
    }

    fun ubahStatusAktivasiGlinid(aktif: Boolean) {
        jalankanTugasAman {
            preferensi.simpanVersiAturanLokal(_uiState.value.versiAturan, aktif)
            val r6 = _uiState.value.daftarPeringatan.find { it.kode == "R6" }
            if (r6 != null) {
                aturanRepo.ubahAturanPeringatan(r6.copy(statusAktif = aktif))
            }
            _uiState.update { it.copy(glinidAktif = aktif) }
            muatAturanKlinis()
            kirimEvent(
                UiEvent.TampilkanPesan(
                    if (aktif) "Golongan Glinid diaktifkan pada pilihan obat."
                    else "Golongan Glinid dinonaktifkan."
                )
            )
        }
    }

    fun terbitkanPembaruanAturan(
        catatanRilis: String = "Pembaruan parameter target dan ambang kewaspadaan klinis oleh Pakar."
    ) {
        jalankanTugasAman {
            val state = _uiState.value
            val parts = state.versiAturan.removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }.toMutableList()
            val nextVersion = if (parts.size == 3) {
                parts[1] += 1
                "v${parts[0]}.${parts[1]}.${parts[2]}"
            } else {
                "v1.1.0"
            }

            val paket = PaketAturanCloud(
                versi = nextVersion,
                sumberPedoman = "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026 & PERKENI",
                catatanPerubahan = catatanRilis,
                glinidAktif = state.glinidAktif,
                daftarTarget = state.daftarTarget,
                daftarPeringatan = state.daftarPeringatan
            )
            aturanRepo.terbitkanAturanPakar(paket).getOrThrow()
            _uiState.update { it.copy(versiAturan = nextVersion) }
            kirimEvent(UiEvent.TampilkanPesan("Versi $nextVersion diterbitkan! Aplikasi Dokter akan mendeteksinya otomatis."))
        }
    }
}

data class PengaturanUiState(
    val versiAturanLokal: String = "v1.0.0",
    val glinidAktif: Boolean = false,
    val paketPembaruanTersedia: PaketAturanCloud? = null,
    val paketPembaruanTertunda: PaketAturanCloud? = null,
    val dialogPenolakanPeran: String? = null,
    val dialogKonfirmasiAlihStr: HasilAnalisisCadangan.ButuhKonfirmasiAlihStr? = null
)

class PengaturanViewModel(
    private val aturanRepo: AturanRepository,
    private val cadanganRepo: CadanganRepository,
    private val preferensi: PreferensiSesiDataStore
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(PengaturanUiState())
    val uiState: StateFlow<PengaturanUiState> = _uiState.asStateFlow()

    fun muatStatusLokal() {
        jalankanTugasAman {
            val sesi = preferensi.sesiFlow.first()
            _uiState.update {
                it.copy(
                    versiAturanLokal = sesi.versiAturanLokal,
                    glinidAktif = sesi.glinidAktif
                )
            }
        }
    }

    fun periksaPembaruanAturan() {
        jalankanTugasAman {
            muatStatusLokal()
            val sesi = preferensi.sesiFlow.first()
            val paket = aturanRepo.cekPembaruanAturanCloud().getOrNull()
            if (paket != null) {
                if (paket.versi != sesi.versiDitunda) {
                    _uiState.update {
                        it.copy(
                            paketPembaruanTersedia = paket,
                            paketPembaruanTertunda = paket
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            paketPembaruanTersedia = null,
                            paketPembaruanTertunda = paket
                        )
                    }
                }
            }
        }
    }

    fun bukaKembaliPembaruanTertunda() {
        val pending = _uiState.value.paketPembaruanTertunda ?: return
        jalankanTugasAman {
            preferensi.setVersiDitunda(null)
            _uiState.update { it.copy(paketPembaruanTersedia = pending) }
        }
    }

    fun terapkanPembaruanAturan() {
        jalankanTugasAman {
            val paket = _uiState.value.paketPembaruanTersedia
                ?: _uiState.value.paketPembaruanTertunda
                ?: return@jalankanTugasAman
            aturanRepo.terapkanAturanLokal(paket).getOrThrow()
            _uiState.update {
                it.copy(
                    versiAturanLokal = paket.versi,
                    glinidAktif = paket.glinidAktif,
                    paketPembaruanTersedia = null,
                    paketPembaruanTertunda = null
                )
            }
            kirimEvent(UiEvent.TampilkanPesan("Aturan lokal diperbarui ke versi ${paket.versi}."))
        }
    }

    fun tundaPembaruanAturan() {
        jalankanTugasAman {
            val paket = _uiState.value.paketPembaruanTersedia ?: return@jalankanTugasAman
            preferensi.setVersiDitunda(paket.versi)
            _uiState.update {
                it.copy(
                    paketPembaruanTersedia = null,
                    paketPembaruanTertunda = paket
                )
            }
            kirimEvent(UiEvent.TampilkanPesan("Pembaruan ditunda. Tetap memakai aturan lokal ${_uiState.value.versiAturanLokal}."))
        }
    }

    fun cadangkanDataLokal(uri: Uri, akunAktif: Akun) {
        jalankanTugasAman {
            cadanganRepo.eksporCadanganLokal(uri, akunAktif).getOrThrow()
            kirimEvent(UiEvent.TampilkanPesan("Berkas cadangan lokal berhasil disimpan."))
        }
    }

    fun prosesFilePemulihan(uri: Uri, akunAktif: Akun?) {
        jalankanTugasAman {
            when (val hasil = cadanganRepo.analisisBerkasCadangan(uri, akunAktif).getOrThrow()) {
                is HasilAnalisisCadangan.SiapImporLangsung -> {
                    val pesan = cadanganRepo.eksekusiImporCadangan(
                        rawJson = hasil.rawJson,
                        akunAktif = akunAktif,
                        alihkanKeDokterAktif = akunAktif?.role == PeranAkun.DOKTER.name
                    ).getOrThrow()
                    kirimEvent(UiEvent.TampilkanPesan(pesan))
                }
                is HasilAnalisisCadangan.DitolakLintasPeran -> {
                    _uiState.update { it.copy(dialogPenolakanPeran = hasil.alasan) }
                }
                is HasilAnalisisCadangan.ButuhKonfirmasiAlihStr -> {
                    _uiState.update { it.copy(dialogKonfirmasiAlihStr = hasil) }
                }
            }
        }
    }

    fun konfirmasiAlihKepemilikanStr(akunAktif: Akun?) {
        jalankanTugasAman {
            val pending = _uiState.value.dialogKonfirmasiAlihStr ?: return@jalankanTugasAman
            _uiState.update { it.copy(dialogKonfirmasiAlihStr = null) }
            val pesan = cadanganRepo.eksekusiImporCadangan(
                rawJson = pending.rawJson,
                akunAktif = akunAktif,
                alihkanKeDokterAktif = true
            ).getOrThrow()
            kirimEvent(UiEvent.TampilkanPesan(pesan))
        }
    }

    fun tutupDialogCadangan() {
        _uiState.update {
            it.copy(
                dialogPenolakanPeran = null,
                dialogKonfirmasiAlihStr = null
            )
        }
    }
}
