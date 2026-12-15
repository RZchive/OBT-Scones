package com.example.obt_scones

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.obt_scones.adapter.TrainingAdapter
import com.example.obt_scones.databinding.ActivityPelatihanBinding
import com.example.obt_scones.model.TrainingModel
import com.example.obt_scones.utils.StatusPelatihan
import com.example.obt_scones.viewmodel.PelatihanViewModel
import com.google.android.material.tabs.TabLayout

class PelatihanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPelatihanBinding

    // State Management: data disimpan di ViewModel, Activity hanya mengamati LiveData
    private val viewModel: PelatihanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityPelatihanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.rvPelatihan.layoutManager = LinearLayoutManager(this)

        setupTabs()
        observeViewModel()

        binding.btnTambahPelatihan.setOnClickListener {
            startActivity(Intent(this, FormPelatihanActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadPelatihan()
    }

    private fun setupTabs() {
        StatusPelatihan.TABS.forEach { status ->
            binding.tabStatus.addTab(binding.tabStatus.newTab().setText(status.label).setTag(status))
        }
        binding.tabStatus.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                viewModel.setFilter(tab.tag as StatusPelatihan)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun updateTabCounts() {
        for (i in 0 until binding.tabStatus.tabCount) {
            val tab = binding.tabStatus.getTabAt(i) ?: continue
            val status = tab.tag as StatusPelatihan
            tab.text = "${status.label} (${viewModel.jumlahPerStatus(status)})"
        }
    }

    private fun observeViewModel() {
        viewModel.pelatihanTampil.observe(this) { list ->
            updateTabCounts()
            val modelList = list.map {
                TrainingModel(
                    title = it.nama_pelatihan ?: "Pelatihan",
                    category = it.jurusan ?: "Umum",
                    quota = "${it.kuota ?: 0} peserta",
                    id = it.id,
                    status = StatusPelatihan.of(it).label
                )
            }
            binding.rvPelatihan.adapter = TrainingAdapter(modelList) { selected ->
                val id = selected.id ?: return@TrainingAdapter
                val intent = Intent(this, DetailPelatihanActivity::class.java)
                    .putExtra(DetailPelatihanActivity.EXTRA_ID, id)
                startActivity(intent)
            }
            binding.tvEmptyPelatihan.visibility =
                if (list.isEmpty() && viewModel.isLoading.value != true) View.VISIBLE else View.GONE
        }

        viewModel.isLoading.observe(this) { loading ->
            binding.progressPelatihan.visibility = if (loading) View.VISIBLE else View.GONE
            if (loading) binding.tvEmptyPelatihan.visibility = View.GONE
            else if (viewModel.pelatihanTampil.value.isNullOrEmpty()) binding.tvEmptyPelatihan.visibility = View.VISIBLE
        }

        viewModel.errorMessage.observe(this) { message ->
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
    }
}
