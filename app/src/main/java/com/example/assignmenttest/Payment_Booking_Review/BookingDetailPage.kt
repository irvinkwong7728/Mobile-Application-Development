package com.example.assignmenttest.Payment_Booking_Review

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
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
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.example.assignmenttest.Repository.FirebaseHomestay
import androidx.compose.material.icons.filled.Check
import com.example.assignmenttest.TopBar

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BookingDetailPage(
    navController: NavController,
    bookingReference: String
) {
    var receipt by remember { mutableStateOf<Receipt?>(null) }
    var homestayInfo by remember { mutableStateOf<HomestayBasicInfo?>(null) }
    var homestayData by remember { mutableStateOf<FirebaseHomestay?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showPaidCancelDialog by remember { mutableStateOf(false) }
    val repository = remember { HomestayRepository() }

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

                        repository.getHomestayById(loadedReceipt.homestayId).collect { result ->
                            result.fold(
                                onSuccess = { homestay ->
                                    homestayData = homestay
                                    isLoading = false
                                },
                                onFailure = {
                                    isLoading = false
                                    errorMessage = "Failed to load homestay details"
                                }
                            )
                        }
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
            title = homestayInfo?.name ?: "Booking Details",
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
                    // Homestay Image and Basic Info
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.LightGray),
                                contentAlignment = Alignment.Center
                            ) {
                                if (homestayInfo?.images?.isNotEmpty() == true) {
                                    AsyncImage(
                                        model = homestayInfo!!.images.first(),
                                        contentDescription = "Homestay Image",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Image counter
                                    if (homestayInfo!!.images.size > 1) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                                .background(
                                                    Color.Black.copy(alpha = 0.7f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "1/${homestayInfo!!.images.size}",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = "No Image",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Homestay Name
                            Text(
                                text = homestayInfo?.name ?: "Unknown Homestay",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Rating
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val rating = homestayInfo?.rating ?: 0.0
                                val fullStars = rating.toInt()
                                val hasHalfStar = (rating - fullStars) >= 0.5

                                repeat(fullStars) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD700),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                if (hasHalfStar) {
                                    Icon(
                                        imageVector = Icons.Default.StarHalf,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD700),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                val remainingStars = 5 - fullStars - if (hasHalfStar) 1 else 0
                                repeat(remainingStars) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${String.format("%.1f", rating)} / 5.0",
                                    fontSize = 14.sp,
                                    color = Color.Gray
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Booking Status
                            val statusColor = when (receipt!!.userStatus) {
                                "confirmed" -> Color(0xFF4CAF50)
                                "cancelled" -> Color(0xFFFF5722)
                                "completed" -> Color(0xFF2196F3)
                                else -> Color.Gray
                            }

                            Row(
                                modifier = Modifier
                                    .background(
                                        statusColor.copy(alpha = 0.1f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = when (receipt!!.userStatus) {
                                        "confirmed" -> Icons.Default.CheckCircle
                                        "cancelled" -> Icons.Default.Cancel
                                        "completed" -> Icons.Default.Done
                                        else -> Icons.Default.Info
                                    },
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (receipt!!.userStatus) {
                                        "confirmed" -> "Confirmed"
                                        "cancelled" -> "Cancelled"
                                        "completed" -> "Completed"
                                        else -> "Unknown"
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Cancellation Policy Section
                    Text(
                        text = "Cancellation Policy:",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Show cancellation policies only when homestayData is loaded
                    val cancellationPolicies = listOf(
                         "Last-Minute Changes",
                        "No-Refund Policy", "Free Date Change",
                        "Free Cancellation"
                    )

                    homestayData?.let { homestay ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            var hasPolicies = false
                            cancellationPolicies.forEach { policy ->
                                if (homestay.filters[policy] == "true") {
                                    hasPolicies = true
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF4CAF50),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = policy,
                                            fontSize = 14.sp,
                                            color = Color(0xFF4CAF50)
                                        )
                                    }
                                }
                            }

                            if (!hasPolicies) {
                                Text(
                                    text = "Standard cancellation policy applies",
                                    fontSize = 14.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    } ?: run {
                        // Show loading state for policies
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Loading policies...",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Booking Information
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
                                text = "Check-in/out",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Format dates
                            val checkInFormatted = try {
                                val date = LocalDate.parse(receipt!!.checkIn)
                                date.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
                            } catch (e: Exception) {
                                receipt!!.checkIn
                            }

                            val checkOutFormatted = try {
                                val date = LocalDate.parse(receipt!!.checkOut)
                                date.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
                            } catch (e: Exception) {
                                receipt!!.checkOut
                            }

                            Text(
                                text = "$checkInFormatted - $checkOutFormatted",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Payment method :",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = receipt!!.paymentMethod,
                                    fontSize = 14.sp,
                                    color = Color.Black
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Details:",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Room Size: 20 m²",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )

                            Text(
                                text = "Up to 2 guests | 1 Queen Bed",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )

                            Text(
                                text = "Total amount: RM${receipt!!.totalAmount}",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }

                // Bottom buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when {
                        // Current bookings - Change Date and Cancel
                        receipt!!.userStatus == "confirmed" -> {
                            val checkOutDate = try {
                                LocalDate.parse(receipt!!.checkOut)
                            } catch (e: Exception) {
                                LocalDate.now()
                            }

                            if (checkOutDate.isAfter(LocalDate.now()) || checkOutDate.isEqual(LocalDate.now())) {
                                // Still upcoming - show current booking buttons
                                Button(
                                    onClick = {
                                        navController.navigate("date_selection/${receipt!!.homestayId}/Date/${receipt!!.bookingReference}")
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFB347)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Change Date",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }

                                Button(
                                    onClick = {
                                        homestayData?.let { homestay ->
                                            val hasFreeCancel = homestay.filters["Free Cancellation"] == "true"
                                            if (hasFreeCancel) {
                                                showCancelDialog = true
                                            } else {
                                                showPaidCancelDialog = true
                                            }
                                        } ?: run {
                                            showPaidCancelDialog = true
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFF5722)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Cancel Booking",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            } else {
                                // Past booking - show review button
                                if (receipt!!.hasReview) {
                                    Button(
                                        onClick = {
                                            // Navigate to view review or show review details
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2196F3)
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Review Submitted (${receipt!!.reviewRating}/5)",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            navController.navigate("review/${receipt!!.bookingReference}")
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF4CAF50)
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Write Review",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Cancelled bookings - just view details, no actions
                        receipt!!.userStatus == "cancelled" -> {
                            Button(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Gray
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Back to Bookings",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Free Cancellation Dialog
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = {
                Text(
                    text = "Cancel Booking",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Are you sure you want to cancel this booking? This homestay offers free cancellation.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        BookingRepository.updateBookingStatus(
                            bookingReference = bookingReference,
                            newStatus = "cancelled"
                        ) { success, error ->
                            showCancelDialog = false
                            if (success) {
                                navController.navigate("bookings") {
                                    popUpTo("bookings") { inclusive = true }
                                }
                            } else {
                                Log.e("BookingDetailPage", "Failed to cancel booking: $error")
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color(0xFFFF5722)
                    )
                ) {
                    Text("Cancel Booking")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelDialog = false }
                ) {
                    Text("Keep Booking")
                }
            }
        )
    }

    // Paid Cancellation Dialog
    if (showPaidCancelDialog) {
        AlertDialog(
            onDismissRequest = { showPaidCancelDialog = false },
            title = {
                Text(
                    text = "Cancellation Fee Required",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text("This homestay does not offer free cancellation.")
                    Spacer(modifier = Modifier.height(8.dp))

                    homestayData?.let { homestay ->

                        if (homestay.filters["No-Refund Policy"] == "true") {
                            Text("• No refund policy applies", color = Color.Red)
                            Text("• No amount will be refunded")
                        }else {
                            val cancellationFee = (receipt!!.totalAmount * 0.15).toInt()
                            val refundAmount = receipt!!.totalAmount - cancellationFee

                            Text("• Cancellation fee: RM$cancellationFee (15%)", color = Color.Red)
                            Text("• Refund amount: RM$refundAmount", color = Color(0xFF4CAF50))
                            Text("• Partial refund policy applies")
                        }

                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Do you still want to proceed with cancellation?")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        BookingRepository.updateBookingStatus(
                            bookingReference = bookingReference,
                            newStatus = "cancelled"
                        ) { success, error ->
                            showPaidCancelDialog = false
                            if (success) {
                                navController.navigate("bookings") {
                                    popUpTo("bookings") { inclusive = true }
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color(0xFFFF5722)
                    )
                ) {
                    Text("Proceed")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPaidCancelDialog = false }
                ) {
                    Text("Keep Booking")
                }
            }
        )
    }
}