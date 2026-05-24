package com.example.moni

import com.google.gson.annotations.SerializedName

data class NoteItem(
    @SerializedName("_id") val id: String?,
    val title: String?,
    val content: String?,
    val amount: Double?,
    val currency: String? = "VND",
    val type: String? = "EXPENSE",
    val imageUrl: String? = null,
    val recurringId: String? = null,
    val userId: String?,
    val createdAt: String?,
    val updatedAt: String?
)

data class DeleteResponse(
    val message: String?
)

data class FcmTokenRequest(
    val token: String
)
