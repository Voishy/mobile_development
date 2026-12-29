package com.capstonebangkit.voishy.di

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Journal
import com.capstonebangkit.voishy.data.Settings
import com.capstonebangkit.voishy.data.VoishyDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): VoishyDatabase =
        Room.databaseBuilder(context, VoishyDatabase::class.java, "voishy.db").build()

    @Provides
    @Singleton
    fun content(database: VoishyDatabase, @ApplicationContext context: Context) =
        Content(database, context)

    @Provides
    fun journal(database: VoishyDatabase): Journal = database.journal()

    @Provides
    @Singleton
    fun settings(@ApplicationContext context: Context) = Settings(
        PreferenceDataStoreFactory.create(
            ReplaceFileCorruptionHandler { emptyPreferences() }
        ) { context.preferencesDataStoreFile("settings") }
    )
}
