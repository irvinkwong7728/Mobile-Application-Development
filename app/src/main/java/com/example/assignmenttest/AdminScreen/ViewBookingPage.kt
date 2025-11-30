package com.example.assignmenttest.AdminScreen

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavController
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.Repository.BookingInfo
import com.example.assignmenttest.Repository.ReviewInfo
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.assignmenttest.R
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailPage(
    navController: NavController,
    bookingId: String
) {
    var booking by remember { mutableStateOf<BookingInfo?>(null) }
    var relatedReview by remember { mutableStateOf<ReviewInfo?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val repository = remember { HomestayRepository() }

    LaunchedEffect(bookingId) {
        isLoading = true
        try {
            // Load booking first
            repository.getAdminBookings().fold(
                onSuccess = { bookings ->
                    val foundBooking = bookings.find { it.receiptId == bookingId }
                    if (foundBooking != null) {
                        booking = foundBooking

                        // Then check if there's a related review
                        repository.getAdminReviews().fold(
                            onSuccess = { reviews ->
                                relatedReview = reviews.find { it.bookingId == bookingId }
                                isLoading = false
                            },
                            onFailure = {
                                // Reviews loading failed, but booking loaded successfully
                                isLoading = false
                            }
                        )
                    } else {
                        errorMessage = "Booking not found"
                        isLoading = false
                    }
                },
                onFailure = { exception ->
                    errorMessage = "Failed to load booking: ${exception.message}"
                    isLoading = false
                }
            )
        } catch (e: Exception) {
            errorMessage = e.message
            isLoading = false
        }
    }

    Scaffold(
        modifier = Modifier
            .background(Color(0xFFFFE0A0)),
        containerColor = Color(0xFFFFF0D0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Booking Details",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFFE0A0),
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black
                )
            )
        }
    ) { paddingValues ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFFE0A0))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading booking details...",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            booking == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Error",
                            tint = Color.Red,
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = errorMessage ?: "Booking not found",
                            fontSize = 18.sp,
                            color = Color.Red,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFE0A0)
                            )
                        ) {
                            Text("Go Back", color = Color.Black)
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(top = 0.dp, start = 16.dp, end = 16.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }
                    item {
                        BookingOverviewCard(booking = booking!!)
                    }

                    // Guest Information
                    item {
                        DetailCard(title = "Guest Information") {
                            DetailRow("Name", booking!!.guestName.ifBlank { "Not provided" })
                            DetailRow("Email", booking!!.guestEmail.ifBlank { "Not provided" })
                        }
                    }

                    // Property Information
                    item {
                        DetailCard(title = "Property Information") {
                            DetailRow(
                                "Property Name",
                                booking!!.chaletName.ifBlank { "Unknown Property" })
                            DetailRow("Property ID", booking!!.chaletId)
                        }
                    }

                    // Payment & Receipt Information
                    item {
                        DetailCard(title = "Payment Information") {
                            DetailRow("Payment Method", booking!!.paymentMethod)
                            DetailRow(
                                "Total Amount",
                                "RM ${String.format("%.2f", booking!!.totalAmount)}"
                            )
                            DetailRow("Receipt ID", booking!!.receiptId)
                            val formattedDate = try {
                                val date = Date(booking!!.bookingDate)
                                SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(
                                    date
                                )
                            } catch (e: Exception) {
                                "Unknown"
                            }
                            DetailRow("Booking Date", formattedDate)
                        }
                    }

                    item {
                        RelatedReviewCard(
                            review = relatedReview,
                            onReviewClick = { reviewInfo ->
                                navController.navigate("review_detail/${reviewInfo.id}")
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewCommentPage(navController: NavController) {
    var selectedTabIndex by remember { mutableStateOf(0) }
    var bookings by remember { mutableStateOf<List<BookingInfo>>(emptyList()) }
    var reviews by remember { mutableStateOf<List<ReviewInfo>>(emptyList()) }
    var isLoadingBookings by remember { mutableStateOf(true) }
    var isLoadingReviews by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Add search state
    var searchValue by remember { mutableStateOf("") }

    // Filtered data based on search
    var filteredBookings by remember { mutableStateOf<List<BookingInfo>>(emptyList()) }
    var filteredReviews by remember { mutableStateOf<List<ReviewInfo>>(emptyList()) }

    var allBookings by remember { mutableStateOf<List<BookingInfo>>(emptyList()) }
    var allReviews by remember { mutableStateOf<List<ReviewInfo>>(emptyList()) }

    val repository = remember { HomestayRepository() }
    val coroutineScope = rememberCoroutineScope()

    // Load bookings for History tab
    LaunchedEffect(Unit) {
        isLoadingBookings = true
        try {
            repository.getAdminBookings().fold(
                onSuccess = { adminBookings ->
                    allBookings = adminBookings
                    bookings = adminBookings
                    filteredBookings = adminBookings
                    isLoadingBookings = false
                    Log.d("ReviewCommentPage", "Successfully loaded ${adminBookings.size} bookings")
                },
                onFailure = { exception ->
                    Log.e("ReviewCommentPage", "Failed to load bookings", exception)
                    errorMessage = exception.message
                    isLoadingBookings = false
                }
            )
        } catch (e: Exception) {
            Log.e("ReviewCommentPage", "Unexpected error", e)
            errorMessage = e.message
            isLoadingBookings = false
        }
    }

    // Load reviews for Reviews tab
    LaunchedEffect(Unit) {
        isLoadingReviews = true
        try {
            repository.getAdminReviews().fold(
                onSuccess = { realReviews ->
                    allReviews = realReviews
                    reviews = realReviews
                    filteredReviews = realReviews
                    isLoadingReviews = false
                    Log.d("ReviewCommentPage", "Successfully loaded ${realReviews.size} real reviews")
                },
                onFailure = { exception ->
                    Log.e("ReviewCommentPage", "Failed to load reviews", exception)
                    errorMessage = exception.message
                    isLoadingReviews = false
                }
            )
        } catch (e: Exception) {
            Log.e("ReviewCommentPage", "Unexpected error loading reviews", e)
            errorMessage = e.message
            isLoadingReviews = false
        }
    }

    // Filter data when search value changes
    LaunchedEffect(searchValue, allBookings, allReviews) {
        if (searchValue.isBlank()) {
            filteredBookings = allBookings
            filteredReviews = allReviews
        } else {
            // Filter bookings by guest name, chalet name, or receipt ID
            filteredBookings = allBookings.filter { booking ->
                booking.guestName.contains(searchValue, ignoreCase = true) ||
                        booking.chaletName.contains(searchValue, ignoreCase = true) ||
                        booking.receiptId.contains(searchValue, ignoreCase = true) ||
                        booking.guestEmail.contains(searchValue, ignoreCase = true)
            }

            // Filter reviews by guest name, chalet name, or comment content
            filteredReviews = allReviews.filter { review ->
                review.guestName.contains(searchValue, ignoreCase = true) ||
                        review.chaletName.contains(searchValue, ignoreCase = true) ||
                        review.comment.contains(searchValue, ignoreCase = true) ||
                        review.guestEmail.contains(searchValue, ignoreCase = true)
            }
        }

        Log.d("ReviewCommentPage", "Search '$searchValue': Found ${filteredBookings.size} bookings, ${filteredReviews.size} reviews")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF0D0))
            .statusBarsPadding()
    ) {

        AdminTopBar(
            title = "Admin Dashboard",
            showSearch = true,
            onSearchValueChange = { searchValue = it },
            searchValue = searchValue,
            showFilter = false,
            onFilterClick = { }
        )
        // Tab navigation
        HistNavigationTabBar(
            selectedTabIndex = selectedTabIndex,
            onTabSelected = { newTabIndex ->
                selectedTabIndex = newTabIndex
                Log.d("ReviewCommentPage", "Switched to tab $newTabIndex")
            }
        )

        // Content based on selected tab
        when (selectedTabIndex) {
            0 -> HistoryTabContent(
                bookings = filteredBookings,
                isLoading = isLoadingBookings,
                errorMessage = errorMessage,
                navController = navController,
                searchQuery = searchValue
            )
            1 -> ReviewsTabContent(
                reviews = filteredReviews,
                isLoading = isLoadingReviews,
                errorMessage = errorMessage,
                onReviewClick = { review ->
                    navController.navigate("review_detail/${review.id}")
                },
                onUserAvatarClick = { review ->
                    navController.navigate("user_profile/${review.guestEmail}")
                },
                navController = navController,
                searchQuery = searchValue
            )
        }
    }
}
@Composable
fun HistNavigationTabBar(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("History", "Reviews")

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, tabName ->
                HistNavigationTabItem(
                    text = tabName,
                    isSelected = selectedTabIndex == index,
                    onClick = { onTabSelected(index) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.Black.copy(alpha = 0.12f))
        )
    }
}

@Composable
fun HistNavigationTabItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) Color.Black else Color.Gray,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Box(
                modifier = Modifier
                    .width(if (isSelected) 40.dp else 0.dp)
                    .height(2.dp)
                    .background(
                        if (isSelected) Color.Black else Color.Transparent,
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Composable
fun HistoryTabContent(
    bookings: List<BookingInfo>,
    isLoading: Boolean,
    errorMessage: String?,
    navController: NavController,
    searchQuery: String = ""
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF0D0))
            .padding(16.dp)
    ) {
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFFE0A0))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading bookings...",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            errorMessage != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Error",
                            tint = Color.Red,
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Failed to load bookings",
                            fontSize = 18.sp,
                            color = Color.Red,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage,
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            }

            bookings.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = "No bookings",
                            tint = Color.Gray,
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = "No bookings found for \"$searchQuery\"",
                                fontSize = 18.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Try searching with different keywords",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "No bookings yet",
                                fontSize = 18.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Bookings will appear here once guests book your chalets",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            else -> {
                // Show search results info if searching
                if (searchQuery.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                    ) {
                        Text(
                            text = "Found ${bookings.size} booking${if (bookings.size != 1) "s" else ""} for \"$searchQuery\"",
                            modifier = Modifier.padding(12.dp),
                            fontSize = 14.sp,
                            color = Color(0xFF1976D2),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(bookings) { booking ->
                        BookingCard(
                            booking = booking,
                            onDetailsClick = { selectedBooking ->
                                navController.navigate("booking_detail/${selectedBooking.receiptId}")
                            },
                            onUserLongPress = { userEmail ->
                                navController.navigate("user_profile/$userEmail")
                            },
                            searchQuery = searchQuery
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserProfileDialog(
    userName: String,
    userEmail: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var userAvatarUrl by remember { mutableStateOf("") }
    val repository = remember { HomestayRepository() }

    LaunchedEffect(userEmail) {
        repository.getUserByEmail(userEmail).fold(
            onSuccess = { userData ->
                userAvatarUrl = userData?.get("avatarUrl") as? String ?: ""
            },
            onFailure = {
                userAvatarUrl = ""
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(userAvatarUrl.ifEmpty { R.drawable.ic_person })
                            .crossfade(true)
                            .build(),
                        contentDescription = "User Avatar",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = R.drawable.ic_person),
                        placeholder = painterResource(id = R.drawable.ic_person)
                    )
                }

                Column {
                    Text(
                        text = "View User Profile",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        },
        text = {
            Column {
                Text(
                    text = "Do you want to view $userName's profile?",
                    fontSize = 16.sp,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Email: $userEmail",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "You can view their booking history, reviews, and contact information.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontStyle = FontStyle.Italic
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFE0A0),
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "View Profile",
                    fontWeight = FontWeight.Medium
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Cancel",
                    color = Color.Gray
                )
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}
@Composable
fun ReviewsTabContent(
    reviews: List<ReviewInfo>,
    isLoading: Boolean,
    errorMessage: String?,
    onReviewClick: (ReviewInfo) -> Unit,
    navController: NavController,
    onUserAvatarClick: (ReviewInfo) -> Unit,
    searchQuery: String = ""
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFFE0A0))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Loading reviews...",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
            }
        }

        errorMessage != null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = "Error",
                        tint = Color.Red,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Failed to load reviews",
                        fontSize = 18.sp,
                        color = Color.Red,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        reviews.isEmpty() -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RateReview,
                        contentDescription = "No reviews",
                        tint = Color.Gray,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (searchQuery.isNotBlank()) {
                        Text(
                            text = "No reviews found for \"$searchQuery\"",
                            fontSize = 18.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Try searching with different keywords",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = "No reviews yet",
                            fontSize = 18.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Guest reviews will appear here",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        else -> {
            Column {
                // Show search results info if searching
                if (searchQuery.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E8))
                    ) {
                        Text(
                            text = "Found ${reviews.size} review${if (reviews.size != 1) "s" else ""} for \"$searchQuery\"",
                            modifier = Modifier.padding(12.dp),
                            fontSize = 14.sp,
                            color = Color(0xFF2E7D32),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(reviews) { review ->
                        ReviewNotificationCard(
                            review = review,
                            onReviewClick = { onReviewClick(review) },
                            onUserAvatarClick = { onUserAvatarClick(review) },
                            searchQuery = searchQuery
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun ReviewNotificationCard(
    review: ReviewInfo,
    onReviewClick: () -> Unit,
    onUserAvatarClick: () -> Unit,
    onUserLongPress: ((String) -> Unit)? = null,
    searchQuery: String = ""
) {
    var showUserDialog by remember { mutableStateOf(false) }
    var userAvatarUrl by remember { mutableStateOf("") }
    val repository = remember { HomestayRepository() }

    LaunchedEffect(review.guestEmail) {
        repository.getUserByEmail(review.guestEmail).fold(
            onSuccess = { userData ->
                userAvatarUrl = userData?.get("avatarUrl") as? String ?: ""
            },
            onFailure = {
                userAvatarUrl = ""
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onReviewClick,
                onLongClick = {
                    if (onUserLongPress != null) {
                        showUserDialog = true
                    }
                }
            ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFDF6E3)
        )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onUserAvatarClick() },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(userAvatarUrl.ifEmpty { R.drawable.ic_person })
                        .crossfade(true)
                        .build(),
                    contentDescription = "User Avatar",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    error = painterResource(id = R.drawable.ic_person),
                    placeholder = painterResource(id = R.drawable.ic_person)
                )
            }

            // Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Header with name and time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        HighlightedText(
                            text = review.guestName,
                            searchQuery = searchQuery,
                            normalStyle = TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        )
                        HighlightedText(
                            text = review.chaletName,
                            searchQuery = searchQuery,
                            normalStyle = TextStyle(
                                fontSize = 14.sp,
                                color = Color.DarkGray,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    Text(
                        text = formatReviewTime(review.reviewDate),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }

                // Star rating
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { index ->
                        Icon(
                            imageVector = if (index < review.rating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Star ${index + 1}",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format("%.1f", review.rating),
                        fontSize = 14.sp,
                        color = Color.DarkGray,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Review comment with highlighting
                HighlightedText(
                    text = review.comment,
                    searchQuery = searchQuery,
                    normalStyle = TextStyle(
                        fontSize = 14.sp,
                        color = Color.Black,
                        lineHeight = 18.sp
                    ),
                    maxLines = 3
                )

                Text(
                    text = "Booking: ${review.bookingDate}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                // Response indicator
                if (review.hasResponse) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back), // Use reply icon if available
                            contentDescription = "Replied",
                            tint = Color(0xFF2196F3),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "You replied",
                            fontSize = 12.sp,
                            color = Color(0xFF2196F3),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showUserDialog) {
        UserProfileDialog(
            userName = review.guestName,
            userEmail = review.guestEmail,
            onConfirm = {
                onUserLongPress?.invoke(review.guestEmail)
                showUserDialog = false
            },
            onDismiss = {
                showUserDialog = false
            }
        )
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewDetailPage(
    navController: NavController,
    reviewId: String
) {
    var review by remember { mutableStateOf<ReviewInfo?>(null) }
    var booking by remember { mutableStateOf<BookingInfo?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmittingResponse by remember { mutableStateOf(false) }

    val repository = remember { HomestayRepository() }
    val coroutineScope = rememberCoroutineScope()

    val refreshReviewData = {
        coroutineScope.launch {
            repository.getAdminReviews().fold(
                onSuccess = { reviews ->
                    val updatedReview = reviews.find { it.id == reviewId }
                    if (updatedReview != null) {
                        review = updatedReview
                    }
                },
                onFailure = { /* Handle error silently */ }
            )
        }
    }

    LaunchedEffect(reviewId) {
        isLoading = true
        try {
            repository.getAdminReviews().fold(
                onSuccess = { reviews ->
                    val foundReview = reviews.find { it.id == reviewId }
                    if (foundReview != null) {
                        review = foundReview

                        repository.getAdminBookings().fold(
                            onSuccess = { bookings ->
                                booking = bookings.find { it.receiptId == foundReview.bookingId }
                                isLoading = false
                            },
                            onFailure = { exception ->
                                errorMessage = "Failed to load booking details: ${exception.message}"
                                isLoading = false
                            }
                        )
                    } else {
                        errorMessage = "Review not found"
                        isLoading = false
                    }
                },
                onFailure = { exception ->
                    errorMessage = "Failed to load review: ${exception.message}"
                    isLoading = false
                }
            )
        } catch (e: Exception) {
            errorMessage = e.message
            isLoading = false
        }
    }

    Scaffold(
        modifier = Modifier
            .background(Color(0xFFFFE0A0))
            .statusBarsPadding(),
        containerColor = Color(0xFFFFF0D0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Review Details",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFFE0A0),
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black
                )
            )
        }
    ) { paddingValues ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFFE0A0))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading review details...",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            review == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Error",
                            tint = Color.Red,
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = errorMessage ?: "Review not found",
                            fontSize = 18.sp,
                            color = Color.Red,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFE0A0)
                            )
                        ) {
                            Text("Go Back", color = Color.Black)
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(top = 0.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                    item {
                        ReviewContentCard(review = review!!)
                    }

                    // Guest Information (secondary)
                    item {
                        DetailCard(title = "Guest Information") {
                            DetailRow("Name", review!!.guestName)
                            DetailRow("Email", review!!.guestEmail)
                        }
                    }

                    // Booking Context (auxiliary information)
                    if (booking != null) {
                        item {
                            DetailCard(title = "Related Booking") {
                                DetailRow("Property", booking!!.chaletName)
                                DetailRow("Check-in", booking!!.checkInDate)
                                DetailRow("Check-out", booking!!.checkOutDate)
                                DetailRow(
                                    "Total Amount",
                                    "RM ${String.format("%.2f", booking!!.totalAmount)}"
                                )
                                DetailRow("Booking Status", booking!!.status)
                            }
                        }
                    }

                    item {
                        ReviewResponseCard(
                            review = review!!,
                            isSubmitting = isSubmittingResponse,
                            onResponseSubmit = { responseText ->
                                coroutineScope.launch {
                                    isSubmittingResponse = true
                                    repository.submitReviewResponse(
                                        receiptId = review!!.id,
                                        adminResponse = responseText
                                    ).fold(
                                        onSuccess = {
                                            refreshReviewData()
                                        },
                                        onFailure = { error ->
                                            Log.e("ReviewDetailPage", "Failed to submit response", error)
                                        }
                                    )
                                    isSubmittingResponse = false
                                }
                            },
                            onResponseUpdate = { updatedResponseText ->
                                coroutineScope.launch {
                                    isSubmittingResponse = true
                                    repository.updateReviewResponse(
                                        receiptId = review!!.id,
                                        updatedResponse = updatedResponseText
                                    ).fold(
                                        onSuccess = {
                                            // 刷新review数据
                                            refreshReviewData()
                                        },
                                        onFailure = { error ->
                                            Log.e("ReviewDetailPage", "Failed to update response", error)
                                        }
                                    )
                                    isSubmittingResponse = false
                                }
                            },
                            onResponseDelete = {
                                coroutineScope.launch {
                                    isSubmittingResponse = true
                                    repository.deleteReviewResponse(
                                        receiptId = review!!.id
                                    ).fold(
                                        onSuccess = {
                                            // 刷新review数据
                                            refreshReviewData()
                                        },
                                        onFailure = { error ->
                                            Log.e("ReviewDetailPage", "Failed to delete response", error)
                                        }
                                    )
                                    isSubmittingResponse = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun ReviewContentCard(review: ReviewInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFDF6E3)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "Guest Review",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Text(
                    text = formatReviewTime(review.reviewDate),
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Property name
            Text(
                text = review.chaletName,
                fontSize = 16.sp,
                color = Color.DarkGray,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Rating stars (larger)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) { index ->
                    Icon(
                        imageVector = if (index < review.rating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Star ${index + 1}",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = String.format("%.1f/5.0", review.rating),
                    fontSize = 18.sp,
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Review comment
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Text(
                    text = review.comment,
                    fontSize = 16.sp,
                    color = Color.Black,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun ReviewResponseCard(
    review: ReviewInfo,
    onResponseSubmit: (String) -> Unit,
    onResponseUpdate: (String) -> Unit,
    onResponseDelete: () -> Unit,
    isSubmitting: Boolean = false
) {
    var responseText by remember { mutableStateOf(review.adminResponse ?: "") }
    var isExpanded by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFE8F5E8)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Response",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                when {
                    !review.hasResponse && !isExpanded -> {
                        TextButton(
                            onClick = { isExpanded = true }
                        ) {
                            Text(
                                text = "Reply",
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    isExpanded && !review.hasResponse -> {
                        TextButton(
                            onClick = {
                                isExpanded = false
                                responseText = ""
                            }
                        ) {
                            Text(
                                text = "Cancel",
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    review.hasResponse && !isEditing -> {
                        Row {
                            TextButton(
                                onClick = {
                                    isEditing = true
                                    responseText = review.adminResponse ?: ""
                                }
                            ) {
                                Text(
                                    text = "Edit",
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            TextButton(
                                onClick = onResponseDelete
                            ) {
                                Text(
                                    text = "Delete",
                                    color = Color.Red,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    isEditing -> {
                        TextButton(
                            onClick = {
                                isEditing = false
                                responseText = review.adminResponse ?: ""
                            }
                        ) {
                            Text(
                                text = "Cancel",
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (review.hasResponse && !isEditing) {
                // Show existing response
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Your Response:",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = review.adminResponse ?: "",
                            fontSize = 14.sp,
                            color = Color.Black,
                            lineHeight = 20.sp
                        )

                        if (review.responseDate != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Responded ${formatReviewTime(review.responseDate)}",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                }
            } else if (isExpanded || isEditing) {
                // Show reply/edit input
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = responseText,
                    onValueChange = { responseText = it },
                    label = { Text(if (isEditing) "Edit your response..." else "Write your response...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isSubmitting,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF2E7D32),
                        focusedLabelColor = Color(0xFF2E7D32)
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            if (responseText.trim().isNotBlank()) {
                                if (isEditing) {
                                    onResponseUpdate(responseText.trim())
                                } else {
                                    onResponseSubmit(responseText.trim())
                                }
                            }
                        },
                        enabled = responseText.trim().isNotBlank() && !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2E7D32),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (isEditing) "Update Response" else "Submit Response")
                        }
                    }
                }
            } else if (!review.hasResponse) {
                // Show empty state
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No response yet. Click Reply to respond to this review.",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun BookingOverviewCard(booking: BookingInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFDF6E3)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Booking Overview",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Property name (prominent)
            Text(
                text = booking.chaletName.ifBlank { "Unknown Property" },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Dates section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    DetailRow("Check-in Date", booking.checkInDate.ifBlank { "Not specified" })
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailRow("Check-out Date", booking.checkOutDate.ifBlank { "Not specified" })
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Status and amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status
                val (statusColor, statusText) = when (booking.status.lowercase()) {
                    "confirmed" -> Color(0xFF4CAF50) to "Confirmed"
                    "pending" -> Color(0xFFFF9800) to "Pending"
                    "cancelled" -> Color(0xFFF44336) to "Cancelled"
                    "completed" -> Color(0xFF2196F3) to "Completed"
                    else -> Color.Gray to booking.status.ifBlank { "Unknown" }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = statusText,
                        fontSize = 16.sp,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Total amount
                Text(
                    text = "RM ${String.format("%.2f", booking.totalAmount)}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
            }
        }
    }
}

@Composable
fun RelatedReviewCard(
    review: ReviewInfo?,
    onReviewClick: (ReviewInfo) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (review != null) Color(0xFFFDF6E3) else Color(0xFFF5F5F5)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Guest Review",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                if (review != null) {
                    Button(
                        onClick = { onReviewClick(review) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFE2A9),
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "View Full Review",
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (review != null) {
                // Show review preview
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { index ->
                        Icon(
                            imageVector = if (index < review.rating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Star ${index + 1}",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = String.format("%.1f", review.rating),
                        fontSize = 14.sp,
                        color = Color.Black,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = review.comment,
                    fontSize = 14.sp,
                    color = Color.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                // No review case
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.RateReview,
                        contentDescription = "No review",
                        tint = Color.Gray,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No review yet",
                        fontSize = 16.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "The guest hasn't left a review for this booking",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun BookingCard(
    booking: BookingInfo,
    onDetailsClick: (BookingInfo) -> Unit,
    onUserLongPress: ((String) -> Unit)? = null,
    searchQuery: String = ""
) {
    var showUserDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { /*  */ },
                onLongClick = {
                    if (onUserLongPress != null) {
                        showUserDialog = true
                    }
                }
            ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFDF6E3)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Guest Name with highlighting
            HighlightedText(
                text = booking.guestName.ifBlank { "Guest" },
                searchQuery = searchQuery,
                normalStyle = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Property Name with highlighting
            HighlightedText(
                text = booking.chaletName.ifBlank { "Unknown Property" },
                searchQuery = searchQuery,
                normalStyle = TextStyle(
                    fontSize = 16.sp,
                    color = Color.Black,
                    fontWeight = FontWeight.Medium
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Check-in Date
            Text(
                text = "Check-in Date: ${booking.checkInDate.ifBlank { "Not specified" }}",
                fontSize = 14.sp,
                color = Color.DarkGray
            )

            // Check-out Date
            Text(
                text = "Check-out Date: ${booking.checkOutDate.ifBlank { "Not specified" }}",
                fontSize = 14.sp,
                color = Color.DarkGray
            )

            // Receipt ID with highlighting
            if (searchQuery.isNotBlank() && booking.receiptId.contains(searchQuery, ignoreCase = true)) {
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    Text(
                        text = "Receipt ID: ",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    HighlightedText(
                        text = booking.receiptId,
                        searchQuery = searchQuery,
                        normalStyle = TextStyle(
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom row with status and details button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Booking Status
                val (statusColor, statusText) = when (booking.status.lowercase()) {
                    "confirmed" -> Color(0xFF4CAF50) to "Confirmed"
                    "pending" -> Color(0xFFFF9800) to "Pending"
                    "cancelled" -> Color(0xFFF44336) to "Cancelled"
                    "completed" -> Color(0xFF2196F3) to "Completed"
                    else -> Color.Gray to booking.status.ifBlank { "Unknown" }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = statusText,
                        fontSize = 14.sp,
                        color = statusColor,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Details Button
                Button(
                    onClick = { onDetailsClick(booking) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFE0A0),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Details",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Total Amount
            if (booking.totalAmount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Total: RM ${String.format("%.2f", booking.totalAmount)}",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontStyle = FontStyle.Italic
                )
            }
        }
    }

    // 用户确认对话框
    if (showUserDialog) {
        UserProfileDialog(
            userName = booking.guestName.ifBlank { "Guest" },
            userEmail = booking.guestEmail,
            onConfirm = {
                onUserLongPress?.invoke(booking.guestEmail)
                showUserDialog = false
            },
            onDismiss = {
                showUserDialog = false
            }
        )
    }
}
private fun formatReviewTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60000 -> "Just now"
        diff < 3600000 -> "${diff / 60000}m ago"
        diff < 86400000 -> "${diff / 3600000}h ago"
        diff < 2592000000 -> "${diff / 86400000}d ago"
        else -> {
            val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
            sdf.format(Date(timestamp))
        }
    }
}

@Composable
fun HighlightedText(
    text: String,
    searchQuery: String,
    normalStyle: TextStyle,
    highlightColor: Color = Color(0xFFFFEB3B),
    maxLines: Int = Int.MAX_VALUE
) {
    if (searchQuery.isBlank()) {
        Text(
            text = text,
            style = normalStyle,
            maxLines = maxLines,
            overflow = if (maxLines != Int.MAX_VALUE) TextOverflow.Ellipsis else TextOverflow.Clip
        )
    } else {
        val index = text.indexOf(searchQuery, ignoreCase = true)
        if (index >= 0) {
            val beforeMatch = text.substring(0, index)
            val match = text.substring(index, index + searchQuery.length)
            val afterMatch = text.substring(index + searchQuery.length)

            val annotatedString = buildAnnotatedString {
                withStyle(normalStyle.toSpanStyle()) {
                    append(beforeMatch)
                }
                withStyle(normalStyle.copy(background = highlightColor).toSpanStyle()) {
                    append(match)
                }
                withStyle(normalStyle.toSpanStyle()) {
                    append(afterMatch)
                }
            }
            Text(
                text = annotatedString,
                maxLines = maxLines,
                overflow = if (maxLines != Int.MAX_VALUE) TextOverflow.Ellipsis else TextOverflow.Clip
            )

        } else {
            Text(
                text = text,
                style = normalStyle,
                maxLines = maxLines,
                overflow = if (maxLines != Int.MAX_VALUE) TextOverflow.Ellipsis else TextOverflow.Clip
            )
        }
    }
}