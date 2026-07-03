package com.example.data.local

import androidx.room.*
import com.example.data.model.Book
import com.example.data.model.BorrowRecord
import com.example.data.model.WishlistItem
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY title ASC")
    fun getAllBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE category = :category ORDER BY title ASC")
    fun getBooksByCategory(category: String): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY title ASC")
    fun searchBooks(query: String): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBookById(id: Long): Book?

    @Query("SELECT * FROM borrow_records WHERE id = :id")
    suspend fun getBorrowRecordById(id: Long): BorrowRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<Book>)

    @Update
    suspend fun updateBook(book: Book)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBorrowRecord(record: BorrowRecord)

    @Update
    suspend fun updateBorrowRecord(record: BorrowRecord)

    @Query("SELECT * FROM borrow_records ORDER BY borrowDate DESC")
    fun getAllBorrowRecords(): Flow<List<BorrowRecord>>

    @Query("SELECT * FROM borrow_records WHERE memberName = :memberName ORDER BY borrowDate DESC")
    fun getBorrowRecordsByMember(memberName: String): Flow<List<BorrowRecord>>

    @Query("SELECT COUNT(*) FROM books")
    suspend fun getBookCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItem)

    @Query("DELETE FROM wishlist_items WHERE memberName = :memberName AND bookId = :bookId")
    suspend fun deleteWishlistItem(memberName: String, bookId: Long)

    @Query("SELECT * FROM wishlist_items WHERE memberName = :memberName")
    fun getWishlistByMember(memberName: String): Flow<List<WishlistItem>>

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist_items WHERE memberName = :memberName AND bookId = :bookId)")
    suspend fun isBookInWishlist(memberName: String, bookId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: com.example.data.model.BookReview)

    @Query("SELECT * FROM book_reviews WHERE bookId = :bookId ORDER BY timestamp DESC")
    fun getReviewsForBook(bookId: Long): Flow<List<com.example.data.model.BookReview>>
}
