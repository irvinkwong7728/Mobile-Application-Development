package com.example.assignmenttest.HomestayScreen

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.assignmenttest.Repository.BookingRepository
import com.example.assignmenttest.Repository.Receipt
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.Repository.HomestayBasicInfo
import com.example.assignmenttest.ProfilePage.AvatarImage
import com.example.assignmenttest.Repository.AuthRepository
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun ReviewContent(homestayId: String) {
    var reviews by remember { mutableStateOf<List<Receipt>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var homestayInfo by remember { mutableStateOf<HomestayBasicInfo?>(null) }
    var userProfiles by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }

    val homestayRepository = remember { HomestayRepository() }
    val firestore = FirebaseFirestore.getInstance()

    // Load reviews and homestay info
    LaunchedEffect(homestayId) {
        homestayRepository.getHomestayBasicInfo(homestayId)?.let { info ->
            homestayInfo = info
        }

        // Get reviews
        BookingRepository.getHomestayReviews(
            homestayId = homestayId,
            onResult = { reviewList ->
                reviews = reviewList

                val uniqueEmails = reviewList.map { it.userEmail }.distinct()

                val profileMap = mutableMapOf<String, Pair<String, String>>()
                var completedRequests = 0

                if (uniqueEmails.isEmpty()) {
                    isLoading = false
                    return@getHomestayReviews
                }

                uniqueEmails.forEach { email ->
                    firestore.collection("users")
                        .document(email)
                        .get()
                        .addOnSuccessListener { document ->
                            if (document.exists()) {
                                val userName = document.getString("name") ?: "Guest"
                                val avatarUrl = document.getString("avatarUrl") ?: AuthRepository.DEFAULT_AVATAR_URL
                                profileMap[email] = Pair(userName, avatarUrl)
                            } else {
                                profileMap[email] = Pair("Guest", AuthRepository.DEFAULT_AVATAR_URL)
                            }
                            completedRequests++

                            if (completedRequests == uniqueEmails.size) {
                                userProfiles = profileMap
                                isLoading = false
                            }
                        }
                        .addOnFailureListener {
                            profileMap[email] = Pair("Guest", AuthRepository.DEFAULT_AVATAR_URL)
                            completedRequests++

                            if (completedRequests == uniqueEmails.size) {
                                userProfiles = profileMap
                                isLoading = false
                            }
                        }
                }
            },
            onError = { error ->
                errorMessage = error
                isLoading = false
            }
        )
    }

    Column {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (errorMessage != null) {
            Text(
                text = "Error loading reviews: $errorMessage",
                color = Color.Red,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            // Overall rating - calculate from actual reviews for real-time accuracy
            val displayRating = if (reviews.isNotEmpty()) {
                reviews.map { it.reviewRating }.average()
            } else {
                homestayInfo?.rating ?: 0.0
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Text(
                    text = String.format("%.1f", displayRating),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = " / 5.0",
                    fontSize = 16.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "(${reviews.size} reviews)",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }

            // Rating categories (calculate from actual reviews)
            if (reviews.isNotEmpty()) {
                val averageRating = reviews.map { it.reviewRating }.average().toFloat()
                RatingCategory("Overall", averageRating)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Filter buttons (you can implement filtering later)
            Row {
                FilterChip(
                    onClick = { },
                    label = { Text("All") },
                    selected = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(
                    onClick = { },
                    label = { Text("Recent") },
                    selected = false
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Display actual reviews
            if (reviews.isEmpty()) {
                Text(
                    text = "No reviews yet",
                    fontSize = 16.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                reviews.forEach { review ->
                    val userProfile = userProfiles[review.userEmail]
                    ReviewItem(
                        review = review,
                        userName = userProfile?.first ?: "Guest",
                        userAvatarUrl = userProfile?.second ?: AuthRepository.DEFAULT_AVATAR_URL
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun RatingCategory(category: String, rating: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = category,
            fontSize = 14.sp,
            color = Color.Black,
            modifier = Modifier.width(80.dp)
        )

        LinearProgressIndicator(
            progress = rating / 5f,
            modifier = Modifier
                .weight(1f)
                .height(6.dp),
            color = Color(0xFFFFD700),
            trackColor = Color.LightGray
        )
    }
}

@Composable
fun ReviewItem(review: Receipt, userName: String, userAvatarUrl: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // User Avatar
                AvatarImage(
                    avatarUrl = userAvatarUrl,
                    size = 32.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = userName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "Stayed: ${review.checkIn} to ${review.checkOut}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Display rating stars
                Row {
                    repeat(5) { index ->
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (index < review.reviewRating) Color(0xFFFFD700) else Color.LightGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Display review comment if it exists
            if (review.reviewComment.isNotBlank()) {
                Text(
                    text = review.reviewComment,
                    fontSize = 14.sp,
                    color = Color.Black,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Reviewed on ${review.reviewDate}",
                fontSize = 12.sp,
                color = Color.Gray
            )

            if (review.adminResponse.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(24.dp)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "Host Response",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2196F3)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = review.adminResponse,
                            fontSize = 13.sp,
                            color = Color(0xFF424242),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}