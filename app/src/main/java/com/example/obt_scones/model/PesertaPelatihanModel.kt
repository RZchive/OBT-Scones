package com.example.obt_scones.model

/**
 * Tabel peserta_pelatihan: mendaftarkan satu tenaga kerja ke satu pelatihan.
 * Field tenaga_kerja & pelatihan diisi otomatis oleh Supabase lewat
 * select=*,tenaga_kerja(*),pelatihan(*) (relasi foreign key).
 */
data class PesertaPelatihanModel(
    val id: Long? = null,
    val tenaga_kerja_id: Long? = null,
    val pelatihan_id: Long? = null,
    val status_peserta: String? = "aktif",
    val nilai: Int? = null,
    val foto: String? = null,
    val created_at: String? = null,
    val tenaga_kerja: TenagaKerjaModel? = null,
    val pelatihan: PelatihanModel? = null
)
