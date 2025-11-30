package com.example.assignmenttest.ProfilePage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.assignmenttest.Repository.AuthRepository

@Composable
fun PersonalInfoSection(
    currentUserData: AuthRepository.UserData?,
    onNameClick: () -> Unit,
    onGenderClick: () -> Unit,
    onDateOfBirthClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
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

            SettingsItem(
                icon = Icons.Default.Person,
                title = "Full Name",
                subtitle = currentUserData?.name?.ifBlank { "Not set" } ?: "Not set",
                onClick = onNameClick
            )

            Divider(color = Color(0xFFE0E0E0), modifier = Modifier.padding(vertical = 8.dp))

            SettingsItem(
                icon = Icons.Default.Wc,
                title = "Gender",
                subtitle = currentUserData?.gender?.ifBlank { "Not set" } ?: "Not set",
                onClick = onGenderClick
            )

            Divider(color = Color(0xFFE0E0E0), modifier = Modifier.padding(vertical = 8.dp))

            SettingsItem(
                icon = Icons.Default.Cake,
                title = "Date of Birth",
                subtitle = currentUserData?.dateOfBirth?.ifBlank { "Not set" } ?: "Not set",
                onClick = onDateOfBirthClick
            )
        }
    }
}

@Composable
fun PaymentMethodsSection(onPaymentMethodsClick: () -> Unit) {
    val savedCards = AuthRepository.getSavedCards()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Payment Methods",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingsItem(
                icon = Icons.Default.CreditCard,
                title = "Manage Payment Methods",
                subtitle = "${savedCards.size} saved card${if (savedCards.size != 1) "s" else ""}",
                onClick = onPaymentMethodsClick
            )
        }
    }
}

@Composable
fun SecuritySection(
    onChangePasswordClick: () -> Unit,
    onSecurityQuestionClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Security",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingsItem(
                icon = Icons.Default.Lock,
                title = "Change Password",
                subtitle = "Update your account password",
                onClick = onChangePasswordClick
            )

            Divider(color = Color(0xFFE0E0E0), modifier = Modifier.padding(vertical = 8.dp))

            SettingsItem(
                icon = Icons.Default.Security,
                title = "Change Security Question",
                subtitle = "Update your security question and answer",
                onClick = onSecurityQuestionClick
            )
        }
    }
}

@Composable
fun AccountActionsSection(
    onChaletSwitchClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Account Actions",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingsItem(
                icon = Icons.Default.Business,
                title = "Change to Chalet",
                subtitle = "Switch to chalet owner account",
                onClick = onChaletSwitchClick
            )

            Divider(color = Color(0xFFE0E0E0), modifier = Modifier.padding(vertical = 8.dp))

            SettingsItem(
                icon = Icons.Default.DeleteForever,
                title = "Delete Account",
                subtitle = "Permanently delete your account",
                onClick = onDeleteAccountClick,
                isDestructive = true
            )
        }
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false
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
            tint = if (isDestructive) Color.Red else Color(0xFF666666),
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDestructive) Color.Red else Color.Black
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