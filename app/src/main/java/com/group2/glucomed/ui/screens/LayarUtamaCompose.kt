package com.group2.glucomed.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group2.glucomed.R
import com.group2.glucomed.data.local.entity.Akun
import com.group2.glucomed.ui.components.*
import com.group2.glucomed.ui.theme.*
import com.group2.glucomed.ui.viewmodel.*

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
    val err by viewModel.pesanError.collectAsState()
    LaunchedEffect(err) {
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err!!)
            viewModel.bersihkanError()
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
        Dialog(
            onDismissRequest = { pengaturanVm.tundaPembaruanAturan() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Teal50,
                            border = BorderStroke(1.dp, Teal200),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "PEMBARUAN PEDOMAN TERSEDIA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = Teal800,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = paket.versi,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealMedisPrimary,
                            maxLines = 1,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Pembaruan Aturan Klinis dari Pakar",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            lineHeight = 22.sp
                        )
                        Text(
                            text = paket.catatanPerubahan,
                            fontSize = 13.sp,
                            color = Slate600,
                            lineHeight = 19.sp
                        )
                    }

                    Surface(
                        color = Slate50,
                        border = BorderStroke(1.dp, Slate200),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Sumber Acuan:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate800
                            )
                            Text(
                                text = paket.sumberPedoman,
                                fontSize = 12.sp,
                                color = Slate600,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Nanti",
                            onClick = { pengaturanVm.tundaPembaruanAturan() },
                            height = 44.dp,
                            fontSize = 13.sp,
                            textColor = Slate700,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "Terapkan Sekarang",
                            onClick = { pengaturanVm.terapkanPembaruanAturan() },
                            height = 44.dp,
                            fontSize = 13.sp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    state.dialogPenolakanPeran?.let { alasan ->
        Dialog(
            onDismissRequest = { pengaturanVm.tutupDialogCadangan() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Merah50,
                            border = BorderStroke(1.dp, Merah200),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "AKSES DITOLAK",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Merah700,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Isolasi Peran",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate400
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Jenis Akun Cadangan Tidak Sesuai",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = alasan,
                            fontSize = 12.sp,
                            color = Slate600,
                            lineHeight = 18.sp
                        )
                    }

                    PrimaryButton(
                        text = "Mengerti",
                        onClick = { pengaturanVm.tutupDialogCadangan() },
                        height = 42.dp,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    state.dialogKonfirmasiAlihStr?.let { info ->
        Dialog(
            onDismissRequest = { pengaturanVm.tutupDialogCadangan() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Amber50,
                            border = BorderStroke(1.dp, Amber200),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "PERBEDAAN IDENTITAS STR",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Amber800,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "${info.jumlahPasien} Pasien",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate500
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Alihkan Kepemilikan Data Pasien?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = "Berkas cadangan ini dicadangkan oleh akun ${info.namaPemilikAsal} (STR: ${info.strPemilikAsal}), berbeda dengan akun aktif saat ini (${akunAktif?.namaLengkap ?: "-"} • STR: ${akunAktif?.identitasLogin ?: "-"}).",
                            fontSize = 12.sp,
                            color = Slate600,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = if (info.jumlahPasien > 0) {
                                "Apakah Anda ingin mengalihkan kepemilikan ${info.jumlahPasien} data pasien tersebut ke akun Anda?"
                            } else {
                                "Berkas cadangan ini tidak memiliki data pasien. Tetap lanjutkan sinkronisasi pengaturan ke akun Anda?"
                            },
                            fontSize = 12.sp,
                            color = Slate600,
                            lineHeight = 18.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Batal",
                            onClick = { pengaturanVm.tutupDialogCadangan() },
                            height = 42.dp,
                            fontSize = 12.sp,
                            textColor = Slate700,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = if (info.jumlahPasien > 0) "Ya, Alihkan Data" else "Ya, Lanjutkan",
                            onClick = { pengaturanVm.konfirmasiAlihKepemilikanStr(akunAktif) },
                            height = 42.dp,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}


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

    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)
    KolektorEventUi(pengaturanVm, snackbarHostState, onNavigasi)

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { pengaturanVm.prosesFilePemulihan(it, akunAktif = null) }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { GlucoMedSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Teal50.copy(alpha = 0.75f), Color.White, Color.White)
                    )
                )
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = TealMedisPrimary,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.teal_medical_notebook_icon),
                            contentDescription = "Logo GlucoMed",
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "GlucoMed",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900,
                    letterSpacing = (-0.5).sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pendukung Keputusan Klinis Diabetes",
                    fontSize = 12.sp,
                    color = Slate500
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Emerald50,
                    border = BorderStroke(1.dp, Emerald200),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Emerald600)
                        )
                        Text(
                            text = "Kendali Utuh, Pasien Terjaga",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Emerald800
                        )
                    }
                }
            }


            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LabeledTextField(
                    label = "Nomor STR / Kode Aktivasi",
                    value = identitas,
                    onValueChange = { identitas = it },
                    placeholder = "Masukkan No. STR Dokter atau Kode Pakar",
                    fontSize = 14.sp
                )

                LabeledPasswordField(
                    label = "Kata Sandi",
                    value = kataSandi,
                    onValueChange = { kataSandi = it },
                    visible = sandiTerlihat,
                    onToggleVisible = { sandiTerlihat = !sandiTerlihat },
                    placeholder = "Masukkan kata sandi"
                )

                PrimaryButton(
                    text = "Masuk",
                    onClick = { viewModel.loginTerpadu(identitas, kataSandi) }
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Lupa Kata Sandi?",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Teal700,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onKeLupaSandi)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }


            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(color = Slate200)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Belum memiliki akun? ",
                        fontSize = 12.sp,
                        color = Slate500
                    )
                    Text(
                        text = "Daftar Sekarang",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealMedisPrimary,
                        modifier = Modifier.clickable(onClick = onKeRegistrasi)
                    )
                }
                Surface(
                    color = TealMedisContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable {
                        restoreLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Upload,
                            contentDescription = null,
                            tint = TealMedisPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Pulihkan Cadangan Data",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealMedisPrimary
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun LayarRegistrasi(
    viewModel: AutentikasiViewModel,
    onKembali: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val isDokter = tabIndex == 0
    var nama by rememberSaveable { mutableStateOf("") }
    var gelar by rememberSaveable { mutableStateOf("") }
    var identitas by rememberSaveable { mutableStateOf("") }
    var sandi by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }
    var setujuDisclaimer by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = "Registrasi Akun",
                teksKiri = "← Kembali",
                onKiri = onKembali
            )
        },
        snackbarHost = { GlucoMedSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SegmentedSwitch(
                selectedIndex = tabIndex,
                labels = listOf("Dokter", "Pakar"),
                onSelect = { tabIndex = it }
            )

            if (isDokter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledTextField(
                        label = "Nama Lengkap",
                        value = nama,
                        onValueChange = { nama = it },
                        placeholder = "Nama lengkap dokter",
                        fontSize = 12.sp,
                        modifier = Modifier.weight(2f)
                    )
                    LabeledTextField(
                        label = "Gelar",
                        value = gelar,
                        onValueChange = { gelar = it },
                        placeholder = "Sp.PD",
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                LabeledTextField(
                    label = "Nama Lengkap Pakar",
                    value = nama,
                    onValueChange = { nama = it },
                    placeholder = "Nama lengkap & gelar pakar",
                    fontSize = 14.sp
                )
            }

            LabeledTextField(
                label = if (isDokter) "Nomor STR (Wajib)" else "Kode Aktivasi Tim (Unik)",
                value = identitas,
                onValueChange = { identitas = it },
                placeholder = if (isDokter) "Masukkan nomor STR aktif" else "PAKAR-2026",
                fontSize = 14.sp,
                helperText = if (isDokter) {
                    "Nomor STR digunakan sebagai identitas login lokal perangkat ini."
                } else {
                    "Kode aktivasi resmi tim (contoh: PAKAR-2026)"
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledTextField(
                    label = "Kata Sandi",
                    value = sandi,
                    onValueChange = { sandi = it },
                    placeholder = "Min. 6 karakter",
                    fontSize = 13.sp,
                    keyboardType = KeyboardType.Password,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
                LabeledTextField(
                    label = "PIN (6 Digit)",
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                    placeholder = "••••••",
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 3.sp,
                    keyboardType = KeyboardType.NumberPassword,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = Amber50.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Amber200),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Disclaimer Penggunaan Klinis",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Amber900
                    )
                    Text(
                        text = "GlucoMed berfungsi sebagai sistem pendukung keputusan klinis berbasis pedoman (PNPK & PERKENI), bukan pengganti penilaian klinis dokter maupun diagnosis otomatis.",
                        fontSize = 11.sp,
                        color = Amber800,
                        lineHeight = 16.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clickable { setujuDisclaimer = !setujuDisclaimer }
                            .padding(top = 2.dp)
                    ) {
                        Checkbox(
                            checked = setujuDisclaimer,
                            onCheckedChange = { setujuDisclaimer = it },
                            colors = CheckboxDefaults.colors(checkedColor = TealMedisPrimary),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Saya memahami dan menyetujui",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate800
                        )
                    }
                }
            }

            PrimaryButton(
                text = if (isDokter) "Daftar Akun Dokter" else "Daftar Akun Pakar",
                onClick = {
                    if (!setujuDisclaimer) {
                        viewModel.tampilkanPesan("Harap centang persetujuan Disclaimer terlebih dahulu.")
                    } else if (isDokter) {
                        viewModel.registrasiDokter(nama, gelar, identitas, sandi, pin)
                    } else {
                        viewModel.registrasiPakar(nama, identitas, sandi, pin)
                    }
                }
            )
        }
    }
}


