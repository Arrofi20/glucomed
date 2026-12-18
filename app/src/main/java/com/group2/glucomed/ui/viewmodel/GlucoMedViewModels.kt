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
            val salt = KeamananKriptografi.buatSalt()
            val akun = Akun(
                namaLengkap = nama.trim(),
                gelar = gelar.trim().takeIf { it.isNotBlank() },
                role = PeranAkun.DOKTER.name,
                identitasLogin = noStr.trim(),
                hashKataSandi = KeamananKriptografi.hashSha256DenganSalt(sandi, salt),
                hashPIN = KeamananKriptografi.hashSha256DenganSalt(pin, salt),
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
            require(authRepo.validasiKodeAktivasiPakar(kodeAktivasi)) {
                "Kode Aktivasi tidak valid. Gunakan kode resmi tim (contoh: PAKAR-2026)."
            }
            val salt = KeamananKriptografi.buatSalt()
            val akun = Akun(
                namaLengkap = nama.trim(),
                role = PeranAkun.PAKAR.name,
                identitasLogin = KeamananKriptografi.hashIdentitasPakar(kodeAktivasi),
                hashKataSandi = KeamananKriptografi.hashSha256DenganSalt(sandi, salt),
                hashPIN = KeamananKriptografi.hashSha256DenganSalt(pin, salt),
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
            kirimEvent(UiEvent.NavigasiKe("buka_kunci_pin"))
        }
    }

    fun bukaKunciPin(pin: String) {
        jalankanTugasAman {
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
    val peringatanAktif: List<HasilPeringatan> = emptyList()
)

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
            pasienRepo.amatiPasienByDokter(dokterId).collect { listPasien ->
                val kartu = listPasien.map { p ->
                    val riwayat = pasienRepo.ambilKunjunganPasien(p.id)
                    val alerts = mesinKlinis.evaluasiPasien(p, riwayat, targetList, peringatanList, glinidAktif)
                    RingkasanKartuPasien(p, riwayat.size, alerts)
                }
                _uiState.update { it.copy(daftarKartuPasien = kartu) }
            }
        }
    }

    suspend fun ambilPasienUntukEdit(pasienId: Long): Pasien? =
        pasienRepo.ambilPasienById(pasienId)

    fun simpanPasien(pasien: Pasien) {
        jalankanTugasAman {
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
                "Target individual pasien diterapkan."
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
                    peringatanAktif = alerts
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
)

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

    fun ubahAturanTarget(target: AturanTarget) {
        jalankanTugasAman {
            aturanRepo.ubahAturanTarget(target)
            muatAturanKlinis()
            kirimEvent(UiEvent.TampilkanPesan("Perubahan parameter target disimpan sebagai draf."))
        }
    }

    fun ubahAturanPeringatan(peringatan: AturanPeringatan) {
        jalankanTugasAman {
            aturanRepo.ubahAturanPeringatan(peringatan)
            muatAturanKlinis()
            kirimEvent(UiEvent.TampilkanPesan("Perubahan aturan ${peringatan.kode} disimpan sebagai draf."))
        }
    }

    fun ubahStatusAktivasiGlinid(aktif: Boolean) {
        jalankanTugasAman {
            preferensi.simpanVersiAturanLokal(_uiState.value.versiAturan, aktif)
            _uiState.update { it.copy(glinidAktif = aktif) }
            kirimEvent(
                UiEvent.TampilkanPesan(
                    if (aktif) "Golongan Glinid diaktifkan pada pilihan obat."
                    else "Golongan Glinid dinonaktifkan."
                )
            )
        }
    }

    fun terbitkanPembaruanAturan(catatanRilis: String) {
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
            if (paket != null && paket.versi != sesi.versiDitunda) {
                _uiState.update { it.copy(paketPembaruanTersedia = paket) }
            }
        }
    }

    fun terapkanPembaruanAturan() {
        jalankanTugasAman {
            val paket = _uiState.value.paketPembaruanTersedia ?: return@jalankanTugasAman
            aturanRepo.terapkanAturanLokal(paket).getOrThrow()
            _uiState.update {
                it.copy(
                    versiAturanLokal = paket.versi,
                    glinidAktif = paket.glinidAktif,
                    paketPembaruanTersedia = null
                )
            }
            kirimEvent(UiEvent.TampilkanPesan("Aturan lokal diperbarui ke versi ${paket.versi}."))
        }
    }

    fun tundaPembaruanAturan() {
        jalankanTugasAman {
            val paket = _uiState.value.paketPembaruanTersedia ?: return@jalankanTugasAman
            preferensi.setVersiDitunda(paket.versi)
            _uiState.update { it.copy(paketPembaruanTersedia = null) }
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
