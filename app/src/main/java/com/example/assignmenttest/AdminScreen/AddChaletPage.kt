package com.example.assignmenttest.AdminScreen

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import android.app.DatePickerDialog
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.TextButton
import androidx.compose.runtime.snapshots.SnapshotStateList
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.example.assignmenttest.Data.*
import com.example.assignmenttest.Data.NewTabDataManager
import com.example.assignmenttest.Repository.HomestayRepository
import kotlinx.coroutines.launch
import android.util.Log
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.example.assignmenttest.Data.ChaletDataManager.getCurrentDraft
import com.example.assignmenttest.R
import kotlinx.coroutines.delay

@Composable
fun NavigationTabBar(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("New", "Drafts")

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, tabName ->
                NavigationTabItem(
                    text = tabName,
                    isSelected = selectedTabIndex == index,
                    onClick = { onTabSelected(index) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.Black.copy(alpha = 0.12f))
        )
    }
}

@Composable
fun NavigationTabItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) Color.Black else Color.Gray,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Box(
                modifier = Modifier
                    .width(if (isSelected) 40.dp else 0.dp)
                    .height(2.dp)
                    .background(
                        if (isSelected) Color.Black else Color.Transparent,
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddChaletPage(navController: NavController) {
    var triggerRefresh by remember { mutableStateOf(0) }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var isLoadingDrafts by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var justReturnedFromDraftDetail by remember { mutableStateOf(false) }

    val homestayRepository = remember { HomestayRepository() }
    val coroutineScope = rememberCoroutineScope()

    // Handle restoration when returning from draft detail
    LaunchedEffect(selectedTabIndex, justReturnedFromDraftDetail) {
        if (selectedTabIndex == 0 && justReturnedFromDraftDetail) {
            Log.d("TabSwitch", "Restoring original New tab data")
            NewTabDataManager.restoreBackupData()
            triggerRefresh++
            justReturnedFromDraftDetail = false
        }
    }

    // Load drafts on initial load
    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                Log.d("DraftDebug", "=== Starting draft loading process ===")
                delay(1000)

                homestayRepository.getAdminDrafts().collect { result ->
                    Log.d("DraftDebug", "Received result from getUserDrafts")

                    result.fold(
                        onSuccess = { userDrafts ->
                            Log.d("DraftDebug", "✅ Successfully loaded ${userDrafts.size} user-specific drafts")

                            userDrafts.forEachIndexed { index, draft ->
                                Log.d("DraftDebug", "Draft $index:")
                                Log.d("DraftDebug", "  ID: ${draft.id}")
                                Log.d("DraftDebug", "  Name: ${draft.name}")
                                Log.d("DraftDebug", "  Chalet Name: ${draft.chaletData.chaletName}")
                                Log.d("DraftDebug", "  Last Modified: ${draft.lastModified}")
                            }

                            DraftManager.clearAllDrafts()
                            userDrafts.forEach { draftItem ->
                                DraftManager.saveDraft(draftItem.name, draftItem.chaletData)
                                Log.d("DraftDebug", "Added to local manager: ${draftItem.name}")
                            }

                            loadError = null
                        },
                        onFailure = { exception ->
                            Log.e("DraftDebug", "❌ Failed to load user drafts", exception)
                            Log.e("DraftDebug", "Exception type: ${exception.javaClass.simpleName}")
                            Log.e("DraftDebug", "Exception message: ${exception.message}")

                            when {
                                exception.message?.contains("FAILED_PRECONDITION") == true -> {
                                    Log.d("DraftDebug", "No drafts found - treating as empty")
                                    loadError = null
                                }
                                exception.message?.contains("PERMISSION_DENIED") == true -> {
                                    loadError = "Permission denied. Please check your login status."
                                    Log.e("DraftDebug", "User might not be authenticated properly")
                                }
                                exception.message?.contains("UNAVAILABLE") == true -> {
                                    loadError = "Service temporarily unavailable. Please try again later."
                                }
                                else -> {
                                    Log.w("DraftDebug", "Draft loading failed, but continuing: ${exception.message}")
                                    loadError = null
                                }
                            }
                        }
                    )
                }
            } catch (e: Exception) {
                loadError = null
            } finally {
                isLoadingDrafts = false
                Log.d("DraftDebug", "=== Draft loading process completed ===")
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .background(Color(0xFFFFE0A0))
            .statusBarsPadding(),
        containerColor = Color(0xFFFFF0D0),
        topBar = {
            TopAppBar(
                title = { Text("Add Chalet") },
                actions = {
                    if (selectedTabIndex == 0) {
                        var showClearAllDialog by remember { mutableStateOf(false) }

                        TextButton(
                            onClick = { showClearAllDialog = true }
                        ) {
                            Text(
                                "Clear All",
                                color = Color.Black,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (showClearAllDialog) {
                            AlertDialog(
                                onDismissRequest = { showClearAllDialog = false },
                                title = { Text("Clear All Fields") },
                                text = { Text("Are you sure you want to clear all the form data? This action cannot be undone.") },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            NewTabDataManager.startFresh()
                                            triggerRefresh++
                                            showClearAllDialog = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6B73FF))
                                    ) {
                                        Text("Clear All", color = Color.White)
                                    }
                                },
                                dismissButton = {
                                    OutlinedButton(onClick = { showClearAllDialog = false }) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFFE0A0),
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black
                )
            )
        }
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .padding(scaffoldPadding)
                .fillMaxSize()
                .background(Color(0xFFFFF0D0))
        ) {
            NavigationTabBar(
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { newTabIndex ->
                    selectedTabIndex = newTabIndex
                    Log.d("TabSwitch", "Switched to tab $newTabIndex, justReturnedFromDraftDetail: $justReturnedFromDraftDetail")
                }
            )

            if (isLoadingDrafts && selectedTabIndex == 1) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Loading your drafts...")
                    }
                }
            } else if (loadError != null && selectedTabIndex == 1) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = loadError!!,
                            color = Color.Red,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        Button(
                            onClick = {
                                isLoadingDrafts = true
                                loadError = null
                                coroutineScope.launch {
                                    try {
                                        homestayRepository.getAdminDrafts().collect { result ->
                                            result.fold(
                                                onSuccess = {
                                                    loadError = null
                                                    DraftManager.clearAllDrafts()
                                                    it.forEach { draftItem ->
                                                        DraftManager.saveDraft(
                                                            draftItem.name,
                                                            draftItem.chaletData
                                                        )
                                                    }
                                                },
                                                onFailure = { exception ->
                                                    loadError = "Failed to load drafts: ${exception.message}"
                                                }
                                            )
                                        }
                                    } catch (e: Exception) {
                                        loadError = "Error loading drafts: ${e.message}"
                                    } finally {
                                        isLoadingDrafts = false
                                    }
                                }
                            }
                        ) {
                            Text("Retry")
                        }
                    }
                }
            } else {
                when (selectedTabIndex) {
                    0 -> AddChaletNewContent(
                        navController = navController,
                        refreshTrigger = triggerRefresh,
                        onRefreshNeeded = { triggerRefresh++ }
                    )
                    1 -> AddChaletDraftsContent(
                        navController = navController,
                        onDraftDetailEntered = {
                            NewTabDataManager.backupCurrentData()
                            Log.d("TabSwitch", "Backed up New tab data before entering draft detail")
                        },
                        onDraftDetailExited = {
                            justReturnedFromDraftDetail = true
                            Log.d("TabSwitch", "Set justReturnedFromDraftDetail = true")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AddChaletNewContent(
    navController: NavController,
    refreshTrigger: Int = 0,
    onRefreshNeeded: () -> Unit = {},
    isEditMode: Boolean = false
) {
    var showSaveDraftDialog by remember { mutableStateOf(false) }
    var showBackDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var tempDraftName by remember { mutableStateOf("") }

    var isUploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    var isDraftSaving by remember { mutableStateOf(false) }

    var selectedImageUris by remember(refreshTrigger) {
        mutableStateOf(NewTabDataManager.getCurrentData().getAllImageUris())
    }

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


    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val homestayRepository = remember { HomestayRepository() }

    var savedData = remember(refreshTrigger) {
        val data = NewTabDataManager.getCurrentData()
        Log.d("AddChaletNew", "Getting saved data: chaletName=${data.chaletName}, address=${data.address}")
        data
    }

    var chaletName by remember(refreshTrigger) { mutableStateOf(savedData.chaletName) }
    var address by remember(refreshTrigger) { mutableStateOf(savedData.address) }
    var guestNo by remember(refreshTrigger) { mutableStateOf(savedData.guestNo) }
    var price by remember(refreshTrigger) { mutableStateOf(savedData.price) }
    var rooms by remember(refreshTrigger) { mutableStateOf(savedData.rooms) }
    var bathrooms by remember(refreshTrigger) { mutableStateOf(savedData.bathrooms) }
    var description by remember(refreshTrigger) { mutableStateOf(savedData.description) }

    val bedTypes = listOf("Single", "Double", "Queen", "King", "Bunk Bed", "Mixed")
    val bedList = remember(refreshTrigger) {
        mutableStateListOf<BedItem>().apply {
            clear()
            addAll(savedData.bedList.ifEmpty { listOf(BedItem("1", "Queen")) })
        }
    }

    var checkInHour by remember(refreshTrigger) { mutableStateOf(savedData.checkInHour) }
    var checkInPeriod by remember(refreshTrigger) { mutableStateOf(savedData.checkInPeriod) }
    var checkOutHour by remember(refreshTrigger) { mutableStateOf(savedData.checkOutHour) }
    var checkOutPeriod by remember(refreshTrigger) { mutableStateOf(savedData.checkOutPeriod) }

    var showSuccessDialog by remember { mutableStateOf(false) }

    val specialPrices = remember(refreshTrigger) {
        mutableStateListOf<Pair<String, String>>().apply {
            clear()
            addAll(savedData.specialPrices)
        }
    }

    var selectedImageUri by remember(refreshTrigger) {
        mutableStateOf<Uri?>(savedData.imageUri?.let { Uri.parse(it) })
    }

    val filters = remember(refreshTrigger) {
        mutableStateMapOf<String, Boolean>().apply {
            clear()
            putAll(savedData.filters)
        }
    }

    var validationState by remember { mutableStateOf(ValidationState()) }

    fun addImage(){
        multipleImagePickerLauncher.launch("image/*")
    }
    fun removeImageAt(index: Int) {
        val currentImages = selectedImageUris.toMutableList()
        if (index in 0 until currentImages.size) {
            currentImages.removeAt(index)
            selectedImageUris = currentImages
            NewTabDataManager.updateImages(currentImages)
        }
    }

    fun validateForm() {
        validationState = ChaletValidation.validateAllFields(
            chaletName = chaletName,
            address = address,
            guestNo = guestNo,
            price = price,
            rooms = rooms,
            bathrooms = bathrooms,
            bedList = bedList.toList(),
            specialPrices = specialPrices.toList()
        )
    }

    fun getCurrentDraft(): ChaletDraft {
        return ChaletDraft(
            chaletName = chaletName,
            address = address,
            guestNo = guestNo,
            price = price,
            rooms = rooms,
            bathrooms = bathrooms,
            description = description,
            bedList = bedList.toList(),
            checkInHour = checkInHour,
            checkInPeriod = checkInPeriod,
            checkOutHour = checkOutHour,
            checkOutPeriod = checkOutPeriod,
            filters = filters.toMap(),
            nearbyLocations = ChaletDataManager.getFilterNearbyLocations(),
            specialPrices = specialPrices.toList(),
            imageUris = selectedImageUris
        )
    }


    LaunchedEffect(
        chaletName, address, guestNo, price, rooms, bathrooms, description,
        checkInHour, checkInPeriod, checkOutHour, checkOutPeriod,
        specialPrices.toList()
    ) {
        val currentData = getCurrentDraft()
        NewTabDataManager.saveCurrentData(currentData)

        ChaletDataManager.updateDraftBasicInfo(
            chaletName, address, guestNo, price, rooms, bathrooms, description
        )

        ChaletDataManager.updateDraftCheckInOut(
            checkInHour, checkInPeriod, checkOutHour, checkOutPeriod
        )

        Log.d("AddChalet", "Saved data - CheckIn: $checkInHour $checkInPeriod, CheckOut: $checkOutHour $checkOutPeriod")
        Log.d("AddChalet", "Saved special prices: ${specialPrices.toList()}")
    }

    LaunchedEffect(selectedImageUris) {
        val currentData = getCurrentDraft()
        NewTabDataManager.saveCurrentData(currentData)
    }

    fun generateDefaultDraftName(): String {
        return if (chaletName.isNotBlank()) {
            chaletName
        } else {
            val existingDrafts = DraftManager.getUserDrafts()
            val draftNumbers = existingDrafts
                .map { it.name }
                .filter { it.startsWith("Draft ") }
                .mapNotNull { it.removePrefix("Draft ").toIntOrNull() }
                .sorted()

            val nextNumber = if (draftNumbers.isEmpty()) {
                1
            } else {
                (draftNumbers.lastOrNull() ?: 0) + 1
            }
            "Draft $nextNumber"
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    // 1. Fix the saveChaletData function in AddChaletNewContent
    fun saveChaletData() {
        if (isUploading) {
            Log.d("ChaletUpload", "Upload already in progress, ignoring request")
            return
        }

        Log.d("ChaletUpload", "=== Starting chalet upload process ===")

        try {
            val basicValidation = SaveChaletValidation.validateForSaving(
                chaletName = chaletName,
                address = address,
                guestNo = guestNo,
                price = price,
                rooms = rooms,
                bathrooms = bathrooms,
                bedList = bedList.toList(),
                specialPrices = specialPrices.toList(),
                imageUris = selectedImageUris,
                checkInTime = "$checkInHour $checkInPeriod",
                checkOutTime = "$checkOutHour $checkOutPeriod"
            )

            validationState = ValidationState(isValid = true)

            if (!basicValidation.isValid) {
                val errorMessages = basicValidation.errors.values.joinToString("\n")
                uploadError = "Please fix the following issues:\n$errorMessages"
                Log.e("ChaletUpload", "Basic validation failed: $errorMessages")
                return
            }

            Log.d("ChaletUpload", "Basic validation passed, starting upload...")
            isUploading = true
            uploadError = null

            coroutineScope.launch {
                try {
                    Log.d("ChaletUpload", "Converting draft to chalet...")
                    val chaletData = ChaletDataManager.convertDraftToChalet(getCurrentDraft())

                    Log.d("ChaletUpload", "Calling homestayRepository.uploadChalet...")
                    val imageUris = selectedImageUris.mapNotNull { uriString ->
                        try {
                            Uri.parse(uriString)
                        } catch (e: Exception) {
                            Log.w("ChaletUpload", "Invalid URI: $uriString", e)
                            null
                        }
                    }

                    val result = homestayRepository.uploadChalet(context, chaletData, imageUris = imageUris)
                    Log.d("ChaletUpload", "Upload result received")

                    result.fold(
                        onSuccess = { documentId ->
                            Log.d("ChaletUpload", "✅ SUCCESS! Document ID: $documentId")

                            // FIX 1: Create chalet with the actual Firebase document ID
                            val chaletWithFirebaseId = chaletData.copy(
                                id = documentId,
                                dataSource = "firebase"
                            )

                            // FIX 2: Add to local manager with proper ID
                            ChaletDataManager.addChalet(chaletWithFirebaseId)
                            Log.d("ChaletUpload", "Added chalet to local manager with Firebase ID: $documentId")

                            // Clear form data
                            NewTabDataManager.startFresh()
                            Log.d("ChaletUpload", "Cleared form data")

                            showSuccessDialog = true
                            Log.d("ChaletUpload", "Set showSuccessDialog = true")
                        },
                        onFailure = { exception ->
                            Log.e("ChaletUpload", "❌ UPLOAD FAILED", exception)
                            uploadError = when {
                                exception.message?.contains("validation", ignoreCase = true) == true -> {
                                    "Validation failed: ${exception.message}"
                                }
                                exception.message?.contains("network", ignoreCase = true) == true -> {
                                    "Network error. Please check your connection and try again."
                                }
                                else -> "Upload failed: ${exception.message}"
                            }
                        }
                    )
                } catch (e: Exception) {
                    Log.e("ChaletUpload", "💥 UNEXPECTED ERROR in coroutine", e)
                    uploadError = "Unexpected error: ${e.message}"
                } finally {
                    Log.d("ChaletUpload", "Setting isUploading = false")
                    isUploading = false
                    Log.d("ChaletUpload", "=== Upload process completed ===")
                }
            }
        } catch (e: Exception) {
            Log.e("ChaletUpload", "💥 VALIDATION ERROR", e)
            uploadError = "Validation failed: ${e.message}"
            isUploading = false
        }
    }

    // FIX 4: Add this new function to ensure proper admin system integration
    suspend fun ensureChaletInAdminSystem(chalet: ChaletData) {
        try {
            Log.d("AdminIntegration", "Ensuring chalet is in admin system: ${chalet.name}")

            // If chalet is approved, it should be available in admin bookings
            if (chalet.status == ChaletStatus.APPROVED) {
                // The chalet is now available for booking
                // Admin will see it in the property list and any bookings made
                Log.d("AdminIntegration", "✅ Approved chalet available for admin: ${chalet.name}")
            }

            // Refresh admin data to include this chalet
            // This ensures the ViewBookingPage can see properties from this admin
            val repository = HomestayRepository()
            // Force refresh admin bookings cache if needed

        } catch (e: Exception) {
            Log.e("AdminIntegration", "Failed to integrate chalet with admin system", e)
        }
    }



    LaunchedEffect(showSuccessDialog) {
        Log.d("ChaletUpload", "showSuccessDialog changed to: $showSuccessDialog")
        if (showSuccessDialog) {
            Log.d("ChaletUpload", "Success dialog should be showing now!")
        }
    }

    if (showSuccessDialog) {
        Log.d("ChaletUpload", "Rendering success dialog")
        AlertDialog(
            onDismissRequest = {
                Log.d("ChaletUpload", "Success dialog dismissed")
                showSuccessDialog = false
                navController.popBackStack()
            },
            title = { Text("Success!") },
            text = { Text("Your chalet has been uploaded to Firebase and is pending approval.") },
            confirmButton = {
                Button(
                    onClick = {
                        Log.d("ChaletUpload", "Success dialog OK clicked")
                        showSuccessDialog = false
                        navController.popBackStack()
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }

    fun saveDraftData() {
        if (tempDraftName.isBlank()) {
            showSaveDraftDialog = true
            return
        }

        isDraftSaving = true
        uploadError = null

        coroutineScope.launch {
            try {
                val imageUris = selectedImageUris.mapNotNull { uriString ->
                    try {
                        Uri.parse(uriString)
                    } catch (e: Exception) {
                        Log.w("DraftSave", "Invalid URI: $uriString", e)
                        null
                    }
                }

                // 🔥 USE THE NEW CLEAN DRAFT FUNCTION
                val result = homestayRepository.saveDraftWithCleanImages(
                    context,
                    tempDraftName,
                    getCurrentDraft(),
                    imageUri = null,
                    imageUris = imageUris
                )

                result.fold(
                    onSuccess = { draftId ->
                        Log.d("AddChalet", "Clean draft saved successfully: $draftId")
                        DraftManager.saveDraft(tempDraftName, getCurrentDraft())
                        NewTabDataManager.startFresh()
                        onRefreshNeeded()
                        tempDraftName = ""
                    },
                    onFailure = { exception ->
                        Log.e("AddChalet", "Clean draft save failed", exception)
                        uploadError = "Failed to save draft: ${exception.message}"
                    }
                )
            } catch (e: Exception) {
                Log.e("AddChalet", "Unexpected error saving clean draft", e)
                uploadError = "Unexpected error: ${e.message}"
            } finally {
                isDraftSaving = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AddChaletContent(
            scaffoldPadding = PaddingValues(0.dp),
            chaletName = chaletName,
            onChaletNameChange = { newValue ->
                chaletName = newValue
                validationState = validationState.copy(
                    chaletNameError = ChaletValidation.validateChaletName(newValue)
                )
            },
            address = address,
            onAddressChange = { newValue ->
                address = newValue
                validationState = validationState.copy(
                    addressError = ChaletValidation.validateAddress(newValue)
                )
            },
            guestNo = guestNo,
            onGuestNoChange = { newValue ->
                guestNo = newValue
                validationState = validationState.copy(
                    guestNoError = ChaletValidation.validateGuestNumber(newValue)
                )
            },
            price = price,
            onPriceChange = { newValue ->
                price = newValue
                validationState = validationState.copy(
                    priceError = ChaletValidation.validatePrice(newValue)
                )
            },
            rooms = rooms,
            onRoomsChange = { newValue ->
                rooms = newValue
                validationState = validationState.copy(
                    roomsError = ChaletValidation.validateRooms(newValue)
                )
            },
            bathrooms = bathrooms,
            onBathroomsChange = { newValue ->
                bathrooms = newValue
                validationState = validationState.copy(
                    bathroomsError = ChaletValidation.validateBathrooms(newValue)
                )
            },
            description = description,
            onDescriptionChange = { description = it },
            bedList = bedList,
            bedTypes = bedTypes,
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
            onImageRemove = ::removeImageAt,            onSaveChalet = { saveChaletData() },
            onSaveDraft = {
                tempDraftName = generateDefaultDraftName()
                showSaveDraftDialog = true
            },
            navController = navController,
            isDraft = false,
            hideBottomButtons = false,
            isUploading = isUploading,
            validationState = validationState
        )
    }

    // Error Dialog
    uploadError?.let { error ->
        AlertDialog(
            onDismissRequest = { uploadError = null },
            title = { Text("Error") },
            text = { Text(error) },
            confirmButton = {
                Button(onClick = { uploadError = null }) {
                    Text("OK")
                }
            }
        )
    }

    // Save Draft Dialog
    if (showSaveDraftDialog) {
        AlertDialog(
            onDismissRequest = {
                showSaveDraftDialog = false
                tempDraftName = ""
            },
            title = { Text("Save Draft") },
            text = {
                Column {
                    Text("Enter draft name:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tempDraftName,
                        onValueChange = { tempDraftName = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(generateDefaultDraftName())
                        }
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showSaveDraftDialog = false
                            tempDraftName = ""
                        }
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (tempDraftName.isBlank()) {
                                tempDraftName = generateDefaultDraftName()
                            }
                            showSaveDraftDialog = false
                            saveDraftData()
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        )
    }

    // Success Dialog
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                navController.popBackStack()
            },
            title = { Text("Success!") },
            text = { Text("Your chalet has been uploaded to Firebase and is pending approval.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        navController.popBackStack()
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }
}

// Replace AddChaletContent function with this:
@Composable
fun AddChaletContent(
    scaffoldPadding: PaddingValues,
    chaletName: String,
    onChaletNameChange: (String) -> Unit,
    address: String,
    onAddressChange: (String) -> Unit,
    guestNo: String,
    onGuestNoChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    rooms: String,
    onRoomsChange: (String) -> Unit,
    bathrooms: String,
    onBathroomsChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    bedList: SnapshotStateList<BedItem>,
    bedTypes: List<String>,
    checkInHour: String,
    onCheckInHourChange: (String) -> Unit,
    checkInPeriod: String,
    onCheckInPeriodChange: (String) -> Unit,
    checkOutHour: String,
    onCheckOutHourChange: (String) -> Unit,
    checkOutPeriod: String,
    onCheckOutPeriodChange: (String) -> Unit,
    specialPrices: SnapshotStateList<Pair<String, String>>,
    selectedImageUris: List<String>,
    onImageAdd: () -> Unit,
    onImageRemove: (Int) -> Unit,
    onSaveChalet: () -> Unit,
    onSaveDraft: () -> Unit,
    navController: NavController,
    isDraft: Boolean = false,
    hideBottomButtons: Boolean = false,
    isUploading: Boolean = false,
    validationState: ValidationState = ValidationState()
) {
    // Use the shared form content with integrated buttons
    SharedChaletFormContent(
        scaffoldPadding = scaffoldPadding,
        chaletName = chaletName,
        onChaletNameChange = onChaletNameChange,
        address = address,
        onAddressChange = onAddressChange,
        guestNo = guestNo,
        onGuestNoChange = onGuestNoChange,
        price = price,
        onPriceChange = onPriceChange,
        rooms = rooms,
        onRoomsChange = onRoomsChange,
        bathrooms = bathrooms,
        onBathroomsChange = onBathroomsChange,
        description = description,
        onDescriptionChange = onDescriptionChange,
        bedList = bedList,
        bedTypes = bedTypes,
        checkInHour = checkInHour,
        onCheckInHourChange = onCheckInHourChange,
        checkInPeriod = checkInPeriod,
        onCheckInPeriodChange = onCheckInPeriodChange,
        checkOutHour = checkOutHour,
        onCheckOutHourChange = onCheckOutHourChange,
        checkOutPeriod = checkOutPeriod,
        onCheckOutPeriodChange = onCheckOutPeriodChange,
        specialPrices = specialPrices,
        selectedImageUris = selectedImageUris,
        onImageAdd = onImageAdd,
        onImageRemove = onImageRemove,
        onNavigateToFilters = {
            ChaletDataManager.updateDraftBasicInfo(
                chaletName, address, guestNo, price, rooms, bathrooms, description
            )
            navController.navigate("add_filter")
        },
        validationState = validationState,
        onSaveChalet = onSaveChalet,
        onSaveDraft = onSaveDraft,
        isDraft = isDraft,
        hideBottomButtons = hideBottomButtons,
        isUploading = isUploading
    )
}
@Composable
fun DropdownSelector(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected, color = Color.Black)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach {
                DropdownMenuItem(
                    text = { Text(it) },
                    onClick = {
                        onSelect(it)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun DropdownTimeSelector(selected: String, onSelect: (String) -> Unit) {
    val options = listOf(
        "12:00", "1:00", "2:00", "3:00", "4:00", "5:00",
        "6:00", "7:00", "8:00", "9:00", "10:00", "11:00"
    )
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(selected, color = Color.Black)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach {
                DropdownMenuItem(text = { Text(it) }, onClick = {
                    onSelect(it); expanded = false
                })
            }
        }
    }
}

@Composable
fun DropdownAmPmSelector(selected: String, onSelect: (String) -> Unit) {
    val options = listOf("AM", "PM")
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(selected, color = Color.Black)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach {
                DropdownMenuItem(text = { Text(it) }, onClick = {
                    onSelect(it); expanded = false
                })
            }
        }
    }
}

@Composable
fun ValidatedChaletTextField(
    value: String,
    onValueChange: (String) -> Unit,
    onFocusLost: () -> Unit = {},
    label: String,
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = leadingIcon,
            isError = errorMessage != null,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (errorMessage != null) Color.Red else Color.Black,
                unfocusedBorderColor = if (errorMessage != null) Color.Red else Color.DarkGray,
                cursorColor = Color.Black,
                focusedLabelColor = if (errorMessage != null) Color.Red else Color.Black,
                unfocusedLabelColor = if (errorMessage != null) Color.Red else Color.DarkGray,
                errorBorderColor = Color.Red,
                errorLabelColor = Color.Red
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

// Consolidated shared form component
@Composable
fun ChaletFormContent(
    scaffoldPadding: PaddingValues,
    chaletName: String,
    onChaletNameChange: (String) -> Unit,
    address: String,
    onAddressChange: (String) -> Unit,
    guestNo: String,
    onGuestNoChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    rooms: String,
    onRoomsChange: (String) -> Unit,
    bathrooms: String,
    onBathroomsChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    bedList: SnapshotStateList<BedItem>,
    bedTypes: List<String>,
    checkInHour: String,
    onCheckInHourChange: (String) -> Unit,
    checkInPeriod: String,
    onCheckInPeriodChange: (String) -> Unit,
    checkOutHour: String,
    onCheckOutHourChange: (String) -> Unit,
    checkOutPeriod: String,
    onCheckOutPeriodChange: (String) -> Unit,
    specialPrices: SnapshotStateList<Pair<String, String>>,
    selectedImageUri: Uri?,
    existingImageUrl: String? = null,
    onImageSelect: () -> Unit,
    onNavigateToFilters: () -> Unit,
    validationState: ValidationState = ValidationState()
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .padding(scaffoldPadding)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFFFF0D0))
            .padding(16.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Basic form fields
        ValidatedChaletTextField(
            value = chaletName,
            onValueChange = onChaletNameChange,
            label = "Chalet Name",
            errorMessage = validationState.chaletNameError,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        ValidatedChaletTextField(
            value = address,
            onValueChange = onAddressChange,
            label = "Address",
            errorMessage = validationState.addressError,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        ValidatedChaletTextField(
            value = guestNo,
            onValueChange = onGuestNoChange,
            label = "Max Guests",
            errorMessage = validationState.guestNoError,
            keyboardType = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        ValidatedChaletTextField(
            value = rooms,
            onValueChange = onRoomsChange,
            label = "Number of Rooms",
            errorMessage = validationState.roomsError,
            keyboardType = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        ValidatedChaletTextField(
            value = bathrooms,
            onValueChange = onBathroomsChange,
            label = "Bathrooms",
            errorMessage = validationState.bathroomsError,
            keyboardType = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        ValidatedChaletTextField(
            value = price,
            onValueChange = onPriceChange,
            label = "Price / night",
            errorMessage = validationState.priceError,
            leadingIcon = { Text("RM", fontWeight = FontWeight.Bold) },
            keyboardType = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Special Pricing Section
        SpecialPricingSection(specialPrices = specialPrices)

        Spacer(modifier = Modifier.height(16.dp))

        // Beds Section
        BedsSection(bedList = bedList, bedTypes = bedTypes)

        Spacer(modifier = Modifier.height(16.dp))

        // Description
        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Black,
                unfocusedBorderColor = Color.DarkGray,
                cursorColor = Color.Black
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Check-in/out times
        CheckInOutSection(
            checkInHour = checkInHour,
            onCheckInHourChange = onCheckInHourChange,
            checkInPeriod = checkInPeriod,
            onCheckInPeriodChange = onCheckInPeriodChange,
            checkOutHour = checkOutHour,
            onCheckOutHourChange = onCheckOutHourChange,
            checkOutPeriod = checkOutPeriod,
            onCheckOutPeriodChange = onCheckOutPeriodChange
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Filter button
        Button(
            onClick = onNavigateToFilters,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE0A0))
        ) {
            Text("Select filter", color = Color.Black)
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Image upload
        ImageUploadSection(
            selectedImageUri = selectedImageUri,
            existingImageUrl = existingImageUrl,
            onImageSelect = onImageSelect
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}
