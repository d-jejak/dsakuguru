package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PerangkatDao {
    @Query("SELECT * FROM perangkat_ajar ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PerangkatEntity>>

    @Query("SELECT * FROM perangkat_ajar WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PerangkatEntity?

    @Query("SELECT * FROM perangkat_ajar WHERE syncedToSupabase = 0")
    suspend fun getUnsynced(): List<PerangkatEntity>

    @Query("SELECT * FROM perangkat_ajar")
    suspend fun getAllOnce(): List<PerangkatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PerangkatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PerangkatEntity>)

    @Query("UPDATE perangkat_ajar SET syncedToSupabase = :synced WHERE id = :id")
    suspend fun markSynced(id: String, synced: Boolean)

    @Query("UPDATE perangkat_ajar SET ownerUserId = :ownerUserId, syncedToSupabase = 0 WHERE id = :id")
    suspend fun assignOwnerAndMarkUnsynced(id: String, ownerUserId: String)

    @Query("DELETE FROM perangkat_ajar WHERE id = :id")
    suspend fun deleteById(id: String)
}
