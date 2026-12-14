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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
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
    private var userDeclinedVpn = false

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isRequestingVpnPermission = false
        if (result.resultCode == Activity.RESULT_OK) {
            userDeclinedVpn = false
            launchVpnService()
            requestNotificationPermissionIfNeeded()
        } else {
            userDeclinedVpn = true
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

        // Automatic activation: prioritize VPN authorization immediately without delay
        autoStartVpnIfNeeded()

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
                val details by ProtectionStateManager.instance.details.collectAsState()
                val p = SafeNetColors.current

                LiquidGlassBackground {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        // Minimal iOS-style top header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when (currentDestination) {
                                    SafeNetDestination.HOME -> "SafeNet"
                                    else -> currentDestination.title
                                },
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.textPrimary,
                                letterSpacing = (-0.5).sp
                            )

                            // Subtle live indicator dot
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (details.isVpnInterfaceUp) p.statusGreenSoft else p.statusRedSoft
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (details.isVpnInterfaceUp) p.statusGreen else p.statusRed
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (details.isVpnInterfaceUp) "Active" else "Off",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (details.isVpnInterfaceUp) p.statusGreen else p.statusRed
                                )
                            }
                        }

                        // Content area with smooth transitions
                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = currentDestination,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(220)) togetherWith
                                        fadeOut(animationSpec = tween(150))
                                },
                                label = "tabTransition"
                            ) { destination ->
                                when (destination) {
                                    SafeNetDestination.HOME -> DashboardScreen(
                                        onToggleVpn = { toggleVpn() },
                                        onAuthorizedDeactivate = { requestAuthorizedDeactivateVpn() }
                                    )
                                    SafeNetDestination.PROTECTION -> ProtectionScreen()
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
                    }

                    // Floating Liquid Glass bottom navigation pill
                    FloatingGlassNavBar(
                        currentDestination = currentDestination,
                        onSelect = { currentDestination = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        autoStartVpnIfNeeded()
    }

    private fun autoStartVpnIfNeeded() {
        if (SafeNetVpnService.isServiceActive) return
        if (isRequestingVpnPermission) return
        if (userDeclinedVpn) return

        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            isRequestingVpnPermission = true
            ProtectionStateManager.instance.onVpnActivating()
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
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
            userDeclinedVpn = false
            autoStartVpnIfNeeded()
        }
    }

    private fun requestAuthorizedDeactivateVpn() {
        val intent = Intent(this, SafeNetVpnService::class.java).apply {
            action = SafeNetVpnService.ACTION_STOP_VPN
            putExtra(SafeNetVpnService.EXTRA_AUTHORIZED_STOP, true)
        }
        try {
            startService(intent)
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "requestAuthorizedDeactivateVpn error: ${e.message}", e)
        }
        ProtectionStateManager.instance.onVpnStopped()
        Toast.makeText(this, "Protection deactivated", Toast.LENGTH_SHORT).show()
    }

    private fun launchVpnService() {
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
    modifier: Modifier = Modifier
) {
    val p = SafeNetColors.current

    LiquidGlassFloatingBar(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SafeNetDestination.values().forEach { destination ->
                val selected = currentDestination == destination
                val pillColor by animateColorAsState(
                    targetValue = if (selected) p.accentBlueSoft else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navPill"
                )
                val tintColor by animateColorAsState(
                    targetValue = if (selected) p.accentBlue else p.textMuted,
                    animationSpec = tween(180),
                    label = "navTint"
                )
                val itemScale by animateFloatAsState(
                    targetValue = if (selected) 1.0f else 0.96f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navScale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = itemScale
                            scaleY = itemScale
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(destination) }
                        )
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.title,
                        tint = tintColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = destination.title,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = tintColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
