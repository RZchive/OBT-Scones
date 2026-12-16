package com.example.obt_scones

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.data.api.SupabaseStorage
import com.example.obt_scones.databinding.ActivityFormTenagaKerjaBinding
import com.example.obt_scones.model.TenagaKerjaModel
import com.example.obt_scones.utils.ImageUtils
import com.example.obt_scones.utils.PhotoPicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FormTenagaKerjaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormTenagaKerjaBinding
    private var isEditMode = false
    private var recordId: Long = -1

    // Pertemuan 14: foto tenaga kerja (Kamera / Galeri)
    private var existingFoto: String? = null
    private var selectedFotoUri: Uri? = null
    private val photoPicker = PhotoPicker(this, { this }) { uri ->
        selectedFotoUri = uri
        Glide.with(this).load(uri).centerCrop().into(binding.ivFoto)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityFormTenagaKerjaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // DatePicker for Tanggal Lahir
        binding.etTanggalLahir.isFocusable = false
        binding.etTanggalLahir.setOnClickListener {
            showDatePicker(binding.etTanggalLahir)
        }

        recordId = intent.getLongExtra("EXTRA_ID", -1)
        if (recordId != -1L) {
            isEditMode = true
            binding.tvFormTitle.text = "Edit Tenaga Kerja"
            binding.btnDelete.visibility = View.VISIBLE
            binding.etNik.setText(intent.getStringExtra("EXTRA_NIK"))
            binding.etNama.setText(intent.getStringExtra("EXTRA_NAMA"))
            binding.etEmail.setText(intent.getStringExtra("EXTRA_EMAIL"))
            binding.etNoHp.setText(intent.getStringExtra("EXTRA_NOHP"))
            binding.etTanggalLahir.setText(intent.getStringExtra("EXTRA_TANGGALLAHIR"))
            binding.etAlamat.setText(intent.getStringExtra("EXTRA_ALAMAT"))
            binding.etPendidikan.setText(intent.getStringExtra("EXTRA_PENDIDIKAN"))
            existingFoto = intent.getStringExtra("EXTRA_FOTO")?.ifEmpty { null }
            if (existingFoto != null) {
                Glide.with(this).load(existingFoto)
                    .placeholder(R.drawable.ic_avatar_placeholder)
                    .error(R.drawable.ic_avatar_placeholder)
                    .centerCrop()
                    .into(binding.ivFoto)
            }
        }

        binding.btnPilihFoto.setOnClickListener { photoPicker.show() }
        binding.ivFoto.setOnClickListener { photoPicker.show() }

        binding.btnSave.setOnClickListener {
            val nik = binding.etNik.text.toString().trim()
            val nama = binding.etNama.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val noHp = binding.etNoHp.text.toString().trim()
            val tanggalLahir = binding.etTanggalLahir.text.toString().trim()
            val alamat = binding.etAlamat.text.toString().trim()
            val pendidikan = binding.etPendidikan.text.toString().trim()

            if (nik.isEmpty() || nama.isEmpty()) {
                Toast.makeText(this, "NIK dan Nama wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            setLoading(true)
            lifecycleScope.launch {
                // 1. Upload foto baru (jika ada) ke Supabase Storage
                val fotoUrl = try {
                    selectedFotoUri?.let { uri ->
                        val bytes = ImageUtils.compressToJpeg(this@FormTenagaKerjaActivity, uri)
                        SupabaseStorage.uploadImage("tenaga_kerja/${nik}_${System.currentTimeMillis()}.jpg", bytes)
                    } ?: existingFoto
                } catch (e: Exception) {
                    Toast.makeText(this@FormTenagaKerjaActivity, "Gagal upload foto: ${e.message}", Toast.LENGTH_LONG).show()
                    setLoading(false)
                    return@launch
                }

                // 2. Simpan data beserta URL foto ke tabel tenaga_kerja
                val currentTimestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                val data = TenagaKerjaModel(
                    id = if (isEditMode) recordId else null,
                    nik = nik,
                    nama = nama,
                    email = email.ifEmpty { "noemail@example.com" },
                    no_hp = noHp.ifEmpty { "-" },
                    jenis_kelamin = "L",
                    tanggal_lahir = tanggalLahir.ifEmpty { null },
                    alamat = alamat.ifEmpty { "-" },
                    pendidikan_terakhir = pendidikan.ifEmpty { "-" },
                    status_pekerjaan = "Belum Bekerja",
                    foto = fotoUrl,
                    created_at = currentTimestamp,
                    updated_at = currentTimestamp
                )
                saveData(data)
            }
        }

        binding.btnDelete.setOnClickListener {
            confirmDelete()
        }
    }

    private fun showDatePicker(targetEditText: EditText) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val formattedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            targetEditText.setText(formattedDate)
        }, year, month, day).show()
    }

    private fun setLoading(loading: Boolean) {
        binding.btnSave.isEnabled = !loading
        binding.btnDelete.isEnabled = !loading
        binding.btnPilihFoto.isEnabled = !loading
        binding.btnSave.text = if (loading) "Menyimpan..." else "Simpan Data"
    }

    private suspend fun saveData(data: TenagaKerjaModel) {
        try {
            val response = withContext(Dispatchers.IO) {
                if (isEditMode) {
                    SupabaseClient.apiService.updateTenagaKerja("eq.$recordId", data)
                } else {
                    SupabaseClient.apiService.insertTenagaKerja(data)
                }
            }
            if (response.isSuccessful) {
                val pesan = if (isEditMode) "Berhasil Update Data!" else "Berhasil Menambah Data!"
                Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                val pesan = if (isEditMode) "Gagal Update Data" else "Gagal Menambah Data"
                Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
                setLoading(false)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            setLoading(false)
        }
    }

    // Dialog konfirmasi sebelum data benar-benar dihapus
    private fun confirmDelete() {
        val nama = binding.etNama.text.toString().ifBlank { "tenaga kerja ini" }
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Data Tenaga Kerja?")
            .setMessage("Data \"$nama\" akan dihapus permanen dan tidak bisa dikembalikan.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ -> deleteData() }
            .show()
    }

    private fun deleteData() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = SupabaseClient.apiService.deleteTenagaKerja("eq.$recordId")
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@FormTenagaKerjaActivity, "Berhasil Hapus Data!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@FormTenagaKerjaActivity, "Gagal Hapus Data", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@FormTenagaKerjaActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
