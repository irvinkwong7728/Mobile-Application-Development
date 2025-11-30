package com.example.assignmenttest.Repository

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import java.time.LocalDate

data class Receipt(
    val bookingReference: String = "",
    val homestayId: String = "",
    val userEmail: String = "",
    val paymentMethod: String = "",
    val bookingDate: String = "",
    val checkIn: String = "",
    val checkOut: String = "",
    val totalAmount: Int = 0,
    val userStatus: String = "confirmed",
    val hasReview: Boolean = false,
    val reviewRating: Int = 0,
    val reviewComment: String = "",
    val reviewDate: String = "",
    val adminResponse: String = ""
)


object BookingRepository {
    val firestore = FirebaseFirestore.getInstance()

    @RequiresApi(Build.VERSION_CODES.O)
    fun createBooking(
        homestayId: String,
        userEmail: String,
        checkInDate: String,
        checkOutDate: String,
        paymentMethod: String,
        totalAmount: Int,
        onResult: (Boolean, String?) -> Unit
    ) {
        val bookingReference = "STY${System.currentTimeMillis().toString().takeLast(6)}"

        // Create receipt document
        val receipt = Receipt(
            bookingReference = bookingReference,
            homestayId = homestayId,
            userEmail = userEmail,
            paymentMethod = paymentMethod,
            bookingDate = LocalDate.now().toString(),
            checkIn = checkInDate,
            checkOut = checkOutDate,
            totalAmount = totalAmount,
            userStatus = "confirmed"
        )

        // Save to receipts collection with bookingReference as document ID
        firestore.collection("receipts")
            .document(bookingReference)
            .set(receipt)
            .addOnSuccessListener {
                Log.d("BookingRepository", "Receipt created successfully")

                // Add only booking reference to homestay's bookedDates array
                firestore.collection("homestays")
                    .document(homestayId)
                    .update("bookedDates", FieldValue.arrayUnion(bookingReference))
                    .addOnSuccessListener {
                        Log.d("BookingRepository", "Homestay updated successfully")

                        // Add booking reference to user's bookings array
                        firestore.collection("users")
                            .document(userEmail)
                            .update("bookings", FieldValue.arrayUnion(bookingReference))
                            .addOnSuccessListener {
                                Log.d("BookingRepository", "User bookings updated successfully")
                                onResult(true, bookingReference)
                            }
                            .addOnFailureListener { exception ->
                                Log.e(
                                    "BookingRepository",
                                    "Failed to update user bookings: ${exception.message}"
                                )
                                onResult(false, exception.message)
                            }
                    }
                    .addOnFailureListener { exception ->
                        Log.e(
                            "BookingRepository",
                            "Failed to update homestay: ${exception.message}"
                        )
                        onResult(false, exception.message)
                    }
            }
            .addOnFailureListener { exception ->
                Log.e("BookingRepository", "Failed to create receipt: ${exception.message}")
                onResult(false, exception.message)
            }
    }

    fun initializeBookingFields(onResult: (Boolean, String?) -> Unit) {
        // Initialize users collection with empty bookings array if it doesn't exist
        AuthRepository.currentUserData.value?.let { userData ->
            val userEmail = userData.email
            val collection = if (userData.role == "admin") "admins" else "users"

            firestore.collection(collection)
                .document(userEmail)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists() && !document.contains("bookings")) {
                        firestore.collection(collection)
                            .document(userEmail)
                            .update(
                                "bookings",
                                arrayListOf<String>()
                            ) // Now storing booking references
                            .addOnSuccessListener {
                                Log.d("BookingRepository", "Bookings field initialized for user")
                                onResult(true, null)
                            }
                            .addOnFailureListener { exception ->
                                Log.e(
                                    "BookingRepository",
                                    "Failed to initialize bookings field: ${exception.message}"
                                )
                                onResult(false, exception.message)
                            }
                    } else {
                        onResult(true, "Field already exists or user not found")
                    }
                }
        } ?: run {
            onResult(false, "No current user data")
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun submitReview(
        bookingReference: String,
        rating: Int,
        comment: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val reviewDate = LocalDate.now().toString()

        val updates = hashMapOf<String, Any>(
            "hasReview" to true,
            "reviewRating" to rating,
            "reviewComment" to comment,
            "reviewDate" to reviewDate
        )

        firestore.collection("receipts")
            .document(bookingReference)
            .update(updates)
            .addOnSuccessListener {
                Log.d("BookingRepository", "Review submitted successfully")


                firestore.collection("receipts")
                    .document(bookingReference)
                    .get()
                    .addOnSuccessListener { receiptDoc ->
                        val receipt = receiptDoc.toObject(Receipt::class.java)
                        receipt?.let { r ->
                            updateHomestayRating(r.homestayId, rating, onResult)
                        } ?: onResult(false, "Receipt not found")
                    }
                    .addOnFailureListener { exception ->
                        onResult(false, "Failed to get receipt: ${exception.message}")
                    }
            }
            .addOnFailureListener { exception ->
                Log.e("BookingRepository", "Failed to submit review: ${exception.message}")
                onResult(false, exception.message)
            }
    }

    private fun updateHomestayRating(
        homestayId: String,
        newRating: Int,
        onResult: (Boolean, String?) -> Unit
    ) {
        firestore.collection("homestays")
            .document(homestayId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val currentRating = (document.get("rating") as? Number)?.toDouble() ?: 0.0
                    val currentReviewCount = (document.get("reviewCount") as? Number)?.toInt() ?: 0

                    val newAverage = if (currentReviewCount == 0) {
                        newRating.toDouble()
                    } else {
                        (currentRating * currentReviewCount + newRating) / (currentReviewCount + 1)
                    }
                    val newCount = currentReviewCount + 1

                    val homestayUpdates = hashMapOf<String, Any>(
                        "rating" to newAverage,
                        "reviewCount" to newCount
                    )

                    firestore.collection("homestays")
                        .document(homestayId)
                        .update(homestayUpdates)
                        .addOnSuccessListener {
                            Log.d("BookingRepository", "Homestay rating updated successfully: rating=$newAverage, count=$newCount")
                            onResult(true, null)
                        }
                        .addOnFailureListener { exception ->
                            Log.e("BookingRepository", "Failed to update homestay rating: ${exception.message}")
                            onResult(false, exception.message)
                        }
                } else {
                    onResult(false, "Homestay not found")
                }
            }
            .addOnFailureListener { exception ->
                onResult(false, "Failed to get homestay: ${exception.message}")
            }
    }

    // Get reviews for a specific homestay
    fun getHomestayReviews(
        homestayId: String,
        onResult: (List<Receipt>) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection("receipts")
            .whereEqualTo("homestayId", homestayId)
            .whereEqualTo("hasReview", true)
            .get()
            .addOnSuccessListener { documents ->
                val reviews = documents.mapNotNull { doc ->
                    doc.toObject(Receipt::class.java)
                }.filter { it.reviewRating > 0 }
                onResult(reviews.sortedByDescending { it.reviewDate })
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load reviews")
            }
    }

    // Get full receipt details by booking reference
    fun getReceiptByReference(
        bookingReference: String,
        onResult: (Receipt?) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection("receipts")
            .document(bookingReference)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val receipt = document.toObject(Receipt::class.java)
                    onResult(receipt)
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load receipt")
            }
    }

    // Update booking status (for cancellations, completion, etc.)
    fun updateBookingStatus(
        bookingReference: String,
        newStatus: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        firestore.collection("receipts")
            .document(bookingReference)
            .update("userStatus", newStatus)
            .addOnSuccessListener {
                Log.d("BookingRepository", "Booking status updated to: $newStatus")

                // If booking was canceled, clean up the homestay's bookedDates
                if (newStatus == "cancelled") {
                    firestore.collection("receipts")
                        .document(bookingReference)
                        .get()
                        .addOnSuccessListener { receiptDoc ->
                            val receipt = receiptDoc.toObject(Receipt::class.java)
                            receipt?.let { r ->
                                cleanupCanceledBookings(r.homestayId) { cleanupSuccess, cleanupError ->
                                    if (cleanupSuccess) {
                                        Log.d("BookingRepository", "Cleanup completed after cancellation")
                                    } else {
                                        Log.e("BookingRepository", "Cleanup failed: $cleanupError")
                                    }
                                }
                            }
                        }
                }

                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                Log.e("BookingRepository", "Failed to update booking status: ${exception.message}")
                onResult(false, exception.message)
            }
    }

    // Get all bookings for a homestay (for admin/owner)
    fun updateBookingDates(
        bookingReference: String,
        newCheckIn: String,
        newCheckOut: String,
        newTotalAmount: Int,
        onResult: (Boolean, String?) -> Unit
    ) {
        val updates = hashMapOf<String, Any>(
            "checkIn" to newCheckIn,
            "checkOut" to newCheckOut,
            "totalAmount" to newTotalAmount
        )

        firestore.collection("receipts")
            .document(bookingReference)
            .update(updates)
            .addOnSuccessListener {
                Log.d("BookingRepository", "Booking dates updated successfully")
                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                Log.e("BookingRepository", "Failed to update booking dates: ${exception.message}")
                onResult(false, exception.message)
            }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun processDateChangePayment(
        bookingReference: String,
        additionalAmount: Int,
        paymentMethod: String,
        newCheckIn: String,
        newCheckOut: String,
        newTotalAmount: Int,
        onResult: (Boolean, String?) -> Unit
    ) {
        // In a real app, you would process the payment here
        // For now, we'll just update the booking dates
        Log.d("BookingRepository", "Processing additional payment of RM$additionalAmount")

        // Simulate payment processing
        val updates = hashMapOf<String, Any>(
            "checkIn" to newCheckIn,
            "checkOut" to newCheckOut,
            "totalAmount" to newTotalAmount,
            // You might want to add a field to track additional payments
            "additionalPayments" to com.google.firebase.firestore.FieldValue.arrayUnion(
                hashMapOf(
                    "amount" to additionalAmount,
                    "paymentMethod" to paymentMethod,
                    "date" to LocalDate.now().toString(),
                    "type" to "date_change"
                )
            )
        )

        firestore.collection("receipts")
            .document(bookingReference)
            .update(updates)
            .addOnSuccessListener {
                Log.d("BookingRepository", "Date change payment processed successfully")
                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                Log.e("BookingRepository", "Failed to process date change payment: ${exception.message}")
                onResult(false, exception.message)
            }
    }
    fun cleanupCanceledBookings(
        homestayId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        // First get the homestay document
        firestore.collection("homestays")
            .document(homestayId)
            .get()
            .addOnSuccessListener { homestayDoc ->
                if (homestayDoc.exists()) {
                    val bookedReferences = homestayDoc.get("bookedDates") as? List<String> ?: emptyList()
                    val canceledReferences = mutableListOf<String>()

                    var completedChecks = 0

                    if (bookedReferences.isEmpty()) {
                        onResult(true, "No bookings to clean up")
                        return@addOnSuccessListener
                    }

                    // Check each booking reference
                    bookedReferences.forEach { bookingRef ->
                        firestore.collection("receipts")
                            .document(bookingRef)
                            .get()
                            .addOnSuccessListener { receiptDoc ->
                                completedChecks++

                                if (receiptDoc.exists()) {
                                    val userStatus = receiptDoc.getString("userStatus") ?: "confirmed"
                                    if (userStatus == "cancelled") {
                                        canceledReferences.add(bookingRef)
                                    }
                                } else {
                                    // Receipt doesn't exist, should be removed
                                    canceledReferences.add(bookingRef)
                                }

                                // When all checks are complete
                                if (completedChecks == bookedReferences.size) {
                                    if (canceledReferences.isNotEmpty()) {
                                        firestore.collection("homestays")
                                            .document(homestayId)
                                            .update("bookedDates", com.google.firebase.firestore.FieldValue.arrayRemove(*canceledReferences.toTypedArray()))
                                            .addOnSuccessListener {
                                                Log.d("BookingRepository", "Cleaned up ${canceledReferences.size} canceled bookings from homestay $homestayId")
                                                onResult(true, "Cleaned up ${canceledReferences.size} bookings")
                                            }
                                            .addOnFailureListener { exception ->
                                                Log.e("BookingRepository", "Failed to cleanup bookings: ${exception.message}")
                                                onResult(false, exception.message)
                                            }
                                    } else {
                                        onResult(true, "No canceled bookings to clean up")
                                    }
                                }
                            }
                            .addOnFailureListener {
                                completedChecks++
                                canceledReferences.add(bookingRef)

                                if (completedChecks == bookedReferences.size) {
                                    if (canceledReferences.isNotEmpty()) {
                                        firestore.collection("homestays")
                                            .document(homestayId)
                                            .update("bookedDates", com.google.firebase.firestore.FieldValue.arrayRemove(*canceledReferences.toTypedArray()))
                                            .addOnSuccessListener {
                                                onResult(true, "Cleaned up ${canceledReferences.size} bookings")
                                            }
                                            .addOnFailureListener { exception ->
                                                onResult(false, exception.message)
                                            }
                                    } else {
                                        onResult(true, "No bookings to clean up")
                                    }
                                }
                            }
                    }
                } else {
                    onResult(false, "Homestay not found")
                }
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.message)
            }
    }
}