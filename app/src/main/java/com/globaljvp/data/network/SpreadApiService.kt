package com.globaljvp.data.network

import com.globaljvp.data.model.ActionResponse
import com.globaljvp.data.model.SettingsResponse
import com.globaljvp.data.model.TicketResponse
import com.globaljvp.data.model.UserListResponse
import com.globaljvp.data.model.UserResponse
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

public interface SpreadApiService {

    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun getTickets(@Body payload: RequestBody): Response<TicketResponse>

    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun loginAdmin(@Body payload: RequestBody): Response<UserResponse>

    // This is the endpoint that updates your tickets!
    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun executeAction(@Body payload: RequestBody): Response<ActionResponse>

    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun getUsers(@Body payload: RequestBody): Response<UserListResponse>

    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun getSettings(@Body payload: RequestBody): Response<SettingsResponse>

    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun saveSettings(@Body payload: RequestBody): Response<ActionResponse>

    // Generic DB Engine Routes
    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun dbRead(@Body payload: RequestBody): Response<UserListResponse>

    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun dbUpsert(@Body payload: RequestBody): Response<ActionResponse>

    @Headers("Content-Type: text/plain;charset=utf-8")
    @POST("exec")
    suspend fun dbDelete(@Body payload: RequestBody): Response<ActionResponse>
}


