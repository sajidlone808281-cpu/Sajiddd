package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.pow
import androidx.compose.ui.text.TextStyle
import kotlin.random.Random

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun GameApp(viewModel: GameViewModel = viewModel()) {
    val gameState by viewModel.gameState.collectAsState()
    val businesses by viewModel.businesses.collectAsState()
    val portfolio by viewModel.portfolio.collectAsState()
    val luxuryItems by viewModel.luxuryItems.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val missions by viewModel.missions.collectAsState()

    var currentScreen by remember { mutableStateOf("splash") }
    var activeTab by remember { mutableStateOf("businesses") }
    var showNewGameWarning by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // Automatic message overlay handler
    val toastMessage by viewModel.gameMessage
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearGameMessage()
        }
    }

    // Main Theme Wrapper
    val isDark = gameState?.isDarkMode ?: true
    BillionaireTheme(darkTheme = isDark) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentScreen) {
                    "splash" -> {
                        SplashScreen {
                            currentScreen = "menu"
                        }
                    }

                    "menu" -> {
                        MainMenuScreen(
                            gameState = gameState,
                            onContinue = { currentScreen = "game" },
                            onNewGame = {
                                if (gameState != null && (gameState!!.cash > 10000.0 || gameState!!.businessesOwnedCount > 1)) {
                                    showNewGameWarning = true
                                } else {
                                    viewModel.newGame()
                                    currentScreen = "game"
                                }
                            },
                            showWarning = showNewGameWarning,
                            onDismissWarning = { showNewGameWarning = false },
                            onConfirmNewGame = {
                                showNewGameWarning = false
                                viewModel.newGame()
                                currentScreen = "game"
                            },
                            onSaveProfile = { name, avatar ->
                                viewModel.updateProfile(name, avatar)
                            }
                        )
                    }

                    "game" -> {
                        GameMainLayout(
                            gameState = gameState,
                            businesses = businesses,
                            portfolio = portfolio,
                            luxuryItems = luxuryItems,
                            achievements = achievements,
                            missions = missions,
                            activeTab = activeTab,
                            onTabSelected = { activeTab = it },
                            onExitToMenu = { currentScreen = "menu" },
                            viewModel = viewModel
                        )
                    }
                }

                // Global Offline Earnings Popup Overlay
                val offlineEarned = viewModel.offlineEarnings.value
                val offlineDuration = viewModel.offlineEarningsDuration.value
                if (offlineEarned != null) {
                    OfflineIncomeDialog(
                        earned = offlineEarned,
                        duration = offlineDuration,
                        formatAmount = { viewModel.formatAmount(it) },
                        onDismiss = { viewModel.dismissOfflineEarnings() }
                    )
                }
            }
        }
    }
}

// --- SCREEN: SPLASH SCREEN ---
@Composable
fun SplashScreen(onFinish: () -> Unit) {
    var animatedProgress by remember { mutableStateOf(0f) }
    var scaleAnim by remember { mutableStateOf(0.7f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing)
        ),
        label = "rotation"
    )

    LaunchedEffect(Unit) {
        animate(
            initialValue = 0.7f,
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        ) { value, _ -> scaleAnim = value }

        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(1500, easing = FastOutSlowInEasing)
        ) { value, _ -> animatedProgress = value }

        delay(500)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(CardDark, ObsidianDark),
                    center = Offset.Unspecified
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Shiny emblem
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(160.dp)
                    .scale(scaleAnim)
            ) {
                // Background rotating halo
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(rotation)
                ) {
                    drawCircle(
                        color = GoldPrimary.copy(alpha = 0.15f),
                        style = Stroke(width = 8.dp.toPx())
                    )
                    drawArc(
                        color = GoldPrimary,
                        startAngle = 0f,
                        sweepAngle = 60f,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx())
                    )
                    drawArc(
                        color = GoldPrimary,
                        startAngle = 180f,
                        sweepAngle = 60f,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx())
                    )
                }

                // Center crown/dollar icon
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(GoldPrimary, GoldSecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CurrencyExchange,
                        contentDescription = "Emblem",
                        tint = Color.Black,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "BILLIONAIRE\nEMPIRE",
                color = GoldPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center,
                lineHeight = 40.sp,
                modifier = Modifier.testTag("app_splash_title")
            )

            Text(
                text = "Build Your Ultimate Legacy",
                color = TextMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Progress loader
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(BorderSlate)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .background(GoldPrimary)
                )
            }
        }
    }
}

