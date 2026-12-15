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
import com.example.obt_scones.adapter.TenagaKerjaAdapter
import com.example.obt_scones.databinding.ActivityTenagaKerjaBinding
import com.example.obt_scones.viewmodel.TenagaKerjaViewModel

class TenagaKerjaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTenagaKerjaBinding

    // State Management: data disimpan di ViewModel, Activity hanya mengamati LiveData
    private val viewModel: TenagaKerjaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityTenagaKerjaBinding.inflate(layoutInflater)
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

        binding.rvTenagaKerja.layoutManager = LinearLayoutManager(this)
        observeViewModel()

        binding.btnTambahData.setOnClickListener {
            startActivity(Intent(this, FormTenagaKerjaActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadTenagaKerja()
    }

    private fun observeViewModel() {
        viewModel.tenagaKerja.observe(this) { list ->
            binding.rvTenagaKerja.adapter = TenagaKerjaAdapter(list) { selected ->
                val id = selected.id ?: return@TenagaKerjaAdapter
                val intent = Intent(this, DetailTenagaKerjaActivity::class.java)
                    .putExtra(DetailTenagaKerjaActivity.EXTRA_ID, id)
                startActivity(intent)
            }
            binding.tvEmptyTenagaKerja.visibility =
                if (list.isEmpty() && viewModel.isLoading.value != true) View.VISIBLE else View.GONE
        }

        viewModel.isLoading.observe(this) { loading ->
            binding.progressTenagaKerja.visibility = if (loading) View.VISIBLE else View.GONE
            if (loading) binding.tvEmptyTenagaKerja.visibility = View.GONE
            else if (viewModel.tenagaKerja.value.isNullOrEmpty()) binding.tvEmptyTenagaKerja.visibility = View.VISIBLE
        }

        viewModel.errorMessage.observe(this) { message ->
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }
    }
}
