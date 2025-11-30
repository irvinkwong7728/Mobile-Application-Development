package com.example.assignmenttest.AdminScreen

import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaletListPage(
    navController: NavController,
    showTopBar: Boolean = true,
    searchQuery: String = ""
) {
    var chalets by remember { mutableStateOf<List<ChaletData>>(emptyList()) }
    var allChalets by remember { mutableStateOf<List<ChaletData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val repository = remember { HomestayRepository() }

    LaunchedEffect(Unit) {
        Log.d("ChaletListPage", "=== Starting to load admin chalets ===")

        repository.getAdminChalets().collect { result ->
            result.fold(
                onSuccess = { chaletList ->
                    Log.d("ChaletListPage", "✅ Successfully loaded ${chaletList.size} chalets")
                    allChalets = chaletList
                    chalets = chaletList
                    isLoading = false
                },
                onFailure = { exception ->
                    Log.e("ChaletListPage", "❌ Failed to load chalets", exception)
                    errorMessage = when {
                        exception.message?.contains("network", ignoreCase = true) == true -> {
                            "Network error. Please check your connection."
                        }
                        exception.message?.contains("not logged in", ignoreCase = true) == true -> {
                            "Please log in to view your chalets."
                        }
                        exception.message?.contains("permission", ignoreCase = true) == true -> {
                            "Permission denied. Please check your login."
                        }
                        else -> "Failed to load chalets: ${exception.message}"
                    }
                    isLoading = false
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        navController.currentBackStackEntry
            ?.savedStateHandle
            ?.getLiveData<Boolean>("filters_updated")
            ?.observeForever { updated ->
                if (updated == true) {
                    Log.d("ChaletEdit", "Filter update detected!")

                    val currentFilters = ChaletDataManager.getFilterSelectedOptions()
                    val currentNearbyLocations = ChaletDataManager.nearbyLocations.mapValues { it.value.toList() }

                    Log.d("ChaletEdit", "从 ChaletDataManager 获取: ${currentFilters.size} filters and ${currentNearbyLocations.size} nearby locations")

                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.remove<Boolean>("filters_updated")

                    Log.d("ChaletEdit", "✅ Filters synchronized successfully")
                }
            }
    }

    LaunchedEffect(searchQuery, allChalets) {
        chalets = if (searchQuery.isBlank()) {
            allChalets
        } else {
            allChalets.filter { chalet ->
                chalet.name.contains(searchQuery, ignoreCase = true) ||
                        chalet.address.contains(searchQuery, ignoreCase = true)
            }
        }
        Log.d("ChaletListPage", "Search '$searchQuery': ${chalets.size} result")
    }

    // Rest of your existing code remains the same...
    if (showTopBar) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("My Chalets") },
                    navigationIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "Back",
                            tint = Color.Black,
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { navController.popBackStack() }
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFFFFE0A0),
                        titleContentColor = Color.Black,
                        navigationIconContentColor = Color.Black
                    )
                )
            },
            containerColor = Color(0xFFFFF0D0)
        ) { paddingValues ->
            ChaletListContent(
                chalets = chalets,
                paddingValues = paddingValues,
                navController = navController,
                isLoading = isLoading,
                errorMessage = errorMessage,
                searchQuery = searchQuery
            )
        }
    } else {
        ChaletListContent(
            chalets = chalets,
            paddingValues = PaddingValues(0.dp),
            navController = navController,
            isLoading = isLoading,
            errorMessage = errorMessage,
            searchQuery = searchQuery
        )
    }
}

