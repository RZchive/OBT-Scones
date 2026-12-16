package com.example.obt_scones

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.obt_scones.adapter.PesertaPelatihanAdapter
import com.example.obt_scones.databinding.FragmentPesertaBinding
import com.example.obt_scones.model.PesertaPelatihanModel
import com.example.obt_scones.utils.StatusPeserta
import com.example.obt_scones.viewmodel.PesertaViewModel

/**
 * Tab Peserta: daftar peserta pelatihan (tabel peserta_pelatihan),
 * yaitu tenaga kerja yang sudah didaftarkan ke sebuah pelatihan.
 * Berbeda dengan halaman Tenaga Kerja yang berisi data diri orangnya saja.
 */
class PesertaFragment : Fragment() {
    private var _binding: FragmentPesertaBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: PesertaViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPesertaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(this)[PesertaViewModel::class.java]

        binding.rvPeserta.layoutManager = LinearLayoutManager(requireContext())
        binding.swipeRefreshLayout.setOnRefreshListener { viewModel.loadPeserta() }

        binding.btnAddPeserta.setOnClickListener {
            startActivity(Intent(requireContext(), FormPesertaActivity::class.java))
        }

        binding.etSearch.doAfterTextChanged { viewModel.setKataKunci(it?.toString().orEmpty()) }

        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            val status = when (checkedIds.firstOrNull()) {
                R.id.chipAktif -> StatusPeserta.AKTIF
                R.id.chipLulus -> StatusPeserta.LULUS
                R.id.chipTidakLulus -> StatusPeserta.TIDAK_LULUS
                else -> null
            }
            viewModel.setFilterStatus(status)
        }

        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        // Muat ulang agar data baru / hasil edit langsung terlihat
        viewModel.loadPeserta()
    }

    private fun observeViewModel() {
        viewModel.pesertaTampil.observe(viewLifecycleOwner) { list ->
            binding.rvPeserta.adapter = PesertaPelatihanAdapter(list) { bukaDetail(it) }
            updateRingkasan(list)
        }
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefreshLayout.isRefreshing = loading
            if (!loading) updateRingkasan(viewModel.pesertaTampil.value.orEmpty())
        }
        viewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
    }

    private fun updateRingkasan(tampil: List<PesertaPelatihanModel>) {
        val total = viewModel.totalPeserta()
        binding.tvJumlahPeserta.text =
            if (tampil.size == total) "$total peserta terdaftar" else "${tampil.size} dari $total peserta"

        binding.chipSemua.text = "Semua ($total)"
        binding.chipAktif.text = "Aktif (${viewModel.jumlah(StatusPeserta.AKTIF)})"
        binding.chipLulus.text = "Lulus (${viewModel.jumlah(StatusPeserta.LULUS)})"
        binding.chipTidakLulus.text = "Tidak Lulus (${viewModel.jumlah(StatusPeserta.TIDAK_LULUS)})"

        val loading = viewModel.isLoading.value == true
        binding.tvEmptyPeserta.text =
            if (total == 0) "Belum ada peserta. Tekan + Tambah untuk mendaftarkan tenaga kerja ke pelatihan."
            else "Tidak ada peserta yang cocok"
        binding.tvEmptyPeserta.visibility = if (tampil.isEmpty() && !loading) View.VISIBLE else View.GONE
    }

    private fun bukaDetail(peserta: PesertaPelatihanModel) {
        val id = peserta.id ?: return
        startActivity(
            Intent(requireContext(), DetailPesertaActivity::class.java)
                .putExtra(DetailPesertaActivity.EXTRA_ID, id)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
