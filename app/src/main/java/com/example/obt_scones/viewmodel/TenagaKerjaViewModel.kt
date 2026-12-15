package com.example.obt_scones.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.model.TenagaKerjaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** State Management halaman Tenaga Kerja (ViewModel + LiveData). */
class TenagaKerjaViewModel : ViewModel() {

    private val _tenagaKerja = MutableLiveData<List<TenagaKerjaModel>>(emptyList())
    val tenagaKerja: LiveData<List<TenagaKerjaModel>> = _tenagaKerja

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    fun loadTenagaKerja() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = withContext(Dispatchers.IO) { SupabaseClient.apiService.getTenagaKerja() }
                if (response.isSuccessful) {
                    _tenagaKerja.value = response.body().orEmpty()
                    _errorMessage.value = null
                } else {
                    _errorMessage.value = "Gagal memuat data tenaga kerja"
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
