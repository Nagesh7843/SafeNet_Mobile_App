package com.safenet.android.ui.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.safenet.android.SafeNetApplication
import com.safenet.android.domain.model.BlockEvent
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ReportsScreen(
    modifier: Modifier = Modifier
) {
    val app = SafeNetApplication.instance
    val db = app.databaseHelper
    val filterEngine = SafeNetVpnService.filterEngine
    val p = SafeNetColors.current

    var blockEvents by remember { mutableStateOf<List<BlockEvent>>(emptyList()) }
    var adultBlocked by remember { mutableStateOf(filterEngine.adultQueriesBlocked.get()) }
    var malwareBlocked by remember { mutableStateOf(filterEngine.malwareQueriesBlocked.get()) }
    var phishingBlocked by remember { mutableStateOf(filterEngine.phishingQueriesBlocked.get()) }

    var showPurgeConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        blockEvents = db.getRecentBlockEvents()
        adultBlocked = filterEngine.adultQueriesBlocked.get()
        malwareBlocked = filterEngine.malwareQueriesBlocked.get()
        phishingBlocked = filterEngine.phishingQueriesBlocked.get()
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
        item {
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CategoryStatCol("Adult", adultBlocked.toString(), p.statusRed)
                    CategoryStatCol("Malware", malwareBlocked.toString(), p.statusAmber)
                    CategoryStatCol("Phishing", phishingBlocked.toString(), p.accentBlue)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidSectionHeader("RECENT BLOCKS")
                Text(
                    text = "Clear",
                    color = p.statusRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable { showPurgeConfirmation = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (blockEvents.isEmpty()) {
            item {
                LiquidGlassCard(shape = RoundedCornerShape(20.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text("No blocked events yet", color = p.textSecondary, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(blockEvents) { event ->
                BlockEventRow(event = event)
            }
        }
    }

    if (showPurgeConfirmation) {
        Dialog(onDismissRequest = { showPurgeConfirmation = false }) {
            LiquidGlassDialogCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Text("Clear Activity", color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Delete recorded block logs? Active policies remain unchanged.",
                    color = p.textSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = { showPurgeConfirmation = false },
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
                            db.purgeEventHistory()
                            blockEvents = emptyList()
                            showPurgeConfirmation = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.statusRed
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Clear", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryStatCol(label: String, value: String, color: Color) {
    val p = SafeNetColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = p.textSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun BlockEventRow(event: BlockEvent) {
    val p = SafeNetColors.current
    val dateFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val formattedTime = remember(event.timestamp) { dateFormat.format(Date(event.timestamp)) }

    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(event.domain, color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(event.category.title, color = p.textSecondary, fontSize = 12.sp)
            }
            Text(formattedTime, color = p.textMuted, fontSize = 12.sp)
        }
    }
}
