package com.group2.glucomed.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.group2.glucomed.data.local.entity.Akun
import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.domain.model.HasilPeringatan
import com.group2.glucomed.domain.model.StatusKelengkapanObat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EksporPdfKlinis {

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("-")
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = w
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    fun buatPdfSatuHalaman(
        context: Context,
        uri: Uri,
        dokter: Akun,
        pasien: Pasien,
        kunjunganList: List<Kunjungan>,
        peringatanList: List<HasilPeringatan>,
        versiAturan: String
    ): Result<Unit> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Portrait
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val margin = 40f
        val contentWidth = 595f - (margin * 2f)
        val fmt = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F4C5C")
            textSize = 16f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 10f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val boxBgPaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        val badgeBgPaint = Paint().apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }

        var y = 44f
        canvas.drawText("RINGKASAN KLINIS GLUCOMED", margin, y, titlePaint)
        val badgeWidth = subPaint.measureText(versiAturan) + 18f
        val badgeRect = RectF(595f - margin - badgeWidth, y - 13f, 595f - margin, y + 4f)
        canvas.drawRoundRect(badgeRect, 6f, 6f, badgeBgPaint)
        canvas.drawText(versiAturan, badgeRect.left + 9f, y - 1f, subPaint)

        y += 16f
        val namaDokter = if (!dokter.gelar.isNullOrBlank()) "${dokter.namaLengkap}, ${dokter.gelar}" else dokter.namaLengkap
        canvas.drawText("Dokter: $namaDokter • STR: ${dokter.identitasLogin}", margin, y, subPaint)
        val tglCetak = fmt.format(Date())
        canvas.drawText(tglCetak, 595f - margin - subPaint.measureText(tglCetak), y, subPaint)

        y += 12f
        canvas.drawLine(margin, y, 595f - margin, y, dividerPaint)
        y += 18f

        // Kotak Identitas Pasien
        val infoBox = RectF(margin, y - 10f, 595f - margin, y + 36f)
        canvas.drawRoundRect(infoBox, 8f, 8f, boxBgPaint)
        val col2X = margin + contentWidth / 2f
        canvas.drawText("Pasien: ${pasien.nama}", margin + 10f, y + 6f, bodyPaint)
        canvas.drawText("ID / RM: ${pasien.idPasienOtomatis}${pasien.nomorRmFaskes?.let { " / $it" } ?: ""}", col2X, y + 6f, bodyPaint)
        canvas.drawText("Tipe DM: ${pasien.tipeDiabetes}", margin + 10f, y + 24f, bodyPaint)
        val alergiText = "Alergi: ${pasien.daftarAlergiObat.ifBlank { "Tidak ada" }}"
        canvas.drawText(alergiText.take(44), col2X, y + 24f, bodyPaint)
        y += 58f

        // Obat Saat Ini
        val terbaru = kunjunganList.maxByOrNull { it.tanggal }
        val statusObat = if (terbaru?.statusKelengkapanObat == StatusKelengkapanObat.LENGKAP.name) {
            "Terkonfirmasi Lengkap"
        } else {
            "Belum Lengkap"
        }
        canvas.drawText("Obat Saat Ini ($statusObat):", margin, y, headerPaint)
        y += 15f
        val obatStr = terbaru?.daftarObatSaatIni?.ifBlank { "-" } ?: "-"
        wrapText(obatStr, bodyPaint, contentWidth).take(4).forEach { line ->
            canvas.drawText(line, margin, y, bodyPaint)
            y += 14f
        }
        y += 10f

        // Peringatan Klinis Aktif
        canvas.drawText("Peringatan Klinis Aktif (${peringatanList.size}):", margin, y, headerPaint)
        y += 15f
        if (peringatanList.isEmpty()) {
            val okPaint = Paint(bodyPaint).apply { color = Color.parseColor("#047857") }
            canvas.drawText("Tidak ada peringatan aktif.", margin, y, okPaint)
            y += 14f
        } else {
            peringatanList.take(8).forEach { p ->
                val txt = "• [${p.tingkatPrioritas.name}] ${p.namaPeringatan}"
                wrapText(txt, bodyPaint, contentWidth - 10f).forEach { line ->
                    canvas.drawText(line, margin + 6f, y, bodyPaint)
                    y += 14f
                }
            }
        }
        y += 10f

        // Riwayat Kunjungan Terakhir (Maks. 10)
        canvas.drawText("Riwayat Kunjungan Terakhir (Maks. 10):", margin, y, headerPaint)
        y += 15f
        if (kunjunganList.isEmpty()) {
            canvas.drawText("Belum ada kunjungan tercatat.", margin, y, subPaint)
        } else {
            kunjunganList.sortedBy { it.tanggal }.takeLast(10).reversed().forEach { k ->
                if (y > 800f) return@forEach
                val tgl = fmt.format(Date(k.tanggal))
                val baris = "• $tgl: Glukosa ${k.glukosaKapiler.toInt()} mg/dL (${k.jenisWaktu})" +
                        (k.hba1c?.let { ", HbA1c $it%" } ?: "") +
                        (k.egfr?.let { ", eGFR ${it.toInt()}" } ?: "")
                canvas.drawText(baris, margin + 6f, y, bodyPaint)
                y += 14f
            }
        }

        // Footer
        canvas.drawLine(margin, 804f, 595f - margin, 804f, dividerPaint)
        canvas.drawText(
            "GlucoMed — Pendukung Keputusan Klinis Diabetes (Dokumen 1 Halaman)",
            margin,
            820f,
            subPaint
        )

        doc.finishPage(page)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            doc.writeTo(out)
        } ?: throw IllegalStateException("Gagal menulis berkas PDF.")
        doc.close()
    }
}
