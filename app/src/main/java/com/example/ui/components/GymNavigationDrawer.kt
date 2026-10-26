package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CurrentUser
import com.example.data.UserRole
import com.example.ui.screens.GymNavDestination

@Composable
fun GymNavigationDrawerContent(
    currentUser: CurrentUser,
    sampleUsers: List<CurrentUser>,
    currentNav: GymNavDestination,
    onSelectNav: (GymNavDestination) -> Unit,
    onSwitchUser: (CurrentUser) -> Unit,
    onCloseDrawer: () -> Unit,
    activeOrganizationName: String? = null,
    onOpenOrgSwitcher: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Brand Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = "Infotech Gym ERP Logo",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Infotech Gym ERP",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Multi-Tenant CRM SaaS",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

        // Active Organization Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Apartment,
                        contentDescription = "Active Gym Organization",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "ACTIVE TENANT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = activeOrganizationName ?: "Titan Elite Fitness",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onCloseDrawer()
                        onOpenOrgSwitcher()
                    },
                    modifier = Modifier.size(28.dp).testTag("drawer_switch_org_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Switch Gym",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Role & User Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentUser.name.take(1),
                            color = MaterialTheme.colorScheme.onSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = currentUser.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = currentUser.role.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Text(
            text = "MAIN NAVIGATION",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        // Navigation Items
        val isSuperAdmin = currentUser.role == UserRole.SUPER_ADMIN
        val isMember = currentUser.role == UserRole.MEMBER

        if (!isSuperAdmin && !isMember) {
            GymDrawerItem(
                label = "Gym Dashboard",
                icon = Icons.Default.Dashboard,
                selected = currentNav == GymNavDestination.DASHBOARD,
                onClick = { onSelectNav(GymNavDestination.DASHBOARD); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "AI Business Advisor",
                icon = Icons.Default.SmartToy,
                selected = currentNav == GymNavDestination.AI_ADVISOR,
                onClick = { onSelectNav(GymNavDestination.AI_ADVISOR); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Transcribe Audio",
                icon = Icons.Default.Mic,
                selected = currentNav == GymNavDestination.AUDIO_TRANSCRIBE,
                onClick = { onSelectNav(GymNavDestination.AUDIO_TRANSCRIBE); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Members CRM",
                icon = Icons.Default.People,
                selected = currentNav == GymNavDestination.MEMBERS,
                onClick = { onSelectNav(GymNavDestination.MEMBERS); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "New Member Onboarding",
                icon = Icons.Default.PersonAdd,
                selected = currentNav == GymNavDestination.MEMBER_ONBOARDING,
                onClick = { onSelectNav(GymNavDestination.MEMBER_ONBOARDING); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Reception Check-In",
                icon = Icons.Default.QrCodeScanner,
                selected = currentNav == GymNavDestination.ATTENDANCE,
                onClick = { onSelectNav(GymNavDestination.ATTENDANCE); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "QR Self Check-In Kiosk",
                icon = Icons.Default.CameraAlt,
                selected = currentNav == GymNavDestination.QR_SCANNER,
                onClick = { onSelectNav(GymNavDestination.QR_SCANNER); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Sales & Leads Pipeline",
                icon = Icons.Default.TrendingUp,
                selected = currentNav == GymNavDestination.CRM_LEADS,
                onClick = { onSelectNav(GymNavDestination.CRM_LEADS); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Billing & Dues",
                icon = Icons.Default.ReceiptLong,
                selected = currentNav == GymNavDestination.BILLING,
                onClick = { onSelectNav(GymNavDestination.BILLING); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Revenue & MRR Trends",
                icon = Icons.Default.ShowChart,
                selected = currentNav == GymNavDestination.REVENUE,
                onClick = { onSelectNav(GymNavDestination.REVENUE); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Classes, PT & Trainers",
                icon = Icons.Default.SportsGymnastics,
                selected = currentNav == GymNavDestination.CLASSES,
                onClick = { onSelectNav(GymNavDestination.CLASSES); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Trainer Assignments",
                icon = Icons.Default.AssignmentInd,
                selected = currentNav == GymNavDestination.TRAINER_ASSIGNMENTS,
                onClick = { onSelectNav(GymNavDestination.TRAINER_ASSIGNMENTS); onCloseDrawer() }
            )
            GymDrawerItem(
                label = "Inventory & Expenses",
                icon = Icons.Default.AccountBalanceWallet,
                selected = currentNav == GymNavDestination.OPERATIONS,
                onClick = { onSelectNav(GymNavDestination.OPERATIONS); onCloseDrawer() }
            )
        }

        // Member portal link
        GymDrawerItem(
            label = "Member Portal View",
            icon = Icons.Default.Person,
            selected = currentNav == GymNavDestination.MEMBER_PORTAL,
            onClick = { onSelectNav(GymNavDestination.MEMBER_PORTAL); onCloseDrawer() }
        )
        GymDrawerItem(
            label = "Turnstile QR Scanner",
            icon = Icons.Default.QrCodeScanner,
            selected = currentNav == GymNavDestination.QR_SCANNER,
            onClick = { onSelectNav(GymNavDestination.QR_SCANNER); onCloseDrawer() }
        )

        // SaaS & Onboarding links
        GymDrawerItem(
            label = "Gym Setup & Onboarding",
            icon = Icons.Default.AppRegistration,
            selected = currentNav == GymNavDestination.ONBOARDING,
            onClick = { onSelectNav(GymNavDestination.ONBOARDING); onCloseDrawer() }
        )

        GymDrawerItem(
            label = "SaaS Subscription & Billing",
            icon = Icons.Default.Payment,
            selected = currentNav == GymNavDestination.SAAS_BILLING,
            onClick = { onSelectNav(GymNavDestination.SAAS_BILLING); onCloseDrawer() }
        )

        // Super Admin link
        GymDrawerItem(
            label = "SaaS Admin (Super Admin)",
            icon = Icons.Default.AdminPanelSettings,
            selected = currentNav == GymNavDestination.SAAS_ADMIN,
            onClick = { onSelectNav(GymNavDestination.SAAS_ADMIN); onCloseDrawer() }
        )

        // Multi-Tenant Gyms link
        GymDrawerItem(
            label = "Multi-Tenant Gyms",
            icon = Icons.Default.Apartment,
            selected = currentNav == GymNavDestination.ORGANIZATIONS,
            onClick = { onSelectNav(GymNavDestination.ORGANIZATIONS); onCloseDrawer() }
        )

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Text(
            text = "SWITCH USER & ROLE (DEMO)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        sampleUsers.forEach { user ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSwitchUser(user); onCloseDrawer() }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = (user.id == currentUser.id),
                    onClick = { onSwitchUser(user); onCloseDrawer() },
                    modifier = Modifier.testTag("role_switch_${user.id}")
                )
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = user.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = user.role.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        OutlinedButton(
            onClick = {
                onCloseDrawer()
                onSignOut()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("drawer_sign_out_button"),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = "Sign Out", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out (Staff Portal)", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun GymDrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