@Composable
fun LayarBukaKunciPin(
    viewModel: AutentikasiViewModel,
    onKeLupaSandi: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    val authState by viewModel.uiState.collectAsState()
    val akun = authState.akunAktif
    val userName = akun?.let {
        if (!it.gelar.isNullOrBlank()) "${it.namaLengkap}, ${it.gelar}" else it.namaLengkap
    } ?: "Pengguna Lokal"

    var pin by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    Scaffold(
        containerColor = Slate50,
        snackbarHost = { GlucoMedSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Slate50, Color.White)))
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = Teal50,
                border = BorderStroke(1.dp, Teal200),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = TealMedisPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Sesi Terkunci",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Slate900
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = userName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealMedisPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Masukkan PIN keamanan 6 digit lokal untuk membuka kembali GlucoMed.",
                fontSize = 12.sp,
                color = Slate500,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 240.dp)
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 250.dp)
                    .padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LabeledTextField(
                    label = "",
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                    placeholder = "••••••",
                    fontSize = 20.sp,
                    isBoldValue = true,
                    isTabular = true,
                    textAlign = TextAlign.Center,
                    letterSpacing = 8.sp,
                    borderWidth = 2.dp,
                    borderColor = Slate300,
                    verticalPadding = 12.dp,
                    keyboardType = KeyboardType.NumberPassword,
                    visualTransformation = PasswordVisualTransformation()
                )

                PrimaryButton(
                    text = "Buka Kunci",
                    onClick = { viewModel.bukaKunciPin(pin) }
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Lupa Kata Sandi?",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Teal700,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onKeLupaSandi)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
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
    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = "Atur Ulang Kata Sandi",
                teksKiri = "← Login",
                onKiri = onKembali
            )
        },
        snackbarHost = { GlucoMedSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = Sky50,
                border = BorderStroke(1.dp, Sky200),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Verifikasi Offline: Masukkan Nomor STR / Kode Aktivasi beserta PIN 6 digit lokal Anda untuk mengatur kata sandi baru.",
                    fontSize = 12.sp,
                    color = Sky900,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            LabeledTextField(
                label = "Nomor STR / Kode Aktivasi",
                value = identitas,
                onValueChange = { identitas = it },
                placeholder = "Masukkan identitas akun lokal",
                fontSize = 14.sp
            )

            LabeledTextField(
                label = "PIN Keamanan (6 Digit)",
                value = pin,
                onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                placeholder = "••••••",
                fontSize = 14.sp,
                letterSpacing = 3.sp,
                keyboardType = KeyboardType.NumberPassword,
                visualTransformation = PasswordVisualTransformation()
            )

            LabeledTextField(
                label = "Kata Sandi Baru",
                value = sandiBaru,
                onValueChange = { sandiBaru = it },
                placeholder = "Minimal 6 karakter",
                fontSize = 14.sp,
                keyboardType = KeyboardType.Password,
                visualTransformation = PasswordVisualTransformation()
            )

            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = "Simpan Kata Sandi Baru",
                onClick = { viewModel.aturUlangKataSandi(identitas, pin, sandiBaru) }
            )
        }
    }
}

