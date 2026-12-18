package com.group2.glucomed.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.group2.glucomed.data.local.entity.Akun
import com.group2.glucomed.data.local.entity.Kunjungan
import com.group2.glucomed.data.local.entity.Pasien
import com.group2.glucomed.domain.model.HasilPeringatan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EksporPdfKlinis {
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

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F4C5C")
            textSize = 16f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10f
        }
        val fmt = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID"))

        var y = 44f
        canvas.drawText("RINGKASAN KLINIS GLUCOMED ($versiAturan)", 40f, y, titlePaint)
        y += 18f
        canvas.drawText("Dokter: ${dokter.namaLengkap} ${dokter.gelar ?: ""} • No. STR: ${dokter.identitasLogin}", 40f, y, bodyPaint)
        y += 24f

        canvas.drawText("Identitas Pasien", 40f, y, headerPaint)
        y += 15f
        canvas.drawText("Nama: ${pasien.nama} | ID: ${pasien.idPasienOtomatis} | No. RM: ${pasien.nomorRmFaskes ?: "-"}", 40f, y, bodyPaint)
        y += 14f
        canvas.drawText("Tipe Diabetes: ${pasien.tipeDiabetes} | Alergi Obat: ${pasien.daftarAlergiObat.ifBlank { "Tidak ada" }}", 40f, y, bodyPaint)
        y += 22f

        val terbaru = kunjunganList.lastOrNull()
        canvas.drawText("Terapi Obat Saat Ini (${terbaru?.statusKelengkapanObat ?: "TIDAK_DIKETAHUI"})", 40f, y, headerPaint)
        y += 15f
        canvas.drawText(terbaru?.daftarObatSaatIni?.ifBlank { "-" } ?: "-", 40f, y, bodyPaint)
        y += 22f

        canvas.drawText("Peringatan Pendukung Keputusan Klinis (${peringatanList.size})", 40f, y, headerPaint)
        y += 15f
        if (peringatanList.isEmpty()) {
            canvas.drawText("• Tidak ditemukan peringatan klinis aktif.", 48f, y, bodyPaint)
            y += 14f
        } else {
            peringatanList.take(6).forEach { p ->
                canvas.drawText("• [${p.tingkatPrioritas.name}] ${p.namaPeringatan} — ${p.sumberPedoman}", 48f, y, bodyPaint)
                y += 14f
            }
        }
        y += 10f

        canvas.drawText("Riwayat Kunjungan Terakhir (Maksimal 10 Kunjungan)", 40f, y, headerPaint)
        y += 15f
        kunjunganList.takeLast(10).reversed().forEach { k ->
            val tgl = fmt.format(Date(k.tanggal))
            val baris = "• $tgl | ${k.jenisWaktu}: ${k.glukosaKapiler.toInt()} mg/dL" +
                    (k.hba1c?.let { " | HbA1c: $it%" } ?: "") +
                    (k.egfr?.let { " | eGFR: ${it.toInt()}" } ?: "")
            canvas.drawText(baris, 48f, y, bodyPaint)
            y += 14f
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            doc.writeTo(out)
        } ?: throw IllegalStateException("Gagal menulis berkas PDF.")
        doc.close()
    }
}
