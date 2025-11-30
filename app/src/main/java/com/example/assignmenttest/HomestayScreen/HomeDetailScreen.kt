package com.example.assignmenttest.HomestayScreen

import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.navigation.NavController
import coil.request.ImageRequest
import com.example.assignmenttest.HomestayViewModel
import com.example.assignmenttest.Repository.FirebaseHomestay
import com.example.assignmenttest.TopBar

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomestayDetailPage(
    navController: NavController,
    homestayId: String,
    viewModel: HomestayViewModel
) {

    val uiState = viewModel.uiState.collectAsState().value
    var selectedTab by remember { mutableStateOf("Info") }

    LaunchedEffect(homestayId) {
        Log.d("HomestayDetail", "Loading homestay with ID: $homestayId")
        viewModel.loadHomestayById(homestayId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(
            title = uiState.currentHomestay?.name ?: "Loading...",
            navController = navController,
            showBack = true
        )

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.error != null -> {
                ErrorContent(
                    error = uiState.error,
                    onRetry = { viewModel.loadHomestayById(homestayId) }
                )
            }

            uiState.currentHomestay != null -> {
                // Main content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Image carousel
                    HomestayImageCarousel(homestay = uiState.currentHomestay)

                    Spacer(modifier = Modifier.height(16.dp))

                    HomestayBasicInfo(homestay = uiState.currentHomestay)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Check-in/out and search sections
                    CheckInOutSection(navController = navController, homestayId = homestayId)

                    Spacer(modifier = Modifier.height(12.dp))

                    SearchDetailsSection(navController = navController, homestayId = homestayId)

                    Spacer(modifier = Modifier.height(12.dp))

                    // Price display
                    PriceSection(
                        pricePerNight = uiState.currentHomestay.pricePerNight,
                        homestay = uiState.currentHomestay
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Tabs
                    TabSection(selectedTab = selectedTab, onTabSelected = { selectedTab = it })

                    Spacer(modifier = Modifier.height(20.dp))

                    // Tab content
                    when (selectedTab) {
                        "Info" -> FirebaseInfoContent(
                            homestay = uiState.currentHomestay,
                            navController = navController,
                            homestayId = homestayId
                        )
                        "Review" -> ReviewContent(homestayId = homestayId)
                    }
                }

                // Select button
                SelectButton(navController = navController, homestayId = homestayId)
            }
        }
    }
}

// Add the TabItem Composable function here since it's being used
@Composable
fun TabItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = Color.Black
        )
        if (isSelected) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .height(2.dp)
                    .width(40.dp)
                    .background(Color.Black)
            )
        }
    }
}

@Composable
fun ErrorContent(
    error: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Error: $error",
            color = Color.Red,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}


@Composable
fun HomestayImageCarousel(homestay: FirebaseHomestay) {
    if (homestay.images.isNotEmpty()) {
        val pagerState = rememberPagerState(pageCount = { homestay.images.size })
        val context = LocalContext.current

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Gray, RoundedCornerShape(12.dp))
            ) { page ->
                val imageUri = homestay.images[page]

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(Uri.parse(imageUri))
                        .crossfade(true)
                        .build(),
                    contentDescription = "Homestay image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Image counter - positioned more reliably
            if (homestay.images.size > 1) { // Only show counter if there are multiple images
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp) // Use padding instead of offset
                        .background(
                            Color.Black.copy(alpha = 0.7f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${homestay.images.size}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(Color.Gray, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("No Image", color = Color.White)
        }
    }
}

@Composable
fun HomestayBasicInfo(homestay: FirebaseHomestay) {
    Row {
        Text(
            text = "${homestay.bathrooms} Bathrooms ",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (homestay.bedList.isNotEmpty()) {
            val bedSummary = homestay.bedList.joinToString(", ") { bed ->
                "${bed.qty} ${bed.type}"
            }
            Text(
                text = "- " + bedSummary + "bed",
                fontSize = 16.sp,
                color = Color.Gray
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Rating display
    Row(verticalAlignment = Alignment.CenterVertically) {
        val fullStars = homestay.rating.toInt()
        val hasHalfStar = homestay.rating % 1 >= 0.5

        repeat(fullStars) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(16.dp)
            )
        }

        if (hasHalfStar) {
            Icon(
                imageVector = Icons.Default.StarHalf,
                contentDescription = null,
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(16.dp)
            )
        }

        repeat(5 - fullStars - if (hasHalfStar) 1 else 0) {
            Icon(
                imageVector = Icons.Default.StarBorder,
                contentDescription = null,
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${String.format("%.1f", homestay.rating)} / 5.0",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
    }

    Spacer(modifier = Modifier.height(4.dp))

    Text(
        text = "(${homestay.reviewCount} reviews)",
        fontSize = 12.sp,
        color = Color.Gray
    )
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CheckInOutSection(navController: NavController, homestayId: String) {

    val checkInDate by DateSelectionManager.checkInDate
    val checkOutDate by DateSelectionManager.checkOutDate

    Text(
        text = "Check-in/out",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Black
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                navController.navigate("date_selection/$homestayId/Date")
            },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text =  if (checkInDate != null && checkOutDate != null) {
                    DateSelectionManager.getFormattedDateRange()
                } else {
                    "Select dates"
                },
                fontSize = 14.sp,
                color = Color.Blue,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Select dates",
                tint = Color.Blue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SearchDetailsSection(navController: NavController, homestayId: String) {
    Text(
        text = "Guest & Rooms",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Black
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                navController.navigate("date_selection/$homestayId/Guests")
            },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = GuestRoomManager.getSummary(),
                fontSize = 14.sp,
                color = Color.Blue,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Select guests and rooms",
                tint = Color.Blue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PriceSection(pricePerNight: Int, homestay: FirebaseHomestay) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "From RM$pricePerNight / night",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val cancellationPolicies = listOf(
                "Free Cancellation", "Last-Minute Changes",
                "No-Refund Policy", "Free Date Change"
            )

            cancellationPolicies.forEach { policy ->
                if (homestay.filters[policy] == "true") {
                    Text(
                        text = policy,
                        fontSize = 12.sp,
                        color = Color(0xFF4CAF50),
                        modifier = Modifier
                            .background(
                                Color(0xFFE8F5E8),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TabSection(selectedTab: String, onTabSelected: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        TabItem(
            text = "Info",
            isSelected = selectedTab == "Info",
            onClick = { onTabSelected("Info") }
        )
        Spacer(modifier = Modifier.width(32.dp))
        TabItem(
            text = "Review",
            isSelected = selectedTab == "Review",
            onClick = { onTabSelected("Review") }
        )
    }
}

@Composable
fun SelectButton(navController: NavController, homestayId: String) {

    Button(
        onClick = { navController.navigate("payments/$homestayId") },
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFB347)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = "SELECT",
            color = Color.Black,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}
