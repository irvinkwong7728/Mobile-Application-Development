package com.example.assignmenttest.Data

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.assignmenttest.Repository.*
import android.content.Context
import android.net.Uri
import com.google.firebase.firestore.FieldValue
import java.util.UUID
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.text.set

// ============ Chalet 主数据 ============
// Updated ChaletData class to handle both local and Firebase formats
data class ChaletData(
    val id: String = "",
    val name: String = "",
    val address: String = "",
    val maxGuests: String = "",
    val rooms: String = "",
    val bathrooms: String = "",
    val pricePerNight: String = "",
    val specialPrices: List<Pair<String, String>> = emptyList(),
    val beds: List<BedItem> = emptyList(),
    val description: String = "",
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val filters: Map<String, Any> = emptyMap(), // Changed to Any to handle both Boolean and String
    val amenities: List<String> = emptyList(),
    val nearbyTimes: Map<String, String> = emptyMap(),
    val nearbyLocations: Map<String, List<NearbyLocation>> = emptyMap(),

    // Handle both single image (local) and multiple images (Firebase)
    val imageUri: String? = null, // For local single image
    val images: Any? = null, // For Firebase - can be String or List<String>

    val imageUris: List<String> = emptyList(),
    val status: ChaletStatus = ChaletStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val rejectionReason: String? = null,
    val originalStatus: ChaletStatus? = null,
    val updateStatus: UpdateStatus = UpdateStatus.NONE,
    val updateRejectionReason: String? = null,
    val originalChaletId: String? = null,
    val dataSource: String? = null,
    val originalId: String? = null,
) {
    fun getAllImageUrls(): List<String> {
        val allImages = mutableListOf<String>()

        // From imageUris list
        allImages.addAll(imageUris.filter { it.isNotBlank() })

        // From Firebase images field
        when (images) {
            is String -> if (images.isNotBlank()) allImages.add(images)
            is List<*> -> {
                images.filterIsInstance<String>()
                    .filter { it.isNotBlank() }
                    .let { allImages.addAll(it) }
            }
        }

        // From deprecated imageUri for backward compatibility
        imageUri?.let { if (it.isNotBlank()) allImages.add(it) }

        return allImages.distinct()
    }

    // Get the primary/first image URL
    fun getPrimaryImageUrl(): String? = getAllImageUrls().firstOrNull()

    // Check if has any images
    fun hasImages(): Boolean = getAllImageUrls().isNotEmpty()

    // Get image count
    fun getImageCount(): Int = getAllImageUrls().size

    // Get image at specific index
    fun getImageAt(index: Int): String? = getAllImageUrls().getOrNull(index)

    fun getImageUrl(): String? {
        return when {
            !imageUri.isNullOrBlank() -> imageUri
            images is String && images.isNotBlank() -> images
            images is List<*> && images.isNotEmpty() -> images[0]?.toString()
            else -> null
        }
    }

    // Helper function to check if a filter is selected (handles both Boolean and String)
    fun isFilterSelected(filterKey: String): Boolean {
        return when (val value = filters[filterKey]) {
            is Boolean -> value
            is String -> value == "true"
            else -> false
        }
    }

    fun getSelectedFilters(category: List<String>): Map<String, Boolean> {
        return filters.filter { (key, value) ->
            val isSelected = when (value) {
                is Boolean -> value
                is String -> value == "true"
                else -> false
            }
            isSelected && category.contains(key)
        }.mapValues { true }
    }

    fun getSelectedFilterCount(): Int {
        return filters.count { (_, value) ->
            when (value) {
                is Boolean -> value
                is String -> value == "true"
                else -> false
            }
        }
    }
}

    // Helper function to get selected filters by category


data class NearbyLocation(
    val name: String = "",
    val carTime: String = "5 min",
    val walkTime: String = "15 min"
)

enum class ChaletStatus {
    PENDING,
    APPROVED,
    REJECTED
}

enum class UpdateStatus {
    NONE,           // No update in progress
    PENDING,        // Update pending approval
    APPROVED,       // Update approved
    REJECTED        // Update rejected
}

data class BedItem(val qty: String, val type: String)

// ============ Draft 数据（临时存储） ============
data class ChaletDraft(
    val chaletName: String = "",
    val address: String = "",
    val guestNo: String = "2",
    val price: String = "",
    val rooms: String = "",
    val location: String = "",
    val bathrooms: String = "",
    val description: String = "",
    val bedList: List<BedItem> = listOf(BedItem("1", "Queen")),
    val checkInHour: String = "2:00",
    val checkInPeriod: String = "PM",
    val checkOutHour: String = "12:00",
    val checkOutPeriod: String = "PM",
    val filters: Map<String, Boolean> = emptyMap(),
    val amenities: List<String> = emptyList(),
    val nearbyLocations: Map<String, List<NearbyLocation>> = emptyMap(),
    val specialPrices: List<Pair<String, String>> = emptyList(),
    val imageUri: String? = null,
    val imageUris: List<String> = emptyList(),
){
    fun getAllImageUris(): List<String> {
        val allUris = mutableListOf<String>()

        // Add from imageUris list (multiple images)
        allUris.addAll(imageUris.filter { it.isNotBlank() })

        // Add from imageUri (single image, backward compatibility)
        imageUri?.let { uri ->
            if (uri.isNotBlank() && !allUris.contains(uri)) {
                allUris.add(uri)
            }
        }

        // Return deduplicated list
        return allUris.distinct()
    }

    // Helper to check if has any images
    fun hasImages(): Boolean = getAllImageUris().isNotEmpty()

    // Get first image for thumbnail
    fun getFirstImageUri(): String? = getAllImageUris().firstOrNull()
}

