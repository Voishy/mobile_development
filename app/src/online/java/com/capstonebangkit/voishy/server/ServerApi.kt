package com.capstonebangkit.voishy.server

import com.capstonebangkit.voishy.data.WeakWord
import com.capstonebangkit.voishy.scoring.SoundScore
import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

/** The part of openapi.json in cloud_computing that the app uses. Its numbers start at 1. */
interface ServerApi {
    @POST("v1/devices")
    suspend fun register(@Body phone: NewPhone): Response<NewKey>

    @DELETE("v1/device")
    suspend fun erase(@Header(KEY) key: String): Response<Unit>

    @GET("v1/articles")
    suspend fun articles(@Header(KEY) key: String): Response<List<TitleBody>>

    @GET("v1/articles/{id}")
    suspend fun article(@Header(KEY) key: String, @Path("id") id: Int): Response<ArticleBody>

    @GET("v1/report")
    suspend fun report(@Header(KEY) key: String): Response<ReportBody>

    /** [article] and [sentence] are null for a text that the user wrote. */
    @Multipart
    @POST("v1/scores")
    suspend fun score(
        @Header(KEY) key: String,
        @Part audio: MultipartBody.Part,
        @Part("text") text: RequestBody,
        @Part("article") article: RequestBody?,
        @Part("sentence") sentence: RequestBody?
    ): Response<ScoresBody>
}

private const val KEY = "Authorization"

class NewPhone(val number: String)
class NewKey(val key: String)
class TitleBody(val id: Int, val title: String, val level: String)
class ArticleBody(val title: String, val level: String, val sentences: List<SentenceBody>)
class SentenceBody(val number: Int, val text: String)
class ReportBody(
    val practices: Int,
    @SerializedName("finished_articles") val finished: Set<Int>,
    val weeks: List<WeekBody>,
    val words: List<WeakWord>
)
class WeekBody(val start: String, val practices: Int, val score: Double?)
class ScoresBody(val score: Double, val words: List<WordBody>)
class WordBody(
    val text: String,
    val start: Int,
    val end: Int,
    val score: Double,
    @SerializedName("needs_practice") val needsPractice: Boolean,
    val sounds: List<SoundScore>
)
class ProblemBody(val code: String?, val words: List<String>?)
