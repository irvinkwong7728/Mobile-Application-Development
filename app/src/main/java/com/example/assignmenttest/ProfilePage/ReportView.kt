package com.example.assignmenttest.ProfilePage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*


data class ReportOption(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val estimatedTime: String,
    val isAvailable: Boolean = true
)

data class GeneratedReport(
    val id: String,
    val title: String,
    val type: String,
    val generatedDate: Long,
    val size: String,
    val status: ReportStatus = ReportStatus.READY,
    val downloadUrl: String? = null
)

enum class ReportStatus {
    GENERATING, READY, FAILED, EXPIRED
}

// User Reports Screen
@Composable
fun UserReportsScreen(navController: NavController) {
    var selectedTimeRange by remember { mutableStateOf("Last 30 days") }
    var isGenerating by remember { mutableStateOf(false) }
    var generatedReports by remember { mutableStateOf(getSampleUserReports()) }

    val reportOptions = listOf(
        ReportOption(
            id = "performance",
            title = "Performance Report",
            description = "Detailed analysis of your chalet performance, bookings, and revenue",
            icon = Icons.Default.TrendingUp,
            estimatedTime = "2-3 minutes"
        ),
        ReportOption(
            id = "financial",
            title = "Financial Summary",
            description = "Income breakdown, expenses, and profit analysis",
            icon = Icons.Default.AttachMoney,
            estimatedTime = "1-2 minutes"
        ),
        ReportOption(
            id = "occupancy",
            title = "Occupancy Report",
            description = "Booking patterns, seasonal trends, and availability analysis",
            icon = Icons.Default.CalendarMonth,
            estimatedTime = "2 minutes"
        ),
        ReportOption(
            id = "guest",
            title = "Guest Analytics",
            description = "Guest demographics, feedback, and satisfaction metrics",
            icon = Icons.Default.People,
            estimatedTime = "3 minutes"
        ),
        ReportOption(
            id = "marketing",
            title = "Marketing Performance",
            description = "View sources, conversion rates, and marketing effectiveness",
            icon = Icons.Default.Campaign,
            estimatedTime = "2 minutes"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Generate Reports", showBack = true, navController = navController)


        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Time Range Selector
            item {
                TimeRangeSelector(
                    selectedRange = selectedTimeRange,
                    onRangeSelected = { selectedTimeRange = it }
                )
            }

            // Report Options
            item {
                Text(
                    text = "Available Reports",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            items(reportOptions) { option ->
                ReportOptionCard(
                    option = option,
                    timeRange = selectedTimeRange,
                    isGenerating = isGenerating,
                    onGenerate = { reportOption ->
                        isGenerating = true
                        // Simulate report generation
                        // In real app, this would call your backend API
                    }
                )
            }

            // Generated Reports Section
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Recent Reports",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            items(generatedReports) { report ->
                GeneratedReportCard(
                    report = report,
                    onDownload = { reportId ->
                        // Handle download
                    },
                    onDelete = { reportId ->
                        generatedReports = generatedReports.filter { it.id != reportId }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    // Show generating dialog
    if (isGenerating) {
        ReportGeneratingDialog(
            onComplete = {
                isGenerating = false
                // Add new report to the list
                val newReport = GeneratedReport(
                    id = "report_${System.currentTimeMillis()}",
                    title = "Performance Report",
                    type = "PDF",
                    generatedDate = System.currentTimeMillis(),
                    size = "2.3 MB"
                )
                generatedReports = listOf(newReport) + generatedReports
            }
        )
    }
}

// Admin Reports Screen
@Composable
fun AdminReportsScreen(navController: NavController) {
    var selectedTimeRange by remember { mutableStateOf("Last 30 days") }
    var isGenerating by remember { mutableStateOf(false) }
    var generatedReports by remember { mutableStateOf(getSampleAdminReports()) }

    val adminReportOptions = listOf(
        ReportOption(
            id = "platform_overview",
            title = "Platform Overview",
            description = "Complete platform statistics, user activity, and growth metrics",
            icon = Icons.Default.Dashboard,
            estimatedTime = "3-5 minutes"
        ),
        ReportOption(
            id = "user_analytics",
            title = "User Analytics Report",
            description = "User behavior, registration trends, and engagement metrics",
            icon = Icons.Default.People,
            estimatedTime = "4 minutes"
        ),
        ReportOption(
            id = "revenue_analysis",
            title = "Revenue Analysis",
            description = "Platform revenue, commission analysis, and financial projections",
            icon = Icons.Default.AttachMoney,
            estimatedTime = "3 minutes"
        ),
        ReportOption(
            id = "chalet_performance",
            title = "Chalet Performance Report",
            description = "Top performing properties, approval rates, and quality metrics",
            icon = Icons.Default.Home,
            estimatedTime = "5 minutes"
        ),
        ReportOption(
            id = "system_health",
            title = "System Health Report",
            description = "Technical performance, errors, and system usage statistics",
            icon = Icons.Default.Monitor,
            estimatedTime = "2 minutes"
        ),
        ReportOption(
            id = "compliance",
            title = "Compliance Report",
            description = "Regulatory compliance, approval workflows, and audit trails",
            icon = Icons.Default.Security,
            estimatedTime = "4 minutes"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Admin Reports", showBack = true,navController = navController)


        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Time Range Selector
            item {
                TimeRangeSelector(
                    selectedRange = selectedTimeRange,
                    onRangeSelected = { selectedTimeRange = it }
                )
            }

            // Quick Stats Card
            item {
                QuickStatsCard()
            }

            // Report Options
            item {
                Text(
                    text = "Available Admin Reports",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            items(adminReportOptions) { option ->
                ReportOptionCard(
                    option = option,
                    timeRange = selectedTimeRange,
                    isGenerating = isGenerating,
                    onGenerate = { reportOption ->
                        isGenerating = true
                    }
                )
            }

            // Generated Reports Section
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Recent Admin Reports",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            items(generatedReports) { report ->
                GeneratedReportCard(
                    report = report,
                    onDownload = { reportId ->
                        // Handle download
                    },
                    onDelete = { reportId ->
                        generatedReports = generatedReports.filter { it.id != reportId }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    if (isGenerating) {
        ReportGeneratingDialog(
            onComplete = {
                isGenerating = false
                val newReport = GeneratedReport(
                    id = "admin_report_${System.currentTimeMillis()}",
                    title = "Platform Overview Report",
                    type = "PDF",
                    generatedDate = System.currentTimeMillis(),
                    size = "5.7 MB"
                )
                generatedReports = listOf(newReport) + generatedReports
            }
        )
    }
}

// Business Insights Screen
@Composable
fun BusinessInsightsScreen(navController: NavController) {
    val insights = remember { getBusinessInsights() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Business Insights", showBack = true, navController = navController)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Personalized Recommendations",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
                Text(
                    text = "AI-powered insights to improve your chalet performance",
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
            }

            items(insights) { insight ->
                BusinessInsightCard(insight)
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

// Component Composables
@Composable
fun TimeRangeSelector(
    selectedRange: String,
    onRangeSelected: (String) -> Unit
) {
    val timeRanges = listOf(
        "Last 7 days",
        "Last 30 days",
        "Last 3 months",
        "Last 6 months",
        "Last year",
        "All time"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Time Range",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(timeRanges) { range ->
                    FilterChip(
                        onClick = { onRangeSelected(range) },
                        label = { Text(range, fontSize = 12.sp) },
                        selected = selectedRange == range,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF4169E1),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ReportOptionCard(
    option: ReportOption,
    timeRange: String,
    isGenerating: Boolean,
    onGenerate: (ReportOption) -> Unit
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    modifier = Modifier.size(48.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF0F8FF)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = Color(0xFF4169E1),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                    Text(
                        text = option.description,
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                    Text(
                        text = "Est. time: ${option.estimatedTime}",
                        fontSize = 10.sp,
                        color = Color(0xFF999999)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "For: $timeRange",
                    fontSize = 12.sp,
                    color = Color(0xFF666666)
                )

                Button(
                    onClick = { onGenerate(option) },
                    enabled = option.isAvailable && !isGenerating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4169E1)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating...", fontSize = 12.sp)
                    } else {
                        Text("Generate", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun GeneratedReportCard(
    report: GeneratedReport,
    onDownload: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator
            val statusColor = when (report.status) {
                ReportStatus.READY -> Color(0xFF4CAF50)
                ReportStatus.GENERATING -> Color(0xFFFF9800)
                ReportStatus.FAILED -> Color(0xFFFF5722)
                ReportStatus.EXPIRED -> Color(0xFF9E9E9E)
            }

            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(statusColor, RoundedCornerShape(6.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )
                Text(
                    text = "${report.type} • ${report.size} • ${formatDate(report.generatedDate)}",
                    fontSize = 12.sp,
                    color = Color(0xFF666666)
                )
                Text(
                    text = report.status.name.lowercase().replaceFirstChar { it.uppercase() },
                    fontSize = 10.sp,
                    color = statusColor
                )
            }

            // Action buttons
            Row {
                if (report.status == ReportStatus.READY) {
                    IconButton(onClick = { onDownload(report.id) }) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Download",
                            tint = Color(0xFF4169E1),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(onClick = { onDelete(report.id) }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = Color(0xFFFF5722),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickStatsCard() {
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
                text = "Quick Platform Stats",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickStatItem("Active Users", "1,247", Color(0xFF4CAF50))
                QuickStatItem("Pending Reviews", "23", Color(0xFFFF9800))
                QuickStatItem("Total Revenue", "RM 45.2K", Color(0xFF2196F3))
            }
        }
    }
}

@Composable
fun QuickStatItem(label: String, value: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF666666),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ReportGeneratingDialog(onComplete: () -> Unit) {
    var progress by remember { mutableStateOf(0f) }
    var currentStep by remember { mutableStateOf("Preparing data...") }

    val steps = listOf(
        "Preparing data...",
        "Analyzing metrics...",
        "Generating charts...",
        "Compiling report...",
        "Finalizing document..."
    )

    LaunchedEffect(Unit) {
        steps.forEachIndexed { index, step ->
            currentStep = step
            val targetProgress = (index + 1) / steps.size.toFloat()

            // Animate progress
            while (progress < targetProgress) {
                delay(100)
                progress = minOf(progress + 0.05f, targetProgress)
            }

            delay(800) // Wait at each step
        }

        delay(500)
        onComplete()
    }

    AlertDialog(
        onDismissRequest = { },
        title = {
            Text(
                text = "Generating Report",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF4169E1)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = currentStep,
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
            }
        },
        confirmButton = { },
        containerColor = Color.White
    )
}

@Composable
fun BusinessInsightCard(insight: BusinessInsight) {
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = insight.icon,
                    contentDescription = null,
                    tint = insight.priority.color,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = insight.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                    Text(
                        text = insight.priority.label,
                        fontSize = 12.sp,
                        color = insight.priority.color,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (insight.impact != null) {
                    Text(
                        text = insight.impact,
                        fontSize = 12.sp,
                        color = Color(0xFF4CAF50),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = insight.description,
                fontSize = 14.sp,
                color = Color(0xFF666666)
            )

            if (insight.actionItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Action Items:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )

                insight.actionItems.forEach { action ->
                    Text(
                        text = "• $action",
                        fontSize = 12.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                    )
                }
            }
        }
    }
}

// Data classes for Business Insights
data class BusinessInsight(
    val title: String,
    val description: String,
    val priority: InsightPriority,
    val icon: ImageVector,
    val impact: String? = null,
    val actionItems: List<String> = emptyList()
)

enum class InsightPriority(val label: String, val color: Color) {
    HIGH("High Priority", Color(0xFFFF5722)),
    MEDIUM("Medium Priority", Color(0xFFFF9800)),
    LOW("Low Priority", Color(0xFF4CAF50))
}

// Sample data functions
fun getSampleUserReports(): List<GeneratedReport> {
    return listOf(
        GeneratedReport(
            id = "1",
            title = "Performance Report - November 2024",
            type = "PDF",
            generatedDate = System.currentTimeMillis() - 86400000,
            size = "3.2 MB",
            status = ReportStatus.READY
        ),
        GeneratedReport(
            id = "2",
            title = "Financial Summary - Q4 2024",
            type = "Excel",
            generatedDate = System.currentTimeMillis() - 172800000,
            size = "1.8 MB",
            status = ReportStatus.READY
        ),
        GeneratedReport(
            id = "3",
            title = "Guest Analytics - October 2024",
            type = "PDF",
            generatedDate = System.currentTimeMillis() - 259200000,
            size = "2.1 MB",
            status = ReportStatus.EXPIRED
        )
    )
}

fun getSampleAdminReports(): List<GeneratedReport> {
    return listOf(
        GeneratedReport(
            id = "admin_1",
            title = "Platform Overview - November 2024",
            type = "PDF",
            generatedDate = System.currentTimeMillis() - 43200000,
            size = "5.7 MB",
            status = ReportStatus.READY
        ),
        GeneratedReport(
            id = "admin_2",
            title = "User Analytics Report - Q4 2024",
            type = "Excel",
            generatedDate = System.currentTimeMillis() - 86400000,
            size = "3.4 MB",
            status = ReportStatus.READY
        ),
        GeneratedReport(
            id = "admin_3",
            title = "Revenue Analysis - November 2024",
            type = "PDF",
            generatedDate = System.currentTimeMillis() - 172800000,
            size = "4.1 MB",
            status = ReportStatus.GENERATING
        )
    )
}

fun getBusinessInsights(): List<BusinessInsight> {
    return listOf(
        BusinessInsight(
            title = "Optimize Your Pricing",
            description = "Your current pricing is 15% below market average. Consider increasing rates during peak seasons to maximize revenue.",
            priority = InsightPriority.HIGH,
            icon = Icons.Default.TrendingUp,
            impact = "+25% revenue",
            actionItems = listOf(
                "Research competitor pricing in your area",
                "Implement dynamic pricing for weekends",
                "Add premium packages for special occasions"
            )
        ),
        BusinessInsight(
            title = "Improve Photo Quality",
            description = "Properties with professional photos receive 40% more bookings. Your current photos could be enhanced.",
            priority = InsightPriority.MEDIUM,
            icon = Icons.Default.PhotoCamera,
            impact = "+40% bookings",
            actionItems = listOf(
                "Hire a professional photographer",
                "Take photos during golden hour",
                "Showcase unique property features"
            )
        ),
        BusinessInsight(
            title = "Add More Amenities",
            description = "Properties with WiFi, parking, and kitchen facilities have higher booking rates.",
            priority = InsightPriority.MEDIUM,
            icon = Icons.Default.Wifi,
            impact = "+20% interest",
            actionItems = listOf(
                "Upgrade internet connectivity",
                "Provide dedicated parking",
                "Stock kitchen essentials"
            )
        ),
        BusinessInsight(
            title = "Respond Faster to Inquiries",
            description = "Your average response time is 4 hours. Hosts who respond within 1 hour get 3x more bookings.",
            priority = InsightPriority.HIGH,
            icon = Icons.Default.Speed,
            impact = "+3x bookings",
            actionItems = listOf(
                "Enable push notifications",
                "Set up auto-responses",
                "Check messages regularly"
            )
        )
    )
}

// Utility function
fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Composable
fun AdminUserAnalyticsScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "User Analytics", showBack = true, navController = navController)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "User Behavior Analytics",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            // User registration trends
            item {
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
                            text = "User Registration Trends",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF333333)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Mock chart data visualization
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ChartBar("Jan", 45, Color(0xFF4CAF50))
                            ChartBar("Feb", 52, Color(0xFF2196F3))
                            ChartBar("Mar", 38, Color(0xFFFF9800))
                            ChartBar("Apr", 67, Color(0xFF9C27B0))
                            ChartBar("May", 74, Color(0xFFFF5722))
                        }
                    }
                }
            }

            // User activity patterns
            item {
                UserActivityPatternsCard()
            }

            // Demographics breakdown
            item {
                UserDemographicsCard()
            }

            // User engagement metrics
            item {
                UserEngagementCard()
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
fun AdminSystemReportsScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "System Reports", navController = navController, showBack = true)


        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "System Health & Performance",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            // System status overview
            item {
                SystemStatusCard()
            }

            // Error tracking
            item {
                ErrorTrackingCard()
            }

            // Performance metrics
            item {
                PerformanceMetricsCard()
            }

            // Database health
            item {
                DatabaseHealthCard()
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

// Supporting components for the additional screens:

@Composable
fun ChartBar(label: String, value: Int, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(30.dp)
                .height((value / 2).dp)
                .background(color, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = value.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF333333)
        )

        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF666666)
        )
    }
}

@Composable
fun UserActivityPatternsCard() {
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
                text = "User Activity Patterns",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Peak usage hours
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ActivityMetric("Peak Hours", "2-4 PM", Color(0xFF4CAF50))
                ActivityMetric("Daily Active", "1,247", Color(0xFF2196F3))
                ActivityMetric("Session Avg", "12.5 min", Color(0xFFFF9800))
            }
        }
    }
}

@Composable
fun UserDemographicsCard() {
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
                text = "User Demographics",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Age distribution
            DemographicItem("18-24", "23%", Color(0xFF4CAF50))
            DemographicItem("25-34", "35%", Color(0xFF2196F3))
            DemographicItem("35-44", "25%", Color(0xFFFF9800))
            DemographicItem("45+", "17%", Color(0xFF9C27B0))
        }
    }
}

@Composable
fun UserEngagementCard() {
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
                text = "User Engagement Metrics",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                EngagementMetric("Retention Rate", "68%", Color(0xFF4CAF50))
                EngagementMetric("Bounce Rate", "24%", Color(0xFFFF5722))
                EngagementMetric("Return Users", "45%", Color(0xFF2196F3))
            }
        }
    }
}

@Composable
fun SystemStatusCard() {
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
                text = "System Status Overview",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            SystemStatusItem("API Status", "Operational", Color(0xFF4CAF50))
            SystemStatusItem("Database", "Operational", Color(0xFF4CAF50))
            SystemStatusItem("File Storage", "Operational", Color(0xFF4CAF50))
            SystemStatusItem("Email Service", "Degraded", Color(0xFFFF9800))
        }
    }
}

@Composable
fun ErrorTrackingCard() {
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
                text = "Error Tracking (Last 24h)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            ErrorItem("404 Errors", "12", Color(0xFFFF9800))
            ErrorItem("500 Errors", "3", Color(0xFFFF5722))
            ErrorItem("Timeouts", "8", Color(0xFFFF9800))
            ErrorItem("Auth Failures", "15", Color(0xFFFF5722))
        }
    }
}