object ChaletDataManager {
    private val chalets = mutableListOf<ChaletData>()
    private var currentDraft = mutableStateOf(ChaletDraft())
    private val nearbyOptions = listOf(
        "Hiking Trails", "Shopping & Markets", "Water Sports", "Historical Landmarks",
        "Nightlife", "Local Food Spots", "Gas Station", "Public Transport"
    )
    private val filterSelectedOptions = mutableStateMapOf<String, Boolean>()
    // 改用结构化数据
    val nearbyLocations = mutableStateMapOf<String, MutableList<NearbyLocation>>()

    private fun getCurrentUserId(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    private val firestore = Firebase.firestore

    // Add these methods to your ChaletDataManager class

    // For managing amenities as a separate list
    private val selectedAmenities = mutableListOf<String>()

    // Get selected amenities as a list (for database storage as array)

    // ============ Filter Management ============
    fun getFilterSelectedOptions(): MutableMap<String, Boolean> = filterSelectedOptions

    fun getFilterNearbyLocations(): Map<String, List<NearbyLocation>> {
        return nearbyLocations.mapValues { it.value.toList() }
    }
    fun updateFilterSelection(option: String, isSelected: Boolean) {
        filterSelectedOptions[option] = isSelected

        // Only manage nearby locations for actual nearby options
        if (nearbyOptions.contains(option)) {
            if (!isSelected) {
                // 清除该类型的所有地点
                nearbyLocations.remove(option)
            } else {
                // 选中时自动添加第一个地点（如果没有的话）
                if (!nearbyLocations.containsKey(option)) {
                    nearbyLocations[option] = mutableListOf(NearbyLocation())
                }
            }
        }
        saveFiltersToDraft()
    }

    fun addChalet(chalet: ChaletData): String {
        // Use the provided ID (from Firebase) or generate one
        val id = if (chalet.id.isNotBlank()) chalet.id else "chalet_${System.currentTimeMillis()}"
        val chaletWithId = chalet.copy(id = id)

        // Remove any existing chalet with same ID first
        chalets.removeAll { it.id == id }

        // Add the chalet
        chalets.add(chaletWithId)

        Log.d("ChaletDataManager", "Added chalet with ID: $id, status: ${chaletWithId.status}")

        // Run auto-approval only if status is PENDING
        if (chaletWithId.status == ChaletStatus.PENDING) {
            runAutoApproval(chaletWithId)
        }

        // Clear draft only if this is a new chalet (not loaded from Firebase)
        if (chalet.dataSource != "firebase") {
            clearDraft()
        }

        return id
    }

    // FIX 6: Improve the auto-approval process
    private fun runAutoApproval(chalet: ChaletData) {
        if (chalet.status != ChaletStatus.PENDING) {
            return
        }

        try {
            Log.d("AutoApproval", "Starting review for chalet: ${chalet.name}")

            val validationResult = AdminValidationRules.validateForApproval(chalet)

            if (validationResult.isValid) {
                // Passed validation, auto-approve
                val approvedChalet = chalet.copy(
                    status = ChaletStatus.APPROVED,
                    rejectionReason = null
                )

                // Update local data
                val index = chalets.indexOfFirst { it.id == chalet.id }
                if (index != -1) {
                    chalets[index] = approvedChalet
                    Log.d("AutoApproval", "✅ Auto-approved: ${chalet.name}")

                    // IMPORTANT: Also update Firebase synchronously
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val updateResult = updateChaletStatus(chalet.id, ChaletStatus.APPROVED, null)
                            updateResult.fold(
                                onSuccess = {
                                    Log.d("AutoApproval", "✅ Firebase status updated successfully for: ${chalet.name}")
                                },
                                onFailure = { error ->
                                    Log.e("AutoApproval", "❌ Failed to update Firebase status for: ${chalet.name}", error)
                                    // Revert local status if Firebase update failed
                                    val revertIndex = chalets.indexOfFirst { it.id == chalet.id }
                                    if (revertIndex != -1) {
                                        chalets[revertIndex] = chalet // Revert to original
                                    }
                                }
                            )
                        } catch (e: Exception) {
                            Log.e("AutoApproval", "❌ Exception updating Firebase status", e)
                        }
                    }
                }
            } else {
                // Validation failed, set as REJECTED with reasons
                val rejectionReasons = buildString {
                    appendLine("Your chalet application has been rejected for the following reasons:")
                    appendLine()
                    validationResult.errors.forEachIndexed { index, error ->
                        appendLine("${index + 1}. $error")
                    }
                    if (validationResult.warnings.isNotEmpty()) {
                        appendLine()
                        appendLine("Recommendations for improvement:")
                        validationResult.warnings.forEachIndexed { index, warning ->
                            appendLine("• $warning")
                        }
                    }
                    appendLine()
                    appendLine("Please make the necessary corrections and resubmit your application.")
                }

                val rejectedChalet = chalet.copy(
                    status = ChaletStatus.REJECTED,
                    rejectionReason = rejectionReasons
                )

                // Update local data
                val index = chalets.indexOfFirst { it.id == chalet.id }
                if (index != -1) {
                    chalets[index] = rejectedChalet
                    Log.w("AutoApproval", "❌ Validation failed, rejected - ${chalet.name}")

                    // IMPORTANT: Also update Firebase
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            updateChaletStatus(chalet.id, ChaletStatus.REJECTED, rejectionReasons)
                            Log.d("AutoApproval", "✅ Firebase rejection status updated for: ${chalet.name}")
                        } catch (e: Exception) {
                            Log.e("AutoApproval", "❌ Failed to update Firebase rejection status", e)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("AutoApproval", "Error during approval process: ${chalet.name}", e)
        }
    }


    // ============ Nearby Location Management ============
    fun addLocation(type: String) {
        if (!nearbyLocations.containsKey(type)) {
            nearbyLocations[type] = mutableListOf()
        }
        nearbyLocations[type]?.add(NearbyLocation())
        saveFiltersToDraft()
    }

    fun removeLocation(type: String, index: Int) {
        nearbyLocations[type]?.let { locations ->
            if (index in 0 until locations.size) {
                locations.removeAt(index)
                if (locations.isEmpty()) {
                    nearbyLocations.remove(type)
                    filterSelectedOptions[type] = false // 如果没有地点了，取消选择
                }
                saveFiltersToDraft()
            }
        }
    }

    fun updateLocationName(type: String, index: Int, name: String) {
        nearbyLocations[type]?.let { locations ->
            if (index in 0 until locations.size) {
                locations[index] = locations[index].copy(name = name)
                saveFiltersToDraft()
            }
        }
    }

    fun updateLocationCarTime(type: String, index: Int, time: String) {
        nearbyLocations[type]?.let { locations ->
            if (index in 0 until locations.size) {
                locations[index] = locations[index].copy(carTime = time)
                saveFiltersToDraft()
            }
        }
    }

    fun updateLocationWalkTime(type: String, index: Int, time: String) {
        nearbyLocations[type]?.let { locations ->
            if (index in 0 until locations.size) {
                locations[index] = locations[index].copy(walkTime = time)
                saveFiltersToDraft()
            }
        }
    }

    fun getLocationsForType(type: String): List<NearbyLocation> {
        return nearbyLocations[type] ?: emptyList()
    }

    fun getLocationCount(type: String): Int {
        return nearbyLocations[type]?.size ?: 0
    }

    fun clearAllFilters() {
        filterSelectedOptions.clear()
        selectedAmenities.clear()
        nearbyLocations.clear()
        saveFiltersToDraft()
    }

    fun saveFiltersToDraft() {
        val nearbyData = nearbyLocations.mapValues { (_, locations) ->
            locations.toList() // 转换为不可变列表
        }

        currentDraft.value = currentDraft.value.copy(
            filters = filterSelectedOptions.toMap(),
            amenities = selectedAmenities.toList(),
            nearbyLocations = nearbyData
        )
    }

    fun syncFiltersFromDraft(draft: ChaletDraft) {
        clearAllFilters()

        filterSelectedOptions.putAll(draft.filters)

        selectedAmenities.clear()
        selectedAmenities.addAll(draft.amenities)

        draft.nearbyLocations.forEach { (type, locations) ->
            nearbyLocations[type] = locations.toMutableList()
        }
    }

    fun initializeFiltersFromDraft() {
        val draft = currentDraft.value
        syncFiltersFromDraft(draft)
    }

    fun getCurrentFilterSelections(): Map<String, Boolean> = filterSelectedOptions.toMap()

    fun hasAnyDraftData(): Boolean {
        val draft = currentDraft.value
        return draft.chaletName.isNotBlank() ||
                draft.address.isNotBlank() ||
                draft.price.isNotBlank() ||
                draft.rooms.isNotBlank() ||
                draft.bathrooms.isNotBlank() ||
                draft.description.isNotBlank() ||
                draft.bedList.size > 1 ||
                (draft.bedList.isNotEmpty() && draft.bedList[0] != BedItem("1", "Queen")) ||
                draft.checkInHour != "2:00" ||
                draft.checkInPeriod != "PM" ||
                draft.checkOutHour != "12:00" ||
                draft.checkOutPeriod != "PM" ||
                draft.filters.isNotEmpty() ||
                draft.nearbyLocations.isNotEmpty() ||
                draft.specialPrices.isNotEmpty() ||
                draft.imageUri != null
    }

    // ============ Chalet Management ============
    fun getAllChalets(): List<ChaletData> = chalets.toList()

    fun getChaletById(id: String): ChaletData? {
        return chalets.find { it.id == id }
    }

    fun updateChalet(updatedChalet: ChaletData) {
        val index = chalets.indexOfFirst { it.id == updatedChalet.id }
        if (index != -1) {
            chalets[index] = updatedChalet
            if (updatedChalet.status == ChaletStatus.PENDING) {
                runAutoApproval(updatedChalet)
            }
        }
    }

    fun deleteChalet(id: String) {
        chalets.removeAll { it.id == id }
    }


    // ============ Draft Management ============
    fun resetToNewChaletState() {
        clearDraft()
        clearAllFilters()
        NewTabDataManager.resetToDefault()
    }

    fun clearDraft() {
        currentDraft.value = ChaletDraft()
        clearAllFilters()
    }

    fun clearEverything() {
        clearDraft()
        clearAllFilters()
        NewTabDataManager.clearData()
    }

    fun getCurrentDraft(): ChaletDraft = currentDraft.value

    fun updateDraft(draft: ChaletDraft) {
        currentDraft.value = draft
        syncFiltersFromDraft(draft)
    }

    fun updateDraftBasicInfo(
        chaletName: String,
        address: String,
        guestNo: String,
        price: String,
        rooms: String,
        bathrooms: String,
        description: String
    ) {
        currentDraft.value = currentDraft.value.copy(
            chaletName = chaletName,
            address = address,
            guestNo = guestNo,
            price = price,
            rooms = rooms,
            bathrooms = bathrooms,
            description = description
        )
    }

    fun updateDraftBeds(bedList: List<BedItem>) {
        currentDraft.value = currentDraft.value.copy(bedList = bedList)
    }

    fun updateDraftCheckInOut(
        checkInHour: String,
        checkInPeriod: String,
        checkOutHour: String,
        checkOutPeriod: String
    ) {
        currentDraft.value = currentDraft.value.copy(
            checkInHour = checkInHour,
            checkInPeriod = checkInPeriod,
            checkOutHour = checkOutHour,
            checkOutPeriod = checkOutPeriod
        )
    }

    fun convertDraftToChalet(draft: ChaletDraft = currentDraft.value): ChaletData {
        return ChaletData(
            name = draft.chaletName,
            address = draft.address,
            maxGuests = draft.guestNo,
            rooms = draft.rooms,
            bathrooms = draft.bathrooms,
            pricePerNight = draft.price,
            specialPrices = draft.specialPrices,
            beds = draft.bedList,
            description = draft.description,
            checkInTime = "${draft.checkInHour} ${draft.checkInPeriod}",
            checkOutTime = "${draft.checkOutHour} ${draft.checkOutPeriod}",
            filters = draft.filters,
            amenities = draft.amenities, // Add this line
            nearbyLocations = draft.nearbyLocations,
            imageUris = draft.getAllImageUris(),
            status = ChaletStatus.PENDING
        )
    }
    fun addImageToDraft(imageUri: String) {
        val currentImages = currentDraft.value.getAllImageUris().toMutableList()
        if (!currentImages.contains(imageUri) && currentImages.size < 5) {
            currentImages.add(imageUri)
            currentDraft.value = currentDraft.value.copy(
                imageUris = currentImages
            )
        }
    }

    fun removeImageFromDraft(index: Int) {
        val currentImages = currentDraft.value.getAllImageUris().toMutableList()
        if (index in 0 until currentImages.size) {
            currentImages.removeAt(index)
            currentDraft.value = currentDraft.value.copy(
                imageUris = currentImages
            )
        }
    }

    fun updateDraftImages(imageUris: List<String>) {
        val limitedImages = imageUris.take(5) // Enforce 5 image limit
        currentDraft.value = currentDraft.value.copy(
            imageUris = limitedImages
        )
    }

    fun getDraftImageCount(): Int {
        return currentDraft.value.getAllImageUris().size
    }

    fun canAddMoreImages(): Boolean {
        return getDraftImageCount() < 5
    }

    fun getAvailableImageSlots(): Int {
        return maxOf(0, 5 - getDraftImageCount())
    }
    fun List<String>.toUriList(): List<Uri> {
        return this.mapNotNull { uriString ->
            try {
                Uri.parse(uriString)
            } catch (e: Exception) {
                Log.w("ImageConversion", "Failed to convert string to Uri: $uriString", e)
                null
            }
        }
    }

    fun List<Uri>.toStringList(): List<String> {
        return this.map { it.toString() }
    }
    // Update your HomestayRepository method to include rejectionReason parameter
    suspend fun updateChaletStatus(
        chaletId: String,
        status: ChaletStatus,
        rejectionReason: String? = null
    ): Result<Unit> {
        return try {
            val userId = getCurrentUserId()
            if (userId == null) {
                Log.e("HomestayRepository", "User not logged in")
                return Result.failure(Exception("User not logged in"))
            }

            Log.d("HomestayRepository", "Updating chalet status: $chaletId -> $status")

            val updateData = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to System.currentTimeMillis()
            )

            // Handle rejection reason
            if (rejectionReason != null) {
                updateData["rejectionReason"] = rejectionReason
            } else if (status == ChaletStatus.APPROVED) {
                // Clear rejection reason when approving
                updateData["rejectionReason"] = FieldValue.delete()
            }

            firestore.collection("chaletCard")
                .document(chaletId)
                .update(updateData)
                .await()

            Log.d("HomestayRepository", "✅ Successfully updated chalet status in Firebase")
            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("HomestayRepository", "❌ Failed to update chalet status", e)
            Result.failure(e)
        }
    }

