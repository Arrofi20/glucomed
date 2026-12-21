package com.group2.glucomed.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group2.glucomed.domain.model.MasterObatDiabetes
import com.group2.glucomed.ui.theme.*

// =============================================================================
// TOP BAR (Matching HTML white header with crisp 1dp bottom border)
// =============================================================================
@Composable
fun GlucoMedTopBar(
    judul: String,
    teksKiri: String,
    onKiri: () -> Unit,
    modifier: Modifier = Modifier,
    slotKanan: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = teksKiri,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Slate600,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onKiri)
                    .padding(vertical = 2.dp, horizontal = 2.dp)
            )
            Text(
                text = judul,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Slate900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 78.dp)
            )
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                if (slotKanan != null) slotKanan()
            }
        }
        HorizontalDivider(thickness = 1.dp, color = Slate200)
    }
}

// =============================================================================
// STATIC-LABELED INPUTS (Exact HTML layout: bold label ABOVE rounded-xl input)
// =============================================================================
@Composable
fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    readOnly: Boolean = false,
    enabled: Boolean = true,
    isBoldValue: Boolean = false,
    isTabular: Boolean = false,
    fontSize: TextUnit = 13.sp,
    labelSize: TextUnit = 12.sp,
    textAlign: TextAlign = TextAlign.Start,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    helperText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    containerColor: Color = if (readOnly) Slate100 else Color.White,
    borderColor: Color = if (readOnly) Slate200 else Slate300,
    borderWidth: Dp = 1.dp,
    verticalPadding: Dp = 11.dp,
    horizontalPadding: Dp = 14.dp,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onClickOverride: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val activeBorderColor = when {
        focused && !readOnly -> Teal700
        else -> borderColor
    }

    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = labelSize,
                fontWeight = FontWeight.SemiBold,
                color = if (readOnly) Slate600 else Slate700,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        val boxModifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(borderWidth, activeBorderColor, RoundedCornerShape(12.dp))
            .then(
                if (onClickOverride != null) Modifier.clickable(onClick = onClickOverride) else Modifier
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)

        Row(
            modifier = boxModifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = fontSize,
                        color = Slate400,
                        textAlign = textAlign,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    readOnly = readOnly || onClickOverride != null,
                    enabled = enabled && onClickOverride == null,
                    singleLine = singleLine,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = visualTransformation,
                    cursorBrush = SolidColor(TealMedisPrimary),
                    textStyle = TextStyle(
                        color = if (readOnly) Slate600 else Slate900,
                        fontSize = fontSize,
                        fontWeight = if (isBoldValue || readOnly) FontWeight.Bold else FontWeight.Normal,
                        textAlign = textAlign,
                        letterSpacing = letterSpacing,
                        fontFeatureSettings = if (isTabular) "tnum" else null
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
            if (trailingIcon != null) {
                Spacer(Modifier.width(6.dp))
                trailingIcon()
            }
        }
        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                fontSize = 11.sp,
                color = Slate500,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun LabeledPasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Masukkan kata sandi"
) {
    LabeledTextField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        keyboardType = KeyboardType.Password,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            Icon(
                imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = "Tampilkan/Sembunyikan Sandi",
                tint = Slate400,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleVisible
                    )
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabeledDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 13.sp,
    labelSize: TextUnit = 12.sp,
    verticalPadding: Dp = 11.dp
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = labelSize,
                fontWeight = FontWeight.SemiBold,
                color = Slate700,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            Row(
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(
                        1.dp,
                        if (expanded) Teal700 else Slate300,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = verticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedValue,
                    fontSize = fontSize,
                    color = Slate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Slate500,
                    modifier = Modifier.size(18.dp)
                )
            }
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(Color.White)
            ) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = opt,
                                fontSize = 13.sp,
                                fontWeight = if (opt == selectedValue) FontWeight.Bold else FontWeight.Normal,
                                color = if (opt == selectedValue) TealMedisPrimary else Slate900
                            )
                        },
                        onClick = {
                            onSelect(opt)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// =============================================================================
// BUTTONS (Consistent rounded-xl styling matching HTML)
// =============================================================================
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    fontSize: TextUnit = 14.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TealMedisPrimary,
            contentColor = Color.White,
            disabledContainerColor = Slate300,
            disabledContentColor = Slate500
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
        contentPadding = contentPadding,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, fontSize = fontSize, maxLines = 1)
    }
}

@Composable
fun SecondaryOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    fontSize: TextUnit = 13.sp,
    containerColor: Color = Color.White,
    textColor: Color = Slate800
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate300),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = textColor
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier.height(height)
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, fontSize = fontSize, maxLines = 1)
    }
}

@Composable
fun TintedTealButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    fontSize: TextUnit = 13.sp
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Teal200),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = TealMedisContainer.copy(alpha = 0.7f),
            contentColor = TealMedisPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Text(text = text, fontWeight = FontWeight.SemiBold, fontSize = fontSize)
    }
}

