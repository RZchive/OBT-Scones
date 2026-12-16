package com.example.obt_scones.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.model.PesertaPelatihanModel
import com.example.obt_scones.utils.StatusPeserta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State Management tab Peserta (ViewModel + LiveData).
 * Menyimpan semua peserta, filter status (Chip) dan kata kunci pencarian.
 */
class PesertaViewModel : ViewModel() {

    private val semuaPeserta = MutableLiveData<List<PesertaPelatihanModel>>(emptyList())
    private val filterStatus = MutableLiveData<StatusPeserta?>(null) // null = semua
    private val kataKunci = MutableLiveData("")

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    val pesertaTampil: LiveData<List<PesertaPelatihanModel>> =
        MediatorLiveData<List<PesertaPelatihanModel>>().apply {
            val update = {
                val status = filterStatus.value
                val cari = kataKunci.value.orEmpty().trim()
                value = semuaPeserta.value.orEmpty().filter { p ->
                    (status == null || StatusPeserta.from(p.status_peserta) == status) &&
                        (cari.isEmpty() ||
                            (p.tenaga_kerja?.nama ?: "").contains(cari, ignoreCase = true) ||
                            (p.tenaga_kerja?.nik ?: "").contains(cari) ||
                            (p.pelatihan?.nama_pelatihan ?: "").contains(cari, ignoreCase = true))
                }
            }
            addSource(semuaPeserta) { update() }
            addSource(filterStatus) { update() }
            addSource(kataKunci) { update() }
        }

    fun setFilterStatus(status: StatusPeserta?) {
        if (filterStatus.value != status) filterStatus.value = status
    }

    fun setKataKunci(text: String) {
        if (kataKunci.value != text) kataKunci.value = text
    }

    fun totalPeserta(): Int = semuaPeserta.value.orEmpty().size

    fun jumlah(status: StatusPeserta): Int =
        semuaPeserta.value.orEmpty().count { StatusPeserta.from(it.status_peserta) == status }

    fun loadPeserta() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    SupabaseClient.apiService.getPesertaPelatihan(SupabaseClient.SELECT_PESERTA, "id.desc")
                }
                if (response.isSuccessful) {
                    semuaPeserta.value = response.body().orEmpty()
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Gagal memuat data peserta"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
