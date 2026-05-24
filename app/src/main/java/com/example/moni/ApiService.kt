package com.example.moni



import retrofit2.Call

import retrofit2.http.Body

import retrofit2.http.DELETE

import retrofit2.http.GET

import retrofit2.http.POST

import retrofit2.http.PUT

import retrofit2.http.Path

import retrofit2.http.Query



interface ApiService {

    @GET("/api/transactions")

    fun getTransactions(

        @Query("page") page: Int,

        @Query("limit") limit: Int

    ): Call<TransactionPageResponse>



    @GET("/api/transactions/{id}")

    fun getTransaction(@Path("id") id: String): Call<NoteItem>



    @POST("/api/transactions")

    fun createTransaction(@Body request: NoteRequest): Call<NoteItem>



    @PUT("/api/transactions/{id}")

    fun updateTransaction(@Path("id") id: String, @Body request: NoteRequest): Call<NoteItem>



    @DELETE("/api/transactions/{id}")

    fun deleteTransaction(@Path("id") id: String): Call<DeleteResponse>



    @POST("/api/users/login")

    fun login(): Call<LoginResponse>



    @POST("/api/users/me/fcm-token")

    fun updateFcmToken(@Body body: FcmTokenRequest): Call<LoginResponse>

}

