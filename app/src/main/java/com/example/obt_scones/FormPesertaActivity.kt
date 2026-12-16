package com.example.obt_scones

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.databinding.ActivityFormPesertaBinding
import com.example.obt_scones.model.PelatihanModel
import com.example.obt_scones.model.TenagaKerjaModel
import com.example.obt_scones.utils.StatusPeserta
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Form Peserta (tambah / edit / hapus).
 * Tenaga kerja dan pelatihan dipilih lewat Spinner yang datanya diambil dari Supabase,
 * sama seperti form "Tambah Peserta" di web Project_BPF.
 */
class FormPesertaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "EXTRA_ID"
        const val EXTRA_TENAGA_KERJA_ID = "EXTRA_TENAGA_KERJA_ID"
        const val EXTRA_PELATIHAN_ID = "EXTRA_PELATIHAN_ID"
        const val EXTRA_STATUS = "EXTRA_STATUS"
        const val EXTRA_NILAI = "EXTRA_NILAI"
    }

    private lateinit var binding: ActivityFormPesertaBinding
    private var recordId: Long = -1
    private val isEditMode get() = recordId != -1L

    private var daftarTenagaKerja: List<TenagaKerjaModel> = emptyList()
    private var daftarPelatihan: List<PelatihanModel> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityFormPesertaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        recordId = intent.getLongExtra(EXTRA_ID, -1)

        // Spinner status: Aktif / Lulus / Tidak Lulus
        binding.spinnerStatus.adapter = spinnerAdapter(StatusPeserta.entries.map { it.label })

        binding.etNilai.doAfterTextChanged { updateGrade() }

        if (isEditMode) {
            binding.tvFormTitle.text = "Edit Peserta"
            binding.tvFormSub.text = "Ubah status dan nilai peserta"
            binding.btnDeletePeserta.visibility = View.VISIBLE
            val status = StatusPeserta.from(intent.getStringExtra(EXTRA_STATUS))
            binding.spinnerStatus.setSelection(StatusPeserta.entries.indexOf(status))
            val nilai = intent.getIntExtra(EXTRA_NILAI, -1)
            if (nilai >= 0) binding.etNilai.setText(nilai.toString())
        }
        updateGrade()

        binding.btnSavePeserta.setOnClickListener { simpan() }
        binding.btnDeletePeserta.setOnClickListener { konfirmasiHapus() }

        loadPilihan()
    }

    private fun spinnerAdapter(items: List<String>) =
        ArrayAdapter(this, R.layout.item_spinner, items).apply {
            setDropDownViewResource(R.layout.item_spinner)
        }

    /** Mengambil daftar tenaga kerja & pelatihan secara bersamaan untuk mengisi Spinner */
    private fun loadPilihan() {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val (tkResponse, pelResponse) = withContext(Dispatchers.IO) {
                    val tk = async { SupabaseClient.apiService.getTenagaKerja() }
                    val pel = async { SupabaseClient.apiService.getPelatihan() }
                    tk.await() to pel.await()
                }
                daftarTenagaKerja = tkResponse.body().orEmpty().sortedBy { it.nama ?: "" }
                daftarPelatihan = pelResponse.body().orEmpty().sortedBy { it.nama_pelatihan ?: "" }

                binding.spinnerTenagaKerja.adapter = spinnerAdapter(
                    daftarTenagaKerja.map { "${it.nama ?: "Tanpa Nama"} — ${it.nik ?: "-"}" }
                )
                binding.spinnerPelatihan.adapter = spinnerAdapter(
                    daftarPelatihan.map { it.nama_pelatihan ?: "Pelatihan" }
                )

                if (isEditMode) {
                    val tkId = intent.getLongExtra(EXTRA_TENAGA_KERJA_ID, -1)
                    val pelId = intent.getLongExtra(EXTRA_PELATIHAN_ID, -1)
                    daftarTenagaKerja.indexOfFirst { it.id == tkId }
                        .takeIf { it >= 0 }?.let { binding.spinnerTenagaKerja.setSelection(it) }
                    daftarPelatihan.indexOfFirst { it.id == pelId }
                        .takeIf { it >= 0 }?.let { binding.spinnerPelatihan.setSelection(it) }
                }

                if (daftarTenagaKerja.isEmpty() || daftarPelatihan.isEmpty()) {
                    Toast.makeText(
                        this@FormPesertaActivity,
                        "Tambahkan data Tenaga Kerja dan Pelatihan terlebih dahulu",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@FormPesertaActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                setLoading(false)
            }
        }
    }

    private fun updateGrade() {
        val nilai = binding.etNilai.text.toString().toIntOrNull()
        binding.tvGradePreview.text = "Grade: ${StatusPeserta.grade(nilai?.takeIf { it in 0..100 }) ?: "-"}"
    }

    private fun simpan() {
        val tenagaKerja = daftarTenagaKerja.getOrNull(binding.spinnerTenagaKerja.selectedItemPosition)
        val pelatihan = daftarPelatihan.getOrNull(binding.spinnerPelatihan.selectedItemPosition)
        if (tenagaKerja?.id == null || pelatihan?.id == null) {
            Toast.makeText(this, "Pilih tenaga kerja dan pelatihan terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }

        val nilaiText = binding.etNilai.text.toString().trim()
        val nilai = nilaiText.toIntOrNull()
        if (nilaiText.isNotEmpty() && (nilai == null || nilai !in 0..100)) {
            binding.etNilai.error = "Nilai harus angka 0–100"
            return
        }

        val status = StatusPeserta.entries[binding.spinnerStatus.selectedItemPosition]
        val body = SupabaseClient.jsonBody(
            mapOf(
                "tenaga_kerja_id" to tenagaKerja.id,
                "pelatihan_id" to pelatihan.id,
                "status_peserta" to status.value,
                "nilai" to nilai
            )
        )

        setLoading(true)
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    if (isEditMode) SupabaseClient.apiService.updatePesertaPelatihan("eq.$recordId", body)
                    else SupabaseClient.apiService.insertPesertaPelatihan(body)
                }
                val errorBody = if (response.isSuccessful) null
                else withContext(Dispatchers.IO) { response.errorBody()?.string() }

                when {
                    response.isSuccessful -> {
                        val pesan = if (isEditMode) "Data peserta diperbarui!" else "Peserta berhasil didaftarkan!"
                        Toast.makeText(this@FormPesertaActivity, pesan, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    // 23505 = melanggar unique (tenaga_kerja_id, pelatihan_id)
                    errorBody?.contains("23505") == true -> Toast.makeText(
                        this@FormPesertaActivity,
                        "${tenagaKerja.nama} sudah terdaftar di pelatihan ini",
                        Toast.LENGTH_LONG
                    ).show()
                    else -> Toast.makeText(this@FormPesertaActivity, "Gagal menyimpan data peserta", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@FormPesertaActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                setLoading(false)
            }
        }
    }

    // Dialog konfirmasi sebelum data benar-benar dihapus
    private fun konfirmasiHapus() {
        val nama = daftarTenagaKerja.getOrNull(binding.spinnerTenagaKerja.selectedItemPosition)?.nama ?: "peserta ini"
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Peserta?")
            .setMessage("\"$nama\" akan dikeluarkan dari pelatihan. Data tenaga kerjanya tetap ada.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ -> hapus() }
            .show()
    }

    private fun hapus() {
        setLoading(true)
        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    SupabaseClient.apiService.deletePesertaPelatihan("eq.$recordId")
                }
                if (response.isSuccessful) {
                    Toast.makeText(this@FormPesertaActivity, "Peserta berhasil dihapus", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@FormPesertaActivity, "Gagal menghapus peserta", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@FormPesertaActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressForm.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSavePeserta.isEnabled = !loading
        binding.btnDeletePeserta.isEnabled = !loading
    }
}
