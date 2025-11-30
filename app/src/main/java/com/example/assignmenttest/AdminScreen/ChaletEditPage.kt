package com.example.assignmenttest.AdminScreen

import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.assignmenttest.Data.BedItem
import com.example.assignmenttest.Data.ChaletData
import com.example.assignmenttest.Data.ChaletDataManager
import com.example.assignmenttest.Data.ChaletDraft
import com.example.assignmenttest.Data.ChaletStatus
import com.example.assignmenttest.Data.NewTabDataManager
import com.example.assignmenttest.Data.SaveChaletValidation
import com.example.assignmenttest.Data.UpdateStatus
import com.example.assignmenttest.Data.ValidationState
import com.example.assignmenttest.R
import com.example.assignmenttest.Repository.HomestayRepository
import kotlinx.coroutines.launch
import kotlin.collections.component1
import kotlin.collections.component2


@Composable
fun ChaletEditContent(
    chalet: ChaletData,
    paddingValues: PaddingValues,
    navController: NavController,
    onSave: (ChaletData) -> Unit,
    onCancel: () -> Unit,
    onBackPress: (() -> Unit)? = null,
    onRegisterBackHandler: (((() -> Unit) -> Unit))? = null
) {
    // State variables - declare these FIRST
    var chaletName by remember { mutableStateOf(chalet.name) }
    var address by remember { mutableStateOf(chalet.address) }
    var maxGuests by remember { mutableStateOf(chalet.maxGuests) }
    var pricePerNight by remember { mutableStateOf(chalet.pricePerNight) }
    var rooms by remember { mutableStateOf(chalet.rooms) }
    var bathrooms by remember { mutableStateOf(chalet.bathrooms) }
    var description by remember { mutableStateOf(chalet.description) }

    // Parse existing check-in/out times
    val checkInParts = chalet.checkInTime.split(" ")
    var checkInHour by remember { mutableStateOf(checkInParts.getOrNull(0) ?: "2:00") }
    var checkInPeriod by remember { mutableStateOf(checkInParts.getOrNull(1) ?: "PM") }

    val checkOutParts = chalet.checkOutTime.split(" ")
    var checkOutHour by remember { mutableStateOf(checkOutParts.getOrNull(0) ?: "12:00") }
    var checkOutPeriod by remember { mutableStateOf(checkOutParts.getOrNull(1) ?: "PM") }

    val beds = remember {
        mutableStateListOf<BedItem>().apply {
            addAll(chalet.beds)
        }
    }

    val specialPrices = remember {
        mutableStateListOf<Pair<String, String>>().apply {
            addAll(chalet.specialPrices)
        }
    }

    // Image handling - same logic as AddChalet
    var selectedImageUris by remember { mutableStateOf(chalet.imageUris.toList()) }

    // Other state variables
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showSaveSuccess by remember { mutableStateOf(false) }
    var showUnsavedChangesDialog by remember { mutableStateOf(false) }

    val repository = remember { HomestayRepository() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val multipleImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        val currentImages = selectedImageUris.toMutableList()
        val newImageUris = uris.map { it.toString() }

        val maxImages = 5
        val availableSlots = maxImages - currentImages.size
        val imagesToAdd = newImageUris.take(availableSlots)

        currentImages.addAll(imagesToAdd)
        selectedImageUris = currentImages

        // Update the data manager
        NewTabDataManager.updateImages(currentImages)
    }

    fun addImage(){
        multipleImagePickerLauncher.launch("image/*")
    }

    fun removeImageAt(index: Int) {
        val currentImages = selectedImageUris.toMutableList()
        if (index in 0 until currentImages.size) {
            currentImages.removeAt(index)
            selectedImageUris = currentImages
        }
    }

    fun getCurrentDraft(): ChaletDraft {
        val currentFilters = ChaletDataManager.getFilterSelectedOptions()
        val currentNearbyLocations = ChaletDataManager.nearbyLocations.mapValues { it.value.toList() }

        Log.d("ChaletEdit", "=== getCurrentDraft Debug ===")
        Log.d("ChaletEdit", "ChaletDataManager filters: ${currentFilters.size}")
        Log.d("ChaletEdit", "ChaletDataManager nearby locations: ${currentNearbyLocations.size}")

        // Log actual filter values
        currentFilters.forEach { (key, value) ->
            Log.d("ChaletEdit", "  Current filter: $key = $value")
        }

        // Also check NewTabDataManager for comparison
        val newTabData = NewTabDataManager.getCurrentData()
        Log.d("ChaletEdit", "NewTabDataManager filters: ${newTabData.filters.size}")
        newTabData.filters.forEach { (key, value) ->
            Log.d("ChaletEdit", "  NewTab filter: $key = $value")
        }

        return ChaletDraft(
            chaletName = chaletName,
            address = address,
            guestNo = maxGuests,
            price = pricePerNight,
            rooms = rooms,
            bathrooms = bathrooms,
            description = description,
            bedList = beds.toList(),
            checkInHour = checkInHour,
            checkInPeriod = checkInPeriod,
            checkOutHour = checkOutHour,
            checkOutPeriod = checkOutPeriod,
            filters = currentFilters.toMap(), // Convert to immutable map
            nearbyLocations = currentNearbyLocations.toMap(), // Convert to immutable map
            specialPrices = specialPrices.toList(),
            imageUri = selectedImageUris.firstOrNull(),
            imageUris = selectedImageUris
        )
    }
    LaunchedEffect(chalet.id) {
        Log.d("ChaletEdit", "=== Editing data ===")

        val editDraft = ChaletDraft(
            chaletName = chalet.name,
            address = chalet.address,
            guestNo = chalet.maxGuests,
            price = chalet.pricePerNight,
            rooms = chalet.rooms,
            bathrooms = chalet.bathrooms,
            description = chalet.description,
            bedList = chalet.beds,
            checkInHour = chalet.checkInTime.split(" ").getOrNull(0) ?: "2:00",
            checkInPeriod = chalet.checkInTime.split(" ").getOrNull(1) ?: "PM",
            checkOutHour = chalet.checkOutTime.split(" ").getOrNull(0) ?: "12:00",
            checkOutPeriod = chalet.checkOutTime.split(" ").getOrNull(1) ?: "PM",
            specialPrices = chalet.specialPrices,
            imageUris = chalet.imageUris,
            filters = chalet.filters.mapValues { (_, value) ->
                when (value) {
                    is Boolean -> value
                    is String -> value == "true"
                    else -> false
                }
            },
            nearbyLocations = chalet.nearbyLocations,
            amenities = chalet.amenities
        )

        ChaletDataManager.syncFiltersFromDraft(editDraft)
        ChaletDataManager.nearbyLocations.clear()
        ChaletDataManager.nearbyLocations.putAll(chalet.nearbyLocations.mapValues { it.value.toMutableList() })

        selectedImageUris = chalet.imageUris.toList()

        Log.d("ChaletEdit", " ${chalet.filters.size} 个filters")
        Log.d("ChaletEdit", " ${chalet.nearbyLocations.size} 个nearby location categories")
        Log.d("ChaletEdit", " ${chalet.imageUris.size} photos")
    }



    LaunchedEffect(Unit) {
        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.getLiveData<Boolean>("filters_updated")
            ?.observeForever { updated ->
                if (updated == true) {
                    Log.d("ChaletEdit", " Filter update detected!")

                    val updatedDraft = NewTabDataManager.getCurrentData()
                    Log.d("ChaletEdit", "Reloaded draft with ${updatedDraft.filters.size} filters and ${updatedDraft.nearbyLocations.size} nearby locations")

                    updatedDraft.filters.forEach { (key, value) ->
                        Log.d("ChaletEdit", "  Loaded filter: $key = $value")
                    }

                    ChaletDataManager.clearAllFilters() // Clear existing first
                    ChaletDataManager.syncFiltersFromDraft(updatedDraft)

                    ChaletDataManager.nearbyLocations.clear()
                    ChaletDataManager.nearbyLocations.putAll(
                        updatedDraft.nearbyLocations.mapValues { it.value.toMutableList() }
                    )

                    // Clear the flag
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.remove<Boolean>("filters_updated")

                    Log.d("ChaletEdit", "✅ Filters synchronized successfully")

                }
            }
    }
    fun hasUnsavedChanges(): Boolean {
        val currentCheckIn = "$checkInHour $checkInPeriod"
        val currentCheckOut = "$checkOutHour $checkOutPeriod"

        return chaletName != chalet.name ||
                address != chalet.address ||
                maxGuests != chalet.maxGuests ||
                pricePerNight != chalet.pricePerNight ||
                rooms != chalet.rooms ||
                bathrooms != chalet.bathrooms ||
                description != chalet.description ||
                beds.toList() != chalet.beds ||
                currentCheckIn != chalet.checkInTime ||
                currentCheckOut != chalet.checkOutTime ||
                specialPrices.toList() != chalet.specialPrices ||
                selectedImageUris != chalet.imageUris
    }
    fun saveChanges() {
        if (isSaving) {
            Log.d("ChaletEdit", "Save already in progress, ignoring request")
            return
        }

        Log.d("ChaletEdit", "=== Starting chalet update process ===")

        val currentDraft = getCurrentDraft()

        Log.d("ChaletEdit", "Current images count: ${selectedImageUris.size}")
        Log.d("ChaletEdit", "Filters: ${currentDraft.filters.size}")
        Log.d("ChaletEdit", "Nearby locations: ${currentDraft.nearbyLocations.size}")

        val existingFirebaseImages = selectedImageUris.filter { imageUrl ->
            imageUrl.startsWith("https://") && (
                    imageUrl.contains("firebasestorage") ||
                            imageUrl.contains("googleapis.com") ||
                            imageUrl.contains("firebase")
                    )
        }

        val newLocalImages = selectedImageUris.filter { imageUrl ->
            !imageUrl.startsWith("https://") || (
                    !imageUrl.contains("firebasestorage") &&
                            !imageUrl.contains("googleapis.com") &&
                            !imageUrl.contains("firebase")
                    )
        }

        Log.d("ChaletEdit", "Existing Firebase images: ${existingFirebaseImages.size}")
        Log.d("ChaletEdit", "New local images to upload: ${newLocalImages.size}")

        val updatedChalet = chalet.copy(
            name = chaletName,
            address = address,
            maxGuests = maxGuests,
            pricePerNight = pricePerNight,
            rooms = rooms,
            bathrooms = bathrooms,
            description = description,
            beds = beds.toList(),
            checkInTime = "$checkInHour $checkInPeriod",
            checkOutTime = "$checkOutHour $checkOutPeriod",
            specialPrices = specialPrices.toList(),
            imageUris = selectedImageUris, // Keep all selected images
            filters = currentDraft.filters,
            nearbyLocations = currentDraft.nearbyLocations,
            status = ChaletStatus.PENDING,
            updateStatus = UpdateStatus.PENDING
        )

        // Enhanced validation
        try {
            // Basic validation first
            val validation = SaveChaletValidation.validateForSaving(
                chaletName = chaletName,
                address = address,
                guestNo = maxGuests,
                price = pricePerNight,
                rooms = rooms,
                bathrooms = bathrooms,
                bedList = beds.toList(),
                specialPrices = specialPrices.toList(),
                imageUri = selectedImageUris.firstOrNull(),
                imageUris = selectedImageUris,
                checkInTime = "$checkInHour $checkInPeriod",
                checkOutTime = "$checkOutHour $checkOutPeriod",
            )

            if (!validation.isValid) {
                val errorMessages = validation.errors.values.joinToString("\n")
                saveError = "Please fix the following issues:\n$errorMessages"
                Log.e("ChaletEdit", "Validation failed: $errorMessages")
                return
            }

            // 🔥 FIXED: Better image validation for edit
            if (selectedImageUris.isEmpty()) {
                saveError = "At least one image is required. Please add images to your chalet."
                Log.e("ChaletEdit", "No images selected for editing")
                return
            }

            Log.d("ChaletEdit", "Validation passed, starting save...")
            isSaving = true
            saveError = null

            coroutineScope.launch {
                try {
                    Log.d("ChaletEdit", "Calling repository.updateExistingChalet...")

                    val newImageUrisForUpload = newLocalImages.mapNotNull { uriString ->
                        try {
                            Uri.parse(uriString)
                        } catch (e: Exception) {
                            Log.w("ChaletEdit", "Failed to parse URI: $uriString", e)
                            null
                        }
                    }

                    val result = repository.updateExistingChalet(
                        context = context,
                        chaletData = updatedChalet,
                        newImageUris = newImageUrisForUpload,
                        imagesToDelete = emptyList() // Handle image deletion separately if needed
                    )

                    result.fold(
                        onSuccess = { firebaseResult ->
                            Log.d("ChaletEdit", "✅ Firebase update successful")
                            ChaletDataManager.updateChalet(updatedChalet)
                            Log.d("ChaletEdit", "Updated local chalet manager")
                            showSaveSuccess = true
                        },
                        onFailure = { exception ->
                            saveError = when {
                                exception.message?.contains("validation", ignoreCase = true) == true -> {
                                    "Validation failed: ${exception.message}"
                                }
                                exception.message?.contains("network", ignoreCase = true) == true -> {
                                    "Network error. Please check your connection and try again."
                                }
                                exception.message?.contains("permission", ignoreCase = true) == true -> {
                                    "Permission denied. Please check your login status."
                                }
                                exception.message?.contains("image", ignoreCase = true) == true -> {
                                    "Image processing failed. Please try again or contact support."
                                }
                                else -> "Update failed: ${exception.message}"
                            }
                        }
                    )
                } catch (e: Exception) {
                    saveError = "Unexpected error: ${e.message}"
                } finally {
                    Log.d("ChaletEdit", "Setting isSaving = false")
                    isSaving = false
                }
            }
        } catch (e: Exception) {
            saveError = "Validation failed: ${e.message}"
            isSaving = false
        }
    }

    // Back press handler
    fun handleBackPress() {
        val comingFromSubPage = navController.previousBackStackEntry?.destination?.route == "add_filter"

        if (!comingFromSubPage && hasUnsavedChanges() && !isSaving) {
            showUnsavedChangesDialog = true
        } else if (!comingFromSubPage) {
            onCancel()
        }
    }

    BackHandler(
        enabled = true,
        onBack = {
            Log.d("FilterOptions", "=== BackHandler: Saving filters ===")

            val currentFilters = ChaletDataManager.getFilterSelectedOptions().toMap()
            val currentNearbyLocations = ChaletDataManager.nearbyLocations.mapValues { it.value.toList() }

            Log.d("FilterOptions", "Saving ${currentFilters.size} filters")
            Log.d("FilterOptions", "Saving ${currentNearbyLocations.size} nearby location types")

            // Log what we're actually saving
            currentFilters.forEach { (key, value) ->
                Log.d("FilterOptions", "  Saving filter: $key = $value")
            }

            Log.d("FilterOptions", "✅ Saved complete draft with filters to NewTabDataManager")

            // Set the update flag
            navController.currentBackStackEntry
                ?.savedStateHandle
                ?.set("filters_updated", true)

            Log.d("FilterOptions", "✅ Set filters_updated flag")

            navController.popBackStack()
        }
    )

    LaunchedEffect(Unit) {
        onRegisterBackHandler?.invoke(::handleBackPress)
    }

    // UI Layout
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF0D0))
    ) {
        SharedChaletFormContent(
            scaffoldPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() - 8.dp,
                bottom = paddingValues.calculateBottomPadding() + 65.dp
            ),
            chaletName = chaletName,
            onChaletNameChange = { chaletName = it },
            address = address,
            onAddressChange = { address = it },
            guestNo = maxGuests,
            onGuestNoChange = { maxGuests = it },
            price = pricePerNight,
            onPriceChange = { pricePerNight = it },
            rooms = rooms,
            onRoomsChange = { rooms = it },
            bathrooms = bathrooms,
            onBathroomsChange = { bathrooms = it },
            description = description,
            onDescriptionChange = { description = it },
            bedList = beds,
            bedTypes = listOf("Single", "Double", "Queen", "King", "Bunk Bed", "Mixed"),
            checkInHour = checkInHour,
            onCheckInHourChange = { checkInHour = it },
            checkInPeriod = checkInPeriod,
            onCheckInPeriodChange = { checkInPeriod = it },
            checkOutHour = checkOutHour,
            onCheckOutHourChange = { checkOutHour = it },
            checkOutPeriod = checkOutPeriod,
            onCheckOutPeriodChange = { checkOutPeriod = it },
            specialPrices = specialPrices,
            selectedImageUris = selectedImageUris,
            onImageAdd = ::addImage,
            onImageRemove = ::removeImageAt,
            onNavigateToFilters = {
                Log.d("ChaletEdit", "🚀 Navigating to add_filter")

                val currentData = getCurrentDraft()

                NewTabDataManager.saveCurrentData(currentData)

                ChaletDataManager.updateDraftBasicInfo(
                    chaletName, address, maxGuests, pricePerNight, rooms, bathrooms, description
                )
                ChaletDataManager.updateDraftCheckInOut(
                    checkInHour, checkInPeriod, checkOutHour, checkOutPeriod
                )

                ChaletDataManager.syncFiltersFromDraft(currentData)
                ChaletDataManager.nearbyLocations.clear()
                ChaletDataManager.nearbyLocations.putAll(
                    currentData.nearbyLocations.mapValues { it.value.toMutableList() }
                )

                Log.d("ChaletEdit", "Pre-navigation data:")
                Log.d("ChaletEdit", "  Filters: ${currentData.filters.size}")
                Log.d("ChaletEdit", "  Nearby locations: ${currentData.nearbyLocations.size}")

                navController.navigate("add_filter")
            },
            validationState = ValidationState(),
            onSaveChalet = { saveChanges() },
            onSaveDraft = { /* Not needed in edit mode */ },
            isDraft = false,
            hideBottomButtons = true,
            isUploading = isSaving
        )

        // Bottom Save Button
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
                if (selectedImageUris.isNotEmpty()) {
                    Text(
                        text = "✓ ${selectedImageUris.size} image${if(selectedImageUris.size > 1) "s" else ""}",
                        fontSize = 12.sp,
                        color = Color(0xFF4CAF50),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Button(
                    onClick = { saveChanges() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = chaletName.isNotBlank() &&
                            address.isNotBlank() &&
                            pricePerNight.isNotBlank() &&
                            !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFE0A0),
                        contentColor = Color.Black,
                        disabledContainerColor = Color(0xFFE0E0E0),
                        disabledContentColor = Color.Gray
                    ),
                    elevation = null
                ) {
                    if (isSaving) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.Black
                            )
                            Text(
                                "Saving Changes...",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            "Save Changes",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    if (showUnsavedChangesDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedChangesDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFFFC107)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unsaved Changes", color = Color.Black)
                }
            },
            text = {
                Text(
                    "You have unsaved changes that will be lost if you go back.\nDo you want to save your changes before leaving?",
                    color = Color.DarkGray
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        saveChanges()
                        showUnsavedChangesDialog = false
                        onCancel()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFC107),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save & Leave")
                }
            },
        )
    }

    saveError?.let { error ->
        AlertDialog(
            onDismissRequest = { saveError = null },
            title = { Text("Save Error") },
            text = {
                Text(
                    text = error,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { saveError = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE0A0))
                ) {
                    Text("OK", color = Color.Black)
                }
            }
        )
    }

    if (showSaveSuccess) {
        AlertDialog(
            onDismissRequest = {
                showSaveSuccess = false
            },
            title = { Text("Changes Saved!") },
            text = {
                Column {
                    Text("Your chalet has been updated successfully and is pending approval.")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You can continue editing or go back to view the chalet.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontStyle = FontStyle.Italic
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveSuccess = false
                        onCancel()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE0A0))
                ) {
                    Text("View Chalet", color = Color.Black)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSaveSuccess = false
                    }
                ) {
                    Text("Continue Editing")
                }
            }
        )
    }
}

