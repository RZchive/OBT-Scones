package com.example.obt_scones

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.obt_scones.auth.LoginActivity
import com.example.obt_scones.databinding.ActivityPengaturanBinding
import com.example.obt_scones.utils.ThemeHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Halaman Pengaturan.
 * Komponen ListView + ArrayAdapter custom untuk menampilkan daftar menu.
 */
class PengaturanActivity : AppCompatActivity() {

    /** Satu baris menu di ListView */
    data class MenuPengaturan(
        val id: String,
        val judul: String,
        val keterangan: String,
        val icon: Int
    )

    private lateinit var binding: ActivityPengaturanBinding
    private lateinit var adapter: MenuAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPengaturanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val email = getSharedPreferences("SiManDatPrefs", MODE_PRIVATE).getString("userEmail", "-")
        binding.tvHeader.text = "Masuk sebagai $email"

        adapter = MenuAdapter(this, buatMenu())
        binding.lvPengaturan.adapter = adapter
        binding.lvPengaturan.setOnItemClickListener { _, _, position, _ ->
            when (adapter.getItem(position)?.id) {
                "tema" -> pilihTema()
                "faq" -> startActivity(Intent(this, FaqActivity::class.java))
                "cache" -> hapusCache()
                "tentang" -> tampilkanTentang()
                "keluar" -> konfirmasiKeluar()
            }
        }
    }

    private fun buatMenu() = listOf(
        MenuPengaturan("tema", "Tema Tampilan", ThemeHelper.getLabel(this), android.R.drawable.ic_menu_view),
        MenuPengaturan("faq", "Bantuan & FAQ", "Pertanyaan yang sering diajukan", android.R.drawable.ic_menu_help),
        MenuPengaturan("cache", "Hapus Cache Gambar", "Kosongkan foto yang tersimpan sementara", android.R.drawable.ic_menu_delete),
        MenuPengaturan("tentang", "Tentang Aplikasi", "Versi ${versiAplikasi()}", android.R.drawable.ic_menu_info_details),
        MenuPengaturan("keluar", "Keluar Akun", "Logout dari aplikasi", android.R.drawable.ic_lock_power_off)
    )

    private fun pilihTema() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Pilih Tema")
            .setSingleChoiceItems(ThemeHelper.OPSI, ThemeHelper.getSelectedIndex(this)) { dialog, which ->
                dialog.dismiss()
                // Activity akan dibuat ulang otomatis oleh AppCompatDelegate
                ThemeHelper.setByIndex(this, which)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun hapusCache() {
        Glide.get(this).clearMemory()
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { Glide.get(this@PengaturanActivity).clearDiskCache() }
            Toast.makeText(this@PengaturanActivity, "Cache gambar berhasil dihapus", Toast.LENGTH_SHORT).show()
        }
    }

    private fun tampilkanTentang() {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.app_name))
            .setMessage(
                "Versi ${versiAplikasi()}\n\n" +
                    "Aplikasi mobile SiManDat Disnakertrans untuk LPK: mengelola data " +
                    "tenaga kerja, pelatihan, dan peserta pelatihan yang terhubung ke Supabase."
            )
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun konfirmasiKeluar() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Keluar Akun?")
            .setMessage("Kamu perlu login lagi untuk menggunakan aplikasi.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluar") { _, _ ->
                getSharedPreferences("SiManDatPrefs", MODE_PRIVATE).edit().putBoolean("isLogin", false).apply()
                val intent = Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
            }
            .show()
    }

    private fun versiAplikasi(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) {
        "1.0"
    }

    /** ArrayAdapter custom: mengisi item_pengaturan.xml untuk setiap menu */
    class MenuAdapter(context: Context, items: List<MenuPengaturan>) :
        ArrayAdapter<MenuPengaturan>(context, 0, items) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context)
                .inflate(R.layout.item_pengaturan, parent, false)
            val item = getItem(position)!!
            view.findViewById<TextView>(R.id.tvJudulPengaturan).text = item.judul
            view.findViewById<TextView>(R.id.tvKeteranganPengaturan).text = item.keterangan
            view.findViewById<ImageView>(R.id.ivIconPengaturan).setImageResource(item.icon)
            return view
        }
    }
}
