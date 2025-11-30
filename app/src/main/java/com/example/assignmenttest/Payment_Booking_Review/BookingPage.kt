package com.example.assignmenttest.Payment_Booking_Review

import com.example.assignmenttest.MainPage.BottomBar
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.assignmenttest.Repository.AuthRepository
import com.example.assignmenttest.Repository.Receipt
import com.example.assignmenttest.Repository.BookingRepository
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.Repository.HomestayBasicInfo
import com.example.assignmenttest.TopBar
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BookingsPage(navController: NavController) {
    var selectedTab by remember { mutableStateOf("Current") }
    var allReceipts by remember { mutableStateOf<List<Receipt>>(emptyList()) }
    var homestayInfoMap by remember { mutableStateOf<Map<String, HomestayBasicInfo>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val homestayRepository = remember { HomestayRepository() }
    val scope = rememberCoroutineScope()

    // Load user bookings and homestay info
    LaunchedEffect(AuthRepository.currentUserData.value) {
        AuthRepository.currentUserData.value?.let { userData ->
            val collection = if (userData.role == "admin") "admins" else "users"

            BookingRepository.firestore.collection(collection)
                .document(userData.email)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val bookingReferences = document.get("bookings") as? List<String> ?: emptyList()

                        if (bookingReferences.isEmpty()) {
                            allReceipts = emptyList()
                            isLoading = false
                            return@addOnSuccessListener
                        }

                        // Fetch all receipts
                        val receipts = mutableListOf<Receipt>()
                        var completedFetches = 0

                        bookingReferences.forEach { bookingReference ->
                            BookingRepository.getReceiptByReference(
                                bookingReference = bookingReference,
                                onResult = { receipt ->
                                    receipt?.let { receipts.add(it) }

                                    completedFetches++
                                    if (completedFetches == bookingReferences.size) {
                                        allReceipts = receipts.sortedByDescending { it.bookingDate }

                                        // Load homestay info for each unique homestay
                                        scope.launch {
                                            val infoMap = mutableMapOf<String, HomestayBasicInfo>()
                                            val uniqueHomestayIds = receipts.map { it.homestayId }.distinct()

                                            uniqueHomestayIds.forEach { homestayId ->
                                                homestayRepository.getHomestayBasicInfo(homestayId)?.let { info ->
                                                    infoMap[homestayId] = info
                                                }
                                            }
                                            homestayInfoMap = infoMap
                                            isLoading = false
                                        }
                                    }
                                },
                                onError = { error ->
                                    Log.e("BookingsPage", "Error loading receipt $bookingReference: $error")
                                    completedFetches++
                                    if (completedFetches == bookingReferences.size) {
                                        allReceipts = receipts.sortedByDescending { it.bookingDate }
                                        isLoading = false
                                    }
                                }
                            )
                        }
                    } else {
                        allReceipts = emptyList()
                        isLoading = false
                    }
                }
                .addOnFailureListener { exception ->
                    Log.e("BookingsPage", "Error loading user bookings: ${exception.message}")
                    errorMessage = exception.message
                    isLoading = false
                }
        } ?: run {
            errorMessage = "No user data found"
            isLoading = false
        }
    }

    // Filter receipts based on selected tab
    val filteredReceipts = remember(allReceipts, selectedTab) {
        val today = LocalDate.now()

        when (selectedTab) {
            "Current" -> allReceipts.filter { receipt ->
                val checkOutDate = LocalDate.parse(receipt.checkOut)
                receipt.userStatus == "confirmed" && (checkOutDate.isAfter(today) || checkOutDate.isEqual(today))
            }
            "History" -> allReceipts.filter { receipt ->
                val checkOutDate = LocalDate.parse(receipt.checkOut)
                receipt.userStatus == "confirmed" && checkOutDate.isBefore(today)
            }
            "Canceled" -> allReceipts.filter { receipt ->
                receipt.userStatus == "cancelled"
            }
            else -> emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(
            title = "Booking",
            navController = navController,
            showBack = false
        )

        // Tab Section
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabButton(
                text = "Current",
                isSelected = selectedTab == "Current",
                onClick = { selectedTab = "Current" }
            )
            TabButton(
                text = "History",
                isSelected = selectedTab == "History",
                onClick = { selectedTab = "History" }
            )
            TabButton(
                text = "Canceled",
                isSelected = selectedTab == "Canceled",
                onClick = { selectedTab = "Canceled" }
            )
        }

        // Content based on selected tab
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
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
                                text = "Error loading bookings",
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
                        }
                    }
                }
                filteredReceipts.isEmpty() -> {
                    EmptyBookingsContent(navController, selectedTab)
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredReceipts) { receipt ->
                            val homestayInfo = homestayInfoMap[receipt.homestayId]
                            BookingCard(
                                receipt = receipt,
                                homestayInfo = homestayInfo,
                                navController = navController,
                                selectedTab = selectedTab
                            )
                        }
                    }
                }
            }
        }

        BottomBar(navController = navController)
    }
}

