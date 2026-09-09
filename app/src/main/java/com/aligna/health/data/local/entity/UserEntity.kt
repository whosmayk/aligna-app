package com.aligna.health.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UserEntity(
    @PrimaryKey val username: String,
    val pinHash: String,
    val recoveryWord: String,
    val createdAt: Long
)
