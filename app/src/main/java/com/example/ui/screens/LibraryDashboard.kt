package com.example.ui.screens

import kotlinx.coroutines.launch
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Book
import com.example.data.model.BorrowRecord
import com.example.ui.LibraryViewModel
import com.example.ui.components.BookCard
import com.example.ui.components.getIconForName
import java.text.SimpleDateFormat
import java.util.*

fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    return sdf.format(Date(timestamp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryDashboard(
    viewModel: LibraryViewModel,
    modifier: Modifier = Modifier
) {
    val books by viewModel.books.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val activeMember by viewModel.activeMemberName.collectAsState()
    val activeMemberRole by viewModel.activeMemberRole.collectAsState()
    val allBorrowRecords by viewModel.allBorrowRecords.collectAsState()
    val timeOffsetMs by viewModel.timeOffsetMs.collectAsState()
    val wishlist by viewModel.wishlist.collectAsState()
    val wishlistBookIds = remember(wishlist) { wishlist.map { it.bookId }.toSet() }
    val simulatedMembers by viewModel.simulatedMembers.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: Explore, 1: My Borrows, 2: Logs, 3: Sim, 4: Owner
    var selectedBookForDetail by remember { mutableStateOf<Book?>(null) }
    var showMemberSelector by remember { mutableStateOf(false) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Listen to borrow events
    LaunchedEffect(key1 = true) {
        viewModel.borrowStatus.collect { success ->
            if (success) {
                snackbarHostState.showSnackbar("Buku berhasil dipinjam secara otomatis!")
            } else {
                snackbarHostState.showSnackbar("Peminjaman gagal. Stok buku habis!")
            }
        }
    }

    val categories = listOf("Semua", "Wishlist Saya", "Pelajaran", "Fiksi", "Sejarah", "Sastra", "Bisnis", "Teknologi", "Sains")
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()

    var readingBook by remember { mutableStateOf<Book?>(null) }

    if (!isLoggedIn) {
        LoginScreen(
            viewModel = viewModel,
            modifier = modifier
        )
    } else if (readingBook != null) {
        BookReaderScreen(
            book = readingBook!!,
            onClose = { readingBook = null }
        )
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeTab == 0 && activeMemberRole == "GURU") {
                ExtendedFloatingActionButton(
                    text = { Text("Unggah Buku") },
                    icon = { Icon(Icons.Default.CloudUpload, contentDescription = "Unggah Buku Pelajaran") },
                    onClick = { showUploadDialog = true },
                    modifier = Modifier.testTag("upload_book_fab"),
                    expanded = true
                )
            }
        },
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "E-Pustaka",
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp
                        )
                        Text(
                            text = "Perpustakaan Digital Anggota",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    // Simulated Cloud Daring Indicator
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF2E7D32), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Daring (Online)",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Active Member Session Dropdown selector
                    Box(modifier = Modifier.padding(end = 4.dp)) {
                        IconButton(
                            onClick = { showNotificationsDialog = true },
                            modifier = Modifier.testTag("notifications_btn")
                        ) {
                            val unreadCount = notifications.count { !it.isRead && (it.targetMemberName == activeMember || it.targetMemberName == "All") }
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = Color.White
                                        ) {
                                            Text(unreadCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifikasi",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        IconButton(
                            onClick = { showMemberSelector = true },
                            modifier = Modifier.testTag("member_selector")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Pilih Anggota",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMemberSelector,
                            onDismissRequest = { showMemberSelector = false }
                        ) {
                            Text(
                                text = "Pilih Anggota Aktif:",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider()
                            simulatedMembers.forEach { member ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = member.name,
                                                fontWeight = if (member.name == activeMember) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Text(
                                                text = when (member.role) {
                                                    "OWNER" -> "Peran: Owner (Penuh)"
                                                    "GURU" -> "Peran: Guru (Bisa Unggah)"
                                                    else -> "Peran: Siswa (Hanya Baca)"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = when (member.role) {
                                                    "OWNER" -> MaterialTheme.colorScheme.error
                                                    "GURU" -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                }
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.login(member.name, member.role)
                                        showMemberSelector = false
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (member.role) {
                                                "OWNER" -> Icons.Default.Shield
                                                "GURU" -> Icons.Default.School
                                                else -> Icons.Default.Person
                                            },
                                            contentDescription = null,
                                            tint = if (member.name == activeMember) MaterialTheme.colorScheme.primary else Color.Gray
                                        )
                                    }
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = { Text("Logout / Keluar Akun", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    viewModel.logout()
                                    showMemberSelector = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                modifier = Modifier.testTag("logout_menu_item")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Book, contentDescription = "Buku") },
                    label = { Text("Eksplor") }
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { 
                        BadgedBox(
                            badge = {
                                val activeCount = allBorrowRecords.count { it.memberName == activeMember && it.status != "DIKEMBALIKAN" }
                                if (activeCount > 0) {
                                    Badge { Text(activeCount.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.LibraryBooks, contentDescription = "Peminjaman Saya")
                        }
                    },
                    label = { Text("Pinjaman") }
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.SyncAlt, contentDescription = "Log Aktivitas") },
                    label = { Text("Aktivitas") }
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Simulasi") },
                    label = { Text("Simulasi") }
                )
                if (activeMemberRole == "OWNER") {
                    NavigationBarItem(
                        selected = activeTab == 4,
                        onClick = { activeTab = 4 },
                        icon = { Icon(Icons.Default.SupervisorAccount, contentDescription = "Panel Owner") },
                        label = { Text("Panel Owner") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Member Greeting Bar
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when (activeMemberRole) {
                        "OWNER" -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                        "GURU" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (activeMemberRole) {
                            "OWNER" -> Icons.Default.Shield
                            "GURU" -> Icons.Default.School
                            else -> Icons.Default.Face
                        },
                        contentDescription = null,
                        tint = when (activeMemberRole) {
                            "OWNER" -> MaterialTheme.colorScheme.error
                            "GURU" -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.secondary
                        }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Masuk Sebagai: ",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = activeMember,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.weight(1.0f))
                    Box(
                        modifier = Modifier
                            .background(
                                when (activeMemberRole) {
                                    "OWNER" -> MaterialTheme.colorScheme.errorContainer
                                    "GURU" -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when (activeMemberRole) {
                                "OWNER" -> "Owner"
                                "GURU" -> "Guru"
                                else -> "Siswa"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (activeMemberRole) {
                                "OWNER" -> MaterialTheme.colorScheme.onErrorContainer
                                "GURU" -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            // Tabs Content
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    0 -> ExploreBooksScreen(
                        books = books,
                        searchQuery = searchQuery,
                        categories = categories,
                        selectedCategory = selectedCategory,
                        wishlistBookIds = wishlistBookIds,
                        onSearchChange = { viewModel.updateSearchQuery(it) },
                        onCategorySelect = { viewModel.selectCategory(it) },
                        onBookClick = { selectedBookForDetail = it },
                        onWishlistToggle = { viewModel.toggleWishlist(it) }
                    )
                    1 -> MyBorrowsScreen(
                        memberName = activeMember,
                        records = allBorrowRecords,
                        currentTime = viewModel.getCurrentTime(),
                        onReturnClick = { viewModel.returnBook(it) },
                        onReadClick = { bookId ->
                            val b = books.find { it.id == bookId }
                            if (b != null) {
                                readingBook = b
                            }
                        }
                    )
                    2 -> GlobalActivityScreen(
                        records = allBorrowRecords
                    )
                    3 -> SimulationScreen(
                        currentTime = viewModel.getCurrentTime(),
                        timeOffsetMs = timeOffsetMs,
                        onFastForward = { viewModel.fastForwardTime(it) },
                        onReset = { viewModel.resetTime() }
                    )
                    4 -> if (activeMemberRole == "OWNER") {
                        OwnerPanelScreen(
                            simulatedMembers = simulatedMembers,
                            onPromoteToGuru = { viewModel.promoteToGuru(it) }
                        )
                    } else {
                        // Reset tab to 0 if unauthorized access
                        LaunchedEffect(Unit) { activeTab = 0 }
                    }
                }
            }
        }
    }

    // Notifications Dialog
    if (showNotificationsDialog) {
        val userNotifications = notifications.filter { it.targetMemberName == activeMember || it.targetMemberName == "All" }
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pusat Notifikasi Daring", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    Text(
                        text = "Notifikasi penting terkait peran dan aktivitas perpustakaan digital Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    if (userNotifications.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Belum ada notifikasi baru untuk Anda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(userNotifications) { notif ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (notif.isRead) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                        }
                                    ),
                                    border = if (!notif.isRead) {
                                        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (notif.message.contains("GURU")) "Kenaikan Peran" else "Info Layanan",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (!notif.isRead) MaterialTheme.colorScheme.primary else Color.Gray
                                            )
                                            Text(
                                                text = formatTimestamp(notif.timestamp),
                                                fontSize = 10.sp,
                                                color = Color.Gray
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = notif.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (!notif.isRead) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            TextButton(
                                                onClick = { viewModel.markNotificationAsRead(notif.id) },
                                                modifier = Modifier.align(Alignment.End)
                                            ) {
                                                Text("Tandai Sudah Dibaca", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showNotificationsDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    // Book Detail Bottom Sheet / Modal
    if (selectedBookForDetail != null) {
        val book = selectedBookForDetail!!
        val context = androidx.compose.ui.platform.LocalContext.current
        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
        
        val reviewsState = remember(book.id) { viewModel.getReviewsForBook(book.id) }
            .collectAsState(initial = emptyList())
        val reviews = reviewsState.value
        
        var userRatingInput by remember(book.id) { mutableStateOf(5) }
        var userCommentInput by remember(book.id) { mutableStateOf("") }
        
        AlertDialog(
            onDismissRequest = { selectedBookForDetail = null },
            confirmButton = {
                val isAvailable = book.availableCopies > 0
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            readingBook = book
                            selectedBookForDetail = null
                        },
                        modifier = Modifier.testTag("read_btn_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Baca",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Baca")
                    }
                    Button(
                        onClick = {
                            viewModel.borrowBook(book.id)
                            selectedBookForDetail = null
                        },
                        enabled = isAvailable,
                        modifier = Modifier.testTag("borrow_btn_dialog")
                    ) {
                        Text(if (isAvailable) "Pinjam" else "Stok Habis")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedBookForDetail = null }) {
                    Text("Tutup")
                }
            },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = book.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val shareText = "Rekomendasi Buku: \"${book.title}\" karya ${book.author} di E-Pustaka Sekolah! Tonton animasi/video pembelajaran di sini: ${book.externalMediaUrl ?: "Belum ada tautan eksternal"}"
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(shareText))
                                android.widget.Toast.makeText(context, "Tautan buku berhasil disalin ke clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                                try {
                                    val sendIntent = android.content.Intent().apply {
                                        action = android.content.Intent.ACTION_SEND
                                        putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                        type = "text/plain"
                                    }
                                    val shareIntent = android.content.Intent.createChooser(sendIntent, "Bagikan Buku")
                                    context.startActivity(shareIntent)
                                } catch (e: Exception) {
                                    // Fallback when chooser is not available
                                }
                            },
                            modifier = Modifier.testTag("share_dialog_btn_${book.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Bagikan Buku",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleWishlist(book.id) },
                            modifier = Modifier.testTag("wishlist_dialog_toggle_${book.id}")
                        ) {
                            val isWishlisted = wishlistBookIds.contains(book.id)
                            Icon(
                                imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isWishlisted) "Hapus dari Wishlist" else "Simpan ke Wishlist",
                                tint = if (isWishlisted) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val gradientStart = try {
                            Color(android.graphics.Color.parseColor(book.coverGradientStart))
                        } catch (e: Exception) {
                            MaterialTheme.colorScheme.primary
                        }
                        val gradientEnd = try {
                            Color(android.graphics.Color.parseColor(book.coverGradientEnd))
                        } catch (e: Exception) {
                            MaterialTheme.colorScheme.secondary
                        }

                        // Minimal Book Art
                        Box(
                            modifier = Modifier
                                .size(width = 65.dp, height = 90.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(gradientStart, gradientEnd)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = getIconForName(book.coverIconName),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            Text(
                                text = "Penulis: ${book.author}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Kategori: ${book.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tahun Terbit: ${book.publishYear}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Jumlah Halaman: ${book.pages} hlm",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Deskripsi:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = book.description,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    if (!book.externalMediaUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Video",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Animasi / Video Pembelajaran",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = book.externalMediaUrl,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        try {
                                            uriHandler.openUri(book.externalMediaUrl)
                                        } catch (e: Exception) {
                                            // Handle invalid URL
                                        }
                                    },
                                    modifier = Modifier.testTag("open_external_media_${book.id}")
                                ) {
                                    Text("Tonton")
                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (activeMemberRole == "GURU") {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Kelola Tautan Pembelajaran (Khusus Guru)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        var mediaUrlInput by remember(book.id) { mutableStateOf(book.externalMediaUrl ?: "") }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = mediaUrlInput,
                                onValueChange = { mediaUrlInput = it },
                                placeholder = { Text("Contoh: https://youtube.com/...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_media_url_input"),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    viewModel.updateBookExternalMedia(book.id, mediaUrlInput)
                                    selectedBookForDetail = book.copy(externalMediaUrl = mediaUrlInput)
                                },
                                modifier = Modifier.testTag("save_media_url_btn")
                            ) {
                                Text("Simpan")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tambahkan tautan video penjelasan atau animasi interaktif agar seluruh siswa dapat mempelajarinya.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Ulasan & Rating Siswa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Average Rating Summary Card
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                val avgText = if (book.ratingCount > 0) {
                                    String.format(java.util.Locale.US, "%.1f", book.averageRating)
                                } else {
                                    "0.0"
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = avgText,
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Row {
                                            (1..5).forEach { star ->
                                                val filled = star <= Math.round(book.averageRating)
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = if (filled) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Rata-rata rating",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${book.ratingCount} Ulasan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Form to Give Review
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Berikan Ulasan Anda",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Interactive Stars Rating Selection
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nilai:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                (1..5).forEach { star ->
                                    IconButton(
                                        onClick = { userRatingInput = star },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = "$star Bintang",
                                            tint = if (star <= userRatingInput) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = userCommentInput,
                                onValueChange = { userCommentInput = it },
                                placeholder = { Text("Tulis umpan balik Anda di sini...", fontSize = 13.sp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("comment_input_${book.id}"),
                                singleLine = false,
                                maxLines = 3,
                                textStyle = MaterialTheme.typography.bodyMedium
                            )

                            Button(
                                onClick = {
                                    if (userCommentInput.isNotBlank()) {
                                        viewModel.submitBookReview(book.id, userRatingInput, userCommentInput)
                                        
                                        // Update local details representation
                                        selectedBookForDetail = book.copy(
                                            ratingSum = book.ratingSum + userRatingInput,
                                            ratingCount = book.ratingCount + 1
                                        )
                                        
                                        userCommentInput = ""
                                        userRatingInput = 5
                                        android.widget.Toast.makeText(context, "Terima kasih atas ulasan Anda!", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = userCommentInput.isNotBlank(),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("submit_review_btn_${book.id}")
                            ) {
                                Text("Kirim Ulasan")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Reviews List
                    Text(
                        text = "Daftar Ulasan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (reviews.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada ulasan untuk buku ini. Yuk, jadilah yang pertama memberikan umpan balik!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            reviews.forEach { review ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = review.reviewerName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            // Star icons
                                            Row {
                                                (1..5).forEach { star ->
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = if (star <= review.rating) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = review.comment,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        
                                        val dateStr = try {
                                            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale("id", "ID"))
                                            sdf.format(java.util.Date(review.timestamp))
                                        } catch (e: Exception) {
                                            ""
                                        }
                                        if (dateStr.isNotEmpty()) {
                                            Text(
                                                text = dateStr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                fontSize = 10.sp,
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
    }

    if (showUploadDialog) {
        var uploadTitle by remember { mutableStateOf("") }
        var uploadAuthor by remember { mutableStateOf("") }
        var uploadCategory by remember { mutableStateOf("Pelajaran") }
        var uploadDescription by remember { mutableStateOf("") }
        var uploadPages by remember { mutableStateOf("") }
        var uploadYear by remember { mutableStateOf("") }
        var uploadCopies by remember { mutableStateOf("5") }
        
        var selectedIconName by remember { mutableStateOf("menu_book") }
        var selectedGradientStart by remember { mutableStateOf("#1e3c72") }
        var selectedGradientEnd by remember { mutableStateOf("#2a5298") }

        // Icon Options
        val iconOptions = listOf(
            "calculate" to "Matematika",
            "biotech" to "Sains/IPA",
            "public" to "IPS/Sosial",
            "menu_book" to "Bahasa/Umum"
        )

        // Gradient theme options
        val gradientOptions = listOf(
            Pair("#1e3c72", "#2a5298") to "Ocean Blue",
            Pair("#134e5e", "#71b280") to "Forest Green",
            Pair("#f857a6", "#ff5858") to "Sunset Red",
            Pair("#4776e6", "#8e54e9") to "Deep Purple"
        )

        AlertDialog(
            onDismissRequest = { showUploadDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        if (uploadTitle.isNotBlank() && uploadAuthor.isNotBlank()) {
                            val pagesInt = uploadPages.toIntOrNull() ?: 150
                            val yearInt = uploadYear.toIntOrNull() ?: 2024
                            val copiesInt = uploadCopies.toIntOrNull() ?: 5
                            viewModel.uploadBook(
                                title = uploadTitle,
                                author = uploadAuthor,
                                category = uploadCategory,
                                description = uploadDescription.ifBlank { "Buku pelajaran sekolah resmi berkualitas tinggi." },
                                pages = pagesInt,
                                publishYear = yearInt,
                                totalCopies = copiesInt,
                                coverGradientStart = selectedGradientStart,
                                coverGradientEnd = selectedGradientEnd,
                                coverIconName = selectedIconName
                            )
                            showUploadDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Buku Pelajaran berhasil diunggah secara daring!")
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Harap lengkapi judul dan penulis buku!")
                            }
                        }
                    },
                    modifier = Modifier.testTag("submit_upload_btn")
                ) {
                    Text("Unggah Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUploadDialog = false }) {
                    Text("Batal")
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unggah Buku Pelajaran Baru", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Lengkapi formulir untuk menambahkan buku pelajaran sekolah secara daring bagi seluruh anggota.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = uploadTitle,
                            onValueChange = { uploadTitle = it },
                            label = { Text("Judul Buku Pelajaran") },
                            placeholder = { Text("Contoh: Kimia Kelas XII SMA") },
                            modifier = Modifier.fillMaxWidth().testTag("upload_title_input"),
                            singleLine = true
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = uploadAuthor,
                            onValueChange = { uploadAuthor = it },
                            label = { Text("Penerbit / Penulis") },
                            placeholder = { Text("Contoh: Erlangga / Kemendikbud") },
                            modifier = Modifier.fillMaxWidth().testTag("upload_author_input"),
                            singleLine = true
                        )
                    }

                    item {
                        // Category Selector pre-selected to Pelajaran
                        var expandedCat by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = uploadCategory,
                                onValueChange = {},
                                label = { Text("Kategori Buku") },
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(onClick = { expandedCat = true }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().clickable { expandedCat = true }
                            )
                            DropdownMenu(
                                expanded = expandedCat,
                                onDismissRequest = { expandedCat = false }
                            ) {
                                listOf("Pelajaran", "Teknologi", "Sains", "Fiksi", "Umum").forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            uploadCategory = cat
                                            expandedCat = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = uploadDescription,
                            onValueChange = { uploadDescription = it },
                            label = { Text("Deskripsi Singkat") },
                            placeholder = { Text("Rangkuman isi buku pelajaran...") },
                            modifier = Modifier.fillMaxWidth().testTag("upload_desc_input"),
                            maxLines = 3
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = uploadPages,
                                onValueChange = { uploadPages = it },
                                label = { Text("Halaman") },
                                placeholder = { Text("240") },
                                modifier = Modifier.weight(1f).testTag("upload_pages_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = uploadYear,
                                onValueChange = { uploadYear = it },
                                label = { Text("Tahun") },
                                placeholder = { Text("2023") },
                                modifier = Modifier.weight(1f).testTag("upload_year_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = uploadCopies,
                                onValueChange = { uploadCopies = it },
                                label = { Text("Stok") },
                                placeholder = { Text("5") },
                                modifier = Modifier.weight(1f).testTag("upload_copies_input"),
                                singleLine = true
                            )
                        }
                    }

                    item {
                        Text("Pilih Ikon Buku Cover:", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            iconOptions.forEach { (iconName, label) ->
                                val isSelected = selectedIconName == iconName
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedIconName = iconName },
                                    label = { Text(label, fontSize = 11.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = getIconForName(iconName),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    item {
                        Text("Pilih Desain Sampul:", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gradientOptions.forEach { (colors, name) ->
                                val isSelected = selectedGradientStart == colors.first
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color(android.graphics.Color.parseColor(colors.first)), Color(android.graphics.Color.parseColor(colors.second)))
                                            )
                                        )
                                        .clickable {
                                            selectedGradientStart = colors.first
                                            selectedGradientEnd = colors.second
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LibraryViewModel,
    modifier: Modifier = Modifier
) {
    var nameInput by remember { mutableStateOf("") }
    var sandiInput by remember { mutableStateOf("") }
    var isRegisterMode by remember { mutableStateOf(false) }
    var sandiVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val simulatedMembers by viewModel.simulatedMembers.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 450.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Elegant Book Logo representing "buku jendela dunia"
            Card(
                shape = CircleShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .size(100.dp)
                    .graphicsLayer(shadowElevation = 8f),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Book,
                        contentDescription = "E-Pustaka Logo",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "E-Pustaka",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Perpustakaan Buku Pelajaran Sekolah Digital",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Switch Tab Masuk / Daftar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = { 
                            isRegisterMode = false 
                            errorMessage = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isRegisterMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (!isRegisterMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp),
                        elevation = if (!isRegisterMode) ButtonDefaults.buttonElevation(defaultElevation = 2.dp) else null
                    ) {
                        Text("Masuk", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { 
                            isRegisterMode = true 
                            errorMessage = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRegisterMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (isRegisterMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp),
                        elevation = if (isRegisterMode) ButtonDefaults.buttonElevation(defaultElevation = 2.dp) else null
                    ) {
                        Text("Daftar", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Main Login / Register Input Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder(enabled = true),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isRegisterMode) "Buat Akun Baru" else "Masuk Anggota Daring",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    errorMessage?.let { error ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { 
                            nameInput = it 
                            errorMessage = null
                        },
                        label = { Text("Nama Lengkap") },
                        placeholder = { Text("Ketik nama Anda...") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_custom_name")
                    )

                    OutlinedTextField(
                        value = sandiInput,
                        onValueChange = { 
                            sandiInput = it 
                            errorMessage = null
                        },
                        label = { Text("Kata Sandi") },
                        placeholder = { Text("Masukkan sandi...") },
                        singleLine = true,
                        visualTransformation = if (sandiVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            IconButton(onClick = { sandiVisible = !sandiVisible }) {
                                Icon(
                                    imageVector = if (sandiVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (sandiVisible) "Sembunyikan Sandi" else "Tampilkan Sandi"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_sandi")
                    )

                    Text(
                        text = if (isRegisterMode) {
                            "Daftar sebagai Siswa baru. Ketik 'NYI RENI' untuk mendaftar sebagai Owner dengan sandi baru."
                        } else {
                            "Info Peran: Masukkan nama & kata sandi Anda. Akun NYI RENI (Owner) menggunakan sandi '123456'."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Action button
                    Button(
                        onClick = {
                            val name = nameInput.trim()
                            val sandi = sandiInput
                            if (name.isNotBlank() && sandi.isNotBlank()) {
                                val err = if (isRegisterMode) {
                                    viewModel.registerWithPassword(name, sandi)
                                } else {
                                    viewModel.loginWithPassword(name, sandi)
                                }
                                if (err != null) {
                                    errorMessage = err
                                } else {
                                    errorMessage = null
                                }
                            } else {
                                errorMessage = "Nama dan Sandi tidak boleh kosong."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_btn"),
                        enabled = nameInput.trim().isNotBlank() && sandiInput.isNotBlank()
                    ) {
                        Icon(
                            imageVector = if (isRegisterMode) Icons.Default.Person else Icons.Default.Login, 
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRegisterMode) "Daftar Akun" else "Masuk", 
                            fontWeight = FontWeight.Bold, 
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Preset Quick Selection Chips
            Text(
                text = "Pilih Cepat Simulasi Anggota:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Dynamic Row/Flow for pre-configured simulated members
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(simulatedMembers) { member ->
                    SuggestionChip(
                        onClick = { 
                            nameInput = member.name
                            sandiInput = member.sandi // Autofill sandi too for seamless testing!
                            errorMessage = null
                        },
                        label = { Text(member.name, fontSize = 11.sp) },
                        icon = {
                            Icon(
                                imageVector = when (member.role) {
                                    "OWNER" -> Icons.Default.Shield
                                    "GURU" -> Icons.Default.School
                                    else -> Icons.Default.Person
                                },
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = when (member.role) {
                                    "OWNER" -> MaterialTheme.colorScheme.error
                                    "GURU" -> MaterialTheme.colorScheme.primary
                                    else -> Color.Gray
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ExploreBooksScreen(
    books: List<Book>,
    searchQuery: String,
    categories: List<String>,
    selectedCategory: String,
    wishlistBookIds: Set<Long>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onBookClick: (Book) -> Unit,
    onWishlistToggle: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        // Hero Image Cover Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                // Background generated image
                Image(
                    painter = painterResource(id = R.drawable.img_library_hero),
                    contentDescription = "Dekorasi Perpustakaan",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Dark subtle layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Pinjam Buku Kapan Saja",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Semua proses otomatis dan instan tanpa antre.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
                placeholder = { Text("Cari judul buku, penulis, kategori...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Hapus")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Horizontal Category Row
        item {
            Text(
                text = "Kategori Buku",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val isSelected = category == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { onCategorySelect(category) },
                        label = { Text(category) },
                        modifier = Modifier.testTag("category_chip_$category"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Book Lists Section
        if (books.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Buku tidak ditemukan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Coba gunakan kata kunci pencarian atau kategori lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(books, key = { it.id }) { book ->
                BookCard(
                    book = book,
                    onClick = { onBookClick(book) },
                    isWishlisted = wishlistBookIds.contains(book.id),
                    onWishlistClick = { onWishlistToggle(book.id) }
                )
            }
        }
    }
}

@Composable
fun MyBorrowsScreen(
    memberName: String,
    records: List<BorrowRecord>,
    currentTime: Long,
    onReturnClick: (Long) -> Unit,
    onReadClick: (Long) -> Unit
) {
    val myLoans = records.filter { it.memberName == memberName }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        item {
            Text(
                text = "Peminjaman Buku Aktif",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }

        if (myLoans.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF2E7D32).copy(alpha = 0.4f),
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Tidak Ada Pinjaman Aktif",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Anda tidak memiliki tanggungan peminjaman buku saat ini. Silakan cari dan pinjam buku di tab Eksplor!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            items(myLoans) { record ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (record.status == "TERLAMBAT") {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        }
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = record.bookTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Dipinjam oleh: ${record.memberName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Dynamic status badge
                            val badgeBg = when (record.status) {
                                "TERLAMBAT" -> Color(0xFFFFEBEE)
                                "DIKEMBALIKAN" -> Color(0xFFE8F5E9)
                                else -> Color(0xFFE3F2FD)
                            }
                            val badgeColor = when (record.status) {
                                "TERLAMBAT" -> Color(0xFFC62828)
                                "DIKEMBALIKAN" -> Color(0xFF2E7D32)
                                else -> Color(0xFF1565C0)
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = badgeBg),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = record.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(8.dp))

                        // Transaction Timelines
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Tanggal Pinjam",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = formatTimestamp(record.borrowDate),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (record.status == "DIKEMBALIKAN") "Dikembalikan Pada" else "Batas Pengembalian",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = if (record.status == "DIKEMBALIKAN") {
                                        formatTimestamp(record.returnDate ?: System.currentTimeMillis())
                                    } else {
                                        formatTimestamp(record.dueDate)
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (record.status == "TERLAMBAT") Color(0xFFC62828) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Return Action Button
                        if (record.status == "DIPINJAM" || record.status == "TERLAMBAT") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onReadClick(record.bookId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("read_borrowed_btn_${record.id}")
                                ) {
                                    Icon(Icons.Default.MenuBook, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Baca")
                                }
                                Button(
                                    onClick = { onReturnClick(record.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("return_btn_${record.id}")
                                ) {
                                    Icon(Icons.Default.KeyboardReturn, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kembalikan")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalActivityScreen(
    records: List<BorrowRecord>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        item {
            Text(
                text = "Log Aktivitas Daring (Real-Time)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            Text(
                text = "Menampilkan riwayat peminjaman otomatis oleh seluruh anggota perpustakaan yang terhubung secara daring.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (records.isEmpty()) {
            item {
                Text(
                    text = "Belum ada aktivitas perpustakaan saat ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            }
        } else {
            items(records) { record ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isReturn = record.status == "DIKEMBALIKAN"
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isReturn) Color(0xFFE8F5E9) else Color(0xFFE3F2FD)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isReturn) Icons.Default.AssignmentReturn else Icons.Default.ImportContacts,
                            contentDescription = null,
                            tint = if (isReturn) Color(0xFF2E7D32) else Color(0xFF1565C0),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = record.memberName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formatTimestamp(record.borrowDate),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                        Text(
                            text = if (isReturn) {
                                "mengembalikan buku \"${record.bookTitle}\" secara otomatis"
                            } else {
                                "meminjam buku \"${record.bookTitle}\" secara otomatis"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            }
        }
    }
}

@Composable
fun SimulationScreen(
    currentTime: Long,
    timeOffsetMs: Long,
    onFastForward: (Int) -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Sistem Pengembalian & Denda Otomatis",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "E-Pustaka memonitor batas pengembalian buku 24/7 secara daring. Di sini Anda bisa memajukan waktu sistem virtual untuk menguji denda keterlambatan buku secara otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Waktu Virtual Sistem Saat Ini",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = formatTimestamp(currentTime),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                if (timeOffsetMs > 0) {
                    val days = timeOffsetMs / (24 * 60 * 60 * 1000)
                    Text(
                        text = "Dipercepat: +$days Hari dari waktu nyata",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "Waktu tersinkronisasi dengan Server Utama",
                        fontSize = 11.sp,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Kontrol Simulasi Waktu",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onFastForward(1) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("forward_1_day"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("+1 Hari")
            }

            Button(
                onClick = { onFastForward(8) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("forward_8_days"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("+8 Hari (Overdue)")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onReset,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_time"),
            enabled = timeOffsetMs > 0
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Kembalikan Waktu Normal")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookReaderScreen(
    book: Book,
    onClose: () -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("book_reader_screen"),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = book.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Penulis: ${book.author}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_reader_btn")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Tutup Buku")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Kementerian Pendidikan, Kebudayaan, Riset, dan Teknologi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Edisi Digital Interaktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Selamat datang di pembaca buku digital interaktif E-Pustaka. Halaman ini mensimulasikan konten lengkap dari buku pelajaran yang telah diunggah oleh Guru/Sekolah. Anda dapat mengakses materi ini secara penuh melalui koneksi internet sekolah.",
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "BAB 1: Pengantar dan Pemahaman Dasar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Pembelajaran aktif merupakan salah satu pilar utama kurikulum merdeka. Melalui buku teks digital ini, siswa diharapkan mampu mengeksplorasi konsep-konsep baru, merumuskan hipotesis, dan memecahkan masalah kontekstual dengan metode yang menyenangkan dan aplikatif.\n\nStudi kasus yang disajikan dalam materi ini dirancang sedemikian rupa agar relevan dengan kehidupan sehari-hari, mendorong rasa ingin tahu yang tinggi, serta memperkuat profil pelajar pancasila yang mandiri dan bernalar kritis.",
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Rangkuman Buku:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Buku pelajaran ini memiliki total ${book.pages} halaman penuh dengan diagram interaktif dan soal latihan komprehensif di setiap akhir bab.",
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerPanelScreen(
    simulatedMembers: List<com.example.ui.LibraryMember>,
    onPromoteToGuru: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize().testTag("owner_panel_screen"),
        topBar = {
            TopAppBar(
                title = { Text("Panel Owner E-Pustaka", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Manajemen Anggota & Hak Akses",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Sebagai Owner (Nyi Reni), Anda dapat mengangkat siswa menjadi Guru agar mereka bisa mengunggah buku pelajaran baru ke platform digital.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "Daftar Anggota Terdaftar (${simulatedMembers.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(simulatedMembers) { member ->
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("member_card_${member.name.replace(" ", "_")}"),
                        colors = CardDefaults.cardColors(
                            containerColor = when (member.role) {
                                "OWNER" -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)
                                "GURU" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            }
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (member.role) {
                                            "OWNER" -> Icons.Default.Shield
                                            "GURU" -> Icons.Default.School
                                            else -> Icons.Default.Person
                                        },
                                        contentDescription = null,
                                        tint = when (member.role) {
                                            "OWNER" -> MaterialTheme.colorScheme.error
                                            "GURU" -> MaterialTheme.colorScheme.primary
                                            else -> Color.Gray
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = when (member.role) {
                                            "OWNER" -> "Owner Perpustakaan"
                                            "GURU" -> "Guru (Hak Unggah Buku)"
                                            else -> "Siswa (Hanya Baca)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when (member.role) {
                                            "OWNER" -> MaterialTheme.colorScheme.error
                                            "GURU" -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            if (member.role == "SISWA") {
                                Button(
                                    onClick = { onPromoteToGuru(member.name) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("promote_btn_${member.name.replace(" ", "_")}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Angkat Guru",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Angkat Guru", fontSize = 12.sp)
                                }
                            } else if (member.role == "GURU") {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Sudah Guru",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            } else {
                                // Owner
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Owner Utama",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