@Composable
fun PerformanceMetricsCard() {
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
                text = "Performance Metrics",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PerformanceMetric("Avg Response", "245ms", Color(0xFF4CAF50))
                PerformanceMetric("Memory Usage", "76%", Color(0xFFFF9800))
                PerformanceMetric("CPU Usage", "45%", Color(0xFF2196F3))
            }
        }
    }
}

@Composable
fun DatabaseHealthCard() {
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
                text = "Database Health",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            DatabaseMetric("Connections", "23/100", Color(0xFF4CAF50))
            DatabaseMetric("Query Time", "12ms avg", Color(0xFF4CAF50))
            DatabaseMetric("Storage Used", "64%", Color(0xFFFF9800))
            DatabaseMetric("Backup Status", "Success (2h ago)", Color(0xFF4CAF50))
        }
    }
}

// Helper components
@Composable
fun ActivityMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF666666),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DemographicItem(ageGroup: String, percentage: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = ageGroup,
            fontSize = 14.sp,
            color = Color(0xFF333333)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(8.dp)
                    .background(color.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percentage.removeSuffix("%").toFloat() / 100f)
                        .fillMaxHeight()
                        .background(color, RoundedCornerShape(4.dp))
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = percentage,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
fun EngagementMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF666666),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SystemStatusItem(service: String, status: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = service,
            fontSize = 14.sp,
            color = Color(0xFF333333)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = status,
                fontSize = 12.sp,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ErrorItem(errorType: String, count: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = errorType,
            fontSize = 14.sp,
            color = Color(0xFF333333)
        )

        Text(
            text = count,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun PerformanceMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF666666),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DatabaseMetric(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color(0xFF333333)
        )

        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

// Report Types for Chalet Hosts
data class HostReportOption(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val estimatedTime: String,
    val isAvailable: Boolean = true,
    val chaletSpecific: Boolean = false // Can be generated per chalet or combined
)

data class ChaletReportData(
    val chaletId: String,
    val chaletName: String,
    val totalBookings: Int,
    val revenue: Double,
    val occupancyRate: Double,
    val averageRating: Double,
    val reviewCount: Int
)

// Host Reports Screen - For individual chalet owners/hosts
@Composable
fun HostReportsScreen(navController: NavController) {
    var selectedTimeRange by remember { mutableStateOf("Last 30 days") }
    var selectedChalets by remember { mutableStateOf(listOf<String>()) } // For multi-chalet selection
    var isGenerating by remember { mutableStateOf(false) }
    var generatedReports by remember { mutableStateOf(getSampleHostReports()) }

    // Get user's chalets - replace with actual data from your database
    val userChalets = remember { getUserChalets() }

    val hostReportOptions = listOf(
        HostReportOption(
            id = "property_performance",
            title = "Property Performance Report",
            description = "Detailed analysis of your chalet(s) performance, bookings, and guest satisfaction",
            icon = Icons.Default.TrendingUp,
            estimatedTime = "2-3 minutes",
            chaletSpecific = true
        ),
        HostReportOption(
            id = "financial_summary",
            title = "Financial Summary",
            description = "Income breakdown, cleaning fees, taxes, and profit analysis for your properties",
            icon = Icons.Default.AttachMoney,
            estimatedTime = "1-2 minutes"
        ),
        HostReportOption(
            id = "occupancy_analysis",
            title = "Occupancy Analysis",
            description = "Booking patterns, seasonal trends, and availability optimization for your chalets",
            icon = Icons.Default.CalendarMonth,
            estimatedTime = "2 minutes",
            chaletSpecific = true
        ),
        HostReportOption(
            id = "guest_insights",
            title = "Guest Insights",
            description = "Guest demographics, feedback analysis, and satisfaction metrics",
            icon = Icons.Default.People,
            estimatedTime = "3 minutes"
        ),
        HostReportOption(
            id = "maintenance_schedule",
            title = "Maintenance & Operations",
            description = "Property maintenance logs, cleaning schedules, and operational costs",
            icon = Icons.Default.Build,
            estimatedTime = "2 minutes",
            chaletSpecific = true
        ),
        HostReportOption(
            id = "competitive_analysis",
            title = "Market Analysis",
            description = "Compare your properties with similar chalets in the area",
            icon = Icons.Default.Analytics,
            estimatedTime = "4 minutes"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "My Property Reports", showBack = true, navController = navController)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Properties Overview Card
            item {
                HostPropertiesOverviewCard(userChalets)
            }

            // Time Range Selector
            item {
                TimeRangeSelector(
                    selectedRange = selectedTimeRange,
                    onRangeSelected = { selectedTimeRange = it }
                )
            }

            // Chalet Selection (for multi-property hosts)
            if (userChalets.size > 1) {
                item {
                    ChaletSelectionCard(
                        chalets = userChalets,
                        selectedChalets = selectedChalets,
                        onSelectionChange = { selectedChalets = it }
                    )
                }
            }

            // Report Options
            item {
                Text(
                    text = "Available Reports",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            items(hostReportOptions) { option ->
                HostReportOptionCard(
                    option = option,
                    timeRange = selectedTimeRange,
                    selectedChalets = if (selectedChalets.isEmpty()) userChalets.map { it.chaletId } else selectedChalets,
                    isGenerating = isGenerating,
                    onGenerate = { reportOption ->
                        isGenerating = true
                        // Simulate report generation
                    }
                )
            }

            // Generated Reports Section
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Recent Reports",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B4513)
                )
            }

            items(generatedReports) { report ->
                GeneratedReportCard(
                    report = report,
                    onDownload = { reportId ->
                        // Handle download
                    },
                    onDelete = { reportId ->
                        generatedReports = generatedReports.filter { it.id != reportId }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    // Show generating dialog
    if (isGenerating) {
        HostReportGeneratingDialog(
            onComplete = {
                isGenerating = false
                // Add new report to the list
                val newReport = GeneratedReport(
                    id = "host_report_${System.currentTimeMillis()}",
                    title = "Property Performance Report",
                    type = "PDF",
                    generatedDate = System.currentTimeMillis(),
                    size = "2.8 MB"
                )
                generatedReports = listOf(newReport) + generatedReports
            }
        )
    }
}

// Host-specific components
@Composable
fun HostPropertiesOverviewCard(chalets: List<ChaletReportData>) {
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
                text = "My Properties Overview",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B4513)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Summary stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PropertyStatItem(
                    "Total Properties",
                    chalets.size.toString(),
                    Color(0xFF4CAF50)
                )
                PropertyStatItem(
                    "Total Revenue",
                    "RM ${String.format("%.0f", chalets.sumOf { it.revenue })}",
                    Color(0xFF2196F3)
                )
                PropertyStatItem(
                    "Avg Occupancy",
                    "${String.format("%.0f", chalets.map { it.occupancyRate }.average())}%",
                    Color(0xFFFF9800)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Individual property performance
            Text(
                text = "Individual Property Performance:",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(8.dp))

            chalets.forEach { chalet ->
                PropertyPerformanceRow(chalet)
            }
        }
    }
}

@Composable
fun PropertyPerformanceRow(chalet: ChaletReportData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chalet.chaletName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )
            Text(
                text = "${chalet.totalBookings} bookings • ★${String.format("%.1f", chalet.averageRating)}",
                fontSize = 12.sp,
                color = Color(0xFF666666)
            )
        }

        Text(
            text = "RM ${String.format("%.0f", chalet.revenue)}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4CAF50)
        )
    }
}

