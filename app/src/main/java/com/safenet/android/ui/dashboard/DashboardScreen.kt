package com.safenet.android.ui.dashboard

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safenet.android.SafeNetApplication
import com.safenet.android.core.lock.StrictLockPolicy
import com.safenet.android.core.quotes.DailyQuotesRepository
import com.safenet.android.core.state.ProtectionState
import com.safenet.android.core.state.ProtectionStateManager
import com.safenet.android.core.streak.HeatmapDayStatus
import com.safenet.android.core.streak.ProtectionStreakHeatmapCalculator
import com.safenet.android.core.streak.SecurityEventTypes
import com.safenet.android.domain.model.DomainCategory
import com.safenet.android.domain.model.SecurityEvent
import com.safenet.android.engine.accessibility.AccessibilityHelper
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    onToggleVpn: () -> Unit,
    onAuthorizedDeactivate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = SafeNetApplication.instance
    val lockManager = app.strictLockManager
    val filterEngine = SafeNetVpnService.filterEngine
    val p = SafeNetColors.current

    val details by ProtectionStateManager.instance.details.collectAsState()

    val dpcManager = app.dpcManager
    var isAccessibilityActive by remember {
        mutableStateOf(AccessibilityHelper.isAccessibilityServiceEnabled(context))
    }
    var isAdminActive by remember {
        mutableStateOf(dpcManager.isAdminActive())
    }
    var cleanDays by remember { mutableStateOf(lockManager.getCleanDays()) }
    var cleanHours by remember { mutableStateOf(lockManager.getCleanHoursRemainder()) }
    var longestStreakDays by remember { mutableStateOf(lockManager.getLongestStreakDays()) }
    var guardBlocksCount by remember { mutableStateOf(lockManager.getAccessibilityBlocksCount()) }
    var isHardLockout by remember { mutableStateOf(lockManager.isHardLockoutActive()) }

    val windowMillis = ProtectionStreakHeatmapCalculator.DEFAULT_WINDOW_DAYS.toLong() * 24L * 60L * 60L * 1000L
    fun loadHeatmapSummary(): com.safenet.android.core.streak.ProtectionStreakSummary {
        val now = System.currentTimeMillis()
        val events = try {
            app.databaseHelper.getSecurityEventsSince(now - windowMillis)
        } catch (_: Exception) {
            emptyList()
        }
        val active = details.isVpnInterfaceUp || lockManager.isStrictLockModeEnabled || lockManager.isRiskHoursEnabled
        return ProtectionStreakHeatmapCalculator.buildHeatmap(
            events = events,
            isLockOrProtectionCurrentlyEnabled = active,
            nowMs = now
        )
    }

    var heatmapSummary by remember { mutableStateOf(loadHeatmapSummary()) }
    var selectedHeatmapDayIndex by remember { mutableStateOf<Int?>(null) }
    val heatmapListState = rememberLazyListState()

    LaunchedEffect(details.isVpnInterfaceUp) {
        heatmapSummary = loadHeatmapSummary()
    }

    LaunchedEffect(heatmapSummary.cells.size) {
        if (heatmapSummary.cells.isNotEmpty()) {
            heatmapListState.scrollToItem(heatmapSummary.cells.lastIndex)
        }
    }

    val todayEpochDay = remember { java.util.concurrent.TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()) }
    val todayQuote = remember(todayEpochDay) { DailyQuotesRepository.getQuoteForEpochDay(todayEpochDay) }
    var activeQuoteNumber by remember { mutableStateOf(todayQuote.number) }
    var isCurrentQuoteBookmarked by remember(activeQuoteNumber) {
        mutableStateOf(lockManager.isQuoteBookmarked(activeQuoteNumber))
    }
    val displayedQuote = remember(activeQuoteNumber) {
        DailyQuotesRepository.getQuoteByNumber(activeQuoteNumber)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityActive = AccessibilityHelper.isAccessibilityServiceEnabled(context)
                isAdminActive = dpcManager.isAdminActive()
                cleanDays = lockManager.getCleanDays()
                cleanHours = lockManager.getCleanHoursRemainder()
                longestStreakDays = lockManager.getLongestStreakDays()
                guardBlocksCount = lockManager.getAccessibilityBlocksCount()
                isHardLockout = lockManager.isHardLockoutActive()
                heatmapSummary = loadHeatmapSummary()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showDeactivateDialog by remember { mutableStateOf(false) }
    var passcodeInput by remember { mutableStateOf("") }
    var passcodeError by remember { mutableStateOf<String?>(null) }
    var countdownSeconds by remember { mutableStateOf(600) }
    val hasPasscode = remember(showDeactivateDialog) {
        app.databaseHelper.hasSecurityPasscode()
    }

    val targetStateColor = when (details.state) {
        ProtectionState.ACTIVE -> p.statusGreen
        ProtectionState.DEGRADED, ProtectionState.NETWORK_UNAVAILABLE -> p.statusAmber
        ProtectionState.NOT_CONFIGURED, ProtectionState.VPN_PERMISSION_REQUIRED, ProtectionState.ACTIVATING -> p.accentBlue
        ProtectionState.VPN_DISABLED, ProtectionState.RECOVERY_REQUIRED -> p.statusRed
    }
    val stateColor by animateColorAsState(
        targetValue = targetStateColor,
        animationSpec = tween(300),
        label = "shieldColor"
    )
    val stateSoftBg = when (details.state) {
        ProtectionState.ACTIVE -> p.statusGreenSoft
        ProtectionState.DEGRADED, ProtectionState.NETWORK_UNAVAILABLE -> p.statusAmberSoft
        ProtectionState.NOT_CONFIGURED, ProtectionState.VPN_PERMISSION_REQUIRED, ProtectionState.ACTIVATING -> p.accentBlueSoft
        ProtectionState.VPN_DISABLED, ProtectionState.RECOVERY_REQUIRED -> p.statusRedSoft
    }

    // Gentle shield halo pulse only while active
    val infiniteTransition = rememberInfiniteTransition(label = "shieldHalo")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (details.state == ProtectionState.ACTIVE) 1.09f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val isNsfwActive = details.isVpnInterfaceUp && (
        filterEngine.isCategoryEnabled(DomainCategory.ADULT) ||
            filterEngine.isCategoryEnabled(DomainCategory.PORNOGRAPHY) ||
            lockManager.isKeywordBlockingEnabled
        )

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 68.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Protection Glass Card
        item {
            LiquidGlassCard(
                elevated = true,
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .clip(CircleShape)
                                .background(stateSoftBg)
                        )
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(stateSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (details.state) {
                                    ProtectionState.ACTIVE -> Icons.Outlined.Shield
                                    ProtectionState.DEGRADED -> Icons.Outlined.WarningAmber
                                    ProtectionState.NETWORK_UNAVAILABLE -> Icons.Outlined.WifiOff
                                    else -> Icons.Outlined.Lock
                                },
                                contentDescription = details.state.displayName,
                                tint = stateColor,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = details.state.displayName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary,
                        letterSpacing = (-0.4).sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = when (details.state) {
                            ProtectionState.ACTIVE -> "VPN tunnel & DNS filtering active"
                            ProtectionState.DEGRADED -> details.missingRequirementMessage ?: "Degraded state"
                            ProtectionState.NETWORK_UNAVAILABLE -> "Waiting for network"
                            ProtectionState.VPN_DISABLED -> "Traffic unfiltered"
                            ProtectionState.RECOVERY_REQUIRED -> "Authorization required"
                            ProtectionState.ACTIVATING -> "Starting secure tunnel"
                            else -> "Setup required"
                        },
                        fontSize = 13.sp,
                        color = p.textSecondary
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    if (details.isVpnInterfaceUp) {
                        LiquidPressSurface(
                            onClick = {
                                passcodeError = null
                                passcodeInput = ""
                                countdownSeconds = lockManager.startOrGetDeactivationCooldownSeconds()
                                isHardLockout = lockManager.isHardLockoutActive()
                                if (isHardLockout) {
                                    try {
                                        app.databaseHelper.recordSecurityEvent(
                                            SecurityEvent(
                                                timestamp = System.currentTimeMillis(),
                                                severity = "WARNING",
                                                eventType = SecurityEventTypes.DISABLE_ATTEMPT,
                                                description = "Attempted deactivation while locked by Strict Lock / Risk Hours"
                                            )
                                        )
                                        heatmapSummary = loadHeatmapSummary()
                                    } catch (_: Exception) {}
                                }
                                showDeactivateDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            containerColor = p.statusRedSoft,
                            borderColor = p.statusRed.copy(alpha = 0.25f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (hasPasscode) "Deactivate (PIN)" else "Deactivate",
                                    color = p.statusRed,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        LiquidPressSurface(
                            onClick = onToggleVpn,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            containerColor = p.accentBlue
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Activate Protection",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Device Admin Uninstall Protection Banner (only when inactive)
        if (!isAdminActive) {
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Uninstall Lock Off",
                                color = p.statusAmber,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Enable Device Admin to block direct uninstall",
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        LiquidPressSurface(
                            onClick = {
                                try {
                                    context.startActivity(dpcManager.createAddDeviceAdminIntent())
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Open Settings -> Security -> Device Admin -> SafeNet", Toast.LENGTH_LONG).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.accentBlue
                        ) {
                            Text(
                                text = "Activate",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Accessibility Setup Banner (only when inactive)
        if (!isAccessibilityActive) {
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accessibility Guard Off",
                                color = p.statusAmber,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Enable for keyword & uninstall guard",
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        LiquidPressSurface(
                            onClick = {
                                try {
                                    context.startActivity(AccessibilityHelper.createOpenAccessibilitySettingsIntent())
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Open Settings -> Accessibility -> SafeNet", Toast.LENGTH_LONG).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.accentBlue
                        ) {
                            Text(
                                text = "Enable",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Protection Layers Grid (2x2)
        item {
            LiquidSectionHeader("PROTECTION")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LayerStatusTile(
                    title = "VPN",
                    status = if (details.isVpnInterfaceUp) "Active" else "Off",
                    isActive = details.isVpnInterfaceUp,
                    modifier = Modifier.weight(1f)
                )
                LayerStatusTile(
                    title = "DNS",
                    status = if (details.isDnsEngineOperational) details.activeUpstreamResolver else "Off",
                    isActive = details.isDnsEngineOperational,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LayerStatusTile(
                    title = "NSFW Guard",
                    status = if (isNsfwActive) "Active" else "Off",
                    isActive = isNsfwActive,
                    modifier = Modifier.weight(1f)
                )
                LayerStatusTile(
                    title = "Accessibility",
                    status = if (isAccessibilityActive) "Active" else "Off",
                    isActive = isAccessibilityActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Quote Glass Card (Full readable format above Clean Streak)
        item {
            LiquidSectionHeader("DAILY QUOTE")
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${displayedQuote.number} / 100 · ${displayedQuote.category}",
                        color = p.accentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            isCurrentQuoteBookmarked = lockManager.toggleBookmarkedQuote(displayedQuote.number)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrentQuoteBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isCurrentQuoteBookmarked) "Bookmarked" else "Bookmark quote",
                            tint = if (isCurrentQuoteBookmarked) p.accentBlue else p.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = "ESCAPE THE PORN TRAP",
                    color = p.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "\"${displayedQuote.quote}\"",
                    color = p.textPrimary,
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = displayedQuote.lesson,
                    color = p.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = p.separator)
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "— Regards, Nagesh Gaikwad",
                    color = p.textSecondary,
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidPressSurface(
                        onClick = {
                            activeQuoteNumber = if (activeQuoteNumber <= 1) 100 else activeQuoteNumber - 1
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Previous",
                                color = p.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (activeQuoteNumber != todayQuote.number) {
                        LiquidPressSurface(
                            onClick = { activeQuoteNumber = todayQuote.number },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.accentBlueSoft
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Today",
                                    color = p.accentBlue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    LiquidPressSurface(
                        onClick = {
                            activeQuoteNumber = if (activeQuoteNumber >= 100) 1 else activeQuoteNumber + 1
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Next",
                                color = p.accentBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Protection Streak Heatmap Glass Card (Single-line horizontally scrollable LeetCode style)
        item {
            val maintainedGreen = Color(0xFF16A34A)
            val atRiskRed = Color(0xFFEF4444)
            val untrackedGrey = if (p.isDark) Color(0xFF2D333B) else Color(0xFFDCE1E7)

            LiquidSectionHeader("PROTECTION STREAK")
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Protection Streak",
                        color = p.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "\uD83D\uDD25 ${heatmapSummary.currentStreakDays} ${if (heatmapSummary.currentStreakDays == 1) "day" else "days"}",
                        color = maintainedGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    state = heatmapListState,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(heatmapSummary.cells, key = { it.dayIndex }) { cell ->
                        val cellColor = when (cell.status) {
                            HeatmapDayStatus.MAINTAINED -> maintainedGreen
                            HeatmapDayStatus.AT_RISK -> atRiskRed
                            HeatmapDayStatus.UNTRACKED -> untrackedGrey
                        }
                        val isSelected = selectedHeatmapDayIndex == cell.dayIndex
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(cellColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = p.textPrimary,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    selectedHeatmapDayIndex = if (isSelected) null else cell.dayIndex
                                }
                        )
                    }
                }

                val selectedCell = selectedHeatmapDayIndex?.let { idx ->
                    heatmapSummary.cells.getOrNull(idx)
                }
                if (selectedCell != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${selectedCell.dateLabel} · ${selectedCell.reason}",
                        color = when (selectedCell.status) {
                            HeatmapDayStatus.MAINTAINED -> maintainedGreen
                            HeatmapDayStatus.AT_RISK -> atRiskRed
                            HeatmapDayStatus.UNTRACKED -> p.textSecondary
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(maintainedGreen)
                        )
                        Text(
                            text = "Protection maintained",
                            color = p.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(atRiskRed)
                        )
                        Text(
                            text = "Protection at risk",
                            color = p.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 0.5.dp, color = p.separator)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompactStat("Current streak", "${heatmapSummary.currentStreakDays}d", maintainedGreen)
                    CompactStat("Longest streak", "${heatmapSummary.longestStreakDays}d", p.accentBlue)
                    CompactStat("Protected days", "${heatmapSummary.protectedDaysCount}d", p.textPrimary)
                }
            }
        }

        // Minimal Statistics Card
        item {
            LiquidSectionHeader("STATISTICS")
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompactStat("Blocked", details.totalQueriesBlocked.toString(), p.statusRed)
                    CompactStat("Rules", details.ruleCount.toString(), p.textPrimary)
                    CompactStat("Queries", details.totalQueriesProcessed.toString(), p.accentBlue)
                }
            }
        }
    }

    // Liquid Glass Deactivation Dialog
    if (showDeactivateDialog) {
        Dialog(onDismissRequest = { showDeactivateDialog = false }) {
            LiquidGlassDialogCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                if (hasPasscode) {
                    Text(
                        text = "Enter Security PIN",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = passcodeInput,
                        onValueChange = {
                            passcodeInput = it
                            passcodeError = null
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
                    if (passcodeError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(passcodeError!!, color = p.statusRed, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidPressSurface(
                            onClick = { showDeactivateDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.nestedSurface
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Cancel", color = p.textSecondary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            }
                        }
                        LiquidPressSurface(
                            onClick = {
                                val storedHash = app.databaseHelper.getSecurityPasscodeHash()
                                if (storedHash != null && app.keyStoreHelper.verifyPasscode(passcodeInput, storedHash)) {
                                    showDeactivateDialog = false
                                    onAuthorizedDeactivate()
                                } else {
                                    try {
                                        app.databaseHelper.recordSecurityEvent(
                                            SecurityEvent(
                                                timestamp = System.currentTimeMillis(),
                                                severity = "WARNING",
                                                eventType = SecurityEventTypes.DISABLE_ATTEMPT,
                                                description = "Incorrect PIN entered during protection deactivation"
                                            )
                                        )
                                        heatmapSummary = loadHeatmapSummary()
                                    } catch (_: Exception) {}
                                    passcodeError = "Incorrect PIN"
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.statusRed
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Deactivate", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    LaunchedEffect(showDeactivateDialog, countdownSeconds) {
                        if (showDeactivateDialog && countdownSeconds > 0) {
                            delay(1000)
                            countdownSeconds = lockManager.startOrGetDeactivationCooldownSeconds()
                        }
                    }

                    Text(
                        text = if (isHardLockout) "Deactivation Locked" else "Deactivate Protection",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isHardLockout) {
                            "Locked by Strict Lock or Risk Hours (${lockManager.riskStartHour}:00 - ${lockManager.riskEndHour}:00)."
                        } else if (countdownSeconds > 0) {
                            "Wait ${StrictLockPolicy.formatCountdownMmSs(countdownSeconds)} before turning off protection."
                        } else {
                            "Cooldown complete. Confirm to turn off protection."
                        },
                        color = p.textSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidPressSurface(
                            onClick = {
                                lockManager.clearDeactivationCooldown()
                                showDeactivateDialog = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.accentBlue
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Keep Active", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                        LiquidPressSurface(
                            onClick = {
                                if (!isHardLockout && countdownSeconds == 0) {
                                    lockManager.clearDeactivationCooldown()
                                    showDeactivateDialog = false
                                    onAuthorizedDeactivate()
                                }
                            },
                            enabled = !isHardLockout && countdownSeconds == 0,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (!isHardLockout && countdownSeconds == 0) p.statusRed else p.nestedSurface
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        isHardLockout -> "Locked"
                                        countdownSeconds > 0 -> StrictLockPolicy.formatCountdownMmSs(countdownSeconds)
                                        else -> "Deactivate"
                                    },
                                    color = if (!isHardLockout && countdownSeconds == 0) Color.White else p.textMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerStatusTile(
    title: String,
    status: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val p = SafeNetColors.current
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isActive) p.statusGreen else p.statusRed)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = status,
            color = p.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactStat(label: String, value: String, color: Color) {
    val p = SafeNetColors.current
    Column {
        Text(value, color = color, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = p.textSecondary, fontSize = 11.sp)
    }
}