// --- SCREEN: MAIN MENU SCREEN ---
@Composable
fun MainMenuScreen(
    gameState: GameState?,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    showWarning: Boolean,
    onDismissWarning: () -> Unit,
    onConfirmNewGame: () -> Unit,
    onSaveProfile: (String, Int) -> Unit
) {
    var showProfileEdit by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf(gameState?.profileName ?: "Tycoon") }
    var selectedAvatar by remember { mutableStateOf(gameState?.profileAvatar ?: 0) }

    val avatars = listOf(
        Icons.Default.TrendingUp,
        Icons.Default.MonetizationOn,
        Icons.Default.BusinessCenter,
        Icons.Default.AccountBalance,
        Icons.Default.Star,
        Icons.Default.RocketLaunch
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDark),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Game Logo
            Text(
                text = "Billionaire",
                color = GoldPrimary,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
            Text(
                text = "EMPIRE",
                color = TextWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
                modifier = Modifier.offset(y = (-4).dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Quick profile card
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSlate),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = avatars[selectedAvatar.coerceIn(0, avatars.size - 1)],
                            contentDescription = "Avatar",
                            tint = GoldPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = gameState?.profileName ?: "Tycoon",
                            color = TextWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Billionaire Rank",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }

                    IconButton(
                        onClick = {
                            tempName = gameState?.profileName ?: "Tycoon"
                            selectedAvatar = gameState?.profileAvatar ?: 0
                            showProfileEdit = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profile",
                            tint = GoldPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            Button(
                onClick = onContinue,
                enabled = gameState != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = Color.Black,
                    disabledContainerColor = NeutralGray
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("continue_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CONTINUE",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onNewGame,
                border = BorderStroke(2.dp, GoldPrimary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("new_game_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "NEW EMPIRE",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Footer instructions
            Text(
                text = "Native Android Tycoon Engine v1.0\nFully Offline Progress Enabled",
                color = TextMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }

        // --- New Game Confirm Warning ---
        if (showWarning) {
            AlertDialog(
                onDismissRequest = onDismissWarning,
                containerColor = CardDark,
                title = {
                    Text(
                        "Destroy Current Empire?",
                        color = NegativeRed,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        "Starting a new empire will permanently delete all your cash, upgrades, stock portfolios, bank savings, and luxury assets. This cannot be undone!",
                        color = TextWhite
                    )
                },
                confirmButton = {
                    TextButton(onClick = onConfirmNewGame) {
                        Text("YES, DESTROY", color = NegativeRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissWarning) {
                        Text("CANCEL", color = TextWhite)
                    }
                }
            )
        }

        // --- Profile Edit Dialog ---
        if (showProfileEdit) {
            AlertDialog(
                onDismissRequest = { showProfileEdit = false },
                containerColor = CardDark,
                title = {
                    Text("Customize Profile", color = GoldPrimary, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = tempName,
                            onValueChange = { tempName = it },
                            label = { Text("Tycoon Name") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = ObsidianDark,
                                unfocusedContainerColor = ObsidianDark,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedLabelColor = GoldPrimary,
                                unfocusedLabelColor = TextMuted
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Select Avatar Emblem:", color = TextMuted, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            avatars.forEachIndexed { idx, icon ->
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selectedAvatar == idx) GoldPrimary else BorderSlate
                                        )
                                        .clickable { selectedAvatar = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selectedAvatar == idx) Color.Black else TextWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (tempName.isNotBlank()) {
                                onSaveProfile(tempName, selectedAvatar)
                                showProfileEdit = false
                            }
                        }
                    ) {
                        Text("SAVE CHANGES", color = GoldPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showProfileEdit = false }) {
                        Text("CANCEL", color = TextWhite)
                    }
                }
            )
        }
    }
}

// --- MAIN GAME SCREEN FRAMEWORK ---
@Composable
fun GameMainLayout(
    gameState: GameState?,
    businesses: List<BusinessState>,
    portfolio: List<InvestmentPortfolio>,
    luxuryItems: List<LuxuryItem>,
    achievements: List<Achievement>,
    missions: List<Mission>,
    activeTab: String,
    onTabSelected: (String) -> Unit,
    onExitToMenu: () -> Unit,
    viewModel: GameViewModel
) {
    if (gameState == null) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDark)
    ) {
        // 1. TOP PRECIOUS CURRENCIES HUD
        Surface(
            color = HeaderDark,
            border = BorderStroke(1.dp, color = BorderSlate),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Profile/Menu exit
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onExitToMenu() }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val avatars = listOf(
                                Icons.Default.TrendingUp,
                                Icons.Default.MonetizationOn,
                                Icons.Default.BusinessCenter,
                                Icons.Default.AccountBalance,
                                Icons.Default.Star,
                                Icons.Default.RocketLaunch
                            )
                            Icon(
                                imageVector = avatars[gameState.profileAvatar.coerceIn(0, avatars.size - 1)],
                                contentDescription = "Avatar",
                                tint = GoldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = gameState.profileName,
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowLeft,
                            contentDescription = "Back to menu",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Settings Dialog shortcut button
                    var showSettingsDialog by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Dialog Setup
                    if (showSettingsDialog) {
                        SettingsDialog(
                            gameState = gameState,
                            viewModel = viewModel,
                            onDismiss = { showSettingsDialog = false }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Cash, Gold, Diamonds display
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Cash Counter
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CurrencyRupee,
                            contentDescription = "Cash",
                            tint = CashGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = viewModel.formatAmount(gameState.cash),
                            color = CashGreen,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("cash_display")
                        )
                    }

                    // Gold & Diamonds Row
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GridOn,
                                contentDescription = "Gold",
                                tint = GoldAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${gameState.gold}",
                                color = GoldAmber,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Diamond,
                                contentDescription = "Diamonds",
                                tint = DiamondCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${gameState.diamonds}",
                                color = DiamondCyan,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Net Passive income meter
                val activeIncome = remember(businesses, portfolio) {
                    var total = 0.0
                    businesses.forEach {
                        if (it.isUnlocked && it.level > 0 && it.managerUnlocked) {
                            total += it.baseIncome * it.level * it.incomeMultiplier
                        }
                    }
                    portfolio.forEach {
                        if (it.type == "REAL_ESTATE") {
                            val property = InvestmentMarket.realEstateItems.find { item -> item.id == it.id }
                            if (property != null) {
                                total += property.passiveIncome * it.quantityOwned
                            }
                        }
                    }
                    total
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ElectricBolt,
                        contentDescription = "Passive Income",
                        tint = GoldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Passive: ₹${viewModel.formatAmount(activeIncome)}/s",
                        color = GoldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (gameState.bankLoan > 0) {
                        Spacer(modifier = Modifier.width(16.dp))
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Loan Active",
                            tint = NegativeRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Loan: ₹${viewModel.formatAmount(gameState.bankLoan)}",
                            color = NegativeRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Elegant Dark Level & Progress Header
                val lifetime = viewModel.lifetimeEarnings.value
                val tycoonLevel = (1 + kotlin.math.floor(kotlin.math.sqrt(lifetime.coerceAtLeast(0.0)) / 150.0)).toInt()
                val rankText = when {
                    tycoonLevel <= 5 -> "Apprentice"
                    tycoonLevel <= 15 -> "Entrepreneur"
                    tycoonLevel <= 30 -> "Professional"
                    tycoonLevel <= 50 -> "Tycoon"
                    tycoonLevel <= 100 -> "Magnate"
                    else -> "Empire Sovereign"
                }
                
                val currentLevelThreshold = (tycoonLevel - 1).toDouble().pow(2) * 22500.0
                val nextLevelThreshold = tycoonLevel.toDouble().pow(2) * 22500.0
                val levelProgress = ((lifetime - currentLevelThreshold) / (nextLevelThreshold - currentLevelThreshold)).coerceIn(0.0, 1.0).toFloat()

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "Tycoon Rank: ",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = rankText,
                                color = TextWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "LVL $tycoonLevel",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(CardDark) // bg-[#2D2F31]
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(levelProgress)
                                .fillMaxHeight()
                                .background(GoldPrimary) // bg-[#A5D6A7] which is GoldPrimary (mint)
                        )
                    }
                }
            }
        }

        // 2. PRIMARY CONTENT SWITCHER
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                "businesses" -> {
                    BusinessesTab(
                        businesses = businesses,
                        gameState = gameState,
                        viewModel = viewModel
                    )
                }

                "bank" -> {
                    BankTab(
                        gameState = gameState,
                        viewModel = viewModel
                    )
                }

                "investments" -> {
                    InvestmentsTab(
                        gameState = gameState,
                        portfolio = portfolio,
                        viewModel = viewModel
                    )
                }

                "luxury_stats" -> {
                    LuxuryStatsTab(
                        gameState = gameState,
                        luxuryItems = luxuryItems,
                        portfolio = portfolio,
                        viewModel = viewModel
                    )
                }

                "quests" -> {
                    QuestsTab(
                        gameState = gameState,
                        achievements = achievements,
                        missions = missions,
                        viewModel = viewModel
                    )
                }
            }
        }

        // 3. BOTTOM TAB BAR NAVIGATION
        Surface(
            color = HeaderDark,
            border = BorderStroke(1.dp, color = BorderSlate),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .navigationBarsPadding()
            ) {
                BottomNavItem(
                    title = "Empire",
                    icon = Icons.Default.Business,
                    active = activeTab == "businesses",
                    onClick = { onTabSelected("businesses") },
                    testTag = "tab_businesses"
                )
                BottomNavItem(
                    title = "Bank",
                    icon = Icons.Default.AccountBalance,
                    active = activeTab == "bank",
                    onClick = { onTabSelected("bank") },
                    testTag = "tab_bank"
                )
                BottomNavItem(
                    title = "Market",
                    icon = Icons.Default.TrendingUp,
                    active = activeTab == "investments",
                    onClick = { onTabSelected("investments") },
                    testTag = "tab_investments"
                )
                BottomNavItem(
                    title = "Luxury",
                    icon = Icons.Default.Star,
                    active = activeTab == "luxury_stats",
                    onClick = { onTabSelected("luxury_stats") },
                    testTag = "tab_luxury"
                )
                BottomNavItem(
                    title = "Missions",
                    icon = Icons.Default.Assignment,
                    active = activeTab == "quests",
                    onClick = { onTabSelected("quests") },
                    testTag = "tab_quests"
                )
            }
        }
    }
}

