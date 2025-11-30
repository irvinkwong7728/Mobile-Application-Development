package com.example.assignmenttest.Repository

import com.example.assignmenttest.Data.*
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import android.content.Context
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.util.UUID
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.SetOptions

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow



import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

data class FirebaseHomestay(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val pricePerNight: Int = 0,
    val images: List<String> = emptyList(),
    val location: String = "",
    val hostName: String = "",
    val address: String = "",
    val room : String ="",
    val guestNo : String = "",
    val bathrooms: String = "",
    val bedList: List<Bed> = emptyList(),
    val filters: Map<String, String> = emptyMap(),
    val languages: List<String> = emptyList(),
    val hostExperience: String = "",
    val specialPrices: List<Map<String, String>>? = null,

    val nearbyLocations: Map<String, List<NearbyLocation>> = emptyMap(),
    val createdAt: Timestamp? = null,

    val adminEmail: String = "",
    val adminPhone: String = "",
    val adminMemberSince: String = "",
    val isSuperhost: Boolean = false,
    val avatarUrl: String = "",
){
    val amenities: List<String>
        get() = getDisplayAmenities(filters)


    fun getDisplayAmenities(firebaseFilters: Map<String, Any>?): List<String> {
        if (firebaseFilters == null) return emptyList()

        val filterToDisplayMap = mapOf(
            "Air Conditioning" to "Air Conditioning",
            "Swimming Pool" to "Swimming Pool",
            "Free Parking" to "Free Parking",
            "BBQ Facilities" to "BBQ Facilities",
            "Kitchen Access" to "Kitchen Access",
            "Pet Friendly" to "Pet Friendly",
            "Jacuzzi / Hot Tub" to "Jacuzzi / Hot Tub",
            "Free WIFI" to "Free WIFI",
            "No Smoking" to "No Smoking",
            "Garden" to "Garden",
            "Gym" to "Gym",
            "Beachfront" to "Beachfront",
        )

        val amenities = mutableListOf<String>()

        firebaseFilters.forEach { (key, value) ->
            if (value == "true" || value == true) {

                val displayName = filterToDisplayMap[key]
                if (displayName != null && !amenities.contains(displayName)) {
                    amenities.add(displayName)
                }
            }
        }

        return amenities.distinct()
    }
}

data class AdminInfo(
    val email: String = "",
    val name: String = "",
    val phone: String = "",
    val languages: List<String> = emptyList(),
    val adminMemberSince: String = "",
    val role: String = "",
    val avatarUrl: String = ""
)

data class Bed(
    val qty: String ="",
    val type: String=""
)

/// Updated BookingInfo data class with flexible deserialization
data class BookingInfo(
    val receiptId: String = "",
    val chaletId: String = "",
    val chaletName: String = "",
    val guestName: String = "",
    val guestEmail: String = "",
    val checkInDate: String = "",
    val checkOutDate: String = "",
    val totalAmount: Double = 0.0,
    val bookingDate: Long = 0L,
    val status: String = "",
    val paymentMethod: String = "",
    val hasReview: Boolean = false,
    val reviewComment: String = "",
    val reviewRating: Int = 0,
    val reviewDate: String = "",
    val hasResponse: Boolean = false,
    val adminResponse: String = "",
    val responseDate: Long? = null
) {
    // No-argument constructor for Firebase
    constructor() : this(
        receiptId = "",
        chaletId = "",
        chaletName = "",
        guestName = "",
        guestEmail = "",
        checkInDate = "",
        checkOutDate = "",
        totalAmount = 0.0,
        bookingDate = 0L,
        status = "",
        paymentMethod = "",
        hasReview = false,
        reviewComment = "",
        reviewRating = 0,
        reviewDate = "",
        hasResponse = false,
        adminResponse = "",
        responseDate = null
    )

    fun hasValidReview(): Boolean = hasReview && reviewComment.isNotBlank()

    companion object {
        // Factory method to safely create BookingInfo from DocumentSnapshot
        fun fromDocumentSnapshot(document: DocumentSnapshot): BookingInfo? {
            return try {
                BookingInfo(
                    receiptId = document.id,
                    chaletId = document.getString("chaletId") ?: "",
                    chaletName = document.getString("chaletName") ?: "",
                    guestName = document.getString("guestName") ?: "",
                    guestEmail = document.getString("guestEmail") ?: "",
                    checkInDate = document.getString("checkInDate") ?: document.getString("checkIn") ?: "",
                    checkOutDate = document.getString("checkOutDate") ?: "",
                    totalAmount = document.getDouble("totalAmount") ?: 0.0,
                    bookingDate = parseBookingDate(document),
                    status = document.getString("status") ?: "confirmed",
                    paymentMethod = document.getString("paymentMethod") ?: "",
                    hasReview = document.getBoolean("hasReview") ?: false,
                    reviewComment = document.getString("reviewComment") ?: "",
                    reviewRating = document.getLong("reviewRating")?.toInt() ?: 0,
                    reviewDate = document.getString("reviewDate") ?: "",
                    hasResponse = document.getBoolean("hasResponse") ?: false,
                    adminResponse = document.getString("adminResponse") ?: "",
                    responseDate = document.getLong("responseDate")
                )
            } catch (e: Exception) {
                Log.e("BookingInfo", "Failed to parse document ${document.id}", e)
                null
            }
        }

        private fun parseBookingDate(document: DocumentSnapshot): Long {
            return try {
                // Try to get as Long first
                document.getLong("bookingDate")
            } catch (e: Exception) {
                try {
                    // If that fails, try to parse as String
                    val dateString = document.getString("bookingDate")
                    if (dateString != null) {
                        // Try different date formats
                        tryParseDate(dateString)
                    } else {
                        0L
                    }
                } catch (e2: Exception) {
                    Log.w("BookingInfo", "Could not parse bookingDate, using 0", e2)
                    0L
                }
            } ?: 0L
        }

        private fun tryParseDate(dateString: String): Long {
            val formats = arrayOf(
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd",
                "dd/MM/yyyy",
                "MM/dd/yyyy"
            )

            for (format in formats) {
                try {
                    val sdf = SimpleDateFormat(format, Locale.getDefault())
                    return sdf.parse(dateString)?.time ?: 0L
                } catch (e: Exception) {
                    // Try next format
                }
            }

            // If all formats fail, try to parse as timestamp string
            return try {
                dateString.toLong()
            } catch (e: Exception) {
                Log.w("BookingInfo", "Could not parse date string: $dateString")
                0L
            }
        }
    }
}


data class NearbyLocation(
    val name: String = "",
    val walkTime: String = "",
    val carTime: String = ""
)

// Data class for reviews
data class ReviewInfo(
    val id: String = "",
    val bookingId: String = "",
    val chaletId: String = "",
    val guestName: String = "",
    val guestEmail: String = "",
    val guestAvatar: String? = null,
    val chaletName: String = "",
    val rating: Float = 0f,
    val comment: String = "",
    val reviewDate: Long = 0L,
    val bookingDate: String = "",
    val hasResponse: Boolean = false,
    val adminResponse: String? = null,
    val responseDate: Long? = null,
) {

    companion object {
        fun fromBookingInfo(booking: BookingInfo): ReviewInfo? {
            return if (booking.hasValidReview()) {
                ReviewInfo(
                    id = booking.receiptId,
                    bookingId = booking.receiptId,
                    chaletId = booking.chaletId,
                    chaletName = booking.chaletName,
                    guestName = booking.guestName,
                    guestEmail = booking.guestEmail,
                    rating = booking.reviewRating.toFloat(),
                    comment = booking.reviewComment,
                    reviewDate = try {
                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            .parse(booking.reviewDate)?.time ?: 0L
                    } catch (e: Exception) {
                        0L
                    },
                    bookingDate = booking.checkInDate,
                    hasResponse = booking.hasResponse,
                    adminResponse = booking.adminResponse,
                    responseDate = booking.responseDate
                )
            } else {
                null
            }
        }
    }
}

data class HomestayBasicInfo(
    val id: String = "",
    val name: String = "",
    val rating: Double = 0.0,
    val images: List<String> = emptyList()
)

class HomestayRepository {
    private val homestaysCollection = "homestays"
    private val draftsCollection = "drafts" // Fixed: use "drafts" consistently

    val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val storageRef = storage.reference
    private val auth = FirebaseAuth.getInstance()

    // ============ User ============
    private val db = FirebaseFirestore.getInstance()

    fun getAllHomestays(): Flow<Result<List<FirebaseHomestay>>> = callbackFlow {
        val listener = db.collection("homestays")
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                if (snapshots != null) {

                    kotlinx.coroutines.MainScope().launch {
                        try {
                            val homestays = snapshots.documents.mapNotNull { doc ->
                                val homestay = doc.toObject(FirebaseHomestay::class.java)?.copy(id = doc.id)
                                homestay
                            }

                            val enrichedHomestays = homestays.map { homestay ->
                                async { enrichWithAdminData(homestay) }
                            }.awaitAll()

                            trySend(Result.success(enrichedHomestays))
                        } catch (e: Exception) {
                            trySend(Result.failure(e))
                        }
                    }
                }
            }

        awaitClose { listener.remove() }
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    // Get current user email for logging
    fun getCurrentUserEmail(): String? {
        return auth.currentUser?.email
    }

    suspend fun getAdminBookings(): Result<List<BookingInfo>> {
        return try {
            // Get current admin's email
            val currentUser = auth.currentUser
            if (currentUser?.email == null) {
                return Result.failure(Exception("Admin not authenticated"))
            }

            // First get admin's chalets
            val adminDoc = firestore.collection("admins")
                .document(currentUser.email!!)
                .get()
                .await()

            val adminChaletIds = adminDoc.get("chaletIds") as? List<String> ?: emptyList()

            if (adminChaletIds.isEmpty()) {
                return Result.success(emptyList())
            }

            // Get all bookings for admin's chalets
            val bookingsSnapshot = firestore.collection("receipts")
                .whereIn("homestayId", adminChaletIds)
                .get()
                .await()

            val bookingInfoList = mutableListOf<BookingInfo>()

            for (document in bookingsSnapshot.documents) {
                val userEmail = document.getString("userEmail") ?: ""
                val homestayId = document.getString("homestayId") ?: ""

                // Fetch user name from users collection
                val userName = try {
                    val userDoc = firestore.collection("users")
                        .document(userEmail)
                        .get()
                        .await()
                    userDoc.getString("name") ?: "Unknown User"
                } catch (e: Exception) {
                    "Unknown User"
                }

                // Fetch homestay name from homestays collection
                val homestayName = try {
                    val homestayDoc = firestore.collection("homestays")
                        .document(homestayId)
                        .get()
                        .await()
                    homestayDoc.getString("name") ?: "Unknown Property"
                } catch (e: Exception) {
                    "Unknown Property"
                }

                val bookingInfo = BookingInfo(
                    receiptId = document.id,
                    guestName = userName,
                    guestEmail = userEmail,
                    chaletName = homestayName,
                    chaletId = homestayId,
                    checkInDate = document.getString("checkIn") ?: "",
                    checkOutDate = document.getString("checkOut") ?: "",
                    totalAmount = document.getDouble("totalAmount") ?: 0.0,
                    paymentMethod = document.getString("paymentMethod") ?: "",
                    status = document.getString("userStatus") ?: "unknown",
                    bookingDate = try {
                        // Convert booking date string to timestamp
                        val dateStr = document.getString("bookingDate") ?: ""
                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            .parse(dateStr)?.time ?: System.currentTimeMillis()
                    } catch (e: Exception) {
                        System.currentTimeMillis()
                    }
                )
                bookingInfoList.add(bookingInfo)
            }

            Result.success(bookingInfoList.sortedByDescending { it.bookingDate })
        } catch (e: Exception) {
            Log.e("HomestayRepository", "Error fetching admin bookings", e)
            Result.failure(e)
        }
    }

