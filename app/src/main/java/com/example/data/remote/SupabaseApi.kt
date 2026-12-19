package com.example.data.remote

import com.example.model.FeatureType
import com.example.model.PerangkatDocument
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class SupabasePerangkatDto(
    @Json(name = "id") val id: String,
    @Json(name = "feature_code") val featureCode: String,
    @Json(name = "judul") val judul: String,
    @Json(name = "kelas") val kelas: String,
    @Json(name = "fase") val fase: String,
    @Json(name = "mapel") val mapel: String,
    @Json(name = "semester") val semester: String,
    @Json(name = "topik") val topik: String,
    @Json(name = "alokasi_waktu") val alokasiWaktu: String,
    @Json(name = "konten") val konten: String,
    @Json(name = "nama_guru") val namaGuru: String,
    @Json(name = "nama_sekolah") val namaSekolah: String,
    @Json(name = "created_at_ms") val createdAtMs: Long
) {
    fun toDomain(): PerangkatDocument = PerangkatDocument(
        id = id,
        featureType = FeatureType.fromCode(featureCode),
        judul = judul,
        kelas = kelas,
        fase = fase,
        mapel = mapel,
        semester = semester,
        topik = topik,
        alokasiWaktu = alokasiWaktu,
        konten = konten,
        namaGuru = namaGuru,
        namaSekolah = namaSekolah,
        createdAt = createdAtMs,
        syncedToSupabase = true
    )

    companion object {
        fun fromDomain(doc: PerangkatDocument): SupabasePerangkatDto = SupabasePerangkatDto(
            id = doc.id,
            featureCode = doc.featureType.code,
            judul = doc.judul,
            kelas = doc.kelas,
            fase = doc.fase,
            mapel = doc.mapel,
            semester = doc.semester,
            topik = doc.topik,
            alokasiWaktu = doc.alokasiWaktu,
            konten = doc.konten,
            namaGuru = doc.namaGuru,
            namaSekolah = doc.namaSekolah,
            createdAtMs = doc.createdAt
        )
    }
}

interface SupabasePostgrestApi {
    @GET("rest/v1/perangkat_ajar")
    suspend fun getAllPerangkat(
        @Query("select") select: String = "*",
        @Query("nama_guru") namaGuruFilter: String? = null,
        @Query("created_at_ms") createdAtFilter: String? = null,
        @Query("order") order: String = "created_at_ms.desc",
        @Query("limit") limit: Int = 200
    ): Response<List<SupabasePerangkatDto>>

    @GET("rest/v1/perangkat_ajar")
    suspend fun pingTable(
        @Query("select") select: String = "id",
        @Query("limit") limit: Int = 1
    ): Response<List<Map<String, Any?>>>

    @POST("rest/v1/perangkat_ajar")
    suspend fun upsertPerangkat(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body payload: SupabasePerangkatDto
    ): Response<List<SupabasePerangkatDto>>

    @DELETE("rest/v1/perangkat_ajar")
    suspend fun deletePerangkat(
        @Query("id") idFilter: String
    ): Response<Unit>
}
