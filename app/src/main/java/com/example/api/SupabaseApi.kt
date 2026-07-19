package com.example.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import com.squareup.moshi.JsonClass

interface SupabaseApi {
    @GET("rest/v1/app_config")
    suspend fun getAppConfig(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "key,value"
    ): List<AppConfigRow>

    @GET("rest/v1/dramas")
    suspend fun getDramas(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*"
    ): List<SupabaseDrama>

    @GET("rest/v1/episodes")
    suspend fun getEpisodes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*"
    ): List<SupabaseEpisode>

    @GET("rest/v1/profiles")
    suspend fun getProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("id") idFilter: String
    ): List<SupabaseProfile>

    @POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body profile: SupabaseProfile
    ): Response<Unit>

    @GET("rest/v1/user_balances")
    suspend fun getUserBalance(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("user_id") userIdFilter: String
    ): List<SupabaseUserBalance>

    @POST("rest/v1/user_balances")
    suspend fun upsertUserBalance(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates",
        @Body balance: SupabaseUserBalance
    ): Response<Unit>

    @GET("rest/v1/unlocked_episodes")
    suspend fun getUnlockedEpisodes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("user_id") userIdFilter: String
    ): List<SupabaseUnlockedEpisode>

    @POST("rest/v1/unlocked_episodes")
    suspend fun insertUnlockedEpisode(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Body unlock: SupabaseUnlockedEpisode
    ): Response<Unit>
}

@JsonClass(generateAdapter = true)
data class AppConfigRow(
    val key: String,
    val value: String
)

@JsonClass(generateAdapter = true)
data class SupabaseDrama(
    val id: Int,
    val title: String,
    val cover_url: String?,
    val description: String?,
    val genre: String?,
    val episodes_count: Int,
    val views: Int
)

@JsonClass(generateAdapter = true)
data class SupabaseEpisode(
    val id: Int,
    val drama_id: Int,
    val episode_number: Int,
    val title: String,
    val video_url: String,
    val is_free: Boolean
)

@JsonClass(generateAdapter = true)
data class SupabaseProfile(
    val id: String,
    val nickname: String,
    val avatar_emoji: String,
    val phone_number: String?,
    val vip_level: String,
    val is_vip: Boolean
)

@JsonClass(generateAdapter = true)
data class SupabaseUserBalance(
    val user_id: String,
    val coins: Int,
    val spins: Int
)

@JsonClass(generateAdapter = true)
data class SupabaseUnlockedEpisode(
    val id: Long? = null,
    val user_id: String,
    val drama_id: Int,
    val episode_number: Int
)
