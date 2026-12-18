package com.group2.glucomed.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group2.glucomed.data.local.entity.*
import com.group2.glucomed.domain.cdss.MesinAturanKlinis
import com.group2.glucomed.domain.model.*
import com.group2.glucomed.ui.theme.*
import com.group2.glucomed.ui.viewmodel.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun KolektorEventUi(
    viewModel: BaseViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigasi: (String) -> Unit
) {
    LaunchedEffect(viewModel) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.TampilkanPesan -> snackbarHostState.showSnackbar(event.pesan)
                is UiEvent.NavigasiKe -> onNavigasi(event.rute)
            }
        }
    }
}

@Composable
fun BannerGalatInline(pesanError: String?) {
    if (!pesanError.isNullOrBlank()) {
        Surface(
            color = Color(0xFFFEF2F2),
            border = BorderStroke(1.dp, Color(0xFFFECACA)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MerahKritis)
                Text(pesanError, color = MerahKritis, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DialogCadanganDanPembaruan(
    pengaturanVm: PengaturanViewModel,
    akunAktif: Akun?
) {
    val state by pengaturanVm.uiState.collectAsState()

    state.paketPembaruanTersedia?.let { paket ->
        AlertDialog(
            onDismissRequest = { pengaturanVm.tundaPembaruanAturan() },
            title = { Text("Pembaruan Aturan Klinis (${paket.versi})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(paket.catatanPerubahan, style = MaterialTheme.typography.bodyMedium)
                    Text("Sumber: ${paket.sumberPedoman}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            },
            confirmButton = {
                Button(onClick = { pengaturanVm.terapkanPembaruanAturan() }) {
                    Text("Terapkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { pengaturanVm.tundaPembaruanAturan() }) {
                    Text("Nanti")
                }
            }
        )
    }

    state.dialogPenolakanPeran?.let { alasan ->
        AlertDialog(
            onDismissRequest = { pengaturanVm.tutupDialogCadangan() },
            title = { Text("Pemulihan Ditolak (Isolasi Peran)", color = MerahKritis, fontWeight = FontWeight.Bold) },
            text = { Text(alasan) },
            confirmButton = {
                Button(onClick = { pengaturanVm.tutupDialogCadangan() }) {
                    Text("Mengerti")
                }
            }
        )
    }

    state.dialogKonfirmasiAlihStr?.let { info ->
        AlertDialog(
            onDismissRequest = { pengaturanVm.tutupDialogCadangan() },
            title = { Text("Perbedaan Identitas STR Dokter", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Berkas cadangan ini dibuat oleh ${info.namaPemilikAsal} (STR: ${info.strPemilikAsal}) " +
                            "dan berisi ${info.jumlahPasien} data pasien.\n\n" +
                            "Apakah Anda yakin ingin memulihkan dan mengalihkan kepemilikan data pasien tersebut ke akun STR Anda?"
                )
            },
            confirmButton = {
                Button(onClick = { pengaturanVm.konfirmasiAlihKepemilikanStr(akunAktif) }) {
                    Text("Ya, Alihkan & Pulihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pengaturanVm.tutupDialogCadangan() }) {
                    Text("Batal")
                }
            }
        )
    }
}

// =========================================================================
// 1. LAYAR LOGIN TERPADU + MODAL RESTORE OFFLINE & TOGGLE SANDI
// =========================================================================
@Composable
fun LayarLogin(
    viewModel: AutentikasiViewModel,
    pengaturanVm: PengaturanViewModel,
    onKeRegistrasi: () -> Unit,
    onKeLupaSandi: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    var identitas by rememberSaveable { mutableStateOf("") }
    var kataSandi by rememberSaveable { mutableStateOf("") }
    var sandiTerlihat by rememberSaveable { mutableStateOf(false) }
    var tampilModalRestore by rememberSaveable { mutableStateOf(false) }

    val errorAuth by viewModel.pesanError.collectAsState()
    val errorPengaturan by pengaturanVm.pesanError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)
    KolektorEventUi(pengaturanVm, snackbarHostState, onNavigasi)

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            tampilModalRestore = false
            pengaturanVm.prosesFilePemulihan(it, akunAktif = null)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = TealMedisContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MonitorHeart, contentDescription = null, tint = TealMedisPrimary, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("GlucoMed", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = TealMedisPrimary)
            Text("Kendali Utuh, Pasien Terjaga.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF475569))
            Spacer(Modifier.height(20.dp))

            BannerGalatInline(errorAuth ?: errorPengaturan)

            OutlinedTextField(
                value = identitas,
                onValueChange = { identitas = it; viewModel.bersihkanError() },
                label = { Text("Nomor STR / Kode Aktivasi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = kataSandi,
                onValueChange = { kataSandi = it; viewModel.bersihkanError() },
                label = { Text("Kata Sandi") },
                singleLine = true,
                visualTransformation = if (sandiTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { sandiTerlihat = !sandiTerlihat }) {
                        Icon(
                            imageVector = if (sandiTerlihat) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Tampilkan/Sembunyikan Sandi"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
            Button(
                enabled = identitas.isNotBlank() && kataSandi.isNotBlank(),
                onClick = { viewModel.loginTerpadu(identitas, kataSandi) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Masuk", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onKeLupaSandi, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Lupa Kata Sandi?")
            }
            TextButton(onClick = onKeRegistrasi, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Belum memiliki akun? Daftar Sekarang")
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            OutlinedButton(
                onClick = { tampilModalRestore = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pulihkan Data dari Cadangan (.json)")
            }
        }
    }

    if (tampilModalRestore) {
        AlertDialog(
            onDismissRequest = { tampilModalRestore = false },
            title = { Text("Pulihkan Cadangan Lokal", fontWeight = FontWeight.Bold) },
            text = {
                Text("Pilih berkas cadangan .json GlucoMed dari penyimpanan perangkat Anda untuk memulihkan akun dan data pasien offline.")
            },
            confirmButton = {
                Button(onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) }) {
                    Text("Pilih Berkas .json")
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilModalRestore = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

// =========================================================================
// 2. LAYAR REGISTRASI + MODAL DISCLAIMER KLINIS LENGKAP
// =========================================================================
@Composable
fun LayarRegistrasi(
    viewModel: AutentikasiViewModel,
    onKembali: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var nama by rememberSaveable { mutableStateOf("") }
    var gelar by rememberSaveable { mutableStateOf("") }
    var identitas by rememberSaveable { mutableStateOf("") }
    var sandi by rememberSaveable { mutableStateOf("") }
    var sandiTerlihat by rememberSaveable { mutableStateOf(false) }
    var pin by rememberSaveable { mutableStateOf("") }
    var setujuDisclaimer by rememberSaveable { mutableStateOf(false) }
    var tampilModalDisclaimer by rememberSaveable { mutableStateOf(false) }

    val errorAuth by viewModel.pesanError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            TextButton(onClick = onKembali) { Text("← Kembali ke Login") }
            Text("Registrasi Akun Lokal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0; viewModel.bersihkanError() }, text = { Text("Dokter") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1; viewModel.bersihkanError() }, text = { Text("Pakar") })
            }
            Spacer(Modifier.height(12.dp))

            BannerGalatInline(errorAuth)

            OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth())
            if (tabIndex == 0) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = gelar, onValueChange = { gelar = it }, label = { Text("Gelar (mis. Sp.PD)") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = identitas,
                onValueChange = { identitas = it },
                label = { Text(if (tabIndex == 0) "Nomor STR (Wajib)" else "Kode Aktivasi Tim (Unik)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = sandi,
                onValueChange = { sandi = it },
                label = { Text("Kata Sandi (Min. 6 Karakter)") },
                visualTransformation = if (sandiTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { sandiTerlihat = !sandiTerlihat }) {
                        Icon(if (sandiTerlihat) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                label = { Text("PIN Keamanan (6 Digit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            Surface(
                color = TealMedisContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = setujuDisclaimer, onCheckedChange = { setujuDisclaimer = it })
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Saya telah membaca dan menyetujui Disclaimer Penggunaan Klinis GlucoMed.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Baca naskah lengkap disclaimer →",
                            color = TealMedisPrimary,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.clickable { tampilModalDisclaimer = true }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                enabled = setujuDisclaimer && pin.length == 6 && nama.isNotBlank() && identitas.isNotBlank() && sandi.length >= 6,
                onClick = {
                    if (tabIndex == 0) viewModel.registrasiDokter(nama, gelar, identitas, sandi, pin)
                    else viewModel.registrasiPakar(nama, identitas, sandi, pin)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (tabIndex == 0) "Daftar Akun Dokter" else "Daftar Akun Pakar")
            }
        }
    }

    if (tampilModalDisclaimer) {
        AlertDialog(
            onDismissRequest = { tampilModalDisclaimer = false },
            title = { Text("Disclaimer Penggunaan Klinis GlucoMed", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "1. GlucoMed adalah sistem pendukung keputusan klinis (CDSS) pasif berbasis aturan pedoman nasional (PNPK DM & PERKENI) untuk membantu tenaga medis memantau parameter glikemik dan keselamatan terapi.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "2. Sistem ini tidak menggantikan penilaian klinis profesional dokter, anamnesis langsung, maupun pemeriksaan fisik pasien.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "3. Seluruh data rekam medis pasien disimpan secara lokal (offline-first) di perangkat ini dan menjadi tanggung jawab penuh pemegang akun STR.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    setujuDisclaimer = true
                    tampilModalDisclaimer = false
                }) {
                    Text("Setujui & Tutup")
                }
            }
        )
    }
}

// =========================================================================
// 3. LAYAR BUKA KUNCI PIN & LUPA KATA SANDI
// =========================================================================
@Composable
fun LayarBukaKunciPin(
    viewModel: AutentikasiViewModel,
    onKeLupaSandi: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    var pin by rememberSaveable { mutableStateOf("") }
    val errorAuth by viewModel.pesanError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = TealMedisPrimary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Sesi Terkunci", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Masukkan 6 digit PIN keamanan lokal Anda.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            BannerGalatInline(errorAuth)
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6) { pin = it.filter(Char::isDigit); viewModel.bersihkanError() } },
                label = { Text("PIN 6 Digit") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = pin.length == 6,
                onClick = { viewModel.bukaKunciPin(pin) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Buka Kunci")
            }
            TextButton(onClick = onKeLupaSandi) { Text("Lupa Kata Sandi?") }
        }
    }
}

@Composable
fun LayarLupaKataSandi(
    viewModel: AutentikasiViewModel,
    onKembali: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    var identitas by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    var sandiBaru by rememberSaveable { mutableStateOf("") }
    var sandiTerlihat by rememberSaveable { mutableStateOf(false) }
    val errorAuth by viewModel.pesanError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            TextButton(onClick = onKembali) { Text("← Kembali") }
            Text("Atur Ulang Kata Sandi (Offline)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            BannerGalatInline(errorAuth)
            OutlinedTextField(value = identitas, onValueChange = { identitas = it }, label = { Text("Nomor STR / Kode Aktivasi") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                label = { Text("PIN Keamanan (6 Digit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = sandiBaru,
                onValueChange = { sandiBaru = it },
                label = { Text("Kata Sandi Baru (Min. 6 Karakter)") },
                visualTransformation = if (sandiTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { sandiTerlihat = !sandiTerlihat }) {
                        Icon(if (sandiTerlihat) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = identitas.isNotBlank() && pin.length == 6 && sandiBaru.length >= 6,
                onClick = { viewModel.aturUlangKataSandi(identitas, pin, sandiBaru) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Simpan Kata Sandi Baru")
            }
        }
    }
}

// =========================================================================
// 4. BERANDA DOKTER & BERANDA PAKAR
// =========================================================================
@Composable
fun LayarBerandaDokter(
    dokter: Akun?,
    pengaturanVm: PengaturanViewModel,
    onKeDaftarPasien: () -> Unit,
    onKeLihatAturan: () -> Unit,
    onKePengaturan: () -> Unit
) {
    val pengaturanState by pengaturanVm.uiState.collectAsState()
    LaunchedEffect(Unit) { pengaturanVm.periksaPembaruanAturan() }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Selamat Bertugas,\n${dokter?.namaLengkap ?: "Dokter"} ${dokter?.gelar ?: ""}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TealMedisPrimary
            )
            Surface(color = TealMedisContainer, shape = RoundedCornerShape(10.dp)) {
                Text(
                    "No. STR: ${dokter?.identitasLogin ?: "-"} • Aturan Lokal: ${pengaturanState.versiAturanLokal}",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = TealMedisPrimary
                )
            }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onKeDaftarPasien, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.Default.People, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Buka Daftar Pasien")
            }
            OutlinedButton(onClick = onKeLihatAturan, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Default.MenuBook, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Lihat Pedoman & Aturan Aktif")
            }
            OutlinedButton(onClick = onKePengaturan, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Pengaturan & Cadangan Lokal")
            }
        }
    }

    DialogCadanganDanPembaruan(pengaturanVm = pengaturanVm, akunAktif = dokter)
}

@Composable
fun LayarBerandaPakar(
    pakar: Akun?,
    pengaturanVm: PengaturanViewModel,
    onKeKelolaAturan: () -> Unit,
    onKePengaturan: () -> Unit
) {
    val pengaturanState by pengaturanVm.uiState.collectAsState()
    LaunchedEffect(Unit) { pengaturanVm.muatStatusLokal() }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Mode Kurator Klinis:\n${pakar?.namaLengkap ?: "Pakar"}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TealMedisPrimary
            )
            Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(10.dp)) {
                Text(
                    "Isolasi Hak Akses Aktif: Pakar hanya mengelola pedoman & aturan CDSS, tanpa akses ke data rekam medis pasien.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF92400E)
                )
            }
            Text("Versi Aturan Klinis Aktif: ${pengaturanState.versiAturanLokal}", style = MaterialTheme.typography.labelMedium)
            Button(onClick = onKeKelolaAturan, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.Default.Tune, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Kelola Aturan Klinis")
            }
            OutlinedButton(onClick = onKePengaturan, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Pengaturan")
            }
        }
    }
}

// =========================================================================
// 5. DAFTAR PASIEN (FILTER TIPE DM, SORTING, BADGE KLINIS, BOTTOM BAR)
// =========================================================================
@Composable
fun LayarDaftarPasien(
    kartuPasienList: List<RingkasanKartuPasien>,
    onPilihPasien: (Long) -> Unit,
    onTambahPasien: () -> Unit,
    onKePengaturan: () -> Unit,
    onKembali: () -> Unit
) {
    var cari by rememberSaveable { mutableStateOf("") }
    var filterTipe by rememberSaveable { mutableStateOf("Semua") }
    var urutan by rememberSaveable { mutableStateOf("Terbaru") }

    val opsiFilter = listOf("Semua") + TipeDiabetes.entries.map { it.label }

    val tersaring = kartuPasienList
        .filter { item ->
            val p = item.pasien
            val cocokTeks = cari.isBlank() ||
                p.nama.contains(cari, ignoreCase = true) ||
                p.idPasienOtomatis.contains(cari, ignoreCase = true) ||
                (p.nomorRmFaskes?.contains(cari, ignoreCase = true) == true)
            val cocokTipe = filterTipe == "Semua" || p.tipeDiabetes.equals(filterTipe, ignoreCase = true)
            cocokTeks && cocokTipe
        }
        .let { list ->
            when (urutan) {
                "Nama A-Z" -> list.sortedBy { it.pasien.nama.lowercase() }
                "Prioritas Peringatan" -> list.sortedBy { it.peringatan.firstOrNull()?.tingkatPrioritas?.urutan ?: 99 }
                else -> list.sortedByDescending { it.pasien.id }
            }
        }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onTambahPasien,
                containerColor = TealMedisPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Pasien")
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = false,
                    onClick = onKembali,
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Beranda") }
                )
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.Default.People, contentDescription = null) },
                    label = { Text("Pasien") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onKePengaturan,
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Pengaturan") }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daftar Pasien (${tersaring.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = {
                    urutan = when (urutan) {
                        "Terbaru" -> "Prioritas Peringatan"
                        "Prioritas Peringatan" -> "Nama A-Z"
                        else -> "Terbaru"
                    }
                }) {
                    Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(urutan, style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedTextField(
                value = cari,
                onValueChange = { cari = it },
                label = { Text("Cari Nama, ID-000001, atau No. RM") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                opsiFilter.forEach { tipe ->
                    FilterChip(
                        selected = filterTipe == tipe,
                        onClick = { filterTipe = tipe },
                        label = { Text(tipe, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (tersaring.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada data pasien yang sesuai.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tersaring) { kartu ->
                        val p = kartu.pasien
                        val topAlert = kartu.peringatan.firstOrNull()
                        val badgeColor = when (topAlert?.tingkatPrioritas) {
                            TingkatPrioritas.KRITIS -> MerahKritis
                            TingkatPrioritas.PERHATIAN -> AmberPerhatian
                            TingkatPrioritas.INFORMASI -> BiruInformasi
                            null -> Color(0xFF16A34A)
                        }
                        val badgeLabel = when (topAlert?.tingkatPrioritas) {
                            TingkatPrioritas.KRITIS -> "${kartu.peringatan.size} Peringatan (KRITIS)"
                            TingkatPrioritas.PERHATIAN -> "${kartu.peringatan.size} Peringatan (PERHATIAN)"
                            TingkatPrioritas.INFORMASI -> "${kartu.peringatan.size} Info Target"
                            null -> if (kartu.jumlahKunjungan == 0) "Belum Ada Kunjungan" else "Terkendali"
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onPilihPasien(p.id) },
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(p.nama, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Surface(color = badgeColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            badgeLabel,
                                            color = badgeColor,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    "${p.idPasienOtomatis} • ${p.tipeDiabetes} • ${kartu.jumlahKunjungan} Kunjungan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 6. FORM PASIEN (DROPDOWN TIPE DM, JENIS KELAMIN, DATE PICKER, ALERGI OBAT)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayarFormPasien(
    dokterId: Long,
    idPasienEdit: Long?,
    glinidAktif: Boolean,
    viewModel: PasienViewModel,
    onKembali: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    val context = LocalContext.current
    var noRm by rememberSaveable { mutableStateOf("") }
    var nama by rememberSaveable { mutableStateOf("") }
    var kelamin by rememberSaveable { mutableStateOf("Laki-laki") }
    var tipeDm by rememberSaveable { mutableStateOf(TipeDiabetes.DMT2_DEWASA.label) }
    var tanggalLahirMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis() - (45L * 365 * 24 * 3600 * 1000)) }
    var alergiTerpilih by rememberSaveable { mutableStateOf("") }
    var existingPasien by remember { mutableStateOf<Pasien?>(null) }

    var expandTipe by remember { mutableStateOf(false) }
    var expandAlergi by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    LaunchedEffect(idPasienEdit) {
        if (idPasienEdit != null) {
            viewModel.ambilPasienUntukEdit(idPasienEdit)?.let { p ->
                existingPasien = p
                noRm = p.nomorRmFaskes ?: ""
                nama = p.nama
                kelamin = p.jenisKelamin
                tipeDm = p.tipeDiabetes
                tanggalLahirMillis = p.tanggalLahir
                alergiTerpilih = p.daftarAlergiObat
            }
        }
    }

    val semuaObatMaster = remember(glinidAktif) {
        MasterObatDiabetes.sembilanGolongan
            .filter { it.aktifBawaan || (it.id == "glinid" && glinidAktif) }
            .flatMap { it.daftarObat }
    }

    val fmtTanggal = remember { SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")) }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (idPasienEdit == null) "Tambah Pasien Baru" else "Ubah Profil Pasien",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = noRm,
                onValueChange = { noRm = it },
                label = { Text("No. RM Faskes (Opsional)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Nama Lengkap Pasien *") },
                modifier = Modifier.fillMaxWidth()
            )

            // Pemilih Tanggal Lahir
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = tanggalLahirMillis }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            val c = Calendar.getInstance().apply { set(year, month, day, 0, 0, 0) }
                            tanggalLahirMillis = c.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tanggal Lahir: ${fmtTanggal.format(Date(tanggalLahirMillis))}")
            }

            // Jenis Kelamin Segmented
            Text("Jenis Kelamin", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Laki-laki", "Perempuan").forEach { jk ->
                    FilterChip(
                        selected = kelamin == jk,
                        onClick = { kelamin = jk },
                        label = { Text(jk) }
                    )
                }
            }

            // Dropdown Tipe Diabetes (5 Kategori)
            ExposedDropdownMenuBox(expanded = expandTipe, onExpandedChange = { expandTipe = !expandTipe }) {
                OutlinedTextField(
                    value = tipeDm,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori / Tipe Diabetes") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandTipe) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expandTipe, onDismissRequest = { expandTipe = false }) {
                    TipeDiabetes.entries.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.label) },
                            onClick = {
                                tipeDm = item.label
                                expandTipe = false
                            }
                        )
                    }
                }
            }

            // Pemilih Multi-Obat Alergi dari Master Obat
            ExposedDropdownMenuBox(expanded = expandAlergi, onExpandedChange = { expandAlergi = !expandAlergi }) {
                OutlinedTextField(
                    value = alergiTerpilih,
                    onValueChange = { alergiTerpilih = it },
                    label = { Text("Daftar Alergi Obat (Pilih atau ketik)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandAlergi) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expandAlergi, onDismissRequest = { expandAlergi = false }) {
                    semuaObatMaster.forEach { obat ->
                        val daftarSekarang = alergiTerpilih.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val sudahAda = daftarSekarang.any { it.equals(obat, ignoreCase = true) }
                        DropdownMenuItem(
                            text = { Text(if (sudahAda) "✓ $obat" else obat) },
                            onClick = {
                                val diperbarui = if (sudahAda) {
                                    daftarSekarang.filterNot { it.equals(obat, ignoreCase = true) }
                                } else {
                                    daftarSekarang + obat
                                }
                                alergiTerpilih = diperbarui.joinToString(", ")
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                enabled = nama.isNotBlank(),
                onClick = {
                    val payload = Pasien(
                        id = existingPasien?.id ?: 0L,
                        dokterId = dokterId,
                        idPasienOtomatis = existingPasien?.idPasienOtomatis ?: "",
                        nomorRmFaskes = noRm.takeIf { it.isNotBlank() },
                        nama = nama.trim(),
                        tanggalLahir = tanggalLahirMillis,
                        jenisKelamin = kelamin,
                        tipeDiabetes = tipeDm,
                        daftarAlergiObat = alergiTerpilih.trim(),
                        targetIndividualAktif = existingPasien?.targetIndividualAktif
                    )
                    viewModel.simpanPasien(payload)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Simpan Data Pasien")
            }
            TextButton(onClick = onKembali, modifier = Modifier.fillMaxWidth()) { Text("← Batal") }
        }
    }
}

// =========================================================================
// 7. RINGKASAN PASIEN (GRAFIK TREN GLUKOSA/HbA1c, MODAL TARGET INDIVIDUAL, EKSPOR PDF)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayarRingkasanPasien(
    pasienId: Long,
    dokter: Akun?,
    versiAturan: String,
    glinidAktif: Boolean,
    viewModel: PasienViewModel,
    onTambahKunjungan: () -> Unit,
    onUbahPasien: () -> Unit,
    onKembali: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var tabGrafik by rememberSaveable { mutableIntStateOf(0) }
    var tampilModalTarget by rememberSaveable { mutableStateOf(false) }

    KolektorEventUi(viewModel, snackbarHostState) {}

    LaunchedEffect(pasienId, glinidAktif) {
        viewModel.evaluasiRingkasanPasien(pasienId, glinidAktif)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && dokter != null) {
            viewModel.eksporPdfRingkasanPasien(context, dokter, pasienId, uri, versiAturan)
        }
    }

    val pasien = uiState.pasienTerpilih
    val targetInd = remember(pasien?.targetIndividualAktif) {
        TargetIndividual.fromJson(pasien?.targetIndividualAktif)
    }
    val fmtTanggal = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")) }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onKembali) { Text("← Daftar Pasien") }
                    Row {
                        TextButton(onClick = onUbahPasien) { Text("Ubah Profil") }
                        TextButton(onClick = {
                            val namaFile = "Ringkasan_${pasien?.idPasienOtomatis ?: "Pasien"}.pdf"
                            pdfLauncher.launch(namaFile)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ekspor PDF")
                        }
                    }
                }
                Text(pasien?.nama ?: "Ringkasan Pasien", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${pasien?.idPasienOtomatis ?: ""} • ${pasien?.tipeDiabetes ?: ""} • No. RM: ${pasien?.nomorRmFaskes ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569)
                )
                if (!pasien?.daftarAlergiObat.isNullOrBlank()) {
                    Text(
                        "Alergi Obat: ${pasien?.daftarAlergiObat}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MerahKritis,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Kartu Target Glikemik (Standar vs Target Individual)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TealMedisContainer.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Target Glikemik Berlaku", fontWeight = FontWeight.Bold, color = TealMedisPrimary)
                            TextButton(onClick = { tampilModalTarget = true }) {
                                Text(if (targetInd?.aktif == true) "Ubah Target Individual" else "Atur Target Individual")
                            }
                        }
                        if (targetInd?.aktif == true) {
                            val rentang = if (targetInd.batasBawah != null) "${targetInd.batasBawah} – ${targetInd.batasAtas}" else "< ${targetInd.batasAtas}"
                            Text(
                                "Target Individual Aktif: ${targetInd.parameter} ${targetInd.jenisWaktu ?: ""} ($rentang)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("Alasan Klinis: ${targetInd.alasanKlinis}", style = MaterialTheme.typography.labelSmall)
                        } else {
                            Text(
                                "Menggunakan Target Standar Pedoman Nasional (${pasien?.tipeDiabetes ?: "-"}).",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Peringatan CDSS Aktif (Accordion Detail & Sumber Pedoman)
            item {
                Text("Peringatan Keputusan Klinis (${uiState.peringatanAktif.size})", fontWeight = FontWeight.Bold)
            }
            if (uiState.peringatanAktif.isEmpty()) {
                item {
                    Surface(color = Color(0xFFF0FDF4), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "✓ Tidak ada peringatan klinis aktif pada kunjungan terakhir.",
                            color = Color(0xFF15803D),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                items(uiState.peringatanAktif) { peringatan ->
                    var expanded by remember { mutableStateOf(false) }
                    val warna = when (peringatan.tingkatPrioritas) {
                        TingkatPrioritas.KRITIS -> MerahKritis
                        TingkatPrioritas.PERHATIAN -> AmberPerhatian
                        TingkatPrioritas.INFORMASI -> BiruInformasi
                    }
                    Card(
                        border = BorderStroke(1.dp, warna.copy(alpha = 0.4f)),
                        colors = CardDefaults.cardColors(containerColor = warna.copy(alpha = 0.06f)),
                        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "[${peringatan.tingkatPrioritas.name}] ${peringatan.namaPeringatan}",
                                    color = warna,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = warna
                                )
                            }
                            Text(peringatan.ringkasan, style = MaterialTheme.typography.bodySmall)
                            AnimatedVisibility(visible = expanded) {
                                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(peringatan.detailKlinis, style = MaterialTheme.typography.bodySmall)
                                    Text("Sumber: ${peringatan.sumberPedoman}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Grafik Tren Glukosa Kapiler & HbA1c
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Grafik Tren Pemeriksaan", fontWeight = FontWeight.Bold)
                        TabRow(selectedTabIndex = tabGrafik) {
                            Tab(selected = tabGrafik == 0, onClick = { tabGrafik = 0 }, text = { Text("Glukosa (mg/dL)") })
                            Tab(selected = tabGrafik == 1, onClick = { tabGrafik = 1 }, text = { Text("HbA1c (%)") })
                        }
                        Spacer(Modifier.height(10.dp))
                        val titikData = if (tabGrafik == 0) {
                            uiState.riwayatKunjungan.map { fmtTanggal.format(Date(it.tanggal)) to it.glukosaKapiler.toFloat() }
                        } else {
                            uiState.riwayatKunjungan.mapNotNull { k ->
                                k.hba1c?.let { fmtTanggal.format(Date(k.tanggal)) to it.toFloat() }
                            }
                        }
                        if (titikData.isEmpty()) {
                            Text("Belum ada data numerik untuk grafik ini.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        } else {
                            GrafikGarisKlinis(
                                titik = titikData,
                                satuan = if (tabGrafik == 0) "mg/dL" else "%",
                                warnaGaris = if (tabGrafik == 0) TealMedisPrimary else AmberPerhatian
                            )
                        }
                    }
                }
            }

            // Tombol Tambah Kunjungan Baru
            item {
                Button(onClick = onTambahKunjungan, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah Kunjungan Baru")
                }
            }

            // Riwayat Kunjungan Kronologis
            item {
                Text("Riwayat Kunjungan (${uiState.riwayatKunjungan.size})", fontWeight = FontWeight.Bold)
            }
            items(uiState.riwayatKunjungan.reversed()) { k ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${fmtTanggal.format(Date(k.tanggal))} • ${k.jenisWaktu}: ${k.glukosaKapiler.toInt()} mg/dL",
                            fontWeight = FontWeight.Bold
                        )
                        val meta = buildList {
                            k.hba1c?.let { add("HbA1c: $it%") }
                            k.egfr?.let { add("eGFR: ${it.toInt()}") }
                            add("Obat: ${k.statusKelengkapanObat}")
                        }.joinToString(" • ")
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
                        if (k.daftarObatSaatIni.isNotBlank()) {
                            Text("Terapi: ${k.daftarObatSaatIni}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (tampilModalTarget) {
        var parameter by rememberSaveable { mutableStateOf(targetInd?.parameter ?: "HbA1c") }
        var jenisWaktu by rememberSaveable { mutableStateOf(targetInd?.jenisWaktu ?: JenisWaktuGlukosa.PUASA.label) }
        var batasBawah by rememberSaveable { mutableStateOf(targetInd?.batasBawah?.toString() ?: "") }
        var batasAtas by rememberSaveable { mutableStateOf(targetInd?.batasAtas?.toString() ?: "7.5") }
        var alasan by rememberSaveable { mutableStateOf(targetInd?.alasanKlinis ?: "") }

        AlertDialog(
            onDismissRequest = { tampilModalTarget = false },
            title = { Text("Target Individual Pasien", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("HbA1c", "Glukosa").forEach { param ->
                            FilterChip(
                                selected = parameter == param,
                                onClick = { parameter = param },
                                label = { Text(param) }
                            )
                        }
                    }
                    if (parameter == "Glukosa") {
                        OutlinedTextField(
                            value = jenisWaktu,
                            onValueChange = { jenisWaktu = it },
                            label = { Text("Jenis Waktu (mis. Puasa / 2 jam PP)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = batasBawah,
                            onValueChange = { batasBawah = it },
                            label = { Text("Batas Bawah (mg/dL)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = batasAtas,
                        onValueChange = { batasAtas = it },
                        label = { Text(if (parameter == "HbA1c") "Batas Atas HbA1c (%)" else "Batas Atas Glukosa (mg/dL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = alasan,
                        onValueChange = { alasan = it },
                        label = { Text("Alasan Klinis Dokter (Wajib)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = batasAtas.toDoubleOrNull() != null && alasan.isNotBlank(),
                    onClick = {
                        viewModel.simpanTargetIndividual(
                            pasienId = pasienId,
                            target = TargetIndividual(
                                aktif = true,
                                parameter = parameter,
                                jenisWaktu = if (parameter == "Glukosa") jenisWaktu else null,
                                batasBawah = if (parameter == "Glukosa") batasBawah.toDoubleOrNull() else null,
                                batasAtas = batasAtas.toDouble(),
                                alasanKlinis = alasan.trim()
                            ),
                            glinidAktif = glinidAktif
                        )
                        tampilModalTarget = false
                    }
                ) {
                    Text("Simpan Target")
                }
            },
            dismissButton = {
                Row {
                    if (targetInd?.aktif == true) {
                        TextButton(onClick = {
                            viewModel.simpanTargetIndividual(pasienId, null, glinidAktif)
                            tampilModalTarget = false
                        }) {
                            Text("Reset Standar", color = MerahKritis)
                        }
                    }
                    TextButton(onClick = { tampilModalTarget = false }) {
                        Text("Batal")
                    }
                }
            }
        )
    }
}

@Composable
fun GrafikGarisKlinis(
    titik: List<Pair<String, Float>>,
    satuan: String,
    warnaGaris: Color
) {
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp).padding(8.dp)) {
            val minVal = (titik.minOf { it.second } * 0.9f)
            val maxVal = (titik.maxOf { it.second } * 1.1f).coerceAtLeast(minVal + 1f)
            val stepX = if (titik.size > 1) size.width / (titik.size - 1) else size.width / 2f

            val path = Path()
            titik.forEachIndexed { idx, (_, nilai) ->
                val x = if (titik.size > 1) idx * stepX else size.width / 2f
                val ratio = (nilai - minVal) / (maxVal - minVal)
                val y = size.height - (ratio * size.height)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            if (titik.size > 1) {
                drawPath(path = path, color = warnaGaris, style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
            titik.forEachIndexed { idx, (_, nilai) ->
                val x = if (titik.size > 1) idx * stepX else size.width / 2f
                val ratio = (nilai - minVal) / (maxVal - minVal)
                val y = size.height - (ratio * size.height)
                drawCircle(color = warnaGaris, radius = 8f, center = Offset(x, y))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            titik.forEach { (tgl, nilai) ->
                Text("$tgl: $nilai $satuan", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
            }
        }
    }
}

// =========================================================================
// 8. FORM KUNJUNGAN (STATUS PENILAIAN REAL-TIME, 9 GOLONGAN OBAT, KATABOLIK)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayarFormKunjungan(
    pasienId: Long,
    glinidAktif: Boolean,
    viewModel: PasienViewModel,
    onKembali: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val pasien = uiState.pasienTerpilih
    val mesinKlinis = remember { MesinAturanKlinis() }
    val snackbarHostState = remember { SnackbarHostState() }

    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)
    LaunchedEffect(pasienId) { viewModel.evaluasiRingkasanPasien(pasienId, glinidAktif) }

    var glukosa by rememberSaveable { mutableStateOf("") }
    var jenisWaktu by rememberSaveable { mutableStateOf(JenisWaktuGlukosa.PUASA.label) }
    var hba1c by rememberSaveable { mutableStateOf("") }
    var egfr by rememberSaveable { mutableStateOf("") }
    var obatTerpilih by rememberSaveable { mutableStateOf("") }
    var obatLengkap by rememberSaveable { mutableStateOf(true) }
    var katabolik by rememberSaveable { mutableStateOf(KondisiKatabolik.TIDAK.name) }
    var catatan by rememberSaveable { mutableStateOf("") }

    var expandWaktu by remember { mutableStateOf(false) }
    var expandObat by remember { mutableStateOf(false) }

    val statusWaktu = remember(pasien?.tipeDiabetes, jenisWaktu) {
        mesinKlinis.cekStatusPenilaianWaktu(pasien?.tipeDiabetes ?: TipeDiabetes.DMT2_DEWASA.label, jenisWaktu)
    }

    val daftarGolonganAktif = remember(glinidAktif) {
        MasterObatDiabetes.sembilanGolongan.filter { it.aktifBawaan || (it.id == "glinid" && glinidAktif) }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Input Kunjungan Klinis", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Pasien: ${pasien?.nama ?: "-"} (${pasien?.tipeDiabetes ?: "-"})", style = MaterialTheme.typography.bodySmall)

            OutlinedTextField(
                value = glukosa,
                onValueChange = { glukosa = it },
                label = { Text("Glukosa Kapiler (mg/dL) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Dropdown Jenis Waktu Glukosa (6 Pilihan) + Indikator Dinilai/Tidak Dinilai Real-Time
            ExposedDropdownMenuBox(expanded = expandWaktu, onExpandedChange = { expandWaktu = !expandWaktu }) {
                OutlinedTextField(
                    value = jenisWaktu,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Waktu Pengukuran Glukosa") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandWaktu) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expandWaktu, onDismissRequest = { expandWaktu = false }) {
                    JenisWaktuGlukosa.entries.forEach { w ->
                        DropdownMenuItem(
                            text = { Text(w.label) },
                            onClick = {
                                jenisWaktu = w.label
                                expandWaktu = false
                            }
                        )
                    }
                }
            }

            Surface(
                color = if (statusWaktu.dinilai) TealMedisContainer else Color(0xFFF1F5F9),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    statusWaktu.keteranganTarget,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (statusWaktu.dinilai) TealMedisPrimary else Color(0xFF475569),
                    modifier = Modifier.padding(10.dp)
                )
            }

            OutlinedTextField(
                value = hba1c,
                onValueChange = { hba1c = it },
                label = { Text("HbA1c (% opsional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = egfr,
                onValueChange = { egfr = it },
                label = { Text("eGFR / LFG (mL/menit/1,73 m² opsional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Dropdown Multi-Pilih 9 Golongan Obat Diabetes
            ExposedDropdownMenuBox(expanded = expandObat, onExpandedChange = { expandObat = !expandObat }) {
                OutlinedTextField(
                    value = obatTerpilih,
                    onValueChange = { obatTerpilih = it },
                    label = { Text("Terapi Obat Diabetes Saat Ini") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandObat) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expandObat, onDismissRequest = { expandObat = false }) {
                    daftarGolonganAktif.forEach { gol ->
                        Text(
                            gol.namaGolongan,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = TealMedisPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        gol.daftarObat.forEach { obat ->
                            val daftarSekarang = obatTerpilih.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            val sudahAda = daftarSekarang.any { it.equals(obat, ignoreCase = true) }
                            DropdownMenuItem(
                                text = { Text(if (sudahAda) "✓ $obat" else obat) },
                                onClick = {
                                    val diperbarui = if (sudahAda) {
                                        daftarSekarang.filterNot { it.equals(obat, ignoreCase = true) }
                                    } else {
                                        daftarSekarang + obat
                                    }
                                    obatTerpilih = diperbarui.joinToString(", ")
                                }
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = obatLengkap, onCheckedChange = { obatLengkap = it })
                Text("Daftar obat pasien sudah terkonfirmasi lengkap", style = MaterialTheme.typography.bodySmall)
            }

            // Kondisi Katabolik (Ya / Tidak / Tidak Diketahui)
            Text("Kondisi Katabolik (Penurunan BB drastis / poliuria berat)", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KondisiKatabolik.entries.forEach { kond ->
                    FilterChip(
                        selected = katabolik == kond.name,
                        onClick = { katabolik = kond.name },
                        label = { Text(kond.name.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = catatan,
                onValueChange = { catatan = it },
                label = { Text("Catatan Klinis Dokter (Opsional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))
            Button(
                enabled = glukosa.toDoubleOrNull() != null,
                onClick = {
                    viewModel.simpanKunjungan(
                        Kunjungan(
                            pasienId = pasienId,
                            tanggal = System.currentTimeMillis(),
                            glukosaKapiler = glukosa.toDouble(),
                            jenisWaktu = jenisWaktu,
                            hba1c = hba1c.toDoubleOrNull(),
                            egfr = egfr.toDoubleOrNull(),
                            daftarObatSaatIni = obatTerpilih.trim(),
                            statusKelengkapanObat = if (obatLengkap) StatusKelengkapanObat.LENGKAP.name else StatusKelengkapanObat.TIDAK_DIKETAHUI.name,
                            kondisiKatabolik = katabolik,
                            catatan = catatan.takeIf { it.isNotBlank() }
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Simpan & Evaluasi Kunjungan")
            }
            TextButton(onClick = onKembali, modifier = Modifier.fillMaxWidth()) { Text("← Batal") }
        }
    }
}

// =========================================================================
// 9. KELOLA ATURAN KLINIS (3 TAB: TARGET GLIKEMIK, LOGIKA R1-R11, GOLONGAN OBAT)
// =========================================================================
@Composable
fun LayarKelolaAturan(
    isPakar: Boolean,
    viewModel: PakarViewModel,
    onKembali: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var catatanRilis by rememberSaveable { mutableStateOf("Pembaruan parameter klinis berdasarkan pedoman terbaru.") }

    var editTarget by remember { mutableStateOf<AturanTarget?>(null) }
    var editPeringatan by remember { mutableStateOf<AturanPeringatan?>(null) }

    KolektorEventUi(viewModel, snackbarHostState) {}
    LaunchedEffect(Unit) { viewModel.muatAturanKlinis() }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onKembali) { Text("← Beranda") }
                Text("Versi: ${uiState.versiAturan}", style = MaterialTheme.typography.labelMedium, color = TealMedisPrimary)
            }
            Text(
                if (isPakar) "Kurasi Aturan Klinis (Mode Pakar)" else "Pedoman & Aturan Aktif (Baca-Saja)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Target Glikemik") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Logika R1–R11") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Golongan Obat") })
            }
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tabIndex == 0) {
                    items(uiState.daftarTarget) { t ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = isPakar) { editTarget = t },
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${t.tipeDiabetes} • ${t.parameter} (${t.jenisWaktuAcuan})", fontWeight = FontWeight.Bold)
                                    if (isPakar) Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = TealMedisPrimary)
                                }
                                val rentang = if (t.batasBawah != null) "${t.batasBawah} – ${t.batasAtas}" else "< ${t.batasAtas}"
                                Text("Target: $rentang • ${t.sumberPedoman}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } else if (tabIndex == 1) {
                    items(uiState.daftarPeringatan) { r ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = isPakar) { editPeringatan = r },
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("[${r.kode}] ${r.namaPeringatan}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(
                                        if (r.statusAktif) "AKTIF" else "NONAKTIF",
                                        color = if (r.statusAktif) Color(0xFF16A34A) else Color.Gray,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text("Prioritas: ${r.tingkatPrioritas} • Ambang: ${r.parameterAmbang}", style = MaterialTheme.typography.bodySmall)
                                Text("Sumber: ${r.sumberPedoman}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            }
                        }
                    }
                } else {
                    items(MasterObatDiabetes.sembilanGolongan) { gol ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(gol.namaGolongan, fontWeight = FontWeight.Bold)
                                        Text(gol.daftarObat.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (gol.id == "glinid" && isPakar) {
                                        Switch(
                                            checked = uiState.glinidAktif,
                                            onCheckedChange = { viewModel.ubahStatusAktivasiGlinid(it) }
                                        )
                                    } else {
                                        val aktif = gol.aktifBawaan || (gol.id == "glinid" && uiState.glinidAktif)
                                        Text(
                                            if (aktif) "Aktif" else "Nonaktif",
                                            color = if (aktif) TealMedisPrimary else Color.Gray,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isPakar) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = catatanRilis,
                    onValueChange = { catatanRilis = it },
                    label = { Text("Catatan Rilis Pembaruan") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.terbitkanPembaruanAturan(catatanRilis) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Terbitkan Pembaruan Aturan ke Cloud")
                }
            }
        }
    }

    // Dialog Edit Target Glikemik (Mode Pakar)
    editTarget?.let { target ->
        var bawahStr by remember { mutableStateOf(target.batasBawah?.toString() ?: "") }
        var atasStr by remember { mutableStateOf(target.batasAtas.toString()) }
        var sumberStr by remember { mutableStateOf(target.sumberPedoman) }

        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("Ubah Target: ${target.tipeDiabetes}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bawahStr, onValueChange = { bawahStr = it }, label = { Text("Batas Bawah (kosongkan jika < atas)") })
                    OutlinedTextField(value = atasStr, onValueChange = { atasStr = it }, label = { Text("Batas Atas") })
                    OutlinedTextField(value = sumberStr, onValueChange = { sumberStr = it }, label = { Text("Sumber Pedoman") })
                }
            },
            confirmButton = {
                Button(
                    enabled = atasStr.toDoubleOrNull() != null,
                    onClick = {
                        viewModel.ubahAturanTarget(
                            target.copy(
                                batasBawah = bawahStr.toDoubleOrNull(),
                                batasAtas = atasStr.toDouble(),
                                sumberPedoman = sumberStr
                            )
                        )
                        editTarget = null
                    }
                ) { Text("Simpan Draf") }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("Batal") } }
        )
    }

    // Dialog Edit Aturan Peringatan R1-R11 (Mode Pakar)
    editPeringatan?.let { rule ->
        var ambangStr by remember { mutableStateOf(rule.parameterAmbang) }
        var sumberStr by remember { mutableStateOf(rule.sumberPedoman) }
        var aktif by remember { mutableStateOf(rule.statusAktif) }

        AlertDialog(
            onDismissRequest = { editPeringatan = null },
            title = { Text("Ubah Aturan [${rule.kode}]") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ambangStr, onValueChange = { ambangStr = it }, label = { Text("Parameter Ambang") })
                    OutlinedTextField(value = sumberStr, onValueChange = { sumberStr = it }, label = { Text("Sumber Pedoman") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = aktif, onCheckedChange = { aktif = it })
                        Text("Aturan Aktif")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.ubahAturanPeringatan(
                        rule.copy(parameterAmbang = ambangStr, sumberPedoman = sumberStr, statusAktif = aktif)
                    )
                    editPeringatan = null
                }) { Text("Simpan Draf") }
            },
            dismissButton = { TextButton(onClick = { editPeringatan = null }) { Text("Batal") } }
        )
    }
}

// =========================================================================
// 10. LAYAR PENGATURAN (BACKUP/RESTORE SAF, ATUR ULANG APLIKASI, KUNCI PIN, LOGOUT)
// =========================================================================
@Composable
fun LayarPengaturan(
    authVm: AutentikasiViewModel,
    pengaturanVm: PengaturanViewModel,
    onKunciPin: () -> Unit,
    onKeBeranda: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    val authState by authVm.uiState.collectAsState()
    val uiState by pengaturanVm.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var tampilKonfirmasiReset by rememberSaveable { mutableStateOf(false) }

    KolektorEventUi(authVm, snackbarHostState, onNavigasi)
    KolektorEventUi(pengaturanVm, snackbarHostState, onNavigasi)

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val akun = authState.akunAktif
        if (uri != null && akun != null) {
            pengaturanVm.cadangkanDataLokal(uri, akun)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pengaturanVm.prosesFilePemulihan(uri, authState.akunAktif)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(onClick = onKeBeranda) { Text("← Beranda") }
            Text("Pengaturan & Keamanan Lokal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(authState.akunAktif?.namaLengkap ?: "-", fontWeight = FontWeight.Bold)
                    Text("Peran: ${authState.akunAktif?.role ?: "-"} • Versi Aturan: ${uiState.versiAturanLokal}", style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedButton(
                onClick = { backupLauncher.launch("GlucoMed_Backup_${System.currentTimeMillis()}.json") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Backup, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cadangkan Data Lokal (.json)")
            }

            OutlinedButton(
                onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Restore, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Pulihkan Data dari Cadangan (.json)")
            }

            OutlinedButton(onClick = onKunciPin, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Kunci Layar (PIN 6 Digit)")
            }

            OutlinedButton(
                onClick = { tampilKonfirmasiReset = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MerahKritis),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Atur Ulang Aplikasi (Hapus Semua Data Lokal)")
            }

            Spacer(Modifier.height(6.dp))
            Button(onClick = { authVm.logout() }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Logout")
            }
        }
    }

    DialogCadanganDanPembaruan(pengaturanVm = pengaturanVm, akunAktif = authState.akunAktif)

    if (tampilKonfirmasiReset) {
        AlertDialog(
            onDismissRequest = { tampilKonfirmasiReset = false },
            title = { Text("Hapus Seluruh Data Lokal?", color = MerahKritis, fontWeight = FontWeight.Bold) },
            text = {
                Text("Tindakan ini akan menghapus permanen seluruh akun, data pasien, dan riwayat kunjungan di perangkat ini. Pastikan Anda sudah mencadangkan data (.json) jika diperlukan.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MerahKritis),
                    onClick = {
                        tampilKonfirmasiReset = false
                        authVm.aturUlangAplikasi()
                    }
                ) {
                    Text("Ya, Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilKonfirmasiReset = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
