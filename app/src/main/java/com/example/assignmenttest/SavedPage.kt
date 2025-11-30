package com.example.assignmenttest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.assignmenttest.MainPage.BottomBar
import com.example.assignmenttest.MainPage.FilterResultHomestayCard
import com.example.assignmenttest.Repository.AuthRepository
import com.example.assignmenttest.Repository.FirebaseHomestay
import com.google.firebase.firestore.FirebaseFirestore
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedPage(navController: NavController) {
    val firestore = FirebaseFirestore.getInstance()

    var savedHomestays by remember { mutableStateOf<List<FirebaseHomestay>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val email = AuthRepository.getCurrentUserEmail() ?: return@LaunchedEffect

        // Listen for changes in the user's savedHomestay array
        firestore.collection("users").document(email)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val savedIds = snapshot?.get("savedHomestay") as? List<String> ?: emptyList()

                if (savedIds.isEmpty()) {
                    savedHomestays = emptyList()
                    isLoading = false
                } else {
                    // Fetch homestay details once whenever saved IDs change
                    firestore.collection("homestays")
                        .whereIn("id", savedIds)
                        .addSnapshotListener { hsSnap, hsError ->
                            if (hsError != null) return@addSnapshotListener
                            val homestayList = hsSnap?.documents?.mapNotNull {
                                it.toObject(FirebaseHomestay::class.java)
                            } ?: emptyList()
                            savedHomestays = homestayList
                            isLoading = false
                        }
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Saved Homestays", showBack = false)

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
        ) {
            when {
                isLoading -> {
                    // Show loading spinner while fetching
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                savedHomestays.isEmpty() -> {
                    //  Show message when no saved homestays
                    Text(
                        text = "No saved homestays yet!",
                        fontSize = 18.sp,
                        color = Color.Gray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center),
                        textAlign = TextAlign.Center
                    )
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(savedHomestays, key = { it.id }) { homestay ->
                            FilterResultHomestayCard(
                                homestay = homestay,
                                onClick = {
                                    navController.navigate("homestay_detail/${homestay.id}")
                                }
                            )
                        }
                    }
                }
            }
        }

        BottomBar(navController = navController)
    }
}