@Composable
fun DangerSolidButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    fontSize: TextUnit = 13.sp
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MerahKritis,
            contentColor = Color.White
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Text(text = text, fontWeight = FontWeight.SemiBold, fontSize = fontSize)
    }
}

// =============================================================================
// SEGMENTED SWITCH (Exact HTML: bg-slate-100 rounded-xl p-1, active white card)
// =============================================================================
@Composable
fun SegmentedSwitch(
    selectedIndex: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        color = Slate100,
        border = BorderStroke(1.dp, Slate200),
        shape = RoundedCornerShape(if (compact) 8.dp else 12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(if (compact) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            labels.forEachIndexed { idx, label ->
                val aktif = selectedIndex == idx
                Surface(
                    color = if (aktif) Color.White else Color.Transparent,
                    shadowElevation = if (aktif) 1.dp else 0.dp,
                    shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(idx) }
                ) {
                    Text(
                        text = label,
                        textAlign = TextAlign.Center,
                        fontSize = if (compact) 10.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (aktif) TealMedisPrimary else Slate500,
                        maxLines = 1,
                        modifier = Modifier.padding(
                            horizontal = if (compact) 8.dp else 10.dp,
                            vertical = if (compact) 4.dp else 8.dp
                        )
                    )
                }
            }
        }
    }
}

// =============================================================================
// FLOATING DARK TOAST SNACKBAR (Matches HTML bottom-4 Slate-900 toast + ✕)
// =============================================================================
@Composable
fun GlucoMedSnackbarHost(snackbarHostState: SnackbarHostState) {
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
    ) { data ->
        Surface(
            color = Slate900,
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = data.visuals.message,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "✕",
                    color = Slate400,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { data.dismiss() }
                )
            }
        }
    }
}

// =============================================================================
// REMOVABLE DRUG CHIPS (Red for Alergi, Teal for Obat Kunjungan)
// =============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectedDrugChips(
    drugs: List<String>,
    isAlergi: Boolean,
    onRemove: (String) -> Unit
) {
    if (drugs.isEmpty()) {
        Text(
            text = if (isAlergi) "Tidak ada alergi obat tercatat." else "Belum ada obat dipilih.",
            fontSize = 11.sp,
            color = Slate400,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        return
    }
    val bg = if (isAlergi) Merah50 else Teal50
    val fg = if (isAlergi) Merah800 else Teal900
    val border = if (isAlergi) Merah200 else Teal200

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        drugs.forEach { drug ->
            Surface(
                color = bg,
                border = BorderStroke(1.dp, border),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = drug,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fg
                    )
                    Text(
                        text = "✕",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        modifier = Modifier.clickable { onRemove(drug) }
                    )
                }
            }
        }
    }
}

