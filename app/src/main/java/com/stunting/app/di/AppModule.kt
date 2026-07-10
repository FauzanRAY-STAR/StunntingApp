package com.stunting.app.di

import android.content.Context
import androidx.room.Room
import com.stunting.app.data.local.StuntingDatabase
import com.stunting.app.data.local.dao.MeasurementDao
import com.stunting.app.domain.usecase.HeightEstimator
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
    fun provideDatabase(@ApplicationContext context: Context): StuntingDatabase =
        Room.databaseBuilder(context, StuntingDatabase::class.java, "stunting_db").build()

    @Provides
    fun provideMeasurementDao(db: StuntingDatabase): MeasurementDao = db.measurementDao()

    @Provides
    @Singleton
    fun provideHeightEstimator(): HeightEstimator = HeightEstimator()
}
