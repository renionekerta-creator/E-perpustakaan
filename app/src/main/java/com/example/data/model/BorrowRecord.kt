package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "borrow_records")
data class BorrowRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val bookTitle: String,
    val memberName: String,
    val borrowDate: Long, // timestamp in ms
    val dueDate: Long,    // timestamp in ms (e.g. +7 days)
    val returnDate: Long? = null, // timestamp in ms if returned
    val status: String // "DIPINJAM", "DIKEMBALIKAN", "TERLAMBAT"
)
