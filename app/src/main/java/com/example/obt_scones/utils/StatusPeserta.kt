package com.example.obt_scones.utils

import com.example.obt_scones.R

/** Status keikutsertaan peserta, sama seperti pilihan di web Project_BPF. */
enum class StatusPeserta(val value: String, val label: String, val textColor: Int, val bgColor: Int) {
    AKTIF("aktif", "Aktif", R.color.primary_sky_blue, R.color.chip_background),
    LULUS("lulus", "Lulus", R.color.status_success, R.color.status_success_bg),
    TIDAK_LULUS("tidak_lulus", "Tidak Lulus", R.color.status_error, R.color.status_error_bg);

    companion object {
        fun from(value: String?): StatusPeserta = entries.firstOrNull { it.value == value } ?: AKTIF

        /** Grade sama seperti web: A >= 90, B >= 75, C >= 60, selain itu D */
        fun grade(nilai: Int?): String? = when {
            nilai == null -> null
            nilai >= 90 -> "A"
            nilai >= 75 -> "B"
            nilai >= 60 -> "C"
            else -> "D"
        }

        fun teksNilai(nilai: Int?): String =
            if (nilai == null) "Belum dinilai" else "$nilai (${grade(nilai)})"
    }
}
