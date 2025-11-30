package com.example.assignmenttest.HomestayScreen

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.assignmenttest.TopBar
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit


@RequiresApi(Build.VERSION_CODES.O)
object DateSelectionManager {
    private var _checkInDate = mutableStateOf<LocalDate?>(LocalDate.now())
    private var _checkOutDate = mutableStateOf<LocalDate?>(LocalDate.now().plusDays(1))



    val checkInDate: State<LocalDate?> = _checkInDate
    val checkOutDate: State<LocalDate?> = _checkOutDate

    fun setSelectedDates(checkIn: LocalDate, checkOut: LocalDate) {
        _checkInDate.value = checkIn
        _checkOutDate.value = checkOut
    }


    @RequiresApi(Build.VERSION_CODES.O)
    fun getFormattedDateRange(): String {
        return if (checkInDate.value != null && checkOutDate.value != null) {
            val formatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
            "${checkInDate.value!!.format(formatter)} - ${checkOutDate.value!!.format(formatter)}"
        } else {
            "Select dates"
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun getNights(): Int {
        return if (checkInDate.value != null && checkOutDate.value != null) {
            ChronoUnit.DAYS.between(checkInDate.value, checkOutDate.value).toInt()
        } else {
            1
        }
    }
}

// Special Price data class
data class SpecialPrice(
    val date: LocalDate,
    val price: Int
)

// Date Selection Page
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun DateSelectionPage(
    navController: NavController,
    homestayId: String,
    initialTab: String = "Date",
    bookingReference: String? = null
) {
    var selectedTab by remember { mutableStateOf(initialTab) }
    var selectedCheckIn by remember { mutableStateOf(DateSelectionManager.checkInDate.value) }
    var selectedCheckOut by remember { mutableStateOf(DateSelectionManager.checkOutDate.value) }
    var pricePerNight by remember { mutableIntStateOf(0) }
    var specialPrices by remember { mutableStateOf<List<SpecialPrice>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var bookedDates by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }



    // Function to get price for a specific date
    val getPriceForDate = { date: LocalDate ->
        specialPrices.find { it.date == date }?.price ?: pricePerNight
    }

    // Function to check if a date has special pricing
    val hasSpecialPrice = { date: LocalDate ->
        specialPrices.any { it.date == date }
    }

    // Fetch homestay data from Firebase
    LaunchedEffect(homestayId) {
        try {
            val db = FirebaseFirestore.getInstance()
            val document = db.collection("homestays").document(homestayId).get().await()

            // Get price information
            pricePerNight = document.getLong("pricePerNight")?.toInt() ?: 180

            val specialPricesList = mutableListOf<SpecialPrice>()
            val specialPricesData = document.get("specialPrices") as? List<Map<String, String>>

            specialPricesData?.forEach { priceMap ->
                try {
                    val dateString = priceMap["date"]
                    val priceString = priceMap["price"]

                    Log.d("DateSelection", "Processing: date=$dateString, price=$priceString")

                    if (dateString != null && priceString != null) {
                        val formatter = DateTimeFormatter.ofPattern("d/M/yyyy")
                        val date = LocalDate.parse(dateString, formatter)
                        val price = priceString.toIntOrNull() ?: pricePerNight

                        specialPricesList.add(SpecialPrice(date, price))
                        Log.d("DateSelection", "Added special price: $date -> $price")
                    }
                } catch (e: Exception) {
                    Log.e("DateSelection", "Error parsing special price: ${e.message}")
                }
            }

            specialPrices = specialPricesList

            // Get booked references
            val bookedReferences = document.get("bookedDates") as? List<String> ?: emptyList()

            // Filter out canceled bookings and get actual booked dates
            val bookedDateSet = mutableSetOf<LocalDate>()
            val receiptTasks = bookedReferences.map { bookingRef ->
                db.collection("receipts").document(bookingRef).get()
            }

            receiptTasks.forEach { task ->
                try {
                    val receiptDoc = task.await()
                    val userStatus = receiptDoc.getString("userStatus") ?: "confirmed"

                    // Only block dates if booking is confirmed (not canceled)
                    if (userStatus == "confirmed") {
                        val checkInStr = receiptDoc.getString("checkIn")
                        val checkOutStr = receiptDoc.getString("checkOut")

                        if (checkInStr != null && checkOutStr != null) {
                            val checkIn = LocalDate.parse(checkInStr)
                            val checkOut = LocalDate.parse(checkOutStr)

                            // Add all dates from check-in to check-out (excluding check-out)
                            var currentDate = checkIn
                            while (currentDate.isBefore(checkOut)) {
                                bookedDateSet.add(currentDate)
                                currentDate = currentDate.plusDays(1)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("DateSelectionPage", "Error parsing receipt: ${e.message}")
                }
            }

            bookedDates = bookedDateSet

        } catch (e: Exception) {
            Log.e("DateSelectionPage", "Error loading homestay data: ${e.message}")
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
    ) {
        TopBar(
            title = if (selectedTab == "Date") "Select Dates" else "Guests & Rooms",
            navController = navController,
            showBack = true
        )

        // Tab selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(Color.White, RoundedCornerShape(25.dp))
                .padding(4.dp)
        ) {
            ModernTab(
                text = "Date",
                isSelected = selectedTab == "Date",
                onClick = { selectedTab = "Date" },
                modifier = Modifier.weight(1f)
            )
            ModernTab(
                text = "Guests & Rooms",
                isSelected = selectedTab == "Guests & Rooms",
                onClick = { selectedTab = "Guests & Rooms" },
                modifier = Modifier.weight(1f)
            )
        }

        when (selectedTab) {
            "Date" -> {
                // Calendar
                ModernCalendarView(
                    currentMonth = currentMonth,
                    onMonthChanged = { currentMonth = it },
                    selectedCheckIn = selectedCheckIn,
                    selectedCheckOut = selectedCheckOut,
                    getPriceForDate = getPriceForDate,
                    hasSpecialPrice = hasSpecialPrice,
                    bookedDates = bookedDates,
                    onDateSelected = { date ->
                        when {
                            selectedCheckIn == null -> selectedCheckIn = date
                            selectedCheckOut == null && date.isAfter(selectedCheckIn) -> selectedCheckOut = date
                            else -> {
                                selectedCheckIn = date
                                selectedCheckOut = null
                            }
                        }
                    }
                )
            }
            "Guests & Rooms" -> GuestsRoomsSelectionPage(navController, homestayId)
        }

        Spacer(modifier = Modifier.weight(1f))

        // Bottom section with confirm button
        if (selectedTab == "Date") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                if (selectedCheckIn != null && selectedCheckOut != null) {
                    // Calculate total price with special pricing
                    val nights = ChronoUnit.DAYS.between(selectedCheckIn, selectedCheckOut).toInt()
                    var totalPrice = 0
                    var currentDate = selectedCheckIn!!

                    // Calculate total by adding each night's price
                    for (i in 0 until nights) {
                        val nightDate = currentDate.plusDays(i.toLong())
                        totalPrice += getPriceForDate(nightDate)
                    }

                    Text(
                        text = "Total: RM$totalPrice",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "$nights nights",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )

                    // Show breakdown if there are special prices
                    val hasSpecialPrices = (0 until nights).any { i ->
                        val nightDate = currentDate.plusDays(i.toLong())
                        specialPrices.any { it.date == nightDate }
                    }

                    if (hasSpecialPrices) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Includes special pricing",
                            fontSize = 12.sp,
                            color = Color(0xFF2196F3),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            selectedCheckIn?.let { checkIn ->
                                selectedCheckOut?.let { checkOut ->
                                    if (bookingReference != null) {
                                        // This is a date change from booking detail
                                        val nights = ChronoUnit.DAYS.between(checkIn, checkOut).toInt()
                                        var newTotalPrice = 0
                                        var currentDate = checkIn

                                        // Calculate new total price
                                        for (i in 0 until nights) {
                                            val nightDate = currentDate.plusDays(i.toLong())
                                            newTotalPrice += getPriceForDate(nightDate)
                                        }

                                        // Navigate to date change confirmation page
                                        navController.navigate("date_change_confirmation/$homestayId/$checkIn/$checkOut/$newTotalPrice/$bookingReference")
                                    } else {
                                        // Normal date selection
                                        DateSelectionManager.setSelectedDates(checkIn, checkOut)
                                        navController.popBackStack()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                    ) {
                        Text(
                            text = if (bookingReference != null) "CHANGE DATES" else "CONFIRM DATES",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ModernCalendarView(
    currentMonth: YearMonth,
    onMonthChanged: (YearMonth) -> Unit,
    selectedCheckIn: LocalDate?,
    selectedCheckOut: LocalDate?,
    getPriceForDate: (LocalDate) -> Int,
    hasSpecialPrice: (LocalDate) -> Boolean,
    bookedDates: Set<LocalDate>,
    onDateSelected: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onMonthChanged(currentMonth.minusMonths(1)) }) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous month")
            }

            Text(
                text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            IconButton(onClick = { onMonthChanged(currentMonth.plusMonths(1)) }) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next month")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val daysOfWeek = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        Row(modifier = Modifier.fillMaxWidth()) {
            daysOfWeek.forEach { day ->
                Text(
                    text = day,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val firstDayOfMonth = currentMonth.atDay(1)
        val lastDayOfMonth = currentMonth.atEndOfMonth()
        val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value % 7
        val today = LocalDate.now()

        val days = mutableListOf<LocalDate?>()

        repeat(firstDayOfWeek) { days.add(null) }
        for (day in 1..lastDayOfMonth.dayOfMonth) {
            days.add(currentMonth.atDay(day))
        }

        while (days.size % 7 != 0) {
            days.add(null)
        }

        val weeks = days.chunked(7)
        weeks.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                week.forEach { date ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            ModernCalendarDayCell(
                                date = date,
                                isSelected = date == selectedCheckIn || date == selectedCheckOut,
                                isInRange = selectedCheckIn != null && selectedCheckOut != null &&
                                        date.isAfter(selectedCheckIn) && date.isBefore(selectedCheckOut),
                                isPast = date.isBefore(today),
                                isBooked = bookedDates.contains(date),
                                price = getPriceForDate(date),
                                isSpecialPrice = hasSpecialPrice(date),
                                onClick = { if (!date.isBefore(today)) onDateSelected(date) },
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ModernCalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    isInRange: Boolean,
    isPast: Boolean,
    price: Int,
    isSpecialPrice: Boolean,
    isBooked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when {
        isBooked -> Color(0xFFF5F5F5)
        isSelected -> Color(0xFF2196F3)
        isInRange -> Color(0xFFE3F2FD)
        isPast -> Color(0xFFF5F5F5)
        isSpecialPrice -> Color(0xFFFFEBEE)
        else -> Color.Transparent
    }

    val textColor = when {
        isBooked -> Color.Gray
        isSelected -> Color.White
        isPast -> Color.Gray
        else -> Color.Black
    }

    val priceTextColor = when {
        isSelected -> Color.White
        isPast -> Color.Gray
        isSpecialPrice -> Color(0xFFF81461)
        else -> Color(0xFF666666)
    }

    Box(
        modifier = modifier
            .padding(2.dp)
            .background(backgroundColor, RoundedCornerShape(8.dp))
            .clickable(enabled = !isPast && !isBooked) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )
            if (!isPast && !isBooked) {
                Text(
                    text = price.toString(),
                    fontSize = if (isSpecialPrice) 11.sp else 10.sp, // Slightly bigger for special prices
                    color = priceTextColor,
                    fontWeight = if (isSpecialPrice) FontWeight.Bold else FontWeight.Medium // Bold for special prices
                )
            }
        }
    }
}

@Composable
fun ModernTab(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable { onClick() }
            .background(
                if (isSelected) Color(0xFFE8F4F8) else Color.Transparent,
                RoundedCornerShape(20.dp)
            )
            .padding(vertical = 12.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color(0xFF2196F3) else Color.Gray,
            textAlign = TextAlign.Center
        )
    }
}