@Composable
fun ChaletSelectionCard(
    chalets: List<ChaletReportData>,
    selectedChalets: List<String>,
    onSelectionChange: (List<String>) -> Unit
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Properties for Report",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )

                TextButton(
                    onClick = {
                        onSelectionChange(
                            if (selectedChalets.size == chalets.size) emptyList()
                            else chalets.map { it.chaletId }
                        )
                    }
                ) {
                    Text(
                        text = if (selectedChalets.size == chalets.size) "Deselect All" else "Select All",
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chalets) { chalet ->
                    FilterChip(
                        onClick = {
                            onSelectionChange(
                                if (selectedChalets.contains(chalet.chaletId)) {
                                    selectedChalets - chalet.chaletId
                                } else {
                                    selectedChalets + chalet.chaletId
                                }
                            )
                        },
                        label = { Text(chalet.chaletName, fontSize = 12.sp) },
                        selected = selectedChalets.contains(chalet.chaletId),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF4169E1),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun HostReportOptionCard(
    option: HostReportOption,
    timeRange: String,
    selectedChalets: List<String>,
    isGenerating: Boolean,
    onGenerate: (HostReportOption) -> Unit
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    modifier = Modifier.size(48.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF0F8FF)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = Color(0xFF4169E1),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                    Text(
                        text = option.description,
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                    Text(
                        text = "Est. time: ${option.estimatedTime}",
                        fontSize = 10.sp,
                        color = Color(0xFF999999)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Report scope info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Period: $timeRange",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                    Text(
                        text = "Properties: ${selectedChalets.size} selected",
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                }

                Button(
                    onClick = { onGenerate(option) },
                    enabled = option.isAvailable && !isGenerating && selectedChalets.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4169E1)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating...", fontSize = 12.sp)
                    } else {
                        Text("Generate", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun HostReportGeneratingDialog(onComplete: () -> Unit) {
    var progress by remember { mutableStateOf(0f) }
    var currentStep by remember { mutableStateOf("Collecting property data...") }

    val steps = listOf(
        "Collecting property data...",
        "Analyzing booking patterns...",
        "Calculating financial metrics...",
        "Generating performance charts...",
        "Compiling host report..."
    )

    LaunchedEffect(Unit) {
        steps.forEachIndexed { index, step ->
            currentStep = step
            val targetProgress = (index + 1) / steps.size.toFloat()

            // Animate progress
            while (progress < targetProgress) {
                delay(100)
                progress = minOf(progress + 0.05f, targetProgress)
            }

            delay(800) // Wait at each step
        }

        delay(500)
        onComplete()
    }

    AlertDialog(
        onDismissRequest = { },
        title = {
            Text(
                text = "Generating Property Report",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF4169E1)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = currentStep,
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
            }
        },
        confirmButton = { },
        containerColor = Color.White
    )
}

@Composable
fun PropertyStatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF666666),
            textAlign = TextAlign.Center
        )
    }
}

// Sample data functions for host reports
fun getUserChalets(): List<ChaletReportData> {
    // Replace this with actual data from your Firebase
    return listOf(
        ChaletReportData(
            chaletId = "homestay_001",
            chaletName = "Mountain View Chalet",
            totalBookings = 24,
            revenue = 12500.0,
            occupancyRate = 78.5,
            averageRating = 4.6,
            reviewCount = 18
        ),
        ChaletReportData(
            chaletId = "homestay_002",
            chaletName = "Lakeside Retreat",
            totalBookings = 31,
            revenue = 18200.0,
            occupancyRate = 85.2,
            averageRating = 4.8,
            reviewCount = 26
        ),
        ChaletReportData(
            chaletId = "homestay_003",
            chaletName = "Forest Haven",
            totalBookings = 19,
            revenue = 9800.0,
            occupancyRate = 65.3,
            averageRating = 4.3,
            reviewCount = 15
        )
    )
}

fun getSampleHostReports(): List<GeneratedReport> {
    return listOf(
        GeneratedReport(
            id = "host_1",
            title = "Property Performance Report - November 2024",
            type = "PDF",
            generatedDate = System.currentTimeMillis() - 86400000,
            size = "2.8 MB",
            status = ReportStatus.READY
        ),
        GeneratedReport(
            id = "host_2",
            title = "Financial Summary - Q4 2024",
            type = "Excel",
            generatedDate = System.currentTimeMillis() - 172800000,
            size = "1.5 MB",
            status = ReportStatus.READY
        ),
        GeneratedReport(
            id = "host_3",
            title = "Guest Insights Report - October 2024",
            type = "PDF",
            generatedDate = System.currentTimeMillis() - 259200000,
            size = "3.1 MB",
            status = ReportStatus.READY
        )
    )
}