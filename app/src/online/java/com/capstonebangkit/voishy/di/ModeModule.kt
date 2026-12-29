package com.capstonebangkit.voishy.di

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.capstonebangkit.voishy.BuildConfig
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.scoring.Scorer
import com.capstonebangkit.voishy.server.Server
import com.capstonebangkit.voishy.server.ServerArticles
import com.capstonebangkit.voishy.server.ServerReport
import com.capstonebangkit.voishy.server.ServerScorer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface ModeModule {
    @Binds
    fun articles(articles: ServerArticles): ArticleSource

    @Binds
    fun report(report: ServerReport): ReportSource

    @Binds
    fun scorer(scorer: ServerScorer): Scorer

    companion object {
        /** The number of the phone stays the same after a new installation, so the account does too. */
        @SuppressLint("HardwareIds")
        @Provides
        @Singleton
        fun server(@ApplicationContext context: Context) = Server(
            BuildConfig.SERVER,
            PreferenceDataStoreFactory.create(
                ReplaceFileCorruptionHandler { emptyPreferences() }
            ) { context.preferencesDataStoreFile("account") }
        ) { Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) }
    }
}
