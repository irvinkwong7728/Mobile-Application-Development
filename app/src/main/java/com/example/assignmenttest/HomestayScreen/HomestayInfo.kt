package com.example.assignmenttest.HomestayScreen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.assignmenttest.Repository.FirebaseHomestay
import java.net.URLEncoder

@Composable
fun FirebaseInfoContent(
    homestay: FirebaseHomestay,
    navController: NavController,
    homestayId: String
) {
    var isDescriptionExpanded by remember { mutableStateOf(false) }
    var isAmenitiesExpanded by remember { mutableStateOf(false) }
    var isNearbyExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column {
        // ---------------- Description ----------------
        Text(
            text = "Description",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(8.dp))

        val maxDescriptionLength = 100
        val shouldShowReadMore = homestay.description.length > maxDescriptionLength

        val displayedDescription = if (isDescriptionExpanded || !shouldShowReadMore) {
            homestay.description
        } else {
            homestay.description.take(maxDescriptionLength) + "..."
        }

        Text(
            text = displayedDescription,
            fontSize = 14.sp,
            color = Color.Black,
            lineHeight = 20.sp
        )

        if (shouldShowReadMore) {
            Text(
                text = if (isDescriptionExpanded) "Read less" else "Read more",
                fontSize = 14.sp,
                color = Color.Blue,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable { isDescriptionExpanded = !isDescriptionExpanded }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ---------------- Location ----------------
        LocationSection(
            address = homestay.address,
            context = context
        )

        // ---------------- Nearby Locations ----------------
        if (homestay.nearbyLocations.isNotEmpty()) {

            Spacer(modifier = Modifier.height(8.dp))

            val maxNearbyShow = 2
            val displayedNearby = if (isNearbyExpanded) {
                homestay.nearbyLocations
            } else {
                homestay.nearbyLocations.entries.take(maxNearbyShow).associate { it.toPair() }
            }

            Column {
                displayedNearby.forEach { (category, locations) ->
                    Text(category, fontWeight = FontWeight.SemiBold)
                    locations.forEach { loc ->
                        Text(
                            text = "- ${loc.name} (Walk: ${loc.walkTime}, Car: ${loc.carTime})",
                            fontSize = 14.sp,
                            color = Color.DarkGray
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            if (homestay.nearbyLocations.size > maxNearbyShow) {
                Text(
                    text = if (isNearbyExpanded) "Read less" else "Read more",
                    fontSize = 14.sp,
                    color = Color.Blue,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable { isNearbyExpanded = !isNearbyExpanded }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // ---------------- Amenities ----------------
        if (homestay.amenities.isNotEmpty()) {
            Text(
                text = "Amenities & Features",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            val maxAmenitiesShow = 4
            val shouldShowAmenitiesReadMore = homestay.amenities.size > maxAmenitiesShow
            val displayedAmenities = if (isAmenitiesExpanded || !shouldShowAmenitiesReadMore) {
                homestay.amenities
            } else {
                homestay.amenities.take(maxAmenitiesShow)
            }

            Column {
                displayedAmenities.chunked(2).forEach { rowAmenities ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowAmenities.forEachIndexed { index, amenity ->
                            AmenityItem(
                                icon = getAmenityIcon(amenity),
                                text = amenity,
                                modifier = Modifier.weight(1f)
                            )
                            if (index == 0 && rowAmenities.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (rowAmenities != displayedAmenities.chunked(2).last()) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            if (shouldShowAmenitiesReadMore) {
                Text(
                    text = if (isAmenitiesExpanded) "Read less" else "Read more",
                    fontSize = 14.sp,
                    color = Color.Blue,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clickable { isAmenitiesExpanded = !isAmenitiesExpanded }
                )
            }

        }

        Spacer(modifier = Modifier.height(20.dp))

        // ---------------- Host (Updated Section) ----------------
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (homestay.avatarUrl.isNotEmpty()) {
                AsyncImage(
                    model = homestay.avatarUrl,
                    contentDescription = "Host avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            navController.navigate("admin_homestay/${homestay.adminEmail}")
                        }
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable {
                            navController.navigate("admin_homestay/${homestay.adminEmail}")
                        }
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "Hosted by ${homestay.hostName}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                // Updated superhost and experience display
                val hostStatus = if (homestay.isSuperhost) "Superhost" else "Host"
                val experienceText = if (homestay.adminMemberSince.isNotEmpty()) {
                    getHostExperienceText(homestay.adminMemberSince)
                } else {
                    homestay.hostExperience.ifEmpty { "New host" }
                }

                Text(
                    text = "$hostStatus • $experienceText",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Updated Host Details Section
        Column {
            Text(
                text = "Host details:",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            // Show email and phone from admin collection
            Column {
                if (homestay.adminEmail.isNotEmpty()) {
                    Row {
                        Text(
                            text = "Email: ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = " ${homestay.adminEmail}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Blue,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                val email = homestay.adminEmail
                                val subject = "Inquiry about your homestay"
                                val body =
                                    "Hello, I would like to know more about your ${homestay.name} homestay."

                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse(
                                        "mailto:$email" +
                                                "?subject=${Uri.encode(subject)}" +
                                                "&body=${Uri.encode(body)}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "Send email"))
                            }
                        )
                    }
                }


                if (homestay.adminPhone.isNotBlank()) {
                    Row {
                        Text(
                            text = "Phone: ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        val phone = homestay.adminPhone.trim()
                        Text(
                            text = "$phone",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Blue,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = Uri.parse("tel:$phone")
                                }
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            }

        }

        Spacer(modifier = Modifier.height(12.dp))

        // Updated Languages Section (from admin collection)
        Column {
            Text(
                text = "Speaks:",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Text(
                text = homestay.languages.joinToString("\n") { "• $it" },
                fontSize = 14.sp,
                color = Color.Black
            )
        }
    }
}

@Composable
fun AsyncImage(
    model: String,
    contentDescription: String,
    contentScale: ImageVector,
    modifier: Modifier
) {
    TODO("Not yet implemented")
}

// Helper function to calculate host experience from member since date
private fun getHostExperienceText(memberSince: String): String {
    return try {
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val memberYear = memberSince.substringAfterLast(" ").toIntOrNull()

        if (memberYear != null) {
            val yearsHosting = currentYear - memberYear
            when {
                yearsHosting <= 0 -> "New host"
                yearsHosting == 1 -> "1 year hosting"
                else -> "$yearsHosting years hosting"
            }
        } else {
            memberSince
        }
    } catch (e: Exception) {
        memberSince
    }
}

@Composable
fun LocationSection(
    address: String,
    context: android.content.Context
) {
    Text(
        text = "Location",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Black
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Address display card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Address",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = address,
                    fontSize = 14.sp,
                    color = Color.Black,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Map placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(
                        Color.LightGray,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { openGoogleMaps(context, address) },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = "Map",
                        tint = Color.Gray,
                        modifier = Modifier.size(48.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Tap to open in Google Maps",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun AmenityItem(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.Gray,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            color = Color.Black
        )
    }
}

// Helper function to get appropriate icon for amenities
fun getAmenityIcon(amenity: String): ImageVector {
    return when {
        amenity.contains("WiFi", ignoreCase = true) -> Icons.Default.Wifi
        amenity.contains("Parking", ignoreCase = true) -> Icons.Default.LocalParking
        amenity.contains("Smoking", ignoreCase = true) -> Icons.Default.SmokeFree
        amenity.contains("Gym", ignoreCase = true) -> Icons.Default.FitnessCenter
        amenity.contains("Beach", ignoreCase = true) -> Icons.Default.Waves
        amenity.contains("Pool", ignoreCase = true) -> Icons.Default.Pool
        amenity.contains("Garden", ignoreCase = true) -> Icons.Default.Grass
        amenity.contains("Air", ignoreCase = true) -> Icons.Default.Air
        amenity.contains("BBQ", ignoreCase = true) -> Icons.Default.OutdoorGrill
        amenity.contains("Kitchen", ignoreCase = true) -> Icons.Default.Kitchen
        amenity.contains("Pet", ignoreCase = true) -> Icons.Default.Pets
        amenity.contains("Jacuzzi", ignoreCase = true)  -> Icons.Default.HotTub
        else -> Icons.Default.CheckCircle
    }
}

// Helper functions for location actions
fun openGoogleMaps(context: android.content.Context, address: String) {
    val encodedAddress = URLEncoder.encode(address, "UTF-8")
    val gmmIntentUri = Uri.parse("geo:0,0?q=$encodedAddress")
    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
    mapIntent.setPackage("com.google.android.apps.maps")

    if (mapIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapIntent)
    } else {
        // Fallback to web browser
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedAddress")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri)
        context.startActivity(webIntent)
    }
}