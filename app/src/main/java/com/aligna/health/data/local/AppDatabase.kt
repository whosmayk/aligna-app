package com.aligna.health.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aligna.health.data.local.dao.EjercicioDao
import com.aligna.health.data.local.dao.PlanDao
import com.aligna.health.data.local.dao.SesionDao
import com.aligna.health.data.local.dao.UserDao
import com.aligna.health.data.local.entity.EjercicioEntity
import com.aligna.health.data.local.entity.PlanEntity
import com.aligna.health.data.local.entity.SesionEntity
import com.aligna.health.data.local.entity.UserEntity

@Database(
    entities = [EjercicioEntity::class, SesionEntity::class, PlanEntity::class, UserEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ejercicioDao(): EjercicioDao
    abstract fun sesionDao(): SesionDao
    abstract fun planDao(): PlanDao
    abstract fun userDao(): UserDao
}