@Composable
fun TabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) Color(0xFFFFB347) else Color.Transparent,
            contentColor = if (isSelected) Color.Black else Color.Gray
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp),
        modifier = Modifier
            .height(40.dp)
            .widthIn(min = 80.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = Color.Black
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BookingCard(
    receipt: Receipt,
    homestayInfo: HomestayBasicInfo?,
    navController: NavController,
    selectedTab: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                navController.navigate("homestay_detail/${receipt.homestayId}")
            },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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

            // Booking details
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = homestayInfo?.name ?: "Unknown Homestay",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Rating stars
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
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (hasHalfStar) {
                        Icon(
                            imageVector = Icons.Default.StarHalf,
                            contentDescription = null,
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    val remainingStars = 5 - fullStars - if (hasHalfStar) 1 else 0
                    repeat(remainingStars) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${String.format("%.1f", rating)} / 5.0",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Format dates for display
                val checkInFormatted = try {
                    val date = LocalDate.parse(receipt.checkIn)
                    date.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                } catch (e: Exception) {
                    receipt.checkIn
                }

                val checkOutFormatted = try {
                    val date = LocalDate.parse(receipt.checkOut)
                    date.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                } catch (e: Exception) {
                    receipt.checkOut
                }

                // Booking info
                Text(
                    text = "Check-in: $checkInFormatted",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Text(
                    text = "Check-out: $checkOutFormatted",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                // Status indicator
                val statusColor = when (receipt.userStatus) {
                    "confirmed" -> Color(0xFF4CAF50)
                    "cancelled" -> Color(0xFFFF5722)
                    "completed" -> Color(0xFF2196F3)
                    else -> Color.Gray
                }

                Text(
                    text = "Status: ${receipt.userStatus.uppercase()}",
                    fontSize = 12.sp,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Ref: ${receipt.bookingReference}",
                    fontSize = 10.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }

            // Action button based on tab
            when (selectedTab) {
                "Current" -> {
                    Column {
                        Button(
                            onClick = {
                                navController.navigate("booking_detail/${receipt.bookingReference}")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFB347)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(
                                text = "View",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )
                        }



                    }
                }

                "History" -> {
                    Button(
                        onClick = {
                            navController.navigate("booking_detail/${receipt.bookingReference}")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2196F3)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "View",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }

                "Canceled" -> {
                    Button(
                        onClick = {
                            navController.navigate("booking_detail/${receipt.bookingReference}")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Gray
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "View",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyBookingsContent(navController: NavController, selectedTab: String) {
    val (title, description) = when (selectedTab) {
        "Current" -> "No Current Bookings" to "You don't have any upcoming bookings."
        "History" -> "No Booking History" to "Your completed bookings will appear here."
        "Canceled" -> "No Canceled Bookings" to "Your canceled bookings will appear here."
        else -> "No Bookings" to "Your bookings will appear here."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = when (selectedTab) {
                "History" -> Icons.Default.History
                "Canceled" -> Icons.Default.Cancel
                else -> Icons.Default.BookOnline
            },
            contentDescription = "Bookings",
            modifier = Modifier.size(80.dp),
            tint = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = description,
            fontSize = 16.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        if (selectedTab == "Current") {
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { navController.navigate("main") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFB347)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Start Booking",
                    color = Color.Black,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}