package com.example.assignmenttest.Payment_Booking_Review

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.assignmenttest.Repository.BookingRepository
import com.example.assignmenttest.Repository.Receipt
import com.example.assignmenttest.Repository.HomestayBasicInfo
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.TopBar
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ReviewPage(
    navController: NavController,
    bookingReference: String
) {
    var receipt by remember { mutableStateOf<Receipt?>(null) }
    var homestayInfo by remember { mutableStateOf<HomestayBasicInfo?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Review form state
    var rating by remember { mutableStateOf(0) }
    var reviewComment by remember { mutableStateOf("") }
    var showSubmitDialog by remember { mutableStateOf(false) }

    val homestayRepository = remember { HomestayRepository() }
    val scope = rememberCoroutineScope()

    // Load booking details
    LaunchedEffect(bookingReference) {
        BookingRepository.getReceiptByReference(
            bookingReference = bookingReference,
            onResult = { loadedReceipt ->
                if (loadedReceipt != null) {
                    receipt = loadedReceipt
                    scope.launch {
                        homestayRepository.getHomestayBasicInfo(loadedReceipt.homestayId)?.let { info ->
                            homestayInfo = info
                        }
                        isLoading = false
                    }
                } else {
                    errorMessage = "Booking not found"
                    isLoading = false
                }
            },
            onError = { error ->
                errorMessage = error
                isLoading = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(
            title = "Write Review",
            navController = navController,
            showBack = true
        )

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            errorMessage != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Error",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage!!,
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() }
                        ) {
                            Text("Go Back")
                        }
                    }
                }
            }

            receipt != null -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Homestay Information Card
                    HomestayInfoCard(homestayInfo = homestayInfo)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Booking Information Card
                    BookingInfoCard(receipt = receipt!!)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Rating Section
                    RatingSection(
                        rating = rating,
                        onRatingChange = { rating = it }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Review Comment Section
                    ReviewCommentSection(
                        comment = reviewComment,
                        onCommentChange = { reviewComment = it }
                    )

                    Spacer(modifier = Modifier.height(80.dp))
                }

                // Submit Review Button
                Button(
                    onClick = {
                        if (rating > 0) {
                            showSubmitDialog = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (rating > 0) Color(0xFF4CAF50) else Color.Gray
                    ),
                    shape = RoundedCornerShape(8.dp),
                    enabled = rating > 0 && !isSubmitting
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = "Submit Review",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }

    // Submit confirmation dialog
    if (showSubmitDialog) {
        SubmitReviewDialog(
            rating = rating,
            comment = reviewComment,
            onDismiss = { showSubmitDialog = false },
            onConfirm = {
                showSubmitDialog = false
                isSubmitting = true

                BookingRepository.submitReview(
                    bookingReference = bookingReference,
                    rating = rating,
                    comment = reviewComment
                ) { success, error ->
                    isSubmitting = false
                    if (success) {
                        navController.navigate("bookings") {
                            popUpTo("bookings") { inclusive = true }
                        }
                    } else {
                        Log.e("ReviewPage", "Failed to submit review: $error")
                        // You might want to show an error message
                    }
                }
            }
        )
    }
}

@Composable
fun HomestayInfoCard(homestayInfo: HomestayBasicInfo?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Rate Your Stay",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Homestay Image
                Box(
                    modifier = Modifier
                        .size(80.dp, 60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.LightGray),
                    contentAlignment = Alignment.Center
                ) {
                    if (homestayInfo?.images?.isNotEmpty() == true) {
                        AsyncImage(
                            model = homestayInfo.images.first(),
                            contentDescription = "Homestay Image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "No Image",
                            tint = Color.Gray,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = homestayInfo?.name ?: "Unknown Homestay",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                }
            }
        }
    }
}

@Composable
fun BookingInfoCard(receipt: Receipt) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Your Booking",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Check-in",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = receipt.checkIn,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }

                Column {
                    Text(
                        text = "Check-out",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = receipt.checkOut,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }

                Column {
                    Text(
                        text = "Total",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "RM${receipt.totalAmount}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Ref: ${receipt.bookingReference}",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun RatingSection(
    rating: Int,
    onRatingChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "How would you rate your stay?",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Star Rating
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(5) { index ->
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Star ${index + 1}",
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onRatingChange(index + 1) },
                        tint = if (index < rating) Color(0xFFFFD700) else Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Rating Description
            Text(
                text = when (rating) {
                    1 -> "Poor"
                    2 -> "Fair"
                    3 -> "Good"
                    4 -> "Very Good"
                    5 -> "Excellent"
                    else -> "Tap to rate"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = if (rating > 0) Color.Black else Color.Gray
            )
        }
    }
}

@Composable
fun ReviewCommentSection(
    comment: String,
    onCommentChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Share your experience (Optional)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = comment,
                onValueChange = onCommentChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                placeholder = {
                    Text(
                        "Tell other guests about your experience...",
                        color = Color.Gray
                    )
                },
                maxLines = 5,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF4CAF50),
                    unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f)
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${comment.length}/500 characters",
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SubmitReviewDialog(
    rating: Int,
    comment: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Submit Review",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Your rating: $rating/5 stars",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )

                if (comment.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "\"$comment\"",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        fontStyle = FontStyle.Italic
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Once submitted, you cannot modify this review.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50)
                )
            ) {
                Text("Submit", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}