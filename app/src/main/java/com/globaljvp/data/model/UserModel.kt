package com.globaljvp.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserModel(
    @Json(name = "email") val email: String = "",
    @Json(name = "company") val company: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "role") val role: String = "Client",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "manager") val manager: String = "",
    @Json(name = "status") val status: String = "Active",
    @Json(name = "created_date") val createdDate: String = "", @Json(name = "lastLocation") val lastLocation: String = "",
    @Json(name = "requires2fa") val requires2fa: Boolean = false,
    @Json(name = "current2faCode") val current2faCode: String = ""
)

@JsonClass(generateAdapter = true)
data class UserListResponse(
    @Json(name = "status") val status: String? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "users") val users: List<UserModel>? = null,
    @Json(name = "companies") val companies: List<String>? = null,
    @Json(name = "data") val dbData: List<CompanyModel>? = null
)

@JsonClass(generateAdapter = true)
data class SettingsResponse(
    @Json(name = "status") val status: String? = null,
    @Json(name = "settings") val settings: Map<String, String>? = null
)

data class PlatformSettings(
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val enableTelegram: Boolean = true,
    val enableEmail: Boolean = true,
    val scriptDatabaseUrl: String = "https://script.google.com/macros/s/AKfycbzUtwju4tELvUTYBlVCWYTFp5LZ7cCkNbhWFzy081HHhABPPLzFUS4xjjBvhIO699wS/exec",
    val passwordDatabaseUrl: String = "https://script.google.com/macros/s/AKfycbz7tA_SYkLXzIxmeHEXFMQy70VB47cZrGjsh-qHjjjOvJVRHPBFCTAUI0QerWQKSXKZKQ/exec",
    val autoSyncIntervalSec: Int = 30
)
