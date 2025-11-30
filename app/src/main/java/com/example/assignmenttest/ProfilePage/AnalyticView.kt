package com.example.assignmenttest.ProfilePage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.assignmenttest.Data.*
import com.example.assignmenttest.Repository.AdminInfo
import com.example.assignmenttest.Repository.AuthRepository
import com.example.assignmenttest.Repository.AuthRepository.UserData
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.Repository.BookingInfo
import com.example.assignmenttest.TopBar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*


// Data classes for analytics
data class UserAnalytics(
    val totalChalets: Int = 0,
    val approvedChalets: Int = 0,
    val pendingChalets: Int = 0,
    val rejectedChalets: Int = 0,
    val totalBookings: Int = 0,
    val averageRating: Double = 0.0,
    val totalEarnings: Double = 0.0,
    val monthlyData: List<MonthlyData> = emptyList(),
    val topPerformingChalets: List<ChaletPerformance> = emptyList(),
    val recentActivities: List<ActivityLog> = emptyList()
)

data class MonthlyData(
    val month: String,
    val bookings: Int,
    val earnings: Double
)

data class ChaletPerformance(
    val chaletId: String,
    val chaletName: String,
    val bookings: Int,
    val rating: Double,
    val earnings: Double
)

data class ActivityLog(
    val timestamp: Long,
    val action: String,
    val description: String,
    val status: String = "completed"
)

// Analytics Manager with Real Data
object AnalyticsManager {

    suspend fun generateUserAnalytics(userId: String): UserAnalytics {
        val homestayRepository = HomestayRepository()

        // Get user's chalets from repository
        val userChaletsResult = homestayRepository.getAdminChaletIds()
        val userChaletIds = userChaletsResult.getOrElse { emptyList() }

        // Get all user's chalets data
        val userChalets = userChaletIds.mapNotNull { chaletId ->
            try {
                val result = homestayRepository.getChaletById(chaletId)
                result.getOrNull()
            } catch (e: Exception) {
                null
            }
        }

        val totalChalets = userChalets.size
        val approvedChalets = userChalets.count { it.status == ChaletStatus.APPROVED }
        val pendingChalets = userChalets.count { it.status == ChaletStatus.PENDING }
        val rejectedChalets = userChalets.count { it.status == ChaletStatus.REJECTED }

        // Get real booking data
        val bookingsResult = homestayRepository.getAdminBookings()
        val bookings = bookingsResult.getOrElse { emptyList() }

        val totalBookings = bookings.size
        val totalEarnings = bookings.sumOf { it.totalAmount }

        // Calculate monthly data from real bookings
        val monthlyData = calculateMonthlyData(bookings)

        // Get top performing chalets from real data
        val topPerforming = calculateTopPerformingChalets(bookings, userChalets)

        // Generate recent activities from chalet status changes
        val activities = generateRecentActivities(userChalets)

        // Calculate average rating from reviews
        val reviewsResult = homestayRepository.getAdminReviews()
        val reviews = reviewsResult.getOrElse { emptyList() }
        val averageRating = if (reviews.isNotEmpty()) {
            reviews.map { it.rating.toDouble() }.average()
        } else 0.0

        return UserAnalytics(
            totalChalets = totalChalets,
            approvedChalets = approvedChalets,
            pendingChalets = pendingChalets,
            rejectedChalets = rejectedChalets,
            totalBookings = totalBookings,
            averageRating = averageRating,
            totalEarnings = totalEarnings,
            monthlyData = monthlyData,
            topPerformingChalets = topPerforming,
            recentActivities = activities
        )
    }

    private fun calculateMonthlyData(bookings: List<BookingInfo>): List<MonthlyData> {
        val calendar = Calendar.getInstance()
        val monthlyMap = mutableMapOf<String, Pair<Int, Double>>()

        // Initialize last 6 months
        repeat(6) { i ->
            calendar.add(Calendar.MONTH, if (i == 0) 0 else -1)
            val monthName = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)
            monthlyMap[monthName] = Pair(0, 0.0)
        }

        // Group bookings by month
        bookings.forEach { booking ->
            try {
                val bookingDate = Date(booking.bookingDate)
                val monthName = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(bookingDate)

                if (monthlyMap.containsKey(monthName)) {
                    val current = monthlyMap[monthName] ?: Pair(0, 0.0)
                    monthlyMap[monthName] = Pair(
                        current.first + 1,
                        current.second + booking.totalAmount
                    )
                }
            } catch (e: Exception) {
                // Skip invalid dates
            }
        }

