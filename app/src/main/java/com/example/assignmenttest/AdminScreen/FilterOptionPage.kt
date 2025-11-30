

package com.example.assignmenttest.AdminScreen

import android.util.Log
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import com.example.assignmenttest.Data.ChaletDataManager
import com.example.assignmenttest.Data.*
import com.example.assignmenttest.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterOptionsPage(navController: NavController) {
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showSaveSuccess by remember { mutableStateOf(false) }
    var isInitialized by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // Initialize filters from draft
    LaunchedEffect(Unit) {
        if (!isInitialized) {
            val currentDraft = NewTabDataManager.getCurrentData()
            ChaletDataManager.syncFiltersFromDraft(currentDraft)
            isInitialized = true
        }
    }

    // Handle back press to save filters automatically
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

            // Save to NewTabDataManager
            val currentData = NewTabDataManager.getCurrentData()
            val updatedData = currentData.copy(
                filters = currentFilters,
                nearbyLocations = currentNearbyLocations
            )
            NewTabDataManager.saveCurrentData(updatedData)

            Log.d("FilterOptions", "✅ Saved complete draft with filters to NewTabDataManager")

            // Set the update flag
            navController.currentBackStackEntry
                ?.savedStateHandle
                ?.set("filters_updated", true)

            Log.d("FilterOptions", "✅ Set filters_updated flag")

            navController.popBackStack()
        }
    )

    fun saveFilters() {
        if (isSaving) return

        isSaving = true
        saveError = null

        coroutineScope.launch {
            try {
                Log.d("FilterSave", "=== Starting filter save process ===")

                val currentFilters = ChaletDataManager.getFilterSelectedOptions().toMap()
                val currentNearbyLocations = ChaletDataManager.nearbyLocations.mapValues { it.value.toList() }

                Log.d("FilterSave", "Saving ${currentFilters.size} filters")
                Log.d("FilterSave", "Saving ${currentNearbyLocations.size} nearby location categories")

                // Save to NewTabDataManager
                val currentData = NewTabDataManager.getCurrentData()
                val updatedData = currentData.copy(
                    filters = currentFilters,
                    nearbyLocations = currentNearbyLocations
                )
                NewTabDataManager.saveCurrentData(updatedData)

                // Set the update flag
                navController.currentBackStackEntry
                    ?.savedStateHandle
                    ?.set("filters_updated", true)

                Log.d("FilterSave", "✅ Filter save completed successfully")

                showSaveSuccess = true

                // Auto-navigate back after short delay
                delay(1000)
                showSaveSuccess = false
                navController.popBackStack()

            } catch (e: Exception) {
                Log.e("FilterSave", "❌ Filter save failed", e)
                saveError = "Failed to save filters: ${e.message}"
            } finally {
                isSaving = false
            }
        }
    }

    // Main UI with fixed bottom save button
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF0D0))
    ) {
        // Main content
        Scaffold(
            modifier = Modifier.background(Color(0xFFFFE0A0)),
            containerColor = Color(0xFFFFF0D0),
            topBar = {
                TopAppBar(
                    title = { Text("Filter Options") },
                    navigationIcon = {
                        IconButton(onClick = {
                            // Manual save and navigate back
                            saveFilters()
                        }) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_back),
                                contentDescription = "Back",
                                tint = Color.Black
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                ChaletDataManager.clearAllFilters()
                                val currentFilters = ChaletDataManager.getFilterSelectedOptions().toMap()
                                val currentNearbyLocations = ChaletDataManager.nearbyLocations.mapValues { it.value.toList() }
                                val currentData = NewTabDataManager.getCurrentData()
                                val updatedData = currentData.copy(
                                    filters = currentFilters,
                                    nearbyLocations = currentNearbyLocations
                                )
                                NewTabDataManager.saveCurrentData(updatedData)
                            }
                        ) {
                            Text(
                                "Clear All",
                                color = Color.Black,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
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
            FilterPageContent(
                paddingValues = PaddingValues(
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + 80.dp // Space for bottom button
                )
            )
        }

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
                // Show filter count
                val filterCount = ChaletDataManager.getFilterSelectedOptions().count { it.value }
                val nearbyLocationCount = ChaletDataManager.nearbyLocations.values.sumOf { it.size }

                if (filterCount > 0 || nearbyLocationCount > 0) {
                    Text(
                        text = "✓ $filterCount filters selected" +
                                if (nearbyLocationCount > 0) " • $nearbyLocationCount locations" else "",
                        fontSize = 12.sp,
                        color = Color(0xFF4CAF50),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Button(
                    onClick = { saveFilters() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = !isSaving,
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
                                "Saving Filters...",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            "Save & Apply Filters",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Success Dialog
    if (showSaveSuccess) {
        AlertDialog(
            onDismissRequest = {
                showSaveSuccess = false
                navController.popBackStack()
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Filters Saved!")
                }
            },
            text = { Text("Your filter preferences have been applied successfully.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveSuccess = false
                        navController.popBackStack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE0A0))
                ) {
                    Text("OK", color = Color.Black)
                }
            }
        )
    }

    // Error Dialog
    saveError?.let { error ->
        AlertDialog(
            onDismissRequest = { saveError = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color.Red
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Error")
                }
            },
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
}

@Composable
fun FilterPageContent(paddingValues: PaddingValues) {
    val nearbyOptions = listOf(
        "Hiking Trails", "Shopping & Markets", "Water Sports", "Historical Landmarks",
        "Nightlife", "Local Food Spots", "Gas Station", "Public Transport"
    )

    val timeOptions = listOf("5 min", "10 min", "15 min", "30 min")

    val selectedOptions = ChaletDataManager.getFilterSelectedOptions()
    var locationUpdateCounter by remember { mutableStateOf(0) }

    fun saveFiltersToCurrentDraft() {
        val currentDraft = NewTabDataManager.getCurrentData()
        val currentFilters = ChaletDataManager.getFilterSelectedOptions().toMap()
        val currentNearbyLocations = ChaletDataManager.nearbyLocations.mapValues { it.value.toList() }
        val updatedDraft = currentDraft.copy(
            filters = currentFilters,
            nearbyLocations = currentNearbyLocations
        )
        NewTabDataManager.saveCurrentData(updatedDraft)
        locationUpdateCounter++
    }

    Column(
        modifier = Modifier
            .padding(paddingValues)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp, horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Environment & Surroundings", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        OptionGroup(
            options = listOf(
                "Beachfront",
                "Forest / Nature Retreat",
                "Mountain View",
                "Lakefront",
                "Countryside",
                "Island Getaway"
            ),
            selected = selectedOptions,
            onSelectionChange = { option, isSelected ->
                ChaletDataManager.updateFilterSelection(option, isSelected)
                saveFiltersToCurrentDraft()
            }
        )

        Text("Nearby", fontWeight = FontWeight.Bold, fontSize = 20.sp)

        OptionGroup(
            options = nearbyOptions,
            selected = selectedOptions,
            onSelectionChange = { option, isSelected ->
                ChaletDataManager.updateFilterSelection(option, isSelected)
                saveFiltersToCurrentDraft()
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        nearbyOptions.forEach { nearbyType ->
            if (selectedOptions[nearbyType] == true) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0D0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = nearbyType,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.DarkGray
                            )

                            OutlinedButton(
                                onClick = {
                                    ChaletDataManager.addLocation(nearbyType)
                                    saveFiltersToCurrentDraft()
                                },
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFF6B4423)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF6B4423))
                            ) {
                                Text("+ Add Location", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val currentLocations = ChaletDataManager.getLocationsForType(nearbyType)

                        currentLocations.forEachIndexed { index, location ->
                            var localName by remember(nearbyType, index, location.name, locationUpdateCounter) {
                                mutableStateOf(location.name)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                if (currentLocations.size > 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Location #${index + 1}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.DarkGray
                                        )

                                        IconButton(
                                            onClick = {
                                                ChaletDataManager.removeLocation(nearbyType, index)
                                                saveFiltersToCurrentDraft()
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Clear,
                                                contentDescription = "Remove Location",
                                                modifier = Modifier.size(18.dp),
                                                tint = Color.Gray
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                OutlinedTextField(
                                    value = localName,
                                    onValueChange = { newName ->
                                        localName = newName
                                        ChaletDataManager.updateLocationName(nearbyType, index, newName)
                                    },
                                    label = { Text("Location Name") },
                                    placeholder = {
                                        when (nearbyType) {
                                            "Hiking Trails" -> Text("e.g., Bukit Tabur Trail, Broga Hill")
                                            "Shopping & Markets" -> Text("e.g., Central Market, Petaling Street")
                                            "Water Sports" -> Text("e.g., Sunway Lagoon, Port Dickson Marina")
                                            "Historical Landmarks" -> Text("e.g., Batu Caves, Sultan Abdul Samad Building")
                                            "Nightlife" -> Text("e.g., Changkat Bukit Bintang, TREC KL")
                                            "Local Food Spots" -> Text("e.g., Jalan Alor Food Street, SS2 Wantan Mee")
                                            "Gas Station" -> Text("e.g., Petronas KLCC, Shell Station")
                                            "Public Transport" -> Text("e.g., KLCC LRT Station, KL Sentral")
                                            else -> Text("Enter specific location name")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF6B4423),
                                        unfocusedBorderColor = Color.Gray,
                                        cursorColor = Color(0xFF6B4423),
                                        focusedLabelColor = Color(0xFF6B4423),
                                        unfocusedLabelColor = Color.Gray
                                    )
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    "Distance & Travel Time:",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.DarkGray
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    var expandedCarTime by remember { mutableStateOf(false) }
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedButton(
                                            onClick = { expandedCarTime = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp),
                                            contentPadding = PaddingValues(8.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = Color.Black
                                            )
                                        ) {
                                            Text(
                                                "🚗 ${location.carTime}",
                                                fontSize = 13.sp
                                            )
                                            Icon(
                                                Icons.Default.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = expandedCarTime,
                                            onDismissRequest = { expandedCarTime = false }
                                        ) {
                                            timeOptions.forEach { time ->
                                                DropdownMenuItem(
                                                    text = { Text(time, fontSize = 14.sp) },
                                                    onClick = {
                                                        ChaletDataManager.updateLocationCarTime(nearbyType, index, time)
                                                        expandedCarTime = false
                                                        saveFiltersToCurrentDraft()
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    var expandedWalkingTime by remember { mutableStateOf(false) }
                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedButton(
                                            onClick = { expandedWalkingTime = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp),
                                            contentPadding = PaddingValues(8.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = Color.Black
                                            )
                                        ) {
                                            Text(
                                                "🚶 ${location.walkTime}",
                                                fontSize = 13.sp
                                            )
                                            Icon(
                                                Icons.Default.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = expandedWalkingTime,
                                            onDismissRequest = { expandedWalkingTime = false }
                                        ) {
                                            timeOptions.forEach { time ->
                                                DropdownMenuItem(
                                                    text = { Text(time, fontSize = 14.sp) },
                                                    onClick = {
                                                        ChaletDataManager.updateLocationWalkTime(nearbyType, index, time)
                                                        expandedWalkingTime = false
                                                        saveFiltersToCurrentDraft()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (index != currentLocations.size - 1) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(Color.LightGray)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Text("Amenities", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        OptionGroup(
            options = listOf(
                "Swimming Pool", "Free Parking",
                "BBQ Facilities", "Kitchen Access",
                "Pet Friendly", "Jacuzzi / Hot Tub",
                "Free WIFI", "No Smoking",
                "Gym", "Beachfront",
                "Air Conditioning"
            ),
            selected = selectedOptions,
            onSelectionChange = { option, isSelected ->
                ChaletDataManager.updateFilterSelection(option, isSelected)
                saveFiltersToCurrentDraft()
            }
        )

        Text("Stay Type & Experience", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        OptionGroup(
            options = listOf(
                "Family Friendly",
                "Romantic Staycation",
                "Solo Retreat",
                "Group Getaway",
                "Luxury Escape",
                "Budget Friendly"
            ),
            selected = selectedOptions,
            onSelectionChange = { option, isSelected ->
                ChaletDataManager.updateFilterSelection(option, isSelected)
                saveFiltersToCurrentDraft()
            }
        )

        Text("Booking Flexibility", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        OptionGroup(
            options = listOf(
                "Last-Minute Changes",
                "No-Refund Policy",
                "Free Date Change",
                "Free Cancellation"
            ),
            selected = selectedOptions,
            onSelectionChange = { option, isSelected ->
                ChaletDataManager.updateFilterSelection(option, isSelected)
                saveFiltersToCurrentDraft()
            }
        )

        // Extra spacing at bottom to account for fixed save button
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun OptionGroup(
    options: List<String>,
    selected: MutableMap<String, Boolean>,
    onSelectionChange: (String, Boolean) -> Unit = { _, _ -> }
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.chunked(2).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                rowOptions.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Checkbox(
                            checked = selected[option] ?: false,
                            onCheckedChange = { isChecked ->
                                selected[option] = isChecked
                                onSelectionChange(option, isChecked)
                            }
                        )
                        Text(option, fontSize = 16.sp)
                    }
                }
                if (rowOptions.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

fun NavController.navigateToFilterOptions() {
    navigate("filter_options")
}
