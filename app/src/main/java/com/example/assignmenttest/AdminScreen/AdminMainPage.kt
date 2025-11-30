package com.example.assignmenttest.AdminScreen
import com.example.assignmenttest.ProfilePage.AdminProfileScreen
import com.example.assignmenttest.ProfilePage.UserAnalyticsScreen
import com.example.assignmenttest.ProfilePage.BusinessInsightsScreen
import com.example.assignmenttest.ProfilePage.*
import com.example.assignmenttest.ProfilePage.UserAnalyticsScreen
import com.example.assignmenttest.ProfilePage.AdminProfileScreen
import com.example.assignmenttest.ProfilePage.AnalyticsManager
import androidx.activity.compose.BackHandler
import androidx.compose.material3.NavigationBar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import com.example.assignmenttest.Data.*
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import com.example.assignmenttest.Repository.*
import coil.request.ImageRequest
import androidx.compose.material3.CircularProgressIndicator
import kotlinx.coroutines.launch
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight

import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.assignmenttest.R
import com.example.assignmenttest.StayWelcomeScreen
import androidx.compose.runtime.DisposableEffect
import com.example.assignmenttest.AdminScreen.*

@Composable
fun AdminTopBar(
    title: String = "Stay",
    showSearch: Boolean = true,
    onSearchValueChange: (String) -> Unit = {},
    searchValue: String = "",
    showFilter: Boolean = false,
    onFilterClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF8E7))
            .padding(10.dp)
    ) {

        Text(
            text = "Stay",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 8.dp),
            color = Color(0xFF000000)
        )


        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFFE2A9), shape = RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Gray)
            Spacer(modifier = Modifier.width(8.dp))
            TextField(
                value = searchValue,
                onValueChange = onSearchValueChange,
                placeholder = { Text("Search property name") },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )

            if (showFilter) {
                Icon(
                    Icons.Default.FilterList,
                    contentDescription = "Filter",
                    tint = Color.Black,
                    modifier = Modifier.clickable { onFilterClick() }
                )
            }
        }
    }
}

