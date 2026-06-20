package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.*
import com.example.service.FirebaseService
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainContainer(viewModel)
            }
        }
    }
}

// Global Custom Brush Configurations for glowing grids
@Composable
fun getCyberGradient(): Brush {
    return Brush.horizontalGradient(
        colors = listOf(Color(0xFF00E5FF), Color(0xFFFF007F))
    )
}

@Composable
fun getCyanGreenGradient(): Brush {
    return Brush.horizontalGradient(
        colors = listOf(Color(0xFF00E5FF), Color(0xFF39FF14))
    )
}

@Composable
fun MainContainer(viewModel: MainViewModel) {
    val context = LocalContext.current
    val isSplashFinished by viewModel.isSplashFinished.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    var currentScreen by remember { mutableStateOf("home") }
    var selectedPostForComments by remember { mutableStateOf<Post?>(null) }
    var selectedStoryForView by remember { mutableStateOf<Story?>(null) }
    var activeChatRoomUser by remember { mutableStateOf<User?>(null) }
    var editProfileOpen by remember { mutableStateOf(false) }

    // Handle system wide status alerts
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        if (!isSplashFinished) {
            SplashScreen()
        } else if (currentUser == null) {
            // Authentication state machine
            var authSubScreen by remember { mutableStateOf("login") }
            AnimatedContent(targetState = authSubScreen, label = "AuthNavigation") { screen ->
                when (screen) {
                    "login" -> LoginScreen(
                        onLoginSuccess = { currentScreen = "home" },
                        onNavigateRegister = { authSubScreen = "register" },
                        onNavigateForgot = { authSubScreen = "forgot" },
                        viewModel = viewModel
                    )
                    "register" -> RegisterScreen(
                        onRegisterSuccess = { currentScreen = "home" },
                        onNavigateLogin = { authSubScreen = "login" },
                        viewModel = viewModel
                    )
                    "forgot" -> ForgotPasswordScreen(
                        onNavigateLogin = { authSubScreen = "login" },
                        viewModel = viewModel
                    )
                }
            }
        } else {
            // Application Framework with bottom status actions navigation
            Scaffold(
                bottomBar = {
                    if (selectedStoryForView == null && activeChatRoomUser == null) {
                        CyberBottomNavigation(
                            selectedTab = currentScreen,
                            onTabSelected = { tab ->
                                if (tab == "reels" || tab == "home") {
                                    viewModel.reloadFeed()
                                }
                                currentScreen = tab
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(Color.Black)
                ) {
                    AnimatedContent(
                        targetState = currentScreen,
                        label = "MainAppNavigation"
                    ) { target ->
                        when (target) {
                            "home" -> HomeScreen(
                                viewModel = viewModel,
                                onOpenComments = { selectedPostForComments = it },
                                onOpenStory = { selectedStoryForView = it },
                                onNavigateUpload = { currentScreen = "upload" },
                                onNavigateChatList = { currentScreen = "chat_list" }
                            )
                            "search" -> SearchScreen(viewModel = viewModel)
                            "upload" -> UploadSystemScreen(
                                viewModel = viewModel,
                                onPublishFinished = { currentScreen = "home" }
                            )
                            "reels" -> ReelsScreen(
                                viewModel = viewModel,
                                onOpenComments = { selectedPostForComments = it }
                            )
                            "profile" -> ProfileScreen(
                                viewModel = viewModel,
                                onOpenEdit = { editProfileOpen = true },
                                onNavigateSettings = { currentScreen = "settings" },
                                onOpenComments = { selectedPostForComments = it }
                            )
                            "chat_list" -> ChatListScreen(
                                viewModel = viewModel,
                                onOpenChat = { activeChatRoomUser = it }
                            )
                            "notifications" -> NotificationsScreen(viewModel = viewModel)
                            "settings" -> SettingsScreen(
                                viewModel = viewModel,
                                onLogoutFinished = { currentScreen = "home" },
                                onOpenAdmin = { currentScreen = "admin" }
                            )
                            "admin" -> AdminPanelScreen(
                                viewModel = viewModel,
                                onNavigateBack = { currentScreen = "settings" }
                            )
                        }
                    }

                    // Bottom Sheet Overlays
                    if (selectedPostForComments != null) {
                        CommentsOverlaySheet(
                            post = selectedPostForComments!!,
                            viewModel = viewModel,
                            onClose = { selectedPostForComments = null }
                        )
                    }

                    if (selectedStoryForView != null) {
                        StoryViewerOverlay(
                            story = selectedStoryForView!!,
                            onClose = { selectedStoryForView = null }
                        )
                    }

                    if (activeChatRoomUser != null) {
                        ChatRoomOverlay(
                            otherUser = activeChatRoomUser!!,
                            viewModel = viewModel,
                            onClose = { activeChatRoomUser = null }
                        )
                    }

                    if (editProfileOpen) {
                        EditProfileOverlay(
                            viewModel = viewModel,
                            onClose = { editProfileOpen = false }
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// 1. SPLASH SCREEN (NEON CYBERPUNK BOOTSTRAP)
// ==========================================
@Composable
fun SplashScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "SplashGlitch")
    val glitchOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlitchOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                // Neon back shadow
                Text(
                    text = "AmitGRAM",
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFFF007F), // Glowing pink
                    modifier = Modifier.offset(x = glitchOffset.dp, y = (glitchOffset / 2).dp)
                )
                // Main text
                Text(
                    text = "AmitGRAM",
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF00E5FF) // Electric cyan
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "SYSTEM BOOTSTRAP ACTIVE...",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF39FF14), // Matrix Green
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(
                color = Color(0xFF00E5FF),
                strokeWidth = 2.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

// ==========================================
// NAVIGATION (BOTTOM METRICS CONTROL CELL)
// ==========================================
@Composable
fun CyberBottomNavigation(selectedTab: String, onTabSelected: (String) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, brush = getCyberGradient(), shape = androidx.compose.ui.graphics.RectangleShape),
        color = Color(0xFF050505),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple("home", Icons.Filled.Home, "Home"),
                Triple("search", Icons.Filled.Search, "Grid"),
                Triple("upload", Icons.Filled.AddBox, "Publish"),
                Triple("reels", Icons.Filled.VideoLibrary, "Reels"),
                Triple("profile", Icons.Filled.Person, "Identity")
            )
            tabs.forEach { (tabId, icon, label) ->
                val active = selectedTab == tabId
                val color = if (active) Color(0xFF00E5FF) else Color(0xFF8A99AD)
                
                Column(
                    modifier = Modifier
                        .clickable { onTabSelected(tabId) }
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 9.sp,
                        color = color,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// ==========================================
// 2. AUTHENTICATION MODULE (LOGIN SCREEN)
// ==========================================
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateRegister: () -> Unit,
    onNavigateForgot: () -> Unit,
    viewModel: MainViewModel
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, getCyberGradient(), RoundedCornerShape(16.dp))
                .background(Color(0xFF070708))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AMITGRAM CONFIG",
                fontSize = 20.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = Color(0xFF00E5FF)
            )
            Text(
                text = "SECURE IDENTITY GRID TERMINAL",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFFF007F)
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Username input
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("GRID EMAIL ADDRESS", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF222225),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = Color(0xFF00E5FF),
                    unfocusedLabelColor = Color(0xFF8A99AD)
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Password Input
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("SECURITY CLASSIFIED PIN", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF222225),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = Color(0xFF00E5FF),
                    unfocusedLabelColor = Color(0xFF8A99AD)
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Remember Me checkbox & forgot password
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color(0xFF00E5FF),
                            uncheckedColor = Color(0xFF222225)
                        )
                    )
                    Text(
                        text = "REM_IDENTITY",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF8A99AD)
                    )
                }
                Text(
                    text = "RECOVER_PIN_LINK",
                    color = Color(0xFFFF007F),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clickable { onNavigateForgot() }
                        .padding(4.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))

            // Login Button
            Button(
                onClick = {
                    if (email.isEmpty()) return@Button
                    loading = true
                    viewModel.login(email) {
                        loading = false
                        onLoginSuccess()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, Color(0xFF39FF14), RoundedCornerShape(24.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                if (loading) {
                    CircularProgressIndicator(color = Color(0xFF00E5FF), modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = "ACCESS MAINTERMINAL",
                        color = Color(0xFF39FF14),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "ADD_NEW_USER",
                color = Color(0xFF00E5FF),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onNavigateRegister() }
                    .padding(8.dp)
            )
        }
    }
}

// REGISTER MODULE TERMINAL
@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onNavigateLogin: () -> Unit,
    viewModel: MainViewModel
) {
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var fullname by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, getCyberGradient(), RoundedCornerShape(16.dp))
                .background(Color(0xFF070708))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ENROLL IN THE GRID",
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFF007F)
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("EMAIL MATRIX DATA", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF222225),
                    focusedTextColor = Color.White
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("CYBER_USERNAME (Handle)", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF222225),
                    focusedTextColor = Color.White
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = fullname,
                onValueChange = { fullname = it },
                label = { Text("INDIVIDUAL FULLNAME ID", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF222225),
                    focusedTextColor = Color.White
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("AMPLIFIED PROFILE BIOGRAPHY", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF222225),
                    focusedTextColor = Color.White
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    if (email.isEmpty() || username.isEmpty() || fullname.isEmpty()) return@Button
                    loading = true
                    viewModel.register(email, username, fullname, bio) {
                        loading = false
                        onRegisterSuccess()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(24.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                if (loading) {
                    CircularProgressIndicator(color = Color(0xFF00E5FF), modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = "CONSTRUCT IDENTITY IN THE MATRIX",
                        color = Color(0xFF00E5FF),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "HAVE_ACCOUNT_LOG_IN",
                color = Color(0xFFFF007F),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clickable { onNavigateLogin() }
                    .padding(8.dp)
            )
        }
    }
}

// FORGOT PASSWORD TEMPLATE LINK
@Composable
fun ForgotPasswordScreen(onNavigateLogin: () -> Unit, viewModel: MainViewModel) {
    var email by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, getCyberGradient(), RoundedCornerShape(16.dp))
                .background(Color(0xFF070708))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "RESTORE INTERFACE CLASSIFIED PIN CODE",
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFF007F)
            )
            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("INPUT DECODED EMAIL", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF222225),
                    focusedTextColor = Color.White
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    if (email.isEmpty()) return@Button
                    viewModel.forgotPassword(email) {
                        onNavigateLogin()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(24.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text(
                    text = "DISPATCH RECOVERY COMMAND",
                    color = Color(0xFF00E5FF),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "BACK_TO_GRID_LOGIN",
                color = Color(0xFF8A99AD),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clickable { onNavigateLogin() }
                    .padding(8.dp)
            )
        }
    }
}

