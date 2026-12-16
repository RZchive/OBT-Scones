package com.example.obt_scones

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.databinding.ActivityDetailPesertaBinding
import com.example.obt_scones.model.PesertaPelatihanModel
import com.example.obt_scones.utils.StatusPeserta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Halaman Detail Peserta: menampilkan satu data peserta_pelatihan
 * beserta tenaga kerja dan pelatihan yang terhubung.
 */
class DetailPesertaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "EXTRA_ID"
    }

    private lateinit var binding: ActivityDetailPesertaBinding
    private var pesertaId: Long = -1
    private var current: PesertaPelatihanModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityDetailPesertaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        pesertaId = intent.getLongExtra(EXTRA_ID, -1)
        if (pesertaId == -1L) {
            finish()
            return
        }

        binding.btnEditPeserta.setOnClickListener { bukaFormEdit() }

        binding.btnLihatTenagaKerja.setOnClickListener {
            val id = current?.tenaga_kerja_id ?: return@setOnClickListener
            startActivity(
                Intent(this, DetailTenagaKerjaActivity::class.java)
                    .putExtra(DetailTenagaKerjaActivity.EXTRA_ID, id)
            )
        }

        binding.btnLihatPelatihan.setOnClickListener {
            val id = current?.pelatihan_id ?: return@setOnClickListener
            startActivity(
                Intent(this, DetailPelatihanActivity::class.java)
                    .putExtra(DetailPelatihanActivity.EXTRA_ID, id)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (pesertaId != -1L) loadDetail()
    }

    private fun loadDetail() {
        binding.progressDetail.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    SupabaseClient.apiService.getPesertaPelatihanById("eq.$pesertaId", SupabaseClient.SELECT_PESERTA)
                }
                val data = response.body()?.firstOrNull()
                when {
                    !response.isSuccessful ->
                        Toast.makeText(this@DetailPesertaActivity, "Gagal memuat detail", Toast.LENGTH_SHORT).show()
                    data == null -> {
                        // Data sudah dihapus dari halaman Edit
                        Toast.makeText(this@DetailPesertaActivity, "Data peserta tidak ditemukan", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    else -> tampilkan(data)
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailPesertaActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressDetail.visibility = View.GONE
            }
        }
    }

    private fun tampilkan(data: PesertaPelatihanModel) {
        current = data
        val status = StatusPeserta.from(data.status_peserta)
        val tk = data.tenaga_kerja
        val pel = data.pelatihan

        binding.tvNamaPeserta.text = tk?.nama ?: "Tanpa Nama"
        binding.tvNikPeserta.text = "NIK: ${tk?.nik ?: "-"}"
        binding.tvStatusPeserta.text = status.label
        binding.tvStatusPeserta.setTextColor(ContextCompat.getColor(this, status.textColor))
        binding.tvStatusPeserta.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(this, status.bgColor))

        Glide.with(this)
            .load(data.foto ?: tk?.foto)
            .placeholder(R.drawable.ic_avatar_placeholder)
            .error(R.drawable.ic_avatar_placeholder)
            .centerCrop()
            .into(binding.ivFotoPeserta)

        binding.tvProgram.text = pel?.nama_pelatihan ?: "-"
        binding.tvJenisProgram.text = pel?.jenis_pelatihan ?: "-"
        binding.tvJurusanProgram.text = pel?.jurusan ?: "-"
        binding.tvPeriode.text = periode(pel?.tanggal_mulai, pel?.tanggal_selesai)

        binding.tvStatusHasil.text = status.label
        binding.tvStatusHasil.setTextColor(ContextCompat.getColor(this, status.textColor))
        binding.tvNilai.text = data.nilai?.toString() ?: "Belum dinilai"
        binding.tvGrade.text = StatusPeserta.grade(data.nilai) ?: "-"
        binding.tvTerdaftar.text = formatTanggal(data.created_at)
    }

    private fun bukaFormEdit() {
        val data = current ?: return
        val intent = Intent(this, FormPesertaActivity::class.java).apply {
            putExtra(FormPesertaActivity.EXTRA_ID, data.id ?: -1L)
            putExtra(FormPesertaActivity.EXTRA_TENAGA_KERJA_ID, data.tenaga_kerja_id ?: -1L)
            putExtra(FormPesertaActivity.EXTRA_PELATIHAN_ID, data.pelatihan_id ?: -1L)
            putExtra(FormPesertaActivity.EXTRA_STATUS, data.status_peserta ?: "aktif")
            putExtra(FormPesertaActivity.EXTRA_NILAI, data.nilai ?: -1)
        }
        startActivity(intent)
    }

    private fun periode(mulai: String?, selesai: String?): String {
        if (mulai.isNullOrBlank() && selesai.isNullOrBlank()) return "-"
        return "${formatTanggal(mulai, "dd MMM yyyy")} – ${formatTanggal(selesai, "dd MMM yyyy")}"
    }

    /** "2026-01-05..." -> "05 Januari 2026" */
    private fun formatTanggal(value: String?, pola: String = "dd MMMM yyyy"): String {
        if (value.isNullOrBlank()) return "-"
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value.take(10))
            SimpleDateFormat(pola, Locale("id", "ID")).format(date!!)
        } catch (e: Exception) {
            value
        }
    }
}
