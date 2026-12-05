package com.techkadak.appradar.data.remote

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.*

interface BackendApiService {
    @GET("api/health")
    suspend fun health(): Response<JsonObject>

    @GET("api/catalog")
    suspend fun getCatalog(): Response<JsonObject>

    @GET("api/daily-10")
    suspend fun getDaily10(@Query("date") date: String? = null): Response<JsonObject>

    @GET("api/apps/{id}/reviews")
    suspend fun getReviews(@Path("id") appId: String): Response<JsonObject>

    @POST("api/apps/{id}/reviews")
    suspend fun submitReview(
        @Path("id") appId: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<JsonObject>

    @POST("api/reviews/{id}/helpful")
    suspend fun markHelpful(@Path("id") reviewId: String): Response<JsonObject>

    @POST("api/reviews/{id}/report")
    suspend fun reportReview(
        @Path("id") reviewId: String,
        @Body body: Map<String, String>
    ): Response<JsonObject>

    @POST("api/ai/recommend")
    suspend fun aiRecommend(@Body body: Map<String, @JvmSuppressWildcards Any>): Response<JsonObject>

    @POST("api/analytics/event")
    suspend fun logAnalyticsEvent(@Body body: Map<String, @JvmSuppressWildcards Any>): Response<JsonObject>

    // Admin Endpoints (all require authenticated Bearer JWT from backend login)
    @POST("api/admin/login")
    suspend fun adminLogin(@Body body: Map<String, String>): Response<JsonObject>

    @GET("api/admin/metrics")
    suspend fun adminMetrics(@Header("Authorization") bearer: String): Response<JsonObject>

    @POST("api/admin/apps")
    suspend fun adminUpsertApp(
        @Header("Authorization") bearer: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<JsonObject>

    @DELETE("api/admin/apps/{id}")
    suspend fun adminDeleteApp(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): Response<JsonObject>

    @POST("api/admin/daily-10/publish")
    suspend fun adminPublishDaily10(
        @Header("Authorization") bearer: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<JsonObject>

    @GET("api/admin/ai-config")
    suspend fun adminGetAiConfig(@Header("Authorization") bearer: String): Response<JsonObject>

    @PUT("api/admin/ai-config")
    suspend fun adminSaveAiConfig(
        @Header("Authorization") bearer: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<JsonObject>

    @POST("api/admin/ai-config/models")
    suspend fun adminFetchAiModels(
        @Header("Authorization") bearer: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<JsonObject>

    @POST("api/admin/ai-config/test")
    suspend fun adminTestAiConfig(
        @Header("Authorization") bearer: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<JsonObject>

    @GET("api/admin/moderation")
    suspend fun adminGetModeration(@Header("Authorization") bearer: String): Response<JsonObject>

    @POST("api/admin/moderation/action")
    suspend fun adminModerationAction(
        @Header("Authorization") bearer: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<JsonObject>
}
