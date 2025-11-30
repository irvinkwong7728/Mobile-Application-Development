package com.example.assignmenttest.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlin.collections.set
import com.example.assignmenttest.Repository.*
import com.example.assignmenttest.TopBar

enum class LoginRole {
    USER,
    ADMIN
}

// Security questions list
val securityQuestions = listOf(
    "What is the name of your first pet?",
    "What city were you born in?",
    "What is your favorite food?",
    "What is the name of your favorite teacher?",
    "What is the title of the first movie you watched in a cinema?",
    "What was the make of your first car (or bike)?",
    "What is your favorite travel destination?",
    "What is the name of your best childhood friend?"
)

@Composable
fun SignUpPage(
    navController: NavController,
    role: LoginRole
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showRoleConflictDialog by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPassword by remember { mutableStateOf("") }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    // Security question states
    var selectedSecurityQuestion by remember { mutableStateOf("") }
    var securityAnswer by remember { mutableStateOf("") }
    var showSecurityDropdown by remember { mutableStateOf(false) }

    val languages = listOf("English", "Malay", "Chinese", "Tamil", "Others")
    val selectedLanguages = remember { mutableStateMapOf<String, Boolean>() }

    // Role conflict dialog
    if (showRoleConflictDialog) {
        AlertDialog(
            onDismissRequest = { showRoleConflictDialog = false },
            title = { Text("Email Already Exists") },
            text = {
                Text("This email is already registered with a different role. Would you like to add ${if (role == LoginRole.USER) "user" else "admin"} access to this existing account?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRoleConflictDialog = false
                        val chosenLanguages = if (role == LoginRole.ADMIN) {
                            selectedLanguages.filter { it.value }.map { it.key }
                        } else null

                        AuthRepository.addRoleToExistingAccount(
                            email = email,
                            password = password,
                            newRole = if (role == LoginRole.USER) "user" else "admin",
                            name = name,
                            phone = if (role == LoginRole.ADMIN) phone else "",
                            languages = chosenLanguages,
                            securityQuestion = selectedSecurityQuestion,
                            securityAnswer = securityAnswer
                        ) { success, errorMsg ->
                            if (success) {
                                if (role == LoginRole.USER) {
                                    // Auto-login the user after successful registration
                                    AuthRepository.loginAs(email, password, "user") { loginSuccess, loginError ->
                                        if (loginSuccess) {
                                            navController.navigate("main") {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        } else {
                                            error = loginError ?: "Registration successful but login failed"
                                        }
                                    }
                                } else {
                                    AuthRepository.loginAs(email, password, "admin") { loginSuccess, loginError ->
                                        if (loginSuccess) {
                                            navController.navigate("admin_main")
                                        } else {
                                            error = loginError ?: "Registration successful but login failed"
                                        }
                                    }
                                }
                            } else {
                                error = errorMsg
                            }
                        }
                    }
                ) {
                    Text("Yes, Add Role")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRoleConflictDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopBar(
            title = if (role == LoginRole.USER) "User Sign Up" else "Admin Sign Up",
            navController = navController,
            showBack = true
        )

        // Add scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp) // Reduced spacing
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = {
                    Text(if (role == LoginRole.USER) "User Name" else "Chalet Admin Name")
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email *") },
                modifier = Modifier.fillMaxWidth()
            )

            // Only show phone field for admin role
            if (role == LoginRole.ADMIN) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number *") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Password field with visibility toggle
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password *") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible }
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Confirm Password *") },
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(
                        onClick = { confirmPasswordVisible = !confirmPasswordVisible }
                    ) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            // Security Question Section
            Text("Security Question *", fontWeight = FontWeight.Bold, fontSize = 16.sp)

            // Security Question Dropdown
            OutlinedTextField(
                value = selectedSecurityQuestion,
                onValueChange = { },
                label = { Text("Select Security Question") },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSecurityDropdown = !showSecurityDropdown },
                enabled = false,
                trailingIcon = {
                    IconButton(onClick = { showSecurityDropdown = !showSecurityDropdown }) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Dropdown"
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = Color.Black,
                    disabledBorderColor = Color.Gray,
                    disabledLabelColor = Color.Gray
                )
            )

            DropdownMenu(
                expanded = showSecurityDropdown,
                onDismissRequest = { showSecurityDropdown = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                securityQuestions.forEach { question ->
                    DropdownMenuItem(
                        text = { Text(question) },
                        onClick = {
                            selectedSecurityQuestion = question
                            showSecurityDropdown = false
                        }
                    )
                }
            }

            OutlinedTextField(
                value = securityAnswer,
                onValueChange = { securityAnswer = it },
                label = { Text("Security Answer *") },
                modifier = Modifier.fillMaxWidth()
            )

            // Language selection for admin
            if (role == LoginRole.ADMIN) {
                Text("Languages Spoken:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                languages.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        row.forEachIndexed { index, lang ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Checkbox(
                                    checked = selectedLanguages[lang] ?: false,
                                    onCheckedChange = { selectedLanguages[lang] = it }
                                )
                                Text(lang, fontSize = 14.sp) // Reduced font size
                            }
                            if (index == 0 && row.size == 2) {
                                Spacer(modifier = Modifier.width(16.dp)) // Reduced spacing
                            }
                        }
                    }
                }
            }

            // Error message
            error?.let {
                Text(text = it, color = Color.Red, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sign Up Button - This should now be visible
            Button(
                onClick = {
                    if (password != confirmPassword) {
                        error = "Passwords do not match"
                        return@Button
                    }

                    if (selectedSecurityQuestion.isBlank()) {
                        error = "Please select a security question"
                        return@Button
                    }

                    if (securityAnswer.isBlank()) {
                        error = "Please provide a security answer"
                        return@Button
                    }

                    // Validate required fields based on role
                    val requiredFieldsEmpty = if (role == LoginRole.USER) {
                        name.isBlank() || email.isBlank() || password.isBlank()
                    } else {
                        name.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank()
                    }

                    if (requiredFieldsEmpty) {
                        error = "Please fill all required fields"
                    } else {
                        val chosenLanguages = if (role == LoginRole.ADMIN) {
                            selectedLanguages.filter { it.value }.map { it.key }
                        } else null

                        AuthRepository.registerUser(
                            email = email,
                            password = password,
                            name = name,
                            phone = if (role == LoginRole.ADMIN) phone else "",
                            role = if (role == LoginRole.USER) "user" else "admin",
                            languages = chosenLanguages,
                            securityQuestion = selectedSecurityQuestion,
                            securityAnswer = securityAnswer
                        ) { success, errorMsg ->
                            if (success) {
                                if (role == LoginRole.USER) {
                                    navController.navigate("user_login")
                                } else {
                                    // Auto-login admin after successful registration
                                    AuthRepository.loginAs(email, password, "admin") { loginSuccess, loginError ->
                                        if (loginSuccess) {
                                            navController.navigate("admin_main")
                                        } else {
                                            error = loginError ?: "Registration successful but login failed"
                                        }
                                    }
                                }
                            } else {
                                // Handle different types of errors
                                when {
                                    errorMsg?.contains("already registered") == true &&
                                            errorMsg.contains("Do you want to add") -> {
                                        showRoleConflictDialog = true
                                    }
                                    errorMsg?.contains("phone number is already bound") == true -> {
                                        error = errorMsg
                                    }
                                    else -> {
                                        error = errorMsg
                                    }
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB347)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "Sign Up",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
            }

            // Add some bottom padding to ensure the button is always accessible
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun LoginPage(
    title: String,
    role: LoginRole,
    navController: NavController,
    onLoginClick: (String, String) -> Unit,
    onSignUpClick: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopBar(title = title, navController = navController, showBack = true)

        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFFB347),
                    focusedLabelColor = Color(0xFFFFB347)
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible }
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFFB347),
                    focusedLabelColor = Color(0xFFFFB347)
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Forgot Password Link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Forgot Password?",
                    fontSize = 14.sp,
                    color = Color.Blue,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        navController.navigate("forgot_password/${if (role == LoginRole.USER) "user" else "admin"}")
                    }
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = {
                    errorMessage = null
                    val roleString = if (role == LoginRole.USER) "user" else "admin"

                    AuthRepository.loginAs(email, password, roleString) { success, error ->
                        if (success) {
                            if (role == LoginRole.USER) {
                                navController.navigate("main")
                            } else {
                                navController.navigate("admin_main")
                            }
                        } else {
                            errorMessage = error ?: "Invalid $roleString email or password"
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB347)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "Login",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
            }

            errorMessage?.let {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = it, color = Color.Red, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row {
                Text("No account? ", fontSize = 14.sp, color = Color.Black)
                Text(
                    text = "Sign up",
                    fontSize = 14.sp,
                    color = Color.Blue,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { onSignUpClick() }
                )
            }
        }
    }
}

@Composable
fun ForgotPasswordPage(
    navController: NavController,
    role: String
) {
    var email by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) } // 1: Email, 2: Security Question, 3: New Password
    var securityQuestion by remember { mutableStateOf("") }
    var securityAnswer by remember { mutableStateOf("") }
    var userSecurityAnswer by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopBar(
            title = "Reset Password",
            navController = navController,
            showBack = true
        )

        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            when (step) {
                1 -> {
                    // Step 1: Email verification
                    Text(
                        text = "Enter your email address",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFFB347),
                            focusedLabelColor = Color(0xFFFFB347)
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (email.isBlank()) {
                                errorMessage = "Please enter your email"
                                return@Button
                            }

                            AuthRepository.getSecurityQuestion(email, role) { success, question, error ->
                                if (success && question != null) {
                                    securityQuestion = question
                                    step = 2
                                    errorMessage = null
                                } else {
                                    errorMessage = error ?: "Email not found"
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB347)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Next", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                    }
                }

                2 -> {
                    // Step 2: Security question
                    Text(
                        text = "Answer your security question",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    Text(
                        text = securityQuestion,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )

                    OutlinedTextField(
                        value = userSecurityAnswer,
                        onValueChange = { userSecurityAnswer = it },
                        label = { Text("Your Answer") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFFB347),
                            focusedLabelColor = Color(0xFFFFB347)
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (userSecurityAnswer.isBlank()) {
                                errorMessage = "Please answer the security question"
                                return@Button
                            }

                            AuthRepository.verifySecurityAnswer(email, role, userSecurityAnswer) { success, error ->
                                if (success) {
                                    step = 3
                                    errorMessage = null
                                } else {
                                    errorMessage = error ?: "Incorrect answer"
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB347)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Verify", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                    }
                }

                3 -> {
                    // Step 3: New password
                    Text(
                        text = "Create a new password",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFFB347),
                            focusedLabelColor = Color(0xFFFFB347)
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = confirmNewPassword,
                        onValueChange = { confirmNewPassword = it },
                        label = { Text("Confirm New Password") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Icon(
                                    imageVector = if (confirmPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFFB347),
                            focusedLabelColor = Color(0xFFFFB347)
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (newPassword.isBlank() || confirmNewPassword.isBlank()) {
                                errorMessage = "Please fill all fields"
                                return@Button
                            }

                            if (newPassword != confirmNewPassword) {
                                errorMessage = "Passwords do not match"
                                return@Button
                            }

                            if (newPassword.length < 6) {
                                errorMessage = "Password must be at least 6 characters"
                                return@Button
                            }

                            AuthRepository.resetPasswordWithStoredPassword(
                                email,
                                newPassword,
                                newPassword,
                                onResult = { success, error ->
                                    if (success) {
                                        successMessage = "Password reset successfully!"
                                        errorMessage = null
                                        navController.navigate("${role}_login") {
                                            popUpTo("forgot_password/$role") { inclusive = true }
                                        }
                                    } else {
                                        errorMessage = error ?: "Failed to reset password"
                                    }
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB347)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Reset Password", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                    }
                }
            }

            errorMessage?.let {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = it, color = Color.Red, fontSize = 14.sp)
            }

            successMessage?.let {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = it, color = Color.Green, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))

            TextButton(
                onClick = { navController.popBackStack() }
            ) {
                Text(
                    text = "Back to Login",
                    fontSize = 14.sp,
                    color = Color.Blue,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }
}