package com.capstonebangkit.voishy.di

import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.NoServer
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.scoring.Scorer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface ModeModule {
    @Binds
    fun articles(server: NoServer): ArticleSource

    @Binds
    fun report(server: NoServer): ReportSource

    @Binds
    fun scorer(server: NoServer): Scorer
}
