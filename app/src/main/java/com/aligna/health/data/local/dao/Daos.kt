package com.aligna.health.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aligna.health.data.local.entity.EjercicioEntity
import com.aligna.health.data.local.entity.PlanEntity
import com.aligna.health.data.local.entity.SesionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EjercicioDao {
    @Query("SELECT * FROM ejercicios")
    fun observar(): Flow<List<EjercicioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(items: List<EjercicioEntity>)
}

@Dao
interface SesionDao {
    @Query("SELECT * FROM sesiones ORDER BY fechaEpochMs DESC")
    fun observar(): Flow<List<SesionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(sesion: SesionEntity)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM planes")
    fun observar(): Flow<List<PlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(plan: PlanEntity)
}