// --- COMPONENT: BOTTOM NAV ITEM ---
@Composable
fun BottomNavItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tintColor = if (active) GoldPrimary else TextMuted
    val scaleFactor by animateFloatAsState(if (active) 1.1f else 1.0f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .scale(scaleFactor)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (active) CardDark else Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tintColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            color = tintColor,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// --- TAB: BUSINESSES (TYCOON TAPPER & LIST) ---
@Composable
fun BusinessesTab(
    businesses: List<BusinessState>,
    gameState: GameState,
    viewModel: GameViewModel
) {
    var coinScale by remember { mutableStateOf(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Center Giant Golden Click Coin (Core gameplay tapper)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(105.dp)
                    .scale(coinScale * pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(GoldPrimary, GoldSecondary)
                        )
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                coinScale = 0.9f
                                viewModel.clickCoin()
                                tryAwaitRelease()
                                coinScale = 1.0f
                            }
                        )
                    }
                    .testTag("giant_coin_clicker"),
                contentAlignment = Alignment.Center
            ) {
                // Shiny detailing
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.12f),
                        radius = size.minDimension / 2.2f,
                        style = Stroke(width = 4.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CurrencyRupee,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "TAP TO EARN",
                        color = Color.Black,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Scrollable listing of all 11 businesses
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(businesses, key = { it.id }) { biz ->
                BusinessCard(biz = biz, playerCash = gameState.cash, viewModel = viewModel)
            }
        }
    }
}

