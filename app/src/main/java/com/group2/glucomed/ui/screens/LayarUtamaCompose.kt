package com.group2.glucomed.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group2.glucomed.data.local.entity.*
import com.group2.glucomed.domain.cdss.MesinAturanKlinis
import com.group2.glucomed.domain.model.*
import com.group2.glucomed.ui.theme.*
import com.group2.glucomed.ui.viewmodel.*
import com.group2.glucomed.R
import java.text.SimpleDateFormat
import java.util.*

private val BgLayarPrototipe = Color(0xFFF8FAFC)
private val TeksUtamaGelap = Color(0xFF0F172A)
private val TeksSekunder = Color(0xFF475569)
private val GarisKartu = Color(0xFFE2E8F0)
private val PermukaanAmber = Color(0xFFFEF3C7)
private val TeksAmberGelap = Color(0xFF92400E)
private val PermukaanSukses = Color(0xFFF0FDF4)
private val TeksSukses = Color(0xFF15803D)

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
            color = MerahKritis.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, MerahKritis.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MerahKritis, modifier = Modifier.size(18.dp))
                Text(pesanError, color = MerahKritis, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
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
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = TealMedisContainer, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            "PEMBARUAN PEDOMAN • ${paket.versi}",
                            color = TealMedisPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text("Pembaruan Aturan Klinis", fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(paket.catatanPerubahan, style = MaterialTheme.typography.bodyMedium, color = TeksSekunder)
                    Surface(color = BgLayarPrototipe, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Sumber: ${paket.sumberPedoman}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TeksSekunder,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { pengaturanVm.terapkanPembaruanAturan() },
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary)
                ) {
                    Text("Terapkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { pengaturanVm.tundaPembaruanAturan() }) {
                    Text("Nanti", color = TeksSekunder)
                }
            }
        )
    }

    state.dialogPenolakanPeran?.let { alasan ->
        AlertDialog(
            onDismissRequest = { pengaturanVm.tutupDialogCadangan() },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Pemulihan Ditolak (Isolasi Peran)", color = MerahKritis, fontWeight = FontWeight.Bold) },
            text = { Text(alasan, color = TeksSekunder) },
            confirmButton = {
                Button(
                    onClick = { pengaturanVm.tutupDialogCadangan() },
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary)
                ) {
                    Text("Mengerti")
                }
            }
        )
    }

    state.dialogKonfirmasiAlihStr?.let { info ->
        AlertDialog(
            onDismissRequest = { pengaturanVm.tutupDialogCadangan() },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Perbedaan Identitas STR Dokter", fontWeight = FontWeight.Bold, color = TeksUtamaGelap) },
            text = {
                Text(
                    "Berkas cadangan ini dibuat oleh ${info.namaPemilikAsal} (STR: ${info.strPemilikAsal}) " +
                            "dan berisi ${info.jumlahPasien} data pasien.\n\n" +
                            "Apakah Anda yakin ingin memulihkan dan mengalihkan kepemilikan data pasien tersebut ke akun STR Anda?",
                    color = TeksSekunder
                )
            },
            confirmButton = {
                Button(
                    onClick = { pengaturanVm.konfirmasiAlihKepemilikanStr(akunAktif) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary)
                ) {
                    Text("Ya, Alihkan & Pulihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pengaturanVm.tutupDialogCadangan() }) {
                    Text("Batal", color = TeksSekunder)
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(TealMedisContainer.copy(alpha = 0.55f), Color.White, Color.White)
                    )
                )
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = TealMedisPrimary,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.teal_medical_notebook_icon),
                            contentDescription = "Logo GlucoMed",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "GlucoMed",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TeksUtamaGelap
                )
                Text(
                    "Pendukung Keputusan Klinis Diabetes",
                    style = MaterialTheme.typography.bodySmall,
                    color = TeksSekunder
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = PermukaanSukses,
                    border = BorderStroke(1.dp, TeksSukses.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(TeksSukses))
                        Text(
                            "Kendali Utuh, Pasien Terjaga",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TeksSukses
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BannerGalatInline(errorAuth ?: errorPengaturan)

                OutlinedTextField(
                    value = identitas,
                    onValueChange = { identitas = it; viewModel.bersihkanError() },
                    label = { Text("Nomor STR / Kode Aktivasi") },
                    placeholder = { Text("No. STR Dokter atau Kode Pakar") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = kataSandi,
                    onValueChange = { kataSandi = it; viewModel.bersihkanError() },
                    label = { Text("Kata Sandi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = if (sandiTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { sandiTerlihat = !sandiTerlihat }) {
                            Icon(
                                imageVector = if (sandiTerlihat) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Tampilkan/Sembunyikan Sandi",
                                tint = TeksSekunder
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    enabled = identitas.isNotBlank() && kataSandi.isNotBlank(),
                    onClick = { viewModel.loginTerpadu(identitas, kataSandi) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Masuk", fontWeight = FontWeight.Bold)
                }

                TextButton(onClick = onKeLupaSandi, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Lupa Kata Sandi?", color = TealMedisPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = GarisKartu)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Belum memiliki akun? ", style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
                    Text(
                        "Daftar Sekarang",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = TealMedisPrimary,
                        modifier = Modifier.clickable { onKeRegistrasi() }
                    )
                }
                Surface(
                    color = TealMedisContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable { tampilModalRestore = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, tint = TealMedisPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            "Pulihkan Data dari Cadangan (.json)",
                            style = MaterialTheme.typography.labelLarge,
                            color = TealMedisPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (tampilModalRestore) {
        AlertDialog(
            onDismissRequest = { tampilModalRestore = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Pulihkan Cadangan Lokal", fontWeight = FontWeight.Bold, color = TeksUtamaGelap) },
            text = {
                Text(
                    "Pilih berkas cadangan .json GlucoMed dari penyimpanan perangkat Anda untuk memulihkan akun dan data pasien offline.",
                    color = TeksSekunder
                )
            },
            confirmButton = {
                Button(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary)
                ) {
                    Text("Pilih Berkas .json")
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilModalRestore = false }) {
                    Text("Batal", color = TeksSekunder)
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        topBar = { TopBarPrototipe(judul = "Registrasi Akun", teksKiri = "← Kembali", onKiri = onKembali) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SegmentedRoleSwitch(
                selectedIndex = tabIndex,
                labels = listOf("Dokter", "Pakar"),
                onSelect = { tabIndex = it; viewModel.bersihkanError() }
            )

            BannerGalatInline(errorAuth)

            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Nama Lengkap") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            if (tabIndex == 0) {
                OutlinedTextField(
                    value = gelar,
                    onValueChange = { gelar = it },
                    label = { Text("Gelar (mis. Sp.PD)") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = identitas,
                onValueChange = { identitas = it },
                label = { Text(if (tabIndex == 0) "Nomor STR (Wajib)" else "Kode Aktivasi Tim (Unik)") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = sandi,
                    onValueChange = { sandi = it },
                    label = { Text("Kata Sandi (≥6)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = if (sandiTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { sandiTerlihat = !sandiTerlihat }) {
                            Icon(
                                if (sandiTerlihat) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = TeksSekunder
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                    label = { Text("PIN (6 Digit)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = PermukaanAmber.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, AmberPerhatian.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = setujuDisclaimer,
                        onCheckedChange = { setujuDisclaimer = it },
                        colors = CheckboxDefaults.colors(checkedColor = TealMedisPrimary)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Disclaimer Penggunaan Klinis",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TeksAmberGelap
                        )
                        Text(
                            "Saya telah membaca dan menyetujui ketentuan CDSS GlucoMed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TeksUtamaGelap
                        )
                        Text(
                            "Baca naskah lengkap disclaimer →",
                            color = TealMedisPrimary,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 2.dp).clickable { tampilModalDisclaimer = true }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                enabled = setujuDisclaimer && pin.length == 6 && nama.isNotBlank() && identitas.isNotBlank() && sandi.length >= 6,
                onClick = {
                    if (tabIndex == 0) viewModel.registrasiDokter(nama, gelar, identitas, sandi, pin)
                    else viewModel.registrasiPakar(nama, identitas, sandi, pin)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (tabIndex == 0) "Daftar Akun Dokter" else "Daftar Akun Pakar", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (tampilModalDisclaimer) {
        AlertDialog(
            onDismissRequest = { tampilModalDisclaimer = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Disclaimer Penggunaan Klinis GlucoMed", fontWeight = FontWeight.Bold, color = TeksUtamaGelap) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "1. GlucoMed adalah sistem pendukung keputusan klinis (CDSS) pasif berbasis aturan pedoman nasional (PNPK DM & PERKENI) untuk membantu tenaga medis memantau parameter glikemik dan keselamatan terapi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TeksSekunder
                    )
                    Text(
                        "2. Sistem ini tidak menggantikan penilaian klinis profesional dokter, anamnesis langsung, maupun pemeriksaan fisik pasien.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TeksSekunder
                    )
                    Text(
                        "3. Seluruh data rekam medis pasien disimpan secara lokal (offline-first) di perangkat ini dan menjadi tanggung jawab penuh pemegang akun STR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TeksSekunder
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { setujuDisclaimer = true; tampilModalDisclaimer = false },
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary)
                ) {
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(TealMedisContainer.copy(alpha = 0.35f), Color.White)))
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = TealMedisContainer,
                border = BorderStroke(1.dp, TealMedisPrimary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = TealMedisPrimary, modifier = Modifier.size(30.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Sesi Terkunci", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
            Text(
                "Masukkan 6 digit PIN keamanan lokal untuk membuka kembali GlucoMed.",
                style = MaterialTheme.typography.bodySmall,
                color = TeksSekunder,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            BannerGalatInline(errorAuth)
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6) { pin = it.filter(Char::isDigit); viewModel.bersihkanError() } },
                label = { Text("PIN 6 Digit") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Button(
                enabled = pin.length == 6,
                onClick = { viewModel.bukaKunciPin(pin) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Buka Kunci", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onKeLupaSandi) {
                Text("Lupa Kata Sandi?", color = TealMedisPrimary, fontWeight = FontWeight.SemiBold)
            }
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        topBar = { TopBarPrototipe(judul = "Atur Ulang Kata Sandi", teksKiri = "← Login", onKiri = onKembali) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = BiruInformasi.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, BiruInformasi.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Verifikasi Offline: Masukkan Nomor STR / Kode Aktivasi beserta PIN 6 digit lokal untuk mengatur kata sandi baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TeksUtamaGelap,
                    modifier = Modifier.padding(12.dp)
                )
            }
            BannerGalatInline(errorAuth)
            OutlinedTextField(
                value = identitas,
                onValueChange = { identitas = it },
                label = { Text("Nomor STR / Kode Aktivasi") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                label = { Text("PIN Keamanan (6 Digit)") },
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sandiBaru,
                onValueChange = { sandiBaru = it },
                label = { Text("Kata Sandi Baru (Min. 6 Karakter)") },
                shape = RoundedCornerShape(14.dp),
                visualTransformation = if (sandiTerlihat) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { sandiTerlihat = !sandiTerlihat }) {
                        Icon(if (sandiTerlihat) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Button(
                enabled = identitas.isNotBlank() && pin.length == 6 && sandiBaru.length >= 6,
                onClick = { viewModel.aturUlangKataSandi(identitas, pin, sandiBaru) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Simpan Kata Sandi Baru", fontWeight = FontWeight.Bold)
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

    Scaffold(containerColor = BgLayarPrototipe) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HeaderBerandaMelengkung(
                sapaan = "Selamat Bertugas,",
                judul = "${dokter?.namaLengkap ?: "Dokter"} ${dokter?.gelar ?: ""}".trim(),
                warnaLatar = TealMedisPrimary,
                aksiKanan = {
                    IconButton(
                        onClick = onKePengaturan,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = Color.White)
                    }
                }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KartuMetrikHeader("STR", dokter?.identitasLogin ?: "-", Modifier.weight(1.2f))
                    KartuMetrikHeader("Aturan", pengaturanState.versiAturanLokal, Modifier.weight(1f))
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "MENU KLINIS DOKTER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TeksSekunder,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                KartuMenuBeranda(
                    ikon = Icons.Default.People,
                    ikonBg = TealMedisContainer,
                    ikonTint = TealMedisPrimary,
                    judul = "Buka Daftar Pasien",
                    subjudul = "Kelola kunjungan, grafik tren & ekspor PDF",
                    onClick = onKeDaftarPasien
                )
                KartuMenuBeranda(
                    ikon = Icons.Default.MenuBook,
                    ikonBg = BiruInformasi.copy(alpha = 0.12f),
                    ikonTint = BiruInformasi,
                    judul = "Lihat Pedoman & Aturan Aktif",
                    subjudul = "Target glikemik & rujukan PNPK / PERKENI",
                    onClick = onKeLihatAturan
                )
                KartuMenuBeranda(
                    ikon = Icons.Default.Settings,
                    ikonBg = GarisKartu.copy(alpha = 0.6f),
                    ikonTint = TeksUtamaGelap,
                    judul = "Pengaturan & Cadangan Lokal",
                    subjudul = "Backup/restore SAF (.json), PIN & sesi",
                    onClick = onKePengaturan
                )

                Spacer(Modifier.height(2.dp))
                KartuPrivasiLokal()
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

    Scaffold(containerColor = BgLayarPrototipe) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HeaderBerandaMelengkung(
                sapaan = "Mode Kurator Klinis",
                judul = pakar?.namaLengkap ?: "Pakar",
                warnaLatar = TeksUtamaGelap,
                aksiKanan = {
                    IconButton(
                        onClick = onKePengaturan,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = Color.White)
                    }
                }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KartuMetrikHeader("Versi Aturan", pengaturanState.versiAturanLokal, Modifier.weight(1f))
                    KartuMetrikHeader("Akses", "Kurator CDSS", Modifier.weight(1f))
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = PermukaanAmber,
                    border = BorderStroke(1.dp, AmberPerhatian.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Isolasi Hak Akses Aktif: Pakar hanya mengelola pedoman & aturan CDSS, tanpa akses ke data rekam medis pasien.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TeksAmberGelap
                    )
                }

                KartuMenuBeranda(
                    ikon = Icons.Default.Tune,
                    ikonBg = TealMedisContainer,
                    ikonTint = TealMedisPrimary,
                    judul = "Kelola Aturan Klinis",
                    subjudul = "Target glikemik, logika R1–R11 & golongan obat",
                    onClick = onKeKelolaAturan
                )
                KartuMenuBeranda(
                    ikon = Icons.Default.Settings,
                    ikonBg = GarisKartu.copy(alpha = 0.6f),
                    ikonTint = TeksUtamaGelap,
                    judul = "Pengaturan",
                    subjudul = "Kunci PIN & manajemen akun lokal",
                    onClick = onKePengaturan
                )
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
        containerColor = BgLayarPrototipe,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onTambahPasien,
                shape = RoundedCornerShape(18.dp),
                containerColor = TealMedisPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Pasien")
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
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
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daftar Pasien (${tersaring.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
                Surface(
                    color = Color.White,
                    border = BorderStroke(1.dp, GarisKartu),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable {
                        urutan = when (urutan) {
                            "Terbaru" -> "Prioritas Peringatan"
                            "Prioritas Peringatan" -> "Nama A-Z"
                            else -> "Terbaru"
                        }
                    }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(15.dp), tint = TealMedisPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text(urutan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = TeksUtamaGelap)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = cari,
                onValueChange = { cari = it },
                placeholder = { Text("Cari Nama, ID-000001, atau No. RM") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TeksSekunder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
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
                        label = { Text(tipe, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealMedisPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (tersaring.isEmpty()) {
                Surface(
                    color = Color.White,
                    border = BorderStroke(1.dp, GarisKartu),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.PersonAddAlt1, contentDescription = null, tint = TealMedisPrimary, modifier = Modifier.size(36.dp))
                        Text("Belum ada data pasien yang sesuai.", fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
                        Text("Tekan tombol + di pojok kanan bawah untuk menambahkan pasien.", style = MaterialTheme.typography.bodySmall, color = TeksSekunder, textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(tersaring) { kartu ->
                        val p = kartu.pasien
                        val topAlert = kartu.peringatan.firstOrNull()
                        val badgeColor = when (topAlert?.tingkatPrioritas) {
                            TingkatPrioritas.KRITIS -> MerahKritis
                            TingkatPrioritas.PERHATIAN -> AmberPerhatian
                            TingkatPrioritas.INFORMASI -> BiruInformasi
                            null -> TeksSukses
                        }
                        val badgeLabel = when (topAlert?.tingkatPrioritas) {
                            TingkatPrioritas.KRITIS -> "${kartu.peringatan.size} Kritis"
                            TingkatPrioritas.PERHATIAN -> "${kartu.peringatan.size} Perhatian"
                            TingkatPrioritas.INFORMASI -> "${kartu.peringatan.size} Info"
                            null -> if (kartu.jumlahKunjungan == 0) "Belum Ada Kunjungan" else "Sesuai Target"
                        }

                        Surface(
                            color = Color.White,
                            border = BorderStroke(1.dp, GarisKartu),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onPilihPasien(p.id) }
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.nama, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = TeksUtamaGelap)
                                        Text(
                                            "${p.idPasienOtomatis}${p.nomorRmFaskes?.let { " • RM $it" } ?: ""} • ${p.jenisKelamin}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TeksSekunder
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    BadgePrioritasKlinis(teks = badgeLabel, warna = badgeColor)
                                }
                                HorizontalDivider(color = GarisKartu.copy(alpha = 0.6f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = TealMedisContainer, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            p.tipeDiabetes,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealMedisPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text("${kartu.jumlahKunjungan} kunjungan →", style = MaterialTheme.typography.labelSmall, color = TeksSekunder)
                                }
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        topBar = {
            TopBarPrototipe(
                judul = if (idPasienEdit == null) "Tambah Pasien Baru" else "Ubah Profil Pasien",
                teksKiri = "← Batal",
                onKiri = onKembali
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = noRm,
                onValueChange = { noRm = it },
                label = { Text("No. RM Faskes (Opsional)") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Nama Lengkap Pasien *") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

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
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = TeksUtamaGelap),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = TealMedisPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tanggal Lahir: ${fmtTanggal.format(Date(tanggalLahirMillis))}")
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Jenis Kelamin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = TeksSekunder)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Laki-laki", "Perempuan").forEach { jk ->
                        FilterChip(
                            selected = kelamin == jk,
                            onClick = { kelamin = jk },
                            label = { Text(jk) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealMedisPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White
                            )
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = expandTipe, onExpandedChange = { expandTipe = !expandTipe }) {
                OutlinedTextField(
                    value = tipeDm,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori / Tipe Diabetes") },
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandTipe) },
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expandTipe, onDismissRequest = { expandTipe = false }) {
                    TipeDiabetes.entries.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.label) },
                            onClick = { tipeDm = item.label; expandTipe = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = expandAlergi, onExpandedChange = { expandAlergi = !expandAlergi }) {
                OutlinedTextField(
                    value = alergiTerpilih,
                    onValueChange = { alergiTerpilih = it },
                    label = { Text("Daftar Alergi Obat (Pilih atau ketik)") },
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandAlergi) },
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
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

            Spacer(Modifier.height(6.dp))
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
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Simpan Data Pasien", fontWeight = FontWeight.Bold)
            }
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onKembali) { Text("← Pasien", color = TeksSekunder) }
                    Text(
                        pasien?.nama ?: "Ringkasan",
                        fontWeight = FontWeight.Bold,
                        color = TeksUtamaGelap,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onUbahPasien) { Text("Ubah", color = TeksUtamaGelap) }
                        Button(
                            onClick = {
                                val namaFile = "Ringkasan_${pasien?.idPasienOtomatis ?: "Pasien"}.pdf"
                                pdfLauncher.launch(namaFile)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("PDF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(color = Color.White, border = BorderStroke(1.dp, GarisKartu), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${pasien?.idPasienOtomatis ?: ""} • No. RM: ${pasien?.nomorRmFaskes ?: "-"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TeksUtamaGelap
                            )
                            Surface(color = TealMedisContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    pasien?.tipeDiabetes ?: "-",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealMedisPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (!pasien?.daftarAlergiObat.isNullOrBlank()) {
                            Text(
                                "Alergi Obat: ${pasien?.daftarAlergiObat}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MerahKritis,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Kartu Target Glikemik
            item {
                Surface(
                    color = TealMedisContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, TealMedisPrimary.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Target Glikemik Berlaku", fontWeight = FontWeight.Bold, color = TealMedisPrimary)
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { tampilModalTarget = true }
                            ) {
                                Text(
                                    if (targetInd?.aktif == true) "Ubah" else "Atur",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TeksUtamaGelap,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (targetInd?.aktif == true) {
                            val rentang = if (targetInd.batasBawah != null) "${targetInd.batasBawah} – ${targetInd.batasAtas}" else "< ${targetInd.batasAtas}"
                            Text("Target Individual: ${targetInd.parameter} ${targetInd.jenisWaktu ?: ""} ($rentang)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = TeksUtamaGelap)
                            Text("Alasan: ${targetInd.alasanKlinis}", style = MaterialTheme.typography.labelSmall, color = TeksSekunder)
                        } else {
                            Text("Menggunakan Target Standar Pedoman Nasional (${pasien?.tipeDiabetes ?: "-"}).", style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
                        }
                    }
                }
            }

            // Peringatan CDSS Aktif
            item {
                Text("Evaluasi & Peringatan Klinis (${uiState.peringatanAktif.size})", fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
            }
            if (uiState.peringatanAktif.isEmpty()) {
                item {
                    Surface(
                        color = PermukaanSukses,
                        border = BorderStroke(1.dp, TeksSukses.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "✓ Seluruh parameter sesuai target. Tidak ada peringatan klinis aktif.",
                            color = TeksSukses,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(14.dp)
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
                    Surface(
                        border = BorderStroke(1.dp, warna.copy(alpha = 0.35f)),
                        color = warna.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(peringatan.namaPeringatan, color = TeksUtamaGelap, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                BadgePrioritasKlinis(teks = peringatan.tingkatPrioritas.name, warna = warna)
                            }
                            Text(peringatan.ringkasan, style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
                            AnimatedVisibility(visible = expanded) {
                                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(peringatan.detailKlinis, style = MaterialTheme.typography.bodySmall, color = TeksUtamaGelap)
                                    Text("Sumber: ${peringatan.sumberPedoman}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = TeksSekunder)
                                }
                            }
                        }
                    }
                }
            }

            // Grafik Tren Glukosa Kapiler & HbA1c
            item {
                Surface(color = Color.White, border = BorderStroke(1.dp, GarisKartu), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Grafik Tren Klinis", fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
                            SegmentedRoleSwitch(
                                selectedIndex = tabGrafik,
                                labels = listOf("Glukosa", "HbA1c"),
                                onSelect = { tabGrafik = it },
                                modifier = Modifier.width(170.dp)
                            )
                        }
                        val titikData = if (tabGrafik == 0) {
                            uiState.riwayatKunjungan.map { fmtTanggal.format(Date(it.tanggal)) to it.glukosaKapiler.toFloat() }
                        } else {
                            uiState.riwayatKunjungan.mapNotNull { k ->
                                k.hba1c?.let { fmtTanggal.format(Date(k.tanggal)) to it.toFloat() }
                            }
                        }
                        if (titikData.isEmpty()) {
                            Text("Belum ada data numerik untuk grafik ini.", style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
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
                Button(
                    onClick = onTambahKunjungan,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah Kunjungan Baru", fontWeight = FontWeight.Bold)
                }
            }

            // Riwayat Kunjungan Kronologis
            item {
                Text("Riwayat Kunjungan (${uiState.riwayatKunjungan.size})", fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
            }
            items(uiState.riwayatKunjungan.reversed()) { k ->
                Surface(color = Color.White, border = BorderStroke(1.dp, GarisKartu), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${fmtTanggal.format(Date(k.tanggal))} • ${k.jenisWaktu}", fontWeight = FontWeight.Bold, color = TeksUtamaGelap, style = MaterialTheme.typography.bodyMedium)
                            Text("${k.glukosaKapiler.toInt()} mg/dL", fontWeight = FontWeight.Bold, color = TealMedisPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                        val meta = buildList {
                            k.hba1c?.let { add("HbA1c: $it%") }
                            k.egfr?.let { add("eGFR: ${it.toInt()}") }
                            add("Obat: ${k.statusKelengkapanObat}")
                        }.joinToString(" • ")
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
                        if (k.daftarObatSaatIni.isNotBlank()) {
                            Text("Terapi: ${k.daftarObatSaatIni}", style = MaterialTheme.typography.bodySmall, color = TeksUtamaGelap)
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
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Target Individual Pasien", fontWeight = FontWeight.Bold, color = TeksUtamaGelap) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("HbA1c", "Glukosa").forEach { param ->
                            FilterChip(
                                selected = parameter == param,
                                onClick = { parameter = param },
                                label = { Text(param) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealMedisPrimary, selectedLabelColor = Color.White)
                            )
                        }
                    }
                    if (parameter == "Glukosa") {
                        OutlinedTextField(value = jenisWaktu, onValueChange = { jenisWaktu = it }, label = { Text("Jenis Waktu") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = batasBawah, onValueChange = { batasBawah = it }, label = { Text("Batas Bawah (mg/dL)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(
                        value = batasAtas,
                        onValueChange = { batasAtas = it },
                        label = { Text(if (parameter == "HbA1c") "Batas Atas HbA1c (%)" else "Batas Atas Glukosa (mg/dL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = alasan, onValueChange = { alasan = it }, label = { Text("Alasan Klinis Dokter (Wajib)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = batasAtas.toDoubleOrNull() != null && alasan.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary),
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
                ) { Text("Simpan Target") }
            },
            dismissButton = {
                Row {
                    if (targetInd?.aktif == true) {
                        TextButton(onClick = { viewModel.simpanTargetIndividual(pasienId, null, glinidAktif); tampilModalTarget = false }) {
                            Text("Reset", color = MerahKritis)
                        }
                    }
                    TextButton(onClick = { tampilModalTarget = false }) { Text("Batal", color = TeksSekunder) }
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(BgLayarPrototipe)
                .padding(12.dp)
        ) {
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
                drawCircle(color = Color.White, radius = 9f, center = Offset(x, y))
                drawCircle(color = warnaGaris, radius = 6f, center = Offset(x, y))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            titik.forEach { (tgl, nilai) ->
                Surface(color = BgLayarPrototipe, shape = RoundedCornerShape(8.dp)) {
                    Text("$tgl: $nilai $satuan", style = MaterialTheme.typography.labelSmall, color = TeksSekunder, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        topBar = { TopBarPrototipe(judul = "Input Kunjungan", teksKiri = "← Batal", onKiri = onKembali) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Pasien: ${pasien?.nama ?: "-"} • ${pasien?.tipeDiabetes ?: "-"}", style = MaterialTheme.typography.bodySmall, color = TeksSekunder)

            OutlinedTextField(
                value = glukosa,
                onValueChange = { glukosa = it },
                label = { Text("Glukosa Kapiler (mg/dL) *") },
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(expanded = expandWaktu, onExpandedChange = { expandWaktu = !expandWaktu }) {
                OutlinedTextField(
                    value = jenisWaktu,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Waktu Pengukuran Glukosa") },
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandWaktu) },
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expandWaktu, onDismissRequest = { expandWaktu = false }) {
                    JenisWaktuGlukosa.entries.forEach { w ->
                        DropdownMenuItem(text = { Text(w.label) }, onClick = { jenisWaktu = w.label; expandWaktu = false })
                    }
                }
            }

            Surface(
                color = if (statusWaktu.dinilai) TealMedisContainer else GarisKartu.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    statusWaktu.keteranganTarget,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (statusWaktu.dinilai) TealMedisPrimary else TeksSekunder,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = hba1c,
                    onValueChange = { hba1c = it },
                    label = { Text("HbA1c (%)") },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = egfr,
                    onValueChange = { egfr = it },
                    label = { Text("eGFR") },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.weight(1f)
                )
            }

            ExposedDropdownMenuBox(expanded = expandObat, onExpandedChange = { expandObat = !expandObat }) {
                OutlinedTextField(
                    value = obatTerpilih,
                    onValueChange = { obatTerpilih = it },
                    label = { Text("Terapi Obat Diabetes Saat Ini") },
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandObat) },
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expandObat, onDismissRequest = { expandObat = false }) {
                    daftarGolonganAktif.forEach { gol ->
                        Text(gol.namaGolongan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = TealMedisPrimary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        gol.daftarObat.forEach { obat ->
                            val daftarSekarang = obatTerpilih.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            val sudahAda = daftarSekarang.any { it.equals(obat, ignoreCase = true) }
                            DropdownMenuItem(
                                text = { Text(if (sudahAda) "✓ $obat" else obat) },
                                onClick = {
                                    val diperbarui = if (sudahAda) daftarSekarang.filterNot { it.equals(obat, ignoreCase = true) } else daftarSekarang + obat
                                    obatTerpilih = diperbarui.joinToString(", ")
                                }
                            )
                        }
                    }
                }
            }

            Surface(color = Color.White, border = BorderStroke(1.dp, GarisKartu), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                    Checkbox(checked = obatLengkap, onCheckedChange = { obatLengkap = it }, colors = CheckboxDefaults.colors(checkedColor = TealMedisPrimary))
                    Text("Daftar obat pasien sudah terkonfirmasi lengkap", style = MaterialTheme.typography.bodySmall, color = TeksUtamaGelap)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Kondisi Katabolik", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = TeksSekunder)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    KondisiKatabolik.entries.forEach { kond ->
                        FilterChip(
                            selected = katabolik == kond.name,
                            onClick = { katabolik = kond.name },
                            label = { Text(kond.name.replace("_", " "), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealMedisPrimary, selectedLabelColor = Color.White, containerColor = Color.White)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = catatan,
                onValueChange = { catatan = it },
                label = { Text("Catatan Klinis Dokter (Opsional)") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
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
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Simpan & Evaluasi Kunjungan", fontWeight = FontWeight.Bold)
            }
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        topBar = {
            TopBarPrototipe(
                judul = if (isPakar) "Kelola Aturan Klinis" else "Pedoman & Aturan Aktif",
                teksKiri = "← Beranda",
                onKiri = onKembali,
                badgeKanan = uiState.versiAturan
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            SegmentedRoleSwitch(
                selectedIndex = tabIndex,
                labels = listOf("Target", "R1–R11", "Obat"),
                onSelect = { tabIndex = it }
            )
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tabIndex == 0) {
                    items(uiState.daftarTarget) { t ->
                        Surface(
                            color = Color.White,
                            border = BorderStroke(1.dp, GarisKartu),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable(enabled = isPakar) { editTarget = t }
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${t.tipeDiabetes} • ${t.parameter}", fontWeight = FontWeight.Bold, color = TeksUtamaGelap, modifier = Modifier.weight(1f))
                                    if (isPakar) Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = TealMedisPrimary)
                                }
                                val rentang = if (t.batasBawah != null) "${t.batasBawah} – ${t.batasAtas}" else "< ${t.batasAtas}"
                                Text("${t.jenisWaktuAcuan}: $rentang", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = TealMedisPrimary)
                                Text(t.sumberPedoman, style = MaterialTheme.typography.labelSmall, color = TeksSekunder)
                            }
                        }
                    }
                } else if (tabIndex == 1) {
                    items(uiState.daftarPeringatan) { r ->
                        Surface(
                            color = Color.White,
                            border = BorderStroke(1.dp, GarisKartu),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable(enabled = isPakar) { editPeringatan = r }
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("[${r.kode}] ${r.namaPeringatan}", fontWeight = FontWeight.Bold, color = TeksUtamaGelap, modifier = Modifier.weight(1f))
                                    BadgePrioritasKlinis(
                                        teks = if (r.statusAktif) "AKTIF" else "NONAKTIF",
                                        warna = if (r.statusAktif) TeksSukses else TeksSekunder
                                    )
                                }
                                Text("Prioritas: ${r.tingkatPrioritas} • Ambang: ${r.parameterAmbang}", style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
                                Text("Sumber: ${r.sumberPedoman}", style = MaterialTheme.typography.labelSmall, color = TeksSekunder)
                            }
                        }
                    }
                } else {
                    items(MasterObatDiabetes.sembilanGolongan) { gol ->
                        Surface(color = Color.White, border = BorderStroke(1.dp, GarisKartu), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(gol.namaGolongan, fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
                                    Text(gol.daftarObat.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
                                }
                                Spacer(Modifier.width(8.dp))
                                if (gol.id == "glinid" && isPakar) {
                                    Switch(
                                        checked = uiState.glinidAktif,
                                        onCheckedChange = { viewModel.ubahStatusAktivasiGlinid(it) },
                                        colors = SwitchDefaults.colors(checkedTrackColor = TealMedisPrimary)
                                    )
                                } else {
                                    val aktif = gol.aktifBawaan || (gol.id == "glinid" && uiState.glinidAktif)
                                    BadgePrioritasKlinis(
                                        teks = if (aktif) "Aktif" else "Nonaktif",
                                        warna = if (aktif) TealMedisPrimary else TeksSekunder
                                    )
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
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.terbitkanPembaruanAturan(catatanRilis) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Terbitkan Pembaruan Aturan ke Cloud", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    editTarget?.let { target ->
        var bawahStr by remember { mutableStateOf(target.batasBawah?.toString() ?: "") }
        var atasStr by remember { mutableStateOf(target.batasAtas.toString()) }
        var sumberStr by remember { mutableStateOf(target.sumberPedoman) }

        AlertDialog(
            onDismissRequest = { editTarget = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Ubah Target: ${target.tipeDiabetes}", fontWeight = FontWeight.Bold) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary),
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

    editPeringatan?.let { rule ->
        var ambangStr by remember { mutableStateOf(rule.parameterAmbang) }
        var sumberStr by remember { mutableStateOf(rule.sumberPedoman) }
        var aktif by remember { mutableStateOf(rule.statusAktif) }

        AlertDialog(
            onDismissRequest = { editPeringatan = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Ubah Aturan [${rule.kode}]", fontWeight = FontWeight.Bold) },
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
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary),
                    onClick = {
                        viewModel.ubahAturanPeringatan(rule.copy(parameterAmbang = ambangStr, sumberPedoman = sumberStr, statusAktif = aktif))
                        editPeringatan = null
                    }
                ) { Text("Simpan Draf") }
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

    Scaffold(
        containerColor = BgLayarPrototipe,
        topBar = { TopBarPrototipe(judul = "Pengaturan", teksKiri = "← Beranda", onKiri = onKeBeranda) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = Color.White, border = BorderStroke(1.dp, GarisKartu), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(authState.akunAktif?.namaLengkap ?: "-", fontWeight = FontWeight.Bold, color = TeksUtamaGelap)
                        Text(
                            "Peran: ${authState.akunAktif?.role ?: "-"} • STR: ${authState.akunAktif?.identitasLogin ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TeksSekunder
                        )
                    }
                    BadgePrioritasKlinis(teks = uiState.versiAturanLokal, warna = TeksSukses)
                }
            }

            Surface(color = Color.White, border = BorderStroke(1.dp, GarisKartu), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cadangan Data Lokal (SAF)", fontWeight = FontWeight.Bold, color = TeksUtamaGelap, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Simpan atau pulihkan berkas cadangan akun lokal dan data pasien langsung di penyimpanan perangkat Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TeksSekunder
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { backupLauncher.launch("GlucoMed_Backup_${System.currentTimeMillis()}.json") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cadangkan", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pulihkan", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            KartuMenuBeranda(
                ikon = Icons.Default.Lock,
                ikonBg = TealMedisContainer,
                ikonTint = TealMedisPrimary,
                judul = "Kunci Layar (PIN 6 Digit)",
                subjudul = "Kunci sesi aktif di perangkat ini",
                onClick = onKunciPin
            )

            OutlinedButton(
                onClick = { tampilKonfirmasiReset = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MerahKritis.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MerahKritis, containerColor = MerahKritis.copy(alpha = 0.04f)),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Atur Ulang Aplikasi (Hapus Semua Data Lokal)", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = { authVm.logout() },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Logout", fontWeight = FontWeight.Bold)
            }
        }
    }

    DialogCadanganDanPembaruan(pengaturanVm = pengaturanVm, akunAktif = authState.akunAktif)

    if (tampilKonfirmasiReset) {
        AlertDialog(
            onDismissRequest = { tampilKonfirmasiReset = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Hapus Seluruh Data Lokal?", color = MerahKritis, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Tindakan ini akan menghapus permanen seluruh akun, data pasien, dan riwayat kunjungan di perangkat ini. Pastikan Anda sudah mencadangkan data (.json) jika diperlukan.",
                    color = TeksSekunder
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MerahKritis),
                    onClick = { tampilKonfirmasiReset = false; authVm.aturUlangAplikasi() }
                ) { Text("Ya, Hapus Semua") }
            },
            dismissButton = { TextButton(onClick = { tampilKonfirmasiReset = false }) { Text("Batal", color = TeksSekunder) } }
        )
    }
}

// =========================================================================
// KOMPONEN BANTU LAYOUT PROTOTIPE
// =========================================================================
@Composable
private fun TopBarPrototipe(
    judul: String,
    teksKiri: String,
    onKiri: () -> Unit,
    badgeKanan: String? = null
) {
    Surface(color = Color.White, shadowElevation = 1.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onKiri) {
                Text(teksKiri, color = TeksSekunder, style = MaterialTheme.typography.labelLarge)
            }
            Text(judul, fontWeight = FontWeight.Bold, color = TeksUtamaGelap, style = MaterialTheme.typography.titleMedium)
            if (badgeKanan != null) {
                Surface(color = TealMedisContainer, shape = RoundedCornerShape(999.dp), modifier = Modifier.padding(end = 8.dp)) {
                    Text(badgeKanan, color = TealMedisPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            } else {
                Spacer(Modifier.width(64.dp))
            }
        }
    }
}

@Composable
private fun SegmentedRoleSwitch(
    selectedIndex: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GarisKartu.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, GarisKartu),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            labels.forEachIndexed { idx, label ->
                val aktif = selectedIndex == idx
                Surface(
                    color = if (aktif) Color.White else Color.Transparent,
                    shadowElevation = if (aktif) 2.dp else 0.dp,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).clickable { onSelect(idx) }
                ) {
                    Text(
                        text = label,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (aktif) TealMedisPrimary else TeksSekunder,
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderBerandaMelengkung(
    sapaan: String,
    judul: String,
    warnaLatar: Color,
    aksiKanan: @Composable () -> Unit,
    kontenBawah: @Composable () -> Unit
) {
    Surface(
        color = warnaLatar,
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(sapaan, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                    Text(judul, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                aksiKanan()
            }
            kontenBawah()
        }
    }
}

@Composable
private fun KartuMetrikHeader(label: String, nilai: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
            Text(nilai, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun KartuMenuBeranda(
    ikon: ImageVector,
    ikonBg: Color,
    ikonTint: Color,
    judul: String,
    subjudul: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, GarisKartu),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = ikonBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(ikon, contentDescription = null, tint = ikonTint, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(judul, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge, color = TeksUtamaGelap)
                Text(subjudul, style = MaterialTheme.typography.bodySmall, color = TeksSekunder)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TeksSekunder)
        }
    }
}

@Composable
private fun KartuPrivasiLokal() {
    Surface(
        color = GarisKartu.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, GarisKartu),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = TeksSukses, modifier = Modifier.size(18.dp))
            Text(
                "Privasi Rekam Medis Terjaga: Seluruh identitas dan catatan pasien tersimpan lokal di perangkat Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = TeksSekunder
            )
        }
    }
}

@Composable
private fun BadgePrioritasKlinis(teks: String, warna: Color) {
    Surface(
        color = warna.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, warna.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            teks,
            color = warna,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}