@Composable
fun DetailCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = Color.Black,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun FilterChip(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            fontSize = 12.sp,
            color = Color(0xFF1976D2)
        )
    }
}
@Composable
fun ImageCarousel(
    imageUrls: List<String>,
    modifier: Modifier = Modifier
) {
    if (imageUrls.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(Color(0xFFEFEFEF)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_image_placeholder),
                    contentDescription = "No Image",
                    tint = Color.Gray,
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No image available",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }
        return
    }

    var currentImageIndex by remember { mutableStateOf(0) }
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { imageUrls.size }
    )

    val scope = rememberCoroutineScope()

    // Sync pager state with current image index
    LaunchedEffect(pagerState.currentPage) {
        currentImageIndex = pagerState.currentPage
    }

    Box(modifier = modifier) {
        // Image pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            Card(
                modifier = Modifier.fillMaxSize(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFEFEFEF)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(imageUrls[page])
                            .crossfade(true)
                            .build(),
                        contentDescription = "Chalet Image ${page + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = R.drawable.ic_image_placeholder),
                        error = painterResource(id = R.drawable.ic_image_placeholder),
                        onError = { error ->
                            Log.e("ImageCarousel", "Failed to load image: ${imageUrls[page]}", error.result.throwable)
                        }
                    )
                }
            }
        }

        // Navigation arrows (only show if more than 1 image)
        if (imageUrls.size > 1) {
            // Left arrow
            if (currentImageIndex > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp)
                        .size(40.dp)
                        .background(
                            Color.Black.copy(alpha = 0.6f),
                            CircleShape
                        )
                        .clickable {
                            if (currentImageIndex > 0) {
                                scope.launch {
                                    pagerState.animateScrollToPage(currentImageIndex - 1)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowLeft,
                        contentDescription = "Previous Image",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Right arrow
            if (currentImageIndex < imageUrls.size - 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(16.dp)
                        .size(40.dp)
                        .background(
                            Color.Black.copy(alpha = 0.6f),
                            CircleShape
                        )
                        .clickable {
                            if (currentImageIndex < imageUrls.size - 1) {
                                scope.launch {
                                    pagerState.animateScrollToPage(currentImageIndex + 1)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = "Next Image",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Image counter (only show if more than 1 image)
        if (imageUrls.size > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(
                        Color.Black.copy(alpha = 0.7f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${currentImageIndex + 1}/${imageUrls.size}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (imageUrls.size in 2..5) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .background(
                        Color.Black.copy(alpha = 0.3f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(imageUrls.size) { index ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (index == currentImageIndex) Color.White else Color.White.copy(alpha = 0.5f),
                                CircleShape
                            )
                            .clickable {
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                    )
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaletEditPage(
    navController: NavController,
    chaletId: String
) {

    LaunchedEffect(Unit) {
        NewTabDataManager.backupCurrentData()
        NewTabDataManager.startFresh()
    }

    DisposableEffect(Unit) {
        onDispose {
            NewTabDataManager.restoreBackupData()
            ChaletDataManager.clearAllFilters()
            ChaletDataManager.nearbyLocations.clear()
        }
    }
    Log.d("ChaletEditPage", "=== ChaletEditPage start,edit chalet: $chaletId ===")

    var chalet by remember { mutableStateOf<ChaletData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val repository = remember { HomestayRepository() }

    LaunchedEffect(chaletId) {
        Log.d("ChaletEditPage", "start loading chalet: $chaletId")

        isLoading = true
        errorMessage = null

        try {
            val result = repository.getChaletById(chaletId)

            result.fold(
                onSuccess = { chaletData ->
                    Log.d("ChaletEditPage", "✅ successful load: ${chaletData.name}")
                    chalet = chaletData
                    isLoading = false
                },
                onFailure = { exception ->
                    Log.e("ChaletEditPage", "❌ load failed: ${exception.message}", exception)
                    errorMessage = when {
                        exception.message?.contains("not found", ignoreCase = true) == true -> {
                            "Chalet not found. It may have been removed."
                        }
                        exception.message?.contains("not authorized", ignoreCase = true) == true -> {
                            "You don't have permission to edit this chalet."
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
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFFE0A0))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Loading chalet for editing...",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
            }
        }

        chalet == null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_image_placeholder),
                        contentDescription = "Error",
                        tint = Color.Red,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = errorMessage ?: "Chalet not found",
                        fontSize = 18.sp,
                        color = Color.Red,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { navController.popBackStack() }) {
                        Text("Go Back")
                    }
                }
            }
        }

        else -> {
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
                                navController.popBackStack()
                            }) {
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
                ChaletEditContent(
                    chalet = chalet!!,
                    paddingValues = paddingValues,
                    navController = navController,
                    onSave = { updatedChalet ->
                        navController.popBackStack()
                    },
                    onCancel = {
                        navController.popBackStack()
                    },
                    onRegisterBackHandler = null
                )
            }
        }
    }
}