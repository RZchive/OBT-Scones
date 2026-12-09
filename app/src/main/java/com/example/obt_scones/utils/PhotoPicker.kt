package com.example.obt_scones.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.view.LayoutInflater
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.obt_scones.R
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.io.File

/**
 * Pertemuan 14 (Camera Capture): menampilkan Bottom Sheet "Kamera / Galeri",
 * meminta izin kamera bila perlu, lalu mengembalikan Uri foto lewat [onPicked].
 *
 * Wajib dibuat sebagai property Activity/Fragment (sebelum onStart)
 * karena memakai registerForActivityResult.
 */
class PhotoPicker(
    caller: ActivityResultCaller,
    private val contextProvider: () -> Context,
    private val onPicked: (Uri) -> Unit,
) {
    private var cameraUri: Uri? = null

    // Menangani hasil kamera (foto disimpan ke cameraUri lewat FileProvider)
    private val takePictureLauncher =
        caller.registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val uri = cameraUri
            if (success && uri != null) onPicked(uri)
        }

    // Menangani hasil pilih foto dari galeri
    private val pickImageLauncher =
        caller.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onPicked(uri)
        }

    // Menangani konfirmasi izin penggunaan kamera
    private val permissionLauncher =
        caller.registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                openCamera()
            } else {
                Toast.makeText(contextProvider(), "Izin kamera diperlukan", Toast.LENGTH_SHORT).show()
            }
        }

    fun show() {
        val context = contextProvider()
        val dialog = BottomSheetDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_pilih_foto, null)
        view.findViewById<TextView>(R.id.btnSheetKamera).setOnClickListener {
            dialog.dismiss()
            if (hasCameraPermission()) openCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
        }
        view.findViewById<TextView>(R.id.btnSheetGaleri).setOnClickListener {
            dialog.dismiss()
            pickImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        dialog.setContentView(view)
        dialog.show()
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(contextProvider(), Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun openCamera() {
        val context = contextProvider()
        val folder = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(folder, "IMG_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
        cameraUri = uri
        takePictureLauncher.launch(uri)
    }
}
