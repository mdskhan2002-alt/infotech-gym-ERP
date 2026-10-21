package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.DatabaseBackupManager
import com.example.data.local.GymAppDatabase
import com.example.data.local.LocalMembershipRepository
import com.example.ui.components.GymNavigationDrawerContent
import com.example.ui.navigation.GymNavGraph
import com.example.ui.navigation.navigateToDestination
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
                    val factory = remember(context) { com.example.ui.GymViewModelFactory.provideFactory(context) }
                    val viewModel: GymViewModel = viewModel(factory = factory)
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
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentNav = remember(currentRoute) {
        GymNavDestination.fromRoute(currentRoute)
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentUser by gymViewModel.currentUser.collectAsState()
    val activeOrgId by gymViewModel.activeOrganizationId.collectAsState()
    val activeOrg by gymViewModel.activeOrganization.collectAsState()
    val organizations by gymViewModel.organizations.collectAsState()
    val notificationMessage by gymViewModel.userNotification.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()

    var showOrgSwitcherDialog by remember { mutableStateOf(false) }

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
                activeOrganizationName = activeOrg?.name,
                onSelectNav = { dest ->
                    navController.navigateToDestination(dest, gymViewModel)
                },
                onSwitchUser = { user ->
                    gymViewModel.switchRole(user)
                },
                onOpenOrgSwitcher = {
                    showOrgSwitcherDialog = true
                },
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
                        // Multi-tenant Active Organization Selector Chip
                        FilterChip(
                            selected = true,
                            onClick = { showOrgSwitcherDialog = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Apartment,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            label = {
                                Text(
                                    text = activeOrg?.name ?: "All Gyms",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = "Switch Active Organization",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("topbar_active_org_chip")
                        )

                        IconButton(
                            onClick = { navController.navigateToDestination(GymNavDestination.REVENUE, gymViewModel) },
                            modifier = Modifier.testTag("topbar_revenue_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = "Revenue & MRR Trends", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { navController.navigateToDestination(GymNavDestination.BILLING, gymViewModel) },
                            modifier = Modifier.testTag("topbar_billing_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Tax Invoices & WhatsApp Billing", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { navController.navigateToDestination(GymNavDestination.QR_SCANNER, gymViewModel) },
                            modifier = Modifier.testTag("topbar_qr_scanner_btn")
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "QR Self Check-In", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { navController.navigateToDestination(GymNavDestination.AUDIO_TRANSCRIBE, gymViewModel) },
                            modifier = Modifier.testTag("topbar_transcribe_audio_btn")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Transcribe Audio", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { navController.navigateToDestination(GymNavDestination.AI_ADVISOR, gymViewModel) },
                            modifier = Modifier.testTag("topbar_ai_advisor_btn")
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = "AI Advisor", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { navController.navigateToDestination(GymNavDestination.MEMBER_PORTAL, gymViewModel) },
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
                        onClick = { navController.navigateToDestination(GymNavDestination.DASHBOARD, gymViewModel) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null) },
                        label = { Text("Billing") },
                        selected = currentNav == GymNavDestination.BILLING,
                        onClick = { navController.navigateToDestination(GymNavDestination.BILLING, gymViewModel) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.People, contentDescription = null) },
                        label = { Text("Members") },
                        selected = currentNav == GymNavDestination.MEMBERS,
                        onClick = { navController.navigateToDestination(GymNavDestination.MEMBERS, gymViewModel) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Apartment, contentDescription = null) },
                        label = { Text("Tenants") },
                        selected = currentNav == GymNavDestination.ORGANIZATIONS,
                        onClick = { navController.navigateToDestination(GymNavDestination.ORGANIZATIONS, gymViewModel) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                        label = { Text("AI Advisor") },
                        selected = currentNav == GymNavDestination.AI_ADVISOR,
                        onClick = { navController.navigateToDestination(GymNavDestination.AI_ADVISOR, gymViewModel) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                GymNavGraph(
                    navController = navController,
                    gymViewModel = gymViewModel
                )
            }
        }
    }

    // Interactive Multi-Tenant Active Organization Switcher Dialog
    if (showOrgSwitcherDialog) {
        AlertDialog(
            onDismissRequest = { showOrgSwitcherDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Apartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Select Active Organization", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Switching organizations updates dashboard metrics, branches, and members with strict tenant isolation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    organizations.forEach { org ->
                        val isSelected = org.id == activeOrgId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = if (isSelected) CardDefaults.outlinedCardBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)
                            ) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    gymViewModel.selectOrganization(org.id)
                                    showOrgSwitcherDialog = false
                                }
                                .testTag("org_select_${org.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        gymViewModel.selectOrganization(org.id)
                                        showOrgSwitcherDialog = false
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = org.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${org.city} • ${org.planName} Tier • ${org.activeMembers} Members",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOrgSwitcherDialog = false
                        navController.navigateToDestination(GymNavDestination.ORGANIZATIONS, gymViewModel)
                    },
                    modifier = Modifier.testTag("manage_all_orgs_btn")
                ) {
                    Text("Manage All Tenants")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOrgSwitcherDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
