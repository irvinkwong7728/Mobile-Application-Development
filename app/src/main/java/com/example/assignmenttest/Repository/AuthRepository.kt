package com.example.assignmenttest.Repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log
import java.util.UUID
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

object AuthRepository {

    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    var currentUser: FirebaseUser? = null
        private set

    var currentUserData: MutableState<UserData?> = mutableStateOf(null)
        private set


    data class SavedCard(
        val id: String = UUID.randomUUID().toString(),
        val cardNumber: String,
        val cardholderName: String,
        val expiryDate: String,
        val cardType: String,
        val isDefault: Boolean = false,
        val createdAt: Long = System.currentTimeMillis()
    ) {
        fun getMaskedCardNumber(): String {
            return if (cardNumber.length >= 4) {
                "**** **** **** ${cardNumber.takeLast(4)}"
            } else cardNumber
        }
    }

    data class UserData(
        val email: String,
        val name: String,
        val phone: String,
        val role: String,
        val languages: List<String>? = null,
        val adminMemberSince: String? = null,
        val savedCards: List<SavedCard>? = null,
        val firstName: String = "",
        val lastName: String = "",
        val gender: String = "",
        val dateOfBirth: String = "",
        val avatarUrl: String = DEFAULT_AVATAR_URL
    )

    data class AvatarOption(
        val id: String,
        val url: String
    )

    val avatarOptions = listOf(
        AvatarOption("1", "https://cdn-icons-png.flaticon.com/128/9308/9308872.png"),
        AvatarOption("2", "https://cdn-icons-png.flaticon.com/128/9308/9308891.png"),
        AvatarOption("3", "https://cdn-icons-png.flaticon.com/128/9308/9308978.png"),
        AvatarOption("4", "https://cdn-icons-png.flaticon.com/128/9308/9308920.png"),
        AvatarOption("5", "https://cdn-icons-png.flaticon.com/128/9308/9308986.png"),
        AvatarOption("6", "https://cdn-icons-png.flaticon.com/128/9308/9308985.png"),
        AvatarOption("7", "https://cdn-icons-png.flaticon.com/128/4322/4322991.png"),
        AvatarOption("8", "https://cdn-icons-png.flaticon.com/128/1326/1326390.png")
    )

    const val DEFAULT_AVATAR_URL = "https://cdn-icons-png.flaticon.com/128/1326/1326390.png"

