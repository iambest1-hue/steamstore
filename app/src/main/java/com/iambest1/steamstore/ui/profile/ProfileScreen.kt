package com.iambest1.steamstore.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import com.iambest1.steamstore.ui.theme.SteamTextSecondary
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.data.repository.UnlockedAchievementRecord
import com.iambest1.steamstore.util.SteamAvatars
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onTransactionClick: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsState()
    val playTimeConfig by viewModel.playTimeConfig.collectAsState()
    var sliderMin by remember(playTimeConfig) { mutableStateOf(playTimeConfig.minMinutes) }
    var sliderMax by remember(playTimeConfig) { mutableStateOf(playTimeConfig.maxMinutes) }
    var showAvatarPicker by remember { mutableStateOf(false) }
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SteamDarkBlue).statusBarsPadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

        // Avatar
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(SteamMediumBlue)
                .clickable { showAvatarPicker = true },
            contentAlignment = Alignment.Center
        ) {
            if (user?.avatarUrl.isNullOrEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = SteamLightBlue
                )
            } else {
                AsyncImage(
                    model = user?.avatarUrl,
                    contentDescription = "头像",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("点击更换头像", color = SteamTextMuted, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(12.dp))

        // Username
        Text(
            text = user?.userName ?: "",
            style = MaterialTheme.typography.headlineMedium,
            color = SteamTextPrimary
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Balance card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SteamMediumBlue)
                .padding(20.dp)
        ) {
            Text("钱包余额", color = SteamTextMuted, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "¥ %.2f".format(user?.balance ?: 0.0),
                color = SteamTextPrimary,
                fontSize = 28.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            val nextTopUp = getNextTopUpText(user?.lastTopUpTime ?: 0, user?.autoTopUpFrequency ?: "weekly")
            Text(
                text = "下次到账：$nextTopUp（¥%.0f）".format(user?.autoTopUpAmount ?: 0.0),
                color = SteamTextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Transaction history button
        OutlinedButton(
            onClick = onTransactionClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamLightBlue)
        ) { Text("📋 交易记录") }

        Spacer(modifier = Modifier.height(24.dp))

        // Top-up settings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SteamMediumBlue)
                .padding(20.dp)
        ) {
            Text("自动到账设置", color = SteamTextPrimary, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))

            // Amount
            var amountText by remember(user?.autoTopUpAmount) {
                mutableStateOf(user?.autoTopUpAmount?.toInt()?.toString() ?: "200")
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                label = { Text("每次到账金额（¥）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SteamLightBlue,
                    unfocusedBorderColor = SteamTextMuted,
                    focusedLabelColor = SteamLightBlue,
                    unfocusedLabelColor = SteamTextMuted,
                    cursorColor = SteamLightBlue,
                    focusedTextColor = SteamTextPrimary,
                    unfocusedTextColor = SteamTextPrimary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Frequency
            var selectedFrequency by remember(user?.autoTopUpFrequency) {
                mutableStateOf(user?.autoTopUpFrequency ?: "weekly")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedFrequency == "weekly",
                    onClick = { selectedFrequency = "weekly" },
                    label = { Text("每周") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SteamLightBlue,
                        selectedLabelColor = SteamDarkBlue
                    )
                )
                FilterChip(
                    selected = selectedFrequency == "monthly",
                    onClick = { selectedFrequency = "monthly" },
                    label = { Text("每月") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SteamLightBlue,
                        selectedLabelColor = SteamDarkBlue
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (amount > 0) {
                        viewModel.updateTopUpSettings(amount, selectedFrequency)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("保存设置")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Play time simulation settings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SteamMediumBlue)
                .padding(20.dp)
        ) {
            Text("游戏时长模拟", color = SteamTextPrimary, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "点击任意界面随机增加某款游戏的时长",
                color = SteamTextMuted, fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Min slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("最小增加", color = SteamTextSecondary, fontSize = 14.sp)
                Text(
                    "${sliderMin} 分钟",
                    color = SteamTextPrimary,
                    fontSize = 14.sp
                )
            }
            Slider(
                value = sliderMin.toFloat(),
                onValueChange = { v ->
                    val intVal = v.toInt().coerceAtMost(sliderMax - 1)
                    sliderMin = intVal
                    viewModel.updatePlayTimeConfig(intVal, sliderMax)
                },
                valueRange = 0f..600f,
                steps = 599,
                colors = SliderDefaults.colors(
                    thumbColor = SteamLightBlue,
                    activeTrackColor = SteamLightBlue,
                    inactiveTrackColor = SteamDarkNavy
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Max slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("最大增加", color = SteamTextSecondary, fontSize = 14.sp)
                Text(
                    "${sliderMax} 分钟",
                    color = SteamTextPrimary,
                    fontSize = 14.sp
                )
            }
            Slider(
                value = sliderMax.toFloat(),
                onValueChange = { v ->
                    val intVal = v.toInt().coerceAtLeast(sliderMin + 1)
                    sliderMax = intVal
                    viewModel.updatePlayTimeConfig(sliderMin, intVal)
                },
                valueRange = 0f..600f,
                steps = 599,
                colors = SliderDefaults.colors(
                    thumbColor = SteamLightBlue,
                    activeTrackColor = SteamLightBlue,
                    inactiveTrackColor = SteamDarkNavy
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Data backup section
        val backupViewModel = hiltViewModel<BackupViewModel>()
        val context = androidx.compose.ui.platform.LocalContext.current
        val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
        ) { uri ->
            uri?.let { backupViewModel.importData(it) }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SteamMediumBlue).padding(16.dp)
        ) {
            Text("数据备份", color = SteamTextPrimary, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text("导出包含游戏库、心愿单、交易记录、成就等所有数据", color = SteamTextMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { backupViewModel.exportData() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamLightBlue)
                ) { Text("导出数据") }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
                ) { Text("导入数据") }
            }
        }

        // Collect export/import messages
        androidx.compose.runtime.LaunchedEffect(Unit) {
            backupViewModel.message.collect { snackbarHostState.showSnackbar(it) }
        }

        // Handle export share
        androidx.compose.runtime.LaunchedEffect(Unit) {
            backupViewModel.exportUri.collect { uri ->
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(intent, "导出数据"))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Achievement records
        val records by viewModel.achievementRecords.collectAsState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SteamMediumBlue)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("成就记录（${records.size}）", color = SteamTextPrimary, fontSize = 16.sp)
                androidx.compose.material3.TextButton(onClick = { viewModel.refreshAchievementRecords() }) {
                    Text("刷新", color = SteamLightBlue, fontSize = 13.sp)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("每次增加时长可概率解锁成就", color = SteamTextMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(12.dp))

            if (records.isEmpty()) {
                Text(
                    "尚无成就记录，增加游戏时长可概率解锁",
                    color = SteamTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                records.take(50).forEach { record ->
                    AchievementRecordCard(record = record)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "V0.2 · 模拟演示 · 非真实Steam账号",
            color = SteamTextMuted,
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = { viewModel.logout() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
        ) {
            Text("退出登录")
        }
    }

    androidx.compose.material3.SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
    )
    }

    // Avatar picker bottom sheet
    if (showAvatarPicker) {
        ModalBottomSheet(
            onDismissRequest = { showAvatarPicker = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = SteamMediumBlue
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("选择头像", color = SteamTextPrimary, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(16.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(300.dp)
                ) {
                    items(SteamAvatars.avatarList) { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .border(
                                    width = if (url == user?.avatarUrl) 2.dp else 0.dp,
                                    color = if (url == user?.avatarUrl) SteamLightBlue else SteamMediumBlue,
                                    shape = CircleShape
                                )
                                .clickable {
                                    viewModel.setAvatar(url)
                                    showAvatarPicker = false
                                }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

private fun getNextTopUpText(lastTopUpTime: Long, frequency: String): String {
    val intervalMs = when (frequency) {
        "weekly" -> 7L * 24 * 60 * 60 * 1000
        "monthly" -> 30L * 24 * 60 * 60 * 1000
        else -> return "未知"
    }
    val nextTime = if (lastTopUpTime == 0L) {
        System.currentTimeMillis() + intervalMs
    } else {
        lastTopUpTime + intervalMs
    }
    val sdf = SimpleDateFormat("M月d日", Locale.CHINA)
    return sdf.format(Date(nextTime))
}

@Composable
private fun AchievementRecordCard(record: UnlockedAchievementRecord) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Game header image
        AsyncImage(
            model = record.gameHeaderImage,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp, 32.dp)
                .clip(RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(record.gameName, color = SteamTextMuted, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (record.achievementIconUrl.isNotEmpty()) {
                    AsyncImage(
                        model = record.achievementIconUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    Text("🏆", fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    record.achievementDisplayName,
                    color = SteamTextPrimary,
                    fontSize = 13.sp
                )
            }
            if (record.achievementDescription.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    record.achievementDescription,
                    color = SteamTextSecondary,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            val dateStr = remember(record.unlockTime) {
                if (record.unlockTime > 0) {
                    SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.CHINA)
                        .format(Date(record.unlockTime))
                } else ""
            }
            if (dateStr.isNotEmpty()) {
                Text(dateStr, color = SteamTextMuted, fontSize = 10.sp)
            }
        }
    }
}
