package com.ramakoti.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ramakoti.app.data.database.entity.CustomChantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomChantDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(chant: CustomChantEntity): Long

    @Update
    suspend fun update(chant: CustomChantEntity)

    @Delete
    suspend fun delete(chant: CustomChantEntity)

    @Query("DELETE FROM custom_chants")
    suspend fun deleteAll()

    @Query("SELECT * FROM custom_chants ORDER BY created_at_ms DESC")
    fun observeAll(): Flow<List<CustomChantEntity>>

    @Query("SELECT * FROM custom_chants WHERE id = :id")
    suspend fun findById(id: Long): CustomChantEntity?
}
