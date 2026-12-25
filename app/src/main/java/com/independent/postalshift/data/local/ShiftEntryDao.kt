package com.independent.postalshift.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftEntryDao {

    @Query("SELECT * FROM shift_entries WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay ASC")
    fun observeEntriesInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<ShiftEntryEntity>>

    @Query("SELECT * FROM shift_entries ORDER BY dateEpochDay ASC")
    fun observeAllEntries(): Flow<List<ShiftEntryEntity>>

    @Query("SELECT * FROM shift_entries ORDER BY dateEpochDay ASC")
    suspend fun getAllEntries(): List<ShiftEntryEntity>

    @Query("SELECT * FROM shift_entries WHERE dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getEntryByDate(dateEpochDay: Long): ShiftEntryEntity?

    @Upsert
    suspend fun upsertEntry(entry: ShiftEntryEntity)

    @Upsert
    suspend fun upsertEntries(entries: List<ShiftEntryEntity>)

    @Query("DELETE FROM shift_entries WHERE dateEpochDay = :dateEpochDay")
    suspend fun deleteEntry(dateEpochDay: Long)

    @Query("DELETE FROM shift_entries")
    suspend fun deleteAllEntries()

    @Transaction
    suspend fun replaceAllEntries(entries: List<ShiftEntryEntity>) {
        deleteAllEntries()
        if (entries.isNotEmpty()) {
            upsertEntries(entries)
        }
    }
}
