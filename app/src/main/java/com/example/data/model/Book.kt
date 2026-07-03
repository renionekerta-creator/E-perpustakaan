package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val category: String,
    val description: String,
    val totalCopies: Int,
    val availableCopies: Int,
    val coverGradientStart: String, // Hex color for cover gradient
    val coverGradientEnd: String,   // Hex color for cover gradient
    val coverIconName: String,      // Icon descriptor (e.g., "book", "code", "science")
    val publishYear: Int,
    val pages: Int,
    val externalMediaUrl: String? = "",
    val ratingSum: Int = 0,
    val ratingCount: Int = 0
) {
    val averageRating: Double
        get() = if (ratingCount > 0) ratingSum.toDouble() / ratingCount else 0.0
}
