package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.FirebaseAiRepository
import com.example.data.firebase.CloudSyncRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.configureAppCheck
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.FarmRepository
import com.example.ui.screens.DailyEntryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FarmAiBottomSheet
import com.example.ui.screens.KhataAndOpsScreen
import com.example.ui.screens.MpinLockScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsAndMoreScreen
import com.example.ui.theme.AndaMitraTheme
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.FarmViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(val index: Int, val icon: ImageVector) {
    DASHBOARD(0, Icons.Default.Home),
    DAILY_ENTRY(1, Icons.Default.AddCircle),
    REPORTS(2, Icons.Default.BarChart),
    KHATA(3, Icons.AutoMirrored.Filled.ReceiptLong),
    MORE(4, Icons.Default.MoreHoriz)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any UI or ViewModel creation
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            AndaMitraTheme {
                AndaMitraRoot()
            }
        }
    }
}

@Composable
fun AndaMitraRoot() {
    val viewModel: FarmViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val auth = Firebase.auth
                FarmViewModel(
                    prefsManager = PreferencesManager(app),
                    repository = FarmRepository(AppDatabase.getInstance(app).farmDao()),
                    cloudSync = CloudSyncRepository(db, auth),
                    aiRepository = FirebaseAiRepository(),
                    auth = auth
                )
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    LaunchedEffect(state.prefsLoaded, state.prefs.googleLinked) {
        if (state.prefsLoaded && state.prefs.googleLinked) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { viewModel.syncNow() },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (!state.prefsLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = EmeraldPrimary)
        }
        return
    }

    if (!state.prefs.onboardingCompleted) {
        OnboardingFlowScreen(
            currentLanguage = state.prefs.language,
            strings = state.strings,
            onSelectLanguage = viewModel::setLanguage,
            onSaveFarmProfile = viewModel::setFarmProfile,
            onGoogleSignInSuccess = { user, farm, owner ->
                viewModel.onGoogleSignInCompleted(user, farm, owner)
            },
            onCompleteWithMpin = viewModel::completeOnboardingWithMpin
        )
        return
    }

    if (state.isLocked) {
        MpinLockScreen(
            farmName = state.prefs.farmName,
            strings = state.strings,
            onVerifyMpin = viewModel::verifyMpin
        )
        return
    }

    var currentTab by remember { mutableIntStateOf(MainTab.DASHBOARD.index) }
    var khataInitialSubTab by remember { mutableIntStateOf(0) }
    var showFarmAiSheet by remember { mutableStateOf(false) }

    if (currentTab != MainTab.DASHBOARD.index) {
        BackHandler { currentTab = MainTab.DASHBOARD.index }
    }

    if (showFarmAiSheet) {
        FarmAiBottomSheet(
            state = state,
            onDismiss = { showFarmAiSheet = false },
            onSendOfflineQuery = viewModel::sendLiveDataOrQuickLogQuery,
            onConfirmQuickLog = viewModel::confirmParsedQuickLog,
            onSendAdvisoryQuery = viewModel::sendPoultryAdvisoryQuery
        )
    }

    val strings = state.strings
    val labels = listOf(
        strings.tabDashboard,
        strings.tabDailyEntry,
        strings.tabReports,
        strings.tabKhata,
        strings.tabMore
    )

    val screenContent: @Composable () -> Unit = {
        when (currentTab) {
            MainTab.DASHBOARD.index -> DashboardScreen(
                state = state,
                onSelectShed = viewModel::selectShedFilter,
                onAddShed = viewModel::addShed,
                onLoadDemoFarm = viewModel::loadDemoFarm,
                onNavigateToGodam = {
                    khataInitialSubTab = 1
                    currentTab = MainTab.KHATA.index
                },
                onNavigateToVaccines = { currentTab = MainTab.MORE.index },
                onLockApp = viewModel::lockAppNow
            )

            MainTab.DAILY_ENTRY.index -> DailyEntryScreen(
                state = state,
                onSaveDailyLog = viewModel::saveDailyLog,
                onDeleteLog = viewModel::deleteDailyLog,
                onAddShed = viewModel::addShed,
                onLoadDemoFarm = viewModel::loadDemoFarm
            )

            MainTab.REPORTS.index -> ReportsScreen(
                state = state,
                onSelectShed = viewModel::selectShedFilter
            )

            MainTab.KHATA.index -> KhataAndOpsScreen(
                state = state,
                initialSubTab = khataInitialSubTab,
                onRecordSale = viewModel::recordEggSale,
                onDeleteSale = viewModel::deleteSale,
                onRecordTraderPayment = viewModel::recordTraderPayment,
                onAddFeedStock = viewModel::addFeedStockManually,
                onRecordExpense = viewModel::recordExpense,
                onDeleteExpense = viewModel::deleteExpense
            )

            MainTab.MORE.index -> SettingsAndMoreScreen(
                state = state,
                onSelectLanguage = viewModel::setLanguage,
                onAddShed = viewModel::addShed,
                onDeleteShed = viewModel::deleteShed,
                onToggleVaccineDone = viewModel::toggleVaccinationDone,
                onAddCustomVaccine = viewModel::addCustomVaccination,
                onUpdateMpin = viewModel::updateMpin,
                onLockAppNow = viewModel::lockAppNow,
                onGenerateJsonBackup = viewModel::generateJsonBackup,
                onGenerateCsvBackup = viewModel::generateCsvBackup,
                onSaveOptionalGeminiKeyNote = viewModel::saveOptionalGeminiKeyNote,
                onGoogleSignInSuccess = { user -> viewModel.onGoogleSignInCompleted(user) },
                onGoogleSignOutSuccess = viewModel::onGoogleSignedOut,
                onSyncNow = viewModel::syncNow
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = Color.White
                ) {
                    MainTab.entries.forEachIndexed { idx, tab ->
                        NavigationRailItem(
                            selected = currentTab == idx,
                            onClick = {
                                if (idx == MainTab.KHATA.index) khataInitialSubTab = 0
                                currentTab = idx
                            },
                            icon = { Icon(tab.icon, contentDescription = labels[idx]) },
                            label = {
                                Text(
                                    text = labels[idx],
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = EmeraldPrimary,
                                selectedTextColor = EmeraldPrimary,
                                indicatorColor = EmeraldLight
                            ),
                            modifier = Modifier.testTag("nav_tab_$idx")
                        )
                    }
                }
                Scaffold(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    floatingActionButton = {
                        ExtendedFloatingActionButton(
                            onClick = { showFarmAiSheet = true },
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                            icon = { Icon(Icons.Default.SmartToy, contentDescription = strings.farmAiFab) },
                            text = { Text(strings.farmAiFab) },
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .testTag("fab_farm_ai")
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                            screenContent()
                        }
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { showFarmAiSheet = true },
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Default.SmartToy, contentDescription = strings.farmAiFab) },
                        text = { Text(strings.farmAiFab) },
                        modifier = Modifier.testTag("fab_farm_ai")
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 3.dp
                    ) {
                        MainTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = currentTab == idx,
                                onClick = {
                                    if (idx == MainTab.KHATA.index) khataInitialSubTab = 0
                                    currentTab = idx
                                },
                                icon = { Icon(tab.icon, contentDescription = labels[idx]) },
                                label = {
                                    Text(
                                        text = labels[idx],
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldLight
                                ),
                                modifier = Modifier.testTag("nav_tab_$idx")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    screenContent()
                }
            }
        }
    }
}
