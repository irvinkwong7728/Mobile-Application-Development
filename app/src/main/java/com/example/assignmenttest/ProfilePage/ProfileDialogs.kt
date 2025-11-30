package com.example.assignmenttest.ProfilePage

import android.util.Patterns
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.assignmenttest.Repository.AuthRepository
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PhoneEditDialog(
    currentPhone: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var phoneText by remember { mutableStateOf(if (currentPhone == "Not provided") "" else currentPhone) }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = null,
                tint = Color(0xFF4CAF50)
            )
        },
        title = {
            Text(
                text = if (currentPhone == "Not provided") "Bind Phone Number" else "Change Phone Number",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = if (currentPhone == "Not provided")
                        "Please enter your phone number to bind it to your account:"
                    else
                        "Enter your new phone number:",
                    fontSize = 14.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = phoneText,
                    onValueChange = {
                        phoneText = it
                        isError = false
                        errorMessage = null
                    },
                    label = { Text("Phone Number") },
                    placeholder = { Text("Enter phone number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = isError,
                    supportingText = if (errorMessage != null) {
                        { Text(errorMessage!!, color = MaterialTheme.colorScheme.error) }
                    } else null,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isLoading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color(0xFF4CAF50)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Validating phone number...",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (phoneText.isBlank()) {
                        isError = true
                        errorMessage = "Please enter a phone number"
                    } else if (phoneText.length < 8) {
                        isError = true
                        errorMessage = "Please enter a valid phone number"
                    } else {
                        isLoading = true

                        AuthRepository.updateUserPhone(phoneText) { success, error ->
                            isLoading = false
                            if (success) {
                                onConfirm(phoneText)
                            } else {
                                isError = true
                                errorMessage = error ?: "Failed to update phone number"
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White
                    )
                } else {
                    Text(
                        text = if (currentPhone == "Not provided") "Bind" else "Update",
                        color = Color.White
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Cancel", color = Color.Gray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun EmailChangeDialog(
    currentEmail: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var newEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isEmailError by remember { mutableStateOf(false) }
    var isPasswordError by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.Email,
                contentDescription = null,
                tint = Color(0xFF2196F3)
            )
        },
        title = {
            Text(
                text = "Change Email Address",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Current email: $currentEmail",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Enter your new email and current password to update your email address:",
                    fontSize = 14.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = newEmail,
                    onValueChange = {
                        newEmail = it
                        isEmailError = false
                        errorMessage = null
                        successMessage = null
                    },
                    label = { Text("New Email") },
                    placeholder = { Text("Enter new email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = isEmailError,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        isPasswordError = false
                        errorMessage = null
                        successMessage = null
                    },
                    label = { Text("Current Password") },
                    placeholder = { Text("Enter current password") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation(),
                    isError = isPasswordError,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                if (successMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = successMessage!!,
                        color = Color(0xFF4CAF50),
                        fontSize = 12.sp
                    )
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }


                if (isLoading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color(0xFF2196F3)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Updating email...",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    var hasError = false
                    if (newEmail.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                        isEmailError = true
                        errorMessage = "Please enter a valid email address"
                        hasError = true
                    }
                    if (newEmail == currentEmail) {
                        isEmailError = true
                        errorMessage = "New email must be different from current email"
                        hasError = true
                    }
                    if (password.isBlank()) {
                        isPasswordError = true
                        errorMessage = "Password is required"
                        hasError = true
                    }
                    if (!hasError) {
                        isLoading = true

                        AuthRepository.updateUserEmail(newEmail, password) { success, message ->
                            isLoading = false
                            if (success) {
                                successMessage = message ?: "Email updated successfully!"
                                GlobalScope.launch {
                                    delay(1500)
                                    onConfirm(newEmail, password)
                                }
                            } else {
                                errorMessage = message ?: "Failed to update email"
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                enabled = !isLoading && successMessage == null
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White
                    )
                } else {
                    Text("Update Email", color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text(
                    text = if (successMessage != null) "Done" else "Cancel",
                    color = Color.Gray
                )
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun LogoutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isAdmin: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Logout,
                contentDescription = null,
                tint = Color(0xFFFF5722)
            )
        },
        title = {
            Text(
                text = if (isAdmin) "Admin Logout" else "Logout",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                if (isAdmin)
                    "Are you sure you want to logout from the admin panel?"
                else
                    "Are you sure you want to logout from your account?"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5722)
                )
            ) {
                Text("Logout", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun LanguageSelectionDialog(
    currentLanguages: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val availableLanguages = listOf(
        "English", "Bahasa Malaysia", "中文 (Chinese)", "தமிழ் (Tamil)",
        "हिन्दी (Hindi)", "Español (Spanish)", "Français (French)",
        "Deutsch (German)", "日本語 (Japanese)", "한국어 (Korean)"
    )

    var selectedLanguages by remember {
        mutableStateOf(currentLanguages.toSet())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Languages", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.height(300.dp)) {
                Text(
                    text = "Select languages you can communicate with guests:",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn {
                    items(availableLanguages) { language ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedLanguages = if (selectedLanguages.contains(language)) {
                                        selectedLanguages - language
                                    } else {
                                        selectedLanguages + language
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selectedLanguages.contains(language),
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF4CAF50))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = language, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedLanguages.toList()) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                enabled = selectedLanguages.isNotEmpty()
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp)
    )
}