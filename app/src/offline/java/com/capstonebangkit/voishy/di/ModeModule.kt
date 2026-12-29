package com.capstonebangkit.voishy.di

import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.LocalArticles
import com.capstonebangkit.voishy.data.LocalReport
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.scoring.OpenFromApk
import com.capstonebangkit.voishy.scoring.OpenNetworks
import com.capstonebangkit.voishy.scoring.PhoneScorer
import com.capstonebangkit.voishy.scoring.Scorer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface ModeModule {
    @Binds
    fun articles(articles: LocalArticles): ArticleSource

    @Binds
    fun report(report: LocalReport): ReportSource

    @Binds
    fun scorer(scorer: PhoneScorer): Scorer

    @Binds
    fun networks(networks: OpenFromApk): OpenNetworks
}
