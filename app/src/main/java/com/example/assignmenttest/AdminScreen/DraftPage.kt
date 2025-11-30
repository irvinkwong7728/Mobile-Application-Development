package com.example.assignmenttest.AdminScreen

import android.net.Uri
import android.util.Log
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.assignmenttest.Data.BedItem
import com.example.assignmenttest.Data.ChaletDataManager
import com.example.assignmenttest.Data.ChaletDraft
import com.example.assignmenttest.Data.ChaletValidation
import com.example.assignmenttest.Data.DraftItem
import com.example.assignmenttest.Data.DraftManager
import com.example.assignmenttest.Data.ValidationState
import com.example.assignmenttest.Data.*
import com.example.assignmenttest.Repository.HomestayRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.collections.component1
import kotlin.collections.component2


@Composable
fun AddChaletDraftsContent(
    navController: NavController,
    onDraftDetailEntered: () -> Unit = {},
    onDraftDetailExited: () -> Unit = {} ) {
    var selectedDraftItem by remember { mutableStateOf<DraftItem?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val homestayRepository = remember { HomestayRepository() }


    if (selectedDraftItem != null) {
        AddChaletDraftContentPage(
            navController = navController,
            draftItem = selectedDraftItem!!,
            onBackToDrafts = {
                selectedDraftItem = null
                onDraftDetailExited()  }
        )
    } else {
        DraftListContent(
            scaffoldPadding = PaddingValues(16.dp),
            onDraftSelected = { draftItem ->
                onDraftDetailEntered()
                selectedDraftItem = draftItem
            },
            onDraftDeleted = { draftId ->
                coroutineScope.launch {
                    try {
                        val result = homestayRepository.deleteDraft(draftId)
                        result.fold(
                            onSuccess = {
                                DraftManager.deleteDraft(draftId)
                                Log.d("AddChalet", "Draft deleted successfully: $draftId")
                            },
                            onFailure = { exception ->
                                Log.e("AddChalet", "Failed to delete draft from Firebase", exception)
                                DraftManager.deleteDraft(draftId)
                            }
                        )
                    } catch (e: Exception) {
                        Log.e("AddChalet", "Failed to delete draft", e)
                        DraftManager.deleteDraft(draftId)
                    }
                }
            }
        )
    }
}

// Updated AddChaletDraftContentPage function
@Composable
fun AddChaletDraftContentPage(
    navController: NavController,
    draftItem: DraftItem,
    onBackToDrafts: () -> Unit
) {
    var showSuccessDialog by remember { mutableStateOf(false) }
    var isUploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    var isDraftSaving by remember { mutableStateOf(false) }
    var showSaveSuccess by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val homestayRepository = remember { HomestayRepository() }

    val draftData = draftItem.chaletData

    // Validation state management
    var validationState by remember { mutableStateOf(ValidationState()) }

    var chaletName by remember { mutableStateOf(draftData.chaletName) }
    var address by remember { mutableStateOf(draftData.address) }
    var guestNo by remember { mutableStateOf(draftData.guestNo) }
    var price by remember { mutableStateOf(draftData.price) }
    var rooms by remember { mutableStateOf(draftData.rooms) }
    var bathrooms by remember { mutableStateOf(draftData.bathrooms) }
    var description by remember { mutableStateOf(draftData.description) }

    val bedTypes = listOf("Single", "Double", "Queen", "King", "Bunk Bed", "Mixed")
    val bedList = remember {
        mutableStateListOf<BedItem>().apply {
            addAll(draftData.bedList)
        }
    }

    var checkInHour by remember { mutableStateOf(draftData.checkInHour) }
    var checkInPeriod by remember { mutableStateOf(draftData.checkInPeriod) }
    var checkOutHour by remember { mutableStateOf(draftData.checkOutHour) }
    var checkOutPeriod by remember { mutableStateOf(draftData.checkOutPeriod) }

    val filters = remember {
        mutableStateMapOf<String, Boolean>().apply {
            putAll(draftData.filters)
        }
    }

    var specialPrices = remember {
        mutableStateListOf<Pair<String, String>>().apply {
            addAll(draftData.specialPrices)
        }
    }

    var selectedImageUris by remember {
        mutableStateOf<List<String>>(
            when {
                draftData.imageUris?.isNotEmpty() == true -> draftData.imageUris!!
                draftData.imageUri != null -> listOf(draftData.imageUri!!)
                else -> emptyList()
            }
        )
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
    }

    fun addImages() {
        val maxImages = 5
        if (selectedImageUris.size < maxImages) {
            multipleImagePickerLauncher.launch("image/*")
        }
    }

    fun removeImageAt(index: Int) {
        if (index in 0 until selectedImageUris.size) {
            val currentImages = selectedImageUris.toMutableList()
            currentImages.removeAt(index)
            selectedImageUris = currentImages
        }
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
            nearbyLocations = ChaletDataManager.nearbyLocations.mapValues { it.value.toList() },
            specialPrices = specialPrices.toList(),
            imageUri = selectedImageUris.firstOrNull(),
            imageUris = selectedImageUris
        )
    }

    fun saveDraftChanges() {
        if (isDraftSaving) {
            Log.d("DraftSave", "Save already in progress, ignoring request")
            return
        }

        val draftName = if (chaletName.isNotBlank()) {
            chaletName
        } else {
            draftItem.name
        }

        isDraftSaving = true
        uploadError = null

        coroutineScope.launch {
            try {
                Log.d("DraftSave", "Starting draft save process...")

                val imageUris = selectedImageUris.mapNotNull { uriString ->
                    try {
                        Uri.parse(uriString)
                    } catch (e: Exception) {
                        Log.w("DraftSave", "Invalid URI: $uriString", e)
                        null
                    }
                }

                val result = homestayRepository.saveDraft(
                    context = context,
                    draftName = draftName,
                    chaletDraft = getCurrentDraft(),
                    imageUri = null,
                    imageUris = imageUris
                )

                result.fold(
                    onSuccess = { updatedDraftId ->
                        Log.d("DraftSave", "Draft updated successfully: $updatedDraftId")
                        DraftManager.saveDraft(draftName, getCurrentDraft())
                        showSaveSuccess = true
                    },
                    onFailure = { exception ->
                        Log.e("DraftSave", "Draft update failed", exception)
                        uploadError = "Failed to save changes: ${exception.message}"
                    }
                )
            } catch (e: Exception) {
                Log.e("DraftSave", "Unexpected error saving draft", e)
                uploadError = "Error saving changes: ${e.message}"
            } finally {
                isDraftSaving = false
            }
        }
    }

    LaunchedEffect(draftItem) {
        ChaletDataManager.syncFiltersFromDraft(draftData)
        Log.d("AddChaletDraft", "Loaded draft with ${draftData.nearbyLocations.size} nearby location types")
        draftData.nearbyLocations.forEach { (type, locations) ->
            Log.d("AddChaletDraft", "Type '$type' has ${locations.size} locations")
        }
    }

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
                    Log.d("ChaletUpload", "Chalet data created: name=${chaletData.name}")

                    Log.d("ChaletUpload", "Calling homestayRepository.uploadChalet...")

                    val imageUris = selectedImageUris.mapNotNull { uriString ->
                        try {
                            Uri.parse(uriString)
                        } catch (e: Exception) {
                            Log.w("ChaletUpload", "Invalid URI: $uriString", e)
                            null
                        }
                    }

                    val result = homestayRepository.uploadChalet(
                        context = context,
                        chaletData = chaletData,
                        imageUris = imageUris
                    )
                    Log.d("ChaletUpload", "Upload result received")

                    result.fold(
                        onSuccess = { documentId ->
                            Log.d("ChaletUpload", "✅ SUCCESS! Document ID: $documentId")

                            coroutineScope.launch {
                                try {
                                    Log.d("ChaletUpload", "Deleting draft after successful upload: ${draftItem.id}")
                                    val deleteResult = homestayRepository.deleteDraft(draftItem.id)
                                    deleteResult.fold(
                                        onSuccess = {
                                            Log.d("ChaletUpload", "✅ Draft deleted successfully from Firebase")
                                            DraftManager.deleteDraft(draftItem.id)
                                            DraftManager.deleteDraft(draftItem.name)
                                        },
                                        onFailure = { exception ->
                                            Log.e("ChaletUpload", "Failed to delete draft from Firebase", exception)
                                            DraftManager.deleteDraft(draftItem.id)
                                            DraftManager.deleteDraft(draftItem.name)
                                        }
                                    )
                                } catch (e: Exception) {
                                    Log.e("ChaletUpload", "Error deleting draft", e)
                                    DraftManager.deleteDraft(draftItem.id)
                                    DraftManager.deleteDraft(draftItem.name)
                                }
                            }

                            NewTabDataManager.startFresh()
                            Log.d("ChaletUpload", "Cleared form data")

                            showSuccessDialog = true
                            Log.d("ChaletUpload", "Showing success dialog")
                        },
                        onFailure = { exception ->
                            Log.e("ChaletUpload", "❌ UPLOAD FAILED", exception)
                            val errorMessage = exception.message ?: "Unknown error"

                            when {
                                errorMessage.contains("Apply has been rejected") -> {
                                    uploadError = "The chalet detail need to be completed：\n${errorMessage.substringAfter("申请被自动拒绝: ")}"
                                    Log.d("ChaletUpload", "Auto-rejection: $uploadError")
                                }
                                errorMessage.contains("Permission denied") -> {
                                    uploadError = "No access,pls check your login status"
                                }
                                errorMessage.contains("Network") || errorMessage.contains("timeout") -> {
                                    uploadError = "Network error,pls try again later"
                                }
                                else -> {
                                    uploadError = "Upload failed：$errorMessage"
                                }
                            }
                        }
                    )
                } catch (e: Exception) {
                    Log.e("ChaletUpload", "💥 UNEXPECTED ERROR in coroutine", e)
                    uploadError = "System error：${e.message}"
                } finally {
                    isUploading = false
                    Log.d("ChaletUpload", "=== Upload process completed ===")
                }
            }
        } catch (e: Exception) {
            Log.e("ChaletUpload", "💥 VALIDATION ERROR", e)
            uploadError = "Validation failed：${e.message}"
            isUploading = false
        }
    }

    // SUCCESS AND ERROR DIALOGS
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                navController.popBackStack()
            },
            title = {
                Text("Submit successfully", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text("Your chalet has been submitted successfully and pending to approve!")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "• Chalet has been uploaded，User can view\n• You can found in [My chalet]\n• You can edit anytime",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        navController.popBackStack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("View my chalet", color = Color.White)
                }
            }
        )
    }

    if (showSaveSuccess) {
        AlertDialog(
            onDismissRequest = { showSaveSuccess = false },
            title = {
                Text("Draft Save!", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Your draft detailed has been recorded！")
            },
            confirmButton = {
                Button(
                    onClick = { showSaveSuccess = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("Confirm", color = Color.White)
                }
            }
        )
    }

    uploadError?.let { error ->
        AlertDialog(
            onDismissRequest = { uploadError = null },
            title = {
                Text(
                    if (error.contains("The detail should be complete")) "Need to complete detail" else "failed",
                    color = if (error.contains("The detail should be complete")) Color(0xFFFF9800) else Color.Red
                )
            },
            text = {
                Column {
                    Text(error)
                    if (error.contains("The detail should be complete")) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Please fix the issue, the detail has been keep , you just need to fix the error",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { uploadError = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (error.contains("The detail should be complete")) Color(0xFFFF9800) else Color.Red
                    )
                ) {
                    Text(
                        if (error.contains("The detail should be complete")) "Ok" else "Confirm",
                        color = Color.White
                    )
                }
            }
        )
    }

    fun navigateToFilters() {
        ChaletDataManager.updateDraftBasicInfo(
            chaletName, address, guestNo, price, rooms, bathrooms, description
        )
        ChaletDataManager.updateDraftCheckInOut(
            checkInHour, checkInPeriod, checkOutHour, checkOutPeriod
        )
        navController.navigate("add_filter")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header with ONLY Back button (removed Save Changes button)
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Start, // Changed from SpaceBetween to Start
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onBackToDrafts) {
                Text("← Back to Drafts")
            }
        }

        // Use SharedChaletFormContent with bottom buttons
        SharedChaletFormContent(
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
            onImageAdd = ::addImages,
            onImageRemove = ::removeImageAt,
            onNavigateToFilters = {
                val currentData = ChaletDraft(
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

                NewTabDataManager.saveCurrentData(currentData)

                ChaletDataManager.updateDraftBasicInfo(
                    chaletName, address, guestNo, price, rooms, bathrooms, description
                )
                ChaletDataManager.updateDraftCheckInOut(
                    checkInHour, checkInPeriod, checkOutHour, checkOutPeriod
                )

                Log.d("Navigation", "Saved complete data before filter navigation")
                Log.d("Navigation", "CheckIn: $checkInHour $checkInPeriod, CheckOut: $checkOutHour $checkOutPeriod")
                Log.d("Navigation", "Special Prices: ${specialPrices.toList()}")

                navController.navigate("add_filter")
            },
            // Pass the button functions to show them at the bottom
            onSaveChalet = {
                saveChaletData()
                           },
            onSaveDraft = {
                saveDraftChanges()
            },
            isDraft = true,
            hideBottomButtons = false, // Show the buttons at bottom
            isUploading = isUploading || isDraftSaving, // Disable when either operation is in progress
            validationState = validationState
        )
    }
}

