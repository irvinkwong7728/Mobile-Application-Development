package com.example.assignmenttest.AdminScreen
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.Repository.BookingInfo
import com.example.assignmenttest.Repository.ReviewInfo
import com.example.assignmenttest.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Data class for user profile
data class UserProfileInfo(
    val name: String,
    val email: String,
    val phone: String = "",
    val memberSince: String,
    val totalBookings: Int,
    val totalReviews: Int,
    val totalSpent: Double,
    val favoriteProperties: List<String> = emptyList(),
    val accountStatus: String = "Active",
    val avatarUrl: String = ""
)

fun createUserProfileFromData(
    bookings: List<BookingInfo>,
    reviews: List<ReviewInfo>,
    email: String,
    avatarUrl: String = "" // Add avatar parameter
): UserProfileInfo {
    val name = bookings.firstOrNull()?.guestName
        ?: reviews.firstOrNull()?.guestName
        ?: "Unknown User"

    // Calculate member since (earliest booking date)
    val earliestBooking = bookings.minByOrNull { it.bookingDate }
    val memberSince = earliestBooking?.let {
        try {
            val date = Date(it.bookingDate)
            SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(date)
        } catch (e: Exception) {
            "Unknown"
        }
    } ?: "Unknown"

    // Calculate total spent
    val totalSpent = bookings.sumOf { it.totalAmount }

    // Get favorite properties (most booked ones)
    val favoriteProperties = bookings
        .groupBy { it.chaletName }
        .toList()
        .sortedByDescending { it.second.size }
        .take(3)
        .map { it.first }

    return UserProfileInfo(
        name = name,
        email = email,
        memberSince = memberSince,
        totalBookings = bookings.size,
        totalReviews = reviews.size,
        totalSpent = totalSpent,
        favoriteProperties = favoriteProperties,
        avatarUrl = avatarUrl // Include avatar URL
    )
}

