package com.capstonebangkit.voishy.data

import com.capstonebangkit.voishy.BuildConfig
import com.capstonebangkit.voishy.data.network.ApiService
import com.capstonebangkit.voishy.data.response.MovieDetailResponse
import com.capstonebangkit.voishy.data.response.ResultsItem

class Repository private constructor(private val apiService: ApiService) {
    companion object {
        @Volatile
        private var instance: Repository? = null

        fun getInstance(apiService: ApiService): Repository = instance ?: synchronized(this) {
            instance ?: Repository(apiService)
        }.also { instance = it }
    }

    /** Empty without a key: the one of 2023 was public and is no longer used. */
    suspend fun getNews(): List<ResultsItem> {
        if (BuildConfig.API_KEY_MOVIE.isEmpty()) return emptyList()
        val response = apiService.getTopRatedMovie(BuildConfig.API_KEY_MOVIE)
        return response.results
    }

    suspend fun getMovieDetailbyID(id: Int): MovieDetailResponse =
        apiService.getMovieDetail(id, BuildConfig.API_KEY_MOVIE)
}
