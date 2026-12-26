package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.FeatureType
import com.example.model.PerangkatDocument

@Entity(
    tableName = "perangkat_ajar",
    indices = [Index(value = ["ownerUserId"])]
)
data class PerangkatEntity(
    @PrimaryKey val id: String,
    val featureCode: String,
    val judul: String,
    val kelas: String,
    val fase: String,
    val mapel: String,
    val semester: String,
    val topik: String,
    val alokasiWaktu: String,
    val konten: String,
    val namaGuru: String,
    val namaSekolah: String,
    val createdAt: Long,
    val syncedToSupabase: Boolean,
    val ownerUserId: String = ""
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
        createdAt = createdAt,
        syncedToSupabase = syncedToSupabase,
        ownerUserId = ownerUserId
    )

    companion object {
        fun fromDomain(doc: PerangkatDocument): PerangkatEntity = PerangkatEntity(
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
            createdAt = doc.createdAt,
            syncedToSupabase = doc.syncedToSupabase,
            ownerUserId = doc.ownerUserId
        )
    }
}