// ==========================================
// 3. HOME SCREEN FEED (INSTAGRAM REIMAGINED)
// ==========================================
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenComments: (Post) -> Unit,
    onOpenStory: (Story) -> Unit,
    onNavigateUpload: () -> Unit,
    onNavigateChatList: () -> Unit
) {
    val posts by viewModel.feedPosts.collectAsState()
    val stories by viewModel.activeStories.collectAsState()
    val selfUser by viewModel.currentUser.collectAsState()

    reloadPostFeedOnLaunch(viewModel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // High Tech Header Panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, brush = getCyberGradient(), shape = androidx.compose.ui.graphics.RectangleShape)
                .background(Color(0xFF030303))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "AmitGRAM",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF00E5FF)
                )
                Text(
                    text = " v1.4",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFFF007F)
                )
            }
            Row {
                IconButton(onClick = onNavigateUpload) {
                    Icon(imageVector = Icons.Filled.AddBox, contentDescription = "Add Post", tint = Color.White)
                }
                IconButton(onClick = onNavigateChatList) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "Direct Messages", tint = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stories Panel
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Own story add trigger
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .clickable { onNavigateUpload() }
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AsyncImage(
                                model = selfUser?.profilePhoto ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=200&q=80",
                                contentDescription = "Self",
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, Color(0xFF8A99AD), CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Icon(
                                imageVector = Icons.Filled.AddCircle,
                                contentDescription = "Add",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(Color.Black, CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "YOU_CELL",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF8A99AD)
                        )
                    }

                    // Feed active stories
                    stories.forEach { story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .clickable { onOpenStory(story) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(1.8.dp, getCyberGradient(), CircleShape)
                                    .padding(3.dp)
                            ) {
                                AsyncImage(
                                    model = story.userProfilePhoto,
                                    contentDescription = "User",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = story.username,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White,
                                modifier = Modifier.width(62.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFF161618), thickness = 1.dp)
            }

            // Post Items Feed
            items(posts) { post ->
                PostCardItem(post = post, viewModel = viewModel, onOpenComments = onOpenComments)
            }
        }
    }
}

