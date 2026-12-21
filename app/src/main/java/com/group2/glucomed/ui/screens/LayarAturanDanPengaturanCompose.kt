package com.group2.glucomed.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group2.glucomed.data.local.entity.AturanPeringatan
import com.group2.glucomed.data.local.entity.AturanTarget
import com.group2.glucomed.domain.cdss.MesinAturanKlinis
import com.group2.glucomed.ui.components.*
import com.group2.glucomed.ui.theme.*
import com.group2.glucomed.ui.viewmodel.*

private data class GuidelineItemUi(
    val id: String,
    val kategori: String,
    val nama: String,
    val nilai: String,
    val sumber: String,
    val alasan: String,
    val isNumericEditable: Boolean,
    val kodePeringatan: String? = null,
    val tipeTarget: String? = null
)

private data class NumericFieldDraft(
    val key: String,
    val label: String,
    val initialValue: String,
    val isDecimal: Boolean = false
)


@Composable
fun LayarKelolaAturan(
    isPakar: Boolean,
    viewModel: PakarViewModel,
    onKembali: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val mesinKlinis = remember { MesinAturanKlinis() }
    val snackbarHostState = remember { SnackbarHostState() }
    var editingItem by remember { mutableStateOf<GuidelineItemUi?>(null) }

    KolektorEventUi(viewModel, snackbarHostState) {}
    LaunchedEffect(Unit) { viewModel.muatAturanKlinis() }

    val targets = uiState.daftarTarget
    val rulesMap = remember(uiState.daftarPeringatan) { uiState.daftarPeringatan.associateBy { it.kode } }

    fun t(tipe: String, param: String, waktu: String): AturanTarget? = targets.find {
        it.tipeDiabetes.equals(tipe, true) &&
                it.parameter.equals(param, true) &&
                it.jenisWaktuAcuan.equals(waktu, true)
    }

    fun fmt(v: Double?, fallback: String): String =
        v?.let { mesinKlinis.formatAngkaRingkas(it) } ?: fallback

    val guidelines = remember(targets, rulesMap) {
        val dmt2Puasa = t("DMT2 Dewasa", "Glukosa", "Puasa")
        val dmt2Pp = t("DMT2 Dewasa", "Glukosa", "2 jam PP")
        val dmt2A1c = t("DMT2 Dewasa", "HbA1c", "Umum")

        val dmt2AnakPuasa = t("DMT2 Anak/Remaja", "Glukosa", "Puasa")
        val dmt2AnakA1c = t("DMT2 Anak/Remaja", "HbA1c", "Umum")

        val dmt1AnakPre = t("DMT1 Anak/Remaja", "Glukosa", "Sebelum makan")
        val dmt1AnakPp = t("DMT1 Anak/Remaja", "Glukosa", "Sesudah makan")
        val dmt1AnakTidur = t("DMT1 Anak/Remaja", "Glukosa", "Sebelum tidur")
        val dmt1AnakA1c = t("DMT1 Anak/Remaja", "HbA1c", "Umum")

        val dmt1DewasaPuasa = t("DMT1 Dewasa", "Glukosa", "Puasa")
        val dmt1DewasaPp = t("DMT1 Dewasa", "Glukosa", "2 jam PP")
        val dmt1DewasaA1c = t("DMT1 Dewasa", "HbA1c", "Umum")

        val dmgPuasa = t("Gestasional (DMG)", "Glukosa", "Puasa")
        val dmgPp1 = t("Gestasional (DMG)", "Glukosa", "1 jam PP")
        val dmgPp2 = t("Gestasional (DMG)", "Glukosa", "2 jam PP")

        val r2 = rulesMap["R2"]
        val r3 = rulesMap["R3"]
        val r4 = rulesMap["R4"]
        val r5 = rulesMap["R5"]
        val r6 = rulesMap["R6"]
        val r7 = rulesMap["R7"]
        val r8 = rulesMap["R8"]
        val r9 = rulesMap["R9"]
        val r11 = rulesMap["R11"]

        val (r5Min, r5Max) = mesinKlinis.parseAmbangR5(r5?.parameterAmbang)
        val (r9A1c, r9Gluk) = mesinKlinis.parseAmbangR9(r9?.parameterAmbang)

        listOf(
            GuidelineItemUi(
                id = "g-target-dmt2",
                kategori = "Target Glikemik",
                nama = "Target DMT2 Dewasa (Usia ≥ 18 Tahun)",
                nilai = "Puasa / Pre-prandial: ${fmt(dmt2Puasa?.batasBawah, "80")}–${fmt(dmt2Puasa?.batasAtas, "130")} mg/dL • 1–2 jam PP: < ${fmt(dmt2Pp?.batasAtas, "180")} mg/dL • HbA1c: < ${fmt(dmt2A1c?.batasAtas, "7")}%",
                sumber = dmt2Puasa?.sumberPedoman ?: "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026, Tabel 14 (hlm. 64); PERKENI DMT2 2024, Tabel 7 (hlm. 31–32)",
                alasan = dmt2Puasa?.catatanPerubahan ?: "Acuan standar pengendalian glikemik dewasa.",
                isNumericEditable = true,
                tipeTarget = "DMT2 Dewasa"
            ),
            GuidelineItemUi(
                id = "g-target-dmt2-anak",
                kategori = "Target Glikemik",
                nama = "Target DMT2 Anak/Remaja (Usia < 18 Tahun)",
                nilai = "Puasa: ${fmt(dmt2AnakPuasa?.batasBawah, "70")}–${fmt(dmt2AnakPuasa?.batasAtas, "130")} mg/dL • HbA1c: < ${fmt(dmt2AnakA1c?.batasAtas, "7")}% (Waktu lain tidak dinilai otomatis)",
                sumber = dmt2AnakPuasa?.sumberPedoman ?: "PNPK DM pada Anak 2024, Monitoring DM Tipe-2 (hlm. 103–104)",
                alasan = dmt2AnakPuasa?.catatanPerubahan ?: "Evaluasi terbatas pada parameter yang memiliki target eksplisit.",
                isNumericEditable = true,
                tipeTarget = "DMT2 Anak/Remaja"
            ),
            GuidelineItemUi(
                id = "g-target-dmt1-anak",
                kategori = "Target Glikemik",
                nama = "Target DMT1 Anak/Remaja (Kolom ISPAD)",
                nilai = "Sebelum makan: ${fmt(dmt1AnakPre?.batasBawah, "70")}–${fmt(dmt1AnakPre?.batasAtas, "130")} • Sesudah makan: ${fmt(dmt1AnakPp?.batasBawah, "90")}–${fmt(dmt1AnakPp?.batasAtas, "180")} • Sebelum tidur: ${fmt(dmt1AnakTidur?.batasBawah, "80")}–${fmt(dmt1AnakTidur?.batasAtas, "140")} mg/dL • HbA1c: < ${fmt(dmt1AnakA1c?.batasAtas, "7")}%",
                sumber = dmt1AnakPre?.sumberPedoman ?: "PNPK DM pada Anak 2024, hlm. 51 & Tabel 7 hlm. 52 (Kolom ISPAD)",
                alasan = dmt1AnakPre?.catatanPerubahan ?: "Mengikuti standar ISPAD pada pedoman nasional anak.",
                isNumericEditable = true,
                tipeTarget = "DMT1 Anak/Remaja"
            ),
            GuidelineItemUi(
                id = "g-target-dmt1-dewasa",
                kategori = "Target Glikemik",
                nama = "Target DMT1 Dewasa (Usia ≥ 18 Tahun)",
                nilai = "Sebelum makan / Puasa: ${fmt(dmt1DewasaPuasa?.batasBawah, "80")}–${fmt(dmt1DewasaPuasa?.batasAtas, "130")} • 1–2 jam PP: < ${fmt(dmt1DewasaPp?.batasAtas, "180")} mg/dL • HbA1c >19 thn: < ${fmt(dmt1DewasaA1c?.batasAtas, "7")}% (18–19 thn: target individual)",
                sumber = dmt1DewasaPuasa?.sumberPedoman ?: "PERKENI Terapi Insulin pada Pasien DM 2021, Tabel III.2 (hlm. 14); PERKENI PGDM 2021, Tabel 1 (hlm. 8)",
                alasan = dmt1DewasaPuasa?.catatanPerubahan ?: "Target glukosa umum dewasa serta masa transisi usia remaja ke dewasa.",
                isNumericEditable = true,
                tipeTarget = "DMT1 Dewasa"
            ),
            GuidelineItemUi(
                id = "g-target-dmg",
                kategori = "Target Glikemik",
                nama = "Target DM Gestasional (Kehamilan)",
                nilai = "Puasa / Sebelum makan: < ${fmt(dmgPuasa?.batasAtas, "95")} mg/dL • 1 jam PP: < ${fmt(dmgPp1?.batasAtas, "140")} mg/dL • 2 jam PP: < ${fmt(dmgPp2?.batasAtas, "120")} mg/dL",
                sumber = dmgPuasa?.sumberPedoman ?: "PERKENI Hiperglikemia dalam Kehamilan 2021 (hlm. 21 & 27); PERKENI PGDM 2021, Tabel 3 (hlm. 9)",
                alasan = dmgPuasa?.catatanPerubahan ?: "Kontrol ketat glukosa darah kapiler selama kehamilan.",
                isNumericEditable = true,
                tipeTarget = "Gestasional (DMG)"
            ),
            GuidelineItemUi(
                id = "g-alergi",
                kategori = "Keselamatan Obat",
                nama = "Kontraindikasi Alergi Obat Tercatat",
                nilai = "Obat aktif terkonfirmasi lengkap cocok dengan riwayat alergi pasien",
                sumber = r3?.sumberPedoman ?: "Aturan keselamatan klinis GlucoMed",
                alasan = r3?.catatanPerubahan ?: "Mencegah pemberian obat yang memicu reaksi alergi pasien.",
                isNumericEditable = false,
                kodePeringatan = "R3"
            ),
            GuidelineItemUi(
                id = "g-metformin-30",
                kategori = "Keselamatan Ginjal",
                nama = "Kontraindikasi Metformin pada eGFR < ${r4?.parameterAmbang ?: "30"}",
                nilai = "Metformin aktif & eGFR terbaru < ${r4?.parameterAmbang ?: "30"} mL/menit/1,73 m²",
                sumber = r4?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)",
                alasan = r4?.catatanPerubahan ?: "Risiko asidosis laktat pada gangguan fungsi ginjal berat.",
                isNumericEditable = true,
                kodePeringatan = "R4"
            ),
            GuidelineItemUi(
                id = "g-metformin-60",
                kategori = "Keselamatan Ginjal",
                nama = "Peninjauan Dosis Metformin pada eGFR ${fmt(r5Min, "30")}–${fmt(r5Max - 1, "59")}",
                nilai = "Metformin aktif & eGFR terbaru ${fmt(r5Min, "30")} sampai < ${fmt(r5Max, "60")} mL/menit/1,73 m²",
                sumber = r5?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 33); PERKENI DMT2 2024 (hlm. 66)",
                alasan = r5?.catatanPerubahan ?: "Memerlukan evaluasi batas dosis maksimal harian.",
                isNumericEditable = true,
                kodePeringatan = "R5"
            ),
            GuidelineItemUi(
                id = "g-glinid-30",
                kategori = "Keselamatan Ginjal",
                nama = "Perhatian Glinid pada eGFR < ${r6?.parameterAmbang ?: "30"} (Bila Diaktifkan)",
                nilai = "Repaglinid/Nateglinid aktif & eGFR terbaru < ${r6?.parameterAmbang ?: "30"} mL/menit",
                sumber = r6?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 36–37); Nonaktif bawaan (PERKENI 2024 hlm. 65)",
                alasan = r6?.catatanPerubahan ?: "Evaluasi titrasi dosis ketat untuk mencegah hipoglikemia pada gangguan ginjal berat.",
                isNumericEditable = true,
                kodePeringatan = "R6"
            ),
            GuidelineItemUi(
                id = "g-dmt1-insulin",
                kategori = "Kesesuaian Terapi",
                nama = "DM Tipe 1 Tanpa Terapi Insulin",
                nilai = "Pasien DM Tipe 1 dengan daftar obat terkonfirmasi lengkap tanpa insulin",
                sumber = r7?.sumberPedoman ?: "PERKENI Petunjuk Praktis Terapi Insulin pada Pasien DM 2021, Bagian C.1 (hlm. 10–12)",
                alasan = r7?.catatanPerubahan ?: "Pasien DMT1 membutuhkan terapi insulin eksogen berkelanjutan.",
                isNumericEditable = false,
                kodePeringatan = "R7"
            ),
            GuidelineItemUi(
                id = "g-dmg-oral",
                kategori = "Kesesuaian Terapi",
                nama = "DM Gestasional dengan Obat Antidiabetes Oral",
                nilai = "Pasien DMG dengan daftar obat terkonfirmasi lengkap memuat obat oral",
                sumber = r8?.sumberPedoman ?: "PERKENI Diagnosis dan Penatalaksanaan Hiperglikemia dalam Kehamilan 2021 (hlm. 23–24)",
                alasan = r8?.catatanPerubahan ?: "Insulin merupakan terapi farmakologis utama pada hiperglikemia dalam kehamilan.",
                isNumericEditable = false,
                kodePeringatan = "R8"
            ),
            GuidelineItemUi(
                id = "g-hipo",
                kategori = "Kewaspadaan Glikemik",
                nama = "Ambang Hipoglikemia Kapiler & Berulang",
                nilai = "Glukosa < ${r2?.parameterAmbang ?: "70"} mg/dL (tunggal maupun ≥ 2 dari 3 kunjungan terakhir)",
                sumber = r2?.sumberPedoman ?: "PERKENI PGDM 2021 (hlm. 24)",
                alasan = r2?.catatanPerubahan ?: "Deteksi dini risiko hipoglikemia akut dan berulang.",
                isNumericEditable = true,
                kodePeringatan = "R2"
            ),
            GuidelineItemUi(
                id = "g-katabolik",
                kategori = "Kewaspadaan Hiperglikemia",
                nama = "Hiperglikemia Tinggi & Kondisi Katabolik (DMT2)",
                nilai = "HbA1c > ${fmt(r9A1c, "9")}% ATAU Glukosa ≥ ${fmt(r9Gluk, "300")} mg/dL ATAU Kondisi Katabolik = Ya",
                sumber = r9?.sumberPedoman ?: "PNPK DMT2 Dewasa 2026 (hlm. 42)",
                alasan = r9?.catatanPerubahan ?: "Indikasi pertimbangan inisiasi terapi insulin.",
                isNumericEditable = true,
                kodePeringatan = "R9"
            ),
            GuidelineItemUi(
                id = "g-hba1c-consecutive",
                kategori = "Pemantauan Longitudinal",
                nama = "HbA1c di Atas Target 2 Kali Berturut-turut",
                nilai = "HbA1c melampaui target berlaku pada 2 pemeriksaan valid berturut-turut",
                sumber = r11?.sumberPedoman ?: "PNPK Tata Laksana Klinis DM Tipe 2 Dewasa 2026, Tabel 14 (hlm. 64)",
                alasan = r11?.catatanPerubahan ?: "Menandakan perlunya evaluasi kepatuhan atau intensifikasi terapi.",
                isNumericEditable = false,
                kodePeringatan = "R11"
            )
        )
    }

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = if (isPakar) "Kelola Aturan Klinis" else "Pedoman & Aturan Aktif",
                teksKiri = "← Beranda",
                onKiri = onKembali,
                slotKanan = {
                    Surface(
                        color = Teal50,
                        border = BorderStroke(1.dp, Teal200),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = uiState.versiAturan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealMedisPrimary,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (isPakar) {
                Surface(color = Color.White) {
                    Column {
                        HorizontalDivider(color = Slate200)
                        Box(modifier = Modifier.padding(14.dp)) {
                            PrimaryButton(
                                text = "Terbitkan Pembaruan Aturan",
                                onClick = { viewModel.terbitkanPembaruanAturan() },
                                height = 46.dp
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { GlucoMedSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isPakar) {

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
                                text = "Golongan Obat Glinid (Repaglinid/Nateglinid)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Status: ${if (uiState.glinidAktif) "Aktif di Pilihan Obat" else "Nonaktif Bawaan (PERKENI 2024 hlm. 65)"}",
                                fontSize = 11.sp,
                                color = Slate500
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            color = if (uiState.glinidAktif) Emerald600 else Slate200,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { viewModel.ubahStatusAktivasiGlinid(!uiState.glinidAktif) }
                        ) {
                            Text(
                                text = if (uiState.glinidAktif) "Aktif" else "Aktifkan",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.glinidAktif) Color.White else Slate700,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            } else {

                Surface(
                    color = Slate100,
                    border = BorderStroke(1.dp, Slate200),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Mode Baca-Saja Dokter: Menampilkan parameter target glikemik dan ambang peringatan klinis resmi yang sedang aktif di perangkat Anda.",
                        fontSize = 11.sp,
                        color = Slate600,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }


            guidelines.forEach { g ->
                Surface(
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = g.kategori.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = Teal700
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = g.nama,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900
                                )
                            }
                            if (isPakar) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = Slate900,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { editingItem = g }
                                ) {
                                    Text(
                                        text = "Ubah",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate100),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = g.nilai,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Text(
                            text = "Sumber: ${g.sumber}",
                            fontSize = 10.sp,
                            color = Slate500,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }


    editingItem?.let { item ->
        val fieldDefs = remember(item, targets, rulesMap) {
            when (item.id) {
                "g-target-dmt2" -> listOf(
                    NumericFieldDraft("puasaMin", "Glukosa Puasa Min (mg/dL)", fmt(t("DMT2 Dewasa", "Glukosa", "Puasa")?.batasBawah, "80")),
                    NumericFieldDraft("puasaMax", "Glukosa Puasa Maks (mg/dL)", fmt(t("DMT2 Dewasa", "Glukosa", "Puasa")?.batasAtas, "130")),
                    NumericFieldDraft("ppMax", "1–2 Jam PP Maks (mg/dL)", fmt(t("DMT2 Dewasa", "Glukosa", "2 jam PP")?.batasAtas, "180")),
                    NumericFieldDraft("hba1cMax", "Target HbA1c Standar (%)", fmt(t("DMT2 Dewasa", "HbA1c", "Umum")?.batasAtas, "7.0"), isDecimal = true)
                )
                "g-target-dmt2-anak" -> listOf(
                    NumericFieldDraft("puasaMin", "Glukosa Puasa Min (mg/dL)", fmt(t("DMT2 Anak/Remaja", "Glukosa", "Puasa")?.batasBawah, "70")),
                    NumericFieldDraft("puasaMax", "Glukosa Puasa Maks (mg/dL)", fmt(t("DMT2 Anak/Remaja", "Glukosa", "Puasa")?.batasAtas, "130")),
                    NumericFieldDraft("hba1cMax", "Target HbA1c (%)", fmt(t("DMT2 Anak/Remaja", "HbA1c", "Umum")?.batasAtas, "7.0"), isDecimal = true)
                )
                "g-target-dmt1-anak" -> listOf(
                    NumericFieldDraft("preMin", "Sebelum Makan Min (mg/dL)", fmt(t("DMT1 Anak/Remaja", "Glukosa", "Sebelum makan")?.batasBawah, "70")),
                    NumericFieldDraft("preMax", "Sebelum Makan Maks (mg/dL)", fmt(t("DMT1 Anak/Remaja", "Glukosa", "Sebelum makan")?.batasAtas, "130")),
                    NumericFieldDraft("ppMin", "Sesudah Makan Min (mg/dL)", fmt(t("DMT1 Anak/Remaja", "Glukosa", "Sesudah makan")?.batasBawah, "90")),
                    NumericFieldDraft("ppMax", "Sesudah Makan Maks (mg/dL)", fmt(t("DMT1 Anak/Remaja", "Glukosa", "Sesudah makan")?.batasAtas, "180")),
                    NumericFieldDraft("tidurMin", "Sebelum Tidur Min (mg/dL)", fmt(t("DMT1 Anak/Remaja", "Glukosa", "Sebelum tidur")?.batasBawah, "80")),
                    NumericFieldDraft("tidurMax", "Sebelum Tidur Maks (mg/dL)", fmt(t("DMT1 Anak/Remaja", "Glukosa", "Sebelum tidur")?.batasAtas, "140")),
                    NumericFieldDraft("hba1cMax", "Target HbA1c (%)", fmt(t("DMT1 Anak/Remaja", "HbA1c", "Umum")?.batasAtas, "7.0"), isDecimal = true)
                )
                "g-target-dmt1-dewasa" -> listOf(
                    NumericFieldDraft("puasaMin", "Puasa / Pre-prandial Min (mg/dL)", fmt(t("DMT1 Dewasa", "Glukosa", "Puasa")?.batasBawah, "80")),
                    NumericFieldDraft("puasaMax", "Puasa / Pre-prandial Maks (mg/dL)", fmt(t("DMT1 Dewasa", "Glukosa", "Puasa")?.batasAtas, "130")),
                    NumericFieldDraft("ppMax", "1–2 Jam PP Maks (mg/dL)", fmt(t("DMT1 Dewasa", "Glukosa", "2 jam PP")?.batasAtas, "180")),
                    NumericFieldDraft("hba1cMax", "Target HbA1c >19 thn (%)", fmt(t("DMT1 Dewasa", "HbA1c", "Umum")?.batasAtas, "7.0"), isDecimal = true)
                )
                "g-target-dmg" -> listOf(
                    NumericFieldDraft("puasaMax", "Puasa / Pre-prandial Maks (mg/dL)", fmt(t("Gestasional (DMG)", "Glukosa", "Puasa")?.batasAtas, "95")),
                    NumericFieldDraft("pp1Max", "1 Jam PP Maks (mg/dL)", fmt(t("Gestasional (DMG)", "Glukosa", "1 jam PP")?.batasAtas, "140")),
                    NumericFieldDraft("pp2Max", "2 Jam PP Maks (mg/dL)", fmt(t("Gestasional (DMG)", "Glukosa", "2 jam PP")?.batasAtas, "120"))
                )
                "g-metformin-30" -> listOf(
                    NumericFieldDraft("egfrCrit", "Ambang Kontraindikasi eGFR (mL/menit)", rulesMap["R4"]?.parameterAmbang ?: "30")
                )
                "g-metformin-60" -> {
                    val (mn, mx) = mesinKlinis.parseAmbangR5(rulesMap["R5"]?.parameterAmbang)
                    listOf(
                        NumericFieldDraft("egfrMin", "Batas Bawah eGFR (mL/menit)", mesinKlinis.formatAngkaRingkas(mn)),
                        NumericFieldDraft("egfrMax", "Batas Atas eGFR (mL/menit)", mesinKlinis.formatAngkaRingkas(mx))
                    )
                }
                "g-glinid-30" -> listOf(
                    NumericFieldDraft("egfrMin", "Ambang eGFR Glinid (mL/menit)", rulesMap["R6"]?.parameterAmbang ?: "30")
                )
                "g-hipo" -> listOf(
                    NumericFieldDraft("hypoMax", "Ambang Hipoglikemia Kapiler (mg/dL)", rulesMap["R2"]?.parameterAmbang ?: "70")
                )
                "g-katabolik" -> {
                    val (a1c, gluk) = mesinKlinis.parseAmbangR9(rulesMap["R9"]?.parameterAmbang)
                    listOf(
                        NumericFieldDraft("hba1cHigh", "Ambang HbA1c Tinggi (%)", mesinKlinis.formatAngkaRingkas(a1c), isDecimal = true),
                        NumericFieldDraft("glukHigh", "Ambang Glukosa Tinggi (mg/dL)", mesinKlinis.formatAngkaRingkas(gluk))
                    )
                }
                else -> emptyList()
            }
        }

        val values = remember(item.id) {
            mutableStateMapOf<String, String>().apply {
                fieldDefs.forEach { put(it.key, it.initialValue) }
            }
        }
        var sumberDraft by remember(item.id) { mutableStateOf(item.sumber) }
        var alasanDraft by remember(item.id) { mutableStateOf(item.alasan) }

        Dialog(
            onDismissRequest = { editingItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .heightIn(max = 640.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text("Perbarui Parameter Pedoman", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Slate900)
                        Text(item.nama, fontSize = 11.sp, color = Slate500)
                    }

                    Surface(color = Slate100, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Nilai Aktif Saat Ini:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate700)
                            Text(item.nilai, fontSize = 11.sp, color = Slate600)
                        }
                    }

                    if (fieldDefs.isNotEmpty()) {
                        val rows = fieldDefs.chunked(2)
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { f ->
                                    LabeledTextField(
                                        label = f.label,
                                        value = values[f.key] ?: "",
                                        onValueChange = { values[f.key] = it },
                                        isBoldValue = true,
                                        isTabular = true,
                                        fontSize = 12.sp,
                                        labelSize = 11.sp,
                                        verticalPadding = 9.dp,
                                        keyboardType = if (f.isDecimal) KeyboardType.Decimal else KeyboardType.Number,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1 && fieldDefs.size > 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Surface(
                            color = Teal50,
                            border = BorderStroke(1.dp, Teal100),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Perubahan angka di atas langsung memperbarui logika evaluasi SPK dan deskripsi aturan secara otomatis.",
                                fontSize = 10.sp,
                                color = Teal700,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Surface(
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Aturan ini berbasis logika klinis tetap (bukan ambang numerik). Anda dapat memperbarui rujukan sumber pedoman dan alasan klinis di bawah.",
                                fontSize = 11.sp,
                                color = Slate600,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    LabeledTextField(
                        label = "Sumber Pedoman & Halaman",
                        value = sumberDraft,
                        onValueChange = { sumberDraft = it },
                        fontSize = 12.sp,
                        verticalPadding = 9.dp
                    )

                    LabeledTextField(
                        label = "Alasan Klinis Perubahan",
                        value = alasanDraft,
                        onValueChange = { alasanDraft = it },
                        placeholder = "Tuliskan alasan perubahan aturan...",
                        fontSize = 12.sp,
                        verticalPadding = 9.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Batal",
                            onClick = { editingItem = null },
                            height = 42.dp,
                            fontSize = 12.sp,
                            textColor = Slate700,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "Simpan Draf",
                            enabled = fieldDefs.all { values[it.key]?.toDoubleOrNull() != null },
                            onClick = {
                                val src = sumberDraft.trim().ifBlank { item.sumber }
                                val rsn = alasanDraft.trim().ifBlank { item.alasan }
                                when (item.id) {
                                    "g-target-dmt2" -> {
                                        val updates = buildList {
                                            t("DMT2 Dewasa", "Glukosa", "Puasa")?.let {
                                                add(it.copy(batasBawah = values["puasaMin"]!!.toDouble(), batasAtas = values["puasaMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT2 Dewasa", "Glukosa", "2 jam PP")?.let {
                                                add(it.copy(batasAtas = values["ppMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT2 Dewasa", "HbA1c", "Umum")?.let {
                                                add(it.copy(batasAtas = values["hba1cMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                        }
                                        viewModel.ubahGrupTarget(updates)
                                    }
                                    "g-target-dmt2-anak" -> {
                                        val updates = buildList {
                                            t("DMT2 Anak/Remaja", "Glukosa", "Puasa")?.let {
                                                add(it.copy(batasBawah = values["puasaMin"]!!.toDouble(), batasAtas = values["puasaMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT2 Anak/Remaja", "HbA1c", "Umum")?.let {
                                                add(it.copy(batasAtas = values["hba1cMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                        }
                                        viewModel.ubahGrupTarget(updates)
                                    }
                                    "g-target-dmt1-anak" -> {
                                        val updates = buildList {
                                            t("DMT1 Anak/Remaja", "Glukosa", "Sebelum makan")?.let {
                                                add(it.copy(batasBawah = values["preMin"]!!.toDouble(), batasAtas = values["preMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT1 Anak/Remaja", "Glukosa", "Sesudah makan")?.let {
                                                add(it.copy(batasBawah = values["ppMin"]!!.toDouble(), batasAtas = values["ppMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT1 Anak/Remaja", "Glukosa", "Sebelum tidur")?.let {
                                                add(it.copy(batasBawah = values["tidurMin"]!!.toDouble(), batasAtas = values["tidurMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT1 Anak/Remaja", "HbA1c", "Umum")?.let {
                                                add(it.copy(batasAtas = values["hba1cMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                        }
                                        viewModel.ubahGrupTarget(updates)
                                    }
                                    "g-target-dmt1-dewasa" -> {
                                        val updates = buildList {
                                            t("DMT1 Dewasa", "Glukosa", "Puasa")?.let {
                                                add(it.copy(batasBawah = values["puasaMin"]!!.toDouble(), batasAtas = values["puasaMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT1 Dewasa", "Glukosa", "2 jam PP")?.let {
                                                add(it.copy(batasAtas = values["ppMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("DMT1 Dewasa", "HbA1c", "Umum")?.let {
                                                add(it.copy(batasAtas = values["hba1cMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                        }
                                        viewModel.ubahGrupTarget(updates)
                                    }
                                    "g-target-dmg" -> {
                                        val updates = buildList {
                                            t("Gestasional (DMG)", "Glukosa", "Puasa")?.let {
                                                add(it.copy(batasAtas = values["puasaMax"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("Gestasional (DMG)", "Glukosa", "1 jam PP")?.let {
                                                add(it.copy(batasAtas = values["pp1Max"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                            t("Gestasional (DMG)", "Glukosa", "2 jam PP")?.let {
                                                add(it.copy(batasAtas = values["pp2Max"]!!.toDouble(), sumberPedoman = src, catatanPerubahan = rsn))
                                            }
                                        }
                                        viewModel.ubahGrupTarget(updates)
                                    }
                                    "g-metformin-30" -> rulesMap["R4"]?.let {
                                        viewModel.ubahAturanPeringatan(it.copy(parameterAmbang = values["egfrCrit"]!!.trim(), sumberPedoman = src, catatanPerubahan = rsn))
                                    }
                                    "g-metformin-60" -> rulesMap["R5"]?.let {
                                        viewModel.ubahAturanPeringatan(it.copy(parameterAmbang = "${values["egfrMin"]!!.trim()}|${values["egfrMax"]!!.trim()}", sumberPedoman = src, catatanPerubahan = rsn))
                                    }
                                    "g-glinid-30" -> rulesMap["R6"]?.let {
                                        viewModel.ubahAturanPeringatan(it.copy(parameterAmbang = values["egfrMin"]!!.trim(), sumberPedoman = src, catatanPerubahan = rsn))
                                    }
                                    "g-hipo" -> rulesMap["R2"]?.let {
                                        viewModel.ubahAturanPeringatan(it.copy(parameterAmbang = values["hypoMax"]!!.trim(), sumberPedoman = src, catatanPerubahan = rsn))
                                    }
                                    "g-katabolik" -> rulesMap["R9"]?.let {
                                        viewModel.ubahAturanPeringatan(it.copy(parameterAmbang = "${values["hba1cHigh"]!!.trim()}|${values["glukHigh"]!!.trim()}", sumberPedoman = src, catatanPerubahan = rsn))
                                    }
                                    else -> item.kodePeringatan?.let { kode ->
                                        rulesMap[kode]?.let { r ->
                                            viewModel.ubahAturanPeringatan(r.copy(sumberPedoman = src, catatanPerubahan = rsn))
                                        }
                                    }
                                }
                                editingItem = null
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

    val isDokter = authState.akunAktif?.role != "PAKAR"
    val pendingPaket = uiState.paketPembaruanTertunda

    Scaffold(
        containerColor = Slate50,
        topBar = {
            GlucoMedTopBar(
                judul = "Pengaturan",
                teksKiri = "← Beranda",
                onKiri = onKeBeranda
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
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

                Surface(
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Versi Aturan Klinis Lokal",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate800
                            )
                            Surface(
                                color = Emerald50,
                                border = BorderStroke(1.dp, Emerald200),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = uiState.versiAturanLokal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald700,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Pembaruan aturan disinkronkan secara otomatis dari Pakar saat perangkat terhubung ke internet tanpa konfigurasi manual.",
                            fontSize = 11.sp,
                            color = Slate500,
                            lineHeight = 16.sp
                        )
                        if (isDokter && pendingPaket != null) {
                            PrimaryButton(
                                text = "Tinjau & Terapkan Pembaruan (${pendingPaket.versi})",
                                onClick = { pengaturanVm.bukaKembaliPembaruanTertunda() },
                                height = 42.dp,
                                fontSize = 12.sp
                            )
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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cadangan Data Lokal (Storage Access Framework)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate800
                        )
                        Text(
                            text = "Simpan atau pulihkan berkas cadangan akun lokal dan data pasien langsung di penyimpanan perangkat Anda.",
                            fontSize = 11.sp,
                            color = Slate500,
                            lineHeight = 16.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryOutlinedButton(
                                text = "Cadangkan Data",
                                onClick = {
                                    backupLauncher.launch("GlucoMed_Backup_Lokal_${uiState.versiAturanLokal}.json")
                                },
                                containerColor = Slate50,
                                fontSize = 12.sp,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryOutlinedButton(
                                text = "Pulihkan Data",
                                onClick = {
                                    restoreLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                containerColor = Slate50,
                                fontSize = 12.sp,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }


                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TintedTealButton(
                        text = "Kunci Layar (PIN 6 Digit)",
                        onClick = onKunciPin,
                        height = 48.dp,
                        fontSize = 14.sp
                    )
                    SecondaryOutlinedButton(
                        text = "Logout",
                        onClick = { authVm.logout() },
                        height = 48.dp,
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DangerSolidButton(
                        text = "Atur Ulang Aplikasi",
                        onClick = { tampilKonfirmasiReset = true },
                        height = 48.dp,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "GlucoMed v1.0.0 — Pendukung Keputusan Klinis Diabetes",
                fontSize = 11.sp,
                color = Slate400,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    DialogCadanganDanPembaruan(pengaturanVm = pengaturanVm, akunAktif = authState.akunAktif)

    if (tampilKonfirmasiReset) {
        Dialog(
            onDismissRequest = { tampilKonfirmasiReset = false },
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
                        text = "Hapus Seluruh Data Lokal?",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MerahKritis
                    )
                    Text(
                        text = "Tindakan ini akan menghapus permanen seluruh akun, data pasien, dan riwayat kunjungan di perangkat ini. Pastikan Anda sudah mencadangkan data (.json) jika diperlukan.",
                        fontSize = 12.sp,
                        color = Slate600,
                        lineHeight = 18.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryOutlinedButton(
                            text = "Batal",
                            onClick = { tampilKonfirmasiReset = false },
                            height = 42.dp,
                            fontSize = 12.sp,
                            textColor = Slate700,
                            modifier = Modifier.weight(1f)
                        )
                        DangerSolidButton(
                            text = "Ya, Hapus Semua",
                            onClick = {
                                tampilKonfirmasiReset = false
                                authVm.aturUlangAplikasi()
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
