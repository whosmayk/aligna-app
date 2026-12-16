package com.aligna.health.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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
    @Query("SELECT * FROM sesiones WHERE ownerUid = :ownerUid ORDER BY fechaEpochMs DESC")
    fun observar(ownerUid: String): Flow<List<SesionEntity>>

    @Query("SELECT * FROM sesiones WHERE ownerUid = :ownerUid ORDER BY fechaEpochMs DESC")
    suspend fun porOwner(ownerUid: String): List<SesionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(sesion: SesionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(items: List<SesionEntity>)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM planes WHERE ownerUid = :ownerUid")
    fun observar(ownerUid: String): Flow<List<PlanEntity>>

    @Query("SELECT * FROM planes WHERE ownerUid = :ownerUid ORDER BY updatedAt DESC LIMIT 1")
    suspend fun actual(ownerUid: String): PlanEntity?

    @Query("SELECT * FROM planes WHERE ownerUid = :ownerUid")
    suspend fun porOwner(ownerUid: String): List<PlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(plan: PlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(items: List<PlanEntity>)
}

/** Borrado de los datos de una cuenta; las filas sin dueño son restos de versiones antiguas. */
@Dao
interface AccountDao {
    @Query("DELETE FROM sesiones WHERE ownerUid = :ownerUid OR ownerUid = ''")
    suspend fun borrarSesiones(ownerUid: String)

    @Query("DELETE FROM planes WHERE ownerUid = :ownerUid OR ownerUid = ''")
    suspend fun borrarPlanes(ownerUid: String)

    @Query("DELETE FROM usuarios")
    suspend fun borrarCuentasHeredadas()

    @Transaction
    suspend fun borrarDatos(ownerUid: String) {
        borrarSesiones(ownerUid)
        borrarPlanes(ownerUid)
        borrarCuentasHeredadas()
    }
}