    suspend fun getAdminReviews(): Result<List<ReviewInfo>> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser?.email == null) {
                return Result.failure(Exception("Admin not authenticated"))
            }

            // Get admin's chalets
            val adminDoc = firestore.collection("admins")
                .document(currentUser.email!!)
                .get()
                .await()

            val adminChaletIds = adminDoc.get("chaletIds") as? List<String> ?: emptyList()

            if (adminChaletIds.isEmpty()) {
                return Result.success(emptyList())
            }

            // Get all receipts for admin's chalets that have reviews
            val receiptsSnapshot = firestore.collection("receipts")
                .whereIn("homestayId", adminChaletIds)
                .whereEqualTo("hasReview", true)
                .get()
                .await()

            val reviewInfoList = mutableListOf<ReviewInfo>()

            for (document in receiptsSnapshot.documents) {
                val reviewRating = document.getDouble("reviewRating") ?: 0.0
                val reviewComment = document.getString("reviewComment") ?: ""
                val reviewDate = document.getString("reviewDate") ?: ""

                if (reviewRating > 0 && reviewComment.isNotBlank()) {
                    val userEmail = document.getString("userEmail") ?: ""
                    val homestayId = document.getString("homestayId") ?: ""

                    // Fetch user name
                    val userName = try {
                        val userDoc = firestore.collection("users")
                            .document(userEmail)
                            .get()
                            .await()
                        userDoc.getString("name") ?: "Unknown User"
                    } catch (e: Exception) {
                        "Unknown User"
                    }

                    // Fetch homestay name
                    val homestayName = try {
                        val homestayDoc = firestore.collection("homestays")
                            .document(homestayId)
                            .get()
                            .await()
                        homestayDoc.getString("name") ?: "Unknown Property"
                    } catch (e: Exception) {
                        "Unknown Property"
                    }

                    val reviewInfo = ReviewInfo(
                        id = document.id,
                        bookingId = document.id, // receipt ID is the booking ID
                        guestName = userName,
                        guestEmail = userEmail,
                        chaletName = homestayName,
                        rating = reviewRating.toFloat(),
                        comment = reviewComment,
                        reviewDate = try {
                            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                .parse(reviewDate)?.time ?: System.currentTimeMillis()
                        } catch (e: Exception) {
                            System.currentTimeMillis()
                        },
                        bookingDate = document.getString("checkIn") ?: "",
                        hasResponse = document.getString("adminResponse")?.isNotBlank() == true,
                        adminResponse = document.getString("adminResponse"),
                        responseDate = document.getLong("responseDate")
                    )
                    reviewInfoList.add(reviewInfo)
                }
            }

            Result.success(reviewInfoList.sortedByDescending { it.reviewDate })
        } catch (e: Exception) {
            Log.e("HomestayRepository", "Error fetching admin reviews", e)
            Result.failure(e)
        }
    }



    suspend fun submitReviewResponse(
        receiptId: String,
        adminResponse: String
    ): Result<Unit> {
        return try {
            val responseData = mutableMapOf<String, Any>(
                "adminResponse" to adminResponse,
                "responseDate" to System.currentTimeMillis(),
                "hasResponse" to true
            )

            firestore.collection("receipts")
                .document(receiptId)
                .update(responseData)
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to submit response", e)
            Result.failure(e)
        }
    }

    suspend fun updateReviewResponse(
        receiptId: String,
        updatedResponse: String
    ): Result<Unit> {
        return try {
            val responseData = mutableMapOf<String, Any>(
                "adminResponse" to updatedResponse,
                "responseDate" to System.currentTimeMillis(),
                "hasResponse" to true
            )

            firestore.collection("receipts")
                .document(receiptId)
                .update(responseData)
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to update response", e)
            Result.failure(e)
        }
    }

    suspend fun deleteReviewResponse(receiptId: String): Result<Unit> {
        return try {
            val responseData = hashMapOf(
                "adminResponse" to FieldValue.delete(),
                "responseDate" to FieldValue.delete(),
                "hasResponse" to false
            )

            firestore.collection("receipts")
                .document(receiptId)
                .update(responseData)
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to delete response", e)
            Result.failure(e)
        }
    }

    fun getHomestayById(id: String): Flow<Result<FirebaseHomestay>> = flow {
        try {
            val snapshot = db.collection(homestaysCollection).document(id).get().await()

            val doc = db.collection("homestays").document(id).get().await()
            val homestay = doc.toObject(FirebaseHomestay::class.java)?.copy(id = doc.id)
            if (homestay != null) {
                val enrichedHomestay = enrichWithAdminData(homestay)
                emit(Result.success(enrichedHomestay))
            } else {
                emit(Result.failure(Exception("Homestay not found")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    fun searchHomestays(query: String): Flow<Result<List<FirebaseHomestay>>> = flow {
        try {
            val snapshot = db.collection("homestays")
                .whereGreaterThanOrEqualTo("name", query)
                .whereLessThanOrEqualTo("name", query + "\uf8ff")
                .get()
                .await()

            val homestays = snapshot.documents.mapNotNull { doc ->
                val homestay = doc.toObject(FirebaseHomestay::class.java)?.copy(id = doc.id)
                homestay?.let { enrichWithAdminData(it) }
            }
            emit(Result.success(homestays))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    // New method to enrich homestay data with admin information
    private suspend fun enrichWithAdminData(homestay: FirebaseHomestay): FirebaseHomestay {
        if (homestay.adminEmail.isEmpty()) return homestay

        return try {
            val adminDoc = db.collection("admins")
                .document(homestay.adminEmail)
                .get()
                .await()

            if (adminDoc.exists()) {
                val adminInfo = adminDoc.toObject(AdminInfo::class.java)
                homestay.copy(
                    adminPhone = adminInfo?.phone ?: homestay.adminPhone,
                    adminMemberSince = adminInfo?.adminMemberSince ?: homestay.adminMemberSince,
                    languages = adminInfo?.languages ?: homestay.languages,
                    hostName = adminInfo?.name ?: homestay.hostName,
                    avatarUrl = adminInfo?.avatarUrl ?: ""
                )
            } else {
                homestay
            }
        } catch (e: Exception) {
            Log.e("HomestayRepository", "Error enriching admin data for ${homestay.adminEmail}", e)
            homestay
        }
    }





    // ============ Admin============

    // Update the uploadChalet method to store in the target format directly

    private suspend fun getNextChaletNumber(): Int {
        return try {
            val chaletCardSnapshot = firestore.collection("chaletCard")
                .get()
                .await()

            val chaletsSnapshot = firestore.collection("homestays")
                .get()
                .await()

            val existingNumbers = mutableSetOf<Int>()

            chaletCardSnapshot.documents.forEach { doc ->
                val id = doc.id
                if (id.startsWith("chaletStore_")) {
                    val numberPart = id.substringAfter("chaletStore_")
                    numberPart.toIntOrNull()?.let { existingNumbers.add(it) }
                }
            }

            chaletsSnapshot.documents.forEach { doc ->
                val id = doc.id
                if (id.startsWith("homestay_")) {
                    val numberPart = id.substringAfter("homestay_")
                    numberPart.toIntOrNull()?.let { existingNumbers.add(it) }
                }
            }

            var nextNumber = 1
            while (existingNumbers.contains(nextNumber)) {
                nextNumber++
            }

            Log.d("HomestayRepository", "Next available number: $nextNumber")
            Log.d(
                "HomestayRepository",
                "Will create: chaletStore_${nextNumber.toString().padStart(3, '0')}"
            )
            Log.d(
                "HomestayRepository",
                "Will approve as: homestay_${nextNumber.toString().padStart(3, '0')}"
            )

            nextNumber

        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to get next chalet number", e)
            1 // Default to 1 if error
        }
    }

    suspend fun uploadChalet(
        context: Context,
        chaletData: ChaletData,
        imageUris: List<Uri> = emptyList()
    ): Result<String> {
        return try {
            val userId = getCurrentUserId()
                ?: return Result.failure(Exception("User not logged in"))


            val imageUrls: List<String> = if (imageUris.isNotEmpty()) {
                val imageUploadResult = uploadMultipleImagesToFirebase(context, imageUris)
                imageUploadResult.getOrElse {
                    return Result.failure(it)
                }
            } else {
                emptyList()
            }

            val chaletNumber = getNextChaletNumber()
            val chaletCardId = "chaletStore_${chaletNumber.toString().padStart(3, '0')}"
            val finalHomestayId = "homestay_${chaletNumber.toString().padStart(3, '0')}"

            // Build homestay data with clean image URLs
            val homestayData =
                buildHomestayData(chaletData, finalHomestayId, imageUrls, userId)

            firestore.collection("chaletCard")
                .document(chaletCardId)
                .set(homestayData.toMutableMap().apply {
                    put("chaletCardId", chaletCardId)
                    put("finalHomestayId", finalHomestayId)
                    put("officialId", finalHomestayId)
                })
                .await()

            Log.d("HomestayRepository", "✅ Chalet saved with ${imageUrls.size} images")

            addChaletToAdmin(finalHomestayId).fold(
                onSuccess = {
                    Log.d("HomestayRepository", "✅ Chalet ID added to admin record")
                },
                onFailure = { error ->
                    Log.w(
                        "HomestayRepository",
                        "⚠️ Failed to add chalet to admin record: ${error.message}"
                    )
                }
            )

            CoroutineScope(Dispatchers.IO).launch {
                performAutoReviewAndMove(chaletCardId, chaletData, finalHomestayId)
            }

            Result.success(chaletCardId)

        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to upload chalet", e)
            Result.failure(e)
        }
    }

    suspend fun getAdminChaletIds(): Result<List<String>> {
        return try {
            val adminEmail = getCurrentUserEmail() ?: ""
            Log.d("AdminChaletLink", "Looking for admin document with email: $adminEmail")

            val adminDoc = db.collection("admins")
                .document(adminEmail)
                .get()
                .await()


            if (!adminDoc.exists()) {
                Log.e("AdminChaletLink", "Admin document not found for $adminEmail")
                return Result.success(emptyList())
            }

            val chaletIds = adminDoc.get("chaletIds") as? List<String> ?: emptyList()

            Log.d(
                "AdminChaletLink",
                "Retrieved ${chaletIds.size} chalet IDs from admin document:"
            )
            chaletIds.forEach { id ->
                Log.d("AdminChaletLink", "  - $id")
            }

            Result.success(chaletIds)

        } catch (e: Exception) {
            Log.e("AdminChaletLink", "Error getting admin chalet IDs", e)
            Result.failure(e)
        }
    }


    // Enhanced mapReceiptToBookingInfo with better logging
    private fun mapReceiptToBookingInfo(
        receiptDoc: DocumentSnapshot,
        chaletId: String
    ): BookingInfo? {
        return try {
            val receiptId = receiptDoc.id
            val homestayId = receiptDoc.getString("homestayId") ?: ""
            val homestayName = receiptDoc.getString("homestayName") ?: ""
            val guestName = receiptDoc.getString("guestName") ?: ""

            Log.d("BookingMapping", "Mapping receipt $receiptId:")
            Log.d("BookingMapping", "  Homestay ID in receipt: $homestayId")
            Log.d("BookingMapping", "  Looking for chalet: $chaletId")
            Log.d("BookingMapping", "  Homestay name: $homestayName")
            Log.d("BookingMapping", "  Guest name: $guestName")

            BookingInfo(
                receiptId = receiptId,
                chaletId = chaletId,
                chaletName = homestayName,
                guestName = guestName,
                guestEmail = receiptDoc.getString("guestEmail") ?: "",
                checkInDate = receiptDoc.getString("checkInDate") ?: "",
                checkOutDate = receiptDoc.getString("checkOutDate") ?: "",
                totalAmount = receiptDoc.getDouble("totalAmount") ?: 0.0,
                bookingDate = receiptDoc.getLong("bookingDate") ?: 0L,
                status = receiptDoc.getString("status") ?: "confirmed",
                paymentMethod = receiptDoc.getString("paymentMethod") ?: ""
            )
        } catch (e: Exception) {
            Log.e(
                "BookingMapping",
                "Failed to map receipt ${receiptDoc.id} to booking info",
                e
            )
            null
        }
    }


    suspend fun deleteChalet(chaletId: String): Result<Unit> {
        return try {
            Log.d("ChaletDelete", "🗑️ Starting deletion for: $chaletId")

            when {
                chaletId.startsWith("chaletStore_") -> {
                    Log.d("ChaletDelete", "Deleting chaletStore record")

                    // Get the document to check if it has been approved and moved to chalets
                    val chaletCardDoc = firestore.collection("chaletCard")
                        .document(chaletId)
                        .get()
                        .await()

                    if (chaletCardDoc.exists()) {
                        val status = chaletCardDoc.getString("status")
                        val finalHomestayId = chaletCardDoc.getString("finalHomestayId")

                        Log.d("ChaletDelete", "ChaletCard status: $status")
                        Log.d("ChaletDelete", "Final homestay ID: $finalHomestayId")

                        val batch = firestore.batch()

                        // Delete from chaletCard
                        batch.delete(firestore.collection("chaletCard").document(chaletId))

                        if (status == "APPROVED" && !finalHomestayId.isNullOrBlank()) {
                            Log.d(
                                "ChaletDelete",
                                "Also deleting from chalets: $finalHomestayId"
                            )
                            batch.delete(
                                firestore.collection("homestays").document(finalHomestayId)
                            )

                            // Remove from admin's chaletIds
                            removeChaletFromAdmin(finalHomestayId).fold(
                                onSuccess = {
                                    Log.d(
                                        "ChaletDelete",
                                        "✅ Removed $finalHomestayId from admin"
                                    )
                                },
                                onFailure = {
                                    Log.w(
                                        "ChaletDelete",
                                        "⚠️ Failed to remove $finalHomestayId from admin"
                                    )
                                }
                            )
                        } else {
                            val numberPart = chaletId.substringAfter("chaletStore_")
                            val homestayId = "homestay_$numberPart"

                            Log.d(
                                "ChaletDelete",
                                "Checking for homestay record: $homestayId"
                            )

                            // Check if this homestay record exists in chalets collection
                            try {
                                val homestayDoc = firestore.collection("homestays")
                                    .document(homestayId)
                                    .get()
                                    .await()

                                if (homestayDoc.exists()) {
                                    Log.d(
                                        "ChaletDelete",
                                        "Found and deleting homestay: $homestayId"
                                    )
                                    batch.delete(
                                        firestore.collection("homestays")
                                            .document(homestayId)
                                    )

                                    // Remove from admin's chaletIds
                                    removeChaletFromAdmin(homestayId).fold(
                                        onSuccess = {
                                            Log.d(
                                                "ChaletDelete",
                                                "✅ Removed $homestayId from admin"
                                            )
                                        },
                                        onFailure = {
                                            Log.w(
                                                "ChaletDelete",
                                                "⚠️ Failed to remove $homestayId from admin"
                                            )
                                        }
                                    )
                                }
                            } catch (e: Exception) {
                                Log.w(
                                    "ChaletDelete",
                                    "Could not check/delete homestay: $homestayId",
                                    e
                                )
                            }
                        }

                        batch.commit().await()
                    } else {
                        Log.w("ChaletDelete", "ChaletCard document not found: $chaletId")
                    }
                }

                chaletId.startsWith("homestay_") -> {
                    Log.d("ChaletDelete", "Deleting homestay record")

                    val batch = firestore.batch()

                    // Delete from chalets collection
                    batch.delete(firestore.collection("homestays").document(chaletId))

                    // Remove from admin's chaletIds first
                    removeChaletFromAdmin(chaletId).fold(
                        onSuccess = {
                            Log.d(
                                "ChaletDelete",
                                "✅ Removed $chaletId from admin"
                            )
                        },
                        onFailure = {
                            Log.w(
                                "ChaletDelete",
                                "⚠️ Failed to remove $chaletId from admin"
                            )
                        }
                    )

                    // Find and delete related chaletCard records
                    val chaletCardQuery = firestore.collection("chaletCard")
                        .whereEqualTo("finalHomestayId", chaletId)
                        .get()
                        .await()

                    chaletCardQuery.documents.forEach { doc ->
                        Log.d("ChaletDelete", "Found related chaletCard: ${doc.id}")
                        batch.delete(doc.reference)
                    }

                    // Also try to find by pattern (backup method)
                    val numberPart = chaletId.substringAfter("homestay_")
                    val chaletStoreId = "chaletStore_$numberPart"

                    try {
                        val chaletStoreDoc = firestore.collection("chaletCard")
                            .document(chaletStoreId)
                            .get()
                            .await()

                        if (chaletStoreDoc.exists()) {
                            Log.d(
                                "ChaletDelete",
                                "Found related chaletStore: $chaletStoreId"
                            )
                            batch.delete(chaletStoreDoc.reference)
                        }
                    } catch (e: Exception) {
                        Log.w(
                            "ChaletDelete",
                            "Could not find chaletStore: $chaletStoreId",
                            e
                        )
                    }

                    batch.commit().await()
                }

                chaletId.startsWith("update_") -> {
                    Log.d("ChaletDelete", "Deleting update record")

                    // For update records, just delete from chaletCard
                    // Don't touch the original approved chalet or admin records
                    firestore.collection("chaletCard")
                        .document(chaletId)
                        .delete()
                        .await()
                }

                else -> {
                    Log.d("ChaletDelete", "Unknown ID format, trying both collections")

                    // Legacy support - try both collections
                    val batch = firestore.batch()

                    // Try chalets collection
                    try {
                        val chaletsDoc =
                            firestore.collection("homestays").document(chaletId).get()
                                .await()
                        if (chaletsDoc.exists()) {
                            batch.delete(chaletsDoc.reference)
                            Log.d("ChaletDelete", "Found in chalets collection")

                            // Remove from admin's chaletIds
                            removeChaletFromAdmin(chaletId).fold(
                                onSuccess = {
                                    Log.d(
                                        "ChaletDelete",
                                        "✅ Removed $chaletId from admin"
                                    )
                                },
                                onFailure = {
                                    Log.w(
                                        "ChaletDelete",
                                        "⚠️ Failed to remove $chaletId from admin"
                                    )
                                }
                            )
                        }
                    } catch (e: Exception) {
                        Log.w("ChaletDelete", "Could not delete from chalets: $chaletId", e)
                    }

                    // Try chaletCard collection
                    try {
                        val chaletCardDoc =
                            firestore.collection("chaletCard").document(chaletId).get()
                                .await()
                        if (chaletCardDoc.exists()) {
                            batch.delete(chaletCardDoc.reference)
                            Log.d("ChaletDelete", "Found in chaletCard collection")
                        }
                    } catch (e: Exception) {
                        Log.w(
                            "ChaletDelete",
                            "Could not delete from chaletCard: $chaletId",
                            e
                        )
                    }

                    batch.commit().await()
                }
            }

            // Clean up image storage
            try {
                val imageRef = storage.reference.child("chalet_images/$chaletId")
                imageRef.delete().await()
                Log.d("ChaletDelete", "✅ Deleted image: $chaletId")
            } catch (e: Exception) {
                Log.w("ChaletDelete", "Image delete failed (may not exist): $chaletId", e)
            }

            Log.d("ChaletDelete", "✅ Firebase deletion successful")
            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("ChaletDelete", "❌ Failed to delete chalet from Firebase", e)
            Result.failure(e)
        }
    }

    private suspend fun uploadMultipleImagesToFirebase(
        context: Context,
        imageUris: List<Uri>
    ): Result<List<String>> {
        return try {
            Log.d("MultipleImageUpload", "=== Starting Multiple Image Upload ===")
            Log.d("MultipleImageUpload", "Number of images to upload: ${imageUris.size}")

            if (imageUris.isEmpty()) {
                Log.d("MultipleImageUpload", "No images to upload - returning empty list")
                return Result.success(emptyList())
            }

            val imageUrls = mutableListOf<String>()

            withContext(Dispatchers.IO) {
                imageUris.forEachIndexed { index, imageUri ->
                    Log.d(
                        "MultipleImageUpload",
                        "Uploading image ${index + 1}/${imageUris.size}"
                    )

                    val fileName = "${UUID.randomUUID()}.jpg"
                    val imageRef = storageRef.child("chalet_images/$fileName")

                    try {
                        val inputStream = context.contentResolver.openInputStream(imageUri)
                        val bitmap = BitmapFactory.decodeStream(inputStream)
                        inputStream?.close()

                        val baos = ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                        val data = baos.toByteArray()

                        Log.d(
                            "MultipleImageUpload",
                            "Image ${index + 1} compressed size: ${data.size / 1024}KB"
                        )

                        if (data.size > 5 * 1024 * 1024) {
                            Log.w(
                                "MultipleImageUpload",
                                "Image ${index + 1} too large, skipping"
                            )
                            return@forEachIndexed
                        }

                        val uploadTask = imageRef.putBytes(data).await()
                        val downloadUrl = uploadTask.storage.downloadUrl.await()
                        val urlString = downloadUrl.toString()

                        imageUrls.add(urlString)
                        Log.d(
                            "MultipleImageUpload",
                            "Image ${index + 1} uploaded successfully: $urlString"
                        )

                    } catch (e: Exception) {
                        Log.e(
                            "MultipleImageUpload",
                            "Failed to upload image ${index + 1}",
                            e
                        )
                        // Continue with other images instead of failing completely
                    }
                }
            }

            if (imageUrls.isEmpty()) {
                Log.e("MultipleImageUpload", "No images were uploaded successfully")
                Result.failure(Exception("Failed to upload any images"))
            } else {
                Log.d(
                    "MultipleImageUpload",
                    "=== Upload Complete: ${imageUrls.size} images ==="
                )
                Result.success(imageUrls)
            }

        } catch (e: Exception) {
            Log.e("MultipleImageUpload", "❌ Multiple image upload failed", e)
            Result.failure(e)
        }
    }

    suspend fun updateExistingChalet(
        context: Context,
        chaletData: ChaletData,
        newImageUris: List<Uri> = emptyList(),
        imagesToDelete: List<String> = emptyList()
    ): Result<String> {
        return try {
            val userId = getCurrentUserId()
                ?: return Result.failure(Exception("User not logged in"))

            Log.d("UpdateChalet", "=== Starting chalet update ===")
            Log.d("UpdateChalet", "Existing images: ${chaletData.imageUris.size}")
            Log.d("UpdateChalet", "New images to upload: ${newImageUris.size}")
            Log.d("UpdateChalet", "Images to delete: ${imagesToDelete.size}")

            // 🔥 FIXED: Start with existing images and filter properly
            var finalImageUrls = chaletData.imageUris.filter { imageUrl ->
                imageUrl.isNotBlank() && imageUrl.startsWith("https://")
            }.toMutableList()

            Log.d("UpdateChalet", "Valid existing images: ${finalImageUrls.size}")
            finalImageUrls.forEach { url ->
                Log.d("UpdateChalet", "  Existing: $url")
            }

            // Remove deleted images
            imagesToDelete.forEach { urlToDelete ->
                if (finalImageUrls.remove(urlToDelete)) {
                    Log.d("UpdateChalet", "Removed image: $urlToDelete")
                }
            }

            Log.d("UpdateChalet", "After deletion: ${finalImageUrls.size} images remain")

            // 🔥 FIXED: Upload new images if any
            if (newImageUris.isNotEmpty()) {
                Log.d("UpdateChalet", "Uploading ${newImageUris.size} new images...")
                val imageUploadResult = uploadMultipleImagesToFirebase(context, newImageUris)
                imageUploadResult.fold(
                    onSuccess = { uploadedUrls ->
                        finalImageUrls.addAll(uploadedUrls)
                        Log.d("UpdateChalet", "Successfully uploaded ${uploadedUrls.size} images")
                        uploadedUrls.forEach { url ->
                            Log.d("UpdateChalet", "  New: $url")
                        }
                    },
                    onFailure = { error ->
                        Log.e("UpdateChalet", "Image upload failed", error)
                        return Result.failure(error)
                    }
                )
            } else {
                Log.d("UpdateChalet", "No new images to upload")
            }

            // Validate final image count
            if (finalImageUrls.isEmpty()) {
                Log.e("UpdateChalet", "No valid images available after processing")
                return Result.failure(Exception("At least one image is required. Please add images to your chalet."))
            }

            Log.d("UpdateChalet", "Final image count: ${finalImageUrls.size}")

            val existingId = chaletData.id
            Log.d("UpdateChalet", "Updating chalet ID: $existingId")

            // Determine update logic
            val isRejectedUpdate = chaletData.updateStatus == UpdateStatus.REJECTED
            val isApprovedChalet = existingId.startsWith("homestay_") ||
                    existingId.startsWith("chaletStore_") && chaletData.status == ChaletStatus.APPROVED
            val isPendingChalet =
                existingId.startsWith("chaletStore_") && chaletData.status == ChaletStatus.PENDING
            val isUpdateRecord = existingId.startsWith("update_")

            val (collectionName, documentId, targetHomestayId) = when {
                isRejectedUpdate && isUpdateRecord -> {
                    val originalHomestayId = chaletData.originalChaletId ?: run {
                        val numberPart = existingId.substringAfter("_").substringAfterLast("_")
                        "homestay_$numberPart"
                    }
                    Triple("chaletCard", existingId, originalHomestayId)
                }

                isPendingChalet -> {
                    val numberPart = existingId.substringAfter("chaletStore_")
                    Triple("chaletCard", existingId, "homestay_$numberPart")
                }

                isApprovedChalet -> {
                    val numberPart = when {
                        existingId.startsWith("homestay_") -> existingId.substringAfter("homestay_")
                        existingId.startsWith("chaletStore_") -> existingId.substringAfter("chaletStore_")
                        else -> "unknown"
                    }
                    val timestamp = System.currentTimeMillis()
                    val updateId = "update_${timestamp}_$numberPart"
                    Triple("chaletCard", updateId, existingId)
                }

                else -> {
                    Triple("chaletCard", existingId, existingId)
                }
            }

            // 🔥 FIXED: Build update data with proper images
            val updateData = buildHomestayData(
                chaletData,
                targetHomestayId,
                finalImageUrls, // Use the final processed image list
                userId
            ).toMutableMap()

            // Set update-specific fields
            when {
                isRejectedUpdate -> {
                    updateData["updateStatus"] = UpdateStatus.PENDING.name
                    updateData["originalChaletId"] = targetHomestayId
                    updateData["isUpdate"] = true
                    updateData["status"] = ChaletStatus.PENDING.name
                    updateData["updatedAt"] = FieldValue.serverTimestamp()
                    updateData.remove("updateRejectionReason")
                    updateData.remove("updateRejectedAt")
                    updateData.remove("autoRejected")
                }

                isApprovedChalet -> {
                    updateData["updateStatus"] = UpdateStatus.PENDING.name
                    updateData["originalChaletId"] = existingId
                    updateData["isUpdate"] = true
                    updateData["updatedAt"] = FieldValue.serverTimestamp()
                    updateData["status"] = ChaletStatus.PENDING.name
                }

                else -> {
                    updateData["status"] = ChaletStatus.PENDING.name
                    updateData["updatedAt"] = FieldValue.serverTimestamp()
                    updateData["version"] = FieldValue.increment(1)
                }
            }

            updateData["chaletCardId"] = documentId

            Log.d("UpdateChalet", "Saving to collection: $collectionName, document: $documentId")
            Log.d("UpdateChalet", "Final image count in update data: ${(updateData["images"] as? List<*>)?.size ?: 0}")

            // Save to Firebase
            if (isApprovedChalet && !isUpdateRecord) {
                firestore.collection(collectionName)
                    .document(documentId)
                    .set(updateData)
                    .await()
            } else {
                firestore.collection(collectionName)
                    .document(documentId)
                    .set(updateData, SetOptions.merge())
                    .await()
            }

            Log.d("UpdateChalet", "✅ Update completed successfully")

            // Start async review process
            CoroutineScope(Dispatchers.IO).launch {
                performUpdateReviewAndApply(
                    documentId,
                    chaletData,
                    targetHomestayId,
                    isApprovedChalet
                )
            }

            Result.success(documentId)

        } catch (e: Exception) {
            Log.e("UpdateChalet", "Update failed", e)
            Result.failure(e)
        }
    }

    private fun buildHomestayData(
        chaletData: ChaletData,
        officialId: String,
        imageUrls: List<String>, // Clean list of uploaded image URLs
        userId: String
    ): Map<String, Any> {
        val currentUserEmail = getCurrentUserEmail() ?: ""

        // Convert filters
        val filters = chaletData.filters.mapValues { (_, value) ->
            when (value) {
                is Boolean -> if (value) "true" else "false"
                is String -> value
                else -> "false"
            }
        }

        // Convert bedList
        val bedList = chaletData.beds.map { bed ->
            mapOf(
                "qty" to bed.qty,
                "type" to bed.type
            )
        }.ifEmpty {
            listOf(mapOf("qty" to "1", "type" to "Queen"))
        }

        // Convert specialPrices
        val specialPrices = chaletData.specialPrices.map { (date, price) ->
            mapOf(
                "date" to date,
                "price" to price
            )
        }

        return mapOf(
            "id" to officialId,
            "name" to chaletData.name,
            "description" to chaletData.description,
            "rating" to 0.0,
            "reviewCount" to 0,
            "pricePerNight" to (chaletData.pricePerNight.toIntOrNull() ?: 0),
            "amenities" to chaletData.amenities,
            // 🔥 FIXED: Only store "images" field
            "images" to imageUrls,
            "location" to extractLocationFromAddress(chaletData.address),
            "hostName" to extractNameFromEmail(currentUserEmail),
            "address" to chaletData.address,
            "room" to chaletData.rooms,
            "guestNo" to chaletData.maxGuests,
            "bathrooms" to chaletData.bathrooms,
            "bedList" to bedList,
            "languages" to listOf("English", "Malay"),
            "filters" to filters,
            "hostExperience" to "New Host",
            "specialPrices" to specialPrices,
            "nearbyLocations" to chaletData.nearbyLocations,
            "checkInTime" to chaletData.checkInTime,
            "checkOutTime" to chaletData.checkOutTime,
            "adminEmail" to currentUserEmail,
            "userId" to userId,
            "userEmail" to currentUserEmail,
            "createdAt" to FieldValue.serverTimestamp(),
            "status" to ChaletStatus.PENDING.name,
            "officialId" to officialId
        )
    }

    private suspend fun performUpdateReviewAndApply(
        updateDocId: String,
        chaletData: ChaletData,
        targetHomestayId: String,
        isApprovedChalet: Boolean
    ) {
        try {

            val businessValidation = UploadChaletValidation.validateForApproval(chaletData)

            if (businessValidation.isValid) {
                val updateDocSnapshot = firestore.collection("chaletCard")
                    .document(updateDocId)
                    .get()
                    .await()

                if (!updateDocSnapshot.exists()) {
                    Log.e("UpdateReview", "Update document not found: $updateDocId")
                    return
                }

                val updateData = updateDocSnapshot.data!!

                if (isApprovedChalet) {
                    Log.d("UpdateReview", "处理已批准chalet的update批准")

                    val originalChaletId =
                        updateData["originalChaletId"] as? String ?: targetHomestayId

                    val batch = firestore.batch()

                    val dataToApply = updateData.toMutableMap().apply {
                        put("status", ChaletStatus.APPROVED.name)
                        put("approvedAt", System.currentTimeMillis())
                        put("autoApproved", true)
                        put("lastUpdated", System.currentTimeMillis())

                        remove("isUpdate")
                        remove("updateStatus")
                        remove("originalChaletId")
                        remove("updateRejectionReason")
                        remove("updateRejectedAt")
                        remove("rejectionReason")
                        remove("rejectedAt")
                        remove("autoRejected")
                    }

                    batch.set(
                        firestore.collection("chaletCard").document(originalChaletId),
                        dataToApply,
                        SetOptions.merge()
                    )

                    if (originalChaletId.startsWith("homestay_")) {
                        batch.set(
                            firestore.collection("homestays").document(originalChaletId),
                            dataToApply,
                            SetOptions.merge()
                        )
                    } else if (originalChaletId.startsWith("chaletStore_")) {
                        val numberPart = originalChaletId.substringAfter("chaletStore_")
                        val homestayId = "homestay_$numberPart"

                        dataToApply["id"] = homestayId
                        batch.set(
                            firestore.collection("homestays").document(homestayId),
                            dataToApply,
                            SetOptions.merge()
                        )
                    }

                    batch.delete(firestore.collection("chaletCard").document(updateDocId))

                    batch.commit().await()

                    val finalHomestayId = if (originalChaletId.startsWith("homestay_")) {
                        originalChaletId
                    } else {
                        val numberPart = originalChaletId.substringAfter("chaletStore_")
                        "homestay_$numberPart"
                    }

                    addChaletToAdmin(finalHomestayId).fold(
                        onSuccess = {
                            Log.d("UpdateReview", "✅ Admin链接已更新")
                        },
                        onFailure = { error ->
                            Log.w("UpdateReview", "Admin链接更新警告: ${error.message}")
                        }
                    )

                    Log.d("UpdateReview", "✅ 已批准chalet的update成功应用")

                } else {
                    Log.d("UpdateReview", "处理新提交chalet的批准")

                    val approvedData = updateData.toMutableMap().apply {
                        put("status", ChaletStatus.APPROVED.name)
                        put("approvedAt", System.currentTimeMillis())
                        put("autoApproved", true)
                        remove("rejectionReason")
                    }

                    val batch = firestore.batch()

                    batch.set(
                        firestore.collection("chaletCard").document(updateDocId),
                        mapOf(
                            "status" to ChaletStatus.APPROVED.name,
                            "approvedAt" to System.currentTimeMillis(),
                            "autoApproved" to true
                        ),
                        SetOptions.merge()
                    )

                    batch.set(
                        firestore.collection("homestays").document(targetHomestayId),
                        approvedData,
                        SetOptions.merge()
                    )

                    batch.commit().await()

                    addChaletToAdmin(targetHomestayId).fold(
                        onSuccess = {
                            Log.d("UpdateReview", "✅ 新chalet已添加到admin")
                        },
                        onFailure = { error ->
                            Log.e(
                                "UpdateReview",
                                "❌ 新chalet添加到admin失败: ${error.message}"
                            )
                        }
                    )

                    Log.d("UpdateReview", "✅ 新chalet批准完成")
                }

            } else {
                // Rejection logic remains the same...
                val rejectionReason = buildString {
                    appendLine("Your chalet update has been rejected:")
                    appendLine()
                    businessValidation.errors.forEachIndexed { index, error ->
                        appendLine("${index + 1}. $error")
                    }
                    if (businessValidation.warnings.isNotEmpty()) {
                        appendLine()
                        appendLine("Recommendations:")
                        businessValidation.warnings.forEach { warning ->
                            appendLine("• $warning")
                        }
                    }
                }

                if (isApprovedChalet) {
                    firestore.collection("chaletCard")
                        .document(updateDocId)
                        .update(
                            mapOf(
                                "updateStatus" to UpdateStatus.REJECTED.name,
                                "updateRejectionReason" to rejectionReason,
                                "updateRejectedAt" to System.currentTimeMillis(),
                                "autoRejected" to true,
                                "status" to ChaletStatus.REJECTED.name
                            )
                        )
                        .await()
                } else {
                    firestore.collection("chaletCard")
                        .document(updateDocId)
                        .update(
                            mapOf(
                                "status" to ChaletStatus.REJECTED.name,
                                "rejectionReason" to rejectionReason,
                                "rejectedAt" to System.currentTimeMillis(),
                                "autoRejected" to true
                            )
                        )
                        .await()
                }

                Log.d("UpdateReview", "❌ Auto-rejected: $updateDocId")
            }
        } catch (e: Exception) {
            Log.e("UpdateReview", "Error during update review for $updateDocId", e)
        }
    }


    suspend fun getChaletById(chaletId: String): Result<ChaletData> {
        return try {
            val userId =
                getCurrentUserId() ?: return Result.failure(Exception("User not logged in"))

            val document = when {
                chaletId.startsWith("homestay_") -> {
                    firestore.collection("homestays").document(chaletId).get().await()
                }
                else -> {
                    firestore.collection("chaletCard").document(chaletId).get().await()
                }
            }

            if (!document.exists()) {
                return Result.failure(Exception("Chalet not found"))
            }

            if (!chaletId.startsWith("homestay_")) {
                val documentUserId = document.getString("userId")
                if (documentUserId != userId) {
                    return Result.failure(Exception("Not authorized"))
                }
            }

            val chaletData = mapFirebaseDataToChaletData(document)
            if (chaletData != null) {
                Result.success(chaletData)
            } else {
                Result.failure(Exception("Failed to convert data"))
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserByEmail(email: String): Result<Map<String, Any>?> {
        return try {
            val querySnapshot = db.collection("users")
                .whereEqualTo("email", email)
                .get()
                .await()

            if (!querySnapshot.isEmpty) {
                val userDoc = querySnapshot.documents.first()
                Result.success(userDoc.data)
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getAdminChalets(): Flow<Result<List<ChaletData>>> = callbackFlow {
        val userId = getCurrentUserId()

        if (userId == null) {
            trySend(Result.failure(Exception("User not logged in")))
            close()
            return@callbackFlow
        }


        val listener = firestore.collection("chaletCard")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    repositoryScope.launch {
                        try {
                            val chaletList = mutableListOf<ChaletData>()

                            for (document in snapshots.documents) {
                                val docId = document.id
                                val isUpdate = document.getBoolean("isUpdate") ?: false
                                val updateStatus = document.getString("updateStatus")
                                val status = document.getString("status")

                                val chaletData = mapFirebaseDataToChaletData(document)
                                if (chaletData != null) {
                                    val displayName = when {
                                        isUpdate && updateStatus == "REJECTED" -> "${chaletData.name} (Update Rejected)"
                                        isUpdate && updateStatus == "PENDING" -> "${chaletData.name} (Update Pending)"
                                        !isUpdate && status == "APPROVED" -> "${chaletData.name} (Live)"
                                        !isUpdate && status == "PENDING" -> "${chaletData.name} (Pending)"
                                        !isUpdate && status == "REJECTED" -> "${chaletData.name} (Rejected)"
                                        else -> chaletData.name
                                    }

                                    chaletList.add(chaletData.copy(name = displayName))

                                    if (status != "APPROVED" || (isUpdate && updateStatus in listOf(
                                            "PENDING",
                                            "REJECTED"
                                        ))
                                    ) {
                                        val baseNumber = when {
                                            docId.startsWith("chaletStore_") -> {
                                                val number =
                                                    docId.substringAfter("chaletStore_")
                                                Log.d(
                                                    "AdminChaletsFixed",
                                                    "chaletStore ID: $docId -> 提取编号: $number"
                                                )
                                                number
                                            }

                                            docId.startsWith("update_") -> {
                                                val parts = docId.split("_")
                                                val number =
                                                    if (parts.size >= 3) parts.last() else null
                                                Log.d(
                                                    "AdminChaletsFixed",
                                                    "update ID: $docId -> parts: $parts -> 提取编号: $number"
                                                )
                                                number
                                            }

                                            else -> {
                                                Log.d(
                                                    "AdminChaletsFixed",
                                                    "未知ID格式: $docId"
                                                )
                                                null
                                            }
                                        }

                                        if (baseNumber != null) {
                                            val liveHomestayId = "homestay_$baseNumber"

                                            try {
                                                val chaletsDoc =
                                                    firestore.collection("homestays")
                                                        .document(liveHomestayId)
                                                        .get()
                                                        .await()

                                                Log.d(
                                                    "AdminChaletsFixed",
                                                    "查询chalets文档: $liveHomestayId, exists: ${chaletsDoc.exists()}"
                                                )

                                                if (chaletsDoc.exists()) {
                                                    Log.d(
                                                        "AdminChaletsFixed",
                                                        "找到chalets文档，文档name: ${
                                                            chaletsDoc.getString("name")
                                                        }"
                                                    )


                                                    val liveVersion =
                                                        mapFirebaseDataToChaletData(
                                                            chaletsDoc
                                                        )
                                                    if (liveVersion != null) {
                                                        val liveVersionWithCorrectId =
                                                            liveVersion.copy(
                                                                id = liveHomestayId,
                                                                name = "${
                                                                    chaletData.name.substringBefore(
                                                                        " ("
                                                                    )
                                                                } (Live Version)",
                                                                status = ChaletStatus.APPROVED,
                                                                updateStatus = UpdateStatus.NONE
                                                            )
                                                        chaletList.add(
                                                            liveVersionWithCorrectId
                                                        )
                                                        Log.d(
                                                            "AdminChaletsFixed",
                                                            "添加线上版本: $liveHomestayId with ID: ${liveVersionWithCorrectId.id}"
                                                        )
                                                    }
                                                }
                                            } catch (e: Exception) {
                                                Log.w(
                                                    "AdminChaletsFixed",
                                                    "获取线上版本失败: $baseNumber",
                                                    e
                                                )
                                            }
                                        }
                                    }
                                }
                            }


                            val finalChalets = chaletList.sortedWith(
                                compareByDescending<ChaletData> { chalet ->
                                    when {
                                        chalet.name.contains("Update Pending") -> 6
                                        chalet.name.contains("Update Rejected") -> 5
                                        chalet.name.contains("Rejected") -> 4
                                        chalet.name.contains("Pending") -> 3
                                        chalet.name.contains("Live Version") -> 2
                                        chalet.name.contains("Live") -> 1
                                        else -> 0
                                    }
                                }.thenByDescending { it.createdAt }
                            )

                            Log.d(
                                "AdminChaletsFixed",
                                "修复版本最终结果: ${finalChalets.size} 个记录"
                            )
                            finalChalets.forEachIndexed { index, chalet ->
                                Log.d(
                                    "AdminChaletsFixed",
                                    "  [$index] ${chalet.name} (ID: ${chalet.id})"
                                )
                            }

                            trySend(Result.success(finalChalets))

                        } catch (e: Exception) {
                            Log.e("AdminChaletsFixed", "处理失败", e)
                            trySend(Result.failure(e))
                        }
                    }
                }
            }

        awaitClose {
            listener.remove()
        }
    }

    suspend fun cleanupOrphanedUpdateRecords(): Result<Int> {
        return try {
            val userId =
                getCurrentUserId() ?: return Result.failure(Exception("User not logged in"))

            val orphanedUpdates = firestore.collection("chaletCard")
                .whereEqualTo("userId", userId)
                .whereEqualTo("isUpdate", true)
                .whereEqualTo("updateStatus", "APPROVED")
                .get()
                .await()

            var deletedCount = 0
            val batch = firestore.batch()

            orphanedUpdates.documents.forEach { doc ->
                batch.delete(doc.reference)
                deletedCount++
            }

            if (deletedCount > 0) {
                batch.commit().await()
            }

            Result.success(deletedCount)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    private suspend fun performAutoReviewAndMove(
        chaletCardId: String,
        chaletData: ChaletData,
        finalHomestayId: String
    ) {
        try {
            Log.d("AutoReview", "🤖 Starting validation for: ${chaletData.name}")
            Log.d("AutoReview", "ChaletCard ID: $chaletCardId")
            Log.d("AutoReview", "Final Homestay ID: $finalHomestayId")

            val businessValidation = UploadChaletValidation.validateForApproval(chaletData)

            if (businessValidation.isValid) {
                // Auto-approve and move to chalets collection
                val homestayData = firestore.collection("chaletCard")
                    .document(chaletCardId)
                    .get()
                    .await()
                    .data

                if (homestayData != null) {
                    val approvedData = homestayData.toMutableMap().apply {
                        put("status", ChaletStatus.APPROVED.name)
                        put("approvedAt", System.currentTimeMillis())
                        put("autoApproved", true)
                        put("id", finalHomestayId)
                        remove("rejectionReason")
                    }

                    val batch = firestore.batch()

                    batch.update(
                        firestore.collection("chaletCard").document(chaletCardId),
                        mapOf(
                            "status" to ChaletStatus.APPROVED.name,
                            "approvedAt" to System.currentTimeMillis(),
                            "autoApproved" to true,
                            "movedToChalets" to true
                        )
                    )

                    batch.set(
                        firestore.collection("homestays").document(finalHomestayId),
                        approvedData,
                        SetOptions.merge()
                    )

                    batch.commit().await()

                    Log.d("AutoReview", "Adding approved chalet to admin: $finalHomestayId")
                    addChaletToAdmin(finalHomestayId).fold(
                        onSuccess = {
                            Log.d(
                                "AutoReview",
                                "✅ Successfully linked approved chalet to admin"
                            )
                        },
                        onFailure = { error ->
                            Log.e(
                                "AutoReview",
                                "❌ Failed to link approved chalet to admin: ${error.message}"
                            )
                            try {
                                addChaletToAdmin(finalHomestayId).fold(
                                    onSuccess = {
                                        Log.d(
                                            "AutoReview",
                                            "✅ Retry successful - chalet linked to admin"
                                        )
                                    },
                                    onFailure = { retryError ->
                                        Log.e(
                                            "AutoReview",
                                            "❌ Retry also failed: ${retryError.message}"
                                        )
                                    }
                                )
                            } catch (e: Exception) {
                                Log.e("AutoReview", "❌ Exception during retry", e)
                            }
                        }
                    )

                    Log.d("AutoReview", "✅ Chalet auto-approved and moved")
                }
            } else {
                val rejectionReason = buildString {
                    appendLine("Your property update has been rejected:")
                    appendLine()
                    businessValidation.errors.forEachIndexed { index, error ->
                        appendLine("${index + 1}. $error")
                    }
                    if (businessValidation.warnings.isNotEmpty()) {
                        appendLine()
                        appendLine("Recommendations:")
                        businessValidation.warnings.forEach { warning ->
                            appendLine("• $warning")
                        }
                    }
                }

                firestore.collection("chaletCard")
                    .document(chaletCardId)
                    .update(
                        mapOf(
                            "status" to ChaletStatus.REJECTED.name,
                            "rejectionReason" to rejectionReason,
                            "rejectedAt" to System.currentTimeMillis(),
                            "autoRejected" to true
                        )
                    )
                    .await()

                Log.d("AutoReview", "❌ Chalet auto-rejected: $chaletCardId")
            }
        } catch (e: Exception) {
            Log.e("AutoReview", "Error during auto review for $chaletCardId", e)
        }
    }

    private fun extractLocationFromAddress(address: String?): String {
        if (address.isNullOrBlank()) return "Malaysia"

        val addressParts = address.split(",").map { it.trim() }
        return when {
            addressParts.size >= 2 -> addressParts[addressParts.size - 2]
            addressParts.size == 1 -> addressParts[0]
            else -> "Malaysia"
        }
    }

    private fun extractNameFromEmail(email: String?): String {
        if (email.isNullOrBlank()) return "Host"

        val username = email.substringBefore("@")
        return username.replace(".", " ").replace("_", " ")
            .split(" ")
            .joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            .ifBlank { "Host" }
    }

    private val repositoryScope = CoroutineScope(
        Dispatchers.IO + SupervisorJob()
    )

    fun ChaletDraft.toMap(): Map<String, Any?> {
        return mapOf(
            "chaletName" to chaletName,
            "address" to address,
            "guestNo" to guestNo,
            "price" to price,
            "rooms" to rooms,
            "bathrooms" to bathrooms,
            "description" to description,
            "bedList" to bedList.map { bedItem ->
                mapOf(
                    "qty" to bedItem.qty,
                    "type" to bedItem.type
                )
            },
            "checkInHour" to checkInHour,
            "checkInPeriod" to checkInPeriod,
            "checkOutHour" to checkOutHour,
            "checkOutPeriod" to checkOutPeriod,
            "filters" to filters,
            "nearbyLocations" to nearbyLocations.mapValues { (_, locations) ->
                locations.map { location ->
                    mapOf(
                        "name" to location.name,
                        "carTime" to location.carTime,
                        "walkTime" to location.walkTime
                    )
                }
            },
            "specialPrices" to specialPrices.map { (date, price) ->
                mapOf(
                    "date" to date,
                    "price" to price
                )
            },
            "imageUrls" to getAllImageUris(), // Use multiple images
            "imageCount" to getAllImageUris().size
        )
    }

    suspend fun saveDraft(
        context: Context,
        draftName: String,
        chaletDraft: ChaletDraft,
        imageUri: Uri? = null,
        imageUris: List<Uri> = emptyList(),
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d("SaveDraft", "=== Draft Save Process Started ===")

            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not logged in"))
            val existingImageUrls = chaletDraft.getAllImageUris().toMutableList()
            Log.d("SaveDraft", "Existing images in draft: ${existingImageUrls.size}")

            // Combine new images without complex deduplication
            val newImageUris = mutableListOf<Uri>()
            newImageUris.addAll(imageUris)
            imageUri?.let { newImageUris.add(it) }

            // Upload new images if any
            var newlyUploadedUrls: List<String> = emptyList()
            if (newImageUris.isNotEmpty()) {
                Log.d("SaveDraft", "Uploading ${newImageUris.size} new images...")

                val imageUploadResult = withContext(NonCancellable) {
                    uploadMultipleImagesToFirebase(context, newImageUris)
                }

                imageUploadResult.fold(
                    onSuccess = { urls ->
                        newlyUploadedUrls = urls
                        Log.d("SaveDraft", "Successfully uploaded ${urls.size} images")
                    },
                    onFailure = { error ->
                        Log.e("SaveDraft", "Image upload failed", error)
                        return@withContext Result.failure(error)
                    }
                )
            }

            // 🔥 FIXED: Simple combination of existing + new images
            val allImageUrls = (existingImageUrls + newlyUploadedUrls).distinct()
            Log.d("SaveDraft", "Final image count: ${allImageUrls.size}")

            val finalDraftName = if (draftName.trim().isBlank()) {
                if (chaletDraft.chaletName.isNotBlank()) {
                    chaletDraft.chaletName.trim()
                } else {
                    "Draft ${System.currentTimeMillis()}"
                }
            } else {
                draftName.trim()
            }

            val draftId = sanitizeName(finalDraftName)

            // 🔥 FIXED: Clean draft data structure
            val draftData = hashMapOf(
                "id" to draftId,
                "name" to finalDraftName,
                "userId" to userId,
                "userEmail" to getCurrentUserEmail(),
                "lastModified" to FieldValue.serverTimestamp(),
                "chaletName" to chaletDraft.chaletName,
                "address" to chaletDraft.address,
                "guestNo" to chaletDraft.guestNo,
                "price" to chaletDraft.price,
                "rooms" to chaletDraft.rooms,
                "bathrooms" to chaletDraft.bathrooms,
                "description" to chaletDraft.description,
                "bedList" to chaletDraft.bedList.map {
                    mapOf("qty" to it.qty, "type" to it.type)
                },
                "checkInHour" to chaletDraft.checkInHour,
                "checkInPeriod" to chaletDraft.checkInPeriod,
                "checkOutHour" to chaletDraft.checkOutHour,
                "checkOutPeriod" to chaletDraft.checkOutPeriod,
                "filters" to chaletDraft.filters,
                "nearbyLocations" to chaletDraft.nearbyLocations,
                "specialPrices" to chaletDraft.specialPrices.map {
                    mapOf("date" to it.first, "price" to it.second)
                },
                // 🔥 FIXED: Only store imageUrls for drafts (since drafts use different structure)
                "imageUrls" to allImageUrls,
                "imageCount" to allImageUrls.size
            )

            Log.d("SaveDraft", "Saving draft with ${allImageUrls.size} images")

            withContext(NonCancellable) {
                firestore.collection(draftsCollection)
                    .document(draftId)
                    .set(draftData)
                    .await()
            }

            Log.d("SaveDraft", "Draft '$finalDraftName' saved successfully")
            Result.success(draftId)

        } catch (e: Exception) {
            Log.e("SaveDraft", "Failed to save draft", e)
            Result.failure(e)
        }
    }

    private fun sanitizeName(name: String): String {
        if (name.trim().isEmpty()) {
            return "untitled_${System.currentTimeMillis()}"
        }

        return name.trim()
            .replace("/", "_")
            .replace(Regex("\\.{2,}"), ".")
            .let { if (it.matches(Regex("^\\.+$"))) "untitled" else it }
            .take(100)
    }

    fun getAdminDrafts(): Flow<Result<List<DraftItem>>> = flow {
        try {
            val userId = getCurrentUserId()
            if (userId == null) {
                Log.e("HomestayRepository", "❌ User not logged in")
                throw Exception("User not logged in")
            }

            Log.d("HomestayRepository", "🔍 Fetching drafts for user: $userId")
            Log.d("HomestayRepository", "🔍 User email: ${getCurrentUserEmail()}")


            val snapshot = firestore.collection(draftsCollection)
                .whereEqualTo("userId", userId)
                .get()
                .await()

            Log.d(
                "HomestayRepository",
                "📦 Query returned ${snapshot.documents.size} documents"
            )

            if (snapshot.isEmpty) {
                Log.d("HomestayRepository", "📝 No drafts found - returning empty list")
                emit(Result.success(emptyList()))
                return@flow
            }

            val drafts = snapshot.documents.mapNotNull { doc ->
                try {
                    Log.d("HomestayRepository", "📄 Processing document: ${doc.id}")
                    Log.d("HomestayRepository", "📄 Document exists: ${doc.exists()}")

                    val data = doc.data
                    if (data == null) {
                        Log.w("HomestayRepository", "⚠️ Document ${doc.id} has no data")
                        return@mapNotNull null
                    }

                    Log.d("HomestayRepository", "📄 Document keys: ${data.keys}")

                    val chaletName = data["chaletName"] as? String ?: ""
                    val draftName = data["name"] as? String ?: doc.id
                    val lastModified = data["lastModified"] as? Long ?: 0L

                    Log.d(
                        "HomestayRepository",
                        "📄 Draft name: '$draftName', Chalet name: '$chaletName'"
                    )

                    convertDocumentToDraftItem(doc.id, data, draftName)
                } catch (e: Exception) {
                    Log.e("HomestayRepository", "❌ Error converting document ${doc.id}", e)
                    null
                }
            }.sortedByDescending { it.lastModified }

            Log.d("HomestayRepository", "✅ Successfully converted ${drafts.size} drafts")

            drafts.forEachIndexed { index, draft ->
                Log.d(
                    "HomestayRepository",
                    "📋 Draft $index: ID=${draft.id}, Name='${draft.name}', Modified=${draft.lastModified}"
                )
            }

            emit(Result.success(drafts))

        } catch (e: Exception) {
            Log.e("HomestayRepository", "💥 Failed to get user drafts", e)
            Log.e("HomestayRepository", "💥 Exception type: ${e.javaClass.simpleName}")
            Log.e("HomestayRepository", "💥 Exception message: ${e.message}")
            emit(Result.failure(e))
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun getHomestaysWithSpecialPrices(homestays: List<FirebaseHomestay>): List<FirebaseHomestay> {
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ofPattern("d/M/yyyy")

        return homestays.filter { homestay ->
            // Check if homestay has special prices that are lower than regular price
            homestay.specialPrices?.any { priceMap ->
                try {
                    val dateString = priceMap["date"]
                    val priceString = priceMap["price"]

                    if (dateString != null && priceString != null) {
                        val date = LocalDate.parse(dateString, formatter)
                        val specialPrice = priceString.toIntOrNull() ?: Int.MAX_VALUE

                        // Only include if the date is today or in the future AND the special price is lower than regular price
                        (date.isAfter(today) || date.isEqual(today)) && specialPrice < homestay.pricePerNight
                    } else false
                } catch (e: Exception) {
                    false
                }
            } == true
        }.sortedBy { homestay ->
            // Find the closest special price date to today (only for dates that qualify as offers)
            homestay.specialPrices?.mapNotNull { priceMap ->
                try {
                    val dateString = priceMap["date"]
                    val priceString = priceMap["price"]

                    if (dateString != null && priceString != null) {
                        val date = LocalDate.parse(dateString, formatter)
                        val specialPrice = priceString.toIntOrNull() ?: Int.MAX_VALUE

                        // Only consider dates that are today or in the future AND have lower prices
                        if ((date.isAfter(today) || date.isEqual(today)) && specialPrice < homestay.pricePerNight) {
                            ChronoUnit.DAYS.between(today, date)
                        } else null
                    } else null
                } catch (e: Exception) {
                    null
                }
            }?.minOrNull() ?: Long.MAX_VALUE
        }
    }


    suspend fun getHomestayBasicInfo(homestayId: String): HomestayBasicInfo? {
        return try {
            val doc = db.collection("homestays").document(homestayId).get().await()
            if (doc.exists()) {
                HomestayBasicInfo(
                    id = doc.id,
                    name = doc.getString("name") ?: "",
                    rating = doc.getDouble("rating") ?: 0.0,
                    images = doc.get("images") as? List<String> ?: emptyList()
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("HomestayRepository", "Error getting basic info: ${e.message}")
            null
        }
    }


    suspend fun removeChaletFromAdmin(chaletId: String): Result<Unit> {
        return try {
            val userEmail = getCurrentUserEmail()
                ?: return Result.failure(Exception("User not logged in"))

            firestore.collection("admins")
                .document(userEmail)
                .update(
                    "chaletIds", FieldValue.arrayRemove(chaletId),
                    "lastUpdated", FieldValue.serverTimestamp()
                )
                .await()

            Log.d("AdminChaletLink", "✅ Removed chalet $chaletId from admin $userEmail")
            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("AdminChaletLink", "Failed to remove chalet from admin", e)
            Result.failure(e)
        }
    }


    suspend fun loadAllDrafts(): Result<List<Pair<String, ChaletDraft>>> {
        return try {
            val userId = getCurrentUserId()
                ?: return Result.failure(Exception("User not logged in"))

            val querySnapshot = firestore.collection(draftsCollection)
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val drafts = querySnapshot.documents.mapNotNull { document ->
                try {
                    val name = document.id


                    val nearbyLocations = try {
                        val firebaseNearbyLocations =
                            document.get("nearbyLocations") as? Map<String, List<Map<String, Any>>>
                        firebaseNearbyLocations?.mapValues { (_, locationsList) ->
                            locationsList.mapNotNull { locationMap ->
                                try {
                                    com.example.assignmenttest.Data.NearbyLocation(
                                        name = locationMap["name"] as? String ?: "",
                                        carTime = locationMap["carTime"] as? String
                                            ?: "5 min",
                                        walkTime = locationMap["walkTime"] as? String
                                            ?: "15 min"
                                    )
                                } catch (e: Exception) {
                                    null
                                }
                            }
                        } ?: emptyMap()
                    } catch (e: Exception) {
                        emptyMap()
                    }

                    val chaletDraft = ChaletDraft(
                        chaletName = document.getString("chaletName") ?: "",
                        address = document.getString("address") ?: "",
                        guestNo = document.getString("guestNo") ?: "2",
                        price = document.getString("price") ?: "",
                        rooms = document.getString("rooms") ?: "",
                        bathrooms = document.getString("bathrooms") ?: "",
                        description = document.getString("description") ?: "",
                        bedList = (document.get("bedList") as? List<Map<String, Any>>)?.map { bed ->
                            BedItem(
                                qty = bed["qty"] as? String ?: "1",
                                type = bed["type"] as? String ?: "Queen"
                            )
                        } ?: listOf(BedItem("1", "Queen")),
                        checkInHour = document.getString("checkInHour") ?: "2:00",
                        checkInPeriod = document.getString("checkInPeriod") ?: "PM",
                        checkOutHour = document.getString("checkOutHour") ?: "12:00",
                        checkOutPeriod = document.getString("checkOutPeriod") ?: "PM",
                        filters = document.get("filters") as? Map<String, Boolean>
                            ?: emptyMap(),
                        nearbyLocations = nearbyLocations,
                        specialPrices = (document.get("specialPrices") as? List<Map<String, String>>)?.map {
                            (it["date"] ?: "") to (it["price"] ?: "")
                        } ?: emptyList(),
                        imageUri = document.getString("imageUri")
                    )

                    name to chaletDraft
                } catch (e: Exception) {
                    Log.e("HomestayRepository", "Error parsing draft document", e)
                    null
                }
            }
                .sortedByDescending { (_, draft) ->
                    0L
                }
            Log.d(
                "HomestayRepository",
                "Loaded ${drafts.size} drafts for user: ${getCurrentUserEmail()}"
            )
            Result.success(drafts)

        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to load drafts", e)
            Result.failure(e)
        }
    }

    suspend fun deleteDraft(draftName: String): Result<Unit> {
        return try {
            val userId = getCurrentUserId()
                ?: return Result.failure(Exception("User not logged in"))

            val draftId = sanitizeName(draftName)

            // Verify the draft belongs to the current user before deleting
            val document = firestore.collection(draftsCollection)
                .document(draftId)
                .get()
                .await()

            if (!document.exists()) {
                return Result.failure(Exception("Draft not found"))
            }

            val draftUserId = document.getString("userId")
            if (draftUserId != userId) {
                return Result.failure(Exception("Not authorized to delete this draft"))
            }

            firestore.collection(draftsCollection)
                .document(draftId)
                .delete()
                .await()

            Log.d(
                "HomestayRepository",
                "Draft deleted: $draftName by user: ${getCurrentUserEmail()}"
            )
            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to delete draft", e)
            Result.failure(e)
        }
    }

    // Replace your existing renameDraft method with this corrected version
    suspend fun renameDraft(draftId: String, newName: String): Result<Unit> {
        return try {
            val userId = getCurrentUserId()
                ?: return Result.failure(Exception("User not logged in"))

            Log.d("HomestayRepository", "Renaming draft: '$draftId' -> '$newName'")

            // Get the current draft document
            val currentDraftRef = firestore.collection(draftsCollection)
                .document(draftId)

            val currentDraftSnapshot = currentDraftRef.get().await()

            if (!currentDraftSnapshot.exists()) {
                Log.e("HomestayRepository", "Draft not found: $draftId")
                return Result.failure(Exception("Draft not found"))
            }

            val draftUserId = currentDraftSnapshot.getString("userId")
            if (draftUserId != userId) {
                return Result.failure(Exception("Not authorized to rename this draft"))
            }

            // Get current draft data
            val currentDraftData = currentDraftSnapshot.data?.toMutableMap()
                ?: return Result.failure(Exception("Draft data is null"))

            // Create new sanitized ID from new name
            val newDraftId = sanitizeName(newName)

            // Update the draft data with new name and timestamp
            currentDraftData["name"] = newName
            currentDraftData["id"] = newDraftId
            currentDraftData["lastModified"] = System.currentTimeMillis()

            // If the new sanitized ID is different from current ID, we need to create new doc and delete old
            if (newDraftId != draftId) {
                val newDraftRef = firestore.collection(draftsCollection)
                    .document(newDraftId)

                // Check if a draft with the new ID already exists
                val existingDraftSnapshot = newDraftRef.get().await()
                if (existingDraftSnapshot.exists()) {
                    return Result.failure(Exception("A draft with the name '$newName' already exists"))
                }

                // Use a batch write for atomicity
                val batch = firestore.batch()

                // Add new document with new ID
                batch.set(newDraftRef, currentDraftData)

                // Delete old document
                batch.delete(currentDraftRef)

                // Execute batch
                batch.commit().await()

                Log.d(
                    "HomestayRepository",
                    "Draft renamed successfully: $draftId -> $newName (ID changed to $newDraftId)"
                )
            } else {
                // Just update the existing document if the sanitized ID is the same
                currentDraftRef.update(currentDraftData).await()
                Log.d(
                    "HomestayRepository",
                    "Draft updated successfully: $draftId -> $newName"
                )
            }

            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to rename draft", e)
            Result.failure(e)
        }
    }

    // Add this new function to your HomestayRepository class
// This is specifically designed for draft saving to avoid duplicate images

    suspend fun saveDraftWithCleanImages(
        context: Context,
        draftName: String,
        chaletDraft: ChaletDraft,
        imageUri: Uri? = null,
        imageUris: List<Uri> = emptyList(),
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d("SaveDraftClean", "=== Clean Draft Save Process Started ===")

            val userId = getCurrentUserId()
                ?: return@withContext Result.failure(Exception("User not logged in"))


            val existingFirebaseUrls = chaletDraft.getAllImageUris()
                .filter { it.startsWith("https://") && it.contains("firebase") }
                .toMutableList()

            Log.d("SaveDraftClean", "Existing Firebase URLs: ${existingFirebaseUrls.size}")
            existingFirebaseUrls.forEach { url ->
                Log.d("SaveDraftClean", "  Existing: $url")
            }

            // Combine new images without complex deduplication
            val newImageUris = mutableListOf<Uri>()
            newImageUris.addAll(imageUris)
            imageUri?.let { newImageUris.add(it) }

            // Upload new images if any
            var newlyUploadedUrls: List<String> = emptyList()
            if (newImageUris.isNotEmpty()) {
                Log.d("SaveDraftClean", "Uploading ${newImageUris.size} new images...")

                val imageUploadResult = withContext(NonCancellable) {
                    uploadMultipleImagesToFirebase(context, newImageUris)
                }

                imageUploadResult.fold(
                    onSuccess = { urls ->
                        newlyUploadedUrls = urls
                        Log.d("SaveDraftClean", "Successfully uploaded ${urls.size} images")
                        urls.forEach { url ->
                            Log.d("SaveDraftClean", "  New: $url")
                        }
                    },
                    onFailure = { error ->
                        Log.e("SaveDraftClean", "Image upload failed", error)
                        return@withContext Result.failure(error)
                    }
                )
            }


            val allCleanImageUrls = (existingFirebaseUrls + newlyUploadedUrls)
                .distinct()
                .filter { it.startsWith("https://") && it.contains("firebase") }

            Log.d("SaveDraftClean", "Final clean image count: ${allCleanImageUrls.size}")

            val finalDraftName = if (draftName.trim().isBlank()) {
                if (chaletDraft.chaletName.isNotBlank()) {
                    chaletDraft.chaletName.trim()
                } else {
                    "Draft ${System.currentTimeMillis()}"
                }
            } else {
                draftName.trim()
            }

            val draftId = sanitizeName(finalDraftName)


            val draftData = hashMapOf(
                "id" to draftId,
                "name" to finalDraftName,
                "userId" to userId,
                "userEmail" to getCurrentUserEmail(),
                "lastModified" to FieldValue.serverTimestamp(),
                "chaletName" to chaletDraft.chaletName,
                "address" to chaletDraft.address,
                "guestNo" to chaletDraft.guestNo,
                "price" to chaletDraft.price,
                "rooms" to chaletDraft.rooms,
                "bathrooms" to chaletDraft.bathrooms,
                "description" to chaletDraft.description,
                "bedList" to chaletDraft.bedList.map {
                    mapOf("qty" to it.qty, "type" to it.type)
                },
                "checkInHour" to chaletDraft.checkInHour,
                "checkInPeriod" to chaletDraft.checkInPeriod,
                "checkOutHour" to chaletDraft.checkOutHour,
                "checkOutPeriod" to chaletDraft.checkOutPeriod,
                "filters" to chaletDraft.filters,
                "nearbyLocations" to chaletDraft.nearbyLocations,
                "specialPrices" to chaletDraft.specialPrices.map {
                    mapOf("date" to it.first, "price" to it.second)
                },

                "imageUrls" to allCleanImageUrls,
                "imageCount" to allCleanImageUrls.size
            )

            Log.d("SaveDraftClean", "Saving draft with ${allCleanImageUrls.size} clean images")

            withContext(NonCancellable) {
                firestore.collection(draftsCollection)
                    .document(draftId)
                    .set(draftData)
                    .await()
            }

            Log.d("SaveDraftClean", "Clean draft '$finalDraftName' saved successfully")
            Result.success(draftId)

        } catch (e: Exception) {
            Log.e("SaveDraftClean", "Failed to save clean draft", e)
            Result.failure(e)
        }
    }


    suspend fun addChaletToAdmin(chaletId: String): Result<Unit> {
        return try {
            val userId = getCurrentUserId()
                ?: return Result.failure(Exception("User not logged in"))

            val userEmail = getCurrentUserEmail()
                ?: return Result.failure(Exception("User email not found"))

            Log.d(
                "AdminChaletLink",
                "🔗 Adding chalet $chaletId to admin $userId ($userEmail)"
            )

            // Use the user's email as the document ID in the admins collection
            val adminDocRef = firestore.collection("admins").document(userEmail)

            try {
                // Check if admin document exists
                val adminDoc = adminDocRef.get().await()

                if (!adminDoc.exists()) {
                    Log.d("AdminChaletLink", "Creating new admin document for $userEmail")

                    // Create new admin document with the chalet ID
                    adminDocRef.set(
                        mapOf(
                            "adminMemberSince" to "2016", // You can adjust this
                            "email" to userEmail,
                            "languages" to listOf("English", "Malay"),
                            "name" to extractNameFromEmail(userEmail), // Use existing function
                            "phone" to "", // You can add phone collection logic
                            "role" to "admin",
                            "chaletIds" to listOf(chaletId), // Add the chalet ID here
                            "userId" to userId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "lastUpdated" to FieldValue.serverTimestamp()
                        )
                    ).await()

                    Log.d(
                        "AdminChaletLink",
                        "✅ Created admin document with chalet $chaletId"
                    )
                } else {
                    Log.d("AdminChaletLink", "Updating existing admin document")

                    // Get current chaletIds
                    val currentChaletIds =
                        adminDoc.get("chaletIds") as? List<String> ?: emptyList()

                    if (!currentChaletIds.contains(chaletId)) {
                        // Add the chalet ID to the existing array
                        adminDocRef.update(
                            mapOf(
                                "chaletIds" to FieldValue.arrayUnion(chaletId),
                                "lastUpdated" to FieldValue.serverTimestamp()
                            )
                        ).await()

                        Log.d(
                            "AdminChaletLink",
                            "✅ Added chalet $chaletId to existing admin"
                        )
                    } else {
                        Log.d(
                            "AdminChaletLink",
                            "ℹ️ Chalet $chaletId already exists in admin's list"
                        )
                    }
                }

                // Verify the addition was successful
                val verificationDoc = adminDocRef.get().await()
                val finalChaletIds =
                    verificationDoc.get("chaletIds") as? List<String> ?: emptyList()

                if (finalChaletIds.contains(chaletId)) {
                    Log.d(
                        "AdminChaletLink",
                        "✅ Verification successful: chalet $chaletId is in admin's list"
                    )
                    Log.d(
                        "AdminChaletLink",
                        "Admin now has ${finalChaletIds.size} chalets: $finalChaletIds"
                    )
                    Result.success(Unit)
                } else {
                    Log.e(
                        "AdminChaletLink",
                        "❌ Verification failed: chalet $chaletId not found in admin's list"
                    )
                    Result.failure(Exception("Failed to verify chalet addition"))
                }

            } catch (e: Exception) {
                Log.e("AdminChaletLink", "❌ Error during admin document operations", e)
                Result.failure(e)
            }

        } catch (e: Exception) {
            Log.e("AdminChaletLink", "❌ Failed to add chalet to admin", e)
            Result.failure(e)
        }
    }




    suspend fun loadUserChalets(): Result<List<ChaletData>> {
        return try {
            val userId = getCurrentUserId()
                ?: return Result.failure(Exception("User not logged in"))

            val querySnapshot = firestore.collection("homestays")
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val chalets = querySnapshot.documents.mapNotNull { document ->
                try {
                    // Parse document to ChaletData
                    // Implementation similar to loadAllDrafts but for ChaletData
                    // ... parsing logic here
                    null // Placeholder
                } catch (e: Exception) {
                    Log.e("HomestayRepository", "Error parsing chalet document", e)
                    null
                }
            }

            Result.success(chalets)

        } catch (e: Exception) {
            Log.e("HomestayRepository", "Failed to load user chalets", e)
            Result.failure(e)
        }
    }


    private fun convertDocumentToDraftItem(
        docId: String,
        data: Map<String, Any>,
        displayName: String? = null
    ): DraftItem {
        val bedList = (data["bedList"] as? List<*>)?.mapNotNull { bedData ->
            if (bedData is Map<*, *>) {
                BedItem(
                    qty = bedData["qty"] as? String ?: "",
                    type = bedData["type"] as? String ?: ""
                )
            } else null
        } ?: listOf(BedItem("1", "Queen"))

        val specialPrices = (data["specialPrices"] as? List<*>)?.mapNotNull { priceData ->
            if (priceData is Map<*, *>) {
                (priceData["date"] as? String ?: "") to (priceData["price"] as? String
                    ?: "")
            } else null
        } ?: emptyList()

        val filters = try {
            (data["filters"] as? Map<String, Boolean>) ?: emptyMap()
        } catch (e: Exception) {
            Log.w("HomestayRepository", "Failed to convert filters", e)
            emptyMap()
        }

        val nearbyLocations = try {
            val firebaseNearbyLocations =
                data["nearbyLocations"] as? Map<String, List<Map<String, Any>>>
            firebaseNearbyLocations?.mapValues { (_, locationsList) ->
                locationsList.mapNotNull { locationMap ->
                    try {
                        com.example.assignmenttest.Data.NearbyLocation(
                            name = locationMap["name"] as? String ?: "",
                            carTime = locationMap["carTime"] as? String ?: "5 min",
                            walkTime = locationMap["walkTime"] as? String ?: "15 min"
                        )
                    } catch (e: Exception) {
                        Log.w("HomestayRepository", "Failed to convert location", e)
                        null
                    }
                }
            } ?: emptyMap()
        } catch (e: Exception) {
            Log.w("HomestayRepository", "Failed to convert nearbyLocations", e)
            emptyMap()
        }


        val imageUrls = when (val imageData = data["imageUrls"]) {
            is List<*> -> imageData.filterIsInstance<String>().filter { it.isNotBlank() }
            is String -> if (imageData.isNotBlank()) listOf(imageData) else emptyList()
            else -> {
                // Fallback to single image fields for backward compatibility
                val singleImage = data["imageUrl"] as? String ?: data["imageUri"] as? String
                if (singleImage.isNullOrBlank()) emptyList() else listOf(singleImage)
            }
        }
        Log.d("DraftImageConvert", "Converting draft $docId:")
        Log.d("DraftImageConvert", "  imageUrl field: ${data["imageUrl"]}")
        Log.d("DraftImageConvert", "  imageUri field: ${data["imageUri"]}")
        Log.d("DraftImageConvert", "  Final imageUrl: $imageUrls")


        val lastModified = try {
            when (val timestamp = data["lastModified"]) {
                is com.google.firebase.Timestamp -> {
                    Log.d("DraftImageConvert", "Converting Firebase Timestamp to Long")
                    timestamp.toDate().time
                }

                is Long -> {
                    Log.d("DraftImageConvert", "Using existing Long timestamp")
                    timestamp
                }

                is Number -> {
                    Log.d("DraftImageConvert", "Converting Number to Long")
                    timestamp.toLong()
                }

                else -> {
                    Log.w(
                        "DraftImageConvert",
                        "Unknown timestamp type: ${timestamp?.javaClass?.simpleName}, using 0"
                    )
                    0L
                }
            }
        } catch (e: Exception) {
            Log.e("DraftImageConvert", "Error converting lastModified timestamp", e)
            0L
        }

        val chaletDraft = ChaletDraft(
            chaletName = data["chaletName"] as? String ?: "",
            address = data["address"] as? String ?: "",
            guestNo = data["guestNo"] as? String ?: "2",
            price = data["price"] as? String ?: "",
            rooms = data["rooms"] as? String ?: "",
            bathrooms = data["bathrooms"] as? String ?: "",
            description = data["description"] as? String ?: "",
            bedList = bedList,
            checkInHour = data["checkInHour"] as? String ?: "2:00",
            checkInPeriod = data["checkInPeriod"] as? String ?: "PM",
            checkOutHour = data["checkOutHour"] as? String ?: "12:00",
            checkOutPeriod = data["checkOutPeriod"] as? String ?: "PM",
            filters = filters,
            nearbyLocations = nearbyLocations,
            specialPrices = specialPrices,
            imageUris = imageUrls
        )

        val finalDraftName = displayName ?: docId

        return DraftItem(
            id = docId,
            name = finalDraftName,
            lastModified = lastModified,
            chaletData = chaletDraft
        )
    }

    private fun convertToSpecialPrices(data: Any?): List<Pair<String, String>> {
        return when (data) {
            is List<*> -> data.mapNotNull { item ->
                when (item) {
                    is Map<*, *> -> {
                        val date =
                            (item["date"] as? String) ?: (item["first"] as? String) ?: ""
                        val price =
                            (item["price"] as? String) ?: (item["second"] as? String) ?: ""
                        if (date.isNotEmpty() && price.isNotEmpty()) {
                            date to price
                        } else null
                    }

                    else -> null
                }
            }

            else -> emptyList()
        }
    }

    private fun convertToBedItems(data: Any?): List<BedItem> {
        return when (data) {
            is List<*> -> data.mapNotNull { item ->
                when (item) {
                    is Map<*, *> -> {
                        val qty = item["qty"] as? String ?: ""
                        val type = item["type"] as? String ?: ""
                        BedItem(qty, type)
                    }

                    else -> null
                }
            }

            else -> emptyList()
        }
    }

    private fun convertToFilterMap(data: Any?): Map<String, Boolean> {
        return when (data) {
            is Map<*, *> -> data.mapNotNull { (key, value) ->
                val keyStr = key as? String
                val valueBool = value as? Boolean
                if (keyStr != null && valueBool != null) keyStr to valueBool else null
            }.toMap()

            else -> emptyMap()
        }
    }

    private fun convertToStringMap(data: Any?): Map<String, String> {
        return when (data) {
            is Map<*, *> -> data.mapNotNull { (key, value) ->
                val keyStr = key as? String
                val valueStr = value as? String
                if (keyStr != null && valueStr != null) keyStr to valueStr else null
            }.toMap()

            else -> emptyMap()
        }
    }

    private fun convertToNearbyLocationsMap(data: Any?): Map<String, List<NearbyLocation>> {
        return when (data) {
            is Map<*, *> -> data.mapNotNull { (key, value) ->
                val keyStr = key as? String
                val locations = when (value) {
                    is List<*> -> value.mapNotNull { item ->
                        when (item) {
                            is Map<*, *> -> NearbyLocation(
                                name = item["name"] as? String ?: "",
                                carTime = item["carTime"] as? String ?: "5 min",
                                walkTime = item["walkTime"] as? String ?: "15 min"
                            )

                            else -> null
                        }
                    }

                    else -> emptyList()
                }
                if (keyStr != null) keyStr to locations else null
            }.toMap()

            else -> emptyMap()
        }
    }

    private fun convertToChaletStatus(data: Any?): ChaletStatus {
        return when (data as? String) {
            "APPROVED" -> ChaletStatus.APPROVED
            "REJECTED" -> ChaletStatus.REJECTED
            "PENDING" -> ChaletStatus.PENDING
            else -> ChaletStatus.PENDING
        }
    }

    enum class ChaletDisplayContext {
        DEFAULT,
        SHOW_APPROVED_ONLY
    }

    fun mapFirebaseDataToChaletData(
        document: DocumentSnapshot,
        displayContext: ChaletDisplayContext = ChaletDisplayContext.DEFAULT
    ): ChaletData? {
        return try {

            val isUpdate = document.getBoolean("isUpdate") ?: false
            val updateStatus = document.getString("updateStatus")
            val status = document.getString("status") ?: "PENDING"
            val docId = document.id


            val shouldShowRejectedUpdate = isUpdate && updateStatus == "REJECTED"
            val shouldShowPendingUpdate = isUpdate && updateStatus == "PENDING"
            val shouldShowApprovedChalet = !isUpdate && status == "APPROVED"

            // Basic fields mapping...
            val name = document.getString("name") ?: document.getString("chaletName") ?: ""
            val address =
                document.getString("address") ?: document.getString("location") ?: ""
            val maxGuests =
                document.getString("guestNo") ?: document.getString("maxGuests") ?: ""
            val rooms = document.getString("room") ?: document.getString("rooms") ?: ""
            val bathrooms = document.getString("bathrooms") ?: ""
            val description = document.getString("description") ?: ""
            val checkInTime = document.getString("checkInTime") ?: ""
            val checkOutTime = document.getString("checkOutTime") ?: ""

            // Handle pricePerNight safely
            val pricePerNight = try {
                document.getLong("pricePerNight")?.toString()
            } catch (e: Exception) {
                document.getString("pricePerNight") ?: document.getString("price")
            } ?: ""

            // Map other complex fields (beds, specialPrices, etc.) - 保持原有逻辑
            val bedListData =
                document.get("bedList") as? List<Map<String, Any>> ?: emptyList()
            val beds = bedListData.mapNotNull { bedMap ->
                try {
                    BedItem(
                        qty = bedMap["qty"]?.toString() ?: "1",
                        type = bedMap["type"]?.toString() ?: "Queen"
                    )
                } catch (e: Exception) {
                    null
                }
            }

            val specialPricesData =
                document.get("specialPrices") as? List<Map<String, Any>> ?: emptyList()
            val specialPrices = specialPricesData.mapNotNull { priceMap ->
                try {
                    val date = priceMap["date"]?.toString() ?: ""
                    val price = priceMap["price"]?.toString() ?: ""
                    if (date.isNotBlank() && price.isNotBlank()) {
                        Pair(date, price)
                    } else null
                } catch (e: Exception) {
                    null
                }
            }

            // Map nearby locations safely
            val nearbyLocationsData =
                document.get("nearbyLocations") as? Map<String, List<Map<String, Any>>>
                    ?: emptyMap()
            val nearbyLocations = nearbyLocationsData.mapValues { (category, locations) ->
                locations.mapNotNull { locationMap ->
                    try {
                        com.example.assignmenttest.Data.NearbyLocation(
                            name = locationMap["name"] as? String ?: "",
                            carTime = locationMap["carTime"] as? String ?: "5 min",
                            walkTime = locationMap["walkTime"] as? String ?: "15 min"
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            // Handle filters - can be Map<String, Boolean> or Map<String, String>
            val filtersData = document.get("filters") as? Map<String, Any> ?: emptyMap()
            val filters = filtersData.mapValues { (key, value) ->
                when (value) {
                    is Boolean -> value
                    is String -> value == "true"
                    else -> false
                }
            }
            Log.d("FirebaseMapping", "过滤器: ${filters.size} 个过滤器")

            // Handle amenities
            val amenities = try {
                document.get("amenities") as? List<String> ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }

            val rawImageUrls = when (val imagesData = document.get("images")) {
                is String -> if (imagesData.isNotBlank()) listOf(imagesData) else emptyList()
                is List<*> -> imagesData.filterIsInstance<String>()
                    .filter { it.isNotBlank() }

                else -> emptyList()
            }

            // 🔥 CRITICAL FIX: Filter out any content:// URIs and only keep Firebase URLs
            val imageUrls = rawImageUrls.filter { imageUrl ->
                imageUrl.startsWith("https://") && imageUrl.contains("firebase")
            }

            val statusEnum = try {
                ChaletStatus.valueOf(status)
            } catch (e: IllegalArgumentException) {
                ChaletStatus.PENDING
            }

            // Handle original status (for updates)
            val originalStatusString = document.getString("originalStatus")
            val originalStatus = if (!originalStatusString.isNullOrBlank()) {
                try {
                    ChaletStatus.valueOf(originalStatusString)
                } catch (e: IllegalArgumentException) {
                    null
                }
            } else null

            // Handle update status
            val updateStatusEnum = try {
                if (updateStatus != null) UpdateStatus.valueOf(updateStatus) else UpdateStatus.NONE
            } catch (e: IllegalArgumentException) {
                Log.w("FirebaseMapping", "无效更新状态: $updateStatus, 使用默认NONE")
                UpdateStatus.NONE
            }

            // Handle timestamps safely
            val createdAt = try {
                document.getLong("createdAt")
            } catch (e: Exception) {
                try {
                    document.getTimestamp("createdAt")?.toDate()?.time
                } catch (e2: Exception) {
                    Log.w("FirebaseMapping", "无法获取创建时间，使用当前时间")
                    System.currentTimeMillis()
                }
            } ?: System.currentTimeMillis()

            // Handle rejection reasons
            val rejectionReason = document.getString("rejectionReason")
            val updateRejectionReason = document.getString("updateRejectionReason")

            // Legacy nearby times support
            val nearbyTimesData =
                document.get("nearbyTimes") as? Map<String, String> ?: emptyMap()
            val nearbyTimes = nearbyTimesData.mapNotNull { (key, value) ->
                if (key.isNotBlank() && value.isNotBlank()) {
                    key to value
                } else null
            }.toMap()

            val (displayStatus, displayRejectionReason, displayUpdateStatus) = when {
                shouldShowRejectedUpdate -> {
                    val updateRejectionReason = document.getString("updateRejectionReason")
                    Triple(
                        ChaletStatus.REJECTED,
                        updateRejectionReason,
                        UpdateStatus.REJECTED
                    )
                }

                shouldShowPendingUpdate -> {
                    Triple(ChaletStatus.PENDING, null, UpdateStatus.PENDING)
                }

                shouldShowApprovedChalet -> {
                    Triple(ChaletStatus.APPROVED, null, UpdateStatus.NONE)
                }


                else -> {
                    val statusEnum = try {
                        ChaletStatus.valueOf(status)
                    } catch (e: IllegalArgumentException) {
                        ChaletStatus.PENDING
                    }
                    val rejectionReason = document.getString("rejectionReason")
                    Triple(statusEnum, rejectionReason, UpdateStatus.NONE)
                }
            }

            val actualId = document.id

            val chaletData = ChaletData(
                id = actualId,
                name = name,
                address = address,
                maxGuests = maxGuests,
                rooms = rooms,
                bathrooms = bathrooms,
                pricePerNight = pricePerNight,
                specialPrices = specialPrices,
                beds = beds,
                description = description,
                checkInTime = checkInTime,
                checkOutTime = checkOutTime,
                filters = filters,
                amenities = amenities,
                nearbyTimes = emptyMap(),
                nearbyLocations = nearbyLocations,
                imageUris = imageUrls,
                status = displayStatus,
                updateStatus = displayUpdateStatus,
                createdAt = createdAt,
                rejectionReason = displayRejectionReason
            )


            chaletData

        } catch (e: Exception) {
            Log.e("FirebaseMapping", " ${document.id}", e)
            Log.e("FirebaseMapping", ": ${e.javaClass.simpleName}")
            Log.e("FirebaseMapping", ": ${e.message}")
            Log.e("FirebaseMapping", ": ${document.exists()}")

            // Log document data for debugging
            try {
                val data = document.data
                Log.e("FirebaseMapping", ": ${data?.keys}")
            } catch (dataException: Exception) {
                Log.e("FirebaseMapping", "Failed to get document data", dataException)
            }

            null
        }
    }

}

data class HomestayFilters(
    val environment: Set<String> = emptySet(),
    val nearbyActivities: Set<String> = emptySet(),
    val propertyFeatures: Set<String> = emptySet(),
    val stayType: Set<String> = emptySet(),
    val bookingFlexibility: Set<String> = emptySet(),
    val sortBy: String = "Most Popular"
)

// Extension function to check if homestay matches filters
fun FirebaseHomestay.matchesFilters(filters: HomestayFilters): Boolean {
    // If no filters are applied, return true
    if (filters.environment.isEmpty() &&
        filters.nearbyActivities.isEmpty() &&
        filters.propertyFeatures.isEmpty() &&
        filters.stayType.isEmpty() &&
        filters.bookingFlexibility.isEmpty()
    ) {
        return true
    }

    // Check if homestay has filters field (Map<String, String>)
    val homestayFilters = this.filters ?: return false

    // Check environment filters
    if (filters.environment.isNotEmpty()) {
        val hasEnvironmentMatch = filters.environment.any { filter ->
            homestayFilters[filter] == "true"
        }
        if (!hasEnvironmentMatch) return false
    }

    // Check nearby activities filters
    if (filters.nearbyActivities.isNotEmpty()) {
        val hasActivityMatch = filters.nearbyActivities.any { filter ->
            homestayFilters[filter] == "true"
        }
        if (!hasActivityMatch) return false
    }

    // Check property features filters
    if (filters.propertyFeatures.isNotEmpty()) {
        val hasFeatureMatch = filters.propertyFeatures.any { filter ->
            homestayFilters[filter] == "true"
        }
        if (!hasFeatureMatch) return false
    }

    // Check stay type filters
    if (filters.stayType.isNotEmpty()) {
        val hasTypeMatch = filters.stayType.any { filter ->
            homestayFilters[filter] == "true"
        }
        if (!hasTypeMatch) return false
    }

    // Check booking flexibility filters
    if (filters.bookingFlexibility.isNotEmpty()) {
        val hasFlexibilityMatch = filters.bookingFlexibility.any { filter ->
            homestayFilters[filter] == "true"
        }
        if (!hasFlexibilityMatch) return false
    }

    return true
}

// Extension function to sort homestays based on sort option
fun List<FirebaseHomestay>.sortedByOption(sortBy: String): List<FirebaseHomestay> {
    return when (sortBy) {
        "Most Popular" -> this.sortedByDescending { it.reviewCount }
        "Newest Listings" -> this.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        "Highest Rated" -> this.sortedByDescending { it.rating }
        "Price (Lowest to Highest)" -> this.sortedBy { it.pricePerNight }
        "Price (Highest to Lowest)" -> this.sortedByDescending { it.pricePerNight }
        else -> this
    }
}
