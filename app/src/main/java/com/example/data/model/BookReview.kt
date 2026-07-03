package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "book_reviews")
data class BookReview(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val reviewerName: String,
    val rating: Int, // 1 to 5
    val comment: String,
    val timestamp: Long
)