@Composable
fun Dp.toCyberGlow(): Dp = this // Helper extension

fun Dp.d_p_for_cyber_glow(): Dp = 1.8.dp

@Composable
fun reloadPostFeedOnLaunch(viewModel: MainViewModel) {
    LaunchedEffect(Unit) {
        viewModel.reloadFeed()
    }
}

// FULL FEED ITEM POST WITH DOUBLE TAP GLITTER SYSTEM
@Composable
fun PostCardItem(
    post: Post,
    viewModel: MainViewModel,
    onOpenComments: (Post) -> Unit
) {
    val context = LocalContext.current
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var doubleTapLikedAnimate by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 0.5.dp, color = Color(0xFF161618)),
        color = Color(0xFF030303)
    ) {
        Column {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = post.userProfilePhoto,
                        contentDescription = "Profile Photo",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color(0xFF00E5FF), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = post.username,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "SEC_MATRIX_GRID",
                            color = Color(0xFFFF007F),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Delete system whitelist for admins
                val self = viewModel.currentUser.collectAsState().value
                if (FirebaseService.adminEmails.contains(self?.email ?: "")) {
                    IconButton(onClick = {
                        viewModel.adminPurgePost(post.id)
                        Toast.makeText(context, "Grid post deleted by administrative decree", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(imageVector = Icons.Filled.Delete, contentDescription = "Purge Post", tint = Color(0xFFFF007F))
                    }
                }
            }

            // Multimedia Image / Video Panel (With Double Tap Listeners)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (!post.isLikedByMe) {
                                    viewModel.togglePostLike(post.id)
                                }
                                doubleTapLikedAnimate = true
                            },
                            onTap = {
                                // Double tap speed check
                                val now = System.currentTimeMillis()
                                if (now - lastTapTime < 300) {
                                    if (!post.isLikedByMe) {
                                        viewModel.togglePostLike(post.id)
                                    }
                                    doubleTapLikedAnimate = true
                                }
                                lastTapTime = now
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = post.mediaUrl,
                    contentDescription = "Media Content",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Double tap Heart Animation
                if (doubleTapLikedAnimate) {
                    LaunchedEffect(Unit) {
                        delay(600)
                        doubleTapLikedAnimate = false
                    }
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Liked",
                        tint = Color(0xFFFF007F),
                        modifier = Modifier
                            .size(110.dp)
                            .animateContentSize()
                    )
                }
            }

            // Interactive bottom row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = { viewModel.togglePostLike(post.id) }) {
                        Icon(
                            imageVector = if (post.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (post.isLikedByMe) Color(0xFFFF007F) else Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = { onOpenComments(post) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Comment,
                            contentDescription = "Comment",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = {
                        Toast.makeText(context, "Encrypted CyberLink Copied to Clipboard ⚡", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(onClick = { viewModel.togglePostSave(post.id) }) {
                    Icon(
                        imageVector = if (post.isSavedByMe) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (post.isSavedByMe) Color(0xFF00E5FF) else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Stats
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                Text(
                    text = "${post.likesCount} NODE_APPROVALS",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF39FF14)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row {
                    Text(
                        text = "${post.username}: ",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00E5FF)
                    )
                    Text(
                        text = post.caption,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "DECRYPT_COMMENTS (${post.commentsCount})...",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8A99AD),
                    modifier = Modifier
                        .clickable { onOpenComments(post) }
                        .padding(vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

// ==========================================
// 4. COMMENTS BOTTOM OVERLAYDRAWER SYSTEM
// ==========================================
@Composable
fun CommentsOverlaySheet(
    post: Post,
    viewModel: MainViewModel,
    onClose: () -> Unit
) {
    val comments by viewModel.postComments.collectAsState()
    var inputComment by remember { mutableStateOf("") }

    LaunchedEffect(post.id) {
        viewModel.loadPostComments(post.id)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6000000))
            .clickable { onClose() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.65f)
                .border(2.dp, getCyberGradient(), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(enabled = false) {},
            colors = CardDefaults.cardColors(containerColor = Color(0xFF09090D)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header Panel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DECRYPT COMMENTS GRID",
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Comments feed
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (comments.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "NO CODES DISPATCHED FOR POST YET.",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF8A99AD)
                                )
                            }
                        }
                    } else {
                        items(comments) { comment ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                AsyncImage(
                                    model = comment.userProfilePhoto,
                                    contentDescription = "Comment Photo",
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color(0xFFFF007F), CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Row {
                                        Text(
                                            text = comment.username,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = Color(0xFF00E5FF)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "CELL_OUTLINE",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 8.sp,
                                            color = Color(0xFFFF007F)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = comment.text,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Input console
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputComment,
                        onValueChange = { inputComment = it },
                        hint_for_out = "Write transmission...",
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color(0xFF222225),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            viewModel.addPostComment(post.id, inputComment)
                            inputComment = ""
                        },
                        modifier = Modifier
                            .background(Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint_for_out: String,
    colors: TextFieldColors,
    textStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(hint_for_out, fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
        colors = colors,
        textStyle = textStyle,
        modifier = modifier,
        singleLine = singleLine
    )
}

// ==========================================
// 5. PROFILE SCREEN MATRIX GRID DETAILS
// ==========================================
@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onOpenEdit: () -> Unit,
    onNavigateSettings: () -> Unit,
    onOpenComments: (Post) -> Unit
) {
    val selfUser by viewModel.currentUser.collectAsState()
    val posts by viewModel.feedPosts.collectAsState()
    var selectedProfileTab by remember { mutableStateOf("grid") }

    val selfPosts = posts.filter { it.userId == (selfUser?.uid ?: "") }
    val savedPosts = posts.filter { it.isSavedByMe }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Upper cyber settings bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selfUser?.username ?: "ANONYMOUS_CELL"}.SYS",
                color = Color(0xFF00E5FF),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            IconButton(onClick = onNavigateSettings) {
                Icon(imageVector = Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
            }
        }

        // Profile Identity block
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .border(2.dp, getCyberGradient(), CircleShape)
                    .padding(3.dp)
            ) {
                AsyncImage(
                    model = selfUser?.profilePhoto,
                    contentDescription = "Profile Photo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.width(20.dp))

            // Counts Row
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                ProfileMetricCell(selfPosts.size.toString(), "POSTS")
                ProfileMetricCell(selfUser?.followersCount?.toString() ?: "0", "FOLLOWERS")
                ProfileMetricCell(selfUser?.followingCount?.toString() ?: "0", "FOLLOWING")
            }
        }

        // Bio details
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = selfUser?.fullname ?: "Identity Anonymous",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = selfUser?.bio ?: "No matrix telemetry configured.",
                color = Color(0xFF8A99AD),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Action edits button
            Button(
                onClick = onOpenEdit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .border(1.dp, Color(0xFFFF007F), RoundedCornerShape(17.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text(
                    text = "EDIT IDENTITY TELEMETRY",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = Color(0xFFFF007F)
                )
            }
        }

        // Grid/tabs layout chooser
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF161618))
                .height(44.dp)
        ) {
            ProfileTabButton(
                active = selectedProfileTab == "grid",
                icon = Icons.Filled.GridOn,
                label = "GRID",
                onClick = { selectedProfileTab = "grid" },
                modifier = Modifier.weight(1f)
            )
            ProfileTabButton(
                active = selectedProfileTab == "reels",
                icon = Icons.Filled.VideoLibrary,
                label = "REELS",
                onClick = { selectedProfileTab = "reels" },
                modifier = Modifier.weight(1f)
            )
            ProfileTabButton(
                active = selectedProfileTab == "saved",
                icon = Icons.Filled.Bookmark,
                label = "SAVED",
                onClick = { selectedProfileTab = "saved" },
                modifier = Modifier.weight(1f)
            )
        }

        // Content
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedProfileTab) {
                "grid" -> ProfileGridList(posts = selfPosts)
                "reels" -> ProfileReelsList(viewModel = viewModel)
                "saved" -> ProfileGridList(posts = savedPosts)
            }
        }
    }
}

@Composable
fun ProfileMetricCell(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF00E5FF)
        )
        Text(
            text = label,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF8A99AD)
        )
    }
}