    fun getSecurityQuestion(email: String, role: String, onResult: (Boolean, String?, String?) -> Unit) {
        val collection = if (role == "admin") "admins" else "users"

        firestore.collection(collection)
            .document(email)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val securityQuestion = document.getString("securityQuestion")
                    if (securityQuestion != null && securityQuestion.isNotBlank()) {
                        onResult(true, securityQuestion, null)
                    } else {
                        onResult(false, null, "No security question found for this account")
                    }
                } else {
                    onResult(false, null, "Account not found")
                }
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to get security question: ${exception.message}")
                onResult(false, null, "Failed to retrieve security question: ${exception.message}")
            }
    }

    fun verifySecurityAnswer(email: String, role: String, userAnswer: String, onResult: (Boolean, String?) -> Unit) {
        val collection = if (role == "admin") "admins" else "users"

        firestore.collection(collection)
            .document(email)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val storedAnswer = document.getString("securityAnswer")
                    if (storedAnswer != null && storedAnswer.lowercase() == userAnswer.lowercase()) {
                        onResult(true, null)
                    } else {
                        onResult(false, "Security answer is incorrect")
                    }
                } else {
                    onResult(false, "Account not found")
                }
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to verify security answer: ${exception.message}")
                onResult(false, "Failed to verify answer: ${exception.message}")
            }
    }

    fun updateSecurityQuestion(
        newQuestion: String,
        newAnswer: String,
        currentPassword: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false, "No user logged in")
            return
        }

        val email = currentUserDataValue.email
        Log.d("AuthRepository", "Updating security question for: $email, role: ${currentUserDataValue.role}")

        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        currentUser.reauthenticate(credential)
            .addOnCompleteListener { reauthTask ->
                if (reauthTask.isSuccessful) {
                    Log.d("AuthRepository", "Re-authentication successful")

                    val collection = if (currentUserDataValue.role == "admin") "admins" else "users"


                    val updateData = hashMapOf<String, Any>(
                        "securityQuestion" to newQuestion,
                        "securityAnswer" to newAnswer
                    )

                    firestore.collection(collection)
                        .document(email)
                        .set(updateData, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener {
                            Log.d("AuthRepository", "Security question updated successfully")
                            onResult(true, null)
                        }
                        .addOnFailureListener { exception ->
                            Log.e("AuthRepository", "Failed to update security question: ${exception.message}")
                            onResult(false, "Failed to update: ${exception.message}")
                        }
                } else {
                    Log.e("AuthRepository", "Re-authentication failed: ${reauthTask.exception?.message}")
                    onResult(false, "Current password is incorrect")
                }
            }
    }

    fun resetPasswordWithStoredPassword(
        email: String,
        role: String,
        newPassword: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val collection = if (role == "admin") "admins" else "users"
        firestore.collection(collection).document(email).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val storedPassword = document.getString("password")
                    if (storedPassword != null) {
                        firebaseAuth.signInWithEmailAndPassword(email, storedPassword)
                            .addOnSuccessListener {
                                val user = firebaseAuth.currentUser
                                if (user != null) {
                                    user.updatePassword(newPassword)
                                        .addOnCompleteListener { task ->
                                            if (task.isSuccessful) {
                                                firestore.collection(collection).document(email)
                                                    .update("password", newPassword)

                                                onResult(true, null)
                                            } else {
                                                onResult(false, task.exception?.message)
                                            }
                                        }
                                } else {
                                    onResult(false, "User not authenticated")
                                }
                            }
                            .addOnFailureListener { e ->
                                onResult(false, "Login failed: ${e.message}")
                            }
                    } else {
                        onResult(false, "No stored password found")
                    }
                } else {
                    onResult(false, "Account not found")
                }
            }
            .addOnFailureListener { e ->
                onResult(false, "Failed to fetch user: ${e.message}")
            }
    }


    fun updateUserAvatar(avatarUrl: String, onResult: (Boolean) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false)
            return
        }

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"
        val email = currentUserDataValue.email

        firestore.collection(collection)
            .document(email)
            .update("avatarUrl", avatarUrl)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Avatar updated successfully")
                currentUserData.value = currentUserDataValue.copy(avatarUrl = avatarUrl)
                onResult(true)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to update avatar: ${exception.message}")
                onResult(false)
            }
    }

    fun updateUserName(fullName: String, onResult: (Boolean) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false)
            return
        }

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"
        val email = currentUserDataValue.email

        firestore.collection(collection)
            .document(email)
            .update("name", fullName)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Name updated successfully")
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName)
                    .build()

                currentUser.updateProfile(profileUpdates)
                    .addOnCompleteListener { profileTask ->
                        if (profileTask.isSuccessful) {
                            Log.d("AuthRepository", "Firebase Auth display name updated")
                        }
                    }

                currentUserData.value = currentUserDataValue.copy(name = fullName)
                onResult(true)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to update name: ${exception.message}")
                onResult(false)
            }
    }

    fun updateUserGender(gender: String, onResult: (Boolean) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false)
            return
        }

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"
        val email = currentUserDataValue.email

        firestore.collection(collection)
            .document(email)
            .update("gender", gender)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Gender updated successfully")
                currentUserData.value = currentUserDataValue.copy(gender = gender)
                onResult(true)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to update gender: ${exception.message}")
                onResult(false)
            }
    }

    fun updateUserDateOfBirth(dateOfBirth: String, onResult: (Boolean) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false)
            return
        }

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"
        val email = currentUserDataValue.email

        firestore.collection(collection)
            .document(email)
            .update("dateOfBirth", dateOfBirth)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Date of birth updated successfully")
                currentUserData.value = currentUserDataValue.copy(dateOfBirth = dateOfBirth)
                onResult(true)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to update date of birth: ${exception.message}")
                onResult(false)
            }
    }

    fun changePassword(currentPassword: String, newPassword: String, onResult: (Boolean, String?) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false, "No user logged in")
            return
        }

        val email = currentUserDataValue.email

        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        currentUser.reauthenticate(credential)
            .addOnCompleteListener { reauthTask ->
                if (reauthTask.isSuccessful) {
                    Log.d("AuthRepository", "Re-authentication successful")

                    currentUser.updatePassword(newPassword)
                        .addOnCompleteListener { updateTask ->
                            if (updateTask.isSuccessful) {
                                Log.d("AuthRepository", "Password updated successfully")
                                onResult(true, null)
                            } else {
                                val errorMessage = updateTask.exception?.message ?: "Unknown error"
                                Log.e("AuthRepository", "Failed to update password: $errorMessage")
                                onResult(false, "Failed to update password: $errorMessage")
                            }
                        }
                } else {
                    val errorMessage = reauthTask.exception?.message ?: "Authentication failed"
                    Log.e("AuthRepository", "Re-authentication failed: $errorMessage")
                    onResult(false, "Current password is incorrect")
                }
            }
    }

    fun deleteAccount(password: String, onResult: (Boolean, String?) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false, "No user logged in")
            return
        }

        val email = currentUserDataValue.email
        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"

        val credential = EmailAuthProvider.getCredential(email, password)
        currentUser.reauthenticate(credential)
            .addOnCompleteListener { reauthTask ->
                if (reauthTask.isSuccessful) {
                    Log.d("AuthRepository", "Re-authentication successful for account deletion")

                    firestore.collection(collection)
                        .document(email)
                        .delete()
                        .addOnSuccessListener {
                            Log.d("AuthRepository", "User data deleted from Firestore")


                            currentUser.delete()
                                .addOnCompleteListener { deleteTask ->
                                    if (deleteTask.isSuccessful) {
                                        Log.d("AuthRepository", "User account deleted successfully")
                                        this.currentUser = null
                                        this.currentUserData.value = null
                                        onResult(true, null)
                                    } else {
                                        val errorMessage = deleteTask.exception?.message ?: "Unknown error"
                                        Log.e("AuthRepository", "Failed to delete user account: $errorMessage")
                                        onResult(false, "Failed to delete account: $errorMessage")
                                    }
                                }
                        }
                        .addOnFailureListener { exception ->
                            Log.e("AuthRepository", "Failed to delete user data from Firestore: ${exception.message}")
                            onResult(false, "Failed to delete user data: ${exception.message}")
                        }
                } else {
                    val errorMessage = reauthTask.exception?.message ?: "Authentication failed"
                    Log.e("AuthRepository", "Re-authentication failed for account deletion: $errorMessage")
                    onResult(false, "Password is incorrect")
                }
            }
    }

    fun registerUser(
        email: String,
        password: String,
        name: String = "",
        phone: String = "",
        role: String = "user",
        languages: List<String>? = null,
        securityQuestion: String = "",
        securityAnswer: String = "",
        onResult: (Boolean, String?) -> Unit
    ) {
        Log.d("AuthRepository", "Attempting to register $role with email: $email")

        // If phone is provided for admin, check if it's already used
        if (role == "admin" && phone.isNotBlank()) {
            checkPhoneNumberExists(phone) { exists, existingEmail ->
                if (exists && existingEmail != null) {
                    onResult(false, "This phone number is already bound to another account ($existingEmail)")
                    return@checkPhoneNumberExists
                }

                // Phone is available, continue with registration
                proceedWithRegistration(email, password, name, phone, role, languages, securityQuestion, securityAnswer, onResult)
            }
        } else {
            // No phone validation needed for user role or empty phone
            proceedWithRegistration(email, password, name, phone, role, languages, securityQuestion, securityAnswer, onResult)
        }
    }

    // Extracted registration logic
    private fun proceedWithRegistration(
        email: String,
        password: String,
        name: String,
        phone: String,
        role: String,
        languages: List<String>?,
        securityQuestion: String,
        securityAnswer: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        // Check if email exists in Firestore
        checkEmailExists(email) { emailExists, existingRole ->
            if (emailExists) {
                if (existingRole == role) {
                    onResult(false, "This email is already registered as $role")
                } else {
                    // Email exists but different role - allow adding role
                    onResult(false, "This email is already registered as $existingRole. Do you want to add $role role?")
                }
                return@checkEmailExists
            }

            // Email doesn't exist, continue with Firebase Auth registration
            firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.d("AuthRepository", "$role registration successful")
                        currentUser = firebaseAuth.currentUser

                        // Update Firebase Auth displayName
                        if (name.isNotBlank()) {
                            val profileUpdates = UserProfileChangeRequest.Builder()
                                .setDisplayName(name)
                                .build()
                            currentUser?.updateProfile(profileUpdates)
                        }

                        // Save user info to Firestore
                        saveUserToFirestore(email, name, phone, role, languages, securityQuestion, securityAnswer, password, onResult)

                    } else {
                        // Handle existing Firebase Auth user
                        handleExistingAuthUser(email, password, name, phone, role, languages, securityQuestion, securityAnswer, onResult)
                    }
                }
        }
    }

    private fun checkEmailExists(email: String, onResult: (Boolean, String?) -> Unit) {

        firestore.collection("users").document(email).get()
            .addOnSuccessListener { userDoc ->
                if (userDoc.exists()) {
                    onResult(true, "user")
                } else {
                    firestore.collection("admins").document(email).get()
                        .addOnSuccessListener { adminDoc ->
                            if (adminDoc.exists()) {
                                onResult(true, "admin")
                            } else {
                                onResult(false, null)
                            }
                        }
                        .addOnFailureListener {
                            onResult(false, null)
                        }
                }
            }
            .addOnFailureListener {
                onResult(false, null)
            }
    }

    private fun handleExistingAuthUser(
        email: String,
        password: String,
        name: String,
        phone: String,
        role: String,
        languages: List<String>?,
        securityQuestion: String,
        securityAnswer: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { loginTask ->
                if (loginTask.isSuccessful) {
                    currentUser = firebaseAuth.currentUser
                    checkEmailExists(email) { exists, existingRole ->
                        if (exists && existingRole == role) {
                            onResult(false, "This email is already registered as $role")
                        } else {
                            saveUserToFirestore(email, name, phone, role, languages, securityQuestion, securityAnswer, password, onResult)

                        }
                    }
                } else {
                    val errorMessage = loginTask.exception?.message ?: "Unknown error"
                    Log.e("AuthRepository", "Registration/Login failed: $errorMessage")
                    onResult(false, "Registration failed: $errorMessage")
                }
            }
    }

    fun AuthRepository.switchToAdminRole(onResult: (Boolean, String?) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            onResult(false, "No current user")
            return
        }

        val email = currentUserDataValue.email

        firestore.collection("admins").document(email).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val savedCards = document.get("savedCards") as? List<Map<String, Any>> ?: emptyList()
                    val parsedSavedCards = savedCards.mapNotNull { cardMap ->
                        try {
                            SavedCard(
                                id = cardMap["id"] as? String ?: UUID.randomUUID().toString(),
                                cardNumber = cardMap["cardNumber"] as? String ?: "",
                                cardholderName = cardMap["cardholderName"] as? String ?: "",
                                expiryDate = cardMap["expiryDate"] as? String ?: "",
                                cardType = cardMap["cardType"] as? String ?: "",
                                isDefault = cardMap["isDefault"] as? Boolean ?: false,
                                createdAt = cardMap["createdAt"] as? Long ?: System.currentTimeMillis()
                            )
                        } catch (e: Exception) {
                            Log.e("AuthRepository", "Error parsing saved card: ${e.message}")
                            null
                        }
                    }

                    currentUserData.value = UserData(
                        email = email,
                        name = document.getString("name") ?: "",
                        phone = document.getString("phone") ?: "",
                        role = "admin",
                        languages = document.get("languages") as? List<String>,
                        adminMemberSince = document.getString("adminMemberSince"),
                        savedCards = parsedSavedCards,
                        gender = document.getString("gender") ?: "",
                        dateOfBirth = document.getString("dateOfBirth") ?: ""
                    )

                    Log.d("AuthRepository", "Successfully switched to admin role")
                    onResult(true, null)
                } else {
                    onResult(false, "Admin account not found")
                }
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to switch to admin role: ${exception.message}")
                onResult(false, "Failed to switch to admin role: ${exception.message}")
            }
    }

    private fun saveUserToFirestore(
        email: String,
        name: String,
        phone: String,
        role: String,
        languages: List<String>?,
        securityQuestion: String,
        securityAnswer: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val userData = hashMapOf<String, Any>(
            "email" to email,
            "name" to name,
            "phone" to phone,
            "role" to role,
            "avatarUrl" to DEFAULT_AVATAR_URL,
            "createdAt" to com.google.firebase.Timestamp.now(),
            "savedCards" to arrayListOf<Map<String, Any>>(),
            "securityQuestion" to securityQuestion,
            "securityAnswer" to securityAnswer,
            "password" to password
        )

        if (role == "admin") {
            userData["languages"] = languages ?: arrayListOf<String>()
            userData["adminMemberSince"] = java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
        }

        val collection = if (role == "admin") "admins" else "users"

        Log.d("AuthRepository", "Saving user data to $collection: $userData")

        firestore.collection(collection)
            .document(email)
            .set(userData)
            .addOnSuccessListener {
                Log.d("AuthRepository", "$role data saved to Firestore successfully")
                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to save $role data to Firestore: ${exception.message}")
                onResult(false, "Failed to save data: ${exception.message}")
            }
    }

    fun loginAs(email: String, password: String, role: String, onResult: (Boolean, String?) -> Unit) {
        Log.d("AuthRepository", "Attempting to login as $role with email: $email")

        firebaseAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    currentUser = firebaseAuth.currentUser

                    val collection = if (role == "admin") "admins" else "users"
                    firestore.collection(collection).document(email).get()
                        .addOnSuccessListener { document ->
                            if (document.exists()) {
                                val cardsData = document.get("savedCards") as? List<Map<String, Any>>
                                val savedCards = if (cardsData != null) {
                                    cardsData.mapNotNull { cardMap ->
                                        try {
                                            SavedCard(
                                                id = cardMap["id"] as? String ?: UUID.randomUUID().toString(),
                                                cardNumber = cardMap["cardNumber"] as? String ?: "",
                                                cardholderName = cardMap["cardholderName"] as? String ?: "",
                                                expiryDate = cardMap["expiryDate"] as? String ?: "",
                                                cardType = cardMap["cardType"] as? String ?: "",
                                                isDefault = cardMap["isDefault"] as? Boolean ?: false,
                                                createdAt = cardMap["createdAt"] as? Long ?: System.currentTimeMillis()
                                            )
                                        } catch (e: Exception) {
                                            Log.e("AuthRepository", "Error parsing saved card during login: ${e.message}")
                                            null
                                        }
                                    }
                                } else {
                                    Log.d("AuthRepository", "No savedCards field found, initializing empty list")
                                    emptyList()
                                }


                                if (!document.contains("savedCards")) {
                                    Log.d("AuthRepository", "Initializing savedCards field for user: $email")
                                    firestore.collection(collection).document(email)
                                        .update("savedCards", arrayListOf<Map<String, Any>>())
                                        .addOnSuccessListener {
                                            Log.d("AuthRepository", "savedCards field initialized successfully")
                                        }
                                        .addOnFailureListener { e ->
                                            Log.e("AuthRepository", "Failed to initialize savedCards field: ${e.message}")
                                        }
                                }

                                currentUserData.value = UserData(
                                    email = email,
                                    name = document.getString("name") ?: "",
                                    phone = document.getString("phone") ?: "",
                                    role = role,
                                    languages = document.get("languages") as? List<String>,
                                    adminMemberSince = document.getString("adminMemberSince"),
                                    savedCards = savedCards,
                                    gender = document.getString("gender") ?: "",
                                    dateOfBirth = document.getString("dateOfBirth") ?: "",
                                    avatarUrl = document.getString("avatarUrl") ?: DEFAULT_AVATAR_URL
                                )
                                Log.d("AuthRepository", "$role login successful")
                                onResult(true, null)
                            } else {
                                Log.d("AuthRepository", "$role login failed - role not found")
                                onResult(false, "You don't have $role access with this email")
                            }
                        }
                        .addOnFailureListener { exception ->
                            Log.e("AuthRepository", "Failed to verify $role role: ${exception.message}")
                            onResult(false, "Failed to verify role: ${exception.message}")
                        }
                } else {
                    val errorMessage = task.exception?.message ?: "Unknown error"
                    Log.e("AuthRepository", "$role login failed: $errorMessage")
                    onResult(false, errorMessage)
                }
            }
    }

    fun loginUser(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        loginAs(email, password, "user", onResult)
    }

    private fun checkPhoneNumberExists(
        phoneNumber: String,
        currentEmail: String? = null,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (phoneNumber.isBlank()) {
            onResult(false, null)
            return
        }


        firestore.collection("users")
            .whereEqualTo("phone", phoneNumber)
            .get()
            .addOnSuccessListener { userDocs ->
                val existingUserEmails = userDocs.documents.mapNotNull { it.getString("email") }


                firestore.collection("admins")
                    .whereEqualTo("phone", phoneNumber)
                    .get()
                    .addOnSuccessListener { adminDocs ->
                        val existingAdminEmails = adminDocs.documents.mapNotNull { it.getString("email") }
                        val allExistingEmails = (existingUserEmails + existingAdminEmails).distinct()

                        // If current email is provided, exclude it from the check
                        val conflictingEmails =
                            if (currentEmail != null) {
                            allExistingEmails.filter { it != currentEmail }
                        } else {
                            allExistingEmails
                        }

                        if (conflictingEmails.isNotEmpty()) {
                            onResult(true, conflictingEmails.first())
                        } else {
                            onResult(false, null)
                        }
                    }
                    .addOnFailureListener { exception ->
                        Log.e("AuthRepository", "Failed to check phone in admins: ${exception.message}")
                        onResult(false, null)
                    }
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to check phone in users: ${exception.message}")
                onResult(false, null)
            }
    }

    fun loginAdmin(email: String, password: String, onResult: ((Boolean, String?) -> Unit)? = null): Boolean {
        var result = false
        loginAs(email, password, "admin") { success, error ->
            result = success
            onResult?.invoke(success, error)
        }
        return result
    }

    fun initializeSavedCardsField(onResult: (Boolean, String?) -> Unit) {
        val currentUserDataValue = currentUserData.value

        if (currentUserDataValue == null) {
            onResult(false, "No current user")
            return
        }

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"
        val docRef = firestore.collection(collection).document(currentUserDataValue.email)

        docRef.get()
            .addOnSuccessListener { document ->
                if (document.exists() && !document.contains("savedCards")) {
                    Log.d("AuthRepository", "Initializing savedCards field for existing user")

                    docRef.update("savedCards", arrayListOf<Map<String, Any>>())
                        .addOnSuccessListener {
                            Log.d("AuthRepository", "savedCards field added successfully")

                            currentUserData.value = currentUserDataValue.copy(savedCards = emptyList()) // 修复这里
                            onResult(true, null)
                        }
                        .addOnFailureListener { exception ->
                            Log.e("AuthRepository", "Failed to add savedCards field: ${exception.message}")
                            onResult(false, "Failed to initialize: ${exception.message}")
                        }
                } else {
                    onResult(true, "Field already exists or user not found")
                }
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to check user document: ${exception.message}")
                onResult(false, "Failed to check user: ${exception.message}")
            }
    }

    fun saveCard(
        cardNumber: String,
        cardholderName: String,
        expiryDate: String,
        cvv: String,
        setAsDefault: Boolean = false,
        onResult: (Boolean, String?) -> Unit
    ) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false, "No user logged in")
            return
        }

        val cardType = detectCardType(cardNumber)
        val newCard = SavedCard(
            cardNumber = cardNumber,
            cardholderName = cardholderName,
            expiryDate = expiryDate,
            cardType = cardType,
            isDefault = setAsDefault
        )

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"
        val docRef = firestore.collection(collection).document(currentUserDataValue.email)

        Log.d("AuthRepository", "Attempting to save card to: $collection/${currentUserDataValue.email}")


        docRef.get()
            .addOnSuccessListener { document ->
                val currentCards = mutableListOf<SavedCard>()

                if (document.exists()) {
                    val existingCards = document.get("savedCards") as? List<Map<String, Any>> ?: emptyList()
                    existingCards.forEach { cardMap ->
                        try {
                            currentCards.add(
                                SavedCard(
                                    id = cardMap["id"] as? String ?: UUID.randomUUID().toString(),
                                    cardNumber = cardMap["cardNumber"] as? String ?: "",
                                    cardholderName = cardMap["cardholderName"] as? String ?: "",
                                    expiryDate = cardMap["expiryDate"] as? String ?: "",
                                    cardType = cardMap["cardType"] as? String ?: "",
                                    isDefault = cardMap["isDefault"] as? Boolean ?: false,
                                    createdAt = cardMap["createdAt"] as? Long ?: System.currentTimeMillis()
                                )
                            )
                        } catch (e: Exception) {
                            Log.e("AuthRepository", "Error parsing saved card: ${e.message}")
                        }
                    }
                }


                if (setAsDefault) {
                    currentCards.forEachIndexed { index, card ->
                        currentCards[index] = card.copy(isDefault = false)
                    }
                }


                currentCards.add(newCard)


                val cardsMap = currentCards.map { card ->
                    hashMapOf<String, Any>(
                        "id" to card.id,
                        "cardNumber" to card.cardNumber,
                        "cardholderName" to card.cardholderName,
                        "expiryDate" to card.expiryDate,
                        "cardType" to card.cardType,
                        "isDefault" to card.isDefault,
                        "createdAt" to card.createdAt
                    )
                }


                val updateData = hashMapOf<String, Any>(
                    "savedCards" to cardsMap
                )


                if (!document.exists()) {
                    updateData.putAll(hashMapOf(
                        "email" to currentUserDataValue.email,
                        "name" to currentUserDataValue.name,
                        "phone" to currentUserDataValue.phone,
                        "role" to currentUserDataValue.role,
                        "createdAt" to com.google.firebase.Timestamp.now()
                    ))

                    if (currentUserDataValue.role == "admin") {
                        updateData["languages"] = currentUserDataValue.languages ?: arrayListOf<String>()
                        updateData["adminMemberSince"] = currentUserDataValue.adminMemberSince ?: ""
                    }
                }

                Log.d("AuthRepository", "Saving card data: $updateData")


                docRef.set(updateData, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener {
                        Log.d("AuthRepository", "Card saved successfully")

                        currentUserData.value = currentUserDataValue.copy(savedCards = currentCards)
                        onResult(true, null)
                    }
                    .addOnFailureListener { exception ->
                        Log.e("AuthRepository", "Failed to save card: ${exception.message}")
                        onResult(false, "Failed to save card: ${exception.message}")
                    }
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to get user document: ${exception.message}")
                onResult(false, "Failed to get user document: ${exception.message}")
            }
    }


    fun deleteCard(cardId: String, onResult: (Boolean, String?) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false, "No user logged in")
            return
        }

        val currentCards = currentUserDataValue.savedCards?.toMutableList() ?: mutableListOf()
        val cardIndex = currentCards.indexOfFirst { it.id == cardId }

        if (cardIndex == -1) {
            onResult(false, "Card not found")
            return
        }

        currentCards.removeAt(cardIndex)


        val cardsMap = currentCards.map { card ->
            mapOf(
                "id" to card.id,
                "cardNumber" to card.cardNumber,
                "cardholderName" to card.cardholderName,
                "expiryDate" to card.expiryDate,
                "cardType" to card.cardType,
                "isDefault" to card.isDefault,
                "createdAt" to card.createdAt
            )
        }

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"

        firestore.collection(collection)
            .document(currentUserDataValue.email)
            .update("savedCards", cardsMap)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Card deleted successfully")
                currentUserData.value = currentUserDataValue.copy(savedCards = currentCards)
                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to delete card: ${exception.message}")
                onResult(false, "Failed to delete card: ${exception.message}")
            }
    }


    fun setDefaultCard(cardId: String, onResult: (Boolean, String?) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false, "No user logged in")
            return
        }

        val currentCards = currentUserDataValue.savedCards?.toMutableList() ?: mutableListOf()


        currentCards.forEachIndexed { index, card ->
            currentCards[index] = card.copy(isDefault = card.id == cardId)
        }


        val cardsMap = currentCards.map { card ->
            mapOf(
                "id" to card.id,
                "cardNumber" to card.cardNumber,
                "cardholderName" to card.cardholderName,
                "expiryDate" to card.expiryDate,
                "cardType" to card.cardType,
                "isDefault" to card.isDefault,
                "createdAt" to card.createdAt
            )
        }

        val collection = if (currentUserDataValue.role == "admin") "admins" else "users"

        firestore.collection(collection)
            .document(currentUserDataValue.email)
            .update("savedCards", cardsMap)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Default card updated successfully")

                currentUserData.value = currentUserDataValue.copy(savedCards = currentCards)
                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to update default card: ${exception.message}")
                onResult(false, "Failed to update default card: ${exception.message}")
            }
    }


    private fun detectCardType(cardNumber: String): String {
        val cleanNumber = cardNumber.replace(" ", "")
        return when {
            cleanNumber.startsWith("4") -> "Visa"
            cleanNumber.startsWith("5") || cleanNumber.startsWith("2") -> "Mastercard"
            cleanNumber.startsWith("3") -> "American Express"
            else -> "Unknown"
        }
    }



    fun getSavedCards(): List<SavedCard> {
        return currentUserData.value?.savedCards ?: emptyList()
    }


    fun updateUserPhone(newPhone: String, onResult: (Boolean, String?) -> Unit) {
        val currentUserDataValue = currentUserData.value
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null) {
            Log.e("AuthRepository", "No current user data")
            onResult(false, "No user logged in")
            return
        }

        if (newPhone.isBlank()) {
            onResult(false, "Phone number cannot be empty")
            return
        }

        // First check if phone number is already used by another email
        checkPhoneNumberExists(newPhone, currentUserDataValue.email) { exists, existingEmail ->
            if (exists && existingEmail != null) {
                onResult(false, "This phone number is already bound to another account ($existingEmail)")
            } else {
                // Phone number is available, proceed with update
                val collection = if (currentUserDataValue.role == "admin") "admins" else "users"
                val email = currentUserDataValue.email

                firestore.collection(collection)
                    .document(email)
                    .update("phone", newPhone)
                    .addOnSuccessListener {
                        Log.d("AuthRepository", "Phone number updated successfully")
                        currentUserData.value = currentUserDataValue.copy(phone = newPhone)
                        onResult(true, null)
                    }
                    .addOnFailureListener { exception ->
                        Log.e("AuthRepository", "Failed to update phone number: ${exception.message}")
                        onResult(false, "Failed to update phone number: ${exception.message}")
                    }
            }
        }
    }

    fun updateUserEmail(newEmail: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val user = currentUser
        if (user == null) {
            Log.e("AuthRepository", "No current user")
            onResult(false, "No user logged in")
            return
        }

        val oldEmail = user.email
        if (oldEmail == null) {
            Log.e("AuthRepository", "Current user email is null")
            onResult(false, "Current user email is null")
            return
        }

        Log.d("AuthRepository", "Starting email update from $oldEmail to $newEmail")


        val credential = EmailAuthProvider.getCredential(oldEmail, password)

        user.reauthenticate(credential)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Re-authentication successful")


                user.updateEmail(newEmail)
                    .addOnSuccessListener {
                        Log.d("AuthRepository", "Email updated successfully in Firebase Auth")


                        updateUserEmailInFirestore(oldEmail, newEmail) { firestoreSuccess ->
                            if (firestoreSuccess) {

                                currentUserData.value = currentUserData.value?.copy(email = newEmail)
                                onResult(true, "Email updated successfully")
                            } else {

                                onResult(false, "Email updated in Auth but failed to update in database")
                            }
                        }
                    }
                    .addOnFailureListener { exception ->
                        Log.e("AuthRepository", "Failed to update email in Auth: ${exception.message}")
                        onResult(false, "Failed to update email: ${exception.message}")
                    }
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Re-authentication failed: ${exception.message}")
                onResult(false, "Current password is incorrect")
            }
    }

    private fun updateUserEmailInFirestore(oldEmail: String, newEmail: String, onResult: (Boolean) -> Unit) {
        val db = FirebaseFirestore.getInstance()
        val userRole = currentUserData.value?.role ?: "user"
        val currentCollection = if (userRole == "admin") "admins" else "users"

        val collectionsToUpdate = listOf("users", "admins")
        var updatesCompleted = 0
        var hasErrors = false

        Log.d("AuthRepository", "Starting email update for all collections from $oldEmail to $newEmail")

        collectionsToUpdate.forEach { collection ->
            db.collection(collection).document(oldEmail).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        Log.d("AuthRepository", "Found document in $collection, updating...")

                        val userData = document.data
                        if (userData != null) {

                            userData["email"] = newEmail


                            db.collection(collection).document(newEmail).set(userData)
                                .addOnSuccessListener {
                                    Log.d("AuthRepository", "New document created in $collection")


                                    db.collection(collection).document(oldEmail).delete()
                                        .addOnSuccessListener {
                                            Log.d("AuthRepository", "Old document deleted from $collection")
                                            updatesCompleted++


                                            if (updatesCompleted == collectionsToUpdate.size) {
                                                if (!hasErrors) {
                                                    Log.d("AuthRepository", "All email updates completed successfully")
                                                    onResult(true)
                                                }
                                            }
                                        }
                                        .addOnFailureListener { exception ->
                                            Log.e("AuthRepository", "Failed to delete old document in $collection: ${exception.message}")
                                            hasErrors = true
                                            updatesCompleted++

                                            if (updatesCompleted == collectionsToUpdate.size) {
                                                onResult(false)
                                            }
                                        }
                                }
                                .addOnFailureListener { exception ->
                                    Log.e("AuthRepository", "Failed to create new document in $collection: ${exception.message}")
                                    hasErrors = true
                                    updatesCompleted++

                                    if (updatesCompleted == collectionsToUpdate.size) {
                                        onResult(false)
                                    }
                                }
                        } else {
                            Log.w("AuthRepository", "Document data is null in $collection")
                            updatesCompleted++

                            if (updatesCompleted == collectionsToUpdate.size) {
                                onResult(!hasErrors)
                            }
                        }
                    } else {
                        Log.d("AuthRepository", "No document found in $collection for $oldEmail")
                        updatesCompleted++

                        if (updatesCompleted == collectionsToUpdate.size) {
                            onResult(!hasErrors)
                        }
                    }
                }
                .addOnFailureListener { exception ->
                    Log.e("AuthRepository", "Failed to get document from $collection: ${exception.message}")
                    hasErrors = true
                    updatesCompleted++

                    if (updatesCompleted == collectionsToUpdate.size) {
                        onResult(false)
                    }
                }
        }
    }


    fun updateAdminLanguages(languages: List<String>, onResult: (Boolean) -> Unit) {
        val currentUserDataValue = currentUserData.value // Fix: get .value first
        val currentUser = currentUser

        if (currentUserDataValue == null || currentUser == null || currentUserDataValue.role != "admin") {
            Log.e("AuthRepository", "No current admin user data")
            onResult(false)
            return
        }

        val email = currentUserDataValue.email


        firestore.collection("admins")
            .document(email)
            .update("languages", languages)
            .addOnSuccessListener {
                Log.d("AuthRepository", "Admin languages updated successfully")

                currentUserData.value = currentUserDataValue.copy(languages = languages)
                onResult(true)
            }
            .addOnFailureListener { exception ->
                Log.e("AuthRepository", "Failed to update admin languages: ${exception.message}")
                onResult(false)
            }
    }

    fun logout() {
        firebaseAuth.signOut()
        currentUser = null
        currentUserData.value = null

    }


    fun addRoleToExistingAccount(
        email: String,
        password: String,
        newRole: String,
        name: String = "",
        phone: String = "",
        languages: List<String>? = null,
        securityQuestion: String = "",
        securityAnswer: String = "",
        onResult: (Boolean, String?) -> Unit
    ) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    currentUser = firebaseAuth.currentUser
                    saveUserToFirestore(email, name, phone, newRole, languages, securityQuestion, securityAnswer, password, onResult)

                } else {
                    onResult(false, "Authentication failed")
                }
            }
    }

    fun getCurrentUserEmail(): String? {
        return firebaseAuth.currentUser?.email
    }

    suspend fun getSavedHomestayIds(): List<String> {
        val email = getCurrentUserEmail() ?: return emptyList()
        val snapshot = firestore.collection("users").document(email).get().await()
        val list = snapshot.get("savedHomestay")
        return if (list is List<*>) list.filterIsInstance<String>() else emptyList()
    }

    suspend fun toggleSavedHomestay(homestayId: String, save: Boolean) {
        val email = getCurrentUserEmail() ?: return
        val userDoc = firestore.collection("users").document(email)

        if (save) {
            userDoc.update("savedHomestay", FieldValue.arrayUnion(homestayId)).await()
        } else {
            userDoc.update("savedHomestay", FieldValue.arrayRemove(homestayId)).await()
        }
    }
}
