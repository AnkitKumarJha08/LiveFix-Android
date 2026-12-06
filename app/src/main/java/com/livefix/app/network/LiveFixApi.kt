package com.livefix.app.network

import com.livefix.app.model.AuthRequest
import com.livefix.app.model.AuthResponse
import com.livefix.app.model.Issue
import com.livefix.app.model.WorkerInfo
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

interface LiveFixApi {
    @POST("api/auth/register")
    suspend fun register(@Body request: AuthRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body request: AuthRequest): AuthResponse

    @GET("api/workers")
    suspend fun getWorkers(): List<WorkerInfo>

    @GET("api/issues")
    suspend fun getIssues(): List<Issue>

    @Multipart
    @POST("api/issues")
    suspend fun createIssue(
        @Part("title") title: RequestBody,
        @Part("category") category: RequestBody,
        @Part("description") description: RequestBody,
        @Part("latitude") latitude: RequestBody,
        @Part("longitude") longitude: RequestBody,
        @Part("citizen_email") citizenEmail: RequestBody,
        @Part photo: MultipartBody.Part?
    ): Issue

    @PATCH("api/issues/{id}")
    suspend fun adminUpdateIssue(
        @Path("id") id: Int,
        @Query("status") status: String,
        @Query("worker_name") workerName: String? = null,
        @Query("worker_email") workerEmail: String? = null,
        @Query("work_notes") workNotes: String? = null
    ): Issue

    @Multipart
    @POST("api/issues/{id}/work-update")
    suspend fun workerUpdateIssue(
        @Path("id") id: Int,
        @Part("status") status: RequestBody,
        @Part("work_notes") workNotes: RequestBody,
        @Part proof_photo: MultipartBody.Part?
    ): Issue
}

object RetrofitClient {
    const val BASE_URL = "http://10.0.2.2:8000/"
    private const val WS_URL = "ws://10.0.2.2:8000/ws/updates"

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .build()

    val api: LiveFixApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LiveFixApi::class.java)
    }

    fun connectWebSocket(onMessageReceived: (String) -> Unit): WebSocket {
        val request = Request.Builder().url(WS_URL).build()
        return okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                onMessageReceived(text)
            }
        })
    }
}