package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Book
import com.example.data.model.BorrowRecord
import com.example.data.repository.LibraryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class LibraryMember(val name: String, val role: String, val sandi: String = "123456") // "GURU", "SISWA", or "OWNER"

data class InAppNotification(
    val id: String = UUID.randomUUID().toString(),
    val targetMemberName: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(private val repository: LibraryRepository) : ViewModel() {

    // Search and Category filter states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory = _selectedCategory.asStateFlow()

    // List of simulated library members with roles
    private val _simulatedMembers = MutableStateFlow(listOf(
        LibraryMember("NYI RENI", "OWNER"),
        LibraryMember("Andi Pratama", "SISWA"),
        LibraryMember("Ibu Herlina", "SISWA"),
        LibraryMember("Pak Susanto", "SISWA"),
        LibraryMember("Siti Aminah", "SISWA"),
        LibraryMember("Rudi Wijaya", "SISWA"),
        LibraryMember("Budi Santoso", "SISWA"),
        LibraryMember("Dewi Lestari", "SISWA"),
        LibraryMember("Rian Eka", "SISWA")
    ))
    val simulatedMembers = _simulatedMembers.asStateFlow()

    // Current active member (simulating logged in user)
    private val _activeMember = MutableStateFlow(_simulatedMembers.value[0]) // Default to Owner NYI RENI
    val activeMember = _activeMember.asStateFlow()

    // Backward-compatible name state flow
    val activeMemberName = _activeMember.map { it.name }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "NYI RENI"
    )

    // Role state flow
    val activeMemberRole = _activeMember.map { it.role }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "OWNER"
    )

    // Session state
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn = _isLoggedIn.asStateFlow()

    // In-app notifications state flow
    private val _notifications = MutableStateFlow(listOf(
        InAppNotification(
            targetMemberName = "All",
            message = "Selamat datang di E-Pustaka Sekolah Digital! Kelola buku pelajaran dengan mudah secara daring.",
            timestamp = System.currentTimeMillis()
        )
    ))
    val notifications = _notifications.asStateFlow()

    fun login(memberName: String, role: String = "SISWA") {
        val trimmedName = memberName.trim()
        var member = _simulatedMembers.value.find { it.name.lowercase() == trimmedName.lowercase() }
        if (member == null) {
            val finalRole = if (trimmedName.lowercase() == "nyi reni") "OWNER" else "SISWA"
            val displayName = if (trimmedName.lowercase() == "nyi reni") "NYI RENI" else trimmedName
            member = LibraryMember(displayName, finalRole)
            _simulatedMembers.value = _simulatedMembers.value + member
        } else {
            // If logging in with matching name, ensure NYI RENI is capitalized if entered differently
            if (trimmedName.lowercase() == "nyi reni" && member.name != "NYI RENI") {
                member = member.copy(name = "NYI RENI", role = "OWNER")
            }
        }
        _activeMember.value = member
        _isLoggedIn.value = true
    }

    fun loginWithPassword(name: String, sandi: String): String? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return "Nama tidak boleh kosong."
        
        val member = _simulatedMembers.value.find { it.name.lowercase() == trimmedName.lowercase() }
        if (member == null) {
            return "Akun tidak ditemukan. Silakan daftar terlebih dahulu."
        }
        
        if (member.sandi != sandi) {
            return "Sandi yang Anda masukkan salah."
        }
        
        _activeMember.value = member
        _isLoggedIn.value = true
        return null
    }

    fun registerWithPassword(name: String, sandi: String): String? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return "Nama tidak boleh kosong."
        if (sandi.isBlank()) return "Sandi tidak boleh kosong."
        if (sandi.length < 4) return "Sandi minimal harus terdiri dari 4 karakter."
        
        val exists = _simulatedMembers.value.any { it.name.lowercase() == trimmedName.lowercase() }
        if (exists) {
            return "Nama akun sudah terdaftar."
        }
        
        val finalRole = if (trimmedName.lowercase() == "nyi reni") "OWNER" else "SISWA"
        val displayName = if (trimmedName.lowercase() == "nyi reni") "NYI RENI" else trimmedName
        val newMember = LibraryMember(displayName, finalRole, sandi)
        
        _simulatedMembers.value = _simulatedMembers.value + newMember
        _activeMember.value = newMember
        _isLoggedIn.value = true
        return null
    }

    fun logout() {
        _isLoggedIn.value = false
    }

    fun promoteToGuru(memberName: String) {
        _simulatedMembers.value = _simulatedMembers.value.map {
            if (it.name == memberName) {
                it.copy(role = "GURU")
            } else {
                it
            }
        }
        // Sync active user if they were the one promoted
        if (_activeMember.value.name == memberName) {
            _activeMember.value = _activeMember.value.copy(role = "GURU")
        }
        // Add promotion notification
        addNotification(
            targetName = memberName,
            message = "Selamat! Anda telah diangkat menjadi GURU oleh Owner NYI RENI. Sekarang Anda memiliki akses untuk mengunggah dan mengelola buku pelajaran."
        )
    }

    fun addNotification(targetName: String, message: String) {
        val newNotif = InAppNotification(
            targetMemberName = targetName,
            message = message,
            timestamp = System.currentTimeMillis()
        )
        _notifications.value = listOf(newNotif) + _notifications.value
    }

    fun markNotificationAsRead(id: String) {
        _notifications.value = _notifications.value.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
    }

    // Books list, automatically updating on search or category changes
    val books: StateFlow<List<Book>> = combine(
        _searchQuery,
        _selectedCategory
    ) { query, category ->
        Pair(query, category)
    }.flatMapLatest { (query, category) ->
        repository.getBooks(query, category)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // All borrow records
    val allBorrowRecords: StateFlow<List<BorrowRecord>> = repository.getAllBorrowRecords()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Wishlist items for the active member
    val wishlist: StateFlow<List<com.example.data.model.WishlistItem>> = _activeMember
        .flatMapLatest { member ->
            repository.getWishlistByMember(member.name)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Virtual system time offset (ms) for simulating automatic due date / overdue updates
    private val _timeOffsetMs = MutableStateFlow(0L)
    val timeOffsetMs = _timeOffsetMs.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
            seedSimulatedMemberActivities()
        }
    }

    private suspend fun seedSimulatedMemberActivities() {
        val records = repository.getAllBorrowRecords().first()
        if (records.isEmpty()) {
            // Seed a few active loans by other virtual members to showcase multi-user environment
            repository.borrowBook(1L, "Siti Aminah")
            repository.borrowBook(3L, "Rudi Wijaya")
            repository.borrowBook(5L, "Dewi Lestari")
        }
    }

    fun getCurrentTime(): Long {
        return System.currentTimeMillis() + _timeOffsetMs.value
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun uploadBook(
        title: String,
        author: String,
        category: String,
        description: String,
        pages: Int,
        publishYear: Int,
        totalCopies: Int = 5,
        coverGradientStart: String = "#3a6073",
        coverGradientEnd: String = "#3a7bd5",
        coverIconName: String = "menu_book",
        externalMediaUrl: String = ""
    ) {
        viewModelScope.launch {
            val book = Book(
                title = title,
                author = author,
                category = category,
                description = description,
                totalCopies = totalCopies,
                availableCopies = totalCopies,
                coverGradientStart = coverGradientStart,
                coverGradientEnd = coverGradientEnd,
                coverIconName = coverIconName,
                publishYear = publishYear,
                pages = pages,
                externalMediaUrl = externalMediaUrl
            )
            repository.addBook(book)
        }
    }

    fun updateBookExternalMedia(bookId: Long, externalMediaUrl: String) {
        viewModelScope.launch {
            val book = repository.getBookById(bookId)
            if (book != null) {
                val updated = book.copy(externalMediaUrl = externalMediaUrl)
                repository.updateBook(updated)
            }
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setActiveMember(name: String) {
        val member = simulatedMembers.value.find { it.name == name } ?: simulatedMembers.value[0]
        _activeMember.value = member
    }

    // Borrow result status flow
    private val _borrowStatus = MutableSharedFlow<Boolean>()
    val borrowStatus = _borrowStatus.asSharedFlow()

    fun borrowBook(bookId: Long) {
        viewModelScope.launch {
            val success = repository.borrowBook(bookId, _activeMember.value.name)
            _borrowStatus.emit(success)
            // Trigger check to see if overdue statuses need updates
            checkAndHandleOverdueRecords()
        }
    }

    fun returnBook(recordId: Long) {
        viewModelScope.launch {
            repository.returnBook(recordId)
            // Trigger check to see if overdue statuses need updates
            checkAndHandleOverdueRecords()
        }
    }

    fun toggleWishlist(bookId: Long) {
        viewModelScope.launch {
            val memberName = _activeMember.value.name
            val currentWishlist = wishlist.value
            val isAlreadyWishlisted = currentWishlist.any { it.bookId == bookId }
            if (isAlreadyWishlisted) {
                repository.removeFromWishlist(bookId, memberName)
            } else {
                repository.addToWishlist(bookId, memberName)
            }
        }
    }

    fun getReviewsForBook(bookId: Long): Flow<List<com.example.data.model.BookReview>> =
        repository.getReviewsForBook(bookId)

    fun submitBookReview(bookId: Long, rating: Int, comment: String) {
        viewModelScope.launch {
            val reviewerName = _activeMember.value.name
            repository.addReview(bookId, reviewerName, rating, comment)
        }
    }

    // Fast-forward simulated time by several days
    fun fastForwardTime(days: Int) {
        _timeOffsetMs.value += days * 24L * 60 * 60 * 1000
        checkAndHandleOverdueRecords()
    }

    fun resetTime() {
        _timeOffsetMs.value = 0L
        checkAndHandleOverdueRecords()
    }

    private fun checkAndHandleOverdueRecords() {
        viewModelScope.launch {
            val records = repository.getAllBorrowRecords().first()
            val now = getCurrentTime()
            records.forEach { record ->
                if (record.status == "DIPINJAM" && now > record.dueDate) {
                    val updated = record.copy(status = "TERLAMBAT")
                    repository.updateBorrowRecordStatus(updated)
                } else if (record.status == "TERLAMBAT" && now <= record.dueDate) {
                    val updated = record.copy(status = "DIPINJAM")
                    repository.updateBorrowRecordStatus(updated)
                }
            }
        }
    }
}

class LibraryViewModelFactory(private val repository: LibraryRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LibraryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
