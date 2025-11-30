package com.example.assignmenttest.Payment_Booking_Review

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavController
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.assignmenttest.Repository.BookingRepository
import com.example.assignmenttest.Repository.FirebaseHomestay
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.Repository.Receipt
import com.example.assignmenttest.TopBar
import kotlinx.coroutines.launch




@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun DateChangeConfirmationPage(
    navController: NavController,
    homestayId: String,
    newCheckIn: String,
    newCheckOut: String,
    newTotalPrice: Int,
    bookingReference: String
) {
    var homestayData by remember { mutableStateOf<FirebaseHomestay?>(null) }
    var originalReceipt by remember { mutableStateOf<Receipt?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val repository = remember { HomestayRepository() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        // Load homestay data and original receipt
        scope.launch {
            repository.getHomestayById(homestayId).collect { result ->
                result.fold(
                    onSuccess = { homestay -> homestayData = homestay },
                    onFailure = { }
                )
            }

            BookingRepository.getReceiptByReference(
                bookingReference = bookingReference,
                onResult = { receipt ->
                    originalReceipt = receipt
                    isLoading = false
                },
                onError = {
                    isLoading = false
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Confirm Date Change", navController = navController, showBack = true)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                // Show price comparison
                if (originalReceipt != null) {
                    val priceDifference = newTotalPrice - originalReceipt!!.totalAmount
                    val hasFreeChange = homestayData?.filters?.get("Free Date Change") == "true"
                    val changeFee = if (hasFreeChange) 0 else 50
                    val totalAdditional = maxOf(0, priceDifference) + changeFee

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Date Change Summary",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Original dates
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Original dates:", fontSize = 14.sp, color = Color.Gray)
                                Text("${originalReceipt!!.checkIn} to ${originalReceipt!!.checkOut}",
                                    fontSize = 14.sp, color = Color.Black)
                            }

                            // New dates
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("New dates:", fontSize = 14.sp, color = Color.Gray)
                                Text("$newCheckIn to $newCheckOut",
                                    fontSize = 14.sp, color = Color.Black)
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("New booking total:", fontSize = 14.sp, color = Color.Gray)
                                Text("RM$newTotalPrice", fontSize = 14.sp, color = Color.Black)
                            }

                            // Price breakdown
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Original booking:", fontSize = 14.sp, color = Color.Gray)
                                Text("-RM${originalReceipt!!.totalAmount}", fontSize = 14.sp, color = Color.Black)
                            }


                            if (priceDifference != 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Price difference:", fontSize = 14.sp, color = Color.Gray)
                                    Text(
                                        text = if (priceDifference > 0) "+RM$priceDifference" else "RM$priceDifference",
                                        fontSize = 14.sp,
                                        color = if (priceDifference > 0) Color.Red else Color.Green
                                    )
                                }
                            }

                            if (changeFee > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Date change fee:", fontSize = 14.sp, color = Color.Gray)
                                    Text("RM$changeFee", fontSize = 14.sp, color = Color.Red)
                                }
                            }

                            if (hasFreeChange) {
                                Text(
                                    text = "✓ Free Date Change available",
                                    fontSize = 12.sp,
                                    color = Color(0xFF4CAF50),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(16.dp))

                            if (totalAdditional > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Additional payment required:",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = "RM$totalAdditional",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Red
                                    )
                                }
                            } else if (totalAdditional < 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Credit to account:",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = "RM${-totalAdditional}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4CAF50)
                                    )
                                }
                            } else {
                                Text(
                                    text = "No additional payment required",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom button
            Button(
                onClick = {
                    val totalAdditional = if (originalReceipt != null && homestayData != null) {
                        val priceDifference = newTotalPrice - originalReceipt!!.totalAmount
                        val hasFreeChange = homestayData!!.filters["Free Date Change"] == "true"
                        val changeFee = if (hasFreeChange) 0 else 50
                        maxOf(0, priceDifference) + changeFee
                    } else 0

                    if (totalAdditional > 0) {
                        // Navigate to payment for additional amount
                        navController.navigate(
                            "additional_payment/$homestayId/$bookingReference/$totalAdditional/$newCheckIn/$newCheckOut/$newTotalPrice"
                        )

                    } else {
                        // Update booking dates directly
                        BookingRepository.updateBookingDates(
                            bookingReference = bookingReference,
                            newCheckIn = newCheckIn,
                            newCheckOut = newCheckOut,
                            newTotalAmount = newTotalPrice
                        ) { success, error ->
                            if (success) {
                                navController.navigate("booking_detail/$bookingReference") {
                                    popUpTo("booking_detail/$bookingReference") { inclusive = true }
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                shape = RoundedCornerShape(8.dp)
            ) {
                val totalAdditional = if (originalReceipt != null && homestayData != null) {
                    val priceDifference = newTotalPrice - originalReceipt!!.totalAmount
                    val hasFreeChange = homestayData!!.filters["Free Date Change"] == "true"
                    val changeFee = if (hasFreeChange) 0 else 50
                    maxOf(0, priceDifference) + changeFee
                } else 0

                Text(
                    text = if (totalAdditional > 0) "Proceed to Payment" else "Confirm Date Change",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}