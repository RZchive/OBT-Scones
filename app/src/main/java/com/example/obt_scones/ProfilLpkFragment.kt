package com.example.obt_scones

import android.R
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.obt_scones.data.api.SupabaseClient
import com.example.obt_scones.data.api.SupabaseStorage
import com.example.obt_scones.utils.ImageUtils
import com.example.obt_scones.utils.PhotoPicker
import com.example.obt_scones.utils.ThemeHelper
import kotlinx.coroutines.launch
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.example.obt_scones.auth.LoginActivity
import com.example.obt_scones.databinding.FragmentProfilLpkBinding

class ProfilLpkFragment : Fragment() {
    private var _binding: FragmentProfilLpkBinding? = null
    private val binding get() = _binding!!

    // Pertemuan 14: Kamera / Galeri untuk foto profil
    private val photoPicker = PhotoPicker(this, { requireContext() }) { uri -> uploadFotoProfil(uri) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilLpkBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.swipeRefreshLayout.setOnRefreshListener {
            Handler(Looper.getMainLooper()).postDelayed({
                binding.swipeRefreshLayout.isRefreshing = false
            }, 1500)
        }

        // Load logged in user data from SharedPreferences
        val sharedPreferences = requireActivity().getSharedPreferences("SiManDatPrefs", Context.MODE_PRIVATE)
        val name = sharedPreferences.getString("userName", "Admin Disnaker") ?: "Admin Disnaker"
        val email = sharedPreferences.getString("userEmail", "admin@example.com") ?: "admin@example.com"
        val role = sharedPreferences.getString("userRole", "admin") ?: "admin"

        binding.tvNamaProfile.text = name
        binding.tvRoleProfile.text = "${role.uppercase()} • DISNAKERTRANs"
        binding.tvEmailProfile.text = email

        // Foto profil
        loadFotoProfil()
        binding.ivFotoProfil.setOnClickListener { photoPicker.show() }
        binding.fabGantiFoto.setOnClickListener { photoPicker.show() }

        // Posisi switch selalu mengikuti tema yang sedang aktif
        binding.switchDarkMode.isChecked = isDarkModeAktif()

        // Pakai click listener (bukan checked-change) agar hanya bereaksi saat switch ditekan,
        // tidak ikut terpicu ketika tampilan dipulihkan setelah tema berubah dari halaman Pengaturan
        binding.switchDarkMode.setOnClickListener {
            val isChecked = binding.switchDarkMode.isChecked
            // Pilihan tema disimpan agar tetap dipakai saat aplikasi dibuka lagi
            ThemeHelper.setMode(
                requireContext(),
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )

            // Smooth transition animation when restarting activity while keeping the current tab (Profil)
            activity?.let {
                it.finish()
                val intent = Intent(it, it::class.java).apply {
                    putExtra("OPEN_TAB", "profil")
                }
                it.startActivity(intent)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    it.overrideActivityTransition(
                        Activity.OVERRIDE_TRANSITION_CLOSE,
                        R.anim.fade_in,
                        R.anim.fade_out
                    )
                } else {
                    @Suppress("DEPRECATION")
                    it.overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                }
            }
        }

        binding.cardPengaturan.setOnClickListener {
            startActivity(Intent(requireContext(), PengaturanActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            sharedPreferences.edit().putBoolean("isLogin", false).apply()

            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish()
        }
    }

    private fun isDarkModeAktif(): Boolean {
        val uiNight = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return uiNight == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    override fun onResume() {
        super.onResume()
        _binding?.switchDarkMode?.isChecked = isDarkModeAktif()
    }

    private fun prefs() = requireContext().getSharedPreferences("SiManDatPrefs", Context.MODE_PRIVATE)

    /** Foto profil disimpan di Storage dengan nama tetap: profil/user_<id>.jpg */
    private fun fotoProfilPath(userId: Long) = "profil/user_$userId.jpg"

    /** Mengambil id user yang login (sesi lama belum menyimpan id, jadi dicari lewat email). */
    private suspend fun getUserId(): Long? {
        val prefs = prefs()
        val savedId = prefs.getLong("userId", -1L)
        if (savedId != -1L) return savedId

        val email = prefs.getString("userEmail", null) ?: return null
        return try {
            val response = SupabaseClient.apiService.getUsers("eq.$email")
            val id = response.body()?.firstOrNull()?.id ?: return null
            prefs.edit().putLong("userId", id).apply()
            id
        } catch (e: Exception) {
            null
        }
    }

    private fun loadFotoProfil() {
        viewLifecycleOwner.lifecycleScope.launch {
            val userId = getUserId() ?: return@launch
            val version = prefs().getLong("userFotoVersion", 0L)
            val b = _binding ?: return@launch
            Glide.with(this@ProfilLpkFragment)
                .load(SupabaseStorage.publicUrl(fotoProfilPath(userId)) + "?v=$version")
                .placeholder(com.example.obt_scones.R.drawable.userlogin)
                .error(com.example.obt_scones.R.drawable.userlogin)
                .into(b.ivFotoProfil)
        }
    }

    private fun uploadFotoProfil(uri: android.net.Uri) {
        // Tampilkan langsung foto yang dipilih sambil menunggu proses upload
        Glide.with(this).load(uri).into(binding.ivFotoProfil)
        binding.progressFotoProfil.visibility = View.VISIBLE
        binding.fabGantiFoto.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val userId = getUserId() ?: throw IllegalStateException("Data user tidak ditemukan")
                val bytes = ImageUtils.compressToJpeg(requireContext(), uri)
                SupabaseStorage.uploadImage(fotoProfilPath(userId), bytes)
                prefs().edit().putLong("userFotoVersion", System.currentTimeMillis()).apply()
                Toast.makeText(requireContext(), "Foto profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal upload foto: ${e.message}", Toast.LENGTH_LONG).show()
                loadFotoProfil()
            } finally {
                _binding?.progressFotoProfil?.visibility = View.GONE
                _binding?.fabGantiFoto?.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
