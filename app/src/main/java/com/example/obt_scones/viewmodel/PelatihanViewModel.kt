package com.example.obt_scones.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.model.PelatihanModel
import com.example.obt_scones.utils.StatusPelatihan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State Management halaman Pelatihan (ViewModel + LiveData).
 * Data tetap tersimpan walau layar diputar, dan Activity hanya "mengamati" (observe) perubahan.
 */
class PelatihanViewModel : ViewModel() {

    private val semuaPelatihan = MutableLiveData<List<PelatihanModel>>(emptyList())
    private val filter = MutableLiveData(StatusPelatihan.SEMUA)

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    /** Daftar yang ditampilkan = semua data yang sudah difilter sesuai tab aktif */
    val pelatihanTampil: LiveData<List<PelatihanModel>> = MediatorLiveData<List<PelatihanModel>>().apply {
        val update = {
            val data = semuaPelatihan.value.orEmpty()
            val status = filter.value ?: StatusPelatihan.SEMUA
            value = if (status == StatusPelatihan.SEMUA) data
            else data.filter { StatusPelatihan.of(it) == status }
        }
        addSource(semuaPelatihan) { update() }
        addSource(filter) { update() }
    }

    fun setFilter(status: StatusPelatihan) {
        if (filter.value != status) filter.value = status
    }

    fun jumlahPerStatus(status: StatusPelatihan): Int {
        val data = semuaPelatihan.value.orEmpty()
        return if (status == StatusPelatihan.SEMUA) data.size
        else data.count { StatusPelatihan.of(it) == status }
    }

    fun loadPelatihan() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = withContext(Dispatchers.IO) { SupabaseClient.apiService.getPelatihan() }
                if (response.isSuccessful) {
                    semuaPelatihan.value = response.body().orEmpty()
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Gagal memuat data pelatihan"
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
