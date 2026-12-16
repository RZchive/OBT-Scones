package com.example.obt_scones.data.api

import com.example.obt_scones.model.PelatihanModel
import com.example.obt_scones.model.PesertaPelatihanModel
import com.example.obt_scones.model.TenagaKerjaModel
import com.example.obt_scones.model.UserModel
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface SupabaseApiService {

    // --- USERS (Register & Login) ---
    @POST("users")
    suspend fun registerUser(@Body user: UserModel): Response<List<UserModel>>

    @GET("users")
    suspend fun getUsers(@Query("email") emailEq: String): Response<List<UserModel>>

    // --- TENAGA KERJA (CRUD) ---
    @GET("tenaga_kerja")
    suspend fun getTenagaKerja(): Response<List<TenagaKerjaModel>>

    @GET("tenaga_kerja")
    suspend fun getTenagaKerjaById(@Query("id") idEq: String): Response<List<TenagaKerjaModel>>

    @POST("tenaga_kerja")
    suspend fun insertTenagaKerja(@Body data: TenagaKerjaModel): Response<List<TenagaKerjaModel>>

    @PATCH("tenaga_kerja")
    suspend fun updateTenagaKerja(@Query("id") idEq: String, @Body data: TenagaKerjaModel): Response<List<TenagaKerjaModel>>

    @DELETE("tenaga_kerja")
    suspend fun deleteTenagaKerja(@Query("id") idEq: String): Response<Void>

    // --- PELATIHAN (CRUD) ---
    @GET("pelatihan")
    suspend fun getPelatihan(): Response<List<PelatihanModel>>

    @GET("pelatihan")
    suspend fun getPelatihanById(@Query("id") idEq: String): Response<List<PelatihanModel>>

    @POST("pelatihan")
    suspend fun insertPelatihan(@Body data: PelatihanModel): Response<List<PelatihanModel>>

    @PATCH("pelatihan")
    suspend fun updatePelatihan(@Query("id") idEq: String, @Body data: PelatihanModel): Response<List<PelatihanModel>>

    @DELETE("pelatihan")
    suspend fun deletePelatihan(@Query("id") idEq: String): Response<Void>

    // --- PESERTA PELATIHAN (CRUD) ---
    // select: "*,tenaga_kerja(*),pelatihan(*)" agar data tenaga kerja & pelatihan ikut terambil
    @GET("peserta_pelatihan")
    suspend fun getPesertaPelatihan(
        @Query("select") select: String,
        @Query("order") order: String
    ): Response<List<PesertaPelatihanModel>>

    @GET("peserta_pelatihan")
    suspend fun getPesertaPelatihanById(
        @Query("id") idEq: String,
        @Query("select") select: String
    ): Response<List<PesertaPelatihanModel>>

    // Body berupa JSON mentah supaya "nilai": null tetap terkirim saat nilai dikosongkan
    @POST("peserta_pelatihan")
    suspend fun insertPesertaPelatihan(@Body body: RequestBody): Response<List<PesertaPelatihanModel>>

    @PATCH("peserta_pelatihan")
    suspend fun updatePesertaPelatihan(@Query("id") idEq: String, @Body body: RequestBody): Response<List<PesertaPelatihanModel>>

    @DELETE("peserta_pelatihan")
    suspend fun deletePesertaPelatihan(@Query("id") idEq: String): Response<Void>
}