@Composable
fun AdminMainPage(navController: NavController) {
    val bottomNavController = rememberNavController()

    var searchValue by remember { mutableStateOf("") }

    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "chaletList"

    val selectedItem = when (currentRoute) {
        "chaletList" -> 0
        "addChalet" -> 1
        "bookings" -> 2
        "account" -> 3
        else -> 0
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .background(Color(0xFFFFE0A0))
            .statusBarsPadding(),
        topBar = {
            if(currentRoute in listOf("chaletList")) {
                AdminTopBar(
                    title = "Admin Dashboard",
                    showSearch = true,
                    onSearchValueChange = { searchValue = it },
                    searchValue = searchValue,
                    showFilter = false,
                    onFilterClick = { }
                )
            }
        },
        bottomBar = {
            if(currentRoute in listOf("chaletList", "addChalet", "bookings", "account", "add_filter")) {
                AdminBottomBar(
                    selectedItem = selectedItem,
                    onItemSelected = { index, route ->
                        bottomNavController.navigate(route) {
                            launchSingleTop = true
                            restoreState = true
                            popUpTo(bottomNavController.graph.startDestinationId) {
                                saveState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        AdminNavGraph(bottomNavController, innerPadding, navController, searchValue)
    }
}


@Composable
fun AdminBottomBar(
    selectedItem: Int,
    onItemSelected: (Int, String) -> Unit
) {
    val items = listOf("chaletList", "addChalet", "bookings", "account")
    val labels = listOf("My Chalet", "Add Chalet", "Bookings", "Account")
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.Add,
        Icons.Default.List,
        Icons.Default.Person
    )

    NavigationBar(
        containerColor = Color(0xFF000000)
    ) {
        items.forEachIndexed { index, route ->
            NavigationBarItem(
                icon = {
                    Icon(
                        icons[index],
                        contentDescription = labels[index],
                        tint = if (selectedItem == index) Color(0xFFFFE0A0) else Color.Gray
                    )
                },
                label = {
                    Text(
                        labels[index],
                        color = if (selectedItem == index) Color(0xFFFFE0A0) else Color.White,
                        fontWeight = if (selectedItem == index) FontWeight.Bold else FontWeight.Normal
                    )
                },
                selected = selectedItem == index,
                onClick = {
                    onItemSelected(index, route)
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    selectedIconColor = Color(0xFFFFE0A0),
                    selectedTextColor = Color(0xFFFFE0A0),
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray
                )
            )
        }
    }
}

@Composable
fun AdminNavGraph(
    navController: NavHostController,
    innerPadding: PaddingValues,
    parentNavController: NavController,
    searchValue: String = ""
) {
    NavHost(
        navController = navController,
        startDestination = "chaletList",
        modifier = Modifier.padding(innerPadding)
    ) {
        composable("chaletList") {
            ChaletListPage(
                navController,
                showTopBar = false,
                searchQuery = searchValue
            )
        }
        composable("addChalet") {
            AddChaletPage(navController)
        }
        composable("bookings") {
            ReviewCommentPage(navController)
        }
        composable("add_filter") {
            FilterOptionsPage(navController)
        }
        composable("account"){
            AdminProfileScreen(navController)
        }
        composable("welcome"){
            StayWelcomeScreen(parentNavController)
        }
        composable(
            route = "chalet_edit/{chaletId}",
            arguments = listOf(navArgument("chaletId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chaletId = backStackEntry.arguments?.getString("chaletId") ?: ""
            ChaletEditPage(navController = navController, chaletId = chaletId)
        }
        composable("chalet_detail/{chaletId}"){ backStackEntry ->
            val chaletId = backStackEntry.arguments?.getString("chaletId")
            ChaletDetailPage(navController, chaletId ?: "")
        }

        composable(
            route = "booking_detail/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            BookingDetailPage(navController = navController, bookingId = bookingId)
        }

        composable(
            route = "review_detail/{reviewId}",
            arguments = listOf(navArgument("reviewId") { type = NavType.StringType })
        ) { backStackEntry ->
            val reviewId = backStackEntry.arguments?.getString("reviewId") ?: ""
            ReviewDetailPage(navController = navController, reviewId = reviewId)
        }
        composable(
            route = "user_profile/{userEmail}",
            arguments = listOf(
                navArgument("userEmail") {
                    type = NavType.StringType
                    nullable = false
                }
            )
        ) { backStackEntry ->
            val userEmail = backStackEntry.arguments?.getString("userEmail") ?: ""
            UserProfilePage(navController = navController, userEmail = userEmail)
        }

        // Analytics routes - FIXED NAMING
        composable("user_analytics") {
            UserAnalyticsScreen(navController)
        }
        composable("userAnalytics") {
            UserAnalyticsScreen(navController)
        }
        composable("admin_user_analytics") {
            UserAnalyticsScreen(navController)
        }

        // Reports routes - FIXED
        composable("bookingReports") {
            AdminBookingReportsScreen(navController)
        }
        composable("revenueReports") {
            AdminRevenueReportsScreen(navController)
        }
        composable("host_reports") {
            HostReportsScreen(navController) // This function exists in document 4
        }

        // User Reports Screen
        composable("user_reports") {
            UserReportsScreen(navController) // This also exists in document 4
        }
        composable("admin_revenue_reports") {
            AdminRevenueReportsScreen(navController)
        }

        // Business insights routes - FIXED
        composable("businessInsights") {
            BusinessInsightsScreen(navController) // Now exists
        }
        composable("business_insights") {
            BusinessInsightsScreen(navController)
        }
        composable("admin_business_insights") {
            AdminBusinessInsightsScreen(navController)
        }

        composable("user_reports") {
            UserReportsScreen(navController)
        }

        composable("admin_reports") {
            AdminReportsScreen(navController)
        }

        composable("host_reports") {
            HostReportsScreen(navController)
        }

        composable("business_insights") {
            BusinessInsightsScreen(navController)
        }

        composable("admin_user_analytics") {
            AdminUserAnalyticsScreen(navController)
        }

        composable("admin_system_reports") {
            AdminSystemReportsScreen(navController)
        }

        composable("enhancedProfile") {
            AdminProfileScreen(navController) // Now exists
        }

        composable("admin_faq") {
            AdminFAQScreen(navController)
        }

    }
}