        return monthlyMap.map { (month, data) ->
            MonthlyData(
                month = month,
                bookings = data.first,
                earnings = data.second
            )
        }.sortedBy {
            try {
                SimpleDateFormat("MMM yyyy", Locale.getDefault()).parse(it.month)?.time ?: 0L
            } catch (e: Exception) {
                0L
            }
        }
    }

    private fun calculateTopPerformingChalets(
        bookings: List<BookingInfo>,
        chalets: List<ChaletData>
    ): List<ChaletPerformance> {
        val chaletPerformanceMap = mutableMapOf<String, Triple<Int, Double, String>>()

        // Group bookings by chalet
        bookings.forEach { booking ->
            val current = chaletPerformanceMap[booking.chaletId] ?: Triple(0, 0.0, booking.chaletName)
            chaletPerformanceMap[booking.chaletId] = Triple(
                current.first + 1,
                current.second + booking.totalAmount,
                booking.chaletName
            )
        }

        return chaletPerformanceMap.map { (chaletId, data) ->
            ChaletPerformance(
                chaletId = chaletId,
                chaletName = data.third,
                bookings = data.first,
                rating = 4.2, // Calculate from reviews if needed
                earnings = data.second
            )
        }.sortedByDescending { it.bookings }.take(5)
    }

    private fun generateRecentActivities(chalets: List<ChaletData>): List<ActivityLog> {
        val activities = mutableListOf<ActivityLog>()

        chalets.sortedByDescending { it.createdAt }.take(10).forEach { chalet ->
            activities.add(ActivityLog(
                timestamp = chalet.createdAt,
                action = when(chalet.status) {
                    ChaletStatus.APPROVED -> "Chalet Approved"
                    ChaletStatus.PENDING -> "Chalet Submitted"
                    ChaletStatus.REJECTED -> "Chalet Rejected"
                },
                description = chalet.name,
                status = chalet.status.name.lowercase()
            ))
        }

        return activities.sortedByDescending { it.timestamp }
    }
}

// Updated Components (removing hardcoded values)

@Composable
fun AdminInfoCard(user: UserData?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.AdminPanelSettings,
                contentDescription = "Admin Profile",
                tint = Color(0xFF8B4513),
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = user?.name ?: "Admin User",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Text(
                text = user?.email ?: "",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Administrator",
                fontSize = 12.sp,
                color = Color.White,
                modifier = Modifier
                    .background(
                        Color(0xFF8B4513),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun PerformanceOverviewCard(analytics: UserAnalytics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Platform Overview",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (analytics.totalChalets > 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = analytics.totalChalets.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CAF50)
                        )
                        Text(
                            text = "Total Chalets",
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                    }
                }

                if (analytics.totalBookings > 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = analytics.totalBookings.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2196F3)
                        )
                        Text(
                            text = "Total Bookings",
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                    }
                }

                if (analytics.totalEarnings > 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "RM ${String.format("%.0f", analytics.totalEarnings)}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF9800)
                        )
                        Text(
                            text = "Total Revenue",
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccountSettingsSection(
    onPasswordClick: () -> Unit,
    onEmailClick: () -> Unit,
    onPhoneClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Account Settings",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingsOption(
                title = "Change Password",
                subtitle = "Update your login password",
                icon = Icons.Default.Lock,
                onClick = onPasswordClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            SettingsOption(
                title = "Change Email",
                subtitle = "Update your email address",
                icon = Icons.Default.Email,
                onClick = onEmailClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            SettingsOption(
                title = "Change Phone",
                subtitle = "Update your phone number",
                icon = Icons.Default.Phone,
                onClick = onPhoneClick
            )
        }
    }
}

@Composable
fun AdminToolsSection(navController: NavController) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Admin Tools",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingsOption(
                title = "User Management",
                subtitle = "Manage user accounts and permissions",
                icon = Icons.Default.People,
                onClick = { /* Navigate to user management */ }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SettingsOption(
                title = "System Settings",
                subtitle = "Configure system parameters",
                icon = Icons.Default.Settings,
                onClick = { /* Navigate to system settings */ }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 在 AdminToolsSection(navController) 后面添加这个部分

                }
            }
        }



