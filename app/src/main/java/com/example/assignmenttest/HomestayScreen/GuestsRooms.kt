package com.example.assignmenttest.HomestayScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object GuestRoomManager {
    private var _adultCount = mutableStateOf(2)
    private var _childrenCount = mutableStateOf(0)
    private var _roomCount = mutableStateOf(1)

    val adultCount: State<Int> = _adultCount
    val childrenCount: State<Int> = _childrenCount
    val roomCount: State<Int> = _roomCount

    fun setAdultCount(count: Int) {
        _adultCount.value = count
    }

    fun setChildrenCount(count: Int) {
        _childrenCount.value = count
    }

    fun setRoomCount(count: Int) {
        _roomCount.value = count
    }

    fun getTotalGuests(): Int {
        return _adultCount.value + _childrenCount.value
    }

    fun getSummary(): String {
        val totalGuests = getTotalGuests()
        val rooms = _roomCount.value
        return "$totalGuests guests • $rooms room${if (rooms > 1) "s" else ""}"
    }

    fun resetToDefaults() {
        _adultCount.value = 2
        _childrenCount.value = 0
        _roomCount.value = 1
    }
}

@Composable
fun GuestsRoomsSelectionPage(
    navController: NavController,
    homestayId: String
) {
    var maxGuests by remember { mutableStateOf(2) }
    var maxRooms by remember { mutableStateOf(1) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val adultCount by GuestRoomManager.adultCount
    val childrenCount by GuestRoomManager.childrenCount
    val roomCount by GuestRoomManager.roomCount

    // Fetch homestay limits from Firebase
    LaunchedEffect(homestayId) {
        try {
            val db = FirebaseFirestore.getInstance()
            val document = db.collection("homestays").document(homestayId).get().await()

            // Get max guests and rooms from Firebase
            val guestNoStr = document.getString("guestNo") ?: "2"
            val roomsStr = document.getString("room") ?: "1"

            maxGuests = guestNoStr.toIntOrNull() ?: 2
            maxRooms = roomsStr.toIntOrNull() ?: 1

            // Reset counts if they exceed limits
            if (GuestRoomManager.getTotalGuests() > maxGuests) {
                GuestRoomManager.setAdultCount(maxGuests.coerceAtLeast(1))
                GuestRoomManager.setChildrenCount(0)
            }
            if (roomCount > maxRooms) {
                GuestRoomManager.setRoomCount(maxRooms)
            }

        } catch (e: Exception) {
            errorMessage = "Failed to load homestay information: ${e.message}"
            maxGuests = 2
            maxRooms = 1
        } finally {
            isLoading = false
        }
    }

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        errorMessage?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Text(
                    text = error,
                    color = Color(0xFFD32F2F),
                    modifier = Modifier.padding(12.dp),
                    fontSize = 14.sp
                )
            }
        }


        // Adults Section
        GuestSelectionItem(
            title = "Adults",
            subtitle = "Age 13+",
            count = adultCount,
            onIncrement = {
                val newTotal = adultCount + 1 + childrenCount
                if (newTotal <= maxGuests) {
                    GuestRoomManager.setAdultCount(adultCount + 1)
                }
            },
            onDecrement = {
                if (adultCount > 1) { // At least 1 adult required
                    GuestRoomManager.setAdultCount(adultCount - 1)
                }
            },
            canIncrement = (adultCount + childrenCount) < maxGuests,
            canDecrement = adultCount > 1
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Children Section
        GuestSelectionItem(
            title = "Children",
            subtitle = "Ages 2–12",
            count = childrenCount,
            onIncrement = {
                val newTotal = adultCount + childrenCount + 1
                if (newTotal <= maxGuests) {
                    GuestRoomManager.setChildrenCount(childrenCount + 1)
                }
            },
            onDecrement = {
                if (childrenCount > 0) {
                    GuestRoomManager.setChildrenCount(childrenCount - 1)
                }
            },
            canIncrement = (adultCount + childrenCount) < maxGuests,
            canDecrement = childrenCount > 0
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Rooms Section
        GuestSelectionItem(
            title = "Rooms",
            subtitle = "Private bedrooms",
            count = roomCount,
            onIncrement = {
                if (roomCount < maxRooms) {
                    GuestRoomManager.setRoomCount(roomCount + 1)
                }
            },
            onDecrement = {
                if (roomCount > 1) {
                    GuestRoomManager.setRoomCount(roomCount - 1)
                }
            },
            canIncrement = roomCount < maxRooms,
            canDecrement = roomCount > 1
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Selection Summary",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = GuestRoomManager.getSummary(),
                    fontSize = 16.sp,
                    color = Color(0xFF2196F3),
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "Maximum: $maxGuests guests • $maxRooms room${if (maxRooms > 1) "s" else ""}",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    GuestRoomManager.resetToDefaults()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFF2196F3)
                )
            ) {
                Text("RESET", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3)
                )
            ) {
                Text(
                    text = "CONFIRM",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun GuestSelectionItem(
    title: String,
    subtitle: String,
    count: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    canIncrement: Boolean,
    canDecrement: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Decrement button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (canDecrement) Color(0xFFE3F2FD) else Color(0xFFF5F5F5),
                            CircleShape
                        )
                        .border(
                            1.dp,
                            if (canDecrement) Color(0xFF2196F3) else Color(0xFFE0E0E0),
                            CircleShape
                        )
                        .clickable(enabled = canDecrement) { onDecrement() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrease",
                        tint = if (canDecrement) Color(0xFF2196F3) else Color(0xFFBDBDBD),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Count display
                Text(
                    text = count.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.widthIn(min = 24.dp)
                )

                // Increment button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (canIncrement) Color(0xFFE3F2FD) else Color(0xFFF5F5F5),
                            CircleShape
                        )
                        .border(
                            1.dp,
                            if (canIncrement) Color(0xFF2196F3) else Color(0xFFE0E0E0),
                            CircleShape
                        )
                        .clickable(enabled = canIncrement) { onIncrement() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase",
                        tint = if (canIncrement) Color(0xFF2196F3) else Color(0xFFBDBDBD),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}