// Updated UserProfileHeader with avatar image support
@Composable
fun UserProfileHeader(userProfile: UserProfileInfo) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFDF6E3)
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // User Avatar with Image Support
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (userProfile.avatarUrl.isNotEmpty()) {
                    // Load image from URL using AsyncImage (Coil)
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(userProfile.avatarUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "User Avatar",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = R.drawable.ic_person), // Fallback icon
                        placeholder = painterResource(id = R.drawable.ic_person)
                    )
                } else {
                    // Fallback to text-based avatar if no image URL
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFE3F2FD)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userProfile.name.take(2).uppercase(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1976D2)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // User Name
            Text(
                text = userProfile.name,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Email (clickable for contact)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.clickable {
                    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:${userProfile.email}")
                        putExtra(Intent.EXTRA_SUBJECT, "Homestay Inquiry")
                    }
                    try {
                        context.startActivity(Intent.createChooser(emailIntent, "Send Email"))
                    } catch (e: Exception) {
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = "Email",
                    tint = Color(0xFF1976D2),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = userProfile.email,
                    fontSize = 16.sp,
                    color = Color(0xFF1976D2),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                UserStatItem(
                    value = userProfile.totalBookings.toString(),
                    label = "Bookings"
                )
                UserStatItem(
                    value = userProfile.totalReviews.toString(),
                    label = "Reviews"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Additional Info
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    InfoRow("Member Since", userProfile.memberSince)
                    InfoRow("Total Spent", "RM ${String.format("%.2f", userProfile.totalSpent)}")
                    InfoRow("Account Status", userProfile.accountStatus)

                    if (userProfile.favoriteProperties.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Favorite Properties:",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        userProfile.favoriteProperties.forEach { property ->
                            Text(
                                text = "• $property",
                                fontSize = 11.sp,
                                color = Color.DarkGray,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfilePage(
    navController: NavController,
    userEmail: String
) {
    var userBookings by remember { mutableStateOf<List<BookingInfo>>(emptyList()) }
    var userReviews by remember { mutableStateOf<List<ReviewInfo>>(emptyList()) }
    var userAvatarUrl by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedTabIndex by remember { mutableStateOf(0) }

    // User profile data (derived from bookings/reviews)
    var userProfile by remember { mutableStateOf<UserProfileInfo?>(null) }

    val repository = remember { HomestayRepository() }

    LaunchedEffect(userEmail) {
        isLoading = true
        try {
            repository.getUserByEmail(userEmail).fold(
                onSuccess = { userData ->
                    userAvatarUrl = userData?.get("avatarUrl") as? String ?: ""
                },
                onFailure = {
                    userAvatarUrl = ""
                }
            )

            // Load user's bookings
            repository.getAdminBookings().fold(
                onSuccess = { allBookings ->
                    val filteredBookings = allBookings.filter {
                        it.guestEmail.equals(userEmail, ignoreCase = true)
                    }
                    userBookings = filteredBookings

                    // Load user's reviews
                    repository.getAdminReviews().fold(
                        onSuccess = { allReviews ->
                            val filteredReviews = allReviews.filter {
                                it.guestEmail.equals(userEmail, ignoreCase = true)
                            }
                            userReviews = filteredReviews

                            // Create user profile from available data with avatar URL
                            if (filteredBookings.isNotEmpty() || filteredReviews.isNotEmpty()) {
                                userProfile = createUserProfileFromData(
                                    filteredBookings,
                                    filteredReviews,
                                    userEmail,
                                    userAvatarUrl
                                )
                            }
                            isLoading = false
                        },
                        onFailure = { exception ->
                            // Still show bookings even if reviews fail to load
                            if (filteredBookings.isNotEmpty()) {
                                userProfile = createUserProfileFromData(
                                    filteredBookings,
                                    emptyList(),
                                    userEmail,
                                    userAvatarUrl // 传递获取到的头像URL
                                )
                            }
                            isLoading = false
                        }
                    )
                },
                onFailure = { exception ->
                    errorMessage = "Failed to load user data: ${exception.message}"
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
                        text = "User Profile",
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
                            text = "Loading user profile...",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            userProfile == null -> {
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
                            text = errorMessage ?: "User not found",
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    // User Profile Header
                    UserProfileHeader(userProfile = userProfile!!)

                    // Tab Navigation
                    UserProfileTabBar(
                        selectedTabIndex = selectedTabIndex,
                        onTabSelected = { selectedTabIndex = it },
                        bookingsCount = userBookings.size,
                        reviewsCount = userReviews.size
                    )

                    // Tab Content
                    when (selectedTabIndex) {
                        0 -> UserBookingsTabContent(
                            bookings = userBookings,
                            navController = navController
                        )
                        1 -> UserReviewsTabContent(
                            reviews = userReviews,
                            navController = navController
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun UserStatItem(value: String, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2E7D32)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color.Gray,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color.Gray,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontSize = 12.sp,
            color = Color.Black,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun UserProfileTabBar(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    bookingsCount: Int,
    reviewsCount: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        UserProfileTabItem(
            text = "Bookings ($bookingsCount)",
            isSelected = selectedTabIndex == 0,
            onClick = { onTabSelected(0) },
            modifier = Modifier.weight(1f)
        )
        UserProfileTabItem(
            text = "Reviews ($reviewsCount)",
            isSelected = selectedTabIndex == 1,
            onClick = { onTabSelected(1) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun UserProfileTabItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable { onClick() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.Black else Color.Gray
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width(if (isSelected) 60.dp else 0.dp)
                    .height(2.dp)
                    .background(
                        if (isSelected) Color(0xFFFFE0A0) else Color.Transparent,
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Composable
fun UserBookingsTabContent(
    bookings: List<BookingInfo>,
    navController: NavController
) {
    if (bookings.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.BookmarkBorder,
                    contentDescription = "No bookings",
                    tint = Color.Gray,
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No bookings found",
                    fontSize = 18.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(bookings) { booking ->
                UserBookingCard(
                    booking = booking,
                    onDetailsClick = {
                        navController.navigate("booking_detail/${booking.receiptId}")
                    }
                )
            }
        }
    }
}

@Composable
fun UserReviewsTabContent(
    reviews: List<ReviewInfo>,
    navController: NavController
) {
    if (reviews.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.RateReview,
                    contentDescription = "No reviews",
                    tint = Color.Gray,
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No reviews found",
                    fontSize = 18.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(reviews) { review ->
                UserReviewCard(
                    review = review,
                    onDetailsClick = {
                        navController.navigate("review_detail/${review.id}")
                    }
                )
            }
        }
    }
}

@Composable
fun UserBookingCard(
    booking: BookingInfo,
    onDetailsClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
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
                        text = booking.chaletName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${booking.checkInDate} - ${booking.checkOutDate}",
                        fontSize = 14.sp,
                        color = Color.DarkGray
                    )
                }

                Text(
                    text = "RM ${String.format("%.2f", booking.totalAmount)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                    else -> Color.Gray to booking.status
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        color = statusColor,
                        fontWeight = FontWeight.Medium
                    )
                }

                TextButton(onClick = onDetailsClick) {
                    Text(
                        text = "View Details",
                        color = Color(0xFF1976D2),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun UserReviewCard(
    review: ReviewInfo,
    onDetailsClick: () -> Unit
) {
    var userAvatarUrl by remember { mutableStateOf("") }
    val repository = remember { HomestayRepository() }

    // 获取用户头像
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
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

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = review.guestName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Text(
                                text = review.chaletName,
                                fontSize = 14.sp,
                                color = Color.DarkGray
                            )
                        }

                        Text(
                            text = formatReviewTime(review.reviewDate),
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Rating stars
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
                            fontSize = 12.sp,
                            color = Color.DarkGray
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = review.comment,
                        fontSize = 14.sp,
                        color = Color.Black,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDetailsClick) {
                            Text(
                                text = "View Full Review",
                                color = Color(0xFF1976D2),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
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