@Composable
fun LayarBerandaDokter(
    dokter: Akun?,
    pasienVm: PasienViewModel,
    pengaturanVm: PengaturanViewModel,
    onKeDaftarPasien: () -> Unit,
    onKeLihatAturan: () -> Unit,
    onKePengaturan: () -> Unit,
    onKunciPin: () -> Unit
) {
    val pengaturanState by pengaturanVm.uiState.collectAsState()
    val pasienState by pasienVm.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    KolektorEventUi(pengaturanVm, snackbarHostState) {}

    LaunchedEffect(dokter?.id, pengaturanState.glinidAktif) {
        pengaturanVm.periksaPembaruanAturan()
        dokter?.id?.let { id ->
            pasienVm.muatDaftarPasienDokter(id, pengaturanState.glinidAktif)
        }
    }

    val doctorDisplay = dokter?.let {
        if (!it.gelar.isNullOrBlank()) "${it.namaLengkap}, ${it.gelar}" else it.namaLengkap
    } ?: "Dokter"
    val hasPendingUpdate = pengaturanState.paketPembaruanTertunda != null

    Scaffold(
        containerColor = Slate50,
        snackbarHost = { GlucoMedSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            Surface(
                color = TealMedisPrimary,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Selamat Bertugas,",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Teal200
                            )
                            Text(
                                text = doctorDisplay,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeaderIconButton(
                                icon = Icons.Default.Lock,
                                contentDescription = "Kunci PIN",
                                onClick = onKunciPin
                            )
                            HeaderIconButton(
                                icon = Icons.Default.Settings,
                                contentDescription = "Pengaturan",
                                onClick = onKePengaturan
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))


                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeaderMetricCard(
                            label = "Total Pasien",
                            value = pasienState.totalPasien.toString(),
                            valueSize = 20.sp,
                            modifier = Modifier.weight(1f)
                        )
                        HeaderMetricCard(
                            label = "Peringatan",
                            value = pasienState.totalPeringatan.toString(),
                            valueSize = 20.sp,
                            modifier = Modifier.weight(1f)
                        )
                        HeaderMetricCard(
                            label = "Aturan Lokal",
                            value = pengaturanState.versiAturanLokal,
                            valueSize = 15.sp,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (hasPendingUpdate) {
                                        Modifier.clickable { pengaturanVm.bukaKembaliPembaruanTertunda() }
                                    } else Modifier
                                )
                        )
                    }
                }
            }


            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (pasienState.jumlahKritis > 0) {
                    Surface(
                        color = Merah50,
                        border = BorderStroke(1.dp, Merah200),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onKeDaftarPasien)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MerahKritis,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("!", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pasienState.jumlahKritis} Peringatan Kritis Memerlukan Tinjauan",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Merah900
                                )
                                Text(
                                    text = "Ketuk untuk melihat pasien dengan kontraindikasi obat/ginjal",
                                    fontSize = 11.sp,
                                    color = Merah700
                                )
                            }
                            Text("→", color = Merah700, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "MENU KLINIS DOKTER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = Slate500,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    DoctorMenuCard(
                        icon = Icons.Default.People,
                        iconBg = TealMedisContainer,
                        iconTint = TealMedisPrimary,
                        title = "Buka Daftar Pasien",
                        subtitle = "Kelola kunjungan, grafik tren & ekspor PDF",
                        onClick = onKeDaftarPasien
                    )

                    DoctorMenuCard(
                        icon = Icons.Default.Description,
                        iconBg = Sky50,
                        iconTint = Sky700,
                        title = "Lihat Pedoman & Aturan Aktif",
                        subtitle = "Target glikemik & rujukan PNPK / PERKENI",
                        onClick = onKeLihatAturan
                    )
                }

                Surface(
                    color = Slate100.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, Slate200),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = Emerald700,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(top = 1.dp)
                        )
                        Text(
                            text = "Privasi Rekam Medis Terjaga: Seluruh identitas dan catatan pasien tersimpan 100% lokal di perangkat Anda dan tidak pernah diunggah ke cloud.",
                            fontSize = 11.sp,
                            color = Slate600,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }

    DialogCadanganDanPembaruan(pengaturanVm = pengaturanVm, akunAktif = dokter)
}


