package com.aligna.health.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aligna.health.data.local.dao.AccountDao
import com.aligna.health.data.local.dao.EjercicioDao
import com.aligna.health.data.local.dao.PlanDao
import com.aligna.health.data.local.dao.SesionDao
import com.aligna.health.data.local.entity.EjercicioEntity
import com.aligna.health.data.local.entity.PlanEntity
import com.aligna.health.data.local.entity.SesionEntity
import com.aligna.health.data.local.entity.UserEntity
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sesiones ADD COLUMN ownerUid TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE planes RENAME TO planes_legacy")
        db.execSQL("""CREATE TABLE planes (
            id TEXT NOT NULL,
            nombre TEXT NOT NULL,
            ejercicioIdsCsv TEXT NOT NULL,
            diasCsv TEXT NOT NULL,
            ownerUid TEXT NOT NULL DEFAULT '',
            updatedAt INTEGER NOT NULL DEFAULT 0,
            PRIMARY KEY(id, ownerUid)
        )""".trimIndent())
        db.execSQL("""INSERT INTO planes (id, nombre, ejercicioIdsCsv, diasCsv, ownerUid, updatedAt)
            SELECT id, nombre, ejercicioIdsCsv, diasCsv, '', 0 FROM planes_legacy""".trimIndent())
        db.execSQL("DROP TABLE planes_legacy")
    }
}

@Database(
    entities = [EjercicioEntity::class, SesionEntity::class, PlanEntity::class, UserEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun ejercicioDao(): EjercicioDao
    abstract fun sesionDao(): SesionDao
    abstract fun planDao(): PlanDao
}
