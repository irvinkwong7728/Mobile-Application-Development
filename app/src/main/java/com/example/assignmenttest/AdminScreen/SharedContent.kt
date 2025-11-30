package com.example.assignmenttest.AdminScreen

import android.app.DatePickerDialog
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.assignmenttest.Data.BedItem
import com.example.assignmenttest.Data.ChaletDataManager.getCurrentDraft
import com.example.assignmenttest.Data.NewTabDataManager
import com.example.assignmenttest.Data.ValidationState
import com.example.assignmenttest.R
import java.util.Calendar


@Composable
fun ChaletFormActionButtons(
    isDraft: Boolean,
    isUploading: Boolean,
    onSaveChalet: () -> Unit,
    onSaveDraft: (() -> Unit)? = null,
    chaletName: String,
    address: String,
    price: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isDraft && onSaveDraft != null) {
            OutlinedButton(
                onClick = onSaveDraft,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                enabled = !isUploading
            ) {
                if (isUploading) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.Black
                        )
                        Text("Saving...", color = Color.Black)
                    }
                } else {
                    Text("Save Changes", color = Color.Black)
                }
            }
        }
        // For new chalet mode, show "Save Draft" if provided
        else if (!isDraft && onSaveDraft != null) {
            OutlinedButton(
                onClick = onSaveDraft,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                enabled = !isUploading
            ) {
                if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.Black
                    )
                } else {
                    Text("Save Draft", color = Color.Black)
                }
            }
        }

        Button(
            onClick = onSaveChalet,
            modifier = if (isDraft || onSaveDraft != null) Modifier.weight(1f) else Modifier,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE0A0)),
            enabled = chaletName.isNotBlank() && address.isNotBlank() && price.isNotBlank() && !isUploading
        ) {
            if (isUploading) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.Black
                    )
                    Text("Uploading...", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            } else {
                Text("Save Chalet", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ValidatedChaletTextField component for consistent text field styling
@Composable
fun ValidatedChaletTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorMessage: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    isAddress: Boolean = false,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = leadingIcon,
        modifier = modifier
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester)
                else Modifier
            )
            .height(if (isAddress) 80.dp else 56.dp),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = if (errorMessage != null) Color.Red else Color.Black,
            unfocusedBorderColor = if (errorMessage != null) Color.Red else Color.DarkGray,
            cursorColor = Color.Black
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) },
            onDone = { focusManager.clearFocus() }
        ),
        singleLine = !isAddress,
        maxLines = if (isAddress) 2 else 1,
        isError = errorMessage != null
    )

    errorMessage?.let { error ->
        Text(
            text = error,
            color = Color.Red,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
        )
    }
}