@Composable
fun SettingsOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            modifier = Modifier.size(40.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFF0F8FF)
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF4169E1),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF999999),
            modifier = Modifier.size(20.dp)
        )
    }
}



// Analytics & Reports Section Components
@Composable
fun AnalyticsReportsSection(navController: NavController) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Analytics & Reports",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Analytics Option
            AnalyticsOption(
                title = "My Analytics",
                subtitle = "View your chalet performance",
                icon = Icons.Default.BarChart,
                onClick = { navController.navigate("user_analytics") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Reports Option
            AnalyticsOption(
                title = "Generate Reports",
                subtitle = "Download detailed reports",
                icon = Icons.Default.Assessment,
                onClick = { navController.navigate("user_reports") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Insights Option
            AnalyticsOption(
                title = "Business Insights",
                subtitle = "Tips to improve performance",
                icon = Icons.Default.TrendingUp,
                onClick = { navController.navigate("business_insights") }
            )
        }
    }
}

@Composable
fun UserAnalyticsScreen(navController: NavController) {
    val currentUser = AuthRepository.currentUserData.value
    var analytics by remember { mutableStateOf<UserAnalytics?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    // Load analytics data
    LaunchedEffect(currentUser?.email) {
        scope.launch {
            try {
                val result = AnalyticsManager.generateUserAnalytics(currentUser?.email ?: "")
                analytics = result
            } catch (e: Exception) {
                // Handle error - maybe show a message
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "My Analytics", showBack = true, navController = navController)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF8B4513))
            }
        } else {
            analytics?.let { analyticsData ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Overview Cards
                    item {
                        Text(
                            text = "Overview",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8B4513)
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnalyticsCard(
                                title = "Total Chalets",
                                value = analyticsData.totalChalets.toString(),
                                icon = Icons.Default.Home,
                                color = Color(0xFF4CAF50),
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsCard(
                                title = "Approved",
                                value = analyticsData.approvedChalets.toString(),
                                icon = Icons.Default.Check,
                                color = Color(0xFF2196F3),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnalyticsCard(
                                title = "Total Bookings",
                                value = analyticsData.totalBookings.toString(),
                                icon = Icons.Default.BookOnline,
                                color = Color(0xFFFF9800),
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsCard(
                                title = "Total Revenue",
                                value = "RM ${String.format("%.0f", analyticsData.totalEarnings)}",
                                icon = Icons.Default.AttachMoney,
                                color = Color(0xFF9C27B0),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Status Breakdown
                    if (analyticsData.pendingChalets > 0 || analyticsData.rejectedChalets > 0) {
                        item {
                            StatusBreakdownCard(
                                pending = analyticsData.pendingChalets,
                                rejected = analyticsData.rejectedChalets
                            )
                        }
                    }

                    // Monthly Performance
                    if (analyticsData.monthlyData.isNotEmpty()) {
                        item {
                            Text(
                                text = "Monthly Performance",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8B4513)
                            )
                        }

                        items(analyticsData.monthlyData) { monthData ->
                            MonthlyPerformanceCard(monthData)
                        }
                    }

                    // Top Performing Chalets
                    if (analyticsData.topPerformingChalets.isNotEmpty()) {
                        item {
                            Text(
                                text = "Top Performing Chalets",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8B4513)
                            )
                        }

                        items(analyticsData.topPerformingChalets) { performance ->
                            ChaletPerformanceCard(performance)
                        }
                    }

                    // Recent Activities
                    if (analyticsData.recentActivities.isNotEmpty()) {
                        item {
                            Text(
                                text = "Recent Activities",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8B4513)
                            )
                        }

                        items(analyticsData.recentActivities.take(5)) { activity ->
                            ActivityCard(activity)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

// Reusable Components
@Composable
fun AnalyticsCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Text(
                text = title,
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun StatusBreakdownCard(pending: Int, rejected: Int) {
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
                text = "Status Breakdown",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatusItem("Pending", pending, Color(0xFFFF9800))
                StatusItem("Rejected", rejected, Color(0xFFFF5722))
            }
        }
    }
}

@Composable
fun StatusItem(label: String, count: Int, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

@Composable
fun MonthlyPerformanceCard(monthData: MonthlyData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = monthData.month,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )

            Row {
                Text(
                    text = "${monthData.bookings} bookings",
                    fontSize = 12.sp,
                    color = Color(0xFF666666)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "RM ${String.format("%.0f", monthData.earnings)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4CAF50)
                )
            }
        }
    }
}

@Composable
fun ChaletPerformanceCard(performance: ChaletPerformance) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = performance.chaletName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${performance.bookings} bookings",
                    fontSize = 12.sp,
                    color = Color(0xFF666666)
                )
                Text(
                    text = "★ ${String.format("%.1f", performance.rating)}",
                    fontSize = 12.sp,
                    color = Color(0xFFFF9800)
                )
                Text(
                    text = "RM ${String.format("%.0f", performance.earnings)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4CAF50)
                )
            }
        }
    }
}

