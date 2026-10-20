package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.DatabaseBackupManager
import com.example.data.local.GymAppDatabase
import com.example.data.local.LocalMembershipRepository
import com.example.ui.components.GymNavigationDrawerContent
import com.example.ui.screens.*
import com.example.ui.theme.InfotechGymErpTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InfotechGymErpTheme {
                val context = LocalContext.current
                val credentialManager = remember { CredentialManager.create(context) }
                val authViewModel: AuthViewModel = viewModel()
                val authUiState by authViewModel.uiState.collectAsState()

                if (authUiState.currentUser == null) {
                    AuthScreen(
                        authViewModel = authViewModel,
                        onAuthSuccess = { /* Signed in via Firebase Google Auth */ }
                    )
                } else {
                    val database = remember { GymAppDatabase.getDatabase(context) }
                    val localRepo = remember { LocalMembershipRepository(database.membershipDao()) }
                    val backupManager = remember { DatabaseBackupManager(database) }
                    val viewModel = remember {
                        GymViewModel(
                            localMembershipRepository = localRepo,
                            databaseBackupManager = backupManager
                        )
                    }
                    MainApp(
                        gymViewModel = viewModel,
                        authViewModel = authViewModel,
                        onSignOut = {
                            authViewModel.signOut(context, credentialManager)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    gymViewModel: GymViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    onSignOut: () -> Unit = {}
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentNav by gymViewModel.currentNav.collectAsState()
    val currentUser by gymViewModel.currentUser.collectAsState()
    val notificationMessage by gymViewModel.userNotification.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()

    // Handle toast/snackbar notifications
    LaunchedEffect(notificationMessage) {
        notificationMessage?.let {
            snackbarHostState.showSnackbar(it)
            gymViewModel.clearNotification()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            GymNavigationDrawerContent(
                currentUser = currentUser,
                sampleUsers = gymViewModel.repository.sampleUsers,
                currentNav = currentNav,
                onSelectNav = { dest -> gymViewModel.navigateTo(dest) },
                onSwitchUser = { user -> gymViewModel.switchRole(user) },
                onCloseDrawer = { scope.launch { drawerState.close() } },
                onSignOut = onSignOut
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = currentNav.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val staffLabel = authUiState.currentUser?.email ?: currentUser.name
                            Text(
                                text = "$staffLabel (${currentUser.role.label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("menu_drawer_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Open Navigation Menu")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { gymViewModel.navigateTo(GymNavDestination.BILLING) },
                            modifier = Modifier.testTag("topbar_billing_btn")
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = "Tax Invoices & WhatsApp Billing", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { gymViewModel.navigateTo(GymNavDestination.QR_SCANNER) },
                            modifier = Modifier.testTag("topbar_qr_scanner_btn")
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "QR Self Check-In", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { gymViewModel.navigateTo(GymNavDestination.AUDIO_TRANSCRIBE) },
                            modifier = Modifier.testTag("topbar_transcribe_audio_btn")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Transcribe Audio", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { gymViewModel.navigateTo(GymNavDestination.AI_ADVISOR) },
                            modifier = Modifier.testTag("topbar_ai_advisor_btn")
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = "AI Advisor", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { gymViewModel.navigateTo(GymNavDestination.MEMBER_PORTAL) },
                            modifier = Modifier.testTag("topbar_member_portal_btn")
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Member Portal")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                NavigationBar(modifier = Modifier.testTag("bottom_navigation")) {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                        label = { Text("Overview") },
                        selected = currentNav == GymNavDestination.DASHBOARD,
                        onClick = { gymViewModel.navigateTo(GymNavDestination.DASHBOARD) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                        label = { Text("Billing") },
                        selected = currentNav == GymNavDestination.BILLING,
                        onClick = { gymViewModel.navigateTo(GymNavDestination.BILLING) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.People, contentDescription = null) },
                        label = { Text("Members") },
                        selected = currentNav == GymNavDestination.MEMBERS,
                        onClick = { gymViewModel.navigateTo(GymNavDestination.MEMBERS) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Mic, contentDescription = null) },
                        label = { Text("Transcribe") },
                        selected = currentNav == GymNavDestination.AUDIO_TRANSCRIBE,
                        onClick = { gymViewModel.navigateTo(GymNavDestination.AUDIO_TRANSCRIBE) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                        label = { Text("AI Advisor") },
                        selected = currentNav == GymNavDestination.AI_ADVISOR,
                        onClick = { gymViewModel.navigateTo(GymNavDestination.AI_ADVISOR) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentNav) {
                    GymNavDestination.DASHBOARD -> DashboardScreen(
                        viewModel = gymViewModel,
                        onNavigate = { dest -> gymViewModel.navigateTo(dest) }
                    )
                    GymNavDestination.BILLING -> BillingScreen(viewModel = gymViewModel)
                    GymNavDestination.AUDIO_TRANSCRIBE -> TranscribeAudioScreen(
                        viewModel = gymViewModel,
                        onNavigateToAiAdvisor = { transcribedText ->
                            gymViewModel.navigateTo(GymNavDestination.AI_ADVISOR)
                            gymViewModel.askAiAssistant(transcribedText)
                        }
                    )
                    GymNavDestination.AI_ADVISOR -> AiAdvisorScreen(viewModel = gymViewModel)
                    GymNavDestination.MEMBERS -> MembersScreen(viewModel = gymViewModel)
                    GymNavDestination.ATTENDANCE -> AttendanceScreen(viewModel = gymViewModel)
                    GymNavDestination.CRM_LEADS -> CrmLeadsScreen(viewModel = gymViewModel)
                    GymNavDestination.CLASSES -> ClassesTrainersScreen(viewModel = gymViewModel)
                    GymNavDestination.OPERATIONS -> OperationsScreen(viewModel = gymViewModel)
                    GymNavDestination.MEMBER_PORTAL -> MemberPortalScreen(viewModel = gymViewModel)
                    GymNavDestination.QR_SCANNER -> QrCheckInScannerScreen(
                        viewModel = gymViewModel,
                        onNavigateBack = { gymViewModel.navigateTo(GymNavDestination.DASHBOARD) }
                    )
                    GymNavDestination.SAAS_ADMIN -> SaasAdminScreen(viewModel = gymViewModel)
                    GymNavDestination.SAAS_BILLING -> SaasBillingScreen(viewModel = gymViewModel)
                    GymNavDestination.ONBOARDING -> GymOwnerOnboardingScreen(
                        viewModel = gymViewModel,
                        onOnboardingCompleted = { gymViewModel.navigateTo(GymNavDestination.DASHBOARD) }
                    )
                }
            }
        }
    }
}
