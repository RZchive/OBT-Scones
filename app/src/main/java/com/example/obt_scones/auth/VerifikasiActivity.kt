package com.example.obt_scones.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.databinding.ActivityVerifikasiBinding
import com.example.obt_scones.model.UserModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mindrot.jbcrypt.BCrypt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Halaman Verifikasi: menampilkan data dari RegisterActivity untuk dicek ulang.
 * Data baru disimpan ke Supabase setelah pengguna menekan "Konfirmasi & Daftar".
 * Alur: Register -> Verifikasi -> Login
 */
class VerifikasiActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_NAMA = "EXTRA_NAMA"
        const val EXTRA_EMAIL = "EXTRA_EMAIL"
        const val EXTRA_PASSWORD = "EXTRA_PASSWORD"
    }

    private lateinit var binding: ActivityVerifikasiBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityVerifikasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val nama = intent.getStringExtra(EXTRA_NAMA).orEmpty()
        val email = intent.getStringExtra(EXTRA_EMAIL).orEmpty()
        val password = intent.getStringExtra(EXTRA_PASSWORD).orEmpty()

        binding.tvValNama.text = nama.ifEmpty { "-" }
        binding.tvValEmail.text = email.ifEmpty { "-" }
        // Password tidak ditampilkan apa adanya, hanya disamarkan
        binding.tvValPassword.text = "•".repeat(password.length).ifEmpty { "-" }

        binding.btnSubmitVerifikasi.setOnClickListener {
            if (nama.isEmpty() || email.isEmpty() || password.isEmpty()) {
                showError("Validasi Gagal: Semua inputan tidak boleh kosong!")
            } else {
                daftarkanAkun(nama, email, password)
            }
        }

        // Kembali ke halaman Register untuk mengubah data
        binding.btnKembali.setOnClickListener { finish() }

        binding.btnKeLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun daftarkanAkun(nama: String, email: String, password: String) {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val existing = withContext(Dispatchers.IO) {
                    SupabaseClient.apiService.getUsers("eq.$email")
                }
                if (existing.isSuccessful && !existing.body().isNullOrEmpty()) {
                    showError("Email sudah terdaftar, silakan login atau gunakan email lain.")
                    return@launch
                }

                // Hash password dengan BCrypt (sama seperti Hash::make() di Laravel)
                val hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt())
                val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                val newUser = UserModel(
                    nama = nama,
                    email = email,
                    password = hashedPassword,
                    role = "lpk",
                    status = "aktif",
                    created_at = now,
                    updated_at = now
                )

                val response = withContext(Dispatchers.IO) {
                    SupabaseClient.apiService.registerUser(newUser)
                }
                val errorBody = if (response.isSuccessful) null else withContext(Dispatchers.IO) {
                    response.errorBody()?.string()
                }
                when {
                    response.isSuccessful -> showSuccess()
                    // 23505 = duplicate key (email sudah ada)
                    errorBody?.contains("23505") == true ->
                        showError("Email sudah terdaftar, silakan login atau gunakan email lain.")
                    else -> showError("Gagal registrasi, coba lagi.")
                }
            } catch (e: Exception) {
                showError("Error: ${e.message}")
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressVerifikasi.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSubmitVerifikasi.isEnabled = !loading
        binding.btnKembali.isEnabled = !loading
        if (loading) binding.tvStatusValidation.visibility = View.GONE
    }

    private fun showError(message: String) {
        setLoading(false)
        binding.tvStatusValidation.text = message
        binding.tvStatusValidation.visibility = View.VISIBLE
    }

    private fun showSuccess() {
        setLoading(false)
        binding.tvStatusValidation.visibility = View.GONE
        binding.btnSubmitVerifikasi.visibility = View.GONE
        binding.btnKembali.visibility = View.GONE
        binding.layoutSuccess.visibility = View.VISIBLE
    }
}
