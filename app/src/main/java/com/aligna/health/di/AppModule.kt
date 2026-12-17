package com.aligna.health.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.aligna.health.AlignaApp
import com.aligna.health.data.local.AppDatabase
import com.aligna.health.data.local.MIGRATION_3_4
import com.aligna.health.data.local.dao.AccountDao
import com.aligna.health.data.local.dao.EjercicioDao
import com.aligna.health.data.local.dao.PlanDao
import com.aligna.health.data.local.dao.SesionDao
import com.aligna.health.data.repository.EjercicioRepositoryImpl
import com.aligna.health.data.repository.PlanRepositoryImpl
import com.aligna.health.data.repository.SesionRepositoryImpl
import com.aligna.health.domain.repository.EjercicioRepository
import com.aligna.health.domain.repository.PlanRepository
import com.aligna.health.domain.repository.SesionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "aligna.db")
            .addMigrations(MIGRATION_3_4)
            .build()

    @Provides
    fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()

    @Provides
    fun provideSesionDao(db: AppDatabase): SesionDao = db.sesionDao()

    @Provides
    fun provideEjercicioDao(db: AppDatabase): EjercicioDao = db.ejercicioDao()

    @Provides
    fun providePlanDao(db: AppDatabase): PlanDao = db.planDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        (context.applicationContext as AlignaApp).prefsStore

    @Provides
    @Singleton
    fun provideEjercicioRepo(impl: EjercicioRepositoryImpl): EjercicioRepository = impl

    @Provides
    @Singleton
    fun provideSesionRepo(impl: SesionRepositoryImpl): SesionRepository = impl

    @Provides
    @Singleton
    fun providePlanRepo(impl: PlanRepositoryImpl): PlanRepository = impl
}
