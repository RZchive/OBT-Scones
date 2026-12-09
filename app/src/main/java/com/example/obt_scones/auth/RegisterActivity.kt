package com.example.obt_scones.auth

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.databinding.ActivityRegisterBinding
import com.example.obt_scones.model.UserModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mindrot.jbcrypt.BCrypt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnRegister.setOnClickListener {
            val nama = binding.etNama.text.toString().trim()
            // Huruf kecil, sama seperti saat Login, agar akun selalu bisa login
            val email = binding.etEmail.text.toString().trim().lowercase()
            val password = binding.etPassword.text.toString().trim()

            if (nama.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty()) {
                // Hash password using BCrypt (matching Laravel Hash::make())
                val hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt())
                // Generate current timestamp matching Laravel timestamps
                val currentTimestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

                val newUser = UserModel(
                    nama = nama,
                    email = email,
                    password = hashedPassword,
                    role = "lpk",
                    status = "aktif",
                    created_at = currentTimestamp,
                    updated_at = currentTimestamp
                )

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // Cek dulu apakah email sudah dipakai akun lain
                        val existing = SupabaseClient.apiService.getUsers("eq.$email")
                        if (existing.isSuccessful && !existing.body().isNullOrEmpty()) {
                            withContext(Dispatchers.Main) {
                                binding.etEmail.error = "Email sudah terdaftar"
                                Toast.makeText(this@RegisterActivity, "Email sudah terdaftar, silakan login", Toast.LENGTH_LONG).show()
                            }
                            return@launch
                        }

                        val response = SupabaseClient.apiService.registerUser(newUser)
                        val errorBody = if (response.isSuccessful) null else response.errorBody()?.string()
                        withContext(Dispatchers.Main) {
                            when {
                                response.isSuccessful -> {
                                    Toast.makeText(this@RegisterActivity, "Registrasi Berhasil!", Toast.LENGTH_SHORT).show()
                                    finish()
                                }
                                // 23505 = duplicate key (email sudah ada)
                                errorBody?.contains("23505") == true -> {
                                    binding.etEmail.error = "Email sudah terdaftar"
                                    Toast.makeText(this@RegisterActivity, "Email sudah terdaftar, silakan login", Toast.LENGTH_LONG).show()
                                }
                                else -> {
                                    Toast.makeText(this@RegisterActivity, "Gagal Registrasi, coba lagi", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@RegisterActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else {
                Toast.makeText(this, "Semua field harus diisi!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