    fun getSelectedAmenities(): List<String> {
        return selectedAmenities.toList()
    }

    fun updateAmenitySelection(amenity: String, isSelected: Boolean) {
        if (isSelected) {
            if (!selectedAmenities.contains(amenity)) {
                selectedAmenities.add(amenity)
            }
        } else {
            selectedAmenities.remove(amenity)
        }
        saveFiltersToDraft()
    }

    fun clearAllAmenities() {
        selectedAmenities.clear()
    }

    fun syncAmenitiesFromDraft(draft: ChaletDraft) {
        selectedAmenities.clear()
        draft.amenities?.let { amenitiesList ->
            selectedAmenities.addAll(amenitiesList)
        }
    }
}

data class ApprovalStats(
    val total: Int,
    val approved: Int,
    val pending: Int,
    val rejected: Int
)



// ============ Draft Manager ============
data class DraftItem(
    val id: String = "",
    val name: String = "",
    val lastModified: Long = 0L,
    val chaletData: ChaletDraft = ChaletDraft()
)

// Updated DraftManager section for ChaletDataManager.kt

object DraftManager {
    private val userDrafts = mutableListOf<DraftItem>()
    private val drafts = mutableMapOf<String, DraftItem>()
    private var draftCounter = 1
    private val homestayRepository = HomestayRepository()

