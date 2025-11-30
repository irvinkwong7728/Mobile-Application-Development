package com.example.assignmenttest.Repository

import androidx.compose.runtime.mutableStateListOf

object HomestaySave {
    private val savedHomestays = mutableStateListOf<FirebaseHomestay>()

    fun isSaved(h: FirebaseHomestay) =
        savedHomestays.any { it.id == h.id }

    fun getSavedHomestays(): List<FirebaseHomestay> = savedHomestays

    fun toggleSaveStatus(h: FirebaseHomestay) {
        if (isSaved(h)) savedHomestays.removeAll { it.id == h.id }
        else savedHomestays.add(h)
        // (Optional) Call Firebase update here
    }
}