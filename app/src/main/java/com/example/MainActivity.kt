package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.TradeCalculator
import com.example.data.TradeRepository
import com.example.ui.components.PostTradePromptDialog
import com.example.ui.components.TradeDetailDialog
import com.example.ui.components.TradeEntryScreen
import com.example.ui.screens.AnalyticsTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.JournalTab
import com.example.ui.screens.ReportsTab
import com.example.ui.theme.AurumLedgerTheme
import com.example.ui.theme.LocalAurumColors
import com.example.ui.viewmodel.JournalTabRoute
import com.example.ui.viewmodel.JournalViewModel
import com.example.ui.viewmodel.TradesUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            AurumLedgerTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val traderName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email
            ?: "Aurum Trader"
        key(uid) {
            AuthenticatedJournalWorkspace(
                currentUserId = uid,
                traderName = traderName
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedJournalWorkspace(
    currentUserId: String,
    traderName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val aurum = LocalAurumColors.current

    val viewModel: JournalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JournalViewModel(TradeRepository(db), currentUserId)
            }
        }
    )

    val tradesState by viewModel.tradesState.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSignOutDialog by remember { mutableStateOf(false) }

    // Return to primary Journal tab on system back when on secondary tabs
    BackHandler(enabled = screenState.activeTab != JournalTabRoute.JOURNAL && !screenState.isTradeFormVisible) {
        viewModel.selectTab(JournalTabRoute.JOURNAL)
    }

    LaunchedEffect(screenState.snackbarMessage) {
        screenState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val allTrades = (tradesState as? TradesUiState.Success)?.trades.orEmpty()
    val monthTrades = remember(allTrades, screenState.selectedMonthKey) {
        allTrades.filter { it.tradeMonth == screenState.selectedMonthKey }
    }
    val filteredMonthTrades = remember(monthTrades, screenState.selectedCategoryFilter) {
        val cat = screenState.selectedCategoryFilter
        if (cat == null) monthTrades else monthTrades.filter { it.categoryEnum == cat }
    }
    val monthStats = remember(screenState.selectedMonthKey, monthTrades) {
        TradeCalculator.computeMonthlyStats(screenState.selectedMonthKey, monthTrades)
    }
    val availableMonthKeys = remember(allTrades, screenState.selectedMonthKey) {
        (allTrades.map { it.tradeMonth } + screenState.selectedMonthKey)
            .filter { it.length == 7 }
            .distinct()
            .sortedDescending()
    }

    if (screenState.isTradeFormVisible) {
        TradeEntryScreen(
            editingTrade = screenState.editingTrade,
            onDismiss = { viewModel.closeTradeForm() },
            onContinueToReview = { review -> viewModel.proceedToPostTradeReview(review) }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            actionColor = aurum.goldAccent
                        )
                    }
                },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_app_icon_foreground_1795938498631),
                                    contentDescription = stringResource(R.string.cd_brand_logo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column {
                                    Text(
                                        text = "AURUM LEDGER",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            letterSpacing = 1.8.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = aurum.goldBright
                                    )
                                    Text(
                                        text = traderName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showSignOutDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                },
                floatingActionButton = {
                    if (screenState.activeTab != JournalTabRoute.REPORTS) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.openNewTradeForm() },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("add_trade_fab"),
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.cd_add_trade)
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.action_log_trade),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            JournalTabRoute.entries.forEach { tab ->
                                val selected = screenState.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel(tab),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = aurum.goldBright,
                                        selectedTextColor = aurum.goldBright,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            JournalTabRoute.entries.forEach { tab ->
                                val selected = screenState.activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = aurum.goldBright,
                                        selectedTextColor = aurum.goldBright,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (val state = tradesState) {
                            is TradesUiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(color = aurum.goldAccent)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Loading your trading journal...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            is TradesUiState.Error -> {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    color = aurum.lossContainer,
                                    border = BorderStroke(1.dp, aurum.loss.copy(alpha = 0.6f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Sync Interrupted",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            is TradesUiState.Success -> {
                                when (screenState.activeTab) {
                                    JournalTabRoute.JOURNAL -> JournalTab(
                                        selectedMonthKey = screenState.selectedMonthKey,
                                        monthStats = monthStats,
                                        filteredTrades = filteredMonthTrades,
                                        selectedCategory = screenState.selectedCategoryFilter,
                                        onPrevMonth = { viewModel.shiftMonth(-1) },
                                        onNextMonth = { viewModel.shiftMonth(1) },
                                        onSelectCategory = { viewModel.selectCategoryFilter(it) },
                                        onTradeClick = { viewModel.inspectTrade(it) },
                                        onAddTradeClick = { viewModel.openNewTradeForm() },
                                        onOpenMonthlyPdf = { viewModel.selectTab(JournalTabRoute.REPORTS) }
                                    )

                                    JournalTabRoute.ANALYTICS -> AnalyticsTab(
                                        selectedMonthKey = screenState.selectedMonthKey,
                                        stats = monthStats,
                                        onPrevMonth = { viewModel.shiftMonth(-1) },
                                        onNextMonth = { viewModel.shiftMonth(1) }
                                    )

                                    JournalTabRoute.REPORTS -> ReportsTab(
                                        selectedMonthKey = screenState.selectedMonthKey,
                                        availableMonthKeys = availableMonthKeys,
                                        monthTrades = monthTrades,
                                        monthStats = monthStats,
                                        traderName = traderName,
                                        generatedReports = screenState.generatedReports,
                                        onSelectMonth = { viewModel.selectMonth(it) },
                                        onPrevMonth = { viewModel.shiftMonth(-1) },
                                        onNextMonth = { viewModel.shiftMonth(1) },
                                        onReportGenerated = { viewModel.recordGeneratedReport(it) },
                                        onShowMessage = { viewModel.showMessage(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Post-Trade Outcome & Duration Prompt (fires automatically after every trade entry)
    screenState.pendingReview?.let { review ->
        PostTradePromptDialog(
            review = review,
            isSaving = screenState.isSaving,
            onDismiss = { viewModel.dismissPostTradeReview() },
            onConfirm = { outcome, durationMinutes, notes ->
                viewModel.confirmAndSaveTrade(
                    review = review,
                    confirmedOutcome = outcome,
                    durationMinutes = durationMinutes,
                    notes = notes
                )
            }
        )
    }

    // Trade Detail Inspection Dialog
    screenState.inspectedTrade?.let { trade ->
        TradeDetailDialog(
            trade = trade,
            onDismiss = { viewModel.closeInspectedTrade() },
            onEdit = { viewModel.openEditTradeForm(trade) },
            onUpdateReview = { viewModel.openQuickOutcomeReview(trade) },
            onDelete = { viewModel.deleteTrade(trade) }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Sign Out of Aurum Ledger?") },
            text = {
                Text(
                    "Your trading journal remains safely stored in your Google account cloud vault.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        signOutUser(credentialManager, scope)
                    }
                ) {
                    Text(stringResource(R.string.action_sign_out), color = aurum.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun tabIcon(tab: JournalTabRoute, selected: Boolean) = when (tab) {
    JournalTabRoute.JOURNAL -> if (selected) Icons.Filled.Book else Icons.Outlined.Book
    JournalTabRoute.ANALYTICS -> if (selected) Icons.Filled.Assessment else Icons.Outlined.Assessment
    JournalTabRoute.REPORTS -> if (selected) Icons.Filled.PictureAsPdf else Icons.Outlined.PictureAsPdf
}

@Composable
private fun tabLabel(tab: JournalTabRoute): String = when (tab) {
    JournalTabRoute.JOURNAL -> stringResource(R.string.nav_journal)
    JournalTabRoute.ANALYTICS -> stringResource(R.string.nav_analytics)
    JournalTabRoute.REPORTS -> stringResource(R.string.nav_reports)
}
