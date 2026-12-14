package com.safenet.android.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.safenet.android.SafeNetApplication
import com.safenet.android.ui.theme.*

class BlockedActivity : ComponentActivity() {

    companion object {
        const val EXTRA_BLOCKED_TARGET = "extra_blocked_target"
        const val EXTRA_BLOCKED_REASON = "extra_blocked_reason"
        const val EXTRA_CATEGORY_LABEL = "extra_category_label"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val target = intent.getStringExtra(EXTRA_BLOCKED_TARGET) ?: "Restricted content"
        val reason = intent.getStringExtra(EXTRA_BLOCKED_REASON) ?: "Blocked by SafeNet"
        val categoryLabel = intent.getStringExtra(EXTRA_CATEGORY_LABEL) ?: "Protection"

        val lockManager = SafeNetApplication.instance.strictLockManager
        val cleanDays = lockManager.getCleanDays()
        val totalBlocked = lockManager.getAccessibilityBlocksCount()
        val mode = try {
            AppearanceMode.valueOf(lockManager.appearanceMode)
        } catch (_: Exception) {
            AppearanceMode.LIGHT
        }

        setContent {
            SafeNetTheme(appearanceMode = mode) {
                val p = SafeNetColors.current

                LiquidGlassBackground {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidGlassCard(
                            elevated = true,
                            shape = RoundedCornerShape(26.dp),
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(p.statusRedSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = "Blocked",
                                        tint = p.statusRed,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "Access Blocked",
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.textPrimary
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = categoryLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = p.accentBlue
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = reason,
                                    fontSize = 14.sp,
                                    color = p.textSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = target,
                                    fontSize = 12.sp,
                                    color = p.textMuted,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                HorizontalDivider(color = p.divider)

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${cleanDays}d", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = p.statusGreen)
                                        Text("Clean streak", fontSize = 12.sp, color = p.textSecondary)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(totalBlocked.toString(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                                        Text("Blocked", fontSize = 12.sp, color = p.textSecondary)
                                    }
                                }

                                Spacer(modifier = Modifier.height(22.dp))

                                LiquidPressSurface(
                                    onClick = {
                                        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                            addCategory(Intent.CATEGORY_HOME)
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        }
                                        startActivity(homeIntent)
                                        finish()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    containerColor = p.accentBlue
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 13.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Return Home",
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
            }
        }
    }
}
