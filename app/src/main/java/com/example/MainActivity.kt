package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChildFriendly
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.BirthRecord
import com.example.data.FarmLog
import com.example.data.FarmLogType
import com.example.data.FarmRepository
import com.example.data.FarmTransaction
import com.example.data.FeedItem
import com.example.data.HealthSchedule
import com.example.data.Rabbit
import com.example.data.TxType
import com.example.data.UiState
import com.example.ui.FarmEvent
import com.example.ui.FarmSnapshot
import com.example.ui.FarmViewModel
import com.example.ui.screens.AccountSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BirthFormSheet
import com.example.ui.screens.BirthsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FarmLogFormSheet
import com.example.ui.screens.FarmSettingsSheet
import com.example.ui.screens.FeedFormSheet
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HealthFeedScreen
import com.example.ui.screens.HerdScreen
import com.example.ui.screens.RabbitFormSheet
import com.example.ui.screens.ScheduleFormSheet
import com.example.ui.screens.TransactionFormSheet
import com.example.ui.theme.RabbitFarmTheme
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            RabbitFarmTheme {
                AppRoot()
            }
        }
    }
}

private data class FarmNavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val FARM_TABS = listOf(
    FarmNavTab(0, "الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home),
    FarmNavTab(1, "القطيع", Icons.Rounded.Pets, Icons.Outlined.Pets),
    FarmNavTab(2, "الولادات", Icons.Rounded.ChildFriendly, Icons.Outlined.ChildFriendly),
    FarmNavTab(3, "العناية", Icons.Rounded.MedicalServices, Icons.Outlined.MedicalServices),
    FarmNavTab(4, "المالية", Icons.Rounded.Payments, Icons.Outlined.Payments)
)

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
        key(user.uid) {
            val viewModel: FarmViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        FarmViewModel(FarmRepository(db), user.uid)
                    }
                }
            )
            FarmMainScaffold(
                viewModel = viewModel,
                userName = user.displayName ?: "",
                userEmail = user.email ?: ""
            )
        }
    }
}

private sealed interface ActiveSheet {
    data class RabbitEdit(val rabbit: Rabbit?) : ActiveSheet
    data class BirthEdit(val birth: BirthRecord?) : ActiveSheet
    data class FeedEdit(val feed: FeedItem?) : ActiveSheet
    data class ScheduleEdit(val schedule: HealthSchedule?, val defaultDateMs: Long? = null) : ActiveSheet
    data class TxEdit(val tx: FarmTransaction?, val defaultType: TxType = TxType.SALE) : ActiveSheet
    data class LogEdit(val log: FarmLog?, val defaultType: FarmLogType = FarmLogType.CLIMATE) : ActiveSheet
    data object Settings : ActiveSheet
    data object Account : ActiveSheet
}

