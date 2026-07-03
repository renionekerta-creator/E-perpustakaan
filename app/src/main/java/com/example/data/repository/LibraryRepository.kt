package com.example.data.repository

import com.example.data.local.BookDao
import com.example.data.model.Book
import com.example.data.model.BorrowRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class LibraryRepository(private val bookDao: BookDao) {

    fun getBooks(query: String = "", category: String = "Semua"): Flow<List<Book>> {
        return if (query.isNotEmpty()) {
            bookDao.searchBooks(query)
        } else if (category != "Semua") {
            bookDao.getBooksByCategory(category)
        } else {
            bookDao.getAllBooks()
        }
    }

    fun getAllBorrowRecords(): Flow<List<BorrowRecord>> = bookDao.getAllBorrowRecords()

    fun getBorrowRecordsByMember(memberName: String): Flow<List<BorrowRecord>> = 
        bookDao.getBorrowRecordsByMember(memberName)

    suspend fun seedDatabaseIfEmpty() {
        val count = bookDao.getBookCount()
        if (count == 0) {
            val defaultBooks = listOf(
                Book(
                    title = "Laskar Pelangi",
                    author = "Andrea Hirata",
                    category = "Fiksi",
                    description = "Kisah inspiratif tentang perjuangan sepuluh anak di Belitung dalam menempuh pendidikan di sekolah yang penuh keterbatasan namun kaya akan mimpi.",
                    totalCopies = 5,
                    availableCopies = 5,
                    coverGradientStart = "#FF0F7B",
                    coverGradientEnd = "#FF9800",
                    coverIconName = "brush",
                    publishYear = 2005,
                    pages = 529
                ),
                Book(
                    title = "Bumi",
                    author = "Tere Liye",
                    category = "Fiksi",
                    description = "Petualangan seru tiga remaja—Raib, Seli, dan Ali—yang memiliki kemampuan luar biasa di dunia paralel Bumi yang penuh dengan misteri teknologi.",
                    totalCopies = 3,
                    availableCopies = 3,
                    coverGradientStart = "#00F2FE",
                    coverGradientEnd = "#4FACFE",
                    coverIconName = "public",
                    publishYear = 2014,
                    pages = 440
                ),
                Book(
                    title = "Sapiens",
                    author = "Yuval Noah Harari",
                    category = "Sejarah",
                    description = "Eksplorasi mendalam tentang sejarah umat manusia, mulai dari revolusi kognitif hingga revolusi ilmiah yang mengubah Homo Sapiens menjadi penguasa planet.",
                    totalCopies = 4,
                    availableCopies = 4,
                    coverGradientStart = "#11998e",
                    coverGradientEnd = "#38ef7d",
                    coverIconName = "history",
                    publishYear = 2011,
                    pages = 512
                ),
                Book(
                    title = "Filosofi Teras",
                    author = "Henry Manampiring",
                    category = "Sastra",
                    description = "Panduan praktis berlandaskan filsafat Stoisisme kuno untuk mengatasi kecemasan mental dan emosi negatif dalam kehidupan modern sehari-hari.",
                    totalCopies = 6,
                    availableCopies = 6,
                    coverGradientStart = "#3A1C71",
                    coverGradientEnd = "#D76D77",
                    coverIconName = "menu_book",
                    publishYear = 2018,
                    pages = 320
                ),
                Book(
                    title = "Atomic Habits",
                    author = "James Clear",
                    category = "Bisnis",
                    description = "Cara mudah dan terbukti untuk membangun kebiasaan baik dan menghilangkan kebiasaan buruk dengan memanfaatkan kekuatan perubahan kecil 1% setiap hari.",
                    totalCopies = 5,
                    availableCopies = 5,
                    coverGradientStart = "#FF512F",
                    coverGradientEnd = "#DD2476",
                    coverIconName = "trending_up",
                    publishYear = 2018,
                    pages = 320
                ),
                Book(
                    title = "Zero to One",
                    author = "Peter Thiel",
                    category = "Bisnis",
                    description = "Catatan penting tentang bagaimana membangun masa depan baru dengan menciptakan inovasi radikal dari nol menjadi satu, bukan menduplikasi yang sudah ada.",
                    totalCopies = 3,
                    availableCopies = 3,
                    coverGradientStart = "#4e54c8",
                    coverGradientEnd = "#8f94fb",
                    coverIconName = "lightbulb",
                    publishYear = 2014,
                    pages = 224
                ),
                Book(
                    title = "Pengantar Teknologi Informasi",
                    author = "Janner Simarmata",
                    category = "Teknologi",
                    description = "Buku fundamental tentang infrastruktur sistem teknologi informasi, konsep internet, basis data, keamanan jaringan, dan tren masa depan komputasi.",
                    totalCopies = 5,
                    availableCopies = 5,
                    coverGradientStart = "#00c6ff",
                    coverGradientEnd = "#0072ff",
                    coverIconName = "computer",
                    publishYear = 2020,
                    pages = 280
                ),
                Book(
                    title = "Kecerdasan Buatan (AI) Praktis",
                    author = "Prof. Dr. Eng",
                    category = "Teknologi",
                    description = "Panduan mendasar mengenai machine learning, deep learning, NLP, dan implementasi kecerdasan buatan dalam mempermudah kehidupan manusia.",
                    totalCopies = 4,
                    availableCopies = 4,
                    coverGradientStart = "#30cfd0",
                    coverGradientEnd = "#330867",
                    coverIconName = "psychology",
                    publishYear = 2022,
                    pages = 250,
                    externalMediaUrl = "https://www.youtube.com/watch?v=mJeNghZXtMo"
                ),
                Book(
                    title = "Kosmos",
                    author = "Carl Sagan",
                    category = "Sains",
                    description = "Perjalanan ilmiah menyusuri misteri alam semesta, asal-usul kehidupan, eksplorasi antariksa, sains modern, dan masa depan peradaban manusia.",
                    totalCopies = 2,
                    availableCopies = 2,
                    coverGradientStart = "#020024",
                    coverGradientEnd = "#090979",
                    coverIconName = "rocket_launch",
                    publishYear = 1980,
                    pages = 396
                ),
                Book(
                    title = "Fisika Quantum Pemula",
                    author = "Alastair Rae",
                    category = "Sains",
                    description = "Penjelasan sederhana tentang konsep-konsep revolusioner fisika kuantum yang mendasari pembentukan materi alam semesta mikroskopis.",
                    totalCopies = 3,
                    availableCopies = 3,
                    coverGradientStart = "#fc4a1a",
                    coverGradientEnd = "#f7b733",
                    coverIconName = "blur_on",
                    publishYear = 2005,
                    pages = 180
                ),
                Book(
                    title = "Matematika Wajib Kelas XII",
                    author = "Kementerian Pendidikan",
                    category = "Pelajaran",
                    description = "Buku teks pelajaran matematika wajib sekolah menengah atas kelas 12 kurikulum merdeka yang mencakup geometri, statistika, dan peluang.",
                    totalCopies = 8,
                    availableCopies = 8,
                    coverGradientStart = "#1e3c72",
                    coverGradientEnd = "#2a5298",
                    coverIconName = "calculate",
                    publishYear = 2022,
                    pages = 280
                ),
                Book(
                    title = "Biologi SMA Kelas XI",
                    author = "Drs. Irfan dkk",
                    category = "Pelajaran",
                    description = "Buku pelajaran Biologi SMA kelas 11 yang menyajikan materi tentang struktur sel, jaringan, organ tubuh manusia, serta ekosistem lingkungan hidup.",
                    totalCopies = 6,
                    availableCopies = 6,
                    coverGradientStart = "#134e5e",
                    coverGradientEnd = "#71b280",
                    coverIconName = "biotech",
                    publishYear = 2021,
                    pages = 310,
                    externalMediaUrl = "https://www.youtube.com/watch?v=URUJD5NEXC8"
                )
            )
            bookDao.insertBooks(defaultBooks)
        }
    }

    suspend fun addBook(book: Book) {
        bookDao.insertBooks(listOf(book))
    }

    suspend fun borrowBook(bookId: Long, memberName: String): Boolean {
        val book = bookDao.getBookById(bookId) ?: return false
        if (book.availableCopies > 0) {
            val updatedBook = book.copy(availableCopies = book.availableCopies - 1)
            bookDao.updateBook(updatedBook)

            val currentTime = System.currentTimeMillis()
            // Borrow duration: 7 days
            val dueDate = currentTime + (7L * 24 * 60 * 60 * 1000)
            val record = BorrowRecord(
                bookId = bookId,
                bookTitle = book.title,
                memberName = memberName,
                borrowDate = currentTime,
                dueDate = dueDate,
                status = "DIPINJAM"
            )
            bookDao.insertBorrowRecord(record)
            return true
        }
        return false
    }

    suspend fun returnBook(recordId: Long): Boolean {
        val record = bookDao.getBorrowRecordById(recordId) ?: return false
        if (record.status == "DIPINJAM" || record.status == "TERLAMBAT") {
            val updatedRecord = record.copy(
                returnDate = System.currentTimeMillis(),
                status = "DIKEMBALIKAN"
            )
            bookDao.updateBorrowRecord(updatedRecord)

            val book = bookDao.getBookById(record.bookId)
            if (book != null) {
                val updatedBook = book.copy(
                    availableCopies = (book.availableCopies + 1).coerceAtMost(book.totalCopies)
                )
                bookDao.updateBook(updatedBook)
            }
            return true
        }
        return false
    }

    suspend fun updateBorrowRecordStatus(record: BorrowRecord) {
        bookDao.updateBorrowRecord(record)
    }

    suspend fun getBookById(id: Long): Book? = bookDao.getBookById(id)

    suspend fun updateBook(book: Book) {
        bookDao.updateBook(book)
    }

    fun getWishlistByMember(memberName: String): Flow<List<com.example.data.model.WishlistItem>> =
        bookDao.getWishlistByMember(memberName)

    suspend fun addToWishlist(bookId: Long, memberName: String) {
        bookDao.insertWishlistItem(com.example.data.model.WishlistItem(memberName = memberName, bookId = bookId))
    }

    suspend fun removeFromWishlist(bookId: Long, memberName: String) {
        bookDao.deleteWishlistItem(memberName = memberName, bookId = bookId)
    }

    suspend fun isBookInWishlist(bookId: Long, memberName: String): Boolean =
        bookDao.isBookInWishlist(memberName, bookId)

    suspend fun addReview(bookId: Long, reviewerName: String, rating: Int, comment: String) {
        val review = com.example.data.model.BookReview(
            bookId = bookId,
            reviewerName = reviewerName,
            rating = rating,
            comment = comment,
            timestamp = System.currentTimeMillis()
        )
        bookDao.insertReview(review)

        val book = bookDao.getBookById(bookId)
        if (book != null) {
            val updatedBook = book.copy(
                ratingSum = book.ratingSum + rating,
                ratingCount = book.ratingCount + 1
            )
            bookDao.updateBook(updatedBook)
        }
    }

    fun getReviewsForBook(bookId: Long): Flow<List<com.example.data.model.BookReview>> =
        bookDao.getReviewsForBook(bookId)
}
