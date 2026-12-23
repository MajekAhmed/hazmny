package com.majek.hazmny.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.majek.hazmny.data.database.entities.Profile

@Dao
interface ProfileDao {

    @Query("SELECT * FROM Profile WHERE id = 1")
    suspend fun get(): Profile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: Profile)
}