@Composable
fun ProfileTabButton(
    active: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (active) Color(0xFF00E5FF) else Color(0xFF8A99AD)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable { onClick() }
            .border(
                width = if (active) 1.dp else 0.dp,
                color = if (active) Color(0xFF00E5FF) else Color.Transparent
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = color)
        }
    }
}

@Composable
fun ProfileGridList(posts: List<Post>) {
    if (posts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "NO MULTIMEDIA TRANSFERRED YET.",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Color(0xFF8A99AD)
            )
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(posts) { post ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .background(Color(0xFF161618))
                ) {
                    AsyncImage(
                        model = post.mediaUrl,
                        contentDescription = "Post Grid",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileReelsList(viewModel: MainViewModel) {
    val reels by viewModel.activeReels.collectAsState()
    val self = viewModel.currentUser.value
    val selfReels = reels.filter { it.userId == (self?.uid ?: "") }

    if (selfReels.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "NO REEL LOOPS TRANSFERRING.",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Color(0xFF8A99AD)
            )
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(selfReels) { reel ->
                Box(
                    modifier = Modifier
                        .aspectRatio(0.6f)
                        .background(Color(0xFF161618))
                ) {
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=400&q=80",
                        contentDescription = "Reel",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White)
                    }
                }
            }
        }
    }
}

