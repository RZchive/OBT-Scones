package com.example.obt_scones.data.api

import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object SupabaseClient {
    const val PROJECT_URL = "https://ewzkasurmywczoyvukag.supabase.co"
    private const val BASE_URL = "$PROJECT_URL/rest/v1/"
    const val API_KEY = "sb_publishable__tu43IwxMGF1MJ21i_neog_fZDJ6uuG"

    private val client = OkHttpClient.Builder()
        .addInterceptor(Interceptor { chain ->
            val original = chain.request()
            val request = original.newBuilder()
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .header("Accept-Profile", "project")
                .header("Content-Profile", "project")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .method(original.method, original.body)
                .build()
            chain.proceed(request)
        })
        .build()

    val apiService: SupabaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }

    /** Kolom yang diambil untuk peserta beserta relasinya */
    const val SELECT_PESERTA = "*,tenaga_kerja(*),pelatihan(*)"

    /** Membuat body JSON yang tetap menyertakan field bernilai null */
    fun jsonBody(data: Map<String, Any?>): RequestBody {
        val json = GsonBuilder().serializeNulls().create().toJson(data)
        return json.toRequestBody("application/json".toMediaType())
    }
}
