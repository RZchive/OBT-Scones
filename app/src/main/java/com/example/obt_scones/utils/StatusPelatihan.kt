package com.example.obt_scones.utils

import com.example.obt_scones.model.PelatihanModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Status pelatihan dihitung dari tanggal mulai & selesai.
 * Dipakai oleh TabLayout di halaman Pelatihan dan oleh halaman Detail Pelatihan.
 */
enum class StatusPelatihan(val label: String) {
    SEMUA("Semua"),
    AKAN_DATANG("Akan Datang"),
    BERLANGSUNG("Berlangsung"),
    SELESAI("Selesai"),
    BELUM_DIJADWALKAN("Belum Dijadwalkan");

    companion object {
        /** Urutan tab di halaman Pelatihan */
        val TABS = listOf(SEMUA, AKAN_DATANG, BERLANGSUNG, SELESAI)

        fun hariIni(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        /**
         * Tanggal disimpan dengan format "yyyy-MM-dd", sehingga bisa dibandingkan
         * langsung sebagai teks (contoh: "2026-01-05" < "2026-02-01").
         */
        fun of(item: PelatihanModel, today: String = hariIni()): StatusPelatihan {
            val mulai = item.tanggal_mulai?.take(10)?.ifBlank { null }
            val selesai = item.tanggal_selesai?.take(10)?.ifBlank { null }
            return when {
                mulai == null && selesai == null -> BELUM_DIJADWALKAN
                mulai != null && today < mulai -> AKAN_DATANG
                selesai != null && today > selesai -> SELESAI
                else -> BERLANGSUNG
            }
        }
    }
}
