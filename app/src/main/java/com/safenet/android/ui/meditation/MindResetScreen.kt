package com.safenet.android.ui.meditation

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safenet.android.SafeNetApplication
import com.safenet.android.core.lock.StrictLockPolicy
import com.safenet.android.core.meditation.AmbientSoundPlayer
import com.safenet.android.core.meditation.MindResetNarrationController
import com.safenet.android.core.meditation.MindResetPhase
import com.safenet.android.core.meditation.MindResetPolicy
import com.safenet.android.core.quotes.DailyQuotesRepository
import com.safenet.android.core.state.ProtectionStateManager
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.theme.*
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

@Composable
fun MindResetScreen(
    onReturnToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = SafeNetApplication.instance
    val lockManager = app.strictLockManager
    val db = app.databaseHelper
    val p = SafeNetColors.current

    val details by ProtectionStateManager.instance.details.collectAsState()
    var snapshot by remember { mutableStateOf(lockManager.getMindResetSnapshot()) }

    val todayQuote = remember {
        val epochDay = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        DailyQuotesRepository.getQuoteForEpochDay(epochDay)
    }

    var personalGoals by remember { mutableStateOf(db.getPersonalGoals()) }
    var isEditingGoals by remember { mutableStateOf(false) }

    var isVoicePaused by remember { mutableStateOf(false) }
    var isVoiceMuted by remember { mutableStateOf(false) }
    var isAmbientMuted by remember { mutableStateOf(false) }
    var ambientVolume by remember { mutableStateOf(0.28f) }
    var highlightedGoalIndex by remember { mutableStateOf(-1) }
    var lastNarratedPhase by remember { mutableStateOf<MindResetPhase?>(null) }
    var lastBreathingCueIndex by remember { mutableStateOf(-1) }

    val reducedMotion = remember {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }
    }

    val narration = remember {
        MindResetNarrationController(
            context = context,
            onGoalHighlightChanged = { highlightedGoalIndex = it }
        )
    }
    val ambientPlayer = remember { AmbientSoundPlayer(context) }

    // Block Android Back navigation while the 15-minute Mind Reset cooldown is running
    BackHandler(enabled = !snapshot.isCompleted) {}

    DisposableEffect(lifecycleOwner) {
        ambientPlayer.start()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    snapshot = lockManager.getMindResetSnapshot()
                    if (!isAmbientMuted) ambientPlayer.start()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    ambientPlayer.pause()
                    narration.pause()
                    isVoicePaused = true
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            narration.release()
            ambientPlayer.release()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            snapshot = lockManager.getMindResetSnapshot()
            delay(500L)
        }
    }

    // Trigger exact phase narration when transitioning across the 6 schedule blocks
    LaunchedEffect(snapshot.currentPhase, snapshot.isCompleted) {
        val phase = snapshot.currentPhase
        if (phase != lastNarratedPhase) {
            lastNarratedPhase = phase
            highlightedGoalIndex = -1
            when (phase) {
                MindResetPhase.QUOTE_NARRATION -> narration.speakQuotePhase(todayQuote)
                MindResetPhase.MEDITATION_INTRO -> narration.speakMeditationIntro()
                MindResetPhase.GUIDED_BREATHING -> {
                    lastBreathingCueIndex = 0
                    narration.speakBreathingCue(0, MindResetPolicy.BREATHING_VOICE_CUES[0])
                }
                MindResetPhase.SILENT_MEDITATION -> {
                    narration.pause()
                    isVoicePaused = false
                }
                MindResetPhase.GOALS_NARRATION -> narration.speakGoalsPhase(personalGoals)
                MindResetPhase.FINAL_REFLECTION -> narration.speakFinalReflection()
            }
        }
    }

    // Pace calm guided breathing voice prompts across 03:00–08:00 without forced breath-holds
    LaunchedEffect(snapshot.elapsedSeconds, snapshot.currentPhase) {
        if (snapshot.currentPhase == MindResetPhase.GUIDED_BREATHING && !isVoicePaused && !isVoiceMuted) {
            val cues = MindResetPolicy.BREATHING_VOICE_CUES
            val secInPhase = (snapshot.elapsedSeconds - MindResetPhase.GUIDED_BREATHING.startSecondInclusive).coerceAtLeast(0)
            val cueIndex = (secInPhase / 12) % cues.size
            if (cueIndex != lastBreathingCueIndex) {
                lastBreathingCueIndex = cueIndex
                narration.speakBreathingCue(cueIndex, cues[cueIndex])
            }
        }
    }

    LiquidGlassBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Permanent Protection Header Badge (never disables protection)
            LiquidGlassCard(shape = RoundedCornerShape(20.dp), contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = p.statusGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Permanent Protection Active",
                                color = p.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (SafeNetVpnService.isServiceActive) {
                                    "VPN, DNS & Adult Filter Active"
                                } else {
                                    "Lock Mode & Security Rules Enforced"
                                },
                                color = p.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        text = snapshot.currentPhase.timeRangeLabel,
                        color = p.accentBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Dual Progress Card: Security Cooldown Ring vs Meditation Phase
            LiquidGlassCard(shape = RoundedCornerShape(26.dp), contentPadding = PaddingValues(20.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "SECURITY COOLDOWN",
                        color = p.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    CircularCooldownTimer(
                        remainingSeconds = snapshot.remainingSeconds,
                        progressFraction = snapshot.progressFraction,
                        isCompleted = snapshot.isCompleted
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = snapshot.currentPhase.title,
                        color = p.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (snapshot.isCompleted) {
                            "15-minute reflection complete"
                        } else {
                            "Mind Reset session in progress"
                        },
                        color = p.textSecondary,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Voice & Ambient Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlChip(
                            icon = if (isVoicePaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            label = if (isVoicePaused) "Resume" else "Pause",
                            active = !isVoicePaused,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isVoicePaused) {
                                isVoicePaused = false
                                narration.resume()
                            } else {
                                isVoicePaused = true
                                narration.pause()
                            }
                        }

                        ControlChip(
                            icon = Icons.Outlined.Replay,
                            label = "Replay",
                            active = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            isVoicePaused = false
                            when (snapshot.currentPhase) {
                                MindResetPhase.QUOTE_NARRATION -> narration.speakQuotePhase(todayQuote)
                                MindResetPhase.MEDITATION_INTRO -> narration.speakMeditationIntro()
                                MindResetPhase.GUIDED_BREATHING -> {
                                    val cues = MindResetPolicy.BREATHING_VOICE_CUES
                                    val idx = lastBreathingCueIndex.coerceIn(0, cues.lastIndex)
                                    narration.speakBreathingCue(idx, cues[idx])
                                }
                                MindResetPhase.GOALS_NARRATION -> narration.speakGoalsPhase(personalGoals)
                                MindResetPhase.FINAL_REFLECTION -> narration.speakFinalReflection()
                                MindResetPhase.SILENT_MEDITATION -> narration.replay()
                            }
                        }

                        ControlChip(
                            icon = if (isVoiceMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            label = if (isVoiceMuted) "Unmute" else "Voice",
                            active = !isVoiceMuted,
                            modifier = Modifier.weight(1f)
                        ) {
                            isVoiceMuted = !isVoiceMuted
                            narration.setMuted(isVoiceMuted)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = {
                                isAmbientMuted = !isAmbientMuted
                                ambientPlayer.setMuted(isAmbientMuted)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isAmbientMuted) Icons.Outlined.MusicOff else Icons.Outlined.MusicNote,
                                contentDescription = "Ambient sound toggle",
                                tint = if (isAmbientMuted) p.textMuted else p.accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Slider(
                            value = ambientVolume,
                            onValueChange = {
                                ambientVolume = it
                                ambientPlayer.setVolume(it)
                            },
                            enabled = !isAmbientMuted,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = p.accentBlue,
                                activeTrackColor = p.accentBlue
                            )
                        )
                    }
                }
            }

            // Main Phase Card Content
            when (snapshot.currentPhase) {
                MindResetPhase.QUOTE_NARRATION -> {
                    QuoteMeditationCard(todayQuote = todayQuote)
                }

                MindResetPhase.MEDITATION_INTRO,
                MindResetPhase.GUIDED_BREATHING,
                MindResetPhase.SILENT_MEDITATION -> {
                    GuidedBreathingCard(
                        phase = snapshot.currentPhase,
                        cueText = if (snapshot.currentPhase == MindResetPhase.SILENT_MEDITATION) {
                            "Rest in quiet awareness. Let urges come and go without acting on them."
                        } else {
                            MindResetPolicy.BREATHING_VOICE_CUES[lastBreathingCueIndex.coerceIn(0, MindResetPolicy.BREATHING_VOICE_CUES.lastIndex)]
                        },
                        reducedMotion = reducedMotion
                    )
                }

                MindResetPhase.GOALS_NARRATION -> {
                    GoalsNarrationCard(
                        goals = personalGoals,
                        highlightedIndex = highlightedGoalIndex.let {
                            if (it >= 0) it else MindResetPolicy.scheduledGoalIndex(snapshot.elapsedSeconds)
                        },
                        isEditing = isEditingGoals,
                        onToggleEdit = { isEditingGoals = !isEditingGoals },
                        onSaveGoals = { updated ->
                            personalGoals = updated
                            db.savePersonalGoals(updated)
                            isEditingGoals = false
                        }
                    )
                }

                MindResetPhase.FINAL_REFLECTION -> {
                    FinalReflectionCard(
                        todayQuote = todayQuote,
                        goals = personalGoals,
                        remainingSeconds = snapshot.remainingSeconds,
                        isCompleted = snapshot.isCompleted,
                        protectionStatusText = if (details.isVpnInterfaceUp) {
                            "Protected — VPN, DNS & Adult Filter Active"
                        } else {
                            "Protected — SafeNet Security & Lock Mode Active"
                        }
                    )
                }
            }

            // Personal Goals Quick Access (always editable cleanly without disturbing timer)
            if (snapshot.currentPhase != MindResetPhase.GOALS_NARRATION && snapshot.currentPhase != MindResetPhase.FINAL_REFLECTION) {
                GoalsNarrationCard(
                    goals = personalGoals,
                    highlightedIndex = -1,
                    isEditing = isEditingGoals,
                    onToggleEdit = { isEditingGoals = !isEditingGoals },
                    onSaveGoals = { updated ->
                        personalGoals = updated
                        db.savePersonalGoals(updated)
                        isEditingGoals = false
                    }
                )
            }

            // Permanent Protection Mode: after 15 minutes, return ONLY to protected Dashboard (zero deactivation path)
            if (snapshot.isCompleted) {
                LiquidPressSurface(
                    onClick = {
                        if (lockManager.dismissCompletedMindResetSession()) {
                            onReturnToDashboard()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    containerColor = p.accentBlue
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Return to SafeNet Dashboard",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularCooldownTimer(
    remainingSeconds: Int,
    progressFraction: Float,
    isCompleted: Boolean
) {
    val p = SafeNetColors.current
    val trackColor = p.separator
    val activeColor = if (isCompleted) p.statusGreen else p.accentBlue

    Box(
        modifier = Modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = StrictLockPolicy.formatCountdownMmSs(remainingSeconds),
                color = p.textPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isCompleted) "Ready" else "Remaining",
                color = p.textSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun QuoteMeditationCard(todayQuote: com.safenet.android.core.quotes.DailyQuote) {
    val p = SafeNetColors.current
    LiquidGlassCard(shape = RoundedCornerShape(24.dp)) {
        Text(
            text = "TODAY'S REMINDER",
            color = p.accentBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "\"${todayQuote.quote}\"",
            color = p.textPrimary,
            fontSize = 18.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = todayQuote.lesson,
            color = p.textSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.5.dp, color = p.separator)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = MindResetPolicy.POST_QUOTE_SCRIPT,
            color = p.textPrimary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "— ${MindResetPolicy.QUOTE_SIGNATURE}",
            color = p.textSecondary,
            fontSize = 13.sp,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GuidedBreathingCard(
    phase: MindResetPhase,
    cueText: String,
    reducedMotion: Boolean
) {
    val p = SafeNetColors.current
    val transition = rememberInfiniteTransition(label = "breathingOrb")
    val breathScale by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbScale"
    )
    val effectiveScale = if (reducedMotion || phase == MindResetPhase.SILENT_MEDITATION) 0.86f else breathScale

    LiquidGlassCard(shape = RoundedCornerShape(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size((140 * effectiveScale).dp)
                        .clip(CircleShape)
                        .background(p.accentBlueSoft)
                        .border(1.dp, p.accentBlue.copy(alpha = 0.35f), CircleShape)
                )
                Text(
                    text = when {
                        phase == MindResetPhase.SILENT_MEDITATION -> "Stillness"
                        reducedMotion -> "Breathe"
                        effectiveScale > 0.86f -> "Inhale"
                        else -> "Exhale"
                    },
                    color = p.accentBlue,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = cueText,
                color = p.textPrimary,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Breathe naturally at your own comfortable pace.",
                color = p.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun GoalsNarrationCard(
    goals: List<String>,
    highlightedIndex: Int,
    isEditing: Boolean,
    onToggleEdit: () -> Unit,
    onSaveGoals: (List<String>) -> Unit
) {
    val p = SafeNetColors.current
    var draftGoals by remember(goals, isEditing) {
        mutableStateOf(MindResetPolicy.normalizePersonalGoals(goals))
    }

    LiquidGlassCard(shape = RoundedCornerShape(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MY 5 PERSONAL GOALS",
                color = p.accentBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            TextButton(onClick = onToggleEdit) {
                Text(
                    text = if (isEditing) "Cancel" else "Edit",
                    color = p.accentBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until 5) {
                    OutlinedTextField(
                        value = draftGoals[i],
                        onValueChange = { updated ->
                            draftGoals = draftGoals.toMutableList().also { it[i] = updated }
                        },
                        label = { Text("Goal ${i + 1}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accentBlue,
                            unfocusedBorderColor = p.separator
                        )
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LiquidPressSurface(
                    onClick = { onSaveGoals(draftGoals) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = p.accentBlue
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save Goals",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            val normalized = MindResetPolicy.normalizePersonalGoals(goals)
            if (normalized.all { it.isBlank() }) {
                Text(
                    text = "Tap Edit to add up to five personal goals to remind yourself what matters most.",
                    color = p.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    normalized.forEachIndexed { idx, goal ->
                        val isHighlighted = idx == highlightedIndex && goal.isNotBlank()
                        val bgColor by animateColorAsState(
                            targetValue = if (isHighlighted) p.accentBlueSoft else p.nestedSurface,
                            label = "goalHighlight"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgColor)
                                .then(
                                    if (isHighlighted) {
                                        Modifier.border(1.dp, p.accentBlue, RoundedCornerShape(12.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                color = if (isHighlighted) p.accentBlue else p.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (goal.isBlank()) "Not set" else goal,
                                color = if (goal.isBlank()) p.textMuted else p.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinalReflectionCard(
    todayQuote: com.safenet.android.core.quotes.DailyQuote,
    goals: List<String>,
    remainingSeconds: Int,
    isCompleted: Boolean,
    protectionStatusText: String
) {
    val p = SafeNetColors.current
    LiquidGlassCard(shape = RoundedCornerShape(24.dp)) {
        Text(
            text = "FINAL REFLECTION",
            color = p.accentBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = MindResetPolicy.FINAL_REFLECTION_SCRIPT,
            color = p.textPrimary,
            fontSize = 16.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.5.dp, color = p.separator)
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "\"${todayQuote.quote}\"",
            color = p.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "— ${MindResetPolicy.QUOTE_SIGNATURE}",
            color = p.textSecondary,
            fontSize = 12.sp,
            fontStyle = FontStyle.Italic
        )

        val nonEmptyGoals = MindResetPolicy.normalizePersonalGoals(goals).filter { it.isNotBlank() }
        if (nonEmptyGoals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            nonEmptyGoals.forEachIndexed { index, g ->
                Text(
                    text = "${index + 1}. $g",
                    color = p.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.5.dp, color = p.separator)
        Spacer(modifier = Modifier.height(12.dp))

        SummaryLine("Meditation status", if (isCompleted) "Completed" else "In Progress", if (isCompleted) p.statusGreen else p.accentBlue)
        SummaryLine("Cooldown remaining", StrictLockPolicy.formatCountdownMmSs(remainingSeconds), p.textPrimary)
        SummaryLine("Protection status", protectionStatusText, p.statusGreen)
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color) {
    val p = SafeNetColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = p.textSecondary, fontSize = 12.sp)
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = SafeNetColors.current
    LiquidPressSurface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        containerColor = if (active) p.accentBlueSoft else p.nestedSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) p.accentBlue else p.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = if (active) p.accentBlue else p.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
