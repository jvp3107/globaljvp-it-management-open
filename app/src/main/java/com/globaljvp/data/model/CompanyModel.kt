package com.globaljvp.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CompanyModel(
    @Json(name = "company") val name: String = "",
    @Json(name = "address") val address: String = "",
    @Json(name = "domain") val domain: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "it_contact") val itContact: String = "",
    @Json(name = "website") val website: String = "",
    @Json(name = "notes") val notes: String = "",
    @Json(name = "created_date") val createdDate: String = "", @Json(name = "latitude") val latitude: String? = null, @Json(name = "longitude") val longitude: String? = null,
    @Json(name = "change_logs") val changeLogs: String? = null
)

@JsonClass(generateAdapter = true)
data class CompanyResponse(
    @Json(name = "status") val status: String = "",
    @Json(name = "companies") val companies: List<CompanyModel>? = null,
    @Json(name = "message") val message: String? = null
)
