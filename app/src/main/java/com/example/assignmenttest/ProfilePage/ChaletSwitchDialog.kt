package com.example.assignmenttest.ProfilePage

import android.util.Log
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.assignmenttest.Repository.AuthRepository
import com.example.assignmenttest.Repository.AuthRepository.switchToAdminRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChaletSwitchDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var isLoading by remember { mutableStateOf(false) }
    var showPhoneInput by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val currentUser = AuthRepository.currentUserData.value
    val currentUserPhone = currentUser?.phone ?: ""

    if (currentUser == null) {
        return
    }

    if (!showPhoneInput && !showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoading) onDismiss() },
            icon = {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50)
                )
            },
            title = {
                Text(
                    text = "Switch to Chalet Owner",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    if (isLoading) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF4CAF50)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Checking account status...", fontSize = 14.sp, color = Color.Gray)
                        }
                    } else {
                        Text(
                            text = "You are about to switch your account to a chalet owner account. This will allow you to:",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "• List your properties\n• Manage bookings\n• View earnings\n• Access host tools",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "We'll check if you already have a chalet owner account.",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isLoading = true

                        // Check if user already has admin account
                        FirebaseFirestore.getInstance()
                            .collection("admins")
                            .document(currentUser.email)
                            .get()
                            .addOnSuccessListener { document ->
                                isLoading = false

                                if (document.exists()) {
                                    // User already has admin account, switch role directly
                                    AuthRepository.switchToAdminRole { success, error ->
                                        if (success) {
                                            onConfirm() // Navigate to admin_main
                                        } else {
                                            Log.e("ChaletSwitch", "Failed to switch to admin role: $error")
                                        }
                                    }
                                } else {
                                    // User doesn't have admin account, check phone number
                                    if (currentUserPhone.isBlank()) {
                                        // No phone number, require input
                                        showPhoneInput = true
                                    } else {
                                        // Has phone number, ask if want to create admin account
                                        showConfirmDialog = true
                                    }
                                }
                            }
                            .addOnFailureListener { exception ->
                                isLoading = false
                                Log.e("ChaletSwitch", "Error checking admin account: ${exception.message}")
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
                        Text("Continue", color = Color.White)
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

    // Phone number input dialog
    if (showPhoneInput) {
        AlertDialog(
            onDismissRequest = {
                showPhoneInput = false
                onDismiss()
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50)
                )
            },
            title = {
                Text(
                    text = "Phone Number Required",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "To become a chalet owner, we need your phone number for guest communication:",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it
                            phoneError = null
                        },
                        label = { Text("Phone Number") },
                        placeholder = { Text("Enter your phone number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = phoneError != null,
                        supportingText = if (phoneError != null) {
                            { Text(phoneError!!, color = MaterialTheme.colorScheme.error) }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    if (isLoading) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color(0xFF4CAF50)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Creating chalet owner account...", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (phoneNumber.isBlank()) {
                            phoneError = "Please enter your phone number"
                            return@Button
                        }

                        if (phoneNumber.length < 8) {
                            phoneError = "Please enter a valid phone number"
                            return@Button
                        }

                        isLoading = true
                        phoneError = null

                        // Create admin account
                        val adminData = hashMapOf<String, Any>(
                            "email" to currentUser.email,
                            "name" to currentUser.name,
                            "phone" to phoneNumber,
                            "role" to "admin",
                            "languages" to arrayListOf("English"),
                            "adminMemberSince" to SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(
                                Date()
                            ),
                            "createdAt" to Timestamp.now(),
                            "savedCards" to arrayListOf<Map<String, Any>>()
                        )

                        FirebaseFirestore.getInstance()
                            .collection("admins")
                            .document(currentUser.email)
                            .set(adminData)
                            .addOnSuccessListener {
                                isLoading = false
                                showPhoneInput = false
                                onConfirm() // Navigate to admin_main
                            }
                            .addOnFailureListener { exception ->
                                isLoading = false
                                phoneError = "Failed to create account: ${exception.message}"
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
                        Text("Create Account", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPhoneInput = false
                        onDismiss()
                    },
                    enabled = !isLoading
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // Confirm create account dialog
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showConfirmDialog = false
                onDismiss()
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50)
                )
            },
            title = {
                Text(
                    text = "Create Chalet Owner Account",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "We found your phone number: $currentUserPhone",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Do you want to create a chalet owner account with this information?",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )

                    if (isLoading) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color(0xFF4CAF50)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Creating account...", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isLoading = true

                        // Create admin account
                        val adminData = hashMapOf<String, Any>(
                            "email" to currentUser.email,
                            "name" to currentUser.name,
                            "phone" to currentUserPhone,
                            "role" to "admin",
                            "languages" to arrayListOf("English"),
                            "adminMemberSince" to SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(
                                Date()
                            ),
                            "createdAt" to Timestamp.now(),
                            "savedCards" to arrayListOf<Map<String, Any>>()
                        )

                        FirebaseFirestore.getInstance()
                            .collection("admins")
                            .document(currentUser.email)
                            .set(adminData)
                            .addOnSuccessListener {
                                isLoading = false
                                showConfirmDialog = false
                                onConfirm() // Navigate to admin_main
                            }
                            .addOnFailureListener { exception ->
                                isLoading = false
                                Log.e("ChaletSwitch", "Failed to create admin account: ${exception.message}")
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
                        Text("Yes, Create", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onDismiss()
                    },
                    enabled = !isLoading
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}