package com.iambest1.steamstore.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.local.AchievementEntity
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import com.iambest1.steamstore.ui.theme.SteamTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameManageScreen(
    onBack: () -> Unit,
    onViewInStore: (Int) -> Unit = {},
    viewModel: GameManageViewModel = hiltViewModel()
) {
    val game by viewModel.game.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val playerCount by viewModel.playerCount.collectAsState()
    var showRefundDialog by remember { mutableStateOf(false) }
    var refundReason by remember { mutableStateOf("") }
    var refundStep by remember { mutableIntStateOf(0) }
    var showGroupDialog by remember { mutableStateOf(false) }
    val groups by viewModel.groups.collectAsState()
    val selectedGroupIds by viewModel.selectedGroupIds.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(game?.name ?: "", color = SteamTextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = SteamTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SteamDarkNavy)
            )
        },
        containerColor = SteamDarkBlue
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header image
            item {
                game?.let { g ->
                    AsyncImage(
                        model = g.headerImage, contentDescription = g.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(460f / 215f).clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Play time card
            item {
                game?.let { g ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(SteamCardBackground).padding(16.dp)
                    ) {
                        Text("游玩时间", color = SteamTextMuted, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(formatPlayTime(g.playTimeMinutes), color = SteamTextPrimary, fontSize = 24.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "入库于 " + java.text.SimpleDateFormat("yyyy年M月d日", java.util.Locale.CHINA).format(java.util.Date(g.purchaseDate)),
                            color = SteamTextMuted, fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (playerCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(SteamCardBackground).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("👥", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("当前在线", color = SteamTextMuted, fontSize = 13.sp)
                            Spacer(modifier = Modifier.weight(1f))
                            Text(formatPlayerCount(playerCount), color = SteamTextPrimary, fontSize = 15.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Button(
                        onClick = { onViewInStore(g.appId) },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary)
                    ) { Text("在商店中查看") }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showRefundDialog = true; refundStep = 0 },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
                    ) { Text("申请退款") }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.loadGameGroupIds(g.id)
                            showGroupDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
                    ) { Text("管理分组") }
                }
            }

            // Achievement progress card
            if (achievements.isNotEmpty()) {
                val total = achievements.size
                val unlocked = achievements.count { it.unlocked }
                val progress = if (total > 0) unlocked.toFloat() / total else 0f

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(SteamCardBackground).padding(16.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("成就进度", color = SteamTextMuted, fontSize = 13.sp)
                            Text("$unlocked / $total", color = SteamTextPrimary, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = SteamLightBlue, trackColor = SteamMediumBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("%.0f%%".format(progress * 100), color = SteamTextMuted, fontSize = 12.sp)
                    }
                }

                item { Text("成就列表", color = SteamTextPrimary, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp)) }

                items(achievements) { achievement -> AchievementItem(achievement) }
            }
        }
    }

    if (showRefundDialog) {
        val reasons = listOf("游戏不好玩", "买错了 / 误购", "我的设备无法运行此游戏", "游戏存在质量问题", "其他原因")
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            containerColor = SteamDarkNavy,
            title = { Text(if (refundStep == 0) "选择退款原因" else "确认退款", color = SteamTextPrimary) },
            text = {
                if (refundStep == 0) {
                    Column {
                        reasons.forEach { reason ->
                            OutlinedButton(
                                onClick = { refundReason = reason; refundStep = 1 },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
                            ) { Text(reason) }
                        }
                    }
                } else {
                    Column {
                        Text("退款原因：$refundReason", color = SteamTextSecondary)
                        Text("退款去向：Steam 钱包", color = SteamTextMuted, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                if (refundStep == 1) {
                    TextButton(onClick = {
                        viewModel.requestRefund(refundReason)
                        showRefundDialog = false
                    }) { Text("确认退款", color = SteamButtonBlue) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showRefundDialog = false }) {
                    Text(if (refundStep == 0) "取消" else "返回", color = SteamTextMuted)
                }
            }
        )
    }

    if (showGroupDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            containerColor = SteamDarkNavy,
            title = { Text("管理分组", color = SteamTextPrimary) },
            text = {
                Column {
                    if (groups.isEmpty()) {
                        Text("暂无分组，请先到管理中添加", color = SteamTextMuted, modifier = Modifier.padding(vertical = 8.dp))
                    } else {
                        groups.forEach { group ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = group.id in selectedGroupIds,
                                    onCheckedChange = { viewModel.toggleGroupSelection(group.id) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(group.name, color = SteamTextPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    game?.let { viewModel.saveGameGroups(it.id) }
                    showGroupDialog = false
                }) { Text("确定", color = SteamButtonBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showGroupDialog = false }) {
                    Text("取消", color = SteamTextMuted)
                }
            }
        )
    }
}

@Composable
private fun AchievementItem(achievement: AchievementEntity) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
            .background(if (achievement.unlocked) SteamCardBackground else SteamCardBackground.copy(alpha = 0.5f))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (achievement.iconUrl.isNotEmpty()) {
            AsyncImage(model = achievement.iconUrl, contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)))
        } else {
            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)).background(SteamMediumBlue), contentAlignment = Alignment.Center) { Text("🏆", fontSize = 18.sp) }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(achievement.displayName, color = if (achievement.unlocked) SteamTextPrimary else SteamTextMuted, fontSize = 13.sp)
            if (achievement.description.isNotEmpty()) {
                Text(achievement.description, color = SteamTextMuted, fontSize = 11.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Text("全球 %.1f%% 的玩家已解锁".format(achievement.globalPercent), color = SteamTextMuted, fontSize = 11.sp)
        }
        if (achievement.unlocked) {
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF66CC33)), contentAlignment = Alignment.Center) { Text("✓", color = Color.White, fontSize = 12.sp) }
        } else {
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(SteamMediumBlue), contentAlignment = Alignment.Center) { Text("🔒", fontSize = 12.sp) }
        }
    }
}

private fun formatPlayTime(minutes: Long): String = when {
    minutes < 60 -> "${minutes} 分钟"
    else -> "%.1f 小时".format(minutes / 60.0)
}

private fun formatPlayerCount(count: Int): String = when {
    count >= 10000 -> "%.1f 万".format(count / 10000.0)
    else -> count.toString()
}
