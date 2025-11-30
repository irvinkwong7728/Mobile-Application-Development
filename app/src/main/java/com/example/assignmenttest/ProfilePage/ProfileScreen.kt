package com.example.assignmenttest.ProfilePage

import androidx.compose.foundation.BorderStroke
import com.example.assignmenttest.MainPage.BottomBar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BookOnline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.assignmenttest.Repository.AuthRepository
import com.example.assignmenttest.TopBar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material3.Card
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.text.TextStyle
import com.example.assignmenttest.Repository.AuthRepository.DEFAULT_AVATAR_URL
import com.example.assignmenttest.Repository.AuthRepository.avatarOptions
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
fun ProfileScreen(navController: NavController) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showPhoneDialog by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    val currentUserData = AuthRepository.currentUserData.value
    val firebaseUser = AuthRepository.currentUser
    var showAvatarDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Load user data
    LaunchedEffect(currentUserData, firebaseUser) {
        if (currentUserData != null) {
            val creationTime = firebaseUser?.metadata?.creationTimestamp
            val memberSince = if (creationTime != null) {
                val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                sdf.format(Date(creationTime))
            } else {
                "N/A"
            }

            profile = UserProfile(
                username = currentUserData.name.ifBlank { "Guest" },
                email = currentUserData.email,
                phoneNumber = currentUserData.phone.ifBlank { "Not provided" },
                memberSince = memberSince,
                avatarUrl = currentUserData.avatarUrl  // Add this line!
            )
            isLoading = false
        } else {
            navController.navigate("welcome") {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFFF8DC)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color(0xFFFFB347))
        }
        return
    }

    val currentProfile = profile
    if (currentProfile == null) {
        LaunchedEffect(Unit) {
            navController.navigate("welcome") {
                popUpTo(0) { inclusive = true }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Profile", showBack = false)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            ProfileHeader(
                userProfile = currentProfile,
                onAvatarClick = { showAvatarDialog = true }
            )

            if (showAvatarDialog) {
                AvatarSelectionDialog(
                    currentAvatarUrl = currentProfile.avatarUrl,
                    onAvatarSelected = { newAvatarUrl ->
                        AuthRepository.updateUserAvatar(newAvatarUrl) { success ->
                            if (success) {
                                profile = currentProfile.copy(avatarUrl = newAvatarUrl)
                            }
                        }
                        showAvatarDialog = false
                    },
                    onDismiss = { showAvatarDialog = false }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            UserInfoSection(
                userProfile = currentProfile,
                onPhoneClick = { showPhoneDialog = true },
                onEmailClick = { showEmailDialog = true },
                onProfileUpdate = { updatedProfile ->
                    profile = updatedProfile
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            MenuOptionsSection(
                onSettingsClick = { navController.navigate("settings") },
                onFAQClick = { navController.navigate("faq") },
                onAboutAppClick = { navController.navigate("about_app") },
                onContactUsClick = {
                    val intent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:999")
                    }
                    context.startActivity(intent)
                },


                onLogoutClick = { showLogoutDialog = true }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5722)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Logout,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Logout",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(80.dp))
        }

        BottomBar(navController = navController)
    }

    // Dialogs
    if (showLogoutDialog) {
        LogoutDialog(
            onConfirm = {
                AuthRepository.logout()
                showLogoutDialog = false
                navController.navigate("welcome") {
                    popUpTo(0) { inclusive = true }
                }
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (showPhoneDialog) {
        PhoneEditDialog(
            currentPhone = currentProfile.phoneNumber,
            onConfirm = { newPhone ->
                profile = currentProfile.copy(phoneNumber = newPhone)
                showPhoneDialog = false
            },
            onDismiss = { showPhoneDialog = false }
        )
    }

    if (showEmailDialog) {
        EmailChangeDialog(
            currentEmail = currentProfile.email,
            onConfirm = { newEmail, _ ->
                profile = currentProfile.copy(email = newEmail)
                showEmailDialog = false
            },
            onDismiss = { showEmailDialog = false }
        )
    }
}

@Composable
fun AvatarImage(
    avatarUrl: String?,
    size: androidx.compose.ui.unit.Dp = 80.dp,
    modifier: Modifier = Modifier
) {
    val imageUrl = avatarUrl?.takeIf { it.isNotBlank() } ?: DEFAULT_AVATAR_URL

    AsyncImage(
        model = imageUrl,
        contentDescription = "Avatar",
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, Color(0xFFFFB347), CircleShape),
        contentScale = ContentScale.Crop,
        error = painterResource(android.R.drawable.ic_menu_gallery) // Fallback
    )
}

@Composable
fun AvatarSelectionDialog(
    currentAvatarUrl: String?,
    onAvatarSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Choose Avatar",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(200.dp)
            ) {
                items(avatarOptions) { avatar ->
                    val isSelected = currentAvatarUrl == avatar.url

                    Card(
                        modifier = Modifier
                            .size(50.dp)
                            .clickable {
                                onAvatarSelected(avatar.url)
                                onDismiss()
                            },
                        shape = CircleShape,
                        border = if (isSelected) BorderStroke(2.dp, Color(0xFFFFB347)) else null,
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 2.dp)
                    ) {
                        AsyncImage(
                            model = avatar.url,
                            contentDescription = "Avatar option",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AdminProfileScreen(navController: NavController) {
    val currentUser = AuthRepository.currentUserData.value
    var analytics by remember { mutableStateOf<UserAnalytics?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var showPhoneDialog by remember { mutableStateOf(false) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var userProfile by remember { mutableStateOf<UserProfile?>(null) }

    val scope = rememberCoroutineScope()

    // Load user data and analytics
    LaunchedEffect(currentUser?.email) {
        scope.launch {
            try {
                val result = AnalyticsManager.generateUserAnalytics(currentUser?.email ?: "")
                analytics = result

                // Create user profile for avatar management
                if (currentUser != null) {
                    val firebaseUser = AuthRepository.currentUser
                    val creationTime = firebaseUser?.metadata?.creationTimestamp
                    val memberSince = if (creationTime != null) {
                        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                        sdf.format(Date(creationTime))
                    } else {
                        "N/A"
                    }

                    userProfile = UserProfile(
                        username = currentUser.name.ifBlank { "Admin" },
                        email = currentUser.email,
                        phoneNumber = currentUser.phone.ifBlank { "Not provided" },
                        memberSince = memberSince,
                        avatarUrl = currentUser.avatarUrl
                    )
                }
            } catch (e: Exception) {
                // Handle error
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Admin Profile", showBack = false, navController = navController)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF8B4513))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Admin Info Card with Avatar
                userProfile?.let { profile ->
                    AdminInfoCardWithAvatar(
                        userProfile = profile,
                        onAvatarClick = { showAvatarDialog = true }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Performance Overview (only calculated data)
                analytics?.let { analyticsData ->
                    if (analyticsData.totalChalets > 0 || analyticsData.totalBookings > 0) {
                        PerformanceOverviewCard(analyticsData)
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                // Account Settings Section
                AccountSettingsSection(
                    onPasswordClick = { showPasswordDialog = true },
                    onEmailClick = { showEmailDialog = true },
                    onPhoneClick = { showPhoneDialog = true }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Analytics & Reports Section
                AnalyticsReportsSection(navController)

                Spacer(modifier = Modifier.height(24.dp))

                // Admin Tools Section
                AdminToolsSection(navController)

                Spacer(modifier = Modifier.height(24.dp))

// Support & Help Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = "Support & Help",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8B4513)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // FAQ Option
                        AdminOption(
                            title = "FAQ & Help Center",
                            subtitle = "Get answers to common questions",
                            icon = Icons.Default.Help,
                            onClick = { navController.navigate("admin_faq") }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                        Spacer(modifier = Modifier.height(24.dp))

                // Logout Button
                Button(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF5722)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Logout",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    // Avatar Selection Dialog
    if (showAvatarDialog) {
        userProfile?.let { profile ->
            AvatarSelectionDialog(
                currentAvatarUrl = profile.avatarUrl,
                onAvatarSelected = { newAvatarUrl ->
                    AuthRepository.updateUserAvatar(newAvatarUrl) { success ->
                        if (success) {
                            userProfile = profile.copy(avatarUrl = newAvatarUrl)
                        }
                    }
                    showAvatarDialog = false
                },
                onDismiss = { showAvatarDialog = false }
            )
        }
    }

    // Other Dialogs
    if (showLogoutDialog) {
        LogoutDialog(
            onConfirm = {
                AuthRepository.logout()
                showLogoutDialog = false
                navController.navigate("welcome") {
                    popUpTo(0) { inclusive = true }
                }
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (showPasswordDialog) {
        // TODO: Implement password change dialog
    }

    if (showEmailDialog) {
        EmailChangeDialog(
            currentEmail = currentUser?.email ?: "",
            onConfirm = { newEmail, password ->
                // Handle email change
                showEmailDialog = false
            },
            onDismiss = { showEmailDialog = false }
        )
    }

    if (showPhoneDialog) {
        PhoneEditDialog(
            currentPhone = currentUser?.phone ?: "",
            onConfirm = { newPhone ->
                // Handle phone change
                showPhoneDialog = false
            },
            onDismiss = { showPhoneDialog = false }
        )
    }
}

@Composable
fun AdminInfoCardWithAvatar(
    userProfile: UserProfile,
    onAvatarClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar with click functionality
            Box(
                modifier = Modifier
                    .clickable { onAvatarClick() }
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                AvatarImage(
                    avatarUrl = userProfile.avatarUrl,
                    size = 100.dp,
                    modifier = Modifier
                )

                // Add a small edit indicator
                Card(
                    modifier = Modifier
                        .size(30.dp)
                        .offset(x = 35.dp, y = 35.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFB347)
                    ),
                    shape = CircleShape
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Edit Avatar",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Admin Title
            Text(
                text = "Administrator",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFFF5722)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Name
            Text(
                text = userProfile.username,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Email
            Text(
                text = userProfile.email,
                fontSize = 16.sp,
                color = Color(0xFF666666)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Phone number
            Text(
                text = userProfile.phoneNumber,
                fontSize = 16.sp,
                color = Color(0xFF666666)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Member since
            Text(
                text = "Admin since ${userProfile.memberSince}",
                fontSize = 14.sp,
                color = Color(0xFF999999)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Admin Badge
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF0F8FF)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = Color(0xFF4169E1),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "System Administrator",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF4169E1)
                    )
                }
            }
        }
    }
}


// Reusable Admin Option Component
@Composable
fun AdminOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            modifier = Modifier.size(40.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFF0F8FF)
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF4169E1),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF999999),
            modifier = Modifier.size(20.dp)
        )
    }
}
@Composable
fun AdminFAQScreen(navController: NavController) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedFAQId by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF0D0))
    ) {
        TopBar(title = "FAQ - Host Guide", showBack = true, navController = navController)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Search Bar
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search FAQ...",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // FAQ List
            val filteredFAQs = getAdminFAQList().filter { faq ->
                if (searchQuery.isBlank()) {
                    true
                } else {
                    faq.question.contains(searchQuery, ignoreCase = true) ||
                            faq.answer.contains(searchQuery, ignoreCase = true) ||
                            faq.tags.any { it.contains(searchQuery, ignoreCase = true) }
                }
            }

            if (filteredFAQs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "No results",
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No FAQ found for \"$searchQuery\"",
                            color = Color.Gray,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Try different keywords",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredFAQs) { faq ->
                        AdminFAQCard(
                            faq = faq,
                            isExpanded = expandedFAQId == faq.id,
                            onExpandClick = {
                                expandedFAQId = if (expandedFAQId == faq.id) null else faq.id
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
fun AdminFAQCard(
    faq: AdminFAQItem,
    isExpanded: Boolean,
    onExpandClick: () -> Unit,
    searchQuery: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Question Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandClick() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Icon
                Card(
                    modifier = Modifier.size(32.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = getAdminCategoryColor(faq.category)
                    ),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getAdminCategoryIcon(faq.category),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    HighlightedText(
                        text = faq.question,
                        searchQuery = searchQuery,
                        normalStyle = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                    )

                    Text(
                        text = faq.category,
                        fontSize = 12.sp,
                        color = getAdminCategoryColor(faq.category),
                        fontWeight = FontWeight.Medium
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = Color.Gray
                )
            }

            // Answer (expanded)
            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = Color.Gray.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(12.dp))

                HighlightedText(
                    text = faq.answer,
                    searchQuery = searchQuery,
                    normalStyle = TextStyle(
                        fontSize = 14.sp,
                        color = Color.DarkGray,
                        lineHeight = 20.sp
                    )
                )

                if (faq.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(faq.tags) { tag ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFF0F8FF)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = tag,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp,
                                    color = Color(0xFF4169E1)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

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

data class AdminFAQItem(
    val id: Int,
    val question: String,
    val answer: String,
    val category: String,
    val tags: List<String>
)

fun getAdminFAQList(): List<AdminFAQItem> {
    return listOf(
        AdminFAQItem(
            id = 1,
            question = "How do I upload a new chalet?",
            answer = "To upload a new chalet, go to the 'Add Chalet' tab in the bottom navigation. Fill in all required information including name, address, price, amenities, and upload at least one photo. You can save as draft to continue editing later, or submit for admin approval.",
            category = "Chalet Management",
            tags = listOf("upload", "add", "new", "chalet", "create")
        ),
        AdminFAQItem(
            id = 2,
            question = "What happens after I submit my chalet?",
            answer = "After submission, your chalet will be reviewed by our admin team. You'll see 'Pending Approval' status. If approved, it becomes 'Live & Bookable'. If rejected, you'll receive feedback on what needs to be fixed, and you can edit and resubmit.",
            category = "Approval Process",
            tags = listOf("submit", "approval", "pending", "review", "status")
        ),
        AdminFAQItem(
            id = 3,
            question = "How do I save my chalet as a draft?",
            answer = "While creating or editing a chalet, you can tap 'Save as Draft' button at the bottom. This allows you to save your progress and continue editing later without submitting for review. Drafts are stored locally on your device.",
            category = "Draft Management",
            tags = listOf("draft", "save", "progress", "edit", "continue")
        ),
        AdminFAQItem(
            id = 4,
            question = "Can I edit my chalet after it's approved?",
            answer = "Yes! You can edit approved chalets anytime. Go to 'My Chalet' tab, find your chalet, and tap 'Edit'. After making changes, it will need re-approval and status changes to 'Update Pending'. The original version stays live until new version is approved.",
            category = "Chalet Management",
            tags = listOf("edit", "approved", "update", "modify", "changes")
        ),
        AdminFAQItem(
            id = 5,
            question = "How do I view my booking history?",
            answer = "Go to the 'Bookings' tab to see all bookings for your chalets. You can view booking details, guest information, check-in/out dates, and payment status. Use filters to find specific bookings by date or status.",
            category = "Booking Management",
            tags = listOf("booking", "history", "reservations", "guests", "payments")
        ),
        AdminFAQItem(
            id = 6,
            question = "What information do I need to upload a chalet?",
            answer = "Required information includes: chalet name, complete address, maximum guests, price per night, number of rooms and bathrooms, description, check-in/out times, and at least one high-quality photo. Optional: amenities, nearby locations, special pricing, and bed details.",
            category = "Requirements",
            tags = listOf("required", "information", "details", "photos", "amenities")
        ),
        AdminFAQItem(
            id = 7,
            question = "Why was my chalet rejected?",
            answer = "Common rejection reasons include: incomplete information, poor quality photos, unrealistic pricing, inadequate description, or policy violations. Check the rejection reason in your chalet details and address the specific issues mentioned before resubmitting.",
            category = "Approval Process",
            tags = listOf("rejected", "reasons", "issues", "problems", "resubmit")
        ),
        AdminFAQItem(
            id = 8,
            question = "How do I manage multiple chalets?",
            answer = "All your chalets appear in the 'My Chalet' tab. Each chalet has its own card showing status, bookings, and options. You can edit, view details, or delete chalets individually. Use the search function to quickly find specific properties.",
            category = "Multiple Properties",
            tags = listOf("multiple", "chalets", "manage", "properties", "search")
        ),
        AdminFAQItem(
            id = 9,
            question = "How do I set special pricing for holidays?",
            answer = "When creating or editing a chalet, scroll to the 'Special Pricing' section. Add specific dates and custom prices for holidays, weekends, or peak seasons. This overrides your regular nightly rate for those dates.",
            category = "Pricing",
            tags = listOf("special", "pricing", "holidays", "peak", "season", "rates")
        ),
        AdminFAQItem(
            id = 10,
            question = "Can I delete a chalet that has bookings?",
            answer = "You can delete chalets, but be careful with properties that have active bookings. Consider the impact on guests and your reputation. It's better to mark unavailable dates rather than delete. Long-press on a chalet card to access delete option.",
            category = "Chalet Management",
            tags = listOf("delete", "remove", "bookings", "active", "guests")
        ),
        AdminFAQItem(
            id = 11,
            question = "How do I add amenities and filters?",
            answer = "During chalet creation/editing, tap 'Add Filters & Amenities'. Select relevant amenities (WiFi, pool, etc.), environment type (beachfront, mountain), stay type (family-friendly), and nearby locations. These help guests find your property easily.",
            category = "Features",
            tags = listOf("amenities", "filters", "features", "wifi", "pool", "nearby")
        ),
        AdminFAQItem(
            id = 12,
            question = "What photo requirements should I follow?",
            answer = "Upload high-quality, well-lit photos showing different areas of your chalet. Include exterior, living areas, bedrooms, kitchen, and bathroom. Maximum 5 photos per chalet. Good photos significantly increase booking chances.",
            category = "Photos",
            tags = listOf("photos", "images", "quality", "lighting", "areas", "maximum")
        ),
        AdminFAQItem(
            id = 13,
            question = "How do I handle guest reviews and ratings?",
            answer = "Guest reviews appear in the 'Bookings' section after their stay. You can view detailed feedback and respond to reviews. Maintain high ratings by ensuring accurate descriptions, cleanliness, and good communication with guests.",
            category = "Reviews",
            tags = listOf("reviews", "ratings", "feedback", "guests", "respond", "reputation")
        ),
        AdminFAQItem(
            id = 14,
            question = "What should I do if I need to cancel a booking?",
            answer = "Host-initiated cancellations should be rare and only for emergencies. Contact the admin team through the app for assistance. Frequent cancellations can affect your hosting status and reputation on the platform.",
            category = "Booking Management",
            tags = listOf("cancel", "booking", "emergency", "admin", "reputation", "host")
        ),
        AdminFAQItem(
            id = 15,
            question = "How do I update my chalet availability?",
            answer = "Currently, availability is managed through the booking system. If you need to block specific dates, contact admin support. Future updates may include a calendar feature for hosts to directly manage availability.",
            category = "Availability",
            tags = listOf("availability", "calendar", "block", "dates", "manage", "schedule")
        )
    )
}

fun getAdminCategoryColor(category: String): Color {
    return when (category) {
        "Chalet Management" -> Color(0xFF4CAF50)
        "Approval Process" -> Color(0xFF2196F3)
        "Draft Management" -> Color(0xFFFF9800)
        "Booking Management" -> Color(0xFF9C27B0)
        "Requirements" -> Color(0xFFF44336)
        "Multiple Properties" -> Color(0xFF00BCD4)
        "Pricing" -> Color(0xFFFFEB3B)
        "Features" -> Color(0xFF795548)
        "Photos" -> Color(0xFFE91E63)
        "Reviews" -> Color(0xFF3F51B5)
        "Availability" -> Color(0xFF607D8B)
        else -> Color.Gray
    }
}

fun getAdminCategoryIcon(category: String): ImageVector {
    return when (category) {
        "Chalet Management" -> Icons.Default.Home
        "Approval Process" -> Icons.Default.Assessment
        "Draft Management" -> Icons.Default.Save
        "Booking Management" -> Icons.Default.BookOnline
        "Requirements" -> Icons.Default.CheckCircle
        "Multiple Properties" -> Icons.Default.Dashboard
        "Pricing" -> Icons.Default.AttachMoney
        "Features" -> Icons.Default.Settings
        "Photos" -> Icons.Default.PhotoCamera
        "Reviews" -> Icons.Default.Star
        "Availability" -> Icons.Default.Schedule
        else -> Icons.Default.Help
    }
}

@Composable
fun AnalyticsOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            modifier = Modifier.size(40.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFF0F8FF)
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF4169E1),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF999999),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AdminOptionsSection(
    onSettingsClick: () -> Unit,
    onFAQClick: () -> Unit,
    onHowToUseClick: () -> Unit,
    onAboutAppClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Support & Help",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            AdminOption (
                title = "FAQ & Help Center",
                subtitle = "Get answers to common questions",
                icon = Icons.Default.Help,
                onClick = onFAQClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            AdminOption(
                title = "Settings",
                subtitle = "App preferences and account settings",
                icon = Icons.Default.Settings,
                onClick = onSettingsClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            AdminOption(
                title = "How to Use",
                subtitle = "Learn how to use the app effectively",
                icon = Icons.Default.Info,
                onClick = onHowToUseClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            AdminOption(
                title = "About App",
                subtitle = "App version and information",
                icon = Icons.Default.Info,
                onClick = onAboutAppClick
            )
        }
    }
}

