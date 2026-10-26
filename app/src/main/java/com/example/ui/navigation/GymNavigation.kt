package com.example.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.ui.screens.*

/**
 * Top-level Navigation Graph using Navigation Compose.
 * Manages all multi-tenant dashboard and management views with backstack handling,
 * tenant context preservation, and state integration with [GymViewModel].
 */
@Composable
fun GymNavGraph(
    navController: NavHostController,
    gymViewModel: GymViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = GymNavDestination.DASHBOARD.route,
        modifier = modifier.fillMaxSize()
    ) {
        composable(GymNavDestination.DASHBOARD.route) {
            DashboardScreen(
                viewModel = gymViewModel,
                onNavigate = { dest ->
                    navController.navigateToDestination(dest, gymViewModel)
                }
            )
        }

        composable(GymNavDestination.BILLING.route) {
            BillingScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.MEMBERS.route) {
            MembersScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.ATTENDANCE.route) {
            AttendanceScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.CRM_LEADS.route) {
            CrmLeadsScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.CLASSES.route) {
            ClassesTrainersScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.OPERATIONS.route) {
            OperationsScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.AI_ADVISOR.route) {
            AiAdvisorScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.AUDIO_TRANSCRIBE.route) {
            TranscribeAudioScreen(
                viewModel = gymViewModel,
                onNavigateToAiAdvisor = { transcribedText ->
                    gymViewModel.askAiAssistant(transcribedText)
                    navController.navigateToDestination(GymNavDestination.AI_ADVISOR, gymViewModel)
                }
            )
        }

        composable(GymNavDestination.MEMBER_PORTAL.route) {
            MemberPortalScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.QR_SCANNER.route) {
            QrCheckInScannerScreen(
                viewModel = gymViewModel,
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigateToDestination(GymNavDestination.DASHBOARD, gymViewModel)
                    }
                }
            )
        }

        composable(GymNavDestination.SAAS_ADMIN.route) {
            SaasAdminScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.SAAS_BILLING.route) {
            SaasBillingScreen(viewModel = gymViewModel)
        }

        composable(GymNavDestination.ONBOARDING.route) {
            GymOwnerOnboardingScreen(
                viewModel = gymViewModel,
                onOnboardingCompleted = {
                    navController.navigate(GymNavDestination.DASHBOARD.route) {
                        popUpTo(GymNavDestination.ONBOARDING.route) { inclusive = true }
                        launchSingleTop = true
                    }
                    gymViewModel.navigateTo(GymNavDestination.DASHBOARD)
                }
            )
        }

        composable(GymNavDestination.ORGANIZATIONS.route) {
            OrganizationManagementScreen(
                viewModel = gymViewModel,
                onNavigateToDashboard = {
                    navController.navigateToDestination(GymNavDestination.DASHBOARD, gymViewModel)
                }
            )
        }

        composable(GymNavDestination.REVENUE.route) {
            RevenueSummaryScreen(
                viewModel = gymViewModel,
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigateToDestination(GymNavDestination.DASHBOARD, gymViewModel)
                    }
                }
            )
        }

        composable(GymNavDestination.TRAINER_ASSIGNMENTS.route) {
            TrainerAssignmentScreen(
                viewModel = gymViewModel,
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigateToDestination(GymNavDestination.DASHBOARD, gymViewModel)
                    }
                }
            )
        }

        composable(GymNavDestination.MEMBER_ONBOARDING.route) {
            MemberOnboardingFormScreen(
                viewModel = gymViewModel,
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigateToDestination(GymNavDestination.MEMBERS, gymViewModel)
                    }
                },
                onOnboardingComplete = {
                    navController.navigateToDestination(GymNavDestination.MEMBERS, gymViewModel)
                }
            )
        }
    }
}

/**
 * Extension function on [NavHostController] for standard single-top navigation
 * with state preservation and synchronization with [GymViewModel].
 */
fun NavHostController.navigateToDestination(
    destination: GymNavDestination,
    gymViewModel: GymViewModel? = null
) {
    gymViewModel?.navigateTo(destination)

    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
