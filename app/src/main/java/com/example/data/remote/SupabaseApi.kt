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
    @Json(name = "id") val id: String? = null,
    @Json(name = "feature_code") val featureCode: String? = null,
    @Json(name = "judul") val judul: String? = null,
    @Json(name = "kelas") val kelas: String? = null,
    @Json(name = "fase") val fase: String? = null,
    @Json(name = "mapel") val mapel: String? = null,
    @Json(name = "semester") val semester: String? = null,
    @Json(name = "topik") val topik: String? = null,
    @Json(name = "alokasi_waktu") val alokasiWaktu: String? = null,
    @Json(name = "konten") val konten: String? = null,
    @Json(name = "nama_guru") val namaGuru: String? = null,
    @Json(name = "nama_sekolah") val namaSekolah: String? = null,
    @Json(name = "created_at_ms") val createdAtMs: Long? = null,
    @Json(name = "owner_user_id") val ownerUserId: String? = null
) {
    fun toDomain(): PerangkatDocument = PerangkatDocument(
        id = id.orEmpty(),
        featureType = FeatureType.fromCode(featureCode.orEmpty()),
        judul = judul.orEmpty(),
        kelas = kelas.orEmpty(),
        fase = fase.orEmpty(),
        mapel = mapel.orEmpty(),
        semester = semester.orEmpty(),
        topik = topik.orEmpty(),
        alokasiWaktu = alokasiWaktu.orEmpty(),
        konten = konten.orEmpty(),
        namaGuru = namaGuru.orEmpty(),
        namaSekolah = namaSekolah.orEmpty(),
        createdAt = createdAtMs ?: 0L,
        syncedToSupabase = true,
        ownerUserId = ownerUserId.orEmpty().trim()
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
            createdAtMs = doc.createdAt,
            ownerUserId = doc.ownerUserId.trim()
        )
    }
}

@JsonClass(generateAdapter = true)
data class SupabasePerangkatLegacyDto(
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
    companion object {
        fun fromDomain(doc: PerangkatDocument): SupabasePerangkatLegacyDto = SupabasePerangkatLegacyDto(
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
        @Query("owner_user_id") ownerUserIdFilter: String? = null,
        @Query("nama_guru") namaGuruFilter: String? = null,
        @Query("created_at_ms") createdAtFilter: String? = null,
        @Query("order") order: String = "created_at_ms.desc",
        @Query("limit") limit: Int = 500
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

    @POST("rest/v1/perangkat_ajar")
    suspend fun upsertPerangkatLegacy(
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body payload: SupabasePerangkatLegacyDto
    ): Response<List<SupabasePerangkatDto>>

    @DELETE("rest/v1/perangkat_ajar")
    suspend fun deletePerangkat(
        @Query("id") idFilter: String
    ): Response<Unit>
}
