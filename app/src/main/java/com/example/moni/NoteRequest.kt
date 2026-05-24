package com.example.moni

data class NoteRequest @JvmOverloads constructor(
    val title: String,
    val content: String,
    val amount: Double = 0.0,
    val currency: String = "VND",
    val type: String = "EXPENSE",
    val imageUrl: String? = null,
    val recurringId: String? = null
)
