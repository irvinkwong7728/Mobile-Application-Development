package com.example.assignmenttest.Data

import androidx.compose.runtime.mutableStateOf
import android.util.Log

object NewTabDataManager {
    private var backupData: ChaletDraft? = null
    private var currentData = ChaletDraft()

    fun getCurrentData(): ChaletDraft = currentData

    fun saveCurrentData(data: ChaletDraft) {
        currentData = data
    }
    fun getDefaultDraft(): ChaletDraft {
        return ChaletDraft(
            chaletName = "",
            address = "",
            guestNo = "2",
            price = "",
            rooms = "",
            bathrooms = "",
            description = "",
            bedList = listOf(BedItem("1", "Queen")),
            checkInHour = "2:00",
            checkInPeriod = "PM",
            checkOutHour = "12:00",
            checkOutPeriod = "PM",
            filters = emptyMap(),
            nearbyLocations = emptyMap(), // 使用新的List<NearbyLocation>结构
            specialPrices = emptyList(),
            imageUri = null,
            imageUris = emptyList()
        )
    }

    fun backupCurrentData() {
        backupData = currentData
    }

    fun restoreBackupData() {
        backupData?.let {
            currentData = it
            backupData = null
        }
    }

    fun startFresh() {
        currentData = ChaletDraft()
        backupData = null
    }

    fun clearData() {
        currentData = ChaletDraft()
    }

    fun resetToDefault() {
        currentData = ChaletDraft()
    }
    fun updateImages(imageUris: List<String>) {
        currentData = currentData.copy(imageUris = imageUris)
    }

    fun addImage(imageUri: String) {
        val currentImages = currentData.imageUris.toMutableList()
        if (!currentImages.contains(imageUri)) {
            currentImages.add(imageUri)
            currentData = currentData.copy(imageUris = currentImages)
        }
    }

    fun removeImage(imageUri: String) {
        val currentImages = currentData.imageUris.toMutableList()
        currentImages.remove(imageUri)
        currentData = currentData.copy(imageUris = currentImages)
    }

    fun removeImageAt(index: Int) {
        val currentImages = currentData.imageUris.toMutableList()
        if (index in 0 until currentImages.size) {
            currentImages.removeAt(index)
            currentData = currentData.copy(imageUris = currentImages)
        }
    }

}