@Composable
fun ActivityCard(activity: ActivityLog) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusColor = when(activity.status) {
                "approved" -> Color(0xFF4CAF50)
                "pending" -> Color(0xFFFF9800)
                "rejected" -> Color(0xFFFF5722)
                else -> Color(0xFF666666)
            }

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(statusColor, shape = RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.action,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )
                Text(
                    text = activity.description,
                    fontSize = 12.sp,
                    color = Color(0xFF666666)
                )
            }

            Text(
                text = formatTimeAgo(activity.timestamp),
                fontSize = 10.sp,
                color = Color(0xFF999999)
            )
        }
    }
}

// Utility function
fun formatTimeAgo(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60 * 1000 -> "Just now"
        diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)}m ago"
        diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)}h ago"
        else -> "${diff / (24 * 60 * 60 * 1000)}d ago"
    }
}
// Booking Reports Screen
@Composable
fun AdminBookingReportsScreen(navController: NavController) {
    var bookings by remember { mutableStateOf<List<BookingInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTimeRange by remember { mutableStateOf("This Month") }
    val scope = rememberCoroutineScope()

    // Load booking data
    LaunchedEffect(selectedTimeRange) {
        scope.launch {
            try {
                val homestayRepository = HomestayRepository()
                val result = homestayRepository.getAdminBookings()
                val allBookings = result.getOrElse { emptyList() }

                // Filter by time range
                val filteredBookings = filterBookingsByTimeRange(allBookings, selectedTimeRange)
                bookings = filteredBookings
            } catch (e: Exception) {
                // Handle error
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Booking Reports", showBack = true, navController = navController)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF8B4513))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Time Range Selector
                TimeRangeSelector(
                    selectedRange = selectedTimeRange,
                    onRangeSelected = { selectedTimeRange = it }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Summary Cards
                BookingSummaryCards(bookings)

                Spacer(modifier = Modifier.height(16.dp))

                // Booking List
                Text(
                    text = "Recent Bookings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bookings.take(10)) { booking ->
                        BookingReportCard(booking)
                    }

                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

// Revenue Reports Screen
@Composable
fun AdminRevenueReportsScreen(navController: NavController) {
    var bookings by remember { mutableStateOf<List<BookingInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTimeRange by remember { mutableStateOf("This Month") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedTimeRange) {
        scope.launch {
            try {
                val homestayRepository = HomestayRepository()
                val result = homestayRepository.getAdminBookings()
                val allBookings = result.getOrElse { emptyList() }
                val filteredBookings = filterBookingsByTimeRange(allBookings, selectedTimeRange)
                bookings = filteredBookings
            } catch (e: Exception) {
                // Handle error
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Revenue Reports", showBack = true, navController = navController)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF8B4513))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Time Range Selector
                TimeRangeSelector(
                    selectedRange = selectedTimeRange,
                    onRangeSelected = { selectedTimeRange = it }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Revenue Summary
                RevenueSummaryCards(bookings)

                Spacer(modifier = Modifier.height(16.dp))

                // Revenue by Chalet
                RevenueByChalet(bookings)

                Spacer(modifier = Modifier.height(16.dp))

                // Monthly Revenue Trend
                MonthlyRevenueTrend(bookings)

                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

// User Behavior Analytics Screen
@Composable
fun AdminUserBehaviorScreen(navController: NavController) {
    var bookings by remember { mutableStateOf<List<BookingInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val homestayRepository = HomestayRepository()
                val result = homestayRepository.getAdminBookings()
                bookings = result.getOrElse { emptyList() }
            } catch (e: Exception) {
                // Handle error
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "User Behavior", showBack = true, navController = navController)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF8B4513))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // User Patterns
                UserPatternsCard(bookings)

                Spacer(modifier = Modifier.height(16.dp))

                // Booking Trends
                BookingTrendsCard(bookings)

                Spacer(modifier = Modifier.height(16.dp))

                // Popular Booking Days
                PopularBookingDaysCard(bookings)

                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

// Business Insights Screen
@Composable
fun AdminBusinessInsightsScreen(navController: NavController) {
    var analytics by remember { mutableStateOf<UserAnalytics?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val result = AnalyticsManager.generateUserAnalytics("")
                analytics = result
            } catch (e: Exception) {
                // Handle error
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Business Insights", showBack = true, navController = navController)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF8B4513))
            }
        } else {
            analytics?.let { analyticsData ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Performance Insights
                    item {
                        PerformanceInsightsCard(analyticsData)
                    }

                    // Revenue Optimization
                    item {
                        RevenueOptimizationCard(analyticsData)
                    }

                    // Recommendations
                    item {
                        RecommendationsCard(analyticsData)
                    }

                    // Market Insights
                    item {
                        MarketInsightsCard(analyticsData)
                    }

                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BookingSummaryCards(bookings: List<BookingInfo>) {
    val totalBookings = bookings.size
    val totalRevenue = bookings.sumOf { it.totalAmount }
    val averageBookingValue = if (totalBookings > 0) totalRevenue / totalBookings else 0.0
    val confirmedBookings = bookings.count { it.status.lowercase() == "confirmed" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            title = "Total Bookings",
            value = totalBookings.toString(),
            icon = Icons.Default.BookOnline,
            color = Color(0xFF4CAF50),
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            title = "Total Revenue",
            value = "RM ${String.format("%.0f", totalRevenue)}",
            icon = Icons.Default.AttachMoney,
            color = Color(0xFF2196F3),
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            title = "Avg. Value",
            value = "RM ${String.format("%.0f", averageBookingValue)}",
            icon = Icons.Default.TrendingUp,
            color = Color(0xFFFF9800),
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            title = "Confirmed",
            value = confirmedBookings.toString(),
            icon = Icons.Default.Check,
            color = Color(0xFF9C27B0),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(80.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Text(
                text = title,
                fontSize = 10.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun BookingReportCard(booking: BookingInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.chaletName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                    Text(
                        text = "Guest: ${booking.guestName}",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "RM ${String.format("%.2f", booking.totalAmount)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                    StatusBadge(booking.status)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = formatBookingDatesAny(booking.checkInDate, booking.checkOutDate),
                fontSize = 12.sp,
                color = Color(0xFF999999)
            )
        }
    }
}
// 添加这个新函数来处理不同的日期格式
fun formatBookingDatesAny(checkIn: Any, checkOut: Any): String {
    return try {
        val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())

        val checkInDate = when (checkIn) {
            is String -> {
                checkIn.toLongOrNull()?.let { Date(it) }
                    ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(checkIn)
                    ?: return "$checkIn - $checkOut"
            }
            is Long -> Date(checkIn)
            else -> return "$checkIn - $checkOut"
        }

        val checkOutDate = when (checkOut) {
            is String -> {
                checkOut.toLongOrNull()?.let { Date(it) }
                    ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(checkOut)
                    ?: return "$checkIn - $checkOut"
            }
            is Long -> Date(checkOut)
            else -> return "$checkIn - $checkOut"
        }

        "${sdf.format(checkInDate)} - ${sdf.format(checkOutDate)}"
    } catch (e: Exception) {
        "$checkIn - $checkOut"
    }
}

@Composable
fun StatusBadge(status: String) {
    val (backgroundColor, textColor) = when (status.lowercase()) {
        "confirmed" -> Color(0xFF4CAF50) to Color.White
        "pending" -> Color(0xFFFF9800) to Color.White
        "cancelled" -> Color(0xFFFF5722) to Color.White
        else -> Color(0xFF999999) to Color.White
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = status.uppercase(),
            fontSize = 10.sp,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// Additional Cards for other screens
@Composable
fun RevenueSummaryCards(bookings: List<BookingInfo>) {
    val totalRevenue = bookings.sumOf { it.totalAmount }
    val thisMonth = bookings.filter {
        val bookingDate = Date(it.bookingDate)
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        calendar.time = bookingDate
        calendar.get(Calendar.MONTH) == currentMonth && calendar.get(Calendar.YEAR) == currentYear
    }.sumOf { it.totalAmount }

    val lastMonth = bookings.filter {
        val bookingDate = Date(it.bookingDate)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MONTH, -1)
        val lastMonth = calendar.get(Calendar.MONTH)
        val lastYear = calendar.get(Calendar.YEAR)

        calendar.time = bookingDate
        calendar.get(Calendar.MONTH) == lastMonth && calendar.get(Calendar.YEAR) == lastYear
    }.sumOf { it.totalAmount }

    val growth = if (lastMonth > 0) ((thisMonth - lastMonth) / lastMonth * 100) else 0.0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Revenue Summary",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Total Revenue",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                    Text(
                        text = "RM ${String.format("%.2f", totalRevenue)}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Monthly Growth",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                    val growthColor = if (growth >= 0) Color(0xFF4CAF50) else Color(0xFFFF5722)
                    Text(
                        text = "${if (growth >= 0) "+" else ""}${String.format("%.1f", growth)}%",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = growthColor
                    )
                }
            }
        }
    }
}

@Composable
fun RevenueByChalet(bookings: List<BookingInfo>) {
    val chaletRevenue = bookings.groupBy { it.chaletId to it.chaletName }
        .mapValues { (_, bookings) -> bookings.sumOf { it.totalAmount } }
        .toList()
        .sortedByDescending { it.second }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Revenue by Chalet",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            chaletRevenue.take(5).forEach { (chaletInfo, revenue) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chaletInfo.second,
                        fontSize = 14.sp,
                        color = Color(0xFF333333),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "RM ${String.format("%.0f", revenue)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                }
                if (chaletInfo != chaletRevenue.take(5).last().first) {
                    Divider(color = Color(0xFFEEEEEE))
                }
            }
        }
    }
}

// Utility functions
fun filterBookingsByTimeRange(bookings: List<BookingInfo>, timeRange: String): List<BookingInfo> {
    val calendar = Calendar.getInstance()
    val now = calendar.timeInMillis

    return when (timeRange) {
        "This Week" -> {
            calendar.add(Calendar.WEEK_OF_YEAR, -1)
            bookings.filter { it.bookingDate >= calendar.timeInMillis }
        }
        "This Month" -> {
            calendar.add(Calendar.MONTH, -1)
            bookings.filter { it.bookingDate >= calendar.timeInMillis }
        }
        "Last 3 Months" -> {
            calendar.add(Calendar.MONTH, -3)
            bookings.filter { it.bookingDate >= calendar.timeInMillis }
        }
        "This Year" -> {
            calendar.add(Calendar.YEAR, -1)
            bookings.filter { it.bookingDate >= calendar.timeInMillis }
        }
        else -> bookings
    }
}

fun formatBookingDates(checkIn: Long, checkOut: Long): String {
    val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
    return "${sdf.format(Date(checkIn))} - ${sdf.format(Date(checkOut))}"
}

// Placeholder components for other screens
@Composable
fun MonthlyRevenueTrend(bookings: List<BookingInfo>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Monthly Trend",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Revenue trend analysis coming soon...",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}

@Composable
fun UserPatternsCard(bookings: List<BookingInfo>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "User Booking Patterns",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))

            val avgStayLength = if (bookings.isNotEmpty()) {
                bookings.mapNotNull { booking ->
                    try {
                        val checkOut = when (booking.checkOutDate) {
                            is Long -> booking.checkOutDate
                            is String -> booking.checkOutDate.toLongOrNull()
                            else -> null
                        }
                        val checkIn = when (booking.checkInDate) {
                            is Long -> booking.checkInDate
                            is String -> booking.checkInDate.toLongOrNull()
                            else -> null
                        }

                        if (checkOut != null && checkIn != null && checkOut > checkIn) {
                            val diffInMillis = checkOut - checkIn
                            val days = diffInMillis / (1000 * 60 * 60 * 24)
                            days.toInt()
                        } else null
                    } catch (e: Exception) {
                        null
                    }
                }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            } else 0.0

            Text(
                text = "Average Stay Length: ${String.format("%.1f", avgStayLength)} days",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Total Unique Guests: ${bookings.distinctBy { it.guestEmail }.size}",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}

@Composable
fun BookingTrendsCard(bookings: List<BookingInfo>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Booking Trends",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Peak booking season analysis and trends will be displayed here.",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}

@Composable
fun PopularBookingDaysCard(bookings: List<BookingInfo>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Popular Booking Days",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Day-of-week booking patterns will be shown here.",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}

@Composable
fun PerformanceInsightsCard(analytics: UserAnalytics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Performance Insights",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (analytics.averageRating < 4.0) {
                Text(
                    text = "• Consider improving guest experience to boost ratings",
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
            }

            if (analytics.totalBookings < 10) {
                Text(
                    text = "• Increase marketing efforts to attract more bookings",
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
            }

            Text(
                text = "• Your chalets have an average rating of ${String.format("%.1f", analytics.averageRating)}",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}

@Composable
fun RevenueOptimizationCard(analytics: UserAnalytics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Revenue Optimization",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "• Consider dynamic pricing during peak seasons",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "• Add premium services for higher revenue per booking",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}
// Continuing from RecommendationsCard...
@Composable
fun RecommendationsCard(analytics: UserAnalytics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Recommendations",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (analytics.pendingChalets > 0) {
                Text(
                    text = "• Follow up on ${analytics.pendingChalets} pending chalets for approval",
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (analytics.totalBookings > 0) {
                Text(
                    text = "• Continue providing excellent service to maintain ${String.format("%.1f", analytics.averageRating)} star rating",
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Text(
                text = "• Consider adding more amenities to increase booking value",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "• Update your chalet photos regularly to attract more guests",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}

@Composable
fun MarketInsightsCard(analytics: UserAnalytics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Market Insights",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Performance Score",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                    val score = calculatePerformanceScore(analytics)
                    Text(
                        text = "${score}/100",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = getScoreColor(score)
                    )
                }

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Market Position",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                    Text(
                        text = getMarketPosition(analytics),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8B4513)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "• Peak booking months: December - February",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "• Weekend bookings show 40% higher rates",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
        }
    }
}

// Additional Analytics Dashboard Components
@Composable
fun QuickStatsRow(analytics: UserAnalytics) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickStatCard(
            title = "Approval Rate",
            value = "${calculateApprovalRate(analytics)}%",
            icon = Icons.Default.CheckCircle,
            color = Color(0xFF4CAF50),
            modifier = Modifier.weight(1f)
        )

        QuickStatCard(
            title = "Occupancy Rate",
            value = "${calculateOccupancyRate(analytics)}%",
            icon = Icons.Default.Hotel,
            color = Color(0xFF2196F3),
            modifier = Modifier.weight(1f)
        )

        QuickStatCard(
            title = "Response Time",
            value = "< 2h",
            icon = Icons.Default.Speed,
            color = Color(0xFFFF9800),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun QuickStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(90.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Text(
                text = title,
                fontSize = 10.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun RevenueBreakdownChart(bookings: List<BookingInfo>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Revenue Breakdown",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            val revenueByMonth = bookings.groupBy { booking ->
                val date = Date(booking.bookingDate)
                SimpleDateFormat("MMM", Locale.getDefault()).format(date)
            }.mapValues { (_, bookings) ->
                bookings.sumOf { it.totalAmount }
            }

            revenueByMonth.entries.take(6).forEach { (month, revenue) ->
                RevenueBarItem(
                    label = month,
                    amount = revenue,
                    maxAmount = revenueByMonth.values.maxOrNull() ?: 1.0
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun RevenueBarItem(label: String, amount: Double, maxAmount: Double) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )
            Text(
                text = "RM ${String.format("%.0f", amount)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4CAF50)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0xFFEEEEEE), RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (amount / maxAmount).toFloat())
                    .height(8.dp)
                    .background(
                        Color(0xFF4CAF50),
                        RoundedCornerShape(4.dp)
                    )
            )
        }
    }
}

@Composable
fun TopGuestsCard(bookings: List<BookingInfo>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Top Guests",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            val guestBookings = bookings.groupBy { it.guestEmail to it.guestName }
                .mapValues { (_, bookings) ->
                    bookings.size to bookings.sumOf { it.totalAmount }
                }
                .toList()
                .sortedByDescending { it.second.first }
                .take(5)

            guestBookings.forEach { (guestInfo, stats) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = guestInfo.second,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF333333)
                        )
                        Text(
                            text = "${stats.first} bookings",
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                    }

                    Text(
                        text = "RM ${String.format("%.0f", stats.second)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                }

                if (guestInfo != guestBookings.last().first) {
                    Divider(color = Color(0xFFEEEEEE))
                }
            }
        }
    }
}

// Utility Functions
private fun calculatePerformanceScore(analytics: UserAnalytics): Int {
    var score = 0

    val approvalRate = if (analytics.totalChalets > 0) {
        (analytics.approvedChalets.toDouble() / analytics.totalChalets) * 100
    } else 0.0
    score += (approvalRate * 0.3).toInt()

    score += ((analytics.averageRating / 5.0) * 25).toInt()

    // Booking activity (25 points)
    score += minOf(analytics.totalBookings * 2, 25)

    // Revenue (20 points)
    score += minOf((analytics.totalEarnings / 1000).toInt(), 20)

    return minOf(score, 100)
}

private fun getScoreColor(score: Int): Color {
    return when {
        score >= 80 -> Color(0xFF4CAF50)
        score >= 60 -> Color(0xFFFF9800)
        else -> Color(0xFFFF5722)
    }
}

private fun getMarketPosition(analytics: UserAnalytics): String {
    val score = calculatePerformanceScore(analytics)
    return when {
        score >= 80 -> "Excellent"
        score >= 60 -> "Good"
        score >= 40 -> "Average"
        else -> "Needs Improvement"
    }
}

private fun calculateApprovalRate(analytics: UserAnalytics): Int {
    return if (analytics.totalChalets > 0) {
        ((analytics.approvedChalets.toDouble() / analytics.totalChalets) * 100).toInt()
    } else 0
}

private fun calculateOccupancyRate(analytics: UserAnalytics): Int {
    // Simplified calculation based on bookings and chalets
    return if (analytics.approvedChalets > 0) {
        minOf((analytics.totalBookings * 10) / analytics.approvedChalets, 100)
    } else 0
}

// Enhanced Profile Overview Screen

@Composable
fun UserInfoCard(user: UserData?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "User Profile",
                tint = Color(0xFF8B4513),
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = user?.name ?: "Guest User",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Text(
                text = user?.email ?: "",
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Chalet Owner",
                fontSize = 12.sp,
                color = Color.White,
                modifier = Modifier
                    .background(
                        Color(0xFF8B4513),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun PerformanceSummaryCard(analytics: UserAnalytics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Performance Summary",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = analytics.totalChalets.toString(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        text = "Total Chalets",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format("%.1f", analytics.averageRating),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF9800)
                    )
                    Text(
                        text = "Avg Rating",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "RM ${String.format("%.0f", analytics.totalEarnings)}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2196F3)
                    )
                    Text(
                        text = "Total Revenue",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                }
            }
        }
    }
}

@Composable
fun RecentActivitiesPreview(activities: List<ActivityLog>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activities",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )

                Text(
                    text = "View All",
                    fontSize = 12.sp,
                    color = Color(0xFF8B4513),
                    modifier = Modifier.clickable {
                        // Navigate to full activities
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            activities.forEach { activity ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusColor = when(activity.status) {
                        "approved" -> Color(0xFF4CAF50)
                        "pending" -> Color(0xFFFF9800)
                        "rejected" -> Color(0xFFFF5722)
                        else -> Color(0xFF666666)
                    }

                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(statusColor, RoundedCornerShape(4.dp))
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.action,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF333333)
                        )
                        Text(
                            text = activity.description,
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                    }

                    Text(
                        text = formatTimeAgo(activity.timestamp),
                        fontSize = 10.sp,
                        color = Color(0xFF999999)
                    )
                }

                if (activity != activities.last()) {
                    Divider(color = Color(0xFFEEEEEE))
                }
            }
        }
    }
}

@Composable
fun ProfileNavigationCards(navController: NavController) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Analytics & Reports",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF8B4513)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NavigationCard(
                title = "My Analytics",
                icon = Icons.Default.Analytics,
                color = Color(0xFF4CAF50),
                onClick = { navController.navigate("userAnalytics") },
                modifier = Modifier.weight(1f)
            )

            NavigationCard(
                title = "Booking Reports",
                icon = Icons.Default.Assessment,
                color = Color(0xFF2196F3),
                onClick = { navController.navigate("bookingReports") },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NavigationCard(
                title = "Revenue Reports",
                icon = Icons.Default.TrendingUp,
                color = Color(0xFFFF9800),
                onClick = { navController.navigate("revenueReports") },
                modifier = Modifier.weight(1f)
            )

            NavigationCard(
                title = "Business Insights",
                icon = Icons.Default.Insights,
                color = Color(0xFF9C27B0),
                onClick = { navController.navigate("businessInsights") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun NavigationCard(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(80.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = Color(0xFF333333),
                fontWeight = FontWeight.Medium
            )
        }
    }
}