package com.example.assignmenttest.ProfilePage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.assignmenttest.Repository.AuthRepository
import com.example.assignmenttest.TopBar

@Composable
fun SettingsPage(navController: NavController) {
    var showNameDialog by remember { mutableStateOf(false) }
    var showGenderDialog by remember { mutableStateOf(false) }
    var showDateOfBirthDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showSecurityQuestionDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showChaletSwitchDialog by remember { mutableStateOf(false) }


    val currentUserData by AuthRepository.currentUserData

    if (currentUserData == null) {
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
        TopBar(
            title = "Settings",
            navController = navController,
            showBack = true
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            PersonalInfoSection(
                currentUserData = currentUserData,
                onNameClick = { showNameDialog = true },
                onGenderClick = { showGenderDialog = true },
                onDateOfBirthClick = { showDateOfBirthDialog = true }
            )

            Spacer(modifier = Modifier.height(16.dp))

            PaymentMethodsSection(
                onPaymentMethodsClick = {
                    navController.navigate("payment_methods")
                }
            )

            Spacer(modifier = Modifier.height(16.dp))


            SecuritySection(
                onChangePasswordClick = { showPasswordDialog = true },
                onSecurityQuestionClick = { showSecurityQuestionDialog = true }
            )

            Spacer(modifier = Modifier.height(16.dp))


            AccountActionsSection(
                onChaletSwitchClick = { showChaletSwitchDialog = true },
                onDeleteAccountClick = { showDeleteAccountDialog = true }
            )

            Spacer(modifier = Modifier.height(80.dp))
        }
    }


    if (showNameDialog) {
        FullNameDialog(
            onDismiss = { showNameDialog = false },
            onConfirm = { firstName, lastName ->
                val fullName = "$firstName $lastName".trim()
                AuthRepository.updateUserName(fullName) { success ->
                }
                showNameDialog = false
            }
        )
    }

    if (showGenderDialog) {
        GenderSelectionDialog(
            onDismiss = { showGenderDialog = false },
            onConfirm = { gender ->
                AuthRepository.updateUserGender(gender) { success ->
                }
                showGenderDialog = false
            }
        )
    }

    if (showDateOfBirthDialog) {
        DateOfBirthDialog(
            onDismiss = { showDateOfBirthDialog = false },
            onConfirm = { date ->
                AuthRepository.updateUserDateOfBirth(date) { success ->
                }
                showDateOfBirthDialog = false
            }
        )
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { showPasswordDialog = false },
            onConfirm = { currentPassword, newPassword ->
                AuthRepository.changePassword(currentPassword, newPassword) { success, error ->
                }
                showPasswordDialog = false
            }
        )
    }

    if (showSecurityQuestionDialog) {
        SecurityQuestionDialog(
            onDismiss = { showSecurityQuestionDialog = false },
            onConfirm = { question, answer, password ->
                AuthRepository.updateSecurityQuestion(question, answer, password) { success, error ->
                }
                showSecurityQuestionDialog = false
            }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            onDismiss = { showDeleteAccountDialog = false },
            onConfirm = { password ->
                AuthRepository.deleteAccount(password) { success, error ->
                    if (success) {
                        navController.navigate("welcome") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
                showDeleteAccountDialog = false
            }
        )
    }

    if (showChaletSwitchDialog) {
        ChaletSwitchDialog(
            onDismiss = { showChaletSwitchDialog = false },
            onConfirm = {
                showChaletSwitchDialog = false
                navController.navigate("admin_main") {
                    popUpTo("main") { inclusive = false }
                }
            }
        )
    }
}