@Composable
fun DraftItemCard(
    draft: DraftItem,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onRename: (String) -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf(draft.name) }
    var isRenaming by remember { mutableStateOf(false) }
    var renameError by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val homestayRepository = remember { HomestayRepository() }

    val displayName = remember(draft.name, draft.chaletData.chaletName) {
        when {
            draft.name.isNotBlank() -> draft.name
            draft.chaletData.chaletName.isNotBlank() -> draft.chaletData.chaletName
            else -> "Unnamed Draft"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Last modified: ${SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(draft.lastModified)}",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                    if (draft.chaletData.chaletName.isNotBlank() && draft.chaletData.chaletName != draft.name) {
                        Text(
                            text = "Chalet: ${draft.chaletData.chaletName}",
                            color = Color.DarkGray,
                            fontSize = 14.sp
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = {
                            newName = draft.name
                            showRenameDialog = true
                        },
                        enabled = !isRenaming
                    ) {
                        if (isRenaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Rename",
                                tint = Color.Gray
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = Color.Red
                        )
                    }
                }
            }

            // Show error message if any
            renameError?.let { error ->
                Text(
                    text = "Error: $error",
                    color = Color.Red,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isRenaming) {
                    showRenameDialog = false
                    renameError = null
                }
            },
            title = { Text("Rename Draft") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Draft Name") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isRenaming
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedName = newName.trim()
                        if (trimmedName.isEmpty()) {
                            renameError = "Name cannot be empty"
                            return@Button
                        }

                        if (trimmedName == draft.name) {
                            showRenameDialog = false
                            return@Button
                        }

                        isRenaming = true
                        renameError = null

                        coroutineScope.launch {
                            try {
                                Log.d("DraftRename", "Starting rename operation:")
                                Log.d("DraftRename", "  Current ID: ${draft.id}")
                                Log.d("DraftRename", "  Current name: ${draft.name}")
                                Log.d("DraftRename", "  New name: $trimmedName")

                                // Call Firebase rename operation
                                val result = homestayRepository.renameDraft(draft.id, trimmedName)

                                result.fold(
                                    onSuccess = {
                                        Log.d("DraftRename", "Firebase rename successful")

                                        // Update local DraftManager
                                        DraftManager.deleteDraft(draft.name)
                                        DraftManager.saveDraft(trimmedName, draft.chaletData)

                                        // Close dialog
                                        showRenameDialog = false
                                        renameError = null

                                        // Trigger parent refresh
                                        onRename(trimmedName)

                                        Log.d("DraftRename", "Rename operation completed successfully")
                                    },
                                    onFailure = { exception ->
                                        Log.e("DraftRename", "Firebase rename failed", exception)
                                        renameError = "Failed to rename: ${exception.message}"
                                    }
                                )
                            } catch (e: Exception) {
                                Log.e("DraftRename", "Unexpected error during rename", e)
                                renameError = "Error: ${e.message}"
                            } finally {
                                isRenaming = false
                            }
                        }
                    },
                    enabled = newName.trim().isNotBlank() && newName.trim() != draft.name && !isRenaming
                ) {
                    if (isRenaming) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text("Renaming...")
                        }
                    } else {
                        Text("Rename")
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        if (!isRenaming) {
                            showRenameDialog = false
                            renameError = null
                        }
                    },
                    enabled = !isRenaming
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun DraftListContent(
    scaffoldPadding: PaddingValues,
    onDraftSelected: (DraftItem) -> Unit,
    onDraftDeleted: (String) -> Unit
) {
    var drafts by remember { mutableStateOf<List<DraftItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }

    val coroutineScope = rememberCoroutineScope()
    val homestayRepository = remember { HomestayRepository() }

    // Function to refresh drafts
    fun refreshDrafts() {
        isLoading = true
        error = null

        coroutineScope.launch {
            try {
                Log.d("DraftList", "Refreshing drafts...")
                homestayRepository.getAdminDrafts().collect { result ->
                    result.fold(
                        onSuccess = { userDrafts ->
                            Log.d("DraftList", "Successfully loaded ${userDrafts.size} drafts")
                            userDrafts.forEach { draft ->
                                Log.d("DraftList", "Draft: ID=${draft.id}, Name='${draft.name}', ChaletName='${draft.chaletData.chaletName}'")
                            }
                            drafts = userDrafts
                            error = null
                        },
                        onFailure = { exception ->
                            Log.e("DraftList", "Loading error", exception)
                            error = when {
                                exception.message?.contains("PERMISSION_DENIED") == true ->
                                    "Permission denied. Please check your login status."
                                exception.message?.contains("UNAVAILABLE") == true ->
                                    "Service temporarily unavailable. Please try again later."
                                else -> "Failed to load drafts: ${exception.message}"
                            }
                        }
                    )
                    isLoading = false
                }
            } catch (e: Exception) {
                Log.e("DraftList", "Error loading user drafts", e)
                error = "Error loading drafts: ${e.message}"
                isLoading = false
            }
        }
    }

    // Initial load and refresh on trigger
    LaunchedEffect(refreshTrigger) {
        refreshDrafts()
    }

    Column(
        modifier = Modifier
            .padding(scaffoldPadding)
            .fillMaxSize()
            .background(Color(0xFFFFF0D0))
    ) {
        when {
            isLoading -> {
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
            }

            error != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = error!!,
                            color = Color.Red,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        Button(onClick = { refreshTrigger++ }) {
                            Text("Retry")
                        }
                    }
                }
            }

            drafts.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No drafts saved yet",
                        color = Color.Gray,
                        fontSize = 16.sp
                    )
                }
            }

            else -> {
                Text(
                    text = "My Saved Drafts (${drafts.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(16.dp)
                )

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    drafts.forEach { draft ->
                        DraftItemCard(
                            draft = draft,
                            onSelect = { onDraftSelected(draft) },
                            onDelete = {
                                coroutineScope.launch {
                                    try {
                                        val result = homestayRepository.deleteDraft(draft.id)
                                        result.fold(
                                            onSuccess = {
                                                DraftManager.deleteDraft(draft.id)
                                                Log.d("DraftList", "Draft deleted successfully: ${draft.id}")
                                                refreshTrigger++ // Refresh the list
                                            },
                                            onFailure = { exception ->
                                                Log.e("DraftList", "Failed to delete draft from Firebase", exception)
                                                // Still remove from local manager
                                                DraftManager.deleteDraft(draft.id)
                                                refreshTrigger++ // Refresh the list
                                            }
                                        )
                                    } catch (e: Exception) {
                                        Log.e("DraftList", "Failed to delete draft", e)
                                        // Still remove from local manager
                                        DraftManager.deleteDraft(draft.id)
                                        refreshTrigger++ // Refresh the list
                                    }
                                }
                                onDraftDeleted(draft.id)
                            },
                            onRename = { newName ->
                                Log.d("DraftList", "Rename callback triggered with new name: $newName")
                                // Force refresh the drafts list
                                refreshTrigger++
                            }
                        )
                    }
                }
            }
        }
    }
}
