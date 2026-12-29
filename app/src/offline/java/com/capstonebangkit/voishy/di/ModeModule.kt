package com.capstonebangkit.voishy.di

import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.LocalArticles
import com.capstonebangkit.voishy.data.LocalReport
import com.capstonebangkit.voishy.data.ReportSource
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
}
