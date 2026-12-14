package com.safenet.android.ui

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.safenet.android.SafeNetApplication
import com.safenet.android.core.state.ProtectionStateManager
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.blocklists.BlocklistsScreen
import com.safenet.android.ui.dashboard.DashboardScreen
import com.safenet.android.ui.meditation.MindResetScreen
import com.safenet.android.ui.protection.ProtectionScreen
import com.safenet.android.ui.reports.ReportsScreen
import com.safenet.android.ui.settings.SettingsScreen
import com.safenet.android.ui.theme.*

enum class SafeNetDestination(val title: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    PROTECTION("Protection", Icons.Outlined.Shield),
    BLOCKLISTS("Blocklists", Icons.AutoMirrored.Outlined.FormatListBulleted),
    ACTIVITY("Activity", Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    private var isRequestingVpnPermission = false

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isRequestingVpnPermission = false
        if (result.resultCode == Activity.RESULT_OK) {
            SafeNetApplication.instance.strictLockManager.isProtectionDesired = true
            launchVpnService()
            requestNotificationPermissionIfNeeded()
        } else {
            SafeNetApplication.instance.strictLockManager.isProtectionDesired = false
            ProtectionStateManager.instance.onVpnStopped()
            Toast.makeText(
                this,
                "SafeNet requires VPN authorization to protect this device.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Strict manual activation: never auto-start VPN on app launch
        val lockMgr = SafeNetApplication.instance.strictLockManager
        if (!SafeNetVpnService.isServiceActive) {
            lockMgr.isProtectionDesired = false
            ProtectionStateManager.instance.onVpnStopped()
        }

        setContent {
            val lockManager = SafeNetApplication.instance.strictLockManager
            var appearanceMode by remember {
                mutableStateOf(
                    try {
                        AppearanceMode.valueOf(lockManager.appearanceMode)
                    } catch (_: Exception) {
                        AppearanceMode.LIGHT
                    }
                )
            }

            SafeNetTheme(appearanceMode = appearanceMode) {
                var currentDestination by remember { mutableStateOf(SafeNetDestination.HOME) }
                var isMindResetActive by remember { mutableStateOf(lockManager.isMindResetInProgress()) }
                val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
                val details by ProtectionStateManager.instance.details.collectAsState()
                val p = SafeNetColors.current
                val backdropState = rememberLiquidBackdropState()

                DisposableEffect(lifecycleOwner) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            isMindResetActive = lockManager.isMindResetInProgress()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Full-bleed scrollable layer captured by RenderNode for live Liquid Glass refraction
                    LiquidGlassBackground(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidBackdropSource(backdropState)
                    ) {
                        AnimatedContent(
                            targetState = currentDestination,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220)) togetherWith
                                    fadeOut(animationSpec = tween(150))
                            },
                            label = "tabTransition",
                            modifier = Modifier.fillMaxSize()
                        ) { destination ->
                            when (destination) {
                                SafeNetDestination.HOME -> DashboardScreen(
                                    onToggleVpn = { toggleVpn() },
                                    onStartMindReset = {
                                        lockManager.startMindResetSession()
                                        isMindResetActive = true
                                    }
                                )
                                SafeNetDestination.PROTECTION -> ProtectionScreen(
                                    onStartMindReset = {
                                        lockManager.startMindResetSession()
                                        isMindResetActive = true
                                    }
                                )
                                SafeNetDestination.BLOCKLISTS -> BlocklistsScreen()
                                SafeNetDestination.ACTIVITY -> ReportsScreen()
                                SafeNetDestination.SETTINGS -> SettingsScreen(
                                    appearanceMode = appearanceMode,
                                    onAppearanceChanged = { mode ->
                                        appearanceMode = mode
                                        lockManager.appearanceMode = mode.name
                                    }
                                )
                            }
                        }
                    }

                    // Floating Liquid Glass Top Header Bar over scrolling content
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassFloatingBar(
                            backdropState = backdropState,
                            cornerRadius = 22.dp
                        ) {
                            Text(
                                text = if (currentDestination == SafeNetDestination.HOME) "SafeNet" else currentDestination.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.textPrimary,
                                letterSpacing = (-0.3).sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }

                        LiquidGlassFloatingBar(
                            backdropState = backdropState,
                            cornerRadius = 22.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (details.isVpnInterfaceUp) p.statusGreen else p.statusRed)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (details.isVpnInterfaceUp) "Active" else "Off",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.textPrimary
                                )
                            }
                        }
                    }

                    // Floating Liquid Glass Bottom Navigation Capsule with Sliding Lens Indicator
                    FloatingGlassNavBar(
                        currentDestination = currentDestination,
                        onSelect = { currentDestination = it },
                        backdropState = backdropState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )

                    if (isMindResetActive) {
                        MindResetScreen(
                            onReturnToDashboard = {
                                try {
                                    SafeNetApplication.instance.databaseHelper.recordSecurityEvent(
                                        com.safenet.android.domain.model.SecurityEvent(
                                            timestamp = System.currentTimeMillis(),
                                            severity = "INFO",
                                            eventType = "MIND_RESET_COMPLETED",
                                            description = "15-minute Mind Reset completed; protection maintained"
                                        )
                                    )
                                } catch (_: Exception) {}
                                isMindResetActive = false
                                currentDestination = SafeNetDestination.HOME
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Keep activation manual; do not auto-start VPN on resume
    }

    private fun startVpnManually() {
        if (SafeNetVpnService.isServiceActive) return
        if (isRequestingVpnPermission) return

        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            isRequestingVpnPermission = true
            ProtectionStateManager.instance.onVpnActivating()
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            SafeNetApplication.instance.strictLockManager.isProtectionDesired = true
            launchVpnService()
            requestNotificationPermissionIfNeeded()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!com.safenet.android.core.monitor.PermissionMonitor.isNotificationPermissionGranted(this)) {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun toggleVpn() {
        if (!SafeNetVpnService.isServiceActive) {
            startVpnManually()
        }
    }

    private fun launchVpnService() {
        try {
            SafeNetApplication.instance.databaseHelper.recordSecurityEvent(
                com.safenet.android.domain.model.SecurityEvent(
                    timestamp = System.currentTimeMillis(),
                    severity = "INFO",
                    eventType = com.safenet.android.core.streak.SecurityEventTypes.PROTECTION_ENABLED,
                    description = "VPN protection activated"
                )
            )
        } catch (_: Exception) {}
        val intent = Intent(this, SafeNetVpnService::class.java).apply {
            action = SafeNetVpnService.ACTION_START_VPN
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "launchVpnService failed: ${e.message}", e)
        }
    }
}

@Composable
private fun FloatingGlassNavBar(
    currentDestination: SafeNetDestination,
    onSelect: (SafeNetDestination) -> Unit,
    backdropState: LiquidBackdropState,
    modifier: Modifier = Modifier
) {
    val p = SafeNetColors.current
    val destinations = SafeNetDestination.values()
    val selectedIndex = destinations.indexOf(currentDestination).coerceAtLeast(0)

    LiquidGlassFloatingBar(
        modifier = modifier.fillMaxWidth(),
        backdropState = backdropState,
        cornerRadius = 32.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
        ) {
            val itemWidth = maxWidth / destinations.size
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "glassLensSlide"
            )

            // Sliding Liquid Glass droplet lens behind the selected tab
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .height(54.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(27.dp),
                        ambientColor = p.shadowColor,
                        spotColor = p.shadowColor
                    )
                    .clip(RoundedCornerShape(27.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(p.liquidGlassIndicatorTop, p.liquidGlassIndicatorBottom)
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(p.liquidGlassBorderTop, p.liquidGlassBorderBottom)
                        ),
                        shape = RoundedCornerShape(27.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { destination ->
                    val selected = currentDestination == destination
                    val tintColor by animateColorAsState(
                        targetValue = if (selected) p.accentBlue else p.textSecondary,
                        animationSpec = tween(180),
                        label = "navTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                        label = "navIconScale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(27.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(destination) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = destination.title,
                            tint = tintColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = destination.title,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tintColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