// --- COMPONENT: BUSINESS CARD ---
@Composable
fun BusinessCard(
    biz: BusinessState,
    playerCash: Double,
    viewModel: GameViewModel
) {
    val currentCost = if (!biz.isUnlocked) biz.baseCost else biz.baseCost * biz.costMultiplier.pow(biz.level)
    val canAfford = playerCash >= currentCost
    val passiveIncomeRate = biz.baseIncome * biz.level * biz.incomeMultiplier

    val icons = mapOf(
        "lemonade" to Icons.Default.LocalBar,
        "tea" to Icons.Default.Coffee,
        "grocery" to Icons.Default.ShoppingCart,
        "restaurant" to Icons.Default.Restaurant,
        "clothing" to Icons.Default.Checkroom,
        "electronics" to Icons.Default.DeveloperMode,
        "hotel" to Icons.Default.Hotel,
        "factory" to Icons.Default.PrecisionManufacturing,
        "airline" to Icons.Default.Flight,
        "tech" to Icons.Default.Terminal,
        "space" to Icons.Default.RocketLaunch
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = if (biz.isUnlocked) CardDark else CardDark.copy(alpha = 0.5f)),
        border = BorderStroke(
            1.dp,
            if (biz.isUnlocked) BorderSlate else BorderSlate.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("business_card_${biz.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (biz.isUnlocked) GoldPrimary.copy(alpha = 0.15f) else Color.DarkGray
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icons[biz.id] ?: Icons.Default.Business,
                            contentDescription = null,
                            tint = if (biz.isUnlocked) GoldPrimary else TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = biz.name,
                            color = if (biz.isUnlocked) TextWhite else TextMuted,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (biz.isUnlocked) {
                            Text(
                                text = "Lvl ${biz.level} • +₹${viewModel.formatAmount(passiveIncomeRate)}/s",
                                color = if (biz.managerUnlocked) CashGreen else GoldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "Locked • Requires ₹${viewModel.formatAmount(biz.baseCost)}",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Buy / Upgrade Button
                Button(
                    onClick = { viewModel.buyOrUpgradeBusiness(biz.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) GoldPrimary else NeutralGray,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("upgrade_button_${biz.id}")
                ) {
                    Text(
                        text = if (!biz.isUnlocked) "Unlock" else "Upgrade",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (biz.isUnlocked) {
                Spacer(modifier = Modifier.height(12.dp))

                // Next Upgrade Cost info
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Upgrade: ₹${viewModel.formatAmount(currentCost)}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )

                    // Manager purchase module
                    if (!biz.managerUnlocked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CardDark)
                                .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .clickable { viewModel.hireManager(biz.id) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("hire_manager_${biz.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ManageAccounts,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Automate: ₹${viewModel.formatAmount(biz.managerCost)}",
                                color = GoldPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Automated",
                                tint = CashGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Automated Manager Active",
                                color = CashGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- TAB: FINANCIAL VAULT (BANK) ---
@Composable
fun BankTab(
    gameState: GameState,
    viewModel: GameViewModel
) {
    var depositInput by remember { mutableStateOf("") }
    var withdrawInput by remember { mutableStateOf("") }
    var loanInput by remember { mutableStateOf("") }
    var payInput by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Vault Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, GoldPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = "Bank",
                        tint = GoldPrimary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "VIRTUAL EMPIRE VAULT",
                        color = GoldPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Current Deposits", color = TextMuted, fontSize = 12.sp)
                            Text(
                                "₹${viewModel.formatAmount(gameState.bankDeposit)}",
                                color = CashGreen,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text("Yields +0.05%/s Interest", color = TextMuted, fontSize = 9.sp)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Outstanding Loans", color = TextMuted, fontSize = 12.sp)
                            Text(
                                "₹${viewModel.formatAmount(gameState.bankLoan)}",
                                color = NegativeRed,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text("Costs 0.1%/s Interest", color = TextMuted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }

        // Transactions Forms
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "VAULT TRANSACTIONS",
                    color = GoldPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                // 1. Deposits card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Deposit cash to generate passive compound yields safely.", color = TextMuted, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = depositInput,
                                onValueChange = { depositInput = it.filter { c -> c.isDigit() } },
                                label = { Text("Amount (₹)") },
                                textStyle = TextStyle(color = TextWhite),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    val amt = depositInput.toDoubleOrNull() ?: 0.0
                                    if (amt > 0) {
                                        viewModel.depositBank(amt)
                                        depositInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CashGreen),
                                modifier = Modifier.testTag("deposit_submit")
                            ) {
                                Text("Deposit", fontWeight = FontWeight.Bold)
                            }
                        }
                        // Quick 50%/100% options
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            TextButton(onClick = { depositInput = (gameState.cash * 0.5).toInt().toString() }) {
                                Text("Deposit 50%", color = GoldPrimary, fontSize = 11.sp)
                            }
                            TextButton(onClick = { depositInput = gameState.cash.toInt().toString() }) {
                                Text("Deposit 100%", color = GoldPrimary, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // 2. Withdrawals card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Withdraw accumulated savings back into active capital.", color = TextMuted, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = withdrawInput,
                                onValueChange = { withdrawInput = it.filter { c -> c.isDigit() } },
                                label = { Text("Amount (₹)") },
                                textStyle = TextStyle(color = TextWhite),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    val amt = withdrawInput.toDoubleOrNull() ?: 0.0
                                    if (amt > 0) {
                                        viewModel.withdrawBank(amt)
                                        withdrawInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                                modifier = Modifier.testTag("withdraw_submit")
                            ) {
                                Text("Withdraw", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 3. Loan & Repayment card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Acquire immediate venture capital. Loan limit increases with empire net-worth.", color = TextMuted, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = loanInput,
                                onValueChange = { loanInput = it.filter { c -> c.isDigit() } },
                                label = { Text("Loan Amount (₹)") },
                                textStyle = TextStyle(color = TextWhite),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    val amt = loanInput.toDoubleOrNull() ?: 0.0
                                    if (amt > 0) {
                                        viewModel.takeLoan(amt)
                                        loanInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NegativeRed),
                                modifier = Modifier.testTag("loan_submit")
                            ) {
                                Text("Take Loan", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (gameState.bankLoan > 0) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Repay Outstanding Loan:", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = payInput,
                                    onValueChange = { payInput = it.filter { c -> c.isDigit() } },
                                    label = { Text("Pay Amount (₹)") },
                                    textStyle = TextStyle(color = TextWhite),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Button(
                                    onClick = {
                                        val amt = payInput.toDoubleOrNull() ?: 0.0
                                        if (amt > 0) {
                                            viewModel.payLoan(amt)
                                            payInput = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CashGreen)
                                ) {
                                    Text("Repay", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- TAB: FINANCIAL INVESTMENTS ---
@Composable
fun InvestmentsTab(
    gameState: GameState,
    portfolio: List<InvestmentPortfolio>,
    viewModel: GameViewModel
) {
    var subMarketTab by remember { mutableStateOf("stocks") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Sub Navigation header
        TabRow(
            selectedTabIndex = if (subMarketTab == "stocks") 0 else if (subMarketTab == "crypto") 1 else 2,
            containerColor = CardDark,
            contentColor = GoldPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
        ) {
            Tab(
                selected = subMarketTab == "stocks",
                onClick = { subMarketTab = "stocks" },
                text = { Text("STOCKS", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = subMarketTab == "crypto",
                onClick = { subMarketTab = "crypto" },
                text = { Text("CRYPTO", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = subMarketTab == "real_estate",
                onClick = { subMarketTab = "real_estate" },
                text = { Text("PROPERTIES", fontWeight = FontWeight.Bold) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main Listings
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (subMarketTab == "stocks") {
                items(viewModel.stockMarket) { item ->
                    val owned = portfolio.find { it.id == item.id }
                    AssetCard(item = item, owned = owned, playerCash = gameState.cash, viewModel = viewModel)
                }
            } else if (subMarketTab == "crypto") {
                items(viewModel.cryptoMarket) { item ->
                    val owned = portfolio.find { it.id == item.id }
                    AssetCard(item = item, owned = owned, playerCash = gameState.cash, viewModel = viewModel)
                }
            } else {
                items(InvestmentMarket.realEstateItems) { item ->
                    val owned = portfolio.find { it.id == item.id }
                    RealEstateCard(item = item, owned = owned, playerCash = gameState.cash, viewModel = viewModel)
                }
            }
        }
    }
}

// --- COMPONENT: ASSET (STOCK/CRYPTO) TRADING CARD ---
@Composable
fun AssetCard(
    item: MarketItem,
    owned: InvestmentPortfolio?,
    playerCash: Double,
    viewModel: GameViewModel
) {
    var qtyInput by remember { mutableStateOf("") }
    val priceHistory = item.priceHistory.ifEmpty { listOf(item.currentPrice) }

    val isUp = item.changePercent >= 0
    val trendColor = if (isUp) PositiveGreen else NegativeRed

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, BorderSlate),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(GoldPrimary.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(item.id, color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(item.name, color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    if (owned != null && owned.quantityOwned > 0) {
                        Text(
                            "Owned: ${owned.quantityOwned} (Avg Cost: ₹${viewModel.formatAmount(owned.averageBuyPrice)})",
                            color = CashGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "₹${viewModel.formatAmount(item.currentPrice)}",
                        color = TextWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isUp) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                            contentDescription = null,
                            tint = trendColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            String.format("%.2f%%", item.changePercent),
                            color = trendColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // CANVAS-RENDERED MINILINE GRAPH (Super interactive visual)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianDark)
                    .padding(vertical = 4.dp, horizontal = 8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val minPrice = priceHistory.minOrNull() ?: 1.0
                    val maxPrice = priceHistory.maxOrNull() ?: 1.0
                    val delta = (maxPrice - minPrice).coerceAtLeast(1.0)

                    val points = priceHistory.mapIndexed { index, price ->
                        val x = if (priceHistory.size > 1) {
                            index.toFloat() / (priceHistory.size - 1) * width
                        } else {
                            width / 2f
                        }
                        val y = height - ((price - minPrice) / delta * (height * 0.7f) + (height * 0.15f)).toFloat()
                        Offset(x, y)
                    }

                    if (points.size > 1) {
                        val path = Path().apply {
                            moveTo(points[0].x, points[0].y)
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = trendColor,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Buy & Sell Fields
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Qty") },
                    textStyle = TextStyle(color = TextWhite),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        val q = qtyInput.toDoubleOrNull() ?: 0.0
                        if (q > 0) {
                            viewModel.buyAsset(item.id, q, item.currentPrice, item.type)
                            qtyInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CashGreen),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("BUY", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.width(4.dp))

                Button(
                    onClick = {
                        val q = qtyInput.toDoubleOrNull() ?: 0.0
                        if (q > 0) {
                            viewModel.sellAsset(item.id, q, item.currentPrice)
                            qtyInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NegativeRed),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("SELL", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

// --- COMPONENT: REAL ESTATE CARD ---
@Composable
fun RealEstateCard(
    item: RealEstateItem,
    owned: InvestmentPortfolio?,
    playerCash: Double,
    viewModel: GameViewModel
) {
    val canAfford = playerCash >= item.cost
    val ownedCount = owned?.quantityOwned?.toInt() ?: 0

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, BorderSlate),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Cost: ₹${viewModel.formatAmount(item.cost)} • +₹${viewModel.formatAmount(item.passiveIncome)}/s",
                        color = GoldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { viewModel.buyRealEstate(item.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (canAfford) GoldPrimary else NeutralGray),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Acquire", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(item.description, color = TextMuted, fontSize = 11.sp)

            if (ownedCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = CashGreen, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Properties Owned: $ownedCount (+₹${viewModel.formatAmount(item.passiveIncome * ownedCount)}/s total yields)", color = CashGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- TAB: STATS, PROFILE, LUXURY SHOWROOM ---
@Composable
fun LuxuryStatsTab(
    gameState: GameState,
    luxuryItems: List<LuxuryItem>,
    portfolio: List<InvestmentPortfolio>,
    viewModel: GameViewModel
) {
    var subTab by remember { mutableStateOf("showroom") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Navigation
        TabRow(
            selectedTabIndex = if (subTab == "showroom") 0 else 1,
            containerColor = CardDark,
            contentColor = GoldPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
        ) {
            Tab(
                selected = subTab == "showroom",
                onClick = { subTab = "showroom" },
                text = { Text("SHOWROOM", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = subTab == "stats",
                onClick = { subTab = "stats" },
                text = { Text("LEDGER & STATS", fontWeight = FontWeight.Bold) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (subTab == "showroom") {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(luxuryItems) { item ->
                    LuxuryCard(item = item, playerCash = gameState.cash, viewModel = viewModel)
                }
            }
        } else {
            // Ledger & Stats Overview
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(1.dp, BorderSlate),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("FINANCIAL STATEMENT", color = GoldPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))

                            val netWorth = remember(gameState, portfolio, luxuryItems) {
                                var total = gameState.cash + gameState.bankDeposit - gameState.bankLoan
                                portfolio.forEach {
                                    if (it.type == "REAL_ESTATE") {
                                        val prop = InvestmentMarket.realEstateItems.find { pi -> pi.id == it.id }
                                        if (prop != null) total += prop.cost * it.quantityOwned
                                    } else {
                                        val stock = InvestmentMarket.initialStocks.find { st -> st.id == it.id }
                                        val crypto = InvestmentMarket.initialCryptos.find { cr -> cr.id == it.id }
                                        val price = stock?.currentPrice ?: crypto?.currentPrice ?: it.averageBuyPrice
                                        total += price * it.quantityOwned
                                    }
                                }
                                luxuryItems.forEach {
                                    if (it.isPurchased) total += it.cost
                                }
                                total
                            }

                            StatRow(label = "Liquid Cash Capital", value = "₹${viewModel.formatAmount(gameState.cash)}", isPositive = true)
                            StatRow(label = "Secured Vault Bank Deposits", value = "₹${viewModel.formatAmount(gameState.bankDeposit)}", isPositive = true)
                            StatRow(label = "Bank Debt Loans Liability", value = "₹${viewModel.formatAmount(gameState.bankLoan)}", isPositive = false)
                            StatRow(label = "Total Asset Investments", value = "₹${viewModel.formatAmount(netWorth - gameState.cash - gameState.bankDeposit + gameState.bankLoan)}", isPositive = true)

                            Divider(color = BorderSlate, modifier = Modifier.padding(vertical = 12.dp))

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("NET ESTIMATED WEALTH", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("₹${viewModel.formatAmount(netWorth)}", color = GoldPrimary, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(1.dp, BorderSlate),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("AUDIT LOGISTICS", color = GoldPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))

                            StatRow(label = "Total Time Operated", value = "${gameState.totalTimePlayed} seconds")
                            StatRow(label = "Manual Transaction Taps", value = "${gameState.clickCount} taps")
                            StatRow(label = "Operating Businesses", value = "${gameState.businessesOwnedCount} active")
                        }
                    }
                }
            }
        }
    }
}

// --- COMPONENT: STAT ROW ---
@Composable
fun StatRow(label: String, value: String, isPositive: Boolean? = null) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(label, color = TextMuted, fontSize = 13.sp)
        Text(
            text = value,
            color = if (isPositive == true) CashGreen else if (isPositive == false) NegativeRed else TextWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

// --- COMPONENT: LUXURY SHOWROOM CARD ---
@Composable
fun LuxuryCard(
    item: LuxuryItem,
    playerCash: Double,
    viewModel: GameViewModel
) {
    val canAfford = playerCash >= item.cost
    val icons = mapOf(
        "luxury_car" to Icons.Default.DirectionsCar,
        "sports_car" to Icons.Default.DirectionsRun,
        "suburban_mansion" to Icons.Default.Home,
        "island_villa" to Icons.Default.Landscape,
        "mega_yacht" to Icons.Default.DirectionsBoat,
        "private_jet" to Icons.Default.Flight
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, if (item.isPurchased) GoldPrimary else BorderSlate),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (item.isPurchased) GoldPrimary.copy(alpha = 0.15f) else Color.DarkGray
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icons[item.id] ?: Icons.Default.Star,
                    contentDescription = null,
                    tint = if (item.isPurchased) GoldPrimary else TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (item.isPurchased) "Showcased in collection" else "Cost: ₹${viewModel.formatAmount(item.cost)}",
                    color = if (item.isPurchased) CashGreen else GoldPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!item.isPurchased) {
                Button(
                    onClick = { viewModel.buyLuxuryItem(item.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (canAfford) GoldPrimary else NeutralGray),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Buy Asset", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            } else {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = "Purchased",
                    tint = CashGreen,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// --- TAB: MISSIONS, ACHIEVEMENTS, LUCKY WHEEL ---
@Composable
fun QuestsTab(
    gameState: GameState,
    achievements: List<Achievement>,
    missions: List<Mission>,
    viewModel: GameViewModel
) {
    var subTab by remember { mutableStateOf("wheel") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Mini Navigation headers
        TabRow(
            selectedTabIndex = if (subTab == "wheel") 0 else if (subTab == "missions") 1 else 2,
            containerColor = CardDark,
            contentColor = GoldPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
        ) {
            Tab(
                selected = subTab == "wheel",
                onClick = { subTab = "wheel" },
                text = { Text("LUCKY SPIN", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = subTab == "missions",
                onClick = { subTab = "missions" },
                text = { Text("MISSIONS", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = subTab == "achievements",
                onClick = { subTab = "achievements" },
                text = { Text("ACHIEVEMENTS", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (subTab) {
            "wheel" -> {
                LuckyWheelView(gameState = gameState, viewModel = viewModel)
            }

            "missions" -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(missions) { mission ->
                        MissionCard(mission = mission, viewModel = viewModel)
                    }
                }
            }

            "achievements" -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(achievements) { ach ->
                        AchievementCard(ach = ach, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

// --- COMPONENT: INTERACTIVE CANVAS LUCKY WHEEL ---
@Composable
fun LuckyWheelView(
    gameState: GameState,
    viewModel: GameViewModel
) {
    val isSpinning by viewModel.isSpinning
    val result by viewModel.spinResult

    val animRotation = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(isSpinning) {
        if (isSpinning) {
            // Rapid rotation deceleration loop
            animRotation.snapTo(0f)
            animRotation.animateTo(
                targetValue = 3600f + Random.nextInt(360),
                animationSpec = tween(1500, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "DAILY LUCKY SPIN WHEEL",
            color = GoldPrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            letterSpacing = 1.sp
        )
        Text(
            text = "Spin daily for free, or spend 10 Gold to spin again!",
            color = TextMuted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Canvas drawn visual spinning wheel
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(200.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(animRotation.value)
            ) {
                val segments = 8
                val colors = listOf(CardDark, ObsidianDark, CardDark, ObsidianDark, CardDark, ObsidianDark, CardDark, ObsidianDark)
                val segmentAngle = 360f / segments

                for (i in 0 until segments) {
                    drawArc(
                        color = colors[i],
                        startAngle = i * segmentAngle,
                        sweepAngle = segmentAngle,
                        useCenter = true,
                        size = Size(size.width, size.height)
                    )
                    drawArc(
                        color = GoldPrimary.copy(alpha = 0.4f),
                        startAngle = i * segmentAngle,
                        sweepAngle = segmentAngle,
                        useCenter = true,
                        size = Size(size.width, size.height),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Inner circle
                drawCircle(color = GoldPrimary, radius = 24.dp.toPx())
            }

            // Stationary Indicator needle pointing down at the wheel
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .offset(y = (-95).dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text("SPIN", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.spinLuckyWheel() },
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .width(180.dp)
                .height(48.dp)
                .testTag("spin_wheel_button")
        ) {
            Text("SPIN NOW", fontWeight = FontWeight.Black)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Daily claim reward shortcut
        OutlinedButton(
            onClick = { viewModel.claimDailyReward() },
            border = BorderStroke(1.dp, GoldPrimary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .width(180.dp)
                .height(48.dp)
                .testTag("daily_reward_button")
        ) {
            Text("CLAIM DAILY REWARD", fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        if (result != null) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissSpinResult() },
                containerColor = CardDark,
                title = { Text("Winning Reward!", color = GoldPrimary, fontWeight = FontWeight.Bold) },
                text = { Text("Congratulations! You won $result from the lucky wheel!", color = TextWhite) },
                confirmButton = {
                    TextButton(onClick = { viewModel.dismissSpinResult() }) {
                        Text("AWESOME", color = GoldPrimary)
                    }
                }
            )
        }
    }
}

// --- COMPONENT: MISSION CARD ---
@Composable
fun MissionCard(
    mission: Mission,
    viewModel: GameViewModel
) {
    val progressPercent = (mission.progress / mission.target).toFloat().coerceIn(0f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, if (mission.isCompleted && !mission.isClaimed) GoldPrimary else BorderSlate),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(mission.title, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(mission.description, color = TextMuted, fontSize = 11.sp)
                }

                if (!mission.isCompleted) {
                    Text(
                        "${mission.progress.toInt()}/${mission.target.toInt()}",
                        color = GoldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else if (!mission.isClaimed) {
                    Button(
                        onClick = { viewModel.claimMissionReward(mission.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = CashGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("claim_mission_${mission.id}")
                    ) {
                        Text("Claim", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = CashGreen)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderSlate)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressPercent)
                        .background(if (mission.isCompleted) CashGreen else GoldPrimary)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Reward: ₹${viewModel.formatAmount(mission.rewardCash)} + ${mission.rewardGold} Gold",
                color = GoldPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --- COMPONENT: ACHIEVEMENT CARD ---
@Composable
fun AchievementCard(
    ach: Achievement,
    viewModel: GameViewModel
) {
    val progressPercent = (ach.progress / ach.target).toFloat().coerceIn(0f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, if (ach.isUnlocked) GoldPrimary else BorderSlate),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(ach.title, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(ach.description, color = TextMuted, fontSize = 11.sp)
                }

                if (ach.isUnlocked) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = "Unlocked", tint = GoldPrimary)
                } else {
                    Text(
                        "${viewModel.formatAmount(ach.progress)}/${viewModel.formatAmount(ach.target)}",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderSlate)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressPercent)
                        .background(if (ach.isUnlocked) GoldPrimary else BorderSlate.copy(alpha = 0.8f))
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Reward: +${ach.rewardGold} Gold • +${ach.rewardDiamonds} Diamonds",
                color = GoldPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --- COMPONENT: SETTINGS OVERLAY DIALOG ---
@Composable
fun SettingsDialog(
    gameState: GameState,
    viewModel: GameViewModel,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = {
            Text(
                text = "SYSTEM CONTROLS",
                color = GoldPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Sound Effects Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (gameState.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = null,
                            tint = GoldPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Sound Effects", color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Taps & Claim notification alerts", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Switch(
                        checked = gameState.soundEnabled,
                        onCheckedChange = { viewModel.toggleSound() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GoldPrimary,
                            checkedTrackColor = GoldPrimary.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("toggle_sound")
                    )
                }

                // Vibration Haptics Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = GoldPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Vibration Haptics", color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Physical click feedback on tap", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Switch(
                        checked = gameState.vibrationEnabled,
                        onCheckedChange = { viewModel.toggleVibration() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GoldPrimary,
                            checkedTrackColor = GoldPrimary.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("toggle_vibration")
                    )
                }

                // Dark Mode Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (gameState.isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = GoldPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Dark Theme", color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Optimized high-prestige black canvas", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Switch(
                        checked = gameState.isDarkMode,
                        onCheckedChange = { viewModel.toggleDarkMode() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GoldPrimary,
                            checkedTrackColor = GoldPrimary.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = GoldPrimary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

// --- COMPONENT: OFFLINE INCOME DIALOG POPUP ---
@Composable
fun OfflineIncomeDialog(
    earned: Double,
    duration: Long,
    formatAmount: (Double) -> String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = {
            Text(
                "Welcome Back!",
                color = GoldPrimary,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = CashGreen,
                    modifier = Modifier.size(56.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                val durationText = when {
                    duration >= 3600 -> "${duration / 3600} hours, ${(duration % 3600) / 60} minutes"
                    duration >= 60 -> "${duration / 60} minutes"
                    else -> "$duration seconds"
                }

                Text(
                    text = "Your automated managers and real estate properties have been working hard for you during your $durationText of absence!",
                    color = TextWhite,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Total Cash Accumulated:",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                Text(
                    text = "₹${formatAmount(earned)}",
                    color = CashGreen,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collect_offline_earnings")
            ) {
                Text("COLLECT EARNINGS", fontWeight = FontWeight.Bold)
            }
        }
    )
}


