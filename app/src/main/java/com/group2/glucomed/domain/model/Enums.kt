package com.group2.glucomed.domain.model

enum class PeranAkun {
    DOKTER,
    PAKAR
}

enum class TingkatPrioritas(val urutan: Int) {
    KRITIS(1),
    PERHATIAN(2),
    INFORMASI(3)
}

enum class StatusKelengkapanObat {
    LENGKAP,
    TIDAK_DIKETAHUI
}

enum class KondisiKatabolik {
    YA,
    TIDAK,
    TIDAK_DIKETAHUI
}

enum class TipeDiabetes(val label: String) {
    DMT2_DEWASA("DMT2 Dewasa"),
    DMT2_ANAK_REMAJA("DMT2 Anak/Remaja"),
    DMT1_ANAK_REMAJA("DMT1 Anak/Remaja"),
    DMT1_DEWASA("DMT1 Dewasa"),
    GESTASIONAL("Gestasional (DMG)");

    companion object {
        fun fromLabel(label: String): TipeDiabetes =
            entries.find { it.label.equals(label, ignoreCase = true) || it.name == label } ?: DMT2_DEWASA
    }
}

enum class JenisWaktuGlukosa(val label: String) {
    PUASA("Puasa"),
    SEBELUM_MAKAN("Sebelum makan"),
    SATU_JAM_PP("1 jam PP"),
    DUA_JAM_PP("2 jam PP"),
    SEBELUM_TIDUR("Sebelum tidur"),
    SEWAKTU("Sewaktu");

    companion object {
        fun fromLabel(label: String): JenisWaktuGlukosa =
            entries.find { it.label.equals(label, ignoreCase = true) || it.name == label } ?: PUASA
    }
}