    fun getUserDrafts(): List<DraftItem> {
        return userDrafts.toList()
    }

    fun clearUserDrafts() {
        userDrafts.clear()
    }

    fun setUserDrafts(drafts: List<DraftItem>) {
        userDrafts.clear()
        userDrafts.addAll(drafts)
    }


    fun saveDraft(name: String, draft: ChaletDraft) {
        val existingIndex = userDrafts.indexOfFirst { it.name == name }
        val draftItem = DraftItem(
            id = if (existingIndex >= 0) userDrafts[existingIndex].id else UUID.randomUUID().toString(),
            name = name,
            lastModified = System.currentTimeMillis(),
            chaletData = draft
        )

        if (existingIndex >= 0) {
            userDrafts[existingIndex] = draftItem
        } else {
            userDrafts.add(draftItem)
        }
    }

    fun loadDraft(draftId: String): ChaletDraft? {
        return userDrafts.find { it.id == draftId }?.chaletData
    }

    fun deleteDraft(draftId: String) {
        userDrafts.removeAll { it.id == draftId }
    }

    fun getNextDraftName(): String {
        val existingNames = drafts.values.map { it.name }.toSet()
        var name = "Draft $draftCounter"
        while (existingNames.contains(name)) {
            draftCounter++
            name = "Draft $draftCounter"
        }
        return name
    }

