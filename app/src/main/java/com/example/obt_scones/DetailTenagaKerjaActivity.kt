package com.example.obt_scones

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.databinding.ActivityDetailTenagaKerjaBinding
import com.example.obt_scones.model.TenagaKerjaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Halaman Detail Tenaga Kerja.
 * Tombol Telepon & Kirim Email memakai Implicit Intent untuk membuka aplikasi lain.
 */
class DetailTenagaKerjaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "EXTRA_ID"
    }

    private lateinit var binding: ActivityDetailTenagaKerjaBinding
    private var tenagaKerjaId: Long = -1
    private var current: TenagaKerjaModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDetailTenagaKerjaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tenagaKerjaId = intent.getLongExtra(EXTRA_ID, -1)
        if (tenagaKerjaId == -1L) {
            finish()
            return
        }

        binding.btnEditTenagaKerja.setOnClickListener { bukaFormEdit() }
        binding.btnTelepon.setOnClickListener { telepon() }
        binding.btnKirimEmail.setOnClickListener { kirimEmail() }
    }

    override fun onResume() {
        super.onResume()
        if (tenagaKerjaId != -1L) loadDetail()
    }

    private fun loadDetail() {
        binding.progressDetail.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    SupabaseClient.apiService.getTenagaKerjaById("eq.$tenagaKerjaId")
                }
                val data = response.body()?.firstOrNull()
                when {
                    !response.isSuccessful ->
                        Toast.makeText(this@DetailTenagaKerjaActivity, "Gagal memuat detail", Toast.LENGTH_SHORT).show()
                    data == null -> {
                        // Data sudah dihapus dari halaman Edit
                        Toast.makeText(this@DetailTenagaKerjaActivity, "Data tenaga kerja tidak ditemukan", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    else -> tampilkan(data)
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailTenagaKerjaActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressDetail.visibility = View.GONE
            }
        }
    }

    private fun tampilkan(data: TenagaKerjaModel) {
        current = data
        binding.tvNamaTenagaKerja.text = data.nama ?: "Tanpa Nama"
        binding.tvNikTenagaKerja.text = "NIK: ${data.nik ?: "-"}"
        binding.tvStatusPekerjaan.text = data.status_pekerjaan?.ifBlank { null } ?: "Belum Bekerja"
        binding.tvEmail.text = data.email?.ifBlank { null } ?: "-"
        binding.tvNoHp.text = data.no_hp?.ifBlank { null } ?: "-"
        binding.tvJenisKelamin.text = when (data.jenis_kelamin?.uppercase()) {
            "L" -> "Laki-laki"
            "P" -> "Perempuan"
            else -> data.jenis_kelamin ?: "-"
        }
        binding.tvTanggalLahir.text = data.tanggal_lahir?.ifBlank { null } ?: "-"
        binding.tvUsia.text = hitungUsia(data.tanggal_lahir)
        binding.tvPendidikan.text = data.pendidikan_terakhir?.ifBlank { null } ?: "-"
        binding.tvAlamat.text = data.alamat?.ifBlank { null } ?: "-"

        Glide.with(this)
            .load(data.foto)
            .placeholder(R.drawable.ic_avatar_placeholder)
            .error(R.drawable.ic_avatar_placeholder)
            .centerCrop()
            .into(binding.ivFotoTenagaKerja)

        binding.btnTelepon.isEnabled = !data.no_hp.isNullOrBlank()
        binding.btnKirimEmail.isEnabled = !data.email.isNullOrBlank()
    }

    private fun telepon() {
        val noHp = current?.no_hp?.ifBlank { null } ?: return
        bukaIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$noHp")))
    }

    private fun kirimEmail() {
        val email = current?.email?.ifBlank { null } ?: return
        bukaIntent(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
    }

    private fun bukaIntent(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Tidak ada aplikasi yang bisa membuka aksi ini", Toast.LENGTH_SHORT).show()
        }
    }

    private fun bukaFormEdit() {
        val data = current ?: return
        val intent = Intent(this, FormTenagaKerjaActivity::class.java).apply {
            putExtra("EXTRA_ID", data.id ?: -1L)
            putExtra("EXTRA_NIK", data.nik ?: "")
            putExtra("EXTRA_NAMA", data.nama ?: "")
            putExtra("EXTRA_EMAIL", data.email ?: "")
            putExtra("EXTRA_NOHP", data.no_hp ?: "")
            putExtra("EXTRA_TANGGALLAHIR", data.tanggal_lahir ?: "")
            putExtra("EXTRA_ALAMAT", data.alamat ?: "")
            putExtra("EXTRA_PENDIDIKAN", data.pendidikan_terakhir ?: "")
            putExtra("EXTRA_FOTO", data.foto ?: "")
        }
        startActivity(intent)
    }

    private fun hitungUsia(tanggalLahir: String?): String {
        if (tanggalLahir.isNullOrBlank()) return "-"
        return try {
            val lahir = Calendar.getInstance().apply {
                time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(tanggalLahir.take(10))!!
            }
            val now = Calendar.getInstance()
            var usia = now.get(Calendar.YEAR) - lahir.get(Calendar.YEAR)
            if (now.get(Calendar.DAY_OF_YEAR) < lahir.get(Calendar.DAY_OF_YEAR)) usia--
            "$usia tahun"
        } catch (e: Exception) {
            "-"
        }
    }
}
