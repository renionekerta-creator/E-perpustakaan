package com.example.data.model

import androidx.room.Entity

@Entity(tableName = "wishlist_items", primaryKeys = ["memberName", "bookId"])
data class WishlistItem(
    val memberName: String,
    val bookId: Long
)