@Composable
fun LayarBerandaPakar(
    pakar: Akun?,
    pakarVm: PakarViewModel,
    pengaturanVm: PengaturanViewModel,
    onKeKelolaAturan: () -> Unit,
    onKePengaturan: () -> Unit,
    onKunciPin: () -> Unit
) {
    val pakarState by pakarVm.uiState.collectAsState()
    val pengaturanState by pengaturanVm.uiState.collectAsState()

    LaunchedEffect(Unit) {
        pengaturanVm.muatStatusLokal()
        pakarVm.muatAturanKlinis()
    }

    Scaffold(containerColor = Slate50) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            Surface(
                color = Slate900,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode Kurator Klinis",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Teal300
                            )
                            Text(
                                text = pakar?.namaLengkap ?: "Pakar Klinis",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeaderIconButton(
                                icon = Icons.Default.Lock,
                                contentDescription = "Kunci PIN",
                                onClick = onKunciPin
                            )
                            HeaderIconButton(
                                icon = Icons.Default.Settings,
                                contentDescription = "Pengaturan",
                                onClick = onKePengaturan
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeaderMetricCard(
                            label = "Item Pedoman Aktif",
                            value = pakarState.jumlahItemPedomanAktif.toString(),
                            valueSize = 24.sp,
                            modifier = Modifier.weight(1f)
                        )
                        HeaderMetricCard(
                            label = "Versi Aturan Resmi",
                            value = pakarState.versiAturan.ifBlank { pengaturanState.versiAturanLokal },
                            valueColor = Teal300,
                            valueSize = 20.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = Color.White,
                        border = BorderStroke(1.dp, Slate200),
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Teal600)
                                )
                                Text(
                                    text = "Isolasi Hak Akses & Privasi Pasien",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900
                                )
                            }
                            Text(
                                text = "Akun Pakar hanya memiliki wewenang untuk meninjau, memperbarui, dan menerbitkan parameter pedoman klinis (target glikemik & ambang peringatan) tanpa akses ke daftar maupun data rekam medis pasien.",
                                fontSize = 12.sp,
                                color = Slate600,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Surface(
                        color = Teal50.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, Teal200),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Distribusi Otomatis ke Dokter",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Teal900
                            )
                            Text(
                                text = "Saat Anda menekan Terbitkan Pembaruan Aturan, aplikasi Dokter akan otomatis mendeteksi versi terbaru saat online dan meminta konfirmasi Dokter sebelum diterapkan.",
                                fontSize = 11.sp,
                                color = Teal800,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = "Kelola Aturan Klinis",
                    onClick = onKeKelolaAturan,
                    height = 50.dp
                )
            }
        }
    }
}


@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun HeaderMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.White,
    valueSize: androidx.compose.ui.unit.TextUnit = 20.sp
) {
    Surface(
        color = Color.White.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = Teal100,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = valueSize,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun DoctorMenuCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, Slate200),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Slate500
                )
            }
            Text(
                text = "›",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400
            )
        }
    }
}