    fun renameDraft(draftId: String, newName: String,context: Context) {
        drafts[draftId]?.let { oldDraft ->
            drafts[draftId] = oldDraft.copy(
                name = newName,
                lastModified = System.currentTimeMillis()
            )

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    homestayRepository.saveDraft(
                        context = context,
                        draftName = newName,
                        chaletDraft = oldDraft.chaletData,
                        imageUri = null // or pass the existing imageUri if available
                    )                } catch (e: Exception) {
                    Log.e("DraftManager", "Failed to rename draft in Firebase", e)
                }
            }
        }
    }

    // Updated to only sync user-specific drafts
    fun syncFromFirebase(firebaseDrafts: List<Pair<String, ChaletDraft>>) {
        // Clear local drafts
        drafts.clear()

        // From Firebase data create local drafts
        firebaseDrafts.forEachIndexed { index, (draftName, chaletDraft) ->
            val draftId = "draft_${System.currentTimeMillis()}_$index"
            drafts[draftId] = DraftItem(
                id = draftId,
                name = draftName,
                chaletData = chaletDraft,
                lastModified = System.currentTimeMillis() // Firebase doesn't store time, use current time
            )
        }

        Log.d("DraftManager", "Synced ${drafts.size} user-specific drafts from Firebase")
    }

    // Load user-specific drafts on app start or login
    suspend fun loadUserDraftsFromFirebase(): Result<Unit> {
        return try {
            val repository = HomestayRepository()
            val result = repository.loadAllDrafts()

            result.fold(
                onSuccess = { draftsWithNames ->
                    val draftItems = draftsWithNames.mapIndexed { index, (name, chaletDraft) ->
                        DraftItem(
                            id = "draft_$index",
                            name = name,
                            lastModified = System.currentTimeMillis(),
                            chaletData = chaletDraft
                        )
                    }
                    setUserDrafts(draftItems)
                    Result.success(Unit)
                },
                onFailure = { exception ->
                    Result.failure(exception)
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    // Clear all drafts (e.g., on logout)
    fun clearAllDrafts() {
        drafts.clear()
        draftCounter = 1
        Log.d("DraftManager", "Cleared all local drafts")
    }
}

// Add these validation functions to your AddChaletPage.kt file

// Validation data class to hold error states


data class ValidationState(
    val chaletNameError: String? = null,
    val addressError: String? = null,
    val guestNoError: String? = null,
    val priceError: String? = null,
    val roomsError: String? = null,
    val bathroomsError: String? = null,
    val bedListError: String? = null,
    val isValid: Boolean = false
)

// Validation functions
object ChaletValidation {

    fun validateChaletName(name: String): String? {
        return when {
            name.isBlank() -> "Chalet name is required"
            else -> null
        }
    }

    fun validatePrice(price: String): String? {
        return when {
            price.isBlank() -> "Price is required"
            !price.matches(Regex("^\\d+(\\.\\d{1,2})?$")) -> "Please enter a valid number"
            else -> {
                val priceValue = price.toDoubleOrNull()
                when {
                    priceValue == null -> "Please enter a valid number"
                    priceValue <= 0 -> "Price must be greater than 0"
                    else -> null
                }
            }
        }
    }

    fun validateGuestNumber(guestNo: String): String? {
        return when {
            guestNo.isBlank() -> "Maximum guests is required"
            !guestNo.matches(Regex("^\\d+$")) -> "Please enter a valid number"
            else -> {
                val number = guestNo.toIntOrNull()
                when {
                    number == null -> "Please enter a valid number"
                    number <= 0 -> "Must be greater than 0"
                    else -> null
                }
            }
        }
    }

    fun validateRooms(rooms: String): String? {
        return when {
            rooms.isBlank() -> "Number of rooms is required"
            !rooms.matches(Regex("^\\d+$")) -> "Please enter a valid number"
            else -> {
                val number = rooms.toIntOrNull()
                when {
                    number == null -> "Please enter a valid number"
                    number <= 0 -> "Must be greater than 0"
                    else -> null
                }
            }
        }
    }

    fun validateBathrooms(bathrooms: String): String? {
        return when {
            bathrooms.isBlank() -> "Number of bathrooms is required"
            !bathrooms.matches(Regex("^\\d+(\\.5)?$")) -> "Please enter a valid number (e.g., 2 or 2.5)"
            else -> {
                val number = bathrooms.toDoubleOrNull()
                when {
                    number == null -> "Please enter a valid number"
                    number <= 0 -> "Must be greater than 0"
                    else -> null
                }
            }
        }
    }

    fun validateAddress(address: String): String? {
        return when {
            address.isBlank() -> "Address is required"
            else -> null
        }
    }

    fun validateBedList(bedList: List<BedItem>): String? {
        if (bedList.isEmpty()) {
            return "At least one bed type is required"
        }

        bedList.forEachIndexed { index, bed ->
            val qty = bed.qty.toIntOrNull()
            when {
                bed.qty.isBlank() -> return "Bed quantity is required for item ${index + 1}"
                qty == null -> return "Please enter a valid quantity for bed item ${index + 1}"
                qty <= 0 -> return "Bed quantity must be greater than 0 for item ${index + 1}"
                qty > 20 -> return "Bed quantity cannot exceed 20 for item ${index + 1}"
            }
        }

        return null
    }

    fun validateSpecialPrices(specialPrices: List<Pair<String, String>>): String? {
        specialPrices.forEachIndexed { index, (date, price) ->
            if (date.isNotBlank() && price.isBlank()) {
                return "Price is required for special date ${index + 1}"
            }
            if (date.isBlank() && price.isNotBlank()) {
                return "Date is required for special price ${index + 1}"
            }
            if (price.isNotBlank()) {
                val priceValue = price.toDoubleOrNull()
                when {
                    priceValue == null -> return "Invalid price format for special date ${index + 1}"
                    priceValue <= 0 -> return "Special price must be greater than RM 0 for date ${index + 1}"
                }
            }
        }
        return null
    }

    fun validateAllFields(
        chaletName: String,
        address: String,
        guestNo: String,
        price: String,
        rooms: String,
        bathrooms: String,
        bedList: List<BedItem>,
        specialPrices: List<Pair<String, String>> = emptyList()
    ): ValidationState {
        val chaletNameError = validateChaletName(chaletName)
        val addressError = validateAddress(address)
        val guestNoError = validateGuestNumber(guestNo)
        val priceError = validatePrice(price)
        val roomsError = validateRooms(rooms)
        val bathroomsError = validateBathrooms(bathrooms)
        val bedListError = validateBedList(bedList)
        val specialPricesError = validateSpecialPrices(specialPrices)

        val isValid = listOf(
            chaletNameError, addressError, guestNoError, priceError,
            roomsError, bathroomsError, bedListError, specialPricesError
        ).all { it == null }

        return ValidationState(
            chaletNameError = chaletNameError,
            addressError = addressError,
            guestNoError = guestNoError,
            priceError = priceError,
            roomsError = roomsError,
            bathroomsError = bathroomsError,
            bedListError = bedListError,
            isValid = isValid
        )
    }
}

object AdminValidationRules {

    data class ValidationResult(
        val isValid: Boolean,
        val errors: List<String> = emptyList(),
        val warnings: List<String> = emptyList()
    )

    fun validateForApproval(chalet: ChaletData,isUpdate : Boolean = false): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // Basic field validation
        if (chalet.name.isBlank()) {
            errors.add("Chalet name is required")
        } else if (chalet.name.length < 3) {
            errors.add("Chalet name must be at least 3 characters")
        } else if (chalet.name.length > 50) {
            errors.add("Chalet name must not exceed 50 characters")
        }

        if (chalet.address.isBlank()) {
            errors.add("Address is required")
        } else if (chalet.address.length < 10) {
            warnings.add("Address seems too short for a complete address")
        }

        // Price validation - more stringent for admin approval
        val price = chalet.pricePerNight.toDoubleOrNull()
        when {
            price == null -> errors.add("Invalid price format")
            price < 30.0 -> errors.add("Minimum price is RM 30 per night")
            price > 3000.0 -> warnings.add("Price seems unusually high (RM ${price})")
            price < 50.0 -> warnings.add("Price below RM 50 may not be profitable")
        }

        // Guest capacity validation
        val guests = chalet.maxGuests.toIntOrNull()
        when {
            guests == null -> errors.add("Invalid guest number format")
            guests < 1 -> errors.add("Must accommodate at least 1 guest")
            guests > 20 -> warnings.add("Large capacity (${guests} guests) - verify safety compliance")
            guests < 2 -> warnings.add("Single occupancy may limit bookings")
        }

        // Room validation
        val rooms = chalet.rooms.toIntOrNull()
        when {
            rooms == null -> errors.add("Invalid room number format")
            rooms < 1 -> errors.add("Must have at least 1 room")
            rooms > 10 -> warnings.add("Large property (${rooms} rooms) - verify management capability")
        }

        // Bathroom validation
        val bathrooms = chalet.bathrooms.toIntOrNull()
        when {
            bathrooms == null -> errors.add("Invalid bathroom number format")
            bathrooms < 1 -> errors.add("Must have at least 1 bathroom")
            guests != null && rooms != null && bathrooms != null -> {
                val guestToBathroomRatio = guests.toDouble() / bathrooms
                if (guestToBathroomRatio > 4) {
                    warnings.add("Consider more bathrooms for ${guests} guests (current: ${bathrooms})")
                }
            }
        }

        // Bed validation
        if (chalet.beds.isEmpty()) {
            errors.add("At least one bed type must be specified")
        } else {
            var totalBedCapacity = 0
            chalet.beds.forEach { bed ->
                val qty = bed.qty.toIntOrNull()
                if (qty == null || qty < 1) {
                    errors.add("Invalid bed quantity for ${bed.type}")
                } else {
                    val bedCapacity = when (bed.type.lowercase()) {
                        "single" -> qty * 1
                        "double", "queen", "king" -> qty * 2
                        "bunk bed" -> qty * 2
                        "mixed" -> qty * 1.5 // Average estimate
                        else -> qty * 2 // Default estimate
                    }
                    totalBedCapacity += bedCapacity.toInt()
                }
            }

            if (guests != null && totalBedCapacity < guests) {
                errors.add("Bed capacity ($totalBedCapacity) insufficient for max guests ($guests)")
            }
        }

        if (isUpdate) {
            // Check total images (existing images in chaletData)
            if (chalet.imageUris.isEmpty()) {
                errors.add("At least one image is required")
            }
        } else {
            // For new submissions, check if images are provided
            if (chalet.imageUris.isEmpty()) {
                errors.add("At least one image is required")
            }
        }
        // Description validation
        if (chalet.description.isBlank()) {
            warnings.add("No description provided - guests prefer detailed information")
        } else if (chalet.description.length < 50) {
            warnings.add("Description is quite short - consider adding more details")
        }

        // Check-in/Check-out time validation
        if (chalet.checkInTime.isBlank() || chalet.checkOutTime.isBlank()) {
            errors.add("Check-in and check-out times must be specified")
        }

        // Special pricing validation
        chalet.specialPrices.forEach { (date, specialPrice) ->
            val spPrice = specialPrice.toDoubleOrNull()
            if (spPrice == null) {
                errors.add("Invalid special price format for date: $date")
            } else if (spPrice < 30.0) {
                errors.add("Special price for $date cannot be below RM 30")
            }
        }

        // Amenity validation
        val amenityCount = chalet.getSelectedFilterCount()
        if (amenityCount == 0) {
            warnings.add("No amenities selected - consider adding some to attract guests")
        }

        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
}
object SaveChaletValidation {

    data class BasicValidationResult(
        val isValid: Boolean,
        val errors: Map<String, String> = emptyMap()
    )

    fun validateForSaving(
        chaletName: String,
        address: String,
        guestNo: String,
        price: String,
        rooms: String,
        bathrooms: String,
        bedList: List<BedItem>,
        specialPrices: List<Pair<String, String>> = emptyList(),
        imageUri: String? = null,
        imageUris: List<String> = emptyList(),
        checkInTime: String = "",
        checkOutTime: String = ""
    ): BasicValidationResult {
        val errors = mutableMapOf<String, String>()

        // 基础必填验证
        if (chaletName.isBlank()) {
            errors["chaletName"] = "Chalet name cannot be empty"
        }

        if (address.isBlank()) {
            errors["address"] = "Address cannot be empty"
        }

        // FIXED: 图片验证逻辑
        val allImages = mutableListOf<String>()

        // 从 imageUris 列表添加非空图片
        allImages.addAll(imageUris.filter { it.isNotBlank() })

        // 从单个 imageUri 添加非空图片（向后兼容）
        imageUri?.let {
            if (it.isNotBlank() && !allImages.contains(it)) {
                allImages.add(it)
            }
        }

        val uniqueImages = allImages.distinct()

        Log.d("ImageValidation", "=== Image Validation Debug ===")
        Log.d("ImageValidation", "imageUri: $imageUri")
        Log.d("ImageValidation", "imageUris: $imageUris")
        Log.d("ImageValidation", "allImages: $allImages")
        Log.d("ImageValidation", "uniqueImages: $uniqueImages")
        Log.d("ImageValidation", "uniqueImages.size: ${uniqueImages.size}")

        when {
            uniqueImages.isEmpty() -> {
                errors["images"] = "Please upload at least one property image"
                Log.e("ImageValidation", "No images found - validation failed")
            }
            uniqueImages.size > 5 -> {
                errors["images"] = "Maximum 5 images allowed"
                Log.e("ImageValidation", "Too many images: ${uniqueImages.size}")
            }
            else -> {
                Log.d("ImageValidation", "✅ Image validation passed with ${uniqueImages.size} images")
            }
        }

        // 数字格式和非负验证
        val guestNum = guestNo.toIntOrNull()
        when {
            guestNo.isBlank() -> errors["guestNo"] = "Guest number cannot be empty"
            guestNum == null -> errors["guestNo"] = "Please enter a valid number"
            guestNum <= 0 -> errors["guestNo"] = "Guest number must be greater than 0"
        }

        val priceNum = price.toDoubleOrNull()
        when {
            price.isBlank() -> errors["price"] = "Price cannot be empty"
            priceNum == null -> errors["price"] = "Please enter a valid price"
            priceNum <= 0 -> errors["price"] = "Price must be greater than 0"
        }

        val roomNum = rooms.toIntOrNull()
        when {
            rooms.isBlank() -> errors["rooms"] = "Number of rooms cannot be empty"
            roomNum == null -> errors["rooms"] = "Please enter a valid number"
            roomNum <= 0 -> errors["rooms"] = "Number of rooms must be greater than 0"
        }

        val bathroomNum = bathrooms.toDoubleOrNull()
        when {
            bathrooms.isBlank() -> errors["bathrooms"] = "Number of bathrooms cannot be empty"
            bathroomNum == null -> errors["bathrooms"] = "Please enter a valid number"
            bathroomNum <= 0 -> errors["bathrooms"] = "Number of bathrooms must be greater than 0"
        }

        // 床铺验证
        if (bedList.isEmpty()) {
            errors["bedList"] = "At least one bed type is required"
        } else {
            bedList.forEachIndexed { index, bed ->
                val bedQty = bed.qty.toIntOrNull()
                when {
                    bed.qty.isBlank() -> errors["bed_$index"] = "Bed quantity cannot be empty"
                    bedQty == null -> errors["bed_$index"] = "Please enter a valid number"
                    bedQty <= 0 -> errors["bed_$index"] = "Bed quantity must be greater than 0"
                }
            }
        }

        // 特殊价格验证
        specialPrices.forEachIndexed { index, (date, specialPrice) ->
            if (date.isNotBlank() && specialPrice.isBlank()) {
                errors["specialPrice_date_$index"] = "Please enter the corresponding special price"
            }
            if (date.isBlank() && specialPrice.isNotBlank()) {
                errors["specialPrice_price_$index"] = "Please select the corresponding date"
            }
            if (specialPrice.isNotBlank()) {
                val spPrice = specialPrice.toDoubleOrNull()
                when {
                    spPrice == null -> errors["specialPrice_$index"] = "Invalid special price format"
                    spPrice <= 0 -> errors["specialPrice_$index"] = "Special price must be greater than 0"
                }
            }
        }

        // 时间验证
        if (checkInTime.isBlank()) {
            errors["checkInTime"] = "Please set check-in time"
        }
        if (checkOutTime.isBlank()) {
            errors["checkOutTime"] = "Please set check-out time"
        }

        Log.d("SaveValidation", "Validation result - isValid: ${errors.isEmpty()}, errors: $errors")

        return BasicValidationResult(
            isValid = errors.isEmpty(),
            errors = errors
        )
    }
}

// ============ 第二层：上传后业务验证 ============
object UploadChaletValidation {

    data class BusinessValidationResult(
        val isValid: Boolean,
        val errors: List<String> = emptyList(),
        val warnings: List<String> = emptyList()
    )

    fun validateForApproval(chalet: ChaletData): BusinessValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // 业务合理性检查

        // 1. 价格合理性
        val price = chalet.pricePerNight.toDoubleOrNull() ?: 0.0
        when {
            price < 30.0 -> errors.add("Price cannot be below RM 30 (platform minimum standard)")
            price > 3000.0 -> errors.add("Price cannot exceed RM 5000 (please contact support for confirmation)")
            price < 50.0 -> warnings.add("Price is quite low, may affect profitability")
            price > 2000.0 -> warnings.add("Price is high, please ensure facilities match the pricing")
        }

        // 2. 容量合理性
        val guests = chalet.maxGuests.toIntOrNull() ?: 0
        val rooms = chalet.rooms.toIntOrNull() ?: 0
        val bathrooms = chalet.bathrooms.toDoubleOrNull() ?: 0.0

        when {
            guests > 50 -> errors.add("Maximum guests cannot exceed 50 (safety regulations)")
            guests > 20 -> warnings.add("Large group accommodation, please ensure adequate safety measures")
        }

        when {
            rooms > 20 -> errors.add("Number of rooms cannot exceed 20 (hotel license required)")
            rooms > 10 -> warnings.add("Many rooms detected, please ensure management capability")
        }

        when {
            bathrooms > 25 -> errors.add("Too many bathrooms, please reconfirm the number")
            bathrooms > 15 -> warnings.add("High number of bathrooms, please verify if correct")
        }

        // 3. 容量匹配度检查
        if (guests > 0 && bathrooms > 0) {
            val guestPerBathroom = guests / bathrooms
            if (guestPerBathroom > 6) {
                warnings.add("Consider adding more bathrooms to improve guest experience (current: ${guests} guests/${bathrooms} bathrooms)")
            }
        }

        if (guests > 0 && rooms > 0) {
            val guestPerRoom = guests.toDouble() / rooms
            when {
                guestPerRoom > 4 -> warnings.add("High room capacity, please ensure sufficient bedding")
                guestPerRoom < 1.5 -> warnings.add("Relatively many rooms, consider adjusting pricing strategy")
            }
        }

        // 4. 床位匹配检查
        var totalBedCapacity = 0
        chalet.beds.forEach { bed ->
            val qty = bed.qty.toIntOrNull() ?: 0
            val bedCapacity = when (bed.type.lowercase()) {
                "single" -> qty * 1
                "double", "queen", "king" -> qty * 2
                "bunk bed" -> qty * 2
                else -> qty * 2 // 默认双人床
            }
            totalBedCapacity += bedCapacity
        }

        if (totalBedCapacity < guests) {
            errors.add("Total bed capacity (${totalBedCapacity} people) insufficient for maximum guests (${guests} people)")
        }

        // 5. 内容质量检查
        if (chalet.description.length < 50) {
            warnings.add("Consider enriching property description to attract more guests")
        }

        // Fixed: Use the helper method from ChaletData class
        val amenityCount = chalet.getSelectedFilterCount()
        when {
            amenityCount == 0 -> warnings.add("Consider adding amenity tags to improve property visibility")
            amenityCount < 3 -> warnings.add("You can add more amenity tags")
        }

        // 6. 特殊价格合理性
        chalet.specialPrices.forEach { (date, specialPrice) ->
            val spPrice = specialPrice.toDoubleOrNull() ?: 0.0
            val regularPrice = chalet.pricePerNight.toDoubleOrNull() ?: 0.0

            when {
                spPrice < 30.0 -> errors.add("Special price cannot be below RM 30 ($date)")
                spPrice > regularPrice * 3 -> warnings.add("Special price is very high ($date: RM $spPrice)")
                spPrice > regularPrice * 1.5 -> warnings.add("Special price is high ($date), please confirm reasonableness")
            }
        }

        if (chalet.address.length < 15) {
            warnings.add("Address information is brief, consider providing more detailed location information")
        }
        val imageCount = chalet.getImageCount()
        when {
            imageCount == 0 -> {
                errors.add("At least one property image is required")
            }
            imageCount == 1 -> {
                warnings.add("Consider adding more photos to attract more guests (current: 1 photo)")
            }
            imageCount >= 2 && imageCount <= 3 -> {
                warnings.add("Good number of photos! Consider adding ${5 - imageCount} more for maximum appeal")
            }
            imageCount > 5 -> {
                errors.add("Too many images (${imageCount}). Maximum 5 images allowed")
            }
            else -> {
                // 4-5 images is ideal, no warning needed
            }
        }
        if (imageCount > 0) {
            val primaryImage = chalet.getPrimaryImageUrl()
            if (primaryImage.isNullOrBlank()) {
                errors.add("Primary image is missing or invalid")
            }
        }

        return BusinessValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
}

object ImageManager {
    const val MAX_IMAGES = 5
    const val MIN_IMAGES = 1

    fun validateImageCount(count: Int): String? {
        return when {
            count < MIN_IMAGES -> "At least $MIN_IMAGES image is required"
            count > MAX_IMAGES -> "Maximum $MAX_IMAGES images allowed"
            else -> null
        }
    }

    fun getOptimalImageCount(): Int = 3 // Recommended number

    fun canAddImages(currentCount: Int, toAdd: Int = 1): Boolean {
        return (currentCount + toAdd) <= MAX_IMAGES
    }

    fun getAvailableSlots(currentCount: Int): Int {
        return maxOf(0, MAX_IMAGES - currentCount)
    }

    fun getImageCountMessage(currentCount: Int): String {
        return when {
            currentCount == 0 -> "No images added yet"
            currentCount == 1 -> "1 image added (consider adding more)"
            currentCount in 2..3 -> "$currentCount images added (good!)"
            currentCount in 4..5 -> "$currentCount images added (excellent!)"
            else -> "$currentCount images (too many!)"
        }
    }
}

// Image compression utility (if needed)
object ImageCompressionUtil {
    fun shouldCompressImage(sizeBytes: Long): Boolean {
        return sizeBytes > 2 * 1024 * 1024 // 2MB threshold
    }

    fun getCompressionQuality(sizeBytes: Long): Int {
        return when {
            sizeBytes > 5 * 1024 * 1024 -> 60 // 5MB+ -> 60% quality
            sizeBytes > 3 * 1024 * 1024 -> 70 // 3-5MB -> 70% quality
            sizeBytes > 1 * 1024 * 1024 -> 80 // 1-3MB -> 80% quality
            else -> 90 // <1MB -> 90% quality
        }
    }
}

// Updated draft item handling
fun DraftItem.getImageCount(): Int {
    return chaletData.getAllImageUris().size
}

fun DraftItem.hasImages(): Boolean {
    return chaletData.hasImages()
}

fun DraftItem.getPrimaryImage(): String? {
    return chaletData.getFirstImageUri()
}