// ==========================================
// 6. EDITING USER PROFILE TELEMETRY SYSTEM
// ==========================================
@Composable
fun EditProfileOverlay(viewModel: MainViewModel, onClose: () -> Unit) {
    val self by viewModel.currentUser.collectAsState()
    var editName by remember { mutableStateOf(self?.fullname ?: "") }
    var editBio by remember { mutableStateOf(self?.bio ?: "") }
    var editPhotoUrl by remember { mutableStateOf(self?.profilePhoto ?: "") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2000000))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .border(2.dp, getCyberGradient(), RoundedCornerShape(16.dp))
                .clickable(enabled = false) {},
            colors = CardDefaults.cardColors(containerColor = Color(0xFF09090D)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "EDIT IDENTITY ENGINES",
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF00E5FF)
                )
                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("FULL USER ID NAME", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0xFF222225),
                        focusedTextColor = Color.White
                    ),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = editBio,
                    onValueChange = { editBio = it },
                    label = { Text("INDIVIDUAL IDENTITY BIO", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0xFF222225),
                        focusedTextColor = Color.White
                    ),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = editPhotoUrl,
                    onValueChange = { editPhotoUrl = it },
                    label = { Text("AVATAR PHOTO SECURE HTTPS URL", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0xFF222225),
                        focusedTextColor = Color.White
                    ),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onClose) {
                        Text(text = "CANCEL", fontFamily = FontFamily.Monospace, color = Color(0xFF8A99AD))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.updateProfile(editName, editBio, editPhotoUrl)
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                    ) {
                        Text(text = "COMMIT ACTIONS", fontFamily = FontFamily.Monospace, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 7. STORY VIEWER REALTIME TIMER INTERFACE
// ==========================================
@Composable
fun StoryViewerOverlay(story: Story, onClose: () -> Unit) {
    var linePercentage by remember { mutableStateOf(0f) }

    LaunchedEffect(story) {
        val segmentSteps = 100
        for (i in 1..segmentSteps) {
            delay(40) // Beautiful 4 seconds auto-expires Story System
            linePercentage = i / 100f
        }
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onClose() }
    ) {
        // High quality full screen story backdrop
        AsyncImage(
            model = story.mediaUrl,
            contentDescription = "Story Media",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Gradient dimmer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x99000000), Color.Transparent, Color(0x66000000))
                    )
                )
        )

        // Active Status Headers
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            // Neon progress timer tracks
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(Color(0xFF222225), RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(linePercentage)
                            .fillMaxHeight()
                            .background(Color(0xFF00E5FF), RoundedCornerShape(2.dp))
                    )
                }
            }

            // User Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = story.userProfilePhoto,
                    contentDescription = "Story Avatar",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color(0xFF00E5FF), CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = story.username,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "LIVE FEED ACTIVE",
                        color = Color(0xFF39FF14),
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// ==========================================
// 8. VERTICAL SWIPE REELS AUTOLOOPER SYSTEM
// ==========================================
@Composable
fun ReelsScreen(viewModel: MainViewModel, onOpenComments: (Post) -> Unit) {
    val reels by viewModel.activeReels.collectAsState()
    var currentReelIndex by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (reels.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "REELS PIPELINE EMPTY.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = Color.White
                )
            }
        } else {
            // High fidelity simulated swiper (since emulator has no audio libraries, we design high visual graphics loops)
            val activeReel = reels.getOrNull(currentReelIndex)
            if (activeReel != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    viewModel.toggleLikeReel(activeReel.id) {}
                                }
                            )
                        }
                ) {
                    // Vertical Reel backdrop loop image wrapper
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=1080&q=80",
                        contentDescription = "Active reel",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Ambient Neon Shader Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xCC000000), Color.Transparent, Color(0xAA000000))
                                )
                            )
                    )

                    // Cyber swipe guidance bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AMITGRAM NET_REELS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF),
                            fontSize = 14.sp
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "LIV_FEED",
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF39FF14),
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color(0xFF39FF14), CircleShape)
                            )
                        }
                    }

                    // Bottom telemetry layout data
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(16.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = activeReel.userProfilePhoto,
                                    contentDescription = "Reel Creator",
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color(0xFFFF007F), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "@${activeReel.username}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.width(10.dp))

                                // Toggle direct follow
                                Button(
                                    onClick = { viewModel.toggleFollowTarget(activeReel.userId) },
                                    modifier = Modifier.height(24.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    border = BorderStroke(1.dp, Color(0xFF00E5FF))
                                ) {
                                    val isFollowing = viewModel.currentUser.value?.let { FirebaseService.isFollowing(it.uid, activeReel.userId) } ?: false
                                    Text(
                                        text = if (isFollowing) "CONNECTED" else "+FOLLOW",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        color = Color(0xFF00E5FF),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeReel.caption,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "CORE NET STREAM DECODER ACTIVE",
                                color = Color(0xFFFF007F),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp
                            )
                        }

                        // Side interactions tower column
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            IconButton(onClick = { viewModel.toggleLikeReel(activeReel.id) {} }) {
                                Icon(
                                    imageVector = if (activeReel.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = if (activeReel.isLikedByMe) Color(0xFFFF007F) else Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = activeReel.likesCount.toString(),
                                fontSize = 9.sp,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )

                            IconButton(onClick = {
                                val dummyPost = Post(
                                    id = activeReel.id,
                                    userId = activeReel.userId,
                                    username = activeReel.username,
                                    userProfilePhoto = activeReel.userProfilePhoto,
                                    caption = activeReel.caption,
                                    mediaUrl = activeReel.mediaUrl
                                )
                                onOpenComments(dummyPost)
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Comment,
                                    contentDescription = "Comments",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = activeReel.commentsCount.toString(),
                                fontSize = 9.sp,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )

                            IconButton(onClick = {
                                // Loop navigation swipe simulation
                                currentReelIndex = (currentReelIndex + 1) % reels.size
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDownward,
                                    contentDescription = "Swipe Next reel",
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = "SWIPE",
                                fontSize = 8.sp,
                                color = Color(0xFF00E5FF),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 9. UPLOAD SYSTEM (PUBLISH TRANMISION GRID)
// ==========================================
@Composable
fun UploadSystemScreen(viewModel: MainViewModel, onPublishFinished: () -> Unit) {
    var captionText by remember { mutableStateOf("") }
    var selectType by remember { mutableStateOf("POST") }  // POST, STORY, REELS
    var selectPhotoIdx by remember { mutableLongStateOf(0L) }
    var customImageUrl by remember { mutableStateOf("") }

    // Cyberpunk stock visuals list in asset selector
    val availableBackdrops = listOf(
        "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=600&q=80",
        "https://images.unsplash.com/photo-1515879218367-8466d910aaa4?auto=format&fit=crop&w=600&q=80",
        "https://images.unsplash.com/photo-1511512578047-dfb367046420?auto=format&fit=crop&w=600&q=80",
        "https://images.unsplash.com/photo-1509198397868-475647b2a1e5?auto=format&fit=crop&w=600&q=80",
        "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=1080&q=80"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        Text(
            text = "DISPATCH NEW GRID TRANSMISSION",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF00E5FF)
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Type selection segments
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF222225), RoundedCornerShape(12.dp))
                .height(38.dp)
        ) {
            listOf("POST", "STORY", "REELS").forEach { type ->
                val active = selectType == type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { selectType = type }
                        .background(if (active) Color(0xFF00E5FF) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = type,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.Black else Color.White
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Grid Assets selector
        Text(
            text = "CHOOSE SECURE SOURCE PROTOCOL:",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFFFF007F)
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(availableBackdrops) { index, backdrop ->
                val active = selectPhotoIdx == index.toLong() && customImageUrl.isEmpty()
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clickable {
                            selectPhotoIdx = index.toLong()
                            customImageUrl = ""
                        }
                        .border(
                            width = if (active) 3.dp else 0.dp,
                            brush = getCyberGradient(),
                            shape = androidx.compose.ui.graphics.RectangleShape
                        )
                ) {
                    AsyncImage(
                        model = backdrop,
                        contentDescription = "Source",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Custom URL input
        OutlinedTextField(
            value = customImageUrl,
            onValueChange = { customImageUrl = it },
            label = { Text("OR ENTER EXTERNAL MEDIA HTTPS URL", fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF00E5FF),
                unfocusedBorderColor = Color(0xFF161618),
                focusedTextColor = Color.White
            ),
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Caption Box
        OutlinedTextField(
            value = captionText,
            onValueChange = { captionText = it },
            hint_for_out = "Enter encryption key metadata caption...",
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF00E5FF),
                unfocusedBorderColor = Color(0xFF161618),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val finalUrl = customImageUrl.ifEmpty { availableBackdrops[selectPhotoIdx.toInt()] }
                viewModel.makeNewPost(captionText, finalUrl, selectType) {
                    onPublishFinished()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .border(2.dp, Color(0xFF39FF14), RoundedCornerShape(24.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Filled.Send, contentDescription = "Send", tint = Color(0xFF39FF14))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "DISPATCH TO MAIN GRID",
                    color = Color(0xFF39FF14),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ==========================================
// 10. SEARCH PORT ENGINE (USERS / HASHTAGS)
// ==========================================
@Composable
fun SearchScreen(viewModel: MainViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    val usersList by viewModel.searchUsersResult.collectAsState()
    val tagsList by viewModel.searchTagsResult.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        Text(
            text = "SEARCH CLASSIFIED CELL REGISTRY",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF00E5FF)
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Input console
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                viewModel.runSearch(it)
            },
            label = { Text("TYPE KEYWORD PROTOCOL...", fontFamily = FontFamily.Monospace) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF00E5FF),
                unfocusedBorderColor = Color(0xFF161618),
                focusedTextColor = Color.White
            ),
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (searchQuery.trim().isEmpty()) {
            // Hot trend listings
            Text(
                text = "SYSTEM TRENDING SECTOR:",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFFF007F),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            listOf("#cyberpunk", "#amitgram", "#neon", "#reels", "#database").forEach { tag ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            searchQuery = tag.substring(1)
                            viewModel.runSearch(searchQuery)
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Filled.TrendingUp, contentDescription = "Trend", tint = Color(0xFF39FF14))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = tag, fontFamily = FontFamily.Monospace, color = Color.White, fontSize = 13.sp)
                }
            }
        } else {
            // Results Feed
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (tagsList.isNotEmpty()) {
                    item {
                        Text(
                            text = "MATCHING SECTOR TAGS:",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF8A99AD)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    items(tagsList) { tag ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Filled.Tag, contentDescription = "Tag", tint = Color(0xFF00E5FF))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = tag, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "MATCHING REGISTERED USERS:",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF8A99AD)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (usersList.isEmpty()) {
                    item {
                        Text(
                            text = "NO CODES MATCH PROTOCOL IN GRID.",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF8A99AD),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    items(usersList) { u ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = u.profilePhoto,
                                    contentDescription = "User avatar",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color(0xFF00E5FF), CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(text = u.username, color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                    Text(text = u.fullname, color = Color(0xFF8A99AD), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }

                            // Follow clicker
                            Button(
                                onClick = { viewModel.toggleFollowTarget(u.uid) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                modifier = Modifier.height(28.dp),
                                border = BorderStroke(1.dp, mapBorderStateColor(viewModel, u))
                            ) {
                                val isFollowing = viewModel.currentUser.value?.let { FirebaseService.isFollowing(it.uid, u.uid) } ?: false
                                Text(
                                    text = if (isFollowing) "CONNECTED" else "CONNECT",
                                    fontSize = 8.sp,
                                    color = mapBorderStateColor(viewModel, u),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun mapBorderStateColor(viewModel: MainViewModel, targetUser: User): Color {
    val self = viewModel.currentUser.collectAsState().value ?: return Color(0xFF00E5FF)
    return if (FirebaseService.isFollowing(self.uid, targetUser.uid)) Color(0xFF39FF14) else Color(0xFF00E5FF)
}

// ==========================================
// 11. CHATS DIRECT SECURE SYSTEM CHANNELS
// ==========================================
@Composable
fun ChatListScreen(viewModel: MainViewModel, onOpenChat: (User) -> Unit) {
    val chats by viewModel.activeChats.collectAsState()
    val availableUsers = remember { FirebaseService.getAdminAllUsers() }
    val self = viewModel.currentUser.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        Text(
            text = "DECRYPT DIRECT SYSTEM MESSAGES",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF00E5FF)
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Live Active user list
        Text(
            text = "FAST INTERFACING MATRIX CHAT:",
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFFFF007F)
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(availableUsers) { user ->
                if (user.uid != (self?.uid ?: "")) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onOpenChat(user) }
                            .padding(4.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AsyncImage(
                                model = user.profilePhoto,
                                contentDescription = "Active user",
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, getCyberGradient(), CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            // Online indicator
                            val onlineColor = if (user.isOnline) Color(0xFF39FF14) else Color.Gray
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(onlineColor, CircleShape)
                                    .border(2.dp, Color.Black, CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = user.username,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(55.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        HorizontalDivider(color = Color(0xFF161618))

        // Messaging list
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (chats.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(40.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "NO ENCRYPTED CONNECTIONS CONFIGURED YET.",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF8A99AD)
                        )
                    }
                }
            } else {
                items(chats) { chat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val dummyOtherUser = User(
                                    uid = chat.otherUserId,
                                    username = chat.otherUsername,
                                    profilePhoto = chat.otherProfilePhoto
                                )
                                onOpenChat(dummyOtherUser)
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = chat.otherProfilePhoto,
                                contentDescription = "Other Creator",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color(0xFF00E5FF), CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = chat.otherUsername,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = chat.lastMessageText,
                                    color = Color(0xFF8A99AD),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = "SEC_TAPS",
                            color = Color(0xFFFF007F),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    HorizontalDivider(color = Color(0xFF161618))
                }
            }
        }
    }
}

// ACTIVE CHAT ROOM OVERLAY SYSTEM
@Composable
fun ChatRoomOverlay(
    otherUser: User,
    viewModel: MainViewModel,
    onClose: () -> Unit
) {
    val self = viewModel.currentUser.value ?: return
    val chatId = "chat_sec_" + listOf(self.uid, otherUser.uid).sorted().joinToString("_")
    val messages by viewModel.chatMessages.collectAsState()
    var rawTextMsg by remember { mutableStateOf("") }

    LaunchedEffect(chatId) {
        viewModel.loadChatMessages(chatId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Chat Room Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF161618))
                    .border(width = 1.dp, brush = getCyberGradient(), shape = androidx.compose.ui.graphics.RectangleShape)
                    .background(Color(0xFF030303))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    AsyncImage(
                        model = otherUser.profilePhoto,
                        contentDescription = "Avatar",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color(0xFF00E5FF), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = otherUser.username,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "ENCRYPT_MATRIX_DECODER Active",
                            color = Color(0xFF39FF14),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Call metrics dummy copy
                Text(
                    text = "SYS_STB",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = Color(0xFFFF007F)
                )
            }

            // Message Bubble panels
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    val isOwn = msg.senderId == self.uid
                    val alignment = if (isOwn) Alignment.CenterEnd else Alignment.CenterStart
                    val bubbleColor = if (isOwn) Color(0xFF161618) else Color(0xFF09090D)
                    val bubbleBorderColor = if (isOwn) Color(0xFF00E5FF) else Color(0xFFFF007F)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        contentAlignment = alignment
                    ) {
                        Column(horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bubbleColor)
                                    .border(1.dp, bubbleBorderColor, RoundedCornerShape(12.dp))
                                    .clickable {
                                        // Allow direct deleting on click
                                        viewModel.deleteMessage(msg.id, chatId)
                                    }
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = msg.text,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (msg.imageUrl.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        AsyncImage(
                                            model = msg.imageUrl,
                                            contentDescription = "Image Attach",
                                            modifier = Modifier
                                                .width(150.dp)
                                                .height(100.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isOwn) "SEC_DEEP_TAP_TO_DELETE" else "SEC_RECV",
                                fontSize = 7.sp,
                                color = Color(0xFF8A99AD),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Input bottom panels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .background(Color(0xFF050505))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Attach file system fast mockup
                IconButton(onClick = {
                    val fallbackAttach = "https://images.unsplash.com/photo-1515879218367-8466d910aaa4?auto=format&fit=crop&w=400&q=80"
                    viewModel.sendChatMessage(chatId, otherUser.uid, "📷 Dispatching matrix screenshot...", fallbackAttach)
                }) {
                    Icon(imageVector = Icons.Filled.AddAPhoto, contentDescription = "Add", tint = Color(0xFFFF007F))
                }

                OutlinedTextField(
                    value = rawTextMsg,
                    onValueChange = { rawTextMsg = it },
                    hint_for_out = "Enter classified transmission...",
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0xFF222225),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = {
                        viewModel.sendChatMessage(chatId, otherUser.uid, rawTextMsg)
                        rawTextMsg = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.Black)
                }
            }
        }
    }
}

// ==========================================
// 12. NOTIFICATIONS ALERTS HUD COMPONENT
// ==========================================
@Composable
fun NotificationsScreen(viewModel: MainViewModel) {
    val alerts by viewModel.notifications.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SYSTEM ALERTS METRICS HUD",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF00E5FF)
            )
            IconButton(onClick = { FirebaseService.clearNotifications() }) {
                Icon(imageVector = Icons.Filled.ClearAll, contentDescription = "Clear", tint = Color(0xFFFF007F))
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (alerts.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(40.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "GRID HUD SECURE. ALL CHANNELS NOMINAL.",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF8A99AD)
                        )
                    }
                }
            } else {
                items(alerts) { alert ->
                    val typeBrush = if (alert.type == "FOLLOW") getCyanGreenGradient() else getCyberGradient()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF161618), RoundedCornerShape(12.dp))
                            .background(Color(0xFF030303))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = alert.sourceProfilePhoto,
                            contentDescription = "Avatar",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color(0xFF00E5FF), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row {
                                Text(
                                    text = alert.sourceUsername,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF00E5FF),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = alert.type,
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFFF007F),
                                    modifier = Modifier
                                        .border(0.5.dp, Color(0xFFFF007F), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = alert.detailText,
                                fontFamily = FontFamily.Monospace,
                                color = Color.White,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// ==========================================
// 13. SETTINGS & ACCOUNTS CONTROL BOARD
// ==========================================
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onLogoutFinished: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val selfUser = viewModel.currentUser.value
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        Text(
            text = "AMITGRAM NET CONTROL INTERFACE",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF00E5FF)
        )
        Text(
            text = "SYSTEM CLASSIFIED ACCESS CONSOLE",
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFFFF007F)
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Admin fast redirection
        if (FirebaseService.isCurrentUserAdmin()) {
            Button(
                onClick = onOpenAdmin,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF39FF14), RoundedCornerShape(8.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text(
                    text = "👑 LAUNCH ADMINISTRATIVE MAINFRAME",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color(0xFF39FF14),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Configuration Links lists
        SettingsOptionRow("ENCRYPTED ACCESS SECURITY", "Update secret credentials") {
            selfUser?.let {
                viewModel.forgotPassword(it.email) {
                    Toast.makeText(context, "Encrypted restore key routed to inbox.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        SettingsOptionRow("SECURITY IDENTITY VERIFICATION", "Send mail verification dispatch") {
            viewModel.verifyEmail()
        }

        SettingsOptionRow("CLEAR SECTOR HARDCACHE", "Secure local database sweep") {
            Toast.makeText(context, "Grid local sectors fully flushed.", Toast.LENGTH_SHORT).show()
        }

        Spacer(modifier = Modifier.weight(1f))

        // Critical Account Destructure triggers
        Button(
            onClick = {
                viewModel.logout {
                    onLogoutFinished()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF8A99AD), RoundedCornerShape(8.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
        ) {
            Text(text = "TERMINATE CURRENT SESSION", fontFamily = FontFamily.Monospace, color = Color.White)
        }
        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                viewModel.deleteAccount {
                    onLogoutFinished()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, Color(0xFFFF007F), RoundedCornerShape(8.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
        ) {
            Text(text = "⚠️ PURGE MY SECURITY IDENTITY FROM THE GRID", fontFamily = FontFamily.Monospace, color = Color(0xFFFF007F), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SettingsOptionRow(title: String, desc: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = title, color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            Text(text = desc, color = Color(0xFF8A99AD), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = "Go", tint = Color(0xFF00E5FF))
    }
    HorizontalDivider(color = Color(0xFF161618), thickness = 0.5.dp)
}

// ==========================================
// 14. ADMIN PANEL TERMINALS (WHITELIST HUB)
// ==========================================
@Composable
fun AdminPanelScreen(viewModel: MainViewModel, onNavigateBack: () -> Unit) {
    val users by viewModel.adminUsersList.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadAdminUsers()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF00E5FF))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "👑 ADMINISTRATOR COMMAND LOGS",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF39FF14)
            )
        }
        Text(
            text = "SUPERUSER ACCESS METRICS: ACTIVE",
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFFFF007F)
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Whitelisted Users listing
        Text(
            text = "GLOBAL IDENTITY INDEX MAINFRAME:",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = Color(0xFF8A99AD)
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(users) { usr ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF161618), RoundedCornerShape(8.dp))
                        .background(Color(0xFF040405))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = usr.profilePhoto,
                            contentDescription = "Admin View Avatar",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row {
                                Text(text = usr.username, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                if (usr.isBanned) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "BANNED", color = Color(0xFFFF007F), fontFamily = FontFamily.Monospace, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(text = usr.email, color = Color(0xFF8A99AD), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    // Admin user actions panel layout
                    Row {
                        IconButton(onClick = { viewModel.adminBanUser(usr.uid) }) {
                            Icon(imageVector = Icons.Filled.Block, contentDescription = "Ban", tint = Color(0xFFFF007F))
                        }
                        IconButton(onClick = { viewModel.adminDeleteUser(usr.uid) }) {
                            Icon(imageVector = Icons.Filled.DeleteForever, contentDescription = "Purge", tint = Color(0xFFFF007F) )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
