package com.example.assignmenttest

import com.example.assignmenttest.MainPage.FilterResultScreen
import com.example.assignmenttest.MainPage.FilterScreen
import com.example.assignmenttest.MainPage.MainPage
import com.example.assignmenttest.MainPage.SearchResultPage
import com.example.assignmenttest.Payment_Booking_Review.BookingDetailPage
import com.example.assignmenttest.Payment_Booking_Review.BookingsPage
import com.example.assignmenttest.Payment_Booking_Review.DateChangeConfirmationPage
import com.example.assignmenttest.Payment_Booking_Review.PaymentPage
import com.example.assignmenttest.Payment_Booking_Review.PaymentSuccessScreen
import com.example.assignmenttest.Payment_Booking_Review.ReviewPage
import com.example.assignmenttest.ProfilePage.PaymentMethodsPage
import com.example.assignmenttest.ProfilePage.ProfileScreen
import com.example.assignmenttest.ProfilePage.SettingsPage
import android.os.Build
import com.example.assignmenttest.HomestayScreen.DateSelectionPage
import com.example.assignmenttest.HomestayScreen.HomestayDetailPage
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay
import androidx.compose.material.icons.filled.ArrowBack
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.assignmenttest.AdminScreen.AdminMainPage
import com.example.assignmenttest.ui.theme.LoginPage
import com.example.assignmenttest.ui.theme.LoginRole
import com.example.assignmenttest.ui.theme.SignUpPage
import com.example.assignmenttest.HomestayScreen.AdminHomestayScreen
import com.example.assignmenttest.ProfilePage.AboutAppScreen
import com.example.assignmenttest.ProfilePage.FAQScreen
import com.example.assignmenttest.Repository.*
import com.example.assignmenttest.ui.theme.ForgotPasswordPage
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent {
            Navigation()
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun Navigation() {
    val navController = rememberNavController()
    val sharedViewModel: HomestayViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = "welcome"
    ) {
        composable("welcome") { StayWelcomeScreen(navController) }

        composable("search_result/{query}") { backStackEntry ->
            val query = backStackEntry.arguments?.getString("query") ?: ""
            SearchResultPage(
                navController = navController,
                viewModel = sharedViewModel,
                initialQuery = query
            )
        }

        composable("main") {
            MainPage(navController, sharedViewModel)
        }

        composable("homestay_detail/{homestayId}") { backStackEntry ->
            val homestayId = backStackEntry.arguments?.getString("homestayId") ?: ""
            HomestayDetailPage(
                navController = navController,
                homestayId = homestayId,
                viewModel = sharedViewModel
            )
        }

        composable("forgot_password/{role}"){ backStackEntry ->
            val role = backStackEntry.arguments?.getString("role") ?: "user"
            ForgotPasswordPage(
                navController = navController,
                role = role
            )
        }



        composable("filter") {
            FilterScreen(navController, sharedViewModel)
        }

        composable("filtered_results") {
            FilterResultScreen(navController = navController, viewModel = sharedViewModel)
        }

        composable("user_login") {
            LoginPage(
                title = "User Login",
                role = LoginRole.USER,
                navController = navController,
                onLoginClick = { email, password ->
                    AuthRepository.loginUser(email, password) { success, errorMsg ->
                        if (success) {
                            navController.navigate("main") {
                                popUpTo("user_login") { inclusive = true }
                            }
                        } else {
                            println("Login failed: $errorMsg")
                        }
                    }
                },
                onSignUpClick = {
                    navController.navigate("user_signup")
                }
            )
        }

        composable("user_signup") {
            SignUpPage(navController = navController, role = LoginRole.USER)
        }

        composable("admin_login") {
            LoginPage(
                title = "Admin Login",
                role = LoginRole.ADMIN,
                navController = navController,
                onLoginClick = { email, password ->
                },
                onSignUpClick = {
                    navController.navigate("admin_signup")
                }
            )
        }

        composable("admin_signup") {
            SignUpPage(navController = navController, role = LoginRole.ADMIN)
        }

        composable("admin_main") { AdminMainPage(navController) }

        composable(
            "date_selection/{homestayId}/{initialTab}",
            arguments = listOf(
                navArgument("homestayId") { defaultValue = "" },
                navArgument("initialTab") { defaultValue = "Date" }
            )
        ) { backStackEntry ->
            val homestayId = backStackEntry.arguments?.getString("homestayId") ?: ""
            val initialTab = backStackEntry.arguments?.getString("initialTab") ?: "Date"
            DateSelectionPage(
                navController,
                homestayId,
                if (initialTab == "Guests") "Guests & Rooms" else "Date"
            )
        }

        composable("Profile") { ProfileScreen(navController) }
        composable("payments/{homestayId}") { backStackEntry ->
            val homestayId = backStackEntry.arguments?.getString("homestayId") ?: ""
            PaymentPage(
                navController = navController,
                homestayId = homestayId,
                viewModel = sharedViewModel
            )
        }

        composable("faq") {
            FAQScreen(navController)
        }
        composable("about_app") {
            AboutAppScreen(navController)
        }

        composable("admin_homestay/{adminEmail}") { backStackEntry ->
            val adminEmail = backStackEntry.arguments?.getString("adminEmail") ?: ""
            AdminHomestayScreen(
                navController = navController,
                adminEmail = adminEmail,
                viewModel = sharedViewModel
            )
        }

        composable("payment_success/{bookingReference}") { backStackEntry ->
            val bookingReference = backStackEntry.arguments?.getString("bookingReference") ?: ""
            PaymentSuccessScreen(
                navController = navController,
                bookingReference = bookingReference
            )
        }
        composable("payment_methods") {
            PaymentMethodsPage(navController = navController)
        }

        composable("settings") { SettingsPage(navController) }

        composable("bookings") {
            BookingsPage(navController)
        }
        composable("booking_detail/{bookingReference}") { backStackEntry ->
            val bookingReference = backStackEntry.arguments?.getString("bookingReference") ?: ""
            BookingDetailPage(navController = navController, bookingReference = bookingReference)
        }

        composable("review/{bookingReference}") { backStackEntry ->
            val bookingReference = backStackEntry.arguments?.getString("bookingReference") ?: ""
            ReviewPage(navController, bookingReference)
        }

        composable(
            "date_change_confirmation/{homestayId}/{checkIn}/{checkOut}/{newTotal}/{bookingReference}",
            arguments = listOf(
                navArgument("homestayId") { type = NavType.StringType },
                navArgument("checkIn") { type = NavType.StringType },
                navArgument("checkOut") { type = NavType.StringType },
                navArgument("newTotal") { type = NavType.IntType },
                navArgument("bookingReference") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val homestayId = backStackEntry.arguments?.getString("homestayId") ?: ""
            val checkIn = backStackEntry.arguments?.getString("checkIn") ?: ""
            val checkOut = backStackEntry.arguments?.getString("checkOut") ?: ""
            val newTotal = backStackEntry.arguments?.getInt("newTotal") ?: 0
            val bookingReference = backStackEntry.arguments?.getString("bookingReference") ?: ""

            DateChangeConfirmationPage(
                navController = navController,
                homestayId = homestayId,
                newCheckIn = checkIn,
                newCheckOut = checkOut,
                newTotalPrice = newTotal,
                bookingReference = bookingReference
            )
        }

        composable(
            "date_selection/{homestayId}/{initialTab}/{bookingReference}",
            arguments = listOf(
                navArgument("homestayId") { type = NavType.StringType },
                navArgument("initialTab") { type = NavType.StringType },
                navArgument("bookingReference") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val homestayId = backStackEntry.arguments?.getString("homestayId") ?: ""
            val initialTab = backStackEntry.arguments?.getString("initialTab") ?: "Date"
            val bookingReference = backStackEntry.arguments?.getString("bookingReference") ?: ""

            DateSelectionPage(
                navController = navController,
                homestayId = homestayId,
                initialTab = if (initialTab == "Guests") "Guests & Rooms" else "Date",
                bookingReference = bookingReference
            )
        }

        composable(
            "additional_payment/{homestayId}/{bookingReference}/{amount}/{checkIn}/{checkOut}/{newTotal}",

            arguments = listOf(
                navArgument("homestayId") { type = NavType.StringType },
                navArgument("bookingReference") { type = NavType.StringType },
                navArgument("amount") { type = NavType.IntType },
                navArgument("checkIn") { type = NavType.StringType },
                navArgument("checkOut") { type = NavType.StringType },
                navArgument("newTotal") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val homestayId = backStackEntry.arguments?.getString("homestayId") ?: ""
            val bookingReference = backStackEntry.arguments?.getString("bookingReference") ?: ""
            val amount = backStackEntry.arguments?.getInt("amount") ?: 0
            val checkIn = backStackEntry.arguments?.getString("checkIn") ?: ""
            val checkOut = backStackEntry.arguments?.getString("checkOut") ?: ""
            val newTotal = backStackEntry.arguments?.getInt("newTotal") ?: 0

            PaymentPage(
                navController = navController,
                homestayId = homestayId,
                viewModel = sharedViewModel,
                isAdditionalPayment = true,
                bookingReference = bookingReference,
                additionalAmount = amount,
                newCheckIn = checkIn,
                newCheckOut = checkOut,
                newTotalAmount = newTotal
            )
        }

        composable("saved") { SavedPage(navController) }
    }
}



@Composable
fun StayWelcomeScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopBar(title = "Stay", showBack = false)

        Spacer(modifier = Modifier.height(40.dp))

        TypewriterText(
            text = "Welcome to Stay.. Please select whether you are chalet or user...",
            modifier = Modifier.padding(horizontal = 20.dp),
            style = TextStyle(
                fontSize = 18.sp,
                color = Color.Black,
                textAlign = TextAlign.Center
            ),
            delayPerChar = 50 // Adjust typing speed
        )

        Spacer(modifier = Modifier.height(60.dp))

        // User button
        SelectionButton(
            text = "User",
            icon = Icons.Default.Person,
            onClick = { navController.navigate("user_login") },
            modifier = Modifier.size(140.dp, 120.dp)
        )

        Spacer(modifier = Modifier.height(30.dp))

        // Admin button
        SelectionButton(
            text = "Chalet",
            icon = Icons.Default.Home,
            onClick = {
                navController.navigate("admin_login")
            },
            modifier = Modifier.size(140.dp, 120.dp)
        )
    }
}


@Composable
fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    delayPerChar: Int = 100,
    onComplete: () -> Unit = {}
) {
    var currentText by remember { mutableStateOf("") }
    var currentIndex by remember { mutableStateOf(0) }

    LaunchedEffect(text) {
        currentText = ""
        currentIndex = 0
        while (currentIndex < text.length) {
            currentText += text[currentIndex]
            currentIndex++
            delay(delayPerChar.toLong())
        }
        onComplete()
    }

    BasicText(
        text = currentText,
        modifier = modifier,
        style = style
    )
}

@Composable
fun SelectionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFFFFB347),
    contentColor: Color = Color.Black,
    iconSize: androidx.compose.ui.unit.Dp = 48.dp,
    textSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp)
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor
        ),
        shape = shape
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                modifier = Modifier.size(iconSize),
                tint = contentColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                fontSize = textSize,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
        }
    }
}
@Composable
fun TopBar(
    title: String,
    navController: NavController? = null,
    showBack: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFB347))
            .padding(20.dp)
    ) {

        if (showBack && navController != null) {
            IconButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }
        }


        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Preview(showBackground = true)
@Composable
fun PreviewStayWelcomeScreen() {
    Navigation()
}