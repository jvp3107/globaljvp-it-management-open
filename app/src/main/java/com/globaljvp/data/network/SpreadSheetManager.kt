package com.globaljvp.data.network

import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException

/**
 * Kotlin implementation of the SpreadSheetManager for direct OkHttp interactions.
 */
class SpreadSheetManager {

    companion object {
        private const val SCRIPT_URL = ApiClient.DEFAULT_BASE_URL + "exec"
    }

    private val client = OkHttpClient()

    fun updateTicketStatus(ticketId: String, newStatus: String, adminName: String) {
        try {
            // 1. Construct the JSON Payload
            val jsonPayload = JSONObject().apply {
                // --- THE 3 MANDATORY ENGINE COMMANDS ---
                put("action", "db_upsert")
                put("target_sheet", "Tickets")
                put("primary_key", "id")

                // --- THE DATA YOU WANT TO MODIFY ---
                put("id", ticketId)
                put("status", newStatus)
                put("assigned_to", adminName)
            }

            // 2. Build the HTTP POST Request
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = jsonPayload.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(SCRIPT_URL)
                .post(body)
                .build()

            // 3. Execute Asynchronously
            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    println("Network Error: Failed to reach Google Script.")
                    e.printStackTrace()
                }

                override fun onResponse(call: Call, response: Response) {
                    if (response.isSuccessful) {
                        val responseData = response.body?.string()
                        println("Database Response: $responseData")
                    }
                }
            })

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
