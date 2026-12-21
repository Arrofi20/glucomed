package com.group2.glucomed.domain.model

import org.json.JSONObject

data class TargetIndividual(
    val aktif: Boolean = true,
    val parameter: String, // "HbA1c" atau "Glukosa"
    val jenisWaktu: String? = null,
    val batasBawah: Double? = null,
    val batasAtas: Double,
    val alasanKlinis: String
) {
    fun toJson(): String {
        fun esc(s: String): String = s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
        val jw = esc(jenisWaktu ?: "")
        val bb = batasBawah?.toString() ?: "null"
        return """{"aktif":$aktif,"parameter":"${esc(parameter)}","jenisWaktu":"$jw","batasBawah":$bb,"batasAtas":$batasAtas,"alasanKlinis":"${esc(alasanKlinis)}"}"""
    }

    companion object {
        fun fromJson(raw: String?): TargetIndividual? {
            if (raw.isNullOrBlank()) return null
            val fromAndroid = runCatching {
                val obj = JSONObject(raw)
                TargetIndividual(
                    aktif = obj.optBoolean("aktif", true),
                    parameter = obj.getString("parameter"),
                    jenisWaktu = obj.optString("jenisWaktu").takeIf { it.isNotBlank() },
                    batasBawah = if (obj.isNull("batasBawah")) null else obj.getDouble("batasBawah"),
                    batasAtas = obj.getDouble("batasAtas"),
                    alasanKlinis = obj.getString("alasanKlinis")
                )
            }.getOrNull()
            if (fromAndroid != null) return fromAndroid

            return runCatching {
                fun strVal(key: String): String? {
                    val m = Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""").find(raw) ?: return null
                    return m.groupValues[1]
                        .replace("\\\"", "\"")
                        .replace("\\\\", "\\")
                        .replace("\\n", "\n")
                }
                fun numVal(key: String): Double? {
                    val m = Regex(""""$key"\s*:\s*(null|-?\d+(?:\.\d+)?)""").find(raw) ?: return null
                    return if (m.groupValues[1] == "null") null else m.groupValues[1].toDouble()
                }
                val aktifVal = Regex(""""aktif"\s*:\s*(true|false)""").find(raw)?.groupValues?.get(1)?.toBoolean() ?: true
                TargetIndividual(
                    aktif = aktifVal,
                    parameter = strVal("parameter") ?: return null,
                    jenisWaktu = strVal("jenisWaktu")?.takeIf { it.isNotBlank() },
                    batasBawah = numVal("batasBawah"),
                    batasAtas = numVal("batasAtas") ?: return null,
                    alasanKlinis = strVal("alasanKlinis") ?: ""
                )
            }.getOrNull()
        }
    }
}

data class HasilPeringatan(
    val kodeAturan: String, // R1 - R11
    val namaPeringatan: String,
    val tingkatPrioritas: TingkatPrioritas,
    val ringkasan: String,
    val detailKlinis: String,
    val sumberPedoman: String,
    val versiAturan: String = "v1.0.0"
)

data class StatusPenilaianWaktu(
    val dinilai: Boolean,
    val keteranganTarget: String
)

data class GolonganObat(
    val id: String,
    val namaGolongan: String,
    val aktifBawaan: Boolean,
    val daftarObat: List<String>
)

object MasterObatDiabetes {
    val sembilanGolongan: List<GolonganObat> = listOf(
        GolonganObat("biguanid", "Biguanid", true, listOf("Metformin")),
        GolonganObat("sulfonilurea", "Sulfonilurea", true, listOf("Glimepirid", "Glibenklamid", "Gliklazid", "Glikuidon", "Glipizid")),
        GolonganObat("glinid", "Glinid", false, listOf("Repaglinid", "Nateglinid")),
        GolonganObat("tzd", "Tiazolidindion", true, listOf("Pioglitazon")),
        GolonganObat("agi", "Penghambat Alfa-Glukosidase", true, listOf("Akarbosa")),
        GolonganObat("dpp4", "Penghambat DPP-4", true, listOf("Sitagliptin", "Vildagliptin", "Linagliptin", "Saksagliptin", "Alogliptin")),
        GolonganObat("sglt2", "Penghambat SGLT2", true, listOf("Dapagliflozin", "Empagliflozin", "Kanagliflozin")),
        GolonganObat("glp1", "Agonis GLP-1", true, listOf("Liraglutid", "Dulaglutid", "Semaglutid")),
        GolonganObat(
            "insulin",
            "Insulin",
            true,
            listOf(
                "Insulin Kerja Cepat (Aspart/Glulisin/Lispro)",
                "Insulin Kerja Pendek (Reguler)",
                "Insulin Kerja Menengah (NPH)",
                "Insulin Basal Analog (Glargine/Detemir/Degludec)",
                "Insulin Campuran"
            )
        )
    )
}
