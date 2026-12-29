package com.capstonebangkit.voishy.data

import com.capstonebangkit.voishy.data.network.ApiServiceArticle
import com.capstonebangkit.voishy.data.response.DataItem

class ArticleRepository internal constructor(private val apiServiceArticle: ApiServiceArticle) {
    companion object {
        @Volatile
        private var instance: ArticleRepository? = null

        fun getInstance(apiServiceArticle: ApiServiceArticle): ArticleRepository =
            instance ?: synchronized(this) {
                instance ?: ArticleRepository(apiServiceArticle)
            }.also { instance = it }
    }

    /** The server of 2023 is gone, so this is empty. */
    suspend fun getArticles(): List<DataItem> = orEmpty { apiServiceArticle.getArticle().data }
}