// 2. FIX SharedChaletFormContent - ADD MISSING PARAMETERS
@Composable
fun SharedChaletFormContent(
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
    selectedImageUris: List<String> = emptyList(),
    onImageAdd: (() -> Unit)? = null,
    onImageRemove: ((Int) -> Unit)? = null,
    onNavigateToFilters: () -> Unit,
    validationState: ValidationState = ValidationState(),
    onSaveChalet: (() -> Unit)? = null,
    onSaveDraft: (() -> Unit)? = null,
    isDraft: Boolean = false,
    hideBottomButtons: Boolean = false,
    isUploading: Boolean = false
) {
    val chaletNameFocusRequester = remember { FocusRequester() }

    // Auto focus on chalet name field when composable loads
    LaunchedEffect(Unit) {
        chaletNameFocusRequester.requestFocus()
    }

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

        ValidatedChaletTextField(
            value = chaletName,
            onValueChange = onChaletNameChange,
            label = "Chalet Name",
            errorMessage = validationState.chaletNameError,
            focusRequester = chaletNameFocusRequester,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        ValidatedChaletTextField(
            value = address,
            onValueChange = onAddressChange,
            label = "Address",
            errorMessage = validationState.addressError,
            isAddress = true,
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
            onPriceChange,
            label = "Price / night",
            errorMessage = validationState.priceError,
            leadingIcon = { Text("RM", fontWeight = FontWeight.Bold) },
            keyboardType = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        SpecialPricingSection(specialPrices = specialPrices)

        Spacer(modifier = Modifier.height(16.dp))

        BedsSection(bedList = bedList, bedTypes = bedTypes)

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text("Description") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Black,
                unfocusedBorderColor = Color.DarkGray,
                cursorColor = Color.Black
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        CheckInOutSection(
            checkInHour = checkInHour,
            onCheckInHourChange = onCheckInHourChange,
            checkInPeriod = checkInPeriod,
            onCheckInPeriodChange = onCheckInPeriodChange,
            checkOutHour = checkOutHour,
            onCheckOutHourChange = onCheckOutHourChange,
            checkOutPeriod = checkOutPeriod,
            onCheckOutPeriodChange = onCheckOutPeriodChange,
            onTimeChange = {
                val currentData = getCurrentDraft()
                NewTabDataManager.saveCurrentData(currentData)
                Log.d("CheckInOut", "Time changed - saved data")
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onNavigateToFilters,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE0A0))
        ) {
            Text("Select filter", color = Color.Black)
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (onImageAdd != null && onImageRemove != null) {
            MultipleImageUploadSection(
                selectedImageUris = selectedImageUris,
                onImageAdd = onImageAdd,
                onImageRemove = onImageRemove,
                maxImages = 5
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        // ADD BOTTOM BUTTONS IF NOT HIDDEN
        if (!hideBottomButtons && (onSaveChalet != null || onSaveDraft != null)) {
            ChaletFormActionButtons(
                isDraft = isDraft,
                isUploading = isUploading,
                onSaveChalet = onSaveChalet ?: {},
                onSaveDraft = onSaveDraft,
                chaletName = chaletName,
                address = address,
                price = price
            )
        }
    }
}

@Composable
fun SpecialPricingSection(specialPrices: SnapshotStateList<Pair<String, String>>) {
    val context = LocalContext.current

    Text("Special Pricing", fontWeight = FontWeight.Bold, color = Color.Black)
    Spacer(modifier = Modifier.height(8.dp))

    specialPrices.forEachIndexed { index, (date, specialPrice) ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    val calendar = Calendar.getInstance()
                    val today = Calendar.getInstance()
                    val year = calendar.get(Calendar.YEAR)
                    val month = calendar.get(Calendar.MONTH)
                    val day = calendar.get(Calendar.DAY_OF_MONTH)

                    val datePickerDialog = DatePickerDialog(
                        context,
                        android.R.style.Theme_DeviceDefault_Dialog, // Use system theme
                        { _, pickedYear, pickedMonth, pickedDay ->
                            val newDate = "$pickedDay/${pickedMonth + 1}/$pickedYear"
                            specialPrices[index] = newDate to specialPrice
                        },
                        year, month, day
                    )

                    // Disable past dates
                    datePickerDialog.datePicker.minDate = today.timeInMillis
                    datePickerDialog.show()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFFFF8E1), // Light cream background
                    contentColor = Color.Black
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color(0xFFFFE0A0)
                )
            ) {
                Text(
                    if (date.isEmpty()) "Select Date" else date,
                    color = Color.Black
                )
            }

            OutlinedTextField(
                value = specialPrice,
                onValueChange = { newPrice ->
                    specialPrices[index] = date to newPrice
                },
                label = { Text("Price (RM)") },
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Black,
                    unfocusedBorderColor = Color.DarkGray,
                    cursorColor = Color.Black
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            OutlinedButton(
                onClick = { specialPrices.removeAt(index) },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFFFE4E1), // Light red background
                    contentColor = Color(0xFFD32F2F)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color(0xFFD32F2F)
                )
            ) {
                Text("X", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    Button(
        onClick = { specialPrices.add("" to "") },
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE0A0))
    ) {
        Text("Add Date", color = Color.Black)
    }
}

@Composable
fun BedsSection(
    bedList: SnapshotStateList<BedItem>,
    bedTypes: List<String>
) {
    Text("Beds", fontWeight = FontWeight.Bold, color = Color.Black)
    Spacer(modifier = Modifier.height(8.dp))

    bedList.forEachIndexed { index, item ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = item.qty,
                onValueChange = { newQty ->
                    bedList[index] = item.copy(qty = newQty)
                },
                label = { Text("Qty") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Black,
                    unfocusedBorderColor = Color.DarkGray,
                    cursorColor = Color.Black
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            DropdownSelector(
                selected = item.type,
                options = bedTypes,
                onSelect = { selectedType ->
                    bedList[index] = item.copy(type = selectedType)
                },
                modifier = Modifier.weight(2f)
            )
            OutlinedButton(
                onClick = { if (bedList.size > 1) bedList.removeAt(index) },
                enabled = bedList.size > 1
            ) {
                Text("Remove")
            }
        }
    }

    OutlinedButton(onClick = { bedList.add(BedItem("1", "Single")) }) {
        Text("Add Bed Type")
    }
}

@Composable
fun CheckInOutSection(
    checkInHour: String,
    onCheckInHourChange: (String) -> Unit,
    checkInPeriod: String,
    onCheckInPeriodChange: (String) -> Unit,
    checkOutHour: String,
    onCheckOutHourChange: (String) -> Unit,
    checkOutPeriod: String,
    onCheckOutPeriodChange: (String) -> Unit,
    onTimeChange: () -> Unit = {}
) {
    Text("Check-in / Check-out Time", fontWeight = FontWeight.Bold, color = Color.Black)

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Check-in", fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownTimeSelector(
                    selected = checkInHour,
                    onSelect = { newHour ->
                        onCheckInHourChange(newHour)
                        onTimeChange()
                    }
                )
                DropdownAmPmSelector(
                    selected = checkInPeriod,
                    onSelect = { newPeriod ->
                        onCheckInPeriodChange(newPeriod)
                        onTimeChange()
                    }
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Check-out", fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownTimeSelector(
                    selected = checkOutHour,
                    onSelect = { newHour ->
                        onCheckOutHourChange(newHour)
                        onTimeChange()
                    }
                )
                DropdownAmPmSelector(
                    selected = checkOutPeriod,
                    onSelect = { newPeriod ->
                        onCheckOutPeriodChange(newPeriod)
                        onTimeChange()
                    }
                )
            }
        }
    }
}

