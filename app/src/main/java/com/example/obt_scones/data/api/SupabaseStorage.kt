package com.example.obt_scones.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Pertemuan 14: upload foto ke Supabase Storage.
 * File disimpan di bucket publik [BUCKET], lalu URL publiknya disimpan ke database.
 */
object SupabaseStorage {
    const val BUCKET = "simandat"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /** Upload (atau timpa) file JPEG ke [path], lalu kembalikan URL publiknya. */
    suspend fun uploadImage(path: String, bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${SupabaseClient.PROJECT_URL}/storage/v1/object/$BUCKET/$path")
            .header("apikey", SupabaseClient.API_KEY)
            .header("Authorization", "Bearer ${SupabaseClient.API_KEY}")
            .header("x-upsert", "true")
            .post(bytes.toRequestBody("image/jpeg".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Upload foto gagal (${response.code}): ${response.body?.string()}")
            }
        }
        publicUrl(path)
    }

    fun publicUrl(path: String): String =
        "${SupabaseClient.PROJECT_URL}/storage/v1/object/public/$BUCKET/$path"
}
