package com.example.assignmenttest.HomestayScreen

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.assignmenttest.HomestayViewModel
import com.example.assignmenttest.Repository.FirebaseHomestay
import com.example.assignmenttest.TopBar

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AdminHomestayScreen(
    navController: NavController,
    adminEmail: String,
    viewModel: HomestayViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    val adminHomestays = uiState.homestays.filter { it.adminEmail == adminEmail }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {

        TopBar(
            title = "More from this Host",
            navController = navController,
            showBack = true
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            if (adminHomestays.firstOrNull()?.avatarUrl?.isNotEmpty() == true) {
                AsyncImage(
                    model = adminHomestays.first().avatarUrl,
                    contentDescription = "Admin avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(60.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = adminHomestays.firstOrNull()?.hostName ?: "Admin",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = adminEmail,
                    fontSize = 14.sp
                )
                Text(
                    text = "${adminHomestays.size} properties",
                    fontSize = 14.sp
                )
            }
        }

        // Homestays list
        Text(
            text = "Properties",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        LazyColumn {
            items(adminHomestays) { homestay ->
                HomestayCard(
                    homestay = homestay,
                    onClick = {
                        navController.navigate("homestay_detail/${homestay.id}")
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun HomestayCard(
    homestay: FirebaseHomestay,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp)
        ) {
            AsyncImage(
                model = homestay.images.firstOrNull(),
                contentDescription = homestay.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.LightGray)
            )


            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = homestay.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = homestay.location,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    text = "RM ${homestay.pricePerNight}/night",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${homestay.rating} (${homestay.reviewCount})",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}