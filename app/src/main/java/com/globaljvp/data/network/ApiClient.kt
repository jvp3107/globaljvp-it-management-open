package com.globaljvp.data.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    const val DEFAULT_BASE_URL = "https://script.google.com/macros/s/AKfycbzUtwju4tELvUTYBlVCWYTFp5LZ7cCkNbhWFzy081HHhABPPLzFUS4xjjBvhIO699wS/"
    
    @Volatile
    var authBaseUrl: String = "https://script.google.com/macros/s/AKfycbz7tA_SYkLXzIxmeHEXFMQy70VB47cZrGjsh-qHjjjOvJVRHPBFCTAUI0QerWQKSXKZKQ/"
        private set

    @Volatile
    var currentBaseUrl: String = DEFAULT_BASE_URL
        private set

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS // Optimization: Reduce logging overhead
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    @Volatile
    private var retrofitInstance: Retrofit = buildRetrofit(DEFAULT_BASE_URL)

    @Volatile
    private var serviceInstance: SpreadApiService = retrofitInstance.create(SpreadApiService::class.java)

    val service: SpreadApiService
        get() = serviceInstance

    private fun normalizeBaseUrl(rawUrl: String): String {
        var clean = rawUrl.trim()
        if (clean.endsWith("/exec")) {
            clean = clean.substring(0, clean.length - 5)
        } else if (clean.endsWith("exec")) {
            clean = clean.substring(0, clean.length - 4)
        }
        return if (clean.endsWith("/")) clean else "$clean/"
    }

    private fun buildRetrofit(baseUrl: String): Retrofit {
        val normalizedUrl = normalizeBaseUrl(baseUrl)
        return Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun updateBaseUrl(newUrl: String) {
        if (newUrl.isNotBlank()) {
            val formattedUrl = normalizeBaseUrl(newUrl)
            currentBaseUrl = formattedUrl
            retrofitInstance = buildRetrofit(formattedUrl)
            serviceInstance = retrofitInstance.create(SpreadApiService::class.java)
        }
    }

    fun updateAuthBaseUrl(newUrl: String) {
        if (newUrl.isNotBlank()) {
            authBaseUrl = normalizeBaseUrl(newUrl)
        }
    }

    // Force strict text/plain so Google Apps Script parses e.postData.contents properly
    fun createJsonBody(jsonString: String): RequestBody {
        return jsonString.toRequestBody("text/plain;charset=utf-8".toMediaType())
    }

    /**
     * Executes a POST payload directly and returns the raw response string and success status.
     * Guarantees compatibility with all Google Apps Script deployment configurations.
     */
    suspend fun executeRawPost(payloadJson: String, customUrl: String? = null): Pair<Boolean, String> {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val base = if (!customUrl.isNullOrBlank()) normalizeBaseUrl(customUrl) else currentBaseUrl
                val targetUrl = "${base}exec"

                // IMPORTANT: Google Apps Script requires text/plain to correctly parse the body contents
                val body = payloadJson.toRequestBody("text/plain;charset=utf-8".toMediaType())
                val request = okhttp3.Request.Builder()
                    .url(targetUrl)
                    .post(body)
                    .build()

                val response = okHttpClient.newCall(request).execute()
                val rawBody = response.body?.string() ?: ""
                val code = response.code

                // Lenient success check: If it's 200 OK and contains JSON-like content or data markers
                val isSuccess = response.isSuccessful && (
                    rawBody.contains("success", ignoreCase = true) ||
                    rawBody.contains("\"status\":", ignoreCase = true) ||
                    rawBody.contains("\"tickets\":", ignoreCase = true) ||
                    rawBody.contains("\"data\":", ignoreCase = true) ||
                    rawBody.contains("updated", ignoreCase = true) ||
                    rawBody.contains("ok", ignoreCase = true) ||
                    (rawBody.startsWith("[") && rawBody.endsWith("]")) // Raw array
                )

                Pair(isSuccess, "HTTP $code: $rawBody")
            } catch (e: Exception) {
                Pair(false, "Connection error: ${e.localizedMessage ?: e.message}")
            }
        }
    }

    /**
     * Executes a POST payload specifically for the User & Company Database.
     */
    suspend fun executeUserDbPost(payloadJson: String): Pair<Boolean, String> {
        return executeRawPost(payloadJson, authBaseUrl)
    }

    /**
     * Specifically uploads an image to the SpreadIT Google Drive Engine.
     */
    suspend fun uploadFile(
        base64Data: String,
        fileName: String,
        mimeType: String,
        role: String,
        company: String,
        userName: String,
        isITStaff: Boolean = true
    ): Pair<Boolean, String> {
        val payload = org.json.JSONObject().apply {
            put("action", "upload_file")
            put("fileData", base64Data)
            put("fileName", fileName)
            put("fileMimeType", mimeType)
            
            // User snippet keys
            put("isITStaff", isITStaff)
            put("uploaderName", userName)
            put("company", company)
            
            // Legacy/Extra keys for backward compatibility
            put("role", role)
            put("name", userName)
        }.toString()

        val result = executeRawPost(payload)
        return if (result.first) {
            try {
                val json = org.json.JSONObject(result.second.substringAfter(": "))
                val url = json.optString("file_url", "")
                Pair(true, url)
            } catch (e: Exception) {
                Pair(false, "Failed to parse drive link: ${result.second}")
            }
        } else {
            result
        }
    }
}


