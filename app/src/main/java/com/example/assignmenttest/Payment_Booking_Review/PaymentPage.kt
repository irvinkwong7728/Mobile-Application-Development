package com.example.assignmenttest.Payment_Booking_Review

import com.example.assignmenttest.MainPage.ErrorContent
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.assignmenttest.Repository.FirebaseHomestay
import com.example.assignmenttest.Repository.AuthRepository
import com.example.assignmenttest.HomestayScreen.DateSelectionManager
import com.example.assignmenttest.HomestayScreen.GuestRoomManager
import com.example.assignmenttest.HomestayViewModel
import com.example.assignmenttest.Repository.BookingRepository
import com.example.assignmenttest.TopBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import androidx.compose.runtime.collectAsState

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun PaymentPage(
    navController: NavController,
    homestayId: String,
    viewModel: HomestayViewModel,
    isAdditionalPayment: Boolean = false,
    bookingReference: String = "",
    additionalAmount: Int = 0,
    newCheckIn: String = "",
    newCheckOut: String = "",
    newTotalAmount: Int = 0
) {
    val uiState = viewModel.uiState.collectAsState().value
    var selectedPaymentMethod by remember { mutableStateOf("Credit Card") }
    var selectedCardOption by remember { mutableStateOf("new") }
    var cardNumber by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var cardholderName by remember { mutableStateOf("") }
    var saveCard by remember { mutableStateOf(false) }
    var tngPhoneNumber by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }

    val savedCards = AuthRepository.getSavedCards()

    LaunchedEffect(homestayId) {
        if (uiState.currentHomestay == null) {
            viewModel.loadHomestayById(homestayId)
        }

        // Initialize booking fields
        if (AuthRepository.currentUserData != null) {
            AuthRepository.initializeSavedCardsField { success, error ->
                if (success) {
                    Log.d("com/example/assignmenttest/Payment_Booking_Review", "savedCards field check completed")
                } else {
                    Log.e("com/example/assignmenttest/Payment_Booking_Review", "Failed to initialize savedCards: $error")
                }
            }

            BookingRepository.initializeBookingFields { success, error ->
                if (success) {
                    Log.d("com/example/assignmenttest/Payment_Booking_Review", "bookings field check completed")
                } else {
                    Log.e("com/example/assignmenttest/Payment_Booking_Review", "Failed to initialize bookings: $error")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(
            title = if (isAdditionalPayment) "Additional Payment" else "Payment",
            navController = navController,
            showBack = true
        )

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.error != null -> {
                ErrorContent(
                    error = uiState.error,
                    onRetry = { viewModel.loadHomestayById(homestayId) }
                )
            }

            uiState.currentHomestay != null -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {

                    if (isAdditionalPayment) {
                        // Additional Payment Summary
                        AdditionalPaymentSummarySection(
                            homestay = uiState.currentHomestay,
                            additionalAmount = additionalAmount,
                            newCheckIn = newCheckIn,
                            newCheckOut = newCheckOut
                        )
                    } else {
                        // Regular Booking Summary
                        BookingSummarySection(homestay = uiState.currentHomestay)

                        Spacer(modifier = Modifier.height(18.dp))

                        // Guest Information Section (only for regular payment)
                        GuestInformationSection()
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Payment Method Section
                    PaymentMethodSection(
                        selectedMethod = selectedPaymentMethod,
                        onMethodSelected = {
                            selectedPaymentMethod = it
                            if (it != "Credit Card") {
                                selectedCardOption = "new"
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Payment Details Section based on selected method
                    when (selectedPaymentMethod) {
                        "Credit Card" -> {
                            if (savedCards.isNotEmpty()) {
                                SavedCardsSection(
                                    savedCards = savedCards,
                                    selectedCardOption = selectedCardOption,
                                    onCardOptionSelected = {
                                        selectedCardOption = it
                                        if (it != "new") {
                                            val selectedCard = savedCards.find { card -> card.id == it }
                                            selectedCard?.let { card ->
                                                cardNumber = card.cardNumber
                                                cardholderName = card.cardholderName
                                                expiryDate = card.expiryDate
                                                cvv = ""
                                            }
                                        } else {
                                            cardNumber = ""
                                            cardholderName = ""
                                            expiryDate = ""
                                            cvv = ""
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                            }

                            if (selectedCardOption == "new" || savedCards.isEmpty()) {
                                PaymentDetailsSection(
                                    cardNumber = cardNumber,
                                    onCardNumberChange = { cardNumber = it },
                                    expiryDate = expiryDate,
                                    onExpiryDateChange = { expiryDate = it },
                                    cvv = cvv,
                                    onCvvChange = { cvv = it },
                                    cardholderName = cardholderName,
                                    onCardholderNameChange = { cardholderName = it },
                                    showSaveOption = selectedCardOption == "new",
                                    saveCard = saveCard,
                                    onSaveCardChange = { saveCard = it }
                                )
                            } else {
                                SavedCardCVVSection(
                                    selectedCard = savedCards.find { it.id == selectedCardOption },
                                    cvv = cvv,
                                    onCvvChange = { cvv = it }
                                )
                            }
                        }
                        "TNG eWallet" -> {
                            TNGPaymentDetailsSection(
                                phoneNumber = tngPhoneNumber,
                                onPhoneNumberChange = { tngPhoneNumber = it }
                            )
                        }

                    }


                    // Price Breakdown Section
                    if (isAdditionalPayment) {
                        AdditionalPaymentBreakdownSection(additionalAmount = additionalAmount)
                    } else {
                        PriceBreakdownSection(homestay = uiState.currentHomestay)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                }

                // Pay Now Button
                PayButton(
                    isProcessing = isProcessing,
                    onPayClick = { /* No longer needed */ },
                    navController = navController,
                    homestayId = homestayId,
                    selectedPaymentMethod = selectedPaymentMethod,
                    selectedCardOption = selectedCardOption,
                    saveCard = saveCard,
                    cardNumber = cardNumber,
                    cardholderName = cardholderName,
                    expiryDate = expiryDate,
                    cvv = cvv,
                    viewModel = viewModel,
                    isAdditionalPayment = isAdditionalPayment,
                    bookingReference = bookingReference,
                    additionalAmount = additionalAmount,
                    newCheckIn = newCheckIn,
                    newCheckOut = newCheckOut,
                    newTotalAmount = newTotalAmount
                )
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BookingSummarySection(homestay: FirebaseHomestay) {
    val checkInDate by DateSelectionManager.checkInDate
    val checkOutDate by DateSelectionManager.checkOutDate
    val nights = DateSelectionManager.getNights()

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
                text = "Booking Summary",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Homestay Name
            Text(
                text = homestay.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = homestay.location,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Divider(color = Color.Gray.copy(alpha = 0.3f))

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
                        text = if (checkInDate != null) {
                            checkInDate!!.toString()
                        } else "Not selected",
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
                        text = if (checkOutDate != null) {
                            checkOutDate!!.toString()
                        } else "Not selected",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }

                Column {
                    Text(
                        text = "Nights",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "$nights",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))


            Text(
                text = "Guests: ${GuestRoomManager.getSummary()}",
                fontSize = 14.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun GuestInformationSection() {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    // Auto-populate user data from AuthRepository
    LaunchedEffect(Unit) {
        AuthRepository.currentUserData.value?.let{ userData ->
            email = userData.email
            phone = if (userData.phone.isNotBlank() && userData.phone != "Not provided") {
                userData.phone
            } else ""

            // If name exists, try to split it into first and last name
            if (userData.name.isNotBlank()) {
                val nameParts = userData.name.split(" ", limit = 2)
                firstName = nameParts.getOrNull(0) ?: ""
                lastName = nameParts.getOrNull(1) ?: ""
            }
        }
    }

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
                text = "Guest Information",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("First Name") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("Last Name") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(8.dp),
                enabled = false,
                colors = OutlinedTextFieldDefaults.colors(
                    disabledBorderColor = Color.Gray.copy(alpha = 0.5f),
                    disabledTextColor = Color.Black.copy(alpha = 0.7f)
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}

@Composable
fun PaymentMethodSection(
    selectedMethod: String,
    onMethodSelected: (String) -> Unit
) {
    val paymentMethods = listOf(
        "Credit Card" to Icons.Default.CreditCard,
        "TNG eWallet" to Icons.Default.AccountBalanceWallet,
        "Bank Transfer" to Icons.Default.AccountBalance
    )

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
                text = "Payment Method",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            paymentMethods.forEach { (method, icon) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMethodSelected(method) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedMethod == method,
                        onClick = { onMethodSelected(method) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = Color(0xFF4CAF50)
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = method,
                        fontSize = 16.sp,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
fun SavedCardsSection(
    savedCards: List<AuthRepository.SavedCard>,
    selectedCardOption: String,
    onCardOptionSelected: (String) -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saved Cards",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Text(
                    text = "${savedCards.size} card${if (savedCards.size > 1) "s" else ""}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            savedCards.forEach { card ->
                SavedCardItem(
                    card = card,
                    isSelected = selectedCardOption == card.id,
                    onSelected = { onCardOptionSelected(card.id) },
                    onDelete = {
                        AuthRepository.deleteCard(card.id) { success, error ->
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCardOptionSelected("new") }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedCardOption == "new",
                    onClick = { onCardOptionSelected("new") },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = Color(0xFF4CAF50)
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Use a new card",
                    fontSize = 16.sp,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
fun SavedCardItem(
    card: AuthRepository.SavedCard,
    isSelected: Boolean,
    onSelected: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelected() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFF0F8F0) else Color(0xFFF5F5F5)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onSelected,
                colors = RadioButtonDefaults.colors(
                    selectedColor = Color(0xFF4CAF50)
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.getMaskedCardNumber(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )

                    if (card.isDefault) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Default",
                                fontSize = 10.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row {
                    Text(
                        text = card.cardType,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = " • ${card.cardholderName}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete card",
                    tint = Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SavedCardCVVSection(
    selectedCard: AuthRepository.SavedCard?,
    cvv: String,
    onCvvChange: (String) -> Unit
) {
    if (selectedCard == null) return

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
                text = "Security Verification",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedCard.getMaskedCardNumber(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                    Text(
                        text = "${selectedCard.cardType} • ${selectedCard.cardholderName}",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                OutlinedTextField(
                    value = cvv,
                    onValueChange = onCvvChange,
                    label = { Text("CVV") },
                    modifier = Modifier.width(100.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    placeholder = { Text("123") },
                    singleLine = true
                )
            }
        }
    }
}

@Composable
fun PaymentDetailsSection(
    cardNumber: String,
    onCardNumberChange: (String) -> Unit,
    expiryDate: String,
    onExpiryDateChange: (String) -> Unit,
    cvv: String,
    onCvvChange: (String) -> Unit,
    cardholderName: String,
    onCardholderNameChange: (String) -> Unit,
    showSaveOption: Boolean = true,
    saveCard: Boolean = false,
    onSaveCardChange: (Boolean) -> Unit = {}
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
                text = "Card Details",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = cardNumber,
                onValueChange = {
                    val cleaned = it.replace(" ", "").take(16)
                    val formatted = cleaned.chunked(4).joinToString(" ")
                    onCardNumberChange(formatted)
                },
                label = { Text("Card Number") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(8.dp),
                placeholder = { Text("1234 5678 9012 3456") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = cardholderName,
                onValueChange = onCardholderNameChange,
                label = { Text("Cardholder Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = expiryDate,
                    onValueChange = {
                        val cleaned = it.replace("/", "").take(4)
                        val formatted = if (cleaned.length >= 2) {
                            "${cleaned.take(2)}/${cleaned.drop(2)}"
                        } else cleaned
                        onExpiryDateChange(formatted)
                    },
                    label = { Text("MM/YY") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    placeholder = { Text("12/25") }
                )

                OutlinedTextField(
                    value = cvv,
                    onValueChange = { onCvvChange(it.take(4)) },
                    label = { Text("CVV") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    placeholder = { Text("123") }
                )
            }

            if (showSaveOption) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = saveCard,
                        onCheckedChange = onSaveCardChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color(0xFF4CAF50)
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Save this card for future payments",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun TNGPaymentDetailsSection(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit
) {
    var tngPhoneNumber by remember { mutableStateOf(phoneNumber) }

    LaunchedEffect(Unit) {
        AuthRepository.currentUserData.value?.let { userData ->
            if (userData.phone.isNotBlank() && userData.phone != "Not provided") {
                tngPhoneNumber = userData.phone
                onPhoneNumberChange(userData.phone)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Color(0xFF00A651),
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "TNG eWallet Details",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = tngPhoneNumber,
                onValueChange = {
                    tngPhoneNumber = it
                    onPhoneNumberChange(it)
                },
                label = { Text("Phone Number") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(8.dp),
                placeholder = { Text("01X-XXXXXXX") },
                leadingIcon = {
                    Text(
                        text = "+60",
                        modifier = Modifier.padding(start = 8.dp),
                        color = Color.Gray
                    )
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "Payment Process:",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "1. You will be redirected to TNG eWallet app\n2. Confirm payment in the app\n3. Return to complete booking",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun PriceBreakdownSection(homestay: FirebaseHomestay) {
    val nights = DateSelectionManager.getNights()
    val subtotal = homestay.pricePerNight * nights
    val serviceFee = (subtotal * 0.1).toInt()
    val taxes = (subtotal * 0.06).toInt()
    val total = subtotal + serviceFee + taxes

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
                text = "Price Breakdown",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            PriceItem(
                label = "RM${homestay.pricePerNight} x $nights nights",
                amount = "RM$subtotal"
            )

            PriceItem(
                label = "Service fee",
                amount = "RM$serviceFee"
            )

            PriceItem(
                label = "Taxes",
                amount = "RM$taxes"
            )

            Spacer(modifier = Modifier.height(8.dp))

            Divider(color = Color.Gray.copy(alpha = 0.3f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = "RM$total",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
fun PriceItem(label: String, amount: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color.Black
        )
        Text(
            text = amount,
            fontSize = 14.sp,
            color = Color.Black
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AdditionalPaymentSummarySection(
    homestay: FirebaseHomestay,
    additionalAmount: Int,
    newCheckIn: String,
    newCheckOut: String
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
                text = "Date Change Payment",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = homestay.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = homestay.location,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color.Gray.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "New Dates:",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "$newCheckIn to $newCheckOut",
                fontSize = 14.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F8FF)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "Additional Payment Required:",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "RM$additionalAmount",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2196F3)
                    )
                }
            }
        }
    }
}

@Composable
fun AdditionalPaymentBreakdownSection(additionalAmount: Int) {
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
                text = "Payment Breakdown",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Additional Amount",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
                Text(
                    text = "RM$additionalAmount",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Divider(color = Color.Gray.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total to Pay",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = "RM$additionalAmount",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun PayButton(
    isProcessing: Boolean,
    onPayClick: () -> Unit,
    navController: NavController,
    homestayId: String,
    selectedPaymentMethod: String,
    selectedCardOption: String,
    saveCard: Boolean,
    cardNumber: String,
    cardholderName: String,
    expiryDate: String,
    cvv: String,
    viewModel: HomestayViewModel,
    isAdditionalPayment: Boolean = false,
    bookingReference: String = "",
    additionalAmount: Int = 0,
    newCheckIn: String = "",
    newCheckOut: String = "",
    newTotalAmount: Int = 0
) {
    var isProcessingLocal by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Button(
        onClick = {
            isProcessingLocal = true

            coroutineScope.launch {
                try {
                    if (selectedPaymentMethod == "Credit Card" &&
                        selectedCardOption == "new" &&
                        saveCard &&
                        cardNumber.isNotBlank() &&
                        cardholderName.isNotBlank() &&
                        expiryDate.isNotBlank()) {


                    }

                    delay(2000)

                    if (isAdditionalPayment) {
                        // Handle additional payment for date change
                        val paymentResult = suspendCoroutine { continuation ->
                            BookingRepository.processDateChangePayment(
                                bookingReference = bookingReference,
                                additionalAmount = additionalAmount,
                                paymentMethod = selectedPaymentMethod,
                                newCheckIn = newCheckIn,
                                newCheckOut = newCheckOut,
                                newTotalAmount = newTotalAmount
                            ) { success, error ->
                                continuation.resume(Pair(success, error))
                            }
                        }

                        if (paymentResult.first) {

                            navController.navigate("booking_detail/$bookingReference") {
                                popUpTo("booking_detail/$bookingReference") { inclusive = true }
                            }
                        } else {
                            isProcessingLocal = false
                        }
                    } else {
                        val currentHomestay = viewModel.uiState.value.currentHomestay
                        val currentUser = AuthRepository.currentUserData.value

                        if (currentHomestay != null && currentUser != null) {
                            val checkInDate = DateSelectionManager.checkInDate.value
                            val checkOutDate = DateSelectionManager.checkOutDate.value
                            val nights = DateSelectionManager.getNights()
                            val subtotal = currentHomestay.pricePerNight * nights
                            val serviceFee = (subtotal * 0.1).toInt()
                            val taxes = (subtotal * 0.06).toInt()
                            val total = subtotal + serviceFee + taxes

                            if (checkInDate != null && checkOutDate != null) {
                                val bookingResult = suspendCoroutine { continuation ->
                                    BookingRepository.createBooking(
                                        homestayId = homestayId,
                                        userEmail = currentUser.email,
                                        checkInDate = checkInDate.toString(),
                                        checkOutDate = checkOutDate.toString(),
                                        paymentMethod = selectedPaymentMethod,
                                        totalAmount = total
                                    ) { success, result ->
                                        continuation.resume(Pair(success, result))
                                    }
                                }

                                if (bookingResult.first && bookingResult.second != null) {
                                    navController.navigate("payment_success/${bookingResult.second}") {
                                        popUpTo("payments/$homestayId") { inclusive = true }
                                    }
                                } else {
                                    isProcessingLocal = false
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    isProcessingLocal = false
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isAdditionalPayment) Color(0xFF4CAF50) else Color(0xFFFFB347)
        ),
        shape = RoundedCornerShape(8.dp),
        enabled = !isProcessingLocal
    ) {
        if (isProcessingLocal) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White
            )
        } else {
            val amount = if (isAdditionalPayment) additionalAmount else {
                val currentHomestay = viewModel.uiState.collectAsState().value.currentHomestay
                if (currentHomestay != null) {
                    val nights = DateSelectionManager.getNights()
                    val subtotal = currentHomestay.pricePerNight * nights
                    val serviceFee = (subtotal * 0.1).toInt()
                    val taxes = (subtotal * 0.06).toInt()
                    subtotal + serviceFee + taxes
                } else 0
            }

            Text(
                text = if (isAdditionalPayment) "PAY RM$additionalAmount" else "PAY NOW",
                color = if (isAdditionalPayment) Color.White else Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}