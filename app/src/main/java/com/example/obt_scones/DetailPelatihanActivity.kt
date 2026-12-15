package com.example.obt_scones

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.databinding.ActivityDetailPelatihanBinding
import com.example.obt_scones.model.PelatihanModel
import com.example.obt_scones.utils.StatusPelatihan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Halaman Detail Pelatihan.
 * Data diambil ulang dari Supabase setiap halaman tampil (onResume),
 * sehingga perubahan dari halaman Edit langsung terlihat.
 */
class DetailPelatihanActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "EXTRA_ID"
    }

    private lateinit var binding: ActivityDetailPelatihanBinding
    private var pelatihanId: Long = -1
    private var current: PelatihanModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDetailPelatihanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        pelatihanId = intent.getLongExtra(EXTRA_ID, -1)
        if (pelatihanId == -1L) {
            finish()
            return
        }

        binding.btnEditPelatihan.setOnClickListener { bukaFormEdit() }
    }

    override fun onResume() {
        super.onResume()
        if (pelatihanId != -1L) loadDetail()
    }

    private fun loadDetail() {
        binding.progressDetail.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    SupabaseClient.apiService.getPelatihanById("eq.$pelatihanId")
                }
                val data = response.body()?.firstOrNull()
                when {
                    !response.isSuccessful ->
                        Toast.makeText(this@DetailPelatihanActivity, "Gagal memuat detail", Toast.LENGTH_SHORT).show()
                    data == null -> {
                        // Data sudah dihapus dari halaman Edit
                        Toast.makeText(this@DetailPelatihanActivity, "Data pelatihan tidak ditemukan", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    else -> tampilkan(data)
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailPelatihanActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressDetail.visibility = View.GONE
            }
        }
    }

    private fun tampilkan(data: PelatihanModel) {
        current = data
        binding.tvNamaPelatihan.text = data.nama_pelatihan ?: "Pelatihan"
        binding.tvJurusanPelatihan.text = data.jurusan ?: "Umum"
        binding.tvStatusPelatihan.text = StatusPelatihan.of(data).label
        binding.tvJenis.text = data.jenis_pelatihan ?: "-"
        binding.tvKuota.text = "${data.kuota ?: 0} peserta"
        binding.tvTanggalMulai.text = formatTanggal(data.tanggal_mulai)
        binding.tvTanggalSelesai.text = formatTanggal(data.tanggal_selesai)
        binding.tvDurasi.text = hitungDurasi(data.tanggal_mulai, data.tanggal_selesai)
        binding.tvDeskripsi.text = data.deskripsi?.ifBlank { null } ?: "Belum ada deskripsi."
    }

    private fun bukaFormEdit() {
        val data = current ?: return
        val intent = Intent(this, FormPelatihanActivity::class.java).apply {
            putExtra("EXTRA_ID", data.id ?: -1L)
            putExtra("EXTRA_NAMA", data.nama_pelatihan ?: "")
            putExtra("EXTRA_JENIS", data.jenis_pelatihan ?: "")
            putExtra("EXTRA_JURUSAN", data.jurusan ?: "")
            putExtra("EXTRA_DESKRIPSI", data.deskripsi ?: "")
            putExtra("EXTRA_KUOTA", data.kuota ?: 20)
            putExtra("EXTRA_TANGGALMULAI", data.tanggal_mulai ?: "")
            putExtra("EXTRA_TANGGALSELESAI", data.tanggal_selesai ?: "")
        }
        startActivity(intent)
    }

    /** "2026-01-05" -> "05 Januari 2026" */
    private fun formatTanggal(value: String?): String {
        if (value.isNullOrBlank()) return "-"
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value.take(10))
            SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(date!!)
        } catch (e: Exception) {
            value
        }
    }

    private fun hitungDurasi(mulai: String?, selesai: String?): String {
        if (mulai.isNullOrBlank() || selesai.isNullOrBlank()) return "-"
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val selisih = fmt.parse(selesai.take(10))!!.time - fmt.parse(mulai.take(10))!!.time
            "${TimeUnit.MILLISECONDS.toDays(selisih) + 1} hari"
        } catch (e: Exception) {
            "-"
        }
    }
}
