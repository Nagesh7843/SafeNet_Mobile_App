package com.safenet.android.ui.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safenet.android.SafeNetApplication
import com.safenet.android.core.launcher.LauncherManager
import com.safenet.android.core.lock.StrictLockPolicy
import com.safenet.android.core.recovery.ConfigRecoveryManager
import com.safenet.android.core.vpn.AlwaysOnVpnHelper
import com.safenet.android.engine.accessibility.AccessibilityHelper
import com.safenet.android.engine.dns.DnsResolver
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.theme.*

@Composable
fun SettingsScreen(
    appearanceMode: AppearanceMode = AppearanceMode.LIGHT,
    onAppearanceChanged: (AppearanceMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboardManager = LocalClipboardManager.current
    val app = SafeNetApplication.instance
    val dpcManager = app.dpcManager
    val lockManager = app.strictLockManager
    val resolver = SafeNetVpnService.dnsResolver
    val p = SafeNetColors.current

    val isDeviceOwner = remember { dpcManager.isDeviceOwner() }
    var selectedProvider by remember {
        val saved = try {
            DnsResolver.UpstreamProvider.valueOf(lockManager.upstreamProviderName)
        } catch (_: Exception) {
            DnsResolver.UpstreamProvider.CLOUDFLARE_FAMILY
        }
        mutableStateOf(resolver?.currentProvider ?: saved)
    }

    var isIconVisible by remember {
        mutableStateOf(LauncherManager.isLauncherIconVisible(context))
    }

    var hasSecurityPasscode by remember {
        mutableStateOf(app.databaseHelper.hasSecurityPasscode())
    }
    var showSetPasscodeDialog by remember { mutableStateOf(false) }
    var currentPasscodeInput by remember { mutableStateOf("") }
    var newPasscodeInput by remember { mutableStateOf("") }
    var confirmPasscodeInput by remember { mutableStateOf("") }
    var passcodeDialogError by remember { mutableStateOf<String?>(null) }

    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreInputText by remember { mutableStateOf("") }
    var restoreError by remember { mutableStateOf<String?>(null) }

    val adbCommand = "adb shell dpm set-device-owner ${context.packageName}/com.safenet.android.dpc.receiver.SafeNetDeviceAdminReceiver"
    var isAccessibilityActive by remember {
        mutableStateOf(AccessibilityHelper.isAccessibilityServiceEnabled(context))
    }
    var isAdminActive by remember {
        mutableStateOf(dpcManager.isAdminActive())
    }
    var showTempUnlockDialog by remember { mutableStateOf(false) }
    var tempUnlockPin by remember { mutableStateOf("") }
    var tempUnlockError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityActive = AccessibilityHelper.isAccessibilityServiceEnabled(context)
                isAdminActive = dpcManager.isAdminActive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 68.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Appearance Segmented Pill (Light / Dark / System)
        item {
            LiquidSectionHeader("APPEARANCE")
            LiquidGlassCard(contentPadding = PaddingValues(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppearanceMode.values().forEach { mode ->
                        val selected = appearanceMode == mode
                        LiquidPressSurface(
                            onClick = { onAppearanceChanged(mode) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            containerColor = if (selected) p.accentBlueSoft else Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    color = if (selected) p.accentBlue else p.textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Accessibility Guard
        item {
            LiquidSectionHeader("ACCESSIBILITY GUARD")
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Keyword & Uninstall Guard", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Text(
                        text = if (isAccessibilityActive) "Active" else "Off",
                        color = if (isAccessibilityActive) p.statusGreen else p.statusAmber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = {
                            try {
                                context.startActivity(AccessibilityHelper.createOpenAccessibilitySettingsIntent())
                            } catch (_: Exception) {
                                Toast.makeText(context, "Open Settings -> Accessibility -> SafeNet", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.accentBlue
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text(if (isAccessibilityActive) "Settings" else "Enable", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }

                    LiquidPressSurface(
                        onClick = {
                            if (lockManager.isHardLockoutActive()) {
                                Toast.makeText(context, "Locked during Strict Lock / Risk Hours", Toast.LENGTH_LONG).show()
                            } else if (hasSecurityPasscode) {
                                tempUnlockPin = ""
                                tempUnlockError = null
                                showTempUnlockDialog = true
                            } else {
                                val remaining = lockManager.startOrGetDeactivationCooldownSeconds()
                                if (remaining == 0) {
                                    lockManager.clearDeactivationCooldown()
                                    lockManager.grantTemporarySettingsUnlock(60_000L)
                                    Toast.makeText(context, "Unlocked for 60s", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Wait ${StrictLockPolicy.formatCountdownMmSs(remaining)} or set a PIN",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("60s Unlock", color = p.statusAmber, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 0.5.dp, color = p.separator)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Device Admin Uninstall Lock", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Text(
                            text = if (isAdminActive) "OS-level direct uninstall blocked" else "Required to block direct launcher/Play Store uninstall",
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = if (isAdminActive) "Active" else "Off",
                        color = if (isAdminActive) p.statusGreen else p.statusAmber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (!isAdminActive) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LiquidPressSurface(
                        onClick = {
                            try {
                                lockManager.grantDeviceAdminActivationWindow()
                                context.startActivity(dpcManager.createAddDeviceAdminIntent())
                            } catch (_: Exception) {
                                Toast.makeText(context, "Open Settings -> Security -> Device Admin -> SafeNet", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.accentBlue
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Activate Device Admin", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Security PIN
        item {
            LiquidSectionHeader("SECURITY PIN")
            LiquidGlassCard {
                Text("Deactivation Lock", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                Text(
                    text = if (hasSecurityPasscode) "PIN required to deactivate" else "10-minute cooldown active when no PIN is set",
                    color = p.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = {
                            currentPasscodeInput = ""
                            newPasscodeInput = ""
                            confirmPasscodeInput = ""
                            passcodeDialogError = null
                            showSetPasscodeDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text(if (hasSecurityPasscode) "Change PIN" else "Set PIN", color = p.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (hasSecurityPasscode) {
                        LiquidPressSurface(
                            onClick = {
                                currentPasscodeInput = ""
                                passcodeDialogError = null
                                newPasscodeInput = "REMOVE"
                                showSetPasscodeDialog = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.statusRedSoft
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                Text("Remove PIN", color = p.statusRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // System
        item {
            LiquidSectionHeader("SYSTEM")
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide App Icon", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Text(
                            text = "Reopen via notification or safenet://open",
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    LiquidIosSwitch(
                        checked = !isIconVisible,
                        onCheckedChange = { hide ->
                            val success = LauncherManager.setLauncherIconVisible(context, !hide)
                            if (success) {
                                isIconVisible = !hide
                            }
                        }
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 12.dp))

                Text("Always-On VPN", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                Text(
                    text = "Enable Always-on VPN and Lockdown in Android VPN settings",
                    color = p.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )

                LiquidPressSurface(
                    onClick = {
                        try {
                            context.startActivity(AlwaysOnVpnHelper.createOpenVpnSettingsIntent())
                        } catch (_: Exception) {
                            Toast.makeText(context, "Open Settings -> Network -> VPN", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = p.nestedSurface
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Open Android VPN Settings", color = p.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Upstream DNS
        item {
            LiquidSectionHeader("UPSTREAM DNS")
            LiquidGlassCard {
                DnsResolver.UpstreamProvider.values().forEachIndexed { index, provider ->
                    if (index > 0) {
                        HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedProvider = provider
                                lockManager.upstreamProviderName = provider.name
                                SafeNetVpnService.dnsResolver?.currentProvider = provider
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedProvider == provider,
                            onClick = {
                                selectedProvider = provider
                                lockManager.upstreamProviderName = provider.name
                                SafeNetVpnService.dnsResolver?.currentProvider = provider
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = p.accentBlue,
                                unselectedColor = p.textMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(provider.displayName, color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(provider.primaryIpv4, color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Backup
        item {
            LiquidSectionHeader("BACKUP")
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = {
                            val exportRes = ConfigRecoveryManager.exportConfiguration(context)
                            val json = exportRes.jsonString
                            if (exportRes.success && json != null) {
                                clipboardManager.setText(AnnotatedString(json))
                                Toast.makeText(context, "Backup copied", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Export", color = p.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    LiquidPressSurface(
                        onClick = {
                            restoreError = null
                            restoreInputText = ""
                            showRestoreDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Restore", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Device Owner
        item {
            LiquidSectionHeader("DEVICE OWNER")
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(
                        text = if (isDeviceOwner) "Active" else "Standard",
                        color = if (isDeviceOwner) p.statusGreen else p.textSecondary,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = adbCommand,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = p.textSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                LiquidPressSurface(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(adbCommand))
                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    containerColor = p.nestedSurface
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                        Text("Copy ADB Command", color = p.accentBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showRestoreDialog) {
        Dialog(onDismissRequest = { showRestoreDialog = false }) {
            LiquidGlassDialogCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Text("Restore Backup", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = restoreInputText,
                    onValueChange = { restoreInputText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = { Text("Paste JSON backup") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.accentBlue,
                        unfocusedBorderColor = p.separator
                    )
                )
                if (restoreError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(restoreError!!, color = p.statusRed, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = { showRestoreDialog = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Cancel", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    LiquidPressSurface(
                        onClick = {
                            val result = ConfigRecoveryManager.importConfiguration(context, restoreInputText)
                            if (result.success) {
                                showRestoreDialog = false
                                Toast.makeText(context, "Restored ${result.restoredRulesCount} rules", Toast.LENGTH_SHORT).show()
                            } else {
                                restoreError = result.error
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.accentBlue
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Restore", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showSetPasscodeDialog) {
        val isRemoving = newPasscodeInput == "REMOVE"
        Dialog(onDismissRequest = { showSetPasscodeDialog = false }) {
            LiquidGlassDialogCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Text(
                    text = when {
                        isRemoving -> "Remove PIN"
                        hasSecurityPasscode -> "Change PIN"
                        else -> "Set Security PIN"
                    },
                    color = p.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (hasSecurityPasscode) {
                    OutlinedTextField(
                        value = currentPasscodeInput,
                        onValueChange = {
                            currentPasscodeInput = it
                            passcodeDialogError = null
                        },
                        label = { Text("Current PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accentBlue,
                            unfocusedBorderColor = p.separator
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (!isRemoving) {
                    OutlinedTextField(
                        value = newPasscodeInput,
                        onValueChange = {
                            newPasscodeInput = it
                            passcodeDialogError = null
                        },
                        label = { Text("New PIN (4+ digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accentBlue,
                            unfocusedBorderColor = p.separator
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = confirmPasscodeInput,
                        onValueChange = {
                            confirmPasscodeInput = it
                            passcodeDialogError = null
                        },
                        label = { Text("Confirm PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accentBlue,
                            unfocusedBorderColor = p.separator
                        )
                    )
                }

                if (passcodeDialogError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(passcodeDialogError!!, color = p.statusRed, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = { showSetPasscodeDialog = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Cancel", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    LiquidPressSurface(
                        onClick = {
                            val storedHash = app.databaseHelper.getSecurityPasscodeHash()
                            if (hasSecurityPasscode) {
                                if (storedHash == null || !app.keyStoreHelper.verifyPasscode(currentPasscodeInput, storedHash)) {
                                    passcodeDialogError = "Incorrect current PIN"
                                    return@LiquidPressSurface
                                }
                            }

                            if (isRemoving) {
                                app.databaseHelper.setSecurityPasscodeHash(null)
                                hasSecurityPasscode = false
                                showSetPasscodeDialog = false
                                Toast.makeText(context, "PIN removed", Toast.LENGTH_SHORT).show()
                            } else {
                                if (newPasscodeInput.length < 4) {
                                    passcodeDialogError = "Minimum 4 characters"
                                    return@LiquidPressSurface
                                }
                                if (newPasscodeInput != confirmPasscodeInput) {
                                    passcodeDialogError = "PINs do not match"
                                    return@LiquidPressSurface
                                }
                                val newHash = app.keyStoreHelper.hashPasscode(newPasscodeInput)
                                app.databaseHelper.setSecurityPasscodeHash(newHash)
                                hasSecurityPasscode = true
                                showSetPasscodeDialog = false
                                Toast.makeText(context, "PIN saved", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = if (isRemoving) p.statusRed else p.accentBlue
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text(if (isRemoving) "Remove" else "Save", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showTempUnlockDialog) {
        Dialog(onDismissRequest = { showTempUnlockDialog = false }) {
            LiquidGlassDialogCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Text("Enter Security PIN", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = tempUnlockPin,
                    onValueChange = {
                        tempUnlockPin = it
                        tempUnlockError = null
                    },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.accentBlue,
                        unfocusedBorderColor = p.separator
                    )
                )
                if (tempUnlockError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(tempUnlockError!!, color = p.statusRed, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = { showTempUnlockDialog = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Cancel", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    LiquidPressSurface(
                        onClick = {
                            val storedHash = app.databaseHelper.getSecurityPasscodeHash()
                            if (storedHash != null && app.keyStoreHelper.verifyPasscode(tempUnlockPin, storedHash)) {
                                lockManager.grantTemporarySettingsUnlock(60_000L)
                                showTempUnlockDialog = false
                                Toast.makeText(context, "Unlocked for 60s", Toast.LENGTH_SHORT).show()
                            } else {
                                tempUnlockError = "Incorrect PIN"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.accentBlue
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Unlock 60s", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
