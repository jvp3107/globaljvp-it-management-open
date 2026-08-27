package com.globaljvp.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ClientVisit(
    @Json(name = "id") val id: String = "",
    @Json(name = "company") val company: String = "",
    @Json(name = "technician") val technician: String = "",
    @Json(name = "date") val date: String = "",
    @Json(name = "time_in") val timeIn: String = "",
    @Json(name = "time_out") val timeOut: String = "",
    @Json(name = "duration") val duration: String = "",
    @Json(name = "device_details") val deviceDetails: String = "",
    @Json(name = "photo_url") val photoUrl: String = "",
    @Json(name = "documents") val documents: String = "", // Comma separated URLs
    @Json(name = "address") val address: String = "",
    @Json(name = "latitude") val latitude: String = "",
    @Json(name = "longitude") val longitude: String = "",
    @Json(name = "client_phone") val clientPhone: String = "",
    @Json(name = "client_contact") val clientContact: String = "",
    @Json(name = "time_log") val timeLog: String = "" // Detailed log of multiple segments
)

data class VisitSegment(
    val timeIn: String,
    val timeOut: String,
    val durationMs: Long
)