// =============================================================================
// MODAL BOTTOM SHEET MULTI-SELECT 9 GOLONGAN OBAT (26 OBAT) + LIVE SEARCH
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrugPickerBottomSheet(
    isAlergi: Boolean,
    selectedDrugs: List<String>,
    glinidAktif: Boolean,
    onToggleDrug: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAlergi) "Pilih Riwayat Alergi Obat" else "Pilih Obat Diabetes Saat Ini",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = "9 Golongan Terapi Terstruktur (${selectedDrugs.size} dipilih)",
                        fontSize = 11.sp,
                        color = Slate500
                    )
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealMedisPrimary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Selesai", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = Slate200)

            // Search input
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                LabeledTextField(
                    label = "",
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Cari nama obat atau golongan terapi...",
                    fontSize = 12.sp,
                    verticalPadding = 9.dp,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Slate400,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            HorizontalDivider(color = Slate100)

            // Filtered drug groups
            val q = search.trim().lowercase()
            val filteredGroups = remember(q, glinidAktif) {
                MasterObatDiabetes.sembilanGolongan.mapNotNull { cls ->
                    val enabled = cls.aktifBawaan || (cls.id == "glinid" && glinidAktif)
                    val drugs = cls.daftarObat.filter { d ->
                        q.isEmpty() || d.lowercase().contains(q) || cls.namaGolongan.lowercase().contains(q)
                    }
                    if (drugs.isEmpty()) null else Triple(cls, enabled, drugs)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (filteredGroups.isEmpty()) {
                    item {
                        Text(
                            text = "Obat atau golongan terapi \"$search\" tidak ditemukan.",
                            fontSize = 12.sp,
                            color = Slate400,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp)
                        )
                    }
                } else {
                    items(filteredGroups, key = { it.first.id }) { (cls, enabled, drugs) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cls.namaGolongan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealMedisPrimary
                                )
                                if (!enabled) {
                                    Surface(
                                        color = Slate100,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "Nonaktif Bawaan",
                                            fontSize = 10.sp,
                                            color = Slate500,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            drugs.forEach { drug ->
                                val isChecked = selectedDrugs.any { it.equals(drug, ignoreCase = true) }
                                val rowBg = when {
                                    !enabled -> Slate50
                                    isChecked && isAlergi -> Merah50
                                    isChecked -> Teal50
                                    else -> Color.White
                                }
                                val rowBorder = when {
                                    !enabled -> Slate200
                                    isChecked && isAlergi -> Merah300
                                    isChecked -> Teal400
                                    else -> Slate200
                                }
                                val textColor = when {
                                    !enabled -> Slate400
                                    isChecked && isAlergi -> Merah950
                                    else -> if (isChecked) Slate900 else Slate700
                                }

                                Surface(
                                    color = rowBg,
                                    border = BorderStroke(1.dp, rowBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (enabled) Modifier.clickable { onToggleDrug(drug) } else Modifier
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = drug,
                                            fontSize = 12.sp,
                                            fontWeight = if (isChecked && enabled) FontWeight.SemiBold else FontWeight.Normal,
                                            color = textColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = null,
                                            enabled = enabled,
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = TealMedisPrimary,
                                                uncheckedColor = Slate400
                                            ),
                                            modifier = Modifier.size(20.dp)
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
}

// =============================================================================
// CLINICAL TREND LINE CHART (SVG-faithful: dashed target line + labels)
// =============================================================================
@Composable
fun GrafikTrenKlinisCanvas(
    titik: List<Pair<String, Float>>,
    targetThreshold: Float,
    isGlukosa: Boolean
) {
    val textMeasurer = rememberTextMeasurer()
    val minVal = if (isGlukosa) 50f else 5.0f
    val maxVal = if (isGlukosa) 220f else 11.0f

    if (titik.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Slate50),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Belum ada data ${if (isGlukosa) "glukosa" else "HbA1c"} untuk ditampilkan.",
                fontSize = 12.sp,
                color = Slate400
            )
        }
        return
    }

    val lastSix = titik.takeLast(6)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Slate50.copy(alpha = 0.8f))
            .border(1.dp, Slate100, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val topPad = 20.dp.toPx()
            val bottomPad = 22.dp.toPx()
            val plotH = h - topPad - bottomPad
            val hPad = 28.dp.toPx()

            fun mapY(v: Float): Float {
                val clamped = v.coerceIn(minVal, maxVal)
                val ratio = (clamped - minVal) / (maxVal - minVal)
                return (topPad + plotH) - (ratio * plotH)
            }

            // Target dashed line
            val tY = mapY(targetThreshold)
            drawLine(
                color = Teal600,
                start = Offset(12.dp.toPx(), tY),
                end = Offset(w - 12.dp.toPx(), tY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
            val thresholdStr = if (targetThreshold % 1f == 0f) targetThreshold.toInt().toString() else targetThreshold.toString()
            val thresholdLabel = if (isGlukosa) "Batas $thresholdStr" else "Batas $thresholdStr%"
            val tLabelResult = textMeasurer.measure(
                text = thresholdLabel,
                style = TextStyle(color = Teal700, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            )
            drawText(
                textLayoutResult = tLabelResult,
                topLeft = Offset(w - tLabelResult.size.width - 14.dp.toPx(), (tY - tLabelResult.size.height - 2.dp.toPx()).coerceAtLeast(2f))
            )

            // Compute coordinates
            val coords = lastSix.mapIndexed { idx, (label, value) ->
                val x = if (lastSix.size == 1) w / 2f
                else hPad + idx * ((w - hPad * 2f) / (lastSix.size - 1))
                val y = mapY(value)
                Triple(Offset(x, y), label, value)
            }

            // Polyline
            if (coords.size > 1) {
                val path = Path().apply {
                    coords.forEachIndexed { idx, (pt, _, _) ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = path,
                    color = TealMedisPrimary,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Points + Value & Date labels
            coords.forEach { (pt, dateLabel, value) ->
                drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(
                    color = TealMedisPrimary,
                    radius = 4.5.dp.toPx(),
                    center = pt,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                val valStr = if (isGlukosa && value % 1f == 0f) value.toInt().toString() else value.toString()
                val valRes = textMeasurer.measure(
                    text = valStr,
                    style = TextStyle(
                        color = Slate900,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
                drawText(
                    textLayoutResult = valRes,
                    topLeft = Offset(pt.x - valRes.size.width / 2f, (pt.y - valRes.size.height - 6.dp.toPx()).coerceAtLeast(2f))
                )

                val dRes = textMeasurer.measure(
                    text = dateLabel,
                    style = TextStyle(color = Slate500, fontSize = 8.5.sp, fontFeatureSettings = "tnum")
                )
                drawText(
                    textLayoutResult = dRes,
                    topLeft = Offset(pt.x - dRes.size.width / 2f, h - dRes.size.height - 4.dp.toPx())
                )
            }
        }
    }
}
