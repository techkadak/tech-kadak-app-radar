package com.techkadak.appradar.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

data class GhAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerializedName("browser_download_url") val downloadUrl: String = "",
    @SerializedName("content_type") val contentType: String = ""
)

data class GhReleaseDto(
    @SerializedName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerializedName("published_at") val publishedAt: String? = null,
    @SerializedName("html_url") val htmlUrl: String = "",
    val assets: List<GhAssetDto> = emptyList()
)

data class GhOwnerDto(
    val login: String = "",
    @SerializedName("avatar_url") val avatarUrl: String = ""
)

data class GhLicenseDto(
    @SerializedName("spdx_id") val spdxId: String? = null,
    val name: String? = null
)

data class GhRepoDto(
    @SerializedName("full_name") val fullName: String = "",
    val name: String = "",
    val description: String? = null,
    @SerializedName("stargazers_count") val stars: Int = 0,
    @SerializedName("html_url") val htmlUrl: String = "",
    val homepage: String? = null,
    @SerializedName("pushed_at") val pushedAt: String? = null,
    val owner: GhOwnerDto = GhOwnerDto(),
    val license: GhLicenseDto? = null
)

data class GhSearchResponseDto(
    @SerializedName("total_count") val totalCount: Int = 0,
    val items: List<GhRepoDto> = emptyList()
)

interface GitHubApiService {
    @GET("repos/{owner}/{repo}")
    suspend fun getRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("If-None-Match") etag: String? = null
    ): Response<GhRepoDto>

    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("If-None-Match") etag: String? = null
    ): Response<GhReleaseDto>

    @GET("repos/{owner}/{repo}/releases")
    suspend fun getReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 5
    ): Response<List<GhReleaseDto>>

    @GET("search/repositories")
    suspend fun searchAndroidRepos(
        @Query("q") query: String,
        @Query("sort") sort: String = "stars",
        @Query("per_page") perPage: Int = 12
    ): Response<GhSearchResponseDto>
}
