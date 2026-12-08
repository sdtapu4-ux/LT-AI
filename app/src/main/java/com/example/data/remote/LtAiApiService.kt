package com.example.data.remote

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface LtAiApiService {
    @POST("api/v1/auth/register")
    suspend fun register(@Body request: AuthRequestDto): Response<AuthResponseDto>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: AuthRequestDto): Response<AuthResponseDto>

    @POST("api/v1/auth/logout")
    suspend fun logout(@Header("Authorization") authHeader: String): Response<Unit>

    @POST("api/v1/chat")
    suspend fun chat(
        @Header("Authorization") authHeader: String?,
        @Body request: ChatRequestDto
    ): Response<ChatResponseDto>

    @POST("api/v1/chat/cancel")
    suspend fun cancelChat(
        @Header("Authorization") authHeader: String?,
        @Body request: CancelRequestDto
    ): Response<Unit>

    @Multipart
    @POST("api/v1/documents/upload")
    suspend fun uploadDocument(
        @Header("Authorization") authHeader: String?,
        @Part file: MultipartBody.Part
    ): Response<DocumentUploadResponseDto>

    @GET("api/v1/documents")
    suspend fun listDocuments(
        @Header("Authorization") authHeader: String?
    ): Response<List<RemoteDocumentDto>>

    @DELETE("api/v1/documents/{id}")
    suspend fun deleteDocument(
        @Header("Authorization") authHeader: String?,
        @Path("id") id: String
    ): Response<Unit>

    @GET("api/v1/models")
    suspend fun getModels(): Response<ModelsListResponseDto>

    @GET("api/v1/models/status")
    suspend fun getModelsStatus(): Response<ModelsListResponseDto>

    @GET("api/v1/user/profile")
    suspend fun getProfile(@Header("Authorization") authHeader: String): Response<UserProfileDto>

    @DELETE("api/v1/conversations/{id}")
    suspend fun deleteConversation(
        @Header("Authorization") authHeader: String?,
        @Path("id") id: String
    ): Response<Unit>

    @GET("api/v1/usage")
    suspend fun getUsage(@Header("Authorization") authHeader: String?): Response<UsageSummaryDto>

    @GET("api/v1/search")
    suspend fun webSearch(
        @Header("Authorization") authHeader: String?,
        @Query("q") query: String
    ): Response<WebSearchResponseDto>

    @GET("api/v1/health")
    suspend fun getHealth(): Response<HealthResponseDto>
}
