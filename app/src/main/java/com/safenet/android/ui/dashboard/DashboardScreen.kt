package com.safenet.android.ui.dashboard

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safenet.android.SafeNetApplication
import com.safenet.android.core.launcher.LauncherManager
import com.safenet.android.core.lock.StrictLockPolicy
import com.safenet.android.core.state.ProtectionState
import com.safenet.android.core.state.ProtectionStateManager
import com.safenet.android.core.vpn.AlwaysOnVpnHelper
import com.safenet.android.engine.accessibility.AccessibilityHelper
import com.safenet.android.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(
    onToggleVpn: () -> Unit,
    onAuthorizedDeactivate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = SafeNetApplication.instance
    val dpcManager = app.dpcManager
    val lockManager = app.strictLockManager

    // Collect reactive state directly from the centralized ProtectionStateManager
    val details by ProtectionStateManager.instance.details.collectAsState()

    var isIconVisible by remember {
        mutableStateOf(LauncherManager.isLauncherIconVisible(context))
    }
    var isAccessibilityActive by remember {
        mutableStateOf(AccessibilityHelper.isAccessibilityServiceEnabled(context))
    }
    var cleanDays by remember { mutableStateOf(lockManager.getCleanDays()) }
    var cleanHours by remember { mutableStateOf(lockManager.getCleanHoursRemainder()) }
    var longestStreakDays by remember { mutableStateOf(lockManager.getLongestStreakDays()) }
    var guardBlocksCount by remember { mutableStateOf(lockManager.getAccessibilityBlocksCount()) }
    var isHardLockout by remember { mutableStateOf(lockManager.isHardLockoutActive()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityActive = AccessibilityHelper.isAccessibilityServiceEnabled(context)
                cleanDays = lockManager.getCleanDays()
                cleanHours = lockManager.getCleanHoursRemainder()
                longestStreakDays = lockManager.getLongestStreakDays()
                guardBlocksCount = lockManager.getAccessibilityBlocksCount()
                isHardLockout = lockManager.isHardLockoutActive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // High-Assurance Security Deactivation Challenge State
    var showDeactivateDialog by remember { mutableStateOf(false) }
    var passcodeInput by remember { mutableStateOf("") }
    var passcodeError by remember { mutableStateOf<String?>(null) }
    var countdownSeconds by remember { mutableStateOf(600) }
    val hasPasscode = remember(showDeactivateDialog) {
        app.databaseHelper.hasSecurityPasscode()
    }

    val stateColor = when (details.state) {
        ProtectionState.ACTIVE -> CyberGreen
        ProtectionState.DEGRADED -> CyberAmber
        ProtectionState.NETWORK_UNAVAILABLE -> CyberAmber
        ProtectionState.NOT_CONFIGURED, ProtectionState.VPN_PERMISSION_REQUIRED -> CyberBlue
        ProtectionState.ACTIVATING -> CyberBlue
        ProtectionState.VPN_DISABLED, ProtectionState.RECOVERY_REQUIRED -> CyberRed
    }

    val stateGlow = when (details.state) {
        ProtectionState.ACTIVE -> CyberGreenGlow
        ProtectionState.DEGRADED, ProtectionState.NETWORK_UNAVAILABLE -> CyberAmberGlow
        ProtectionState.NOT_CONFIGURED, ProtectionState.VPN_PERMISSION_REQUIRED -> CyberBlueGlow
        ProtectionState.ACTIVATING -> CyberBlueGlow
        ProtectionState.VPN_DISABLED, ProtectionState.RECOVERY_REQUIRED -> CyberRedGlow
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Master Shield Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(stateGlow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (details.state) {
                                ProtectionState.ACTIVE -> Icons.Default.Shield
                                ProtectionState.DEGRADED -> Icons.Default.Warning
                                ProtectionState.NETWORK_UNAVAILABLE -> Icons.Default.SignalCellularConnectedNoInternet0Bar
                                else -> Icons.Default.ShieldMoon
                            },
                            contentDescription = "Shield Status",
                            tint = stateColor,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = details.state.displayName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = stateColor
                    )

                    Text(
                        text = when (details.state) {
                            ProtectionState.ACTIVE -> "Local TUN interface active with sub-millisecond DNS inspection"
                            ProtectionState.DEGRADED -> "Protection degraded: ${details.missingRequirementMessage ?: "Inspection warnings detected"}"
                            ProtectionState.NETWORK_UNAVAILABLE -> "Waiting for physical Wi-Fi or cellular network interface"
                            ProtectionState.VPN_DISABLED -> "Network traffic is currently unfiltered"
                            ProtectionState.RECOVERY_REQUIRED -> "Protection stopped: manual authorization or restart needed"
                            ProtectionState.ACTIVATING -> "Establishing secure local TUN interface..."
                            else -> "Configuration or VPN permissions required"
                        },
                        fontSize = 13.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )

                    if (details.isVpnInterfaceUp) {
                        // High-Assurance Security Guard: Once active, deactivation is strictly protected
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = CyberGreen.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CyberGreenGlow, RoundedCornerShape(12.dp)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp, horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Protection Locked Active",
                                    tint = CyberGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Protection Locked & Active",
                                        fontWeight = FontWeight.Bold,
                                        color = CyberGreen,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = if (hasPasscode) "Deactivation protected by Security Passcode" else "10-minute cooling-off timer required to turn off",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                passcodeError = null
                                passcodeInput = ""
                                countdownSeconds = lockManager.startOrGetDeactivationCooldownSeconds()
                                isHardLockout = lockManager.isHardLockoutActive()
                                showDeactivateDialog = true
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = CyberRed
                            ),
                            border = BorderStroke(1.dp, CyberRed.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = CyberRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasPasscode) "Deactivate Protection (Passcode Required)" else "Deactivate Protection (10-Min Cooldown)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = CyberRed
                            )
                        }
                    } else {
                        Button(
                            onClick = onToggleVpn,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberGreen,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Activate SafeNet Protection",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Accessibility Guard Onboarding Card (if not yet enabled)
        if (!isAccessibilityActive) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CyberAmberGlow, RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = CyberCard),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = CyberAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Enable Browser NSFW & Anti-Uninstall Guard",
                                color = CyberAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Activate SafeNet Accessibility Service to block NSFW search keywords inside browsers, block Shorts/Reels, and prevent unauthorized uninstall or Force Stop.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                try {
                                    context.startActivity(AccessibilityHelper.createOpenAccessibilitySettingsIntent())
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Open Settings -> Accessibility -> SafeNet", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberAmber,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enable Accessibility Guard", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Clean Streak & Habit Tracker Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberCard),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = CyberGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Clean Streak & Habit Guard",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isHardLockout) CyberAmberGlow else CyberGreenGlow,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isHardLockout) "Storm Lock Active" else "Guarded",
                                color = if (isHardLockout) CyberAmber else CyberGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${cleanDays}d ${cleanHours}h", color = CyberGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Current Streak", color = TextSecondary, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${longestStreakDays}d", color = CyberBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Best Streak", color = TextSecondary, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(guardBlocksCount.toString(), color = CyberRed, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Keyword/Tamper Blocks", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Interruption / Degradation Warning Alert (if applicable)
        if (details.lastInterruptionReason != null && details.state != ProtectionState.ACTIVE) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CyberAmberGlow, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = CyberCard)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = CyberAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Last Interruption", color = CyberAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = details.lastInterruptionReason ?: "Unknown cause",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            if (details.lastInterruptionTimestamp > 0) {
                                Text(
                                    text = "Interrupted at ${timeFormatter.format(Date(details.lastInterruptionTimestamp))}",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Metric Counters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Blocked Requests",
                    value = details.totalQueriesBlocked.toString(),
                    icon = Icons.Default.Block,
                    accentColor = CyberRed,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Rules in Trie",
                    value = details.ruleCount.toString(),
                    icon = Icons.Default.ListAlt,
                    accentColor = CyberBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Multi-Layer System Verification Checklist
        item {
            Text(
                text = "SYSTEM PROTECTION HEALTH",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberCard),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    HealthStatusRow(
                        title = "VPN Protection Tunnel",
                        subtitle = if (details.isVpnInterfaceUp) "TUN bound (10.254.1.2 / fd00::2)" else "Tunnel offline",
                        isActive = details.isVpnInterfaceUp,
                        icon = Icons.Default.VpnKey
                    )
                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 10.dp))

                    HealthStatusRow(
                        title = "DNS Filtering Engine",
                        subtitle = if (details.isDnsEngineOperational) "Zero-latency radix trie active" else "Inspection inactive",
                        isActive = details.isDnsEngineOperational,
                        icon = Icons.Default.Dns
                    )
                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 10.dp))

                    HealthStatusRow(
                        title = "Upstream Security DNS",
                        subtitle = "Target: ${details.activeUpstreamResolver}",
                        isActive = details.isNetworkConnected && details.isVpnInterfaceUp,
                        icon = Icons.Default.Language
                    )
                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 10.dp))

                    HealthStatusRow(
                        title = "NSFW Keyword & Anti-Uninstall Guard",
                        subtitle = if (isAccessibilityActive) "Accessibility Shield active across browsers & Settings" else "Disabled (Tap Enable above for keyword & uninstall guard)",
                        isActive = isAccessibilityActive,
                        icon = Icons.Default.AdminPanelSettings
                    )
                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 10.dp))

                    HealthStatusRow(
                        title = "Launcher Icon Independence",
                        subtitle = if (isIconVisible) "Launcher icon visible in drawer" else "Launcher icon hidden (Protection unaffected)",
                        isActive = true,
                        icon = if (isIconVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    )
                }
            }
        }

        // Launcher Icon Quick Action
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isIconVisible) "Hide App Launcher Icon" else "Restore Launcher Icon",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (isIconVisible) "Hiding removes the icon from drawer while DNS filtering continues without interruption." else "Restores the icon back to your app drawer.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            val newVisibility = !isIconVisible
                            val success = LauncherManager.setLauncherIconVisible(context, newVisibility)
                            if (success) {
                                isIconVisible = newVisibility
                                Toast.makeText(
                                    context,
                                    if (newVisibility) "Launcher icon restored" else "Launcher icon hidden. Protection continues! Reopen via notification or safenet://open",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isIconVisible) CyberAmber else CyberGreen,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (isIconVisible) "Hide Icon" else "Show Icon", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Network Diagnostics
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Active Physical Interface", color = TextSecondary, fontSize = 12.sp)
                        Text(details.networkInterfaceType, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Total Queries Processed", color = TextSecondary, fontSize = 12.sp)
                        Text(details.totalQueriesProcessed.toString(), color = CyberGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }

    // High-Assurance Security Deactivation Dialog
    if (showDeactivateDialog) {
        if (hasPasscode) {
            AlertDialog(
                onDismissRequest = { showDeactivateDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = CyberRed, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Security Passcode Required", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                },
                text = {
                    Column {
                        Text(
                            text = "Enter your Security Passcode to deactivate SafeNet protection. This ensures adult content filtering cannot be casually turned off.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = passcodeInput,
                            onValueChange = {
                                passcodeInput = it
                                passcodeError = null
                            },
                            label = { Text("Security Passcode") },
                            placeholder = { Text("Enter PIN...") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberGreen,
                                unfocusedBorderColor = CyberCardBorder
                            )
                        )
                        if (passcodeError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = passcodeError!!, color = CyberRed, fontSize = 11.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val storedHash = app.databaseHelper.getSecurityPasscodeHash()
                            if (storedHash != null && app.keyStoreHelper.verifyPasscode(passcodeInput, storedHash)) {
                                showDeactivateDialog = false
                                onAuthorizedDeactivate()
                            } else {
                                passcodeError = "Incorrect passcode. Protection remains locked."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberRed, contentColor = Color.White)
                    ) {
                        Text("Deactivate")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeactivateDialog = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                },
                containerColor = CyberCard,
                shape = RoundedCornerShape(14.dp)
            )
        } else {
            // Deliberate 10-minute (600s) cooling-off countdown challenge
            LaunchedEffect(showDeactivateDialog, countdownSeconds) {
                if (showDeactivateDialog && countdownSeconds > 0) {
                    delay(1000)
                    countdownSeconds = lockManager.startOrGetDeactivationCooldownSeconds()
                }
            }

            AlertDialog(
                onDismissRequest = { showDeactivateDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = CyberAmber, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHardLockout) "Strict Lock / Risk Hours Active" else "10-Minute Deactivation Cooldown",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                },
                text = {
                    Column {
                        Text(
                            text = if (isHardLockout) {
                                "Deactivation is currently LOCKED by Strict Lock Mode or Scheduled Risk Hours (${lockManager.riskStartHour}:00 - ${lockManager.riskEndHour}:00). Set a Security PIN or wait until Risk Hours end."
                            } else {
                                "WARNING: Deactivating SafeNet exposes this device to adult websites, explicit content, and malicious domains. Wait for the 10-minute cooling-off timer to finish before disabling."
                            },
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberSurface),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (countdownSeconds > 0) {
                                        "• Time remaining: ${StrictLockPolicy.formatCountdownMmSs(countdownSeconds)} (10-minute cooling-off lock)"
                                    } else {
                                        "• 10-minute cooling-off period complete. You may confirm now."
                                    },
                                    color = if (countdownSeconds > 0) CyberAmber else CyberGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "• Tip: Set a Security Passcode in Settings to permanently lock deactivation behind a PIN.",
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (!isHardLockout && countdownSeconds == 0) {
                                lockManager.clearDeactivationCooldown()
                                showDeactivateDialog = false
                                onAuthorizedDeactivate()
                            }
                        },
                        enabled = !isHardLockout && countdownSeconds == 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberRed,
                            contentColor = Color.White,
                            disabledContainerColor = CyberSurface,
                            disabledContentColor = TextMuted
                        )
                    ) {
                        Text(
                            when {
                                isHardLockout -> "Locked (Storm Mode)"
                                countdownSeconds > 0 -> "Wait ${StrictLockPolicy.formatCountdownMmSs(countdownSeconds)}"
                                else -> "Confirm Deactivation"
                            }
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        lockManager.clearDeactivationCooldown()
                        showDeactivateDialog = false
                    }) {
                        Text("Keep Protected", color = CyberGreen, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = CyberCard,
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(title, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HealthStatusRow(
    title: String,
    subtitle: String,
    isActive: Boolean,
    icon: ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isActive) CyberGreenGlow else CyberRedGlow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) CyberGreen else CyberRed,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }

        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isActive) CyberGreen else CyberRed)
        )
    }
}