@Composable
private fun ChaletListContent(
    chalets: List<ChaletData>,
    paddingValues: PaddingValues,
    navController: NavController,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    searchQuery: String = "",
    onChaletDeleted: (ChaletData) -> Unit = {}
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color(0xFFFFF0D0)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFFE0A0))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Loading your chalets...",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
            }
        }

        errorMessage != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color(0xFFFFF0D0)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_image_placeholder),
                        contentDescription = "Error",
                        tint = Color.Red,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Failed to load chalets",
                        fontSize = 18.sp,
                        color = Color.Red,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }
        }

        chalets.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color(0xFFFFF0D0)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_image_placeholder),
                        contentDescription = "No chalets",
                        tint = Color.Gray,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (searchQuery.isNotBlank()) {
                        Text(
                            text = "No chalets found for \"$searchQuery\"",
                            fontSize = 18.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Try searching with different keywords",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = "No chalets uploaded yet",
                            fontSize = 18.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Add your first chalet to get started",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }

        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color(0xFFFFF0D0))
            ) {
                if (searchQuery.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                    ) {
                        Text(
                            text = "Found ${chalets.size} chalet${if (chalets.size != 1) "s" else ""} for \"$searchQuery\"",
                            modifier = Modifier.padding(12.dp),
                            fontSize = 14.sp,
                            color = Color(0xFF1976D2),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    items(chalets) { chalet ->
                        ChaletCard(
                            chalet = chalet,
                            onViewClick = { chaletData ->
                                val actualId = when {
                                    chaletData.name.contains("Live Version") -> {
                                        chaletData.originalId ?: chaletData.id
                                    }
                                    else -> chaletData.id
                                }

                                Log.d("ChaletCardClick", "点击记录: ${chaletData.name}")
                                Log.d("ChaletCardClick", "原始ID: ${chaletData.id}")
                                Log.d("ChaletCardClick", "导航到: $actualId")

                                navController.navigate("chalet_detail/$actualId")
                            },
                            onDeleteClick = { deletedChalet ->
                                onChaletDeleted(deletedChalet)
                                Log.d("ChaletListContent", "Chalet deleted: ${deletedChalet.name}")
                            },
                            searchQuery = searchQuery
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChaletCard(
    chalet: ChaletData,
    onViewClick: (ChaletData) -> Unit = {},
    onDeleteClick: (ChaletData) -> Unit = {},
    searchQuery: String = ""
) {
    // State for long press delete dialog
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    val repository = remember { HomestayRepository() }
    val coroutineScope = rememberCoroutineScope()

    // Original color logic remains unchanged
    val (cardColor, statusColor, statusText) = when {
        chalet.updateStatus == UpdateStatus.PENDING -> {
            Triple(Color(0xFFFFF3E0), Color(0xFFFF9800), "Update Pending")
        }
        chalet.updateStatus == UpdateStatus.REJECTED -> {
            Triple(Color(0xFFFFEBEE), Color(0xFFF44336), "Update Rejected")
        }
        chalet.status == ChaletStatus.APPROVED -> {
            Triple(Color(0xFFE8F5E8), Color(0xFF4CAF50), "Live & Bookable")
        }
        chalet.status == ChaletStatus.PENDING -> {
            Triple(Color(0xFFFFF3E0), Color(0xFFFF9800), "Pending Approval")
        }
        chalet.status == ChaletStatus.REJECTED -> {
            Triple(Color(0xFFFFEBEE), Color(0xFFF44336), "Rejected")
        }
        else -> {
            Triple(Color(0xFFFDF6E3), Color.Gray, "Unknown")
        }
    }

    // Highlight search keywords function (unchanged)
    @Composable
    fun HighlightedText(
        text: String,
        searchQuery: String,
        normalStyle: TextStyle,
        highlightColor: Color = Color(0xFFFFEB3B)
    ) {
        if (searchQuery.isBlank()) {
            Text(text = text, style = normalStyle)
        } else {
            val index = text.indexOf(searchQuery, ignoreCase = true)
            if (index >= 0) {
                val beforeMatch = text.substring(0, index)
                val match = text.substring(index, index + searchQuery.length)
                val afterMatch = text.substring(index + searchQuery.length)

                Row {
                    Text(text = beforeMatch, style = normalStyle)
                    Text(
                        text = match,
                        style = normalStyle.copy(
                            background = highlightColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(text = afterMatch, style = normalStyle)
                }
            } else {
                Text(text = text, style = normalStyle)
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .combinedClickable(
                onClick = {
                    Log.d("ChaletCard", "点击 chalet: ${chalet.name}")
                    Log.d("ChaletCard", "Chalet ID: ${chalet.id}")
                    Log.d("ChaletCard", "Status: ${chalet.status}, UpdateStatus: ${chalet.updateStatus}")
                    onViewClick(chalet)
                },
                onLongClick = {
                    Log.d("ChaletCard", "长按删除 chalet: ${chalet.name}")
                    showDeleteDialog = true
                }
            ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFDF6E3)
        ),
        border = if (chalet.updateStatus != UpdateStatus.NONE) {
            BorderStroke(2.dp, statusColor.copy(alpha = 0.3f))
        } else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEFEFEF)),
                contentAlignment = Alignment.Center
            ) {
                val imageUrl = when {
                    chalet.imageUris.isNotEmpty() -> chalet.imageUris.first()
                    // 2. Check single imageUri field
                    !chalet.imageUri.isNullOrBlank() -> chalet.imageUri
                    // 3. Check legacy images field (if still exists)
                    chalet.images is String && chalet.images.isNotBlank() -> chalet.images
                    chalet.images is List<*> && (chalet.images as List<*>).isNotEmpty() -> {
                        (chalet.images as List<*>)[0]?.toString()
                    }
                    else -> null
                }

                Log.d("ChaletCard", "Image URL for ${chalet.name}: $imageUrl")
                Log.d("ChaletCard", "imageUris size: ${chalet.imageUris.size}")
                Log.d("ChaletCard", "imageUri: ${chalet.imageUri}")

                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Chalet Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = R.drawable.ic_image_placeholder),
                        error = painterResource(id = R.drawable.ic_image_placeholder),
                        onSuccess = {
                            Log.d("ChaletCard", "✅ Image loaded successfully: $imageUrl")
                        },
                        onError = { error ->
                            Log.e("ChaletCard", "❌ Failed to load image: $imageUrl")
                            Log.e("ChaletCard", "Error: ${error.result.throwable}")
                        }
                    )
                } else {
                    Log.d("ChaletCard", "No image available for ${chalet.name}")
                    Icon(
                        painter = painterResource(id = R.drawable.ic_image_placeholder),
                        contentDescription = "No Image",
                        tint = Color.Gray,
                        modifier = Modifier.size(40.dp)
                    )
                }

                if (chalet.updateStatus != UpdateStatus.NONE) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(
                                statusColor,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(4.dp)
                    ) {
                        Text(
                            text = when (chalet.updateStatus) {
                                UpdateStatus.PENDING -> "UPDATE"
                                UpdateStatus.REJECTED -> "REJECTED"
                                else -> ""
                            },
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Chalet name with highlighting (unchanged)
                val displayName = chalet.name.substringBefore(" (")
                HighlightedText(
                    text = displayName,
                    searchQuery = searchQuery,
                    normalStyle = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.Black
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (chalet.address.isNotBlank()) {
                    HighlightedText(
                        text = chalet.address,
                        searchQuery = searchQuery,
                        normalStyle = TextStyle(
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Status (unchanged)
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
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = statusText,
                        fontSize = 14.sp,
                        color = statusColor,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Price (unchanged)
                Text(
                    text = if (chalet.pricePerNight.isNotBlank()) {
                        "RM ${chalet.pricePerNight}/night"
                    } else {
                        "Price not set"
                    },
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Action hint with long press instruction
                Text(
                    text = when {
                        chalet.updateStatus == UpdateStatus.REJECTED -> "Tap to fix • Long press to delete"
                        chalet.updateStatus == UpdateStatus.PENDING -> "Tap to view • Long press to delete"
                        chalet.status == ChaletStatus.REJECTED -> "Tap to fix • Long press to delete"
                        chalet.status == ChaletStatus.APPROVED -> "Tap to view • Long press to delete"
                        else -> "Tap to view • Long press to delete"
                    },
                    fontSize = 10.sp,
                    color = Color.Gray.copy(alpha = 0.7f),
                    fontStyle = FontStyle.Italic
                )

                if (!chalet.originalChaletId.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Updates: ${chalet.originalChaletId}",
                        fontSize = 9.sp,
                        color = Color.Gray.copy(alpha = 0.5f),
                        fontStyle = FontStyle.Italic
                    )
                }
            }
        }
    }

    // Long Press Delete Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) {
                    showDeleteDialog = false
                    deleteError = null
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Warning",
                    tint = Color.Red,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    "Delete Chalet",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text("Are you sure you want to delete \"${chalet.name}\"?")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "This action cannot be undone.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontStyle = FontStyle.Italic
                    )

                    deleteError?.let { error ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFFFEBEE)
                            )
                        ) {
                            Text(
                                text = error,
                                color = Color.Red,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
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
                                Log.d("ChaletCardDelete", "Starting delete process for chalet: ${chalet.id}")

                                repository.deleteChalet(chalet.id).fold(
                                    onSuccess = {
                                        Log.d("ChaletCardDelete", "✅ Firebase deletion successful")
                                        ChaletDataManager.deleteChalet(chalet.id)
                                        Log.d("ChaletCardDelete", "✅ Local deletion successful")

                                        showDeleteDialog = false
                                        onDeleteClick(chalet) // Notify parent about deletion
                                    },
                                    onFailure = { exception ->
                                        Log.e("ChaletCardDelete", "❌ Firebase deletion failed", exception)
                                        deleteError = when {
                                            exception.message?.contains("network", ignoreCase = true) == true -> {
                                                "Network error. Please check your connection."
                                            }
                                            exception.message?.contains("permission", ignoreCase = true) == true -> {
                                                "Permission denied. Please check your login."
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
                                Log.e("ChaletCardDelete", "💥 Unexpected error during deletion", e)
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

