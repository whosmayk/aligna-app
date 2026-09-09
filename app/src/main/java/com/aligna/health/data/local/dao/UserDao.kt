package com.aligna.health.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aligna.health.data.local.entity.UserEntity

@Dao
interface UserDao {
    @Query("SELECT * FROM usuarios WHERE username = :username LIMIT 1")
    suspend fun byUsername(username: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Delete
    suspend fun delete(user: UserEntity)

    @Query("UPDATE usuarios SET pinHash = :hash WHERE username = :username")
    suspend fun updatePin(username: String, hash: String)

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun count(): Int
}
