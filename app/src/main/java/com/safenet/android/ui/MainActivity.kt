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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.blocklists.BlocklistsScreen
import com.safenet.android.ui.browsers.BrowsersScreen
import com.safenet.android.ui.dashboard.DashboardScreen
import com.safenet.android.ui.protection.ProtectionScreen
import com.safenet.android.ui.reports.ReportsScreen
import com.safenet.android.ui.settings.SettingsScreen
import com.safenet.android.ui.theme.*

enum class SafeNetDestination(val title: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    PROTECTION("Protection", Icons.Default.Security),
    BLOCKLISTS("Blocklists", Icons.Default.FormatListBulleted),
    BROWSERS("Browsers", Icons.Default.Language),
    REPORTS("Reports", Icons.Default.Assessment),
    SETTINGS("Settings", Icons.Default.Settings)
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
            com.safenet.android.core.state.ProtectionStateManager.instance.onVpnStopped()
            Toast.makeText(
                this,
                "SafeNet requires VPN authorization to protect this device from adult content.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled */ }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Automatic activation: prioritize VPN authorization immediately without dialog collision
        autoStartVpnIfNeeded()

        setContent {
            SafeNetTheme {
                var currentDestination by remember { mutableStateOf(SafeNetDestination.DASHBOARD) }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Row {
                                    Text(
                                        text = "SafeNet",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SHIELD",
                                        fontWeight = FontWeight.Light,
                                        fontSize = 18.sp,
                                        color = CyberGreen
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = CyberSurface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = CyberSurface,
                            tonalElevation = 8.dp
                        ) {
                            SafeNetDestination.values().forEach { destination ->
                                NavigationBarItem(
                                    selected = currentDestination == destination,
                                    onClick = { currentDestination = destination },
                                    icon = {
                                        Icon(
                                            destination.icon,
                                            contentDescription = destination.title,
                                            tint = if (currentDestination == destination) CyberGreen else TextMuted
                                        )
                                    },
                                    label = {
                                        Text(
                                            destination.title,
                                            fontSize = 10.sp,
                                            color = if (currentDestination == destination) CyberGreen else TextMuted
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = CyberGreenGlow
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(CyberBackground)
                    ) {
                        when (currentDestination) {
                            SafeNetDestination.DASHBOARD -> DashboardScreen(
                                onToggleVpn = { toggleVpn() },
                                onAuthorizedDeactivate = { requestAuthorizedDeactivateVpn() }
                            )
                            SafeNetDestination.PROTECTION -> ProtectionScreen()
                            SafeNetDestination.BLOCKLISTS -> BlocklistsScreen()
                            SafeNetDestination.BROWSERS -> BrowsersScreen()
                            SafeNetDestination.REPORTS -> ReportsScreen()
                            SafeNetDestination.SETTINGS -> SettingsScreen()
                        }
                    }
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
            // First install or re-authorization required: prompt user for VPN permission immediately
            isRequestingVpnPermission = true
            com.safenet.android.core.state.ProtectionStateManager.instance.onVpnActivating()
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            // Already authorized (or post-clear data / Device Owner): auto-activate instantly with 0 taps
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
        com.safenet.android.core.state.ProtectionStateManager.instance.onVpnStopped()
        Toast.makeText(this, "SafeNet protection deactivated.", Toast.LENGTH_SHORT).show()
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
