package com.capstonebangkit.voishy.data

import com.capstonebangkit.voishy.BuildConfig
import com.capstonebangkit.voishy.data.network.ApiService
import com.capstonebangkit.voishy.data.response.MovieDetailResponse
import com.capstonebangkit.voishy.data.response.ResultsItem

class Repository internal constructor(
    private val apiService: ApiService,
    private val key: String = BuildConfig.API_KEY_MOVIE
) {
    companion object {
        @Volatile
        private var instance: Repository? = null

        fun getInstance(apiService: ApiService): Repository = instance ?: synchronized(this) {
            instance ?: Repository(apiService)
        }.also { instance = it }
    }

    /** Empty without a key: the one of 2023 was public and is no longer used. */
    suspend fun getNews(): List<ResultsItem> {
        if (key.isEmpty()) return emptyList()
        return orEmpty { apiService.getTopRatedMovie(key).results }
    }

    suspend fun getMovieDetailbyID(id: Int): MovieDetailResponse =
        apiService.getMovieDetail(id, key)
}
