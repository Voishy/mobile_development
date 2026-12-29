package com.capstonebangkit.voishy.ui.screen

import com.capstonebangkit.voishy.data.ArticleRepository
import com.capstonebangkit.voishy.data.Repository
import com.capstonebangkit.voishy.data.network.ApiService
import com.capstonebangkit.voishy.data.network.ApiServiceArticle
import com.capstonebangkit.voishy.ui.screen.home.HomeViewModel
import com.capstonebangkit.voishy.ui.screen.materials.MaterialsViewModel
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The article server of 2023 is gone. The app must still open. */
@OptIn(ExperimentalCoroutinesApi::class)
class NoServerTest {
    private val articles = ArticleRepository.getInstance(
        object : ApiServiceArticle {
            override suspend fun getArticle() = throw IOException("no server")
        }
    )

    /** Without a key no request may be made. */
    private val films = Repository.getInstance(
        object : ApiService {
            override suspend fun getTopRatedMovie(apiKey: String) = error("asked for films")

            override suspend fun getMovieDetail(id: Int, apiKey: String) = error("asked for a film")
        }
    )

    @Before
    fun before() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun after() = Dispatchers.resetMain()

    @Test
    fun `home opens without articles`() = runTest {
        assertTrue(HomeViewModel(articles).articlesList.value.isEmpty())
    }

    @Test
    fun `materials open without articles and films`() = runTest {
        val materials = MaterialsViewModel(films, articles)
        assertTrue(materials.articlesList.value.isEmpty())
        assertTrue(materials.movieList.value.isEmpty())
    }
}
