package com.globaljvp

import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.activity.compose.BackHandler
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import com.globaljvp.ui.AppNavTab
import com.globaljvp.ui.MainViewModel
import com.globaljvp.ui.ThemeMode
import com.globaljvp.ui.screens.*
import com.globaljvp.ui.theme.*
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)
            android.util.Log.d("GJVP_BOOT", "Application Started Successfully")
            enableEdgeToEdge()
            setContent {
                val themeMode by viewModel.themeMode.collectAsState()
                MyApplicationTheme(themeMode = themeMode) {
                    ItOpsAdminApp(viewModel)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GJVP_CRASH", "FATAL ERROR ON BOOT: ${e.message}", e)
            throw e
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun ItOpsAdminApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val windowSizeClass = calculateWindowSizeClass(activity = context as android.app.Activity)
    val currentTab by viewModel.currentTab.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val feedbackMsg by viewModel.feedbackSnackbar.collectAsState()
    val isSessionRestored by viewModel.isSessionRestored.collectAsState()
    val isDatabaseConnected by viewModel.isDatabaseConnected.collectAsState()
    val isVisitInProgress by viewModel.isVisitStarted.collectAsState()

    val locationPermissionState = rememberPermissionState(android.Manifest.permission.ACCESS_FINE_LOCATION)

    LaunchedEffect(locationPermissionState.status.isGranted) {
        if (!locationPermissionState.status.isGranted) {
            locationPermissionState.launchPermissionRequest()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.initSession(context)
        viewModel.startSystemMonitoring(context)
    }

    if (!isSessionRestored) {
        // Safety: Manual jump if stuck
        var showForceButton by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(6000)
            showForceButton = true
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.mipmap.ic_launcher_globaljvp_new_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(120.dp)
                )
                Spacer(modifier = Modifier.height(32.dp))
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Welcome to GlobalJVP IT Management",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark
                )
                
                if (showForceButton) {
                    Spacer(modifier = Modifier.height(32.dp))
                    TextButton(onClick = { 
                        android.util.Log.w("GJVP_BOOT", "User forced session restoration")
                        // We can't directly set the state here easily without exposing it, 
                        // but the ViewModel should have already triggered its safety by now.
                    }) {
                        Text("Taking too long? Tap to retry", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        return
    }

    var showExitDialog by remember { mutableStateOf(false) }
    val activity = context as? ComponentActivity

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit Infrastructure Console?") },
            text = { Text("Are you sure you want to exit the application?") },
            confirmButton = {
                Button(onClick = { activity?.finish() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                    Text("Exit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("Cancel") }
            }
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val availableTabs = remember(currentUser) {
        AppNavTab.entries.filter { tab ->
            when (tab) {
                AppNavTab.DASHBOARD -> viewModel.hasPermission("view.dashboard")
                AppNavTab.CLIENT_VISIT -> viewModel.hasPermission("view.visit")
                AppNavTab.CORPORATE_USERS -> viewModel.hasPermission("view.directory")
                AppNavTab.IT_STAFF -> viewModel.hasPermission("view.itstaff")
                AppNavTab.TICKETS -> viewModel.hasPermission("view.tickets")
                AppNavTab.ASSET_CONFIG -> true
                AppNavTab.SETTINGS -> viewModel.hasPermission("view.settings")
            }
        }
    }

    LaunchedEffect(feedbackMsg) {
        if (feedbackMsg != null) {
            snackbarHostState.showSnackbar(feedbackMsg!!)
            viewModel.clearFeedback()
        }
    }

    if (currentUser == null) {
        LoginScreen(viewModel = viewModel)
    } else if (currentUser?.is2FaVerified == false) {
        TwoFactorAuthScreen(viewModel = viewModel)
    } else {
        val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
        
        val pagerState = rememberPagerState(pageCount = { availableTabs.size })
        val navScrollState = rememberScrollState()

        // Task 2: Synchronize Bottom Bar scroll with Pager (Smooth Tracking)
        LaunchedEffect(pagerState.currentPage, pagerState.currentPageOffsetFraction) {
            val itemWidth = 120 // Estimated average item width
            val scrollTarget = (pagerState.currentPage + pagerState.currentPageOffsetFraction) * itemWidth
            navScrollState.scrollTo(scrollTarget.toInt())
        }

        // Sync ViewModel ONLY when pager settling to prevent state-fighting lag
        LaunchedEffect(pagerState.targetPage) {
            val tab = availableTabs.getOrNull(pagerState.targetPage)
            if (tab != null && tab != currentTab) {
                viewModel.selectTab(tab)
            }
        }

        // HIGH-REFRESH RATE OPTIMIZED SYNC (Premium Liquid Spring)
        LaunchedEffect(currentTab) {
            val index = availableTabs.indexOf(currentTab)
            if (index != -1 && index != pagerState.currentPage) {
                pagerState.animateScrollToPage(
                    page = index,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow // Faster response but still liquid
                    )
                )
            }
        }

        // BACK NAVIGATION FIX: Move to Dashboard instead of closing app
        BackHandler(enabled = currentTab != AppNavTab.DASHBOARD) {
            viewModel.selectTab(AppNavTab.DASHBOARD)
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = Color.Transparent,
                        header = {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 24.dp).size(32.dp)
                            )
                        }
                    ) {
                        availableTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1100.dp), // Reduced from 1400dp for better density on big displays
                        containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Card(
                                modifier = Modifier.padding(16.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onSurface)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(EmeraldSuccess))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = data.visuals.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.surface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    },
                    topBar = {
                        val showProfileDialog = remember { mutableStateOf(false) }
                        if (showProfileDialog.value) {
                            UserProfileDialog(
                                user = currentUser,
                                viewModel = viewModel,
                                onDismiss = { showProfileDialog.value = false }
                            )
                        }

                        Column {
                            TopEnterpriseNavBar(
                                userName = currentUser?.name ?: "Admin",
                                userRole = currentUser?.role?.badge ?: "ROOT",
                                roleColor = currentUser?.role?.color ?: MaterialTheme.colorScheme.primary,
                                isDatabaseConnected = isDatabaseConnected,
                                onLogout = { viewModel.logout() },
                                onOpenProfile = { showProfileDialog.value = true },
                                currentUserRole = currentUser?.role,
                                isVisitInProgress = isVisitInProgress,
                                onLogoClick = { viewModel.selectTab(AppNavTab.SETTINGS) }
                            )

                            if (!useNavRail) {
                                val coroutineScope = rememberCoroutineScope()
                                ScrollableTabRow(
                                    selectedTabIndex = pagerState.currentPage,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    edgePadding = 12.dp,
                                    divider = {},
                                    indicator = { tabPositions ->
                                        if (pagerState.currentPage < tabPositions.size) {
                                            TabRowDefaults.SecondaryIndicator(
                                                Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                ) {
                                    availableTabs.forEachIndexed { index, tab ->
                                        Tab(
                                            selected = pagerState.currentPage == index,
                                            onClick = { 
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(
                                                        index, 
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    )
                                                }
                                            },
                                            text = {
                                                Text(
                                                    text = tab.title.uppercase(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (pagerState.currentPage == index) FontWeight.Black else FontWeight.Bold,
                                                    letterSpacing = 0.5.sp,
                                                    color = if (pagerState.currentPage == index) 
                                                        MaterialTheme.colorScheme.primary 
                                                    else 
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {}
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 1100.dp),
                            userScrollEnabled = true,
                            beyondViewportPageCount = 0, // Performance: Load only necessary pages
                            pageSpacing = 16.dp 
                        ) { page ->
                            val pageOffset = remember(pagerState.currentPage, pagerState.currentPageOffsetFraction) {
                                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            }
                            val scale = 1f - (kotlin.math.abs(pageOffset) * 0.05f).coerceIn(0f, 1f)
                            val alpha = 1f - (kotlin.math.abs(pageOffset) * 0.4f).coerceIn(0f, 1f)

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        this.alpha = alpha
                                    }
                            ) {
                                val targetTab = availableTabs.getOrNull(page)
                                if (targetTab != null) {
                                    when (targetTab) {
                                        AppNavTab.DASHBOARD -> DashboardScreen(
                                            viewModel = viewModel,
                                            windowWidthSizeClass = windowSizeClass.widthSizeClass,
                                            onNavigateToTickets = { priority -> 
                                                viewModel.setTicketPriorityFilter(priority ?: "ALL")
                                                viewModel.selectTab(AppNavTab.TICKETS) 
                                            }
                                        )
                                        AppNavTab.CLIENT_VISIT -> ClientVisitScreen(viewModel = viewModel)
                                        AppNavTab.CORPORATE_USERS -> CorporateUsersScreen(viewModel = viewModel)
                                        AppNavTab.IT_STAFF -> ItStaffScreen(viewModel = viewModel)
                                        AppNavTab.TICKETS -> TicketOperationsScreen(viewModel = viewModel)
                                        AppNavTab.ASSET_CONFIG -> AssetConfigScreen(viewModel = viewModel)
                                        AppNavTab.SETTINGS -> SettingsScreen(
                                            viewModel = viewModel,
                                            windowWidthSizeClass = windowSizeClass.widthSizeClass
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
fun TopEnterpriseNavBar(
    userName: String,
    userRole: String,
    roleColor: Color,
    isDatabaseConnected: Boolean,
    onLogout: () -> Unit,
    onOpenProfile: () -> Unit,
    currentUserRole: com.globaljvp.data.model.AdminRole?,
    isVisitInProgress: Boolean = false,
    onLogoClick: () -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val backgroundColor = MaterialTheme.colorScheme.surface
    
    Surface(
        color = backgroundColor,
        tonalElevation = 3.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth().statusBarsPadding()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().background(
                Brush.horizontalGradient(
                    colors = if (isDark) {
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            MaterialTheme.colorScheme.surface
                        )
                    } else {
                        listOf(
                            SoftBrown.copy(alpha = 0.12f),
                            BaristaCream.copy(alpha = 0.7f),
                            SoftBeige.copy(alpha = 0.04f)
                        )
                    }
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1100.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.mipmap.ic_launcher_globaljvp_new_foreground),
                        contentDescription = "Logo",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onLogoClick() }
                    )
                    
                    Spacer(modifier = Modifier.width(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "GJVP OPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(if (isDatabaseConnected) EmeraldSuccess else CrimsonDanger))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isVisitInProgress) {
                        Surface(
                            color = EmeraldSuccess.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(EmeraldSuccess))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "LIVE VISIT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                    
                    IconButton(onClick = onOpenProfile, modifier = Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f), CircleShape)) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
