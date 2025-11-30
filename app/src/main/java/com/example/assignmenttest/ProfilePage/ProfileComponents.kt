package com.example.assignmenttest.ProfilePage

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.assignmenttest.Repository.AuthRepository.DEFAULT_AVATAR_URL

@Composable
fun ProfileHeader(
    userProfile: UserProfile,
    isAdmin: Boolean = false,
    onAvatarClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Profile Picture with optional admin badge
        Box(
            modifier = Modifier.size(if (isAdmin) 110.dp else 100.dp)
        ) {
            AvatarImage(
                avatarUrl = userProfile.avatarUrl,
                size = 100.dp,
                modifier = Modifier.clickable { onAvatarClick() }
            )

            if (isAdmin) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50))
                        .align(Alignment.BottomEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Admin Verified",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Username
        Text(
            text = userProfile.username,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = if (isAdmin) "System Administrator" else "Verified Member",
            fontSize = 14.sp,
            color = Color(0xFF4CAF50),
            modifier = Modifier
                .background(
                    Color(0xFFE8F5E8),
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun UserInfoSection(
    userProfile: UserProfile,
    onPhoneClick: () -> Unit,
    onEmailClick: () -> Unit,
    onProfileUpdate: (UserProfile) -> Unit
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
            Text(
                text = "Personal Information",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            InfoRow(
                icon = Icons.Default.Email,
                label = "Email",
                value = userProfile.email,
                isClickable = true,
                onClick = onEmailClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            InfoRow(
                icon = Icons.Default.Phone,
                label = "Phone Number",
                value = userProfile.phoneNumber,
                isClickable = true,
                onClick = onPhoneClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            InfoRow(
                icon = Icons.Default.CalendarMonth,
                label = "Member Since",
                value = userProfile.memberSince,
                isClickable = false
            )
        }
    }
}

@Composable
fun AdminUserInfoSection(
    adminData: AdminProfile,
    onLanguageClick: () -> Unit,
    onPhoneClick: () -> Unit,
    onEmailClick: () -> Unit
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
            Text(
                text = "Admin Information",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            InfoRow(
                icon = Icons.Default.Email,
                label = "Email",
                value = adminData.email,
                isClickable = true,
                onClick = onEmailClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            InfoRow(
                icon = Icons.Default.Phone,
                label = "Phone Number",
                value = adminData.phoneNumber,
                isClickable = true,
                onClick = onPhoneClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            InfoRow(
                icon = Icons.Default.Language,
                label = "Languages Spoken",
                value = adminData.languagesSpoken.joinToString(", "),
                isClickable = true,
                onClick = onLanguageClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            InfoRow(
                icon = Icons.Default.CalendarMonth,
                label = "Admin Since",
                value = adminData.adminMemberSince,
                isClickable = false
            )
        }
    }
}

@Composable
fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    isClickable: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isClickable && onClick != null) {
                    Modifier.clickable { onClick() }
                } else Modifier
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF666666),
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color.Gray
            )
            Text(
                text = value,
                fontSize = 14.sp,
                color = if (isClickable) Color.Blue else Color.Black
            )
        }

        if (isClickable) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun MenuOptionsSection(
    onSettingsClick: () -> Unit,
    onFAQClick: () -> Unit,
    onAboutAppClick: () -> Unit,
    onContactUsClick: () -> Unit,
    onLogoutClick: () -> Unit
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
            Text(
                text = "Options",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            MenuOption(
                icon = Icons.Default.Settings,
                title = "Settings",
                subtitle = "Manage your preferences",
                onClick = onSettingsClick
            )

            Divider(
                color = Color(0xFFE0E0E0),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            MenuOption(
                icon = Icons.Default.Help,
                title = "FAQ",
                subtitle = "Frequently Asked Questions",
                onClick = onFAQClick
            )

            Divider(
                color = Color(0xFFE0E0E0),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            MenuOption(
                icon = Icons.Default.Info,
                title = "About App",
                subtitle = "App information and version",
                onClick = onAboutAppClick
            )

            Divider(
                color = Color(0xFFE0E0E0),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            MenuOption(
                icon = Icons.Default.Support,
                title = "Contact Us",
                subtitle = "Get help or support from our team",
                onClick = onContactUsClick
            )
        }
    }
}

@Composable
fun MenuOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF666666),
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color.Gray,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AdminManagementOptions() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Admin Management",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            MenuOption(
                icon = Icons.Default.People,
                title = "User Management",
                subtitle = "Manage users and permissions",
                onClick = { /* 实现用户管理功能 */ }
            )

            Divider(color = Color(0xFFE0E0E0), modifier = Modifier.padding(vertical = 8.dp))

            MenuOption(
                icon = Icons.Default.Assessment,
                title = "Reports",
                subtitle = "View system reports and logs",
                onClick = { /* 实现报告功能 */ }
            )

            Divider(color = Color(0xFFE0E0E0), modifier = Modifier.padding(vertical = 8.dp))

            MenuOption(
                icon = Icons.Default.Analytics,
                title = "Analytics",
                subtitle = "Usage analytics and metrics",
                onClick = { /* 实现分析功能 */ }
            )
        }
    }
}

// Data classes
data class UserProfile(
    val username: String,
    val email: String,
    val phoneNumber: String,
    val memberSince: String,
    val avatarUrl: String = DEFAULT_AVATAR_URL
)

data class AdminProfile(
    val username: String,
    val email: String,
    val phoneNumber: String,
    val languagesSpoken: List<String>,
    val adminMemberSince: String,
    val avatarUrl: String = DEFAULT_AVATAR_URL
) {
    fun toUserProfile(): UserProfile {
        return UserProfile(
            username = username,
            email = email,
            phoneNumber = phoneNumber,
            memberSince = adminMemberSince,
            avatarUrl = avatarUrl
        )
    }
}