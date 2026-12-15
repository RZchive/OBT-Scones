package com.example.obt_scones

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.obt_scones.databinding.ActivityFaqBinding

/**
 * Halaman Bantuan & FAQ.
 * ListView berisi pertanyaan; ketuk satu item untuk membuka / menutup jawabannya.
 */
class FaqActivity : AppCompatActivity() {

    data class Faq(val pertanyaan: String, val jawaban: String, var terbuka: Boolean = false)

    private lateinit var binding: ActivityFaqBinding

    private val daftarFaq = listOf(
        Faq(
            "Apa itu aplikasi SiManDat?",
            "SiManDat adalah aplikasi Sistem Manajemen Data Disnakertrans untuk membantu LPK mengelola data tenaga kerja, pelatihan, dan peserta pelatihan."
        ),
        Faq(
            "Bagaimana cara menambah data pelatihan?",
            "Buka Dashboard, pilih menu Pelatihan, lalu tekan tombol \"+ Tambah Data Pelatihan\". Isi formulir dan tekan Simpan."
        ),
        Faq(
            "Bagaimana cara mengubah atau menghapus data?",
            "Ketuk data pada daftar untuk membuka halaman Detail, lalu tekan tombol Edit. Tombol Hapus tersedia di halaman Edit dan akan meminta konfirmasi terlebih dahulu."
        ),
        Faq(
            "Apa arti status pada tab Pelatihan?",
            "Status dihitung dari tanggal: \"Akan Datang\" jika belum dimulai, \"Berlangsung\" jika sedang berjalan, dan \"Selesai\" jika tanggal selesai sudah lewat."
        ),
        Faq(
            "Bagaimana cara mengganti foto profil?",
            "Buka menu Profil, ketuk foto atau ikon kamera, lalu pilih ambil dari Kamera atau Galeri."
        ),
        Faq(
            "Kenapa data tidak muncul?",
            "Pastikan perangkat terhubung ke internet karena data diambil dari server Supabase. Tarik layar ke bawah (pull-to-refresh) untuk memuat ulang."
        ),
        Faq(
            "Bagaimana cara mengaktifkan mode gelap?",
            "Buka Profil > Pengaturan > Tema Tampilan, lalu pilih Terang, Gelap, atau Ikuti Sistem."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFaqBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.tvHeader.text = "Ketuk pertanyaan untuk melihat jawabannya"

        val adapter = FaqAdapter(this, daftarFaq)
        binding.lvFaq.adapter = adapter
        binding.lvFaq.setOnItemClickListener { _, _, position, _ ->
            daftarFaq[position].terbuka = !daftarFaq[position].terbuka
            adapter.notifyDataSetChanged()
        }
    }

    class FaqAdapter(context: Context, items: List<Faq>) : ArrayAdapter<Faq>(context, 0, items) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_faq, parent, false)
            val item = getItem(position)!!
            view.findViewById<TextView>(R.id.tvPertanyaan).text = item.pertanyaan
            view.findViewById<TextView>(R.id.tvJawaban).apply {
                text = item.jawaban
                visibility = if (item.terbuka) View.VISIBLE else View.GONE
            }
            view.findViewById<TextView>(R.id.tvToggleFaq).text = if (item.terbuka) "−" else "+"
            return view
        }
    }
}
