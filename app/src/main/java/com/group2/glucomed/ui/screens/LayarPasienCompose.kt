package com.group2.glucomed.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group2.glucomed.data.local.entity.Akun
import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.domain.cdss.MesinAturanKlinis
import com.group2.glucomed.domain.model.*
import com.group2.glucomed.ui.components.*
import com.group2.glucomed.ui.theme.*
import com.group2.glucomed.ui.viewmodel.PasienViewModel
import com.group2.glucomed.ui.viewmodel.RingkasanKartuPasien
import java.text.SimpleDateFormat
import java.util.*


@Composable
fun LayarDaftarPasien(
    kartuPasienList: List<RingkasanKartuPasien>,
    onPilihPasien: (Long) -> Unit,
    onTambahPasien: () -> Unit,
    onKePengaturan: () -> Unit,
    onKembali: () -> Unit
) {
    val mesinKlinis = remember { MesinAturanKlinis() }
    var cari by rememberSaveable { mutableStateOf("") }
    var filterTipe by rememberSaveable { mutableStateOf("Semua") }

    val filterOptions = listOf(
        "Semua",
        "DMT2 Dewasa",
        "DMT1 Anak/Remaja",
        "DMT2 Anak/Remaja",
        "DMT1 Dewasa",
        "Gestasional (DMG)"
    )

    val filtered = kartuPasienList.filter { item ->
        val p = item.pasien
        val q = cari.trim()
        val matchSearch = q.isEmpty() ||
                p.nama.contains(q, ignoreCase = true) ||
                p.idPasienOtomatis.contains(q, ignoreCase = true) ||
                (p.nomorRmFaskes?.contains(q, ignoreCase = true) == true)
        val matchType = filterTipe == "Semua" || p.tipeDiabetes.equals(filterTipe, ignoreCase = true)
        matchSearch && matchType
    }

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = "Daftar Pasien (${filtered.size})",
                teksKiri = "← Beranda",
                onKiri = onKembali,
                slotKanan = {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Pengaturan",
                        tint = Slate600,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onKePengaturan)
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onTambahPasien,
                shape = RoundedCornerShape(16.dp),
                containerColor = TealMedisPrimary,
                contentColor = Color.White,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Pasien Baru", modifier = Modifier.size(26.dp))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LabeledTextField(
                label = "",
                value = cari,
                onValueChange = { cari = it },
                placeholder = "Cari Nama, ID-000001, atau No. RM...",
                fontSize = 12.sp,
                verticalPadding = 10.dp,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )


            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filterOptions.forEach { opt ->
                    val active = filterTipe == opt
                    Surface(
                        color = if (active) TealMedisPrimary else Color.White,
                        border = BorderStroke(1.dp, if (active) TealMedisPrimary else Slate200),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { filterTipe = opt }
                    ) {
                        Text(
                            text = opt,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color.White else Slate600,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }


            if (kartuPasienList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .drawBehind {
                            drawRoundRect(
                                color = Slate300,
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                ),
                                cornerRadius = CornerRadius(16.dp.toPx())
                            )
                        }
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(TealMedisContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAddAlt1,
                                contentDescription = null,
                                tint = TealMedisPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Belum Ada Data Pasien",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Mulai tambahkan profil pasien baru untuk mencatat hasil glukometer, HbA1c, dan evaluasi pedoman klinis secara lokal.",
                                fontSize = 12.sp,
                                color = Slate500,
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp
                            )
                        }
                        Button(
                            onClick = onTambahPasien,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "+ Tambah Pasien Pertama",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                Surface(
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tidak ditemukan pasien yang sesuai dengan kata kunci pencarian.",
                        fontSize = 12.sp,
                        color = Slate500,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 72.dp)
                ) {
                    items(filtered, key = { it.pasien.id }) { kartu ->
                        val p = kartu.pasien
                        val alerts = kartu.peringatan
                        val age = remember(p.tanggalLahir) { mesinKlinis.hitungUsiaTahun(p.tanggalLahir) }
                        val genderShort = if (p.jenisKelamin.startsWith("L", ignoreCase = true)) "L" else "P"

                        val hasCritical = alerts.any { it.tingkatPrioritas == TingkatPrioritas.KRITIS }
                        val hasWarning = alerts.any { it.tingkatPrioritas == TingkatPrioritas.PERHATIAN }

                        val (badgeText, badgeBg, badgeFg, badgeBorder) = when {
                            kartu.jumlahKunjungan == 0 -> Quad("Belum Ada Kunjungan", Slate100, Slate600, Slate200)
                            hasCritical -> Quad("${alerts.size} Peringatan • Kritis", Merah50, Merah700, Merah200)
                            hasWarning -> Quad("${alerts.size} Perhatian", Amber50, Amber800, Amber200)
                            alerts.isNotEmpty() -> Quad("${alerts.size} Info Target", Sky50, Sky800, Sky200)
                            else -> Quad("Sesuai Target", Emerald50, Emerald700, Emerald200)
                        }

                        Surface(
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate200),
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPilihPasien(p.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.nama,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate900
                                        )
                                        Text(
                                            text = buildString {
                                                append(p.idPasienOtomatis)
                                                p.nomorRmFaskes?.takeIf { it.isNotBlank() }?.let { append(" • RM $it") }
                                                append(" • $age thn ($genderShort)")
                                            },
                                            fontSize = 11.sp,
                                            color = Slate500,
                                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        color = badgeBg,
                                        border = BorderStroke(1.dp, badgeBorder),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = Slate100)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Teal50,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = p.tipeDiabetes,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealMedisPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${kartu.jumlahKunjungan} kunjungan →",
                                        fontSize = 11.sp,
                                        color = Slate400
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)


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
    val mesinKlinis = remember { MesinAturanKlinis() }
    val uiState by viewModel.uiState.collectAsState()
    val isEdit = idPasienEdit != null

    var autoIdDisplay by rememberSaveable { mutableStateOf(uiState.idPasienBerikutnya) }
    var noRm by rememberSaveable { mutableStateOf("") }
    var nama by rememberSaveable { mutableStateOf("") }
    var tglLahirDipilih by rememberSaveable { mutableStateOf(false) }
    var tanggalLahirMillis by rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis() - (40L * 365 * 24 * 3600 * 1000))
    }
    var kelamin by rememberSaveable { mutableStateOf("Laki-laki") }
    var tipeDm by rememberSaveable { mutableStateOf(TipeDiabetes.DMT2_DEWASA.label) }
    var alergiList by rememberSaveable { mutableStateOf(listOf<String>()) }
    var existingPasien by remember { mutableStateOf<Pasien?>(null) }
    var showAlergiPicker by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    LaunchedEffect(idPasienEdit) {
        if (idPasienEdit != null) {
            viewModel.ambilPasienUntukEdit(idPasienEdit)?.let { p ->
                existingPasien = p
                autoIdDisplay = p.idPasienOtomatis
                noRm = p.nomorRmFaskes ?: ""
                nama = p.nama
                tanggalLahirMillis = p.tanggalLahir
                tglLahirDipilih = true
                kelamin = p.jenisKelamin
                tipeDm = p.tipeDiabetes
                alergiList = p.daftarAlergiObat
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
        } else {
            autoIdDisplay = viewModel.muatIdPasienBerikutnya()
        }
    }

    val fmtDisplay = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")) }
    val calcAge = if (tglLahirDipilih) mesinKlinis.hitungUsiaTahun(tanggalLahirMillis) else null
    val ageGroupLabel = when {
        calcAge == null -> "Pilih tanggal lahir"
        calcAge >= 18 -> "Kelompok Dewasa (≥ 18 thn)"
        else -> "Kelompok Anak/Remaja (< 18 thn)"
    }

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = if (isEdit) "Ubah Data Pasien" else "Tambah Pasien Baru",
                teksKiri = "← Batal",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledTextField(
                    label = "ID Pasien (Otomatis)",
                    value = autoIdDisplay,
                    onValueChange = {},
                    readOnly = true,
                    isTabular = true,
                    fontSize = 12.sp,
                    labelSize = 11.sp,
                    verticalPadding = 9.dp,
                    modifier = Modifier.weight(1f)
                )
                LabeledTextField(
                    label = "No. RM Faskes (Opsional)",
                    value = noRm,
                    onValueChange = { noRm = it },
                    placeholder = "Contoh: 01-23-45",
                    fontSize = 12.sp,
                    labelSize = 11.sp,
                    verticalPadding = 9.dp,
                    modifier = Modifier.weight(1f)
                )
            }


            LabeledTextField(
                label = "Nama Lengkap Pasien",
                value = nama,
                onValueChange = { nama = it },
                placeholder = "Masukkan nama lengkap pasien",
                fontSize = 14.sp
            )


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledTextField(
                    label = "Tanggal Lahir",
                    value = if (tglLahirDipilih) fmtDisplay.format(Date(tanggalLahirMillis)) else "",
                    onValueChange = {},
                    placeholder = "Pilih tanggal",
                    fontSize = 12.sp,
                    verticalPadding = 10.dp,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = Slate500,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClickOverride = {
                        val cal = Calendar.getInstance().apply { timeInMillis = tanggalLahirMillis }
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                val c = Calendar.getInstance().apply { set(year, month, day, 0, 0, 0) }
                                tanggalLahirMillis = c.timeInMillis
                                tglLahirDipilih = true
                                val usia = mesinKlinis.hitungUsiaTahun(c.timeInMillis)
                                tipeDm = if (usia < 18) {
                                    when (tipeDm) {
                                        "DMT2 Dewasa" -> "DMT2 Anak/Remaja"
                                        "DMT1 Dewasa" -> "DMT1 Anak/Remaja"
                                        else -> tipeDm
                                    }
                                } else {
                                    when (tipeDm) {
                                        "DMT2 Anak/Remaja" -> "DMT2 Dewasa"
                                        "DMT1 Anak/Remaja" -> "DMT1 Dewasa"
                                        else -> tipeDm
                                    }
                                }
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                )

                LabeledDropdownField(
                    label = "Jenis Kelamin",
                    selectedValue = kelamin,
                    options = listOf("Laki-laki", "Perempuan"),
                    onSelect = { kelamin = it },
                    fontSize = 12.sp,
                    verticalPadding = 10.dp,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = Slate100,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Usia Terhitung: ${calcAge?.let { "$it tahun" } ?: "-"}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate700
                    )
                    Text(
                        text = ageGroupLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealMedisPrimary
                    )
                }
            }

            LabeledDropdownField(
                label = "Tipe Diabetes",
                selectedValue = tipeDm,
                options = TipeDiabetes.entries.map { it.label },
                onSelect = { tipeDm = it },
                fontSize = 14.sp
            )

            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Riwayat Alergi Obat (${alergiList.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate800
                        )
                        Surface(
                            color = Teal50,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { showAlergiPicker = true }
                        ) {
                            Text(
                                text = "+ Pilih dari 9 Golongan",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealMedisPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    SelectedDrugChips(
                        drugs = alergiList,
                        isAlergi = true,
                        onRemove = { drug -> alergiList = alergiList.filterNot { it == drug } }
                    )
                }
            }

            PrimaryButton(
                text = "Simpan Data Pasien",
                onClick = {
                    val payload = Pasien(
                        id = existingPasien?.id ?: 0L,
                        dokterId = dokterId,
                        idPasienOtomatis = existingPasien?.idPasienOtomatis ?: "",
                        nomorRmFaskes = noRm.trim().takeIf { it.isNotBlank() },
                        nama = nama.trim(),
                        tanggalLahir = tanggalLahirMillis,
                        jenisKelamin = kelamin,
                        tipeDiabetes = tipeDm,
                        daftarAlergiObat = alergiList.joinToString(", "),
                        targetIndividualAktif = existingPasien?.targetIndividualAktif
                    )
                    viewModel.simpanPasien(payload)
                }
            )
        }
    }

    if (showAlergiPicker) {
        DrugPickerBottomSheet(
            isAlergi = true,
            selectedDrugs = alergiList,
            glinidAktif = glinidAktif,
            onToggleDrug = { drug ->
                alergiList = if (alergiList.any { it.equals(drug, ignoreCase = true) }) {
                    alergiList.filterNot { it.equals(drug, ignoreCase = true) }
                } else {
                    alergiList + drug
                }
            },
            onDismiss = { showAlergiPicker = false }
        )
    }
}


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
    val mesinKlinis = remember { MesinAturanKlinis() }
    val snackbarHostState = remember { SnackbarHostState() }

    var chartMetricIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Glukosa, 1 = HbA1c
    var selectedAlert by remember { mutableStateOf<HasilPeringatan?>(null) }
    var tampilModalTarget by rememberSaveable { mutableStateOf(false) }
    var tampilPreviewPdf by rememberSaveable { mutableStateOf(false) }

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
    val riwayatUrut = remember(uiState.riwayatKunjungan) {
        uiState.riwayatKunjungan.sortedBy { it.tanggal }
    }
    val latest = riwayatUrut.lastOrNull()
    val targetList = uiState.daftarTargetAktif
    val targetInd = remember(pasien?.targetIndividualAktif) {
        TargetIndividual.fromJson(pasien?.targetIndividualAktif)
    }
    val fmtTanggal = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")) }
    val fmtPendek = remember { SimpleDateFormat("dd/MM", Locale("id", "ID")) }

    val age = pasien?.let { mesinKlinis.hitungUsiaTahun(it.tanggalLahir) }
    val a1cNotEval = pasien?.let { mesinKlinis.isHba1cTidakDinilai(it) } ?: false
    val stdA1cTarget = pasien?.let { mesinKlinis.ambilTargetHba1cStandar(it.tipeDiabetes, targetList) } ?: 7.0

    val targetDisplay = remember(pasien, targetInd, targetList, age) {
        when {
            pasien == null -> "-"
            targetInd?.aktif == true -> {
                if (targetInd.parameter.equals("HbA1c", ignoreCase = true)) {
                    "HbA1c < ${mesinKlinis.formatAngkaRingkas(targetInd.batasAtas)}% (Target Individual)"
                } else {
                    val bBawah = targetInd.batasBawah?.let { mesinKlinis.formatAngkaRingkas(it) } ?: "0"
                    val bAtas = mesinKlinis.formatAngkaRingkas(targetInd.batasAtas)
                    "Glukosa ${targetInd.jenisWaktu ?: ""}: $bBawah–$bAtas mg/dL (Individual)"
                }
            }
            pasien.tipeDiabetes == "Gestasional (DMG)" -> {
                val pMax = mesinKlinis.formatAngkaRingkas(
                    targetList.find { it.tipeDiabetes == "Gestasional (DMG)" && it.jenisWaktuAcuan == "Puasa" }?.batasAtas ?: 95.0
                )
                val pp1Max = mesinKlinis.formatAngkaRingkas(
                    targetList.find { it.tipeDiabetes == "Gestasional (DMG)" && it.jenisWaktuAcuan == "1 jam PP" }?.batasAtas ?: 140.0
                )
                val pp2Max = mesinKlinis.formatAngkaRingkas(
                    targetList.find { it.tipeDiabetes == "Gestasional (DMG)" && it.jenisWaktuAcuan == "2 jam PP" }?.batasAtas ?: 120.0
                )
                "Puasa < $pMax • 1j PP < $pp1Max • 2j PP < $pp2Max mg/dL"
            }
            pasien.tipeDiabetes == "DMT1 Dewasa" && (age == 18 || age == 19) ->
                "Usia Transisi (18–19 thn): Tetapkan Target Individual"
            else -> "HbA1c < ${mesinKlinis.formatAngkaRingkas(stdA1cTarget)}% (Standar Pedoman)"
        }
    }

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = pasien?.nama ?: "Ringkasan",
                teksKiri = "← Pasien",
                onKiri = onKembali,
                slotKanan = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate300),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable(onClick = onUbahPasien)
                        ) {
                            Text(
                                text = "Ubah",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            color = TealMedisPrimary,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { tampilPreviewPdf = true }
                        ) {
                            Text(
                                text = "PDF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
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
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                append(pasien?.idPasienOtomatis ?: "")
                                pasien?.nomorRmFaskes?.takeIf { it.isNotBlank() }?.let { append(" • RM $it") }
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "${age?.let { "$it tahun • " } ?: ""}${pasien?.jenisKelamin ?: "-"}",
                            fontSize = 12.sp,
                            color = Slate600
                        )
                    }
                    Surface(
                        color = Teal50,
                        border = BorderStroke(1.dp, Teal200),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = pasien?.tipeDiabetes ?: "-",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealMedisPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }


            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Evaluasi & Peringatan Klinis (${uiState.peringatanAktif.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate800
                    )
                    Text(
                        text = "Ketuk untuk detail pedoman",
                        fontSize = 10.sp,
                        color = Slate400
                    )
                }

                when {
                    riwayatUrut.isEmpty() -> {
                        Surface(
                            color = Slate100,
                            border = BorderStroke(1.dp, Slate200),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada data kunjungan klinis. Tekan + Tambah Kunjungan Baru di bawah untuk mulai mencatat hasil pemeriksaan.",
                                fontSize = 12.sp,
                                color = Slate600,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    uiState.peringatanAktif.isEmpty() -> {
                        Surface(
                            color = Emerald50,
                            border = BorderStroke(1.dp, Emerald200),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Emerald600)
                                ) {
                                    Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text(
                                        text = "Seluruh Parameter Sesuai Target",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald900
                                    )
                                    Text(
                                        text = "Tidak ditemukan peringatan klinis aktif pada kunjungan terakhir.",
                                        fontSize = 11.sp,
                                        color = Emerald700
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        uiState.peringatanAktif.forEach { al ->
                            val (boxBg, boxBorder, badgeBg, titleFg, subFg) = when (al.tingkatPrioritas) {
                                TingkatPrioritas.KRITIS -> AlertStyle(Merah50, Merah200, MerahKritis, Merah950, Merah800)
                                TingkatPrioritas.PERHATIAN -> AlertStyle(Amber50, Amber200, Amber500, Amber950, Amber800)
                                TingkatPrioritas.INFORMASI -> AlertStyle(Sky50, Sky200, BiruInformasi, Sky950, Sky800)
                            }
                            Surface(
                                color = boxBg,
                                border = BorderStroke(1.dp, boxBorder),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAlert = al }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = al.namaPeringatan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = titleFg,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = badgeBg,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = al.tingkatPrioritas.name,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = al.ringkasan,
                                        fontSize = 11.sp,
                                        color = subFg,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }


            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Target Glikemik Aktif",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate500
                        )
                        Text(
                            text = targetDisplay,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = Slate100,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { tampilModalTarget = true }
                    ) {
                        Text(
                            text = "Atur",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate800,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }


            val obatTerakhir = latest?.daftarObatSaatIni
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val obatLengkap = latest?.statusKelengkapanObat == StatusKelengkapanObat.LENGKAP.name
            val alergiList = pasien?.daftarAlergiObat
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()

            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Terapi Obat & Alergi",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate800
                        )
                        Surface(
                            color = if (obatLengkap) Emerald50 else Slate100,
                            border = BorderStroke(1.dp, if (obatLengkap) Emerald200 else Slate200),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (obatLengkap) "Daftar Obat Lengkap" else "Kelengkapan Belum Dikonfirmasi",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (obatLengkap) Emerald700 else Slate600,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (obatTerakhir.isEmpty()) {
                            Text("Belum ada obat tercatat", fontSize = 11.sp, color = Slate400)
                        } else {
                            obatTerakhir.forEach { o ->
                                Surface(
                                    color = Teal50,
                                    border = BorderStroke(1.dp, Teal200),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = o,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Teal900,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Slate100)
                    Row {
                        Text("Alergi Obat: ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate600)
                        Text(
                            text = if (alergiList.isNotEmpty()) alergiList.joinToString(", ") else "Tidak ada",
                            fontSize = 11.sp,
                            fontWeight = if (alergiList.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (alergiList.isNotEmpty()) Merah700 else Slate600
                        )
                    }
                }
            }


            val isGlukosa = chartMetricIndex == 0
            val chartPoints = remember(riwayatUrut, isGlukosa) {
                if (isGlukosa) {
                    riwayatUrut.map { fmtPendek.format(Date(it.tanggal)) to it.glukosaKapiler.toFloat() }
                } else {
                    riwayatUrut.mapNotNull { k -> k.hba1c?.let { fmtPendek.format(Date(k.tanggal)) to it.toFloat() } }
                }
            }
            val threshold = remember(pasien, targetList, targetInd, isGlukosa) {
                if (pasien == null) {
                    if (isGlukosa) 130f else 7f
                } else if (isGlukosa) {
                    mesinKlinis.ambilTargetGlukosaGrafik(pasien, targetList).toFloat()
                } else {
                    if (targetInd?.aktif == true && targetInd.parameter.equals("HbA1c", ignoreCase = true)) {
                        targetInd.batasAtas.toFloat()
                    } else {
                        stdA1cTarget.toFloat()
                    }
                }
            }

            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grafik Tren Klinis",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate800
                        )
                        SegmentedSwitch(
                            selectedIndex = chartMetricIndex,
                            labels = listOf("Glukosa", "HbA1c"),
                            onSelect = { chartMetricIndex = it },
                            compact = true,
                            modifier = Modifier.width(126.dp)
                        )
                    }
                    GrafikTrenKlinisCanvas(
                        titik = chartPoints,
                        targetThreshold = threshold,
                        isGlukosa = isGlukosa
                    )
                }
            }


            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Riwayat Kunjungan (${riwayatUrut.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate800,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                if (riwayatUrut.isEmpty()) {
                    Surface(
                        color = Color.White,
                        border = BorderStroke(1.dp, Slate200),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada riwayat kunjungan tercatat.",
                            fontSize = 12.sp,
                            color = Slate400,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    riwayatUrut.reversed().forEach { k ->
                        val tpInfo = pasien?.let {
                            mesinKlinis.cekStatusPenilaianWaktu(it.tipeDiabetes, k.jenisWaktu, targetList)
                        }
                        val showA1cNotEval = k.hba1c != null && a1cNotEval
                        Surface(
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate200),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${fmtTanggal.format(Date(k.tanggal))} • ${k.jenisWaktu}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate800,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "${k.glukosaKapiler.toInt()} mg/dL${k.hba1c?.let { " • A1c $it%" } ?: ""}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealMedisPrimary,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = k.egfr?.let { "eGFR: ${it.toInt()} mL/mnt" } ?: "eGFR: -",
                                        fontSize = 11.sp,
                                        color = Slate500
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (tpInfo != null && !tpInfo.dinilai) {
                                            Surface(color = Slate100, shape = RoundedCornerShape(4.dp)) {
                                                Text(
                                                    text = "Glukosa: Tidak Dinilai",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Slate600,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (showA1cNotEval) {
                                            Surface(color = Slate100, shape = RoundedCornerShape(4.dp)) {
                                                Text(
                                                    text = "HbA1c: Tidak Dinilai",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Slate600,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                k.catatan?.takeIf { it.isNotBlank() }?.let { note ->
                                    Text(
                                        text = note,
                                        fontSize = 11.sp,
                                        color = Slate500,
                                        fontStyle = FontStyle.Italic
                                    )
                                }
                            }
                        }
                    }
                }
            }


            PrimaryButton(
                text = "+ Tambah Kunjungan Baru",
                onClick = onTambahKunjungan,
                height = 50.dp
            )
            Spacer(Modifier.height(4.dp))
        }
    }


    selectedAlert?.let { al ->
        val badgeColor = when (al.tingkatPrioritas) {
            TingkatPrioritas.KRITIS -> MerahKritis
            TingkatPrioritas.PERHATIAN -> Amber500
            TingkatPrioritas.INFORMASI -> BiruInformasi
        }
        ModalBottomSheet(
            onDismissRequest = { selectedAlert = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = badgeColor, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = al.tingkatPrioritas.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "Versi Aturan ${al.versiAturan}",
                        fontSize = 11.sp,
                        color = Slate400
                    )
                }

                Text(
                    text = al.namaPeringatan,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900,
                    lineHeight = 22.sp
                )
                Text(
                    text = al.detailKlinis,
                    fontSize = 12.sp,
                    color = Slate700,
                    lineHeight = 18.sp
                )

                Surface(
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "RUJUKAN PEDOMAN KLINIS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = Slate500
                        )
                        Text(
                            text = al.sumberPedoman,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate800
                        )
                    }
                }

                PrimaryButton(
                    text = "Tutup Detail",
                    onClick = { selectedAlert = null },
                    height = 44.dp,
                    fontSize = 12.sp
                )
            }
        }
    }

    if (tampilModalTarget && pasien != null) {
        var parameter by rememberSaveable { mutableStateOf(targetInd?.parameter ?: "HbA1c") }
        var jenisWaktu by rememberSaveable { mutableStateOf(targetInd?.jenisWaktu ?: JenisWaktuGlukosa.PUASA.label) }
        var valA1c by rememberSaveable { mutableStateOf(if (targetInd?.parameter == "HbA1c") targetInd.batasAtas.toString() else "7.5") }
        var valLow by rememberSaveable { mutableStateOf(targetInd?.batasBawah?.let { mesinKlinis.formatAngkaRingkas(it) } ?: "80") }
        var valHigh by rememberSaveable { mutableStateOf(if (targetInd?.parameter == "Glukosa") mesinKlinis.formatAngkaRingkas(targetInd.batasAtas) else "140") }
        var alasan by rememberSaveable { mutableStateOf(targetInd?.alasanKlinis ?: "") }

        Dialog(
            onDismissRequest = { tampilModalTarget = false },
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Atur Target Individual Pasien",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )

                    LabeledDropdownField(
                        label = "Parameter Target",
                        selectedValue = if (parameter == "HbA1c") "HbA1c (%)" else "Glukosa Darah Kapiler (mg/dL)",
                        options = listOf("HbA1c (%)", "Glukosa Darah Kapiler (mg/dL)"),
                        onSelect = { parameter = if (it.startsWith("HbA1c")) "HbA1c" else "Glukosa" },
                        fontSize = 12.sp,
                        verticalPadding = 9.dp
                    )

                    if (parameter == "HbA1c") {
                        LabeledTextField(
                            label = "Batas Atas Target HbA1c (%)",
                            value = valA1c,
                            onValueChange = { valA1c = it },
                            isBoldValue = true,
                            isTabular = true,
                            fontSize = 14.sp,
                            keyboardType = KeyboardType.Decimal
                        )
                    } else {
                        LabeledDropdownField(
                            label = "Jenis Waktu Acuan",
                            selectedValue = jenisWaktu,
                            options = JenisWaktuGlukosa.entries.filter { it != JenisWaktuGlukosa.SEWAKTU }.map { it.label },
                            onSelect = { jenisWaktu = it },
                            fontSize = 12.sp,
                            verticalPadding = 9.dp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LabeledTextField(
                                label = "Batas Bawah (mg/dL)",
                                value = valLow,
                                onValueChange = { valLow = it },
                                isBoldValue = true,
                                isTabular = true,
                                fontSize = 12.sp,
                                verticalPadding = 9.dp,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            LabeledTextField(
                                label = "Batas Atas (mg/dL)",
                                value = valHigh,
                                onValueChange = { valHigh = it },
                                isBoldValue = true,
                                isTabular = true,
                                fontSize = 12.sp,
                                verticalPadding = 9.dp,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    LabeledTextField(
                        label = "Alasan Klinis Dokter (Wajib)",
                        value = alasan,
                        onValueChange = { alasan = it },
                        placeholder = "Misal: Usia lanjut / risiko hipoglikemia...",
                        fontSize = 12.sp,
                        verticalPadding = 10.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Pakai Bawaan",
                            onClick = {
                                viewModel.simpanTargetIndividual(pasienId, null, glinidAktif)
                                tampilModalTarget = false
                            },
                            height = 42.dp,
                            fontSize = 12.sp,
                            textColor = Slate700,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "Simpan Target",
                            enabled = alasan.isNotBlank() && (
                                if (parameter == "HbA1c") valA1c.toDoubleOrNull() != null
                                else valHigh.toDoubleOrNull() != null
                            ),
                            onClick = {
                                val targetObj = if (parameter == "HbA1c") {
                                    TargetIndividual(
                                        aktif = true,
                                        parameter = "HbA1c",
                                        batasAtas = valA1c.toDoubleOrNull() ?: 7.5,
                                        alasanKlinis = alasan.trim()
                                    )
                                } else {
                                    TargetIndividual(
                                        aktif = true,
                                        parameter = "Glukosa",
                                        jenisWaktu = jenisWaktu,
                                        batasBawah = valLow.toDoubleOrNull() ?: 80.0,
                                        batasAtas = valHigh.toDoubleOrNull() ?: 140.0,
                                        alasanKlinis = alasan.trim()
                                    )
                                }
                                viewModel.simpanTargetIndividual(pasienId, targetObj, glinidAktif)
                                tampilModalTarget = false
                            },
                            height = 42.dp,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (tampilPreviewPdf && pasien != null) {
        val docName = dokter?.let {
            if (!it.gelar.isNullOrBlank()) "${it.namaLengkap}, ${it.gelar}" else it.namaLengkap
        } ?: "-"
        val docStr = dokter?.identitasLogin ?: "-"
        val statusObat = if (latest?.statusKelengkapanObat == StatusKelengkapanObat.LENGKAP.name) {
            "Terkonfirmasi Lengkap"
        } else "Belum Lengkap"

        Dialog(
            onDismissRequest = { tampilPreviewPdf = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(max = 620.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pratinjau Catatan Klinis PDF (1 Halaman)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Surface(color = Slate100, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = versiAturan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = Slate200)

                    Surface(
                        color = Color.White,
                        border = BorderStroke(1.dp, Slate300),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "RINGKASAN KLINIS GLUCOMED",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealMedisPrimary
                                    )
                                    Text(
                                        text = "Dokter: $docName • STR: $docStr",
                                        fontSize = 10.sp,
                                        color = Slate500
                                    )
                                }
                                Text(
                                    text = fmtTanggal.format(Date()),
                                    fontSize = 10.sp,
                                    color = Slate500
                                )
                            }
                            HorizontalDivider(color = Slate200)

                            Surface(color = Slate50, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(Modifier.fillMaxWidth()) {
                                        Text("Pasien: ${pasien.nama}", fontSize = 10.sp, color = Slate800, modifier = Modifier.weight(1f))
                                        Text("ID/RM: ${pasien.idPasienOtomatis}${pasien.nomorRmFaskes?.let { " / $it" } ?: ""}", fontSize = 10.sp, color = Slate800, modifier = Modifier.weight(1f))
                                    }
                                    Row(Modifier.fillMaxWidth()) {
                                        Text("Tipe DM: ${pasien.tipeDiabetes}", fontSize = 10.sp, color = Slate800, modifier = Modifier.weight(1f))
                                        Text("Alergi: ${pasien.daftarAlergiObat.ifBlank { "Tidak ada" }}", fontSize = 10.sp, color = Slate800, modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Obat Saat Ini ($statusObat):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Slate800)
                                Text(latest?.daftarObatSaatIni?.ifBlank { "-" } ?: "-", fontSize = 10.sp, color = Slate700)
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Peringatan Klinis Aktif (${uiState.peringatanAktif.size}):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Slate800)
                                if (uiState.peringatanAktif.isEmpty()) {
                                    Text("Tidak ada peringatan aktif.", fontSize = 10.sp, color = Emerald700)
                                } else {
                                    uiState.peringatanAktif.forEach { a ->
                                        Text("• [${a.tingkatPrioritas.name}] ${a.namaPeringatan}", fontSize = 10.sp, color = Slate700)
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Riwayat Kunjungan Terakhir (Maks. 10):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Slate800)
                                if (riwayatUrut.isEmpty()) {
                                    Text("Belum ada kunjungan tercatat.", fontSize = 10.sp, color = Slate400)
                                } else {
                                    riwayatUrut.takeLast(10).reversed().forEach { k ->
                                        val line = "• ${fmtTanggal.format(Date(k.tanggal))}: Glukosa ${k.glukosaKapiler.toInt()} mg/dL (${k.jenisWaktu})" +
                                                (k.hba1c?.let { ", HbA1c $it%" } ?: "") +
                                                (k.egfr?.let { ", eGFR ${it.toInt()}" } ?: "")
                                        Text(line, fontSize = 10.sp, color = Slate600)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Tutup",
                            onClick = { tampilPreviewPdf = false },
                            height = 42.dp,
                            fontSize = 12.sp,
                            textColor = Slate700,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "Cetak / Simpan PDF",
                            onClick = {
                                tampilPreviewPdf = false
                                pdfLauncher.launch("Ringkasan_${pasien.idPasienOtomatis}.pdf")
                            },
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

private data class AlertStyle(
    val boxBg: Color,
    val boxBorder: Color,
    val badgeBg: Color,
    val titleFg: Color,
    val subFg: Color
)


@Composable
fun LayarFormKunjungan(
    pasienId: Long,
    glinidAktif: Boolean,
    viewModel: PasienViewModel,
    onKembali: () -> Unit,
    onNavigasi: (String) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val pasien = uiState.pasienTerpilih
    val mesinKlinis = remember { MesinAturanKlinis() }
    val snackbarHostState = remember { SnackbarHostState() }
    val fmtDisplay = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")) }

    var tanggalMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var glukosa by rememberSaveable { mutableStateOf("") }
    var jenisWaktu by rememberSaveable { mutableStateOf(JenisWaktuGlukosa.PUASA.label) }
    var hba1c by rememberSaveable { mutableStateOf("") }
    var egfr by rememberSaveable { mutableStateOf("") }
    var obatList by rememberSaveable { mutableStateOf(listOf<String>()) }
    var obatLengkap by rememberSaveable { mutableStateOf(false) }
    var katabolikLabel by rememberSaveable { mutableStateOf("Tidak") }
    var catatan by rememberSaveable { mutableStateOf("") }
    var prefilled by rememberSaveable { mutableStateOf(false) }
    var showObatPicker by remember { mutableStateOf(false) }

    KolektorEventUi(viewModel, snackbarHostState, onNavigasi)

    LaunchedEffect(pasienId, glinidAktif) {
        viewModel.evaluasiRingkasanPasien(pasienId, glinidAktif)
        if (!prefilled) {
            viewModel.ambilKunjunganTerakhir(pasienId)?.let { last ->
                egfr = last.egfr?.let { mesinKlinis.formatAngkaRingkas(it) } ?: ""
                obatList = last.daftarObatSaatIni
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                obatLengkap = last.statusKelengkapanObat == StatusKelengkapanObat.LENGKAP.name
            }
            prefilled = true
        }
    }

    val statusWaktu = remember(pasien?.tipeDiabetes, jenisWaktu, uiState.daftarTargetAktif) {
        mesinKlinis.cekStatusPenilaianWaktu(
            pasien?.tipeDiabetes ?: TipeDiabetes.DMT2_DEWASA.label,
            jenisWaktu,
            uiState.daftarTargetAktif
        )
    }
    val a1cNotEval = remember(pasien) { pasien?.let { mesinKlinis.isHba1cTidakDinilai(it) } ?: false }

    val katabolikOptions = listOf(
        "Tidak",
        "Ya (Penurunan BB drastis / poliuria / polidipsia berat)",
        "Tidak diketahui"
    )

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = "Input Kunjungan",
                teksKiri = "← Batal",
                onKiri = onKembali,
                slotKanan = {
                    Text(
                        text = pasien?.idPasienOtomatis ?: "",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealMedisPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledTextField(
                    label = "Tanggal Kunjungan",
                    value = fmtDisplay.format(Date(tanggalMillis)),
                    onValueChange = {},
                    isTabular = true,
                    fontSize = 12.sp,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = Slate500,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClickOverride = {
                        val cal = Calendar.getInstance().apply { timeInMillis = tanggalMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val c = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }
                                tanggalMillis = c.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                )

                LabeledTextField(
                    label = "Glukosa Kapiler (mg/dL)",
                    value = glukosa,
                    onValueChange = { glukosa = it },
                    placeholder = "Contoh: 120",
                    isBoldValue = true,
                    isTabular = true,
                    fontSize = 14.sp,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LabeledDropdownField(
                    label = "Jenis Waktu Glukometer",
                    selectedValue = jenisWaktu,
                    options = JenisWaktuGlukosa.entries.map { it.label },
                    onSelect = { jenisWaktu = it },
                    fontSize = 14.sp
                )
                Surface(
                    color = if (statusWaktu.dinilai) Teal50 else Slate100,
                    border = BorderStroke(1.dp, if (statusWaktu.dinilai) Teal200 else Slate200),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusWaktu.keteranganTarget,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (statusWaktu.dinilai) Teal800 else Slate600,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabeledTextField(
                        label = "HbA1c (% opsional)",
                        value = hba1c,
                        onValueChange = { hba1c = it },
                        placeholder = "Contoh: 7.2",
                        isTabular = true,
                        fontSize = 12.sp,
                        keyboardType = KeyboardType.Decimal
                    )
                    if (a1cNotEval) {
                        Surface(
                            color = Slate100,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tidak Dinilai (disimpan sebagai catatan)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate600,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                LabeledTextField(
                    label = "eGFR (mL/mnt opsional)",
                    value = egfr,
                    onValueChange = { egfr = it },
                    placeholder = "Contoh: 65",
                    isTabular = true,
                    fontSize = 12.sp,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Obat Diabetes Saat Ini (${obatList.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate800
                        )
                        Surface(
                            color = TealMedisPrimary,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { showObatPicker = true }
                        ) {
                            Text(
                                text = "+ Pilih Obat (9 Golongan)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    SelectedDrugChips(
                        drugs = obatList,
                        isAlergi = false,
                        onRemove = { drug -> obatList = obatList.filterNot { it == drug } }
                    )

                    HorizontalDivider(color = Slate100)
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { obatLengkap = !obatLengkap }
                    ) {
                        Checkbox(
                            checked = obatLengkap,
                            onCheckedChange = { obatLengkap = it },
                            colors = CheckboxDefaults.colors(checkedColor = TealMedisPrimary),
                            modifier = Modifier
                                .size(20.dp)
                                .padding(top = 2.dp)
                        )
                        Text(
                            text = "Daftar obat di atas sudah lengkap (mengaktifkan evaluasi keselamatan obat & fungsi ginjal)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate700,
                            lineHeight = 16.sp
                        )
                    }
                }
            }


            LabeledDropdownField(
                label = "Status Kondisi Katabolik",
                selectedValue = katabolikLabel,
                options = katabolikOptions,
                onSelect = { katabolikLabel = it },
                fontSize = 12.sp
            )


            LabeledTextField(
                label = "Catatan Klinis (Opsional)",
                value = catatan,
                onValueChange = { catatan = it },
                placeholder = "Catatan evaluasi kunjungan...",
                fontSize = 12.sp
            )

            PrimaryButton(
                text = "Simpan & Evaluasi Kunjungan",
                onClick = {
                    val glukNum = glukosa.toDoubleOrNull()
                    if (glukNum == null) {
                        viewModel.tampilkanPesan("Tanggal dan nilai glukosa darah kapiler wajib diisi.")
                        return@PrimaryButton
                    }
                    val a1cNum = hba1c.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val egfrNum = egfr.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val katabolikEnum = when {
                        katabolikLabel.startsWith("Ya") -> KondisiKatabolik.YA.name
                        katabolikLabel == "Tidak diketahui" -> KondisiKatabolik.TIDAK_DIKETAHUI.name
                        else -> KondisiKatabolik.TIDAK.name
                    }
                    viewModel.simpanKunjungan(
                        Kunjungan(
                            pasienId = pasienId,
                            tanggal = tanggalMillis,
                            glukosaKapiler = glukNum,
                            jenisWaktu = jenisWaktu,
                            hba1c = a1cNum,
                            egfr = egfrNum,
                            daftarObatSaatIni = obatList.joinToString(", "),
                            statusKelengkapanObat = if (obatLengkap) StatusKelengkapanObat.LENGKAP.name else StatusKelengkapanObat.TIDAK_DIKETAHUI.name,
                            kondisiKatabolik = katabolikEnum,
                            catatan = catatan.trim().takeIf { it.isNotBlank() }
                        )
                    )
                },
                height = 50.dp
            )
        }
    }

    if (showObatPicker) {
        DrugPickerBottomSheet(
            isAlergi = false,
            selectedDrugs = obatList,
            glinidAktif = glinidAktif,
            onToggleDrug = { drug ->
                obatList = if (obatList.any { it.equals(drug, ignoreCase = true) }) {
                    obatList.filterNot { it.equals(drug, ignoreCase = true) }
                } else {
                    obatList + drug
                }
            },
            onDismiss = { showObatPicker = false }
        )
    }
}

