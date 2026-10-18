package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.AccessValidationResult
import com.example.data.MembershipStatus
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * QR Code Scanner Screen for Members Self-Service Check-In.
 *
 * Integrated with the centralized MembershipStatusManager to validate eligibility in real time:
 * - Real-time access gating against expiry, freeze policies, and financial dues
 * - Animated camera viewfinder target reticle with sweeping laser scanline
 * - Runtime camera permission flow with graceful simulation fallback
 * - Instant turnstile feedback (Access Granted vs Access Denied)
 * - Auto-reset timer for high-throughput gym reception lines
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrCheckInScannerScreen(
    viewModel: GymViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler { onNavigateBack() }

    val members by viewModel.members.collectAsState()
    val branches by viewModel.branches.collectAsState()
    val selectedBranchId by viewModel.selectedBranchId.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (isGranted) {
            viewModel.showNotification("Camera scanner activated.")
        } else {
            viewModel.showNotification("Camera access denied. Manual token scan available.")
        }
    }

    var manualCodeInput by remember { mutableStateOf("") }
    var scanResult by remember { mutableStateOf<AccessValidationResult?>(null) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var isScanningActive by remember { mutableStateOf(true) }
    var autoResetCountdown by remember { mutableIntStateOf(0) }

    // Auto-reset timer after successful check-in so next member can scan
    LaunchedEffect(scanResult) {
        if (scanResult?.isAllowed == true) {
            autoResetCountdown = 5
            while (autoResetCountdown > 0) {
                delay(1000)
                autoResetCountdown--
            }
            scanResult = null
            isScanningActive = true
        }
    }

    fun triggerHapticFeedback(isSuccess: Boolean) {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (isSuccess) {
                        VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
                    } else {
                        VibrationEffect.createWaveform(longArrayOf(0, 100, 80, 100), -1)
                    }
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(150)
                }
            }
        } catch (_: Exception) {}
    }

    fun handleProcessScan(token: String) {
        if (token.isBlank()) return
        isScanningActive = false
        val result = viewModel.validateAndProcessQrCheckIn(token, targetBranchId = selectedBranchId)
        scanResult = result
        triggerHapticFeedback(result.isAllowed)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scanner_laser")
    val laserYPercent by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_pos"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate900)
            .testTag("qr_checkin_scanner_screen")
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("qr_scanner_back_btn")
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Self-Service QR Check-In",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Facility Turnstile • Authoritative Access Gate",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400Color
                    )
                }
            }

            // Torch Toggle Button
            IconButton(
                onClick = { isTorchEnabled = !isTorchEnabled },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isTorchEnabled) Amber500.copy(alpha = 0.25f) else Slate800)
                    .testTag("qr_torch_toggle")
            ) {
                Icon(
                    imageVector = if (isTorchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Toggle Torch",
                    tint = if (isTorchEnabled) Amber500 else Color.White
                )
            }
        }

        // Branch Selection Context Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Turnstile Center:",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400Color,
                fontWeight = FontWeight.SemiBold
            )
            branches.forEach { branch ->
                val isSelected = selectedBranchId == branch.id || (selectedBranchId == null && branch == branches.firstOrNull())
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectBranch(branch.id) },
                    label = { Text(branch.name, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Teal600,
                        selectedLabelColor = Color.White,
                        containerColor = Slate800,
                        labelColor = Slate200
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main Viewfinder Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            // Scanner Reticle HUD Canvas
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .testTag("qr_viewfinder_target")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cornerLength = 36f
                    val strokeW = 6f
                    val reticleColor = if (scanResult != null) {
                        if (scanResult!!.isAllowed) Emerald500 else Rose500
                    } else Teal500

                    // Top-Left corner
                    val pathTL = Path().apply {
                        moveTo(0f, cornerLength)
                        lineTo(0f, 0f)
                        lineTo(cornerLength, 0f)
                    }
                    drawPath(pathTL, reticleColor, style = Stroke(width = strokeW))

                    // Top-Right corner
                    val pathTR = Path().apply {
                        moveTo(w - cornerLength, 0f)
                        lineTo(w, 0f)
                        lineTo(w, cornerLength)
                    }
                    drawPath(pathTR, reticleColor, style = Stroke(width = strokeW))

                    // Bottom-Left corner
                    val pathBL = Path().apply {
                        moveTo(0f, h - cornerLength)
                        lineTo(0f, h)
                        lineTo(cornerLength, h)
                    }
                    drawPath(pathBL, reticleColor, style = Stroke(width = strokeW))

                    // Bottom-Right corner
                    val pathBR = Path().apply {
                        moveTo(w - cornerLength, h)
                        lineTo(w, h)
                        lineTo(w, h - cornerLength)
                    }
                    drawPath(pathBR, reticleColor, style = Stroke(width = strokeW))

                    // Sweeping Laser Beam when active
                    if (isScanningActive && scanResult == null) {
                        val laserY = h * laserYPercent
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Teal500.copy(alpha = 0f),
                                    Teal500.copy(alpha = 0.8f),
                                    Color.White,
                                    Teal500.copy(alpha = 0.8f),
                                    Teal500.copy(alpha = 0f)
                                ),
                                startY = laserY - 12f,
                                endY = laserY + 12f
                            ),
                            topLeft = Offset(4f, laserY - 8f),
                            size = Size(w - 8f, 16f)
                        )
                    }
                }

                // Camera permission overlay if not granted
                if (!hasCameraPermission) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = Teal500,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Camera Access Required",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enable camera to scan gym turnstile digital passes automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400Color,
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                            modifier = Modifier.testTag("enable_camera_permission_btn")
                        ) {
                            Text("Enable Camera", fontSize = 12.sp)
                        }
                    }
                } else {
                    // Instruction Tag
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Hold QR code steady within the frame",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Real-Time Validation Modal Overlay
            if (scanResult != null) {
                scanResult?.let { result ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Slate800
                        ),
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .align(Alignment.Center)
                            .border(
                                width = 2.dp,
                                color = if (result.isAllowed) Emerald500 else Rose500,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("qr_validation_result_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Turnstile Status Badge
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (result.isAllowed) Emerald500.copy(alpha = 0.2f)
                                        else Rose500.copy(alpha = 0.2f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (result.isAllowed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = if (result.isAllowed) Emerald500 else Rose500,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = if (result.isAllowed) "ACCESS GRANTED" else "ACCESS DENIED",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (result.isAllowed) Emerald500 else Rose500,
                                letterSpacing = 0.5.sp
                            )

                            Text(
                                text = if (result.isAllowed) "Turnstile Unlocked • Welcome!" else "Turnstile Locked • See Reception",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = Slate700)
                            Spacer(modifier = Modifier.height(12.dp))

                            // Member & Policy Gating Details
                            if (result.memberName.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Member:", style = MaterialTheme.typography.bodySmall, color = Slate400Color)
                                    Text(result.memberName, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Member ID:", style = MaterialTheme.typography.bodySmall, color = Slate400Color)
                                    Text(result.memberCode, style = MaterialTheme.typography.bodyMedium, color = Teal500, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Membership Status:", style = MaterialTheme.typography.bodySmall, color = Slate400Color)
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = when (result.effectiveStatus) {
                                            MembershipStatus.ACTIVE -> Emerald500.copy(alpha = 0.2f)
                                            MembershipStatus.EXPIRED -> Rose500.copy(alpha = 0.2f)
                                            MembershipStatus.FROZEN -> Amber500.copy(alpha = 0.2f)
                                            else -> Slate600
                                        }
                                    ) {
                                        Text(
                                            text = result.effectiveStatus.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when (result.effectiveStatus) {
                                                MembershipStatus.ACTIVE -> Emerald500
                                                MembershipStatus.EXPIRED -> Rose500
                                                MembershipStatus.FROZEN -> Amber600
                                                else -> Slate200
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (result.expiryDate.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Validity Expiry:", style = MaterialTheme.typography.bodySmall, color = Slate400Color)
                                        Text(result.expiryDate, style = MaterialTheme.typography.bodyMedium, color = Slate200)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            // Reason details
                            Text(
                                text = result.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (result.isAllowed) Emerald500.copy(alpha = 0.9f) else Rose500.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Slate900, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        scanResult = null
                                        isScanningActive = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (result.isAllowed) Emerald500 else Teal600
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qr_scan_next_btn")
                                ) {
                                    Text(
                                        text = if (autoResetCountdown > 0) "Scan Next (${autoResetCountdown}s)" else "Scan Next",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Interactive Bar: Quick Presets & Manual Scanner Barcode Gun
        Card(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = Slate800),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "SIMULATE DIGITAL PASS SCAN (QUICK TEST)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Teal500,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Scrollable presets covering scenarios (Active, Expired, Frozen, Dues, Upcoming)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    members.take(5).forEach { mem ->
                        val statusColor = when (mem.effectiveStatus) {
                            MembershipStatus.ACTIVE -> if (mem.balanceDue > 0) Amber500 else Emerald500
                            MembershipStatus.EXPIRED -> Rose500
                            MembershipStatus.FROZEN -> Amber600
                            else -> Slate400Color
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate900,
                            modifier = Modifier
                                .clickable { handleProcessScan(mem.memberCode) }
                                .border(1.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .testTag("simulate_scan_${mem.memberCode}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = "${mem.fullName} (${mem.memberCode})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${mem.effectiveStatus.displayName}${if (mem.balanceDue > 0) " (Due ₹${mem.balanceDue.toInt()})" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Hardware 2D Barcode Scanner Keystroke / Manual Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualCodeInput,
                        onValueChange = { manualCodeInput = it },
                        placeholder = { Text("Scan QR Token or Enter Code", color = Slate400Color, fontSize = 12.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qr_manual_input_field"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900,
                            focusedBorderColor = Teal500,
                            unfocusedBorderColor = Slate700
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.QrCode, contentDescription = null, tint = Teal500, modifier = Modifier.size(18.dp))
                        }
                    )

                    Button(
                        onClick = {
                            if (manualCodeInput.isNotBlank()) {
                                handleProcessScan(manualCodeInput)
                                manualCodeInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Teal600),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("qr_submit_manual_btn")
                    ) {
                        Text("Verify")
                    }
                }
            }
        }
    }
}

private val Slate400Color = Color(0xFF94A3B8)
