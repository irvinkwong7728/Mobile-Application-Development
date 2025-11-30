package com.example.assignmenttest.MainPage

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.assignmenttest.Repository.FirebaseHomestay
import androidx.compose.ui.text.input.ImeAction
import com.example.assignmenttest.HomestayViewModel
import com.example.assignmenttest.SelectionButton
import com.example.assignmenttest.TopBar
import kotlinx.coroutines.delay
import androidx.compose.runtime.collectAsState
import com.example.assignmenttest.Repository.AuthRepository
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MainPage(
    navController: NavController,
    viewModel: HomestayViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var savedIds by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        viewModel.refreshHomestays()
        scope.launch {
            savedIds = AuthRepository.getSavedHomestayIds()
        }
    }

    LaunchedEffect(key1 = Unit) {
        while (true) {
            delay(30000)
            viewModel.refreshHomestays()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8DC))
    ) {
        TopBar(title = "Stay", showBack = false)

        SearchBar(navController, viewModel)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (uiState.recentlyViewed.isNotEmpty()) {
                HomestaySection(
                    sectionTitle = "Recently viewed",
                    navController = navController,
                    homestays = uiState.recentlyViewed,
                    currentOffers = uiState.currentOffers,
                    savedIds = savedIds
                ) { homestay, save ->
                    scope.launch {
                        AuthRepository.toggleSavedHomestay(homestay.id, save)
                        savedIds = AuthRepository.getSavedHomestayIds()
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Current offers section
            HomestaySection(
                sectionTitle = "Current offers",
                navController = navController,
                homestays = uiState.currentOffers,
                currentOffers = uiState.currentOffers,
                savedIds = savedIds
            ) { homestay, save ->
                scope.launch {
                    AuthRepository.toggleSavedHomestay(homestay.id, save)
                    savedIds = AuthRepository.getSavedHomestayIds()
                }
            }
            Spacer(modifier = Modifier.height(20.dp))

            // Recommend section
            HomestaySection(
                sectionTitle = "Recommend",
                navController = navController,
                homestays = uiState.recommended,
                currentOffers = uiState.currentOffers,
                savedIds = savedIds
            ) { homestay, save ->
                scope.launch {
                    AuthRepository.toggleSavedHomestay(homestay.id, save)
                    savedIds = AuthRepository.getSavedHomestayIds()
                }
            }

            // Loading indicator
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        BottomBar(navController = navController)
    }
}
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun SearchBar(navController: NavController, viewModel: HomestayViewModel) {
    var searchText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(Color(0xFFFFE4B5), RoundedCornerShape(25.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = Color.Gray, modifier = Modifier.size(20.dp))

        Spacer(modifier = Modifier.width(8.dp))

        BasicTextField(
            value = searchText,
            onValueChange = { searchText = it; viewModel.searchHomestays(it) },
            modifier = Modifier.weight(1f),
            textStyle = TextStyle(color = Color.Black, fontSize = 16.sp),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (searchText.isNotEmpty()) {
                        keyboardController?.hide()
                        navController.navigate("search_result/${searchText}")
                    }
                }
            ),
            singleLine = true,
            decorationBox = { innerTextField ->
                if (searchText.isEmpty()) {
                    Text(
                        text = "Search homestay name",
                        color = Color.Gray,
                        fontSize = 16.sp
                    )
                }
                innerTextField()
            }
        )


        IconButton(onClick = { navController.navigate("filter") }) {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = "Filter",
                tint = Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun HomestaySection(
    sectionTitle: String,
    navController: NavController,
    homestays: List<FirebaseHomestay>,
    currentOffers: List<FirebaseHomestay> = emptyList(),
    savedIds: List<String> = emptyList(),
    onToggleSave: (FirebaseHomestay, Boolean) -> Unit
) {
    Text(
        text = sectionTitle,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Black
    )

    Spacer(modifier = Modifier.height(12.dp))

    if (homestays.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(homestays) { homestay ->
                HomestayCard(
                    homestay = homestay,
                    navController = navController,
                    isCurrentOffer = currentOffers.any { it.id == homestay.id },
                    isSaved = savedIds.contains(homestay.id),
                    onToggleSave = onToggleSave
                )
            }
        }
    } else {
        Text(
            text = "No homestays available",
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
fun HomestayCard(
    homestay: FirebaseHomestay,
    navController: NavController,
    isCurrentOffer: Boolean = false,
    isSaved: Boolean,
    onToggleSave: (FirebaseHomestay, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .clickable { navController.navigate("homestay_detail/${homestay.id}") }
    ) {
        Box(
            modifier = Modifier
                .size(120.dp, 80.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            if (homestay.images.isNotEmpty()) {
                AsyncImage(
                    model = homestay.images[0],
                    contentDescription = homestay.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (isCurrentOffer) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(Color(0xFFE91E63), RoundedCornerShape(bottomStart = 8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "OFFER",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Gray),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No Image", color = Color.White, fontSize = 10.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = homestay.name,
                fontSize = 14.sp,
                color = Color.Black,
                modifier = Modifier.weight(2f),
                textAlign = TextAlign.Center
            )

            IconButton(onClick = { onToggleSave(homestay, !isSaved) }) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Save",
                    tint = if (isSaved) Color.Red else Color.Gray
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = String.format("%.1f", homestay.rating),
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}


@Composable
fun BottomBar(navController: NavController) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BottomBarItem(
            icon = Icons.Default.Home,
            text = "MAIN",
            onClick = { navController.navigate("main") }
        )
        BottomBarItem(
            icon = Icons.Default.Favorite,
            text = "SAVED",
            onClick = { navController.navigate("saved")}
        )
        BottomBarItem(
            icon = Icons.Default.CalendarToday,
            text = "BOOKINGS",
            onClick = { navController.navigate("bookings")}
        )
        BottomBarItem(
            icon = Icons.Default.AccountCircle,
            text = "ACCOUNT",
            onClick = { navController.navigate("Profile") }
        )
    }
}

@Composable
fun BottomBarItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    SelectionButton(
        icon = icon,
        text = text,
        onClick = onClick,
        modifier = Modifier.wrapContentSize(),
        containerColor = Color.Transparent,
        contentColor = Color(0xFFFFF8DC),
        iconSize = 24.dp,
        textSize = 10.sp,
        shape = RoundedCornerShape(0.dp)
    )
}

