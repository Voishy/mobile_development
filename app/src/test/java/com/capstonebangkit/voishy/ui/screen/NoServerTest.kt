package com.capstonebangkit.voishy.ui.screen

import com.capstonebangkit.voishy.data.ArticleRepository
import com.capstonebangkit.voishy.data.Repository
import com.capstonebangkit.voishy.data.network.ApiService
import com.capstonebangkit.voishy.data.network.ApiServiceArticle
import com.capstonebangkit.voishy.data.response.ArticlesResponse
import com.capstonebangkit.voishy.ui.screen.home.HomeViewModel
import com.capstonebangkit.voishy.ui.screen.materials.MaterialsViewModel
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** The article server of 2023 is gone, and films need a key. The app must still open. */
@OptIn(ExperimentalCoroutinesApi::class)
class NoServerTest {
    private val failures = listOf(
        IOException("no connection"),
        HttpException(Response.error<Any>(503, "".toResponseBody())),
        JsonSyntaxException("a web page in place of JSON")
    )

    private fun articles(failure: Exception) = ArticleRepository(
        object : ApiServiceArticle {
            override suspend fun getArticle() = throw failure
        }
    )

    private fun films(failure: Exception, key: String) = Repository(
        object : ApiService {
            override suspend fun getTopRatedMovie(apiKey: String) = throw failure

            override suspend fun getMovieDetail(id: Int, apiKey: String) = throw failure
        },
        key
    )

    @Before
    fun before() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun after() = Dispatchers.resetMain()

    @Test
    fun `home opens without articles`() = runTest {
        for (failure in failures) {
            assertTrue(HomeViewModel(articles(failure)).articlesList.value.isEmpty())
        }
    }

    @Test
    fun `materials open without articles and films`() = runTest {
        for (failure in failures) {
            val materials = MaterialsViewModel(films(failure, key = "own key"), articles(failure))
            assertTrue(materials.articlesList.value.isEmpty())
            assertTrue(materials.movieList.value.isEmpty())
        }
    }

    @Test
    fun `an answer without a list is empty`() = runTest {
        val empty = Gson().fromJson("{}", ArticlesResponse::class.java)
        val repository = ArticleRepository(
            object : ApiServiceArticle {
                override suspend fun getArticle() = empty
            }
        )
        assertTrue(HomeViewModel(repository).articlesList.value.isEmpty())
    }

    @Test
    fun `without a key nobody asks for films`() = runTest {
        assertTrue(films(IllegalStateException("asked for films"), key = "").getNews().isEmpty())
    }
}
