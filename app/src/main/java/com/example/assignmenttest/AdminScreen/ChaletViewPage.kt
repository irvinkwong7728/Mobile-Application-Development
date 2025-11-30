package com.example.assignmenttest.AdminScreen

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.assignmenttest.Data.ChaletData
import com.example.assignmenttest.Data.ChaletDataManager
import com.example.assignmenttest.Data.ChaletStatus
import com.example.assignmenttest.R
import com.example.assignmenttest.Repository.HomestayRepository
import kotlinx.coroutines.launch
import kotlin.collections.component1
import kotlin.collections.component2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaletDetailPage(
    navController: NavController,
    chaletId: String
) {
    var chalet by remember { mutableStateOf<ChaletData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isEditing by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val repository = remember { HomestayRepository() }


    LaunchedEffect(chaletId) {

        isLoading = true
        errorMessage = null

        try {
            val result = repository.getChaletById(chaletId)

            result.fold(
                onSuccess = { chaletData ->

                    chalet = chaletData
                    isLoading = false
                },
                onFailure = { exception ->
                    errorMessage = when {
                        exception.message?.contains("not found", ignoreCase = true) == true -> {
                            "Chalet not found. It may have been removed."
                        }
                        exception.message?.contains("not authorized", ignoreCase = true) == true -> {
                            "You don't have permission to view this chalet."
                        }
                        exception.message?.contains("network", ignoreCase = true) == true -> {
                            "Network error. Please check your connection."
                        }
                        else -> "Failed to load chalet: ${exception.message}"
                    }
                    isLoading = false
                }
            )

        } catch (e: Exception) {
            errorMessage = "Unexpected error: ${e.message}"
            isLoading = false
        }
    }

    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Loading chalet...", fontSize = 16.sp, color = Color.Gray)
                }
            }
        }

        chalet == null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = errorMessage ?: "Chalet not found",
                        fontSize = 18.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { navController.popBackStack() }) {
                        Text("Go Back")
                    }
                }
            }
        }
        else -> {
            if (isEditing) {
                var editBackPressHandler: (() -> Unit)? by remember { mutableStateOf(null) }
                // Show edit mode with separate scaffold
                Scaffold(
                    modifier = Modifier
                        .background(Color(0xFFFFE0A0))
                        .statusBarsPadding(),
                    containerColor = Color(0xFFFFF0D0),
                    topBar = {
                        TopAppBar(
                            title = { Text("Edit Chalet") },
                            navigationIcon = {
                                IconButton(onClick = {
                                    editBackPressHandler?.invoke() }) {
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
                    Spacer(modifier = Modifier.height(4.dp))
                    ChaletEditContent(
                        chalet = chalet!!,
                        paddingValues = paddingValues,
                        navController = navController,
                        onSave = { updatedChalet ->
                            // Update both local and Firebase
                            ChaletDataManager.updateChalet(updatedChalet)
                            chalet = updatedChalet
                            isEditing = false
                        },
                        onCancel = { isEditing = false },
                        onRegisterBackHandler = { backHandler ->
                            editBackPressHandler = backHandler
                        }
                    )
                }
            } else {
                // Show view mode
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFFF0D0))
                ) {
                    // Main content with top bar
                    Scaffold(
                        modifier = Modifier
                            .background(Color(0xFFFFE0A0))
                            .statusBarsPadding(),
                        containerColor = Color(0xFFFFF0D0),
                        topBar = {
                            TopAppBar(
                                title = { Text("Chalet Details") },
                                navigationIcon = {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_back),
                                            contentDescription = "Back",
                                            tint = Color.Black
                                        )
                                    }
                                },
                                actions = {
                                    // Only Delete button in top bar
                                    TextButton(onClick = { showDeleteDialog = true }) {
                                        Text("Delete", color = Color.Red, fontWeight = FontWeight.Medium)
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
                        ChaletViewContent(
                            chalet = chalet!!,
                            paddingValues = PaddingValues(
                                top =0.dp,
                                bottom = paddingValues.calculateBottomPadding() + 55.dp // 给底部Edit按钮留空间
                            )
                        )
                    }

                    // Bottom Edit button
                    Card(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        shape = RectangleShape,
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0D0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp)
                        ) {
                            Button(
                                onClick = {
                                    navController.navigate("chalet_edit/$chaletId")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFE0A0),
                                    contentColor = Color.Black
                                ),
                                elevation = null
                            ) {
                                Text(
                                    "Edit Chalet",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (showDeleteDialog) {
                var isDeleting by remember { mutableStateOf(false) }
                var deleteError by remember { mutableStateOf<String?>(null) }
                val coroutineScope = rememberCoroutineScope()

                AlertDialog(
                    onDismissRequest = {
                        if (!isDeleting) {
                            showDeleteDialog = false
                            deleteError = null
                        }
                    },
                    title = { Text("Delete Chalet") },
                    text = {
                        Column {
                            Text("Are you sure you want to delete this chalet? This action cannot be undone.")
                            deleteError?.let { error ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = error,
                                    color = Color.Red,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                isDeleting = true
                                deleteError = null

                                coroutineScope.launch {
                                    try {
                                        Log.d("ChaletDelete", "Starting delete process for chalet: $chaletId")

                                        // Delete from Firebase first
                                        repository.deleteChalet(chaletId).fold(
                                            onSuccess = {
                                                Log.d("ChaletDelete", "✅ Firebase deletion successful")

                                                // Then delete from local data
                                                ChaletDataManager.deleteChalet(chaletId)
                                                Log.d("ChaletDelete", "✅ Local deletion successful")

                                                // Close dialog and navigate back
                                                showDeleteDialog = false
                                                navController.popBackStack()
                                            },
                                            onFailure = { exception ->
                                                Log.e("ChaletDelete", "❌ Firebase deletion failed", exception)
                                                deleteError = when {
                                                    exception.message?.contains("network", ignoreCase = true) == true -> {
                                                        "Network error. Please check your connection and try again."
                                                    }
                                                    exception.message?.contains("permission", ignoreCase = true) == true -> {
                                                        "Permission denied. Please check your login status."
                                                    }
                                                    exception.message?.contains("not found", ignoreCase = true) == true -> {
                                                        "Chalet not found. It may have been already deleted."
                                                    }
                                                    else -> "Delete failed: ${exception.message}"
                                                }
                                                isDeleting = false
                                            }
                                        )
                                    } catch (e: Exception) {
                                        Log.e("ChaletDelete", "💥 Unexpected error during deletion", e)
                                        deleteError = "Unexpected error: ${e.message}"
                                        isDeleting = false
                                    }
                                }
                            },
                            enabled = !isDeleting,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            if (isDeleting) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White
                                    )
                                    Text("Deleting...", color = Color.White)
                                }
                            } else {
                                Text("Delete", color = Color.White)
                            }
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            onClick = {
                                showDeleteDialog = false
                                deleteError = null
                            },
                            enabled = !isDeleting
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}
@Composable
fun ChaletViewContent(
    chalet: ChaletData,
    paddingValues: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .padding(paddingValues)
            .fillMaxSize()
            .background(Color(0xFFFFF0D0))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 48.dp, bottom = 16.dp)

    ) {
        item {
            // Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when (chalet.status) {
                        ChaletStatus.APPROVED -> Color(0xFFE8F5E8)
                        ChaletStatus.PENDING -> Color(0xFFFFF3E0)
                        ChaletStatus.REJECTED -> Color(0xFFFFEBEE)
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (chalet.status) {
                                ChaletStatus.APPROVED -> Icons.Default.CheckCircle
                                ChaletStatus.PENDING -> Icons.Default.Schedule
                                ChaletStatus.REJECTED -> Icons.Default.Cancel
                            },
                            contentDescription = null,
                            tint = when (chalet.status) {
                                ChaletStatus.APPROVED -> Color(0xFF4CAF50)
                                ChaletStatus.PENDING -> Color(0xFFFF9800)
                                ChaletStatus.REJECTED -> Color(0xFFF44336)
                            }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Status: ${
                                    chalet.status.name.lowercase().replaceFirstChar { it.uppercase() }
                                }",
                                fontWeight = FontWeight.Bold,
                                color = when (chalet.status) {
                                    ChaletStatus.APPROVED -> Color(0xFF4CAF50)
                                    ChaletStatus.PENDING -> Color(0xFFFF9800)
                                    ChaletStatus.REJECTED -> Color(0xFFF44336)
                                }
                            )
                            Text(
                                text = when (chalet.status) {
                                    ChaletStatus.APPROVED -> "Your chalet is live and bookable"
                                    ChaletStatus.PENDING -> "Awaiting admin approval"
                                    ChaletStatus.REJECTED -> "Please review and resubmit"
                                },
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    // Rejection reason section - fixed structure
                    if (chalet.status == ChaletStatus.REJECTED && !chalet.rejectionReason.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E3)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Rejection Reason",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF44336),
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = chalet.rejectionReason,
                                    fontSize = 13.sp,
                                    color = Color(0xFF5D4037),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            val allImageUrls = mutableListOf<String>()

            when {
                !chalet.imageUri.isNullOrBlank() -> allImageUrls.add(chalet.imageUri)
                chalet.images is String && chalet.images.isNotBlank() -> allImageUrls.add(chalet.images)
                chalet.images is List<*> -> {
                    (chalet.images as List<*>).filterIsInstance<String>()
                        .filter { it.isNotBlank() }
                        .forEach { allImageUrls.add(it) }
                }
            }

            if (chalet.imageUris.isNotEmpty()) {
                chalet.imageUris.filter { it.isNotBlank() }.forEach { imageUrl ->
                    if (!allImageUrls.contains(imageUrl)) {
                        allImageUrls.add(imageUrl)
                    }
                }
            }

            // Remove duplicates
            val uniqueImageUrls = allImageUrls.distinct()

            Log.d("ChaletView", "Total images found: ${uniqueImageUrls.size}")
            uniqueImageUrls.forEachIndexed { index, url ->
                Log.d("ChaletView", "Image $index: $url")
            }

            ImageCarousel(
                imageUrls = uniqueImageUrls,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }

        item {
            // Basic Information
            DetailCard(title = "Basic Information") {
                DetailRow("Name", chalet.name.ifBlank { "No name provided" })
                DetailRow("Address", chalet.address.ifBlank { "No address provided" })
                DetailRow("Max Guests", chalet.maxGuests.ifBlank { "Not specified" })
                DetailRow("Price per Night", if (chalet.pricePerNight.isNotBlank()) "RM ${chalet.pricePerNight}" else "Price not set")
                DetailRow("Rooms", chalet.rooms.ifBlank { "Not specified" })
                DetailRow("Bathrooms", chalet.bathrooms.ifBlank { "Not specified" })
            }
        }

        item {
            // Description
            DetailCard(title = "Description") {
                Text(
                    text = chalet.description.ifBlank { "No description provided" },
                    color = if (chalet.description.isBlank()) Color.Gray else Color.Black,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        if (chalet.beds.isNotEmpty()) {
            item {
                // Beds Information
                DetailCard(title = "Beds") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chalet.beds.forEach { bed ->
                            if (bed.type.isNotBlank() && bed.qty.isNotBlank()) {
                                DetailRow("${bed.type} Bed", "${bed.qty} unit(s)")
                            }
                        }
                        if (chalet.beds.all { it.type.isBlank() || it.qty.isBlank() }) {
                            Text(
                                text = "Bed information not provided",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            // Check-in/Check-out Times
            DetailCard(title = "Check-in & Check-out") {
                DetailRow(
                    "Check-in Time",
                    chalet.checkInTime.ifBlank { "Not specified" }
                )
                DetailRow(
                    "Check-out Time",
                    chalet.checkOutTime.ifBlank { "Not specified" }
                )
            }
        }

        if (chalet.specialPrices.isNotEmpty()) {
            item {
                // Special Pricing
                DetailCard(title = "Special Pricing") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chalet.specialPrices.forEach { (date, price) ->
                            if (date.isNotBlank() && price.isNotBlank()) {
                                DetailRow(date, "RM $price")
                            }
                        }
                    }
                }
            }
        }

        // FIXED: Show amenities if available
        if (chalet.amenities.isNotEmpty()) {
            item {
                DetailCard(title = "Amenities") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(chalet.amenities) { amenity ->
                            FilterChip(text = amenity)
                        }
                    }
                }
            }
        }

        // FIXED: Environment & Surroundings filters - handle string "true" from Firebase
        val environmentFilters = chalet.filters.filter { (key, value) ->
            // Handle both boolean and string "true" values
            val isSelected = when (value) {
                is Boolean -> value
                is String -> value == "true"
                else -> false
            }
            isSelected && listOf(
                "Beachfront", "Forest / Nature Retreat", "Mountain View",
                "Lakefront", "Countryside", "Island Getaway"
            ).contains(key)
        }

        if (environmentFilters.isNotEmpty()) {
            item {
                DetailCard(title = "Environment & Surroundings") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(environmentFilters.keys.toList()) { filter ->
                            FilterChip(text = filter)
                        }
                    }
                }
            }
        }

        // FIXED: Stay Type & Experience filters - handle string "true" from Firebase
        val stayTypeFilters = chalet.filters.filter { (key, value) ->
            val isSelected = when (value) {
                is Boolean -> value
                is String -> value == "true"
                else -> false
            }
            isSelected && listOf(
                "Family Friendly", "Romantic Staycation", "Solo Retreat",
                "Group Getaway", "Luxury Escape", "Budget Friendly"
            ).contains(key)
        }

        if (stayTypeFilters.isNotEmpty()) {
            item {
                DetailCard(title = "Stay Type & Experience") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(stayTypeFilters.keys.toList()) { filter ->
                            FilterChip(text = filter)
                        }
                    }
                }
            }
        }

        // FIXED: Booking Flexibility filters - handle string "true" from Firebase
        val bookingFilters = chalet.filters.filter { (key, value) ->
            val isSelected = when (value) {
                is Boolean -> value
                is String -> value == "true"
                else -> false
            }
            isSelected && listOf(
                "Last-Minute Changes", "No-Refund Policy",
                "Free Date Change", "Free Cancellation"
            ).contains(key)
        }

        if (bookingFilters.isNotEmpty()) {
            item {
                DetailCard(title = "Booking Flexibility") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bookingFilters.keys.toList()) { filter ->
                            FilterChip(text = filter)
                        }
                    }
                }
            }
        }

        // FIXED: Other amenity filters - handle string "true" from Firebase
        val otherAmenityFilters = chalet.filters.filter { (key, value) ->
            val isSelected = when (value) {
                is Boolean -> value
                is String -> value == "true"
                else -> false
            }
            isSelected && !listOf(
                // Exclude categories already shown above
                "Beachfront", "Forest / Nature Retreat", "Mountain View",
                "Lakefront", "Countryside", "Island Getaway",
                "Family Friendly", "Romantic Staycation", "Solo Retreat",
                "Group Getaway", "Luxury Escape", "Budget Friendly",
                "Last-Minute Changes", "No-Refund Policy",
                "Free Date Change", "Free Cancellation",
                // Exclude nearby location categories
                "Hiking Trails", "Shopping & Markets", "Water Sports",
                "Historical Landmarks", "Nightlife", "Local Food Spots",
                "Gas Station", "Public Transport"
            ).contains(key)
        }

        if (otherAmenityFilters.isNotEmpty()) {
            item {
                DetailCard(title = "Amenities") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(otherAmenityFilters.keys.toList()) { filter ->
                            FilterChip(text = filter)
                        }
                    }
                }
            }
        }

        // Nearby Locations - show detailed nearby location information
        if (chalet.nearbyLocations.isNotEmpty()) {
            item {
                DetailCard(title = "Nearby Locations") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        chalet.nearbyLocations.forEach { (category, locations) ->
                            if (locations.isNotEmpty()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = category,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp,
                                        color = Color(0xFF6B4423)
                                    )

                                    locations.forEach { location ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = Color(0xFFFFF8F0)
                                            ),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp)
                                            ) {
                                                Text(
                                                    text = location.name.ifBlank { "Location not specified" },
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 14.sp,
                                                    color = if (location.name.isBlank()) Color.Gray else Color.Black
                                                )

                                                if (location.carTime.isNotBlank() || location.walkTime.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                                    ) {
                                                        if (location.carTime.isNotBlank()) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text("🚗", fontSize = 12.sp)
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = location.carTime,
                                                                    fontSize = 12.sp,
                                                                    color = Color.Gray
                                                                )
                                                            }
                                                        }

                                                        if (location.walkTime.isNotBlank()) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text("🚶", fontSize = 12.sp)
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = location.walkTime,
                                                                    fontSize = 12.sp,
                                                                    color = Color.Gray
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Legacy nearby times support (if still using the old format)
        if (chalet.nearbyTimes.isNotEmpty()) {
            item {
                DetailCard(title = "Nearby Places") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chalet.nearbyTimes.forEach { (place, time) ->
                            if (place.isNotBlank() && time.isNotBlank()) {
                                DetailRow(place, "$time minutes")
                            }
                        }
                    }
                }
            }
        }
    }
}