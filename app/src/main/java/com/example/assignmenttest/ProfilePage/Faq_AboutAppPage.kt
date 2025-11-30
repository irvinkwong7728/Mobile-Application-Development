package com.example.assignmenttest.ProfilePage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.assignmenttest.TopBar

@Composable
fun FAQScreen(navController: NavController) {
    var expandedItems by remember { mutableStateOf(setOf<Int>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(
            title = "Frequently Asked Questions",
            navController = navController,
            showBack = true
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "Find answers to common questions about our homestay booking platform",
                fontSize = 16.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // FAQ Categories
            FAQCategory(
                title = "Booking & Reservations",
                icon = Icons.Default.BookOnline,
                faqs = bookingFAQs,
                expandedItems = expandedItems,
                onExpandToggle = { index ->
                    expandedItems = if (expandedItems.contains(index)) {
                        expandedItems - index
                    } else {
                        expandedItems + index
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            FAQCategory(
                title = "Payment & Refunds",
                icon = Icons.Default.Payment,
                faqs = paymentFAQs,
                expandedItems = expandedItems,
                onExpandToggle = { index ->
                    expandedItems = if (expandedItems.contains(index)) {
                        expandedItems - index
                    } else {
                        expandedItems + index
                    }
                },
                startIndex = 100
            )

            Spacer(modifier = Modifier.height(16.dp))

            FAQCategory(
                title = "Account & Profile",
                icon = Icons.Default.AccountCircle,
                faqs = accountFAQs,
                expandedItems = expandedItems,
                onExpandToggle = { index ->
                    expandedItems = if (expandedItems.contains(index)) {
                        expandedItems - index
                    } else {
                        expandedItems + index
                    }
                },
                startIndex = 200
            )

            Spacer(modifier = Modifier.height(16.dp))

            FAQCategory(
                title = "Technical Support",
                icon = Icons.Default.Support,
                faqs = technicalFAQs,
                expandedItems = expandedItems,
                onExpandToggle = { index ->
                    expandedItems = if (expandedItems.contains(index)) {
                        expandedItems - index
                    } else {
                        expandedItems + index
                    }
                },
                startIndex = 300
            )

            Spacer(modifier = Modifier.height(24.dp))

            FAQCategory(
                title = "Homestay Specific Support",
                icon = Icons.Default.QuestionAnswer,
                faqs = homestaySpecificFAQs,
                expandedItems = expandedItems,
                onExpandToggle = { index ->
                    expandedItems = if (expandedItems.contains(index)) {
                        expandedItems - index
                    } else {
                        expandedItems + index
                    }
                },
                startIndex = 400
            )



        }
    }
}

@Composable
fun FAQCategory(
    title: String,
    icon: ImageVector,
    faqs: List<FAQItem>,
    expandedItems: Set<Int>,
    onExpandToggle: (Int) -> Unit,
    startIndex: Int = 0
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            faqs.forEachIndexed { index, faq ->
                val itemIndex = startIndex + index
                FAQItemView(
                    faq = faq,
                    isExpanded = expandedItems.contains(itemIndex),
                    onToggle = { onExpandToggle(itemIndex) }
                )

                if (index < faqs.size - 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun FAQItemView(
    faq: FAQItem,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) Color(0xFFF5F5F5) else Color.Transparent
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 1.dp else 0.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = faq.question,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = Color(0xFF666666)
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = faq.answer,
                    fontSize = 14.sp,
                    color = Color(0xFF666666),
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun AboutAppScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(
            title = "About App",
            navController = navController,
            showBack = true
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Logo/Icon Placeholder
            Card(
                modifier = Modifier.size(100.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE4B5))
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "App Logo",
                        tint = Color(0xFF8B4513),
                        modifier = Modifier.size(60.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "HomeStay Booking App",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Version 1.0.0",
                fontSize = 16.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // App Description
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "About Our App",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Welcome to the premier homestay booking platform in Malaysia. Our app connects travelers with authentic local accommodations, providing unique experiences and comfortable stays throughout the country.",
                        fontSize = 14.sp,
                        color = Color(0xFF666666),
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Features:",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    FeatureItem("Easy booking and reservation system")
                    FeatureItem("Verified homestay listings with detailed information")
                    FeatureItem("Secure payment processing")
                    FeatureItem("Real-time availability and pricing")
                    FeatureItem("Customer reviews and ratings")
                    FeatureItem("24/7 customer support")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Company Information
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Company Information",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    InfoItem(
                        icon = Icons.Default.Person,
                        label = "Developer",
                        value = "Tan Jia Qi ,Mok Yin Xin ,Irvin Kwong Yung Hern"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    InfoItem(
                        icon = Icons.Default.LocationOn,
                        label = "Location",
                        value = "Tunku Abdul Rahman University of Management and Technology (TAR UMT)"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    InfoItem(
                        icon = Icons.Default.Groups,
                        label = "Team Name",
                        value = "stay"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    InfoItem(
                        icon = Icons.Default.Face,
                        label = "Teacher Name",
                        value = "JIA SENG TAN"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Technical Information
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Technical Information",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    InfoItem(
                        icon = Icons.Default.Android,
                        label = "Platform",
                        value = "Android"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    InfoItem(
                        icon = Icons.Default.Code,
                        label = "Built with",
                        value = "Kotlin & Jetpack Compose"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    InfoItem(
                        icon = Icons.Default.Storage,
                        label = "Database",
                        value = "Firebase Firestore"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    InfoItem(
                        icon = Icons.Default.Update,
                        label = "Last Updated",
                        value = "September 2025"
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Legal Information
            Text(
                text = "© 2025 HomeStay Solutions Sdn Bhd. All rights reserved.",
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Privacy Policy",
                    fontSize = 12.sp,
                    color = Color.Blue,
                    modifier = Modifier.clickable { /* Open Privacy Policy */ }
                )

                Text(
                    text = "Terms of Service",
                    fontSize = 12.sp,
                    color = Color.Blue,
                    modifier = Modifier.clickable { /* Open Terms of Service */ }
                )
            }
        }
    }
}

@Composable
fun FeatureItem(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF4CAF50),
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = text,
            fontSize = 14.sp,
            color = Color(0xFF666666)
        )
    }
}

@Composable
fun InfoItem(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF666666),
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color.Gray
            )
            Text(
                text = value,
                fontSize = 14.sp,
                color = Color.Black
            )
        }
    }
}

// Data classes and sample data
data class FAQItem(
    val question: String,
    val answer: String
)

val bookingFAQs = listOf(
    FAQItem(
        question = "How do I book a homestay?",
        answer = "Browse available homestays, select your dates and number of guests, then click 'Book Now'. Provide guest details and payment info to complete your reservation."
    ),
    FAQItem(
        question = "Can I change my booking dates?",
        answer = "Yes, You can modify your booking dates through the 'My Bookings' section. Navigate to your booking details and use the 'Change Dates' option to select new check-in/out dates. Date changes are subject to availability and may affect pricing."
    ),
    FAQItem(
        question = "What is the guest and room selection process?",
        answer = "Our Guest & Room Manager allows you to select the number of adults, children, and rooms. Each homestay has maximum limits which are displayed during selection. You must have at least 1 adult per booking."),
    FAQItem(
        question = "What if my booking is not confirmed?",
        answer = "Most bookings confirm instantly. If host approval is required, you'll receive confirmation within 24 hours. Check your booking status in 'My Bookings'."
    )
)

val paymentFAQs = listOf(
    FAQItem(
        question = "What payment methods are accepted?",
        answer = "We accept major credit/debit cards and online banking and tng for Malaysian users. All transactions are processed securely through our encrypted payment system."
    ),
    FAQItem(
        question = "Are my payment details secure?",
        answer = "Yes! All payment information is encrypted and securely stored. We use industry-standard security measures to protect your financial data. You can manage or delete saved payment methods at any time."),
    FAQItem(
        question = "Can I use multiple payment methods?",
        answer = "Currently, each booking must be paid with a single payment method. However, you can save multiple cards and choose which one to use for each booking during the payment process."),
    FAQItem(
        question = "Are there any hidden fees?",
        answer = "All fees (accommodation cost, service fees, taxes) are shown clearly before booking. There are no hidden charges."
    )
)

val accountFAQs = listOf(
    FAQItem(
        question = "How do I create an account?",
        answer = "Click 'Sign Up', provide your email, create a password, and verify via email."
    ),
    FAQItem(
        question = "Can I switch between user and admin roles?",
        answer = "Yes! If you're a chalet owner, you can switch to admin mode using the 'Switch to Chalet Owner' option. This gives you access to property management tools and analytics. You can switch back to user mode at any time."
    ),
    FAQItem(
        question = "How do I update my profile information?",
        answer = "Go to your Profile, tap the field you want to edit ( email,phone, avatar), make changes, and save. Updates are reflected in real-time."
    ),
    FAQItem(
        question = "How do I delete my account?",
        answer = "Go to Settings in your profile to delete your account. This action is permanent and removes all booking history and preferences."
    )
)

val technicalFAQs = listOf(
    FAQItem(
        question = "The app is not loading properly. What should I do?",
        answer = "Close and reopen the app, check your internet connection, or restart your device."
    ),
    FAQItem(
        question = "How does the image carousel work?",
        answer = "Our homestay detail pages feature a horizontal image carousel. Swipe left or right to view all property images. The counter shows your current position in the image gallery. Tap any image to view it in full screen."
    ),
    FAQItem(
        question = "How do the search and filter features work?",
        answer = "Use the search bar to find homestays by name. The filter system allows multi-criteria filtering including amenities, location types, and booking options. Applied filters show the number of matching results."),
    FAQItem(
        question = "Why can't I select certain dates on the calendar?",
        answer = "Dates may be unavailable due to: 1) Previous bookings (blocked dates show in gray), 2) Past dates (automatically disabled). Check the calendar for color-coded availability."
    )
)

val homestaySpecificFAQs = listOf(
    FAQItem(
        question = "How do I contact a homestay host?",
        answer = "On any homestay detail page, scroll to the 'Host' section. You can see the host's email and phone number (if provided). Tap on these to send an email or make a call directly from the app.",
    ),
    FAQItem(
        question = "What information is shown in homestay details?",
        answer = "Each homestay shows: description, amenities, location with Google Maps integration, host information, guest/room capacity, pricing, cancellation policies, and real user reviews with ratings.",

    ),
    FAQItem(
        question = "How are homestay ratings calculated?",
        answer = "Ratings are based on real guest reviews across multiple categories. The overall rating is an average of all reviews. You can see detailed rating breakdowns in the 'Review' tab of each homestay.",

    ),
    FAQItem(
        question = "Can I see all properties from the same host?",
        answer = "Yes! Tap on the host's profile picture or name in the homestay detail page to view 'More from this Host'. This shows all properties managed by the same host with their availability and ratings.",

    )
)

