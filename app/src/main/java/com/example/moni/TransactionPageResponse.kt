package com.example.moni

import com.google.gson.annotations.SerializedName

data class TransactionPageResponse(
    val items: List<NoteItem> = emptyList(),
    val page: Int = 1,
    val limit: Int = 50,
    val total: Int = 0,
    @SerializedName("totalPages") val totalPages: Int = 1
)