@Composable
fun ImageUploadSection(
    selectedImageUri: Uri?,
    existingImageUrl: String? = null,
    onImageSelect: () -> Unit
) {
    Text("Photo:", fontWeight = FontWeight.Bold)
    Spacer(modifier = Modifier.height(8.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFEFEFEF))
            .clickable { onImageSelect() },
        contentAlignment = Alignment.Center
    ) {
        val imageToDisplay = when {
            selectedImageUri != null -> selectedImageUri.toString()
            existingImageUrl != null -> existingImageUrl
            else -> null
        }

        if (imageToDisplay != null) {
            Log.d("ImageUploadSection", "Displaying image: $imageToDisplay")

            AsyncImage(
                model = imageToDisplay,
                contentDescription = "Selected Image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.ic_image_placeholder),
                error = painterResource(id = R.drawable.ic_image_placeholder),
                onSuccess = {
                    Log.d("ImageUploadSection", "✅ Image loaded successfully: $imageToDisplay")
                },
                onError = { error ->
                    Log.e("ImageUploadSection", "❌ Failed to load image: $imageToDisplay")
                    Log.e("ImageUploadSection", "Error details: ${error.result.throwable}")
                },
                onLoading = {
                    Log.d("ImageUploadSection", "⏳ Loading image: $imageToDisplay")
                }
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_image_placeholder),
                    contentDescription = "Upload",
                    tint = Color.Gray,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Tap to upload photo", color = Color.Gray)
            }
        }
    }
}

@Composable
fun MultipleImageUploadSection(
    selectedImageUris: List<String>,
    existingImageUrls: List<String> = emptyList(),
    onImageAdd: () -> Unit,
    onImageRemove: (Int) -> Unit,
    maxImages: Int = 5
) {
    val allImages = (selectedImageUris + existingImageUrls).distinct()

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Photos (${allImages.size}/$maxImages):",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            if (allImages.size < maxImages) {
                OutlinedButton(
                    onClick = onImageAdd,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(height = 36.dp, width = 100.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = "Add Photo",
                        modifier = Modifier.size(16.dp),
                        tint = Color.Black
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", color = Color.Black, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (allImages.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEFEFEF))
                    .clickable { if (allImages.size < maxImages) onImageAdd() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_image_placeholder),
                        contentDescription = "Upload Photos",
                        tint = Color.Gray,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Tap to add photos",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                    Text(
                        "Up to $maxImages photos",
                        color = Color.Gray.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            // Image grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height((140 * ((allImages.size + 1) / 2)).dp)
            ) {
                itemsIndexed(allImages) { index, imageUri ->
                    ImageItem(
                        imageUri = imageUri,
                        index = index,
                        onRemove = { onImageRemove(index) },
                        isPrimary = index == 0
                    )
                }

                // Add button as grid item if under limit
                if (allImages.size < maxImages) {
                    item {
                        AddImageButton(onClick = onImageAdd)
                    }
                }
            }
        }

        if (allImages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (allImages.size == 1) {
                    "First photo will be your main listing photo"
                } else {
                    "First photo is your main listing photo • Drag to reorder"
                },
                color = Color.Gray,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ImageItem(
    imageUri: String,
    index: Int,
    onRemove: () -> Unit,
    isPrimary: Boolean = false
) {
    Box(
        modifier = Modifier
            .aspectRatio(1.1f)
            .clip(RoundedCornerShape(8.dp))
    ) {
        AsyncImage(
            model = imageUri,
            contentDescription = "Property Image ${index + 1}",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.ic_image_placeholder),
            error = painterResource(id = R.drawable.ic_image_placeholder),
            onError = { error ->
                Log.e("ImageItem", "Failed to load image: $imageUri", error.result.throwable)
            }
        )

        // Primary badge
        if (isPrimary) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .background(
                        Color.Black.copy(alpha = 0.7f),
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    "Main",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Remove button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .background(
                    Color.Red.copy(alpha = 0.8f),
                    CircleShape
                )
                .clickable { onRemove() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_close),
                contentDescription = "Remove Image",
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
        }

        if (!isPrimary) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(20.dp)
                    .background(
                        Color.Black.copy(alpha = 0.6f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${index + 1}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AddImageButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1.1f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF0F0F0))
            .clickable { onClick() }
            .border(
                1.dp,
                Color.Gray.copy(alpha = 0.3f),
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(id = R.drawable.ic_add),
                contentDescription = "Add Photo",
                tint = Color.Gray,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Add Photo",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}