package com.capstonebangkit.voishy.data

import android.util.Log
import com.capstonebangkit.voishy.data.network.ApiServiceArticle
import com.capstonebangkit.voishy.data.response.DataItem
import java.io.IOException
import retrofit2.HttpException

class ArticleRepository private constructor(private val apiServiceArticle: ApiServiceArticle) {
    companion object {
        @Volatile
        private var instance: ArticleRepository? = null

        fun getInstance(apiServiceArticle: ApiServiceArticle): ArticleRepository =
            instance ?: synchronized(this) {
                instance ?: ArticleRepository(apiServiceArticle)
            }.also { instance = it }
    }

    /** Empty if the server cannot be reached: the one of 2023 is gone. */
    suspend fun getArticles(): List<DataItem> = try {
        apiServiceArticle.getArticle().data
    } catch (e: IOException) {
        Log.w("ArticleRepository", "No articles", e)
        emptyList()
    } catch (e: HttpException) {
        Log.w("ArticleRepository", "No articles", e)
        emptyList()
    }
}