@Composable
private fun FarmMainScaffold(
    viewModel: FarmViewModel,
    userName: String,
    userEmail: String
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var careSection by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }

    val snapshotData = (uiState as? UiState.Success)?.data ?: FarmSnapshot()
    val alertsCount = snapshotData.alerts.size

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val alerts = snapshotData.alerts
            val body = if (alerts.isEmpty()) "لا توجد تنبيهات عاجلة اليوم. مزرعتك بخير!"
            else alerts.take(3).joinToString(" • ") { it.title }
            NotificationHelper.sendAlertsSummary(context, "تنبيهات مزرعة الأرانب (${alerts.size})", body)
            scope.launch { snackbarHostState.showSnackbar("تم إرسال ملخص التنبيهات") }
        } else {
            scope.launch { snackbarHostState.showSnackbar("يرجى السماح بالإشعارات لتصلك تنبيهات التطعيم") }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is FarmEvent.Message) {
                snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        FARM_TABS.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab.index },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.index == 0 && alertsCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$alertsCount") } }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = selectedTab != 0,
                    enter = scaleIn(tween(220)) + fadeIn(tween(180)),
                    exit = scaleOut(tween(160)) + fadeOut(tween(140))
                ) {
                    FloatingActionButton(
                        onClick = {
                            activeSheet = when (selectedTab) {
                                1 -> ActiveSheet.RabbitEdit(null)
                                2 -> ActiveSheet.BirthEdit(null)
                                3 -> when (careSection) {
                                    0 -> ActiveSheet.ScheduleEdit(null)
                                    1 -> ActiveSheet.FeedEdit(null)
                                    else -> ActiveSheet.LogEdit(null, FarmLogType.CLIMATE)
                                }
                                else -> ActiveSheet.TxEdit(null, TxType.SALE)
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("primary_add_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة")
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        FARM_TABS.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab.index },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.index == 0 && alertsCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$alertsCount") } }) {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "جارٍ تحميل بيانات المزرعة...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { activeSheet = ActiveSheet.Account },
                                    modifier = Modifier.padding(top = 16.dp)
                                ) {
                                    Text("إدارة الحساب")
                                }
                            }
                        }
                        is UiState.Success -> {
                            val data = state.data
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    val forward = targetState > initialState
                                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) {
                                        if (forward) -it / 10 else it / 10
                                    }).togetherWith(
                                        fadeOut(tween(170)) + slideOutHorizontally(tween(200)) {
                                            if (forward) it / 12 else -it / 12
                                        }
                                    )
                                },
                                label = "main_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    0 -> DashboardScreen(
                                        snapshot = data,
                                        userName = userName,
                                        onNavigateTab = { selectedTab = it },
                                        onQuickAddBirth = { activeSheet = ActiveSheet.BirthEdit(null) },
                                        onQuickAddSchedule = { activeSheet = ActiveSheet.ScheduleEdit(null) },
                                        onQuickAddSale = { activeSheet = ActiveSheet.TxEdit(null, TxType.SALE) },
                                        onQuickAddClimate = { activeSheet = ActiveSheet.LogEdit(null, FarmLogType.CLIMATE) },
                                        onOpenSettings = { activeSheet = ActiveSheet.Settings },
                                        onOpenAccount = { activeSheet = ActiveSheet.Account }
                                    )
                                    1 -> HerdScreen(
                                        rabbits = data.rabbits,
                                        onAddRabbit = { activeSheet = ActiveSheet.RabbitEdit(null) },
                                        onEditRabbit = { activeSheet = ActiveSheet.RabbitEdit(it) },
                                        onDeleteRabbit = viewModel::deleteRabbit
                                    )
                                    2 -> BirthsScreen(
                                        births = data.births,
                                        settings = data.settings,
                                        onAddBirth = { activeSheet = ActiveSheet.BirthEdit(null) },
                                        onEditBirth = { activeSheet = ActiveSheet.BirthEdit(it) },
                                        onUpdateStage = viewModel::updateBirthStage,
                                        onDeleteBirth = viewModel::deleteBirth
                                    )
                                    3 -> HealthFeedScreen(
                                        selectedSection = careSection,
                                        onSectionChange = { careSection = it },
                                        schedules = data.schedules,
                                        feeds = data.feeds,
                                        logs = data.logs,
                                        onAddSchedule = { activeSheet = ActiveSheet.ScheduleEdit(null) },
                                        onAddScheduleForDate = { dayMs -> activeSheet = ActiveSheet.ScheduleEdit(null, dayMs) },
                                        onEditSchedule = { activeSheet = ActiveSheet.ScheduleEdit(it) },
                                        onCompleteSchedule = viewModel::completeHealthSchedule,
                                        onDeleteSchedule = viewModel::deleteHealthSchedule,
                                        onAddFeed = { activeSheet = ActiveSheet.FeedEdit(null) },
                                        onEditFeed = { activeSheet = ActiveSheet.FeedEdit(it) },
                                        onAdjustFeedStock = viewModel::adjustFeedStock,
                                        onDeleteFeed = viewModel::deleteFeed,
                                        onAddLog = { activeSheet = ActiveSheet.LogEdit(null, FarmLogType.CLIMATE) },
                                        onEditLog = { activeSheet = ActiveSheet.LogEdit(it) },
                                        onDeleteLog = viewModel::deleteFarmLog
                                    )
                                    4 -> FinanceScreen(
                                        transactions = data.transactions,
                                        onAddTransaction = { activeSheet = ActiveSheet.TxEdit(null, TxType.SALE) },
                                        onEditTransaction = { activeSheet = ActiveSheet.TxEdit(it) },
                                        onMarkPaid = viewModel::markTransactionPaid,
                                        onDeleteTransaction = viewModel::deleteTransaction
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Active ModalBottomSheet
    when (val sheet = activeSheet) {
        is ActiveSheet.RabbitEdit -> RabbitFormSheet(
            initial = sheet.rabbit,
            onDismiss = { activeSheet = null },
            onSave = {
                viewModel.saveRabbit(it)
                activeSheet = null
            }
        )
        is ActiveSheet.BirthEdit -> BirthFormSheet(
            initial = sheet.birth,
            rabbits = snapshotData.rabbits,
            births = snapshotData.births,
            settings = snapshotData.settings,
            onDismiss = { activeSheet = null },
            onSave = {
                viewModel.saveBirth(it, snapshotData.settings)
                activeSheet = null
            }
        )
        is ActiveSheet.FeedEdit -> FeedFormSheet(
            initial = sheet.feed,
            onDismiss = { activeSheet = null },
            onSave = {
                viewModel.saveFeed(it)
                activeSheet = null
            }
        )
        is ActiveSheet.ScheduleEdit -> ScheduleFormSheet(
            initial = sheet.schedule,
            defaultDateMs = sheet.defaultDateMs,
            onDismiss = { activeSheet = null },
            onSave = {
                viewModel.saveHealthSchedule(it)
                activeSheet = null
            }
        )
        is ActiveSheet.TxEdit -> TransactionFormSheet(
            initial = sheet.tx,
            defaultType = sheet.defaultType,
            onDismiss = { activeSheet = null },
            onSave = {
                viewModel.saveTransaction(it)
                activeSheet = null
            }
        )
        is ActiveSheet.LogEdit -> FarmLogFormSheet(
            initial = sheet.log,
            defaultType = sheet.defaultType,
            onDismiss = { activeSheet = null },
            onSave = {
                viewModel.saveFarmLog(it)
                activeSheet = null
            }
        )
        ActiveSheet.Settings -> FarmSettingsSheet(
            initial = snapshotData.settings,
            onDismiss = { activeSheet = null },
            onSave = {
                viewModel.saveFarmSettings(it)
                activeSheet = null
            }
        )
        ActiveSheet.Account -> AccountSheet(
            displayName = userName,
            email = userEmail,
            alertsCount = alertsCount,
            onSendNotification = {
                activeSheet = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val alerts = snapshotData.alerts
                    val body = if (alerts.isEmpty()) "لا توجد تنبيهات عاجلة اليوم. مزرعتك بخير!"
                    else alerts.take(3).joinToString(" • ") { it.title }
                    NotificationHelper.sendAlertsSummary(context, "تنبيهات مزرعة الأرانب (${alerts.size})", body)
                    scope.launch { snackbarHostState.showSnackbar("تم إرسال ملخص التنبيهات") }
                }
            },
            onSignOut = {
                activeSheet = null
                signOutUser(credentialManager, scope)
            },
            onDismiss = { activeSheet = null }
        )
        null -> Unit
    }
}
