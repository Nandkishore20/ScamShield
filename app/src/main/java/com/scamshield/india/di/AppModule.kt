package com.scamshield.india.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.scamshield.india.data.local.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "scamshield_prefs")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): ScamShieldDatabase =
        Room.databaseBuilder(ctx, ScamShieldDatabase::class.java, "scamshield.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideCallRecordDao(db: ScamShieldDatabase): CallRecordDao = db.callRecordDao()

    @Provides
    fun provideFamilyContactDao(db: ScamShieldDatabase): FamilyContactDao = db.familyContactDao()

    @Provides
    fun provideKnownScamNumberDao(db: ScamShieldDatabase): KnownScamNumberDao = db.knownScamNumberDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext ctx: Context): DataStore<Preferences> = ctx.dataStore
}
