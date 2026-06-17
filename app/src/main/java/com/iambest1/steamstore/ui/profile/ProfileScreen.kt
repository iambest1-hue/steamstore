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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import com.iambest1.steamstore.ui.theme.SteamTextSecondary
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
    var sliderMax by remember(playTimeConfig) { mutableStateOf(playTimeConfig.maxMinutes) }
    var showAvatarPicker by remember { mutableStateOf(false) }
    var showDonationDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var donationAmount by remember { mutableStateOf(1.0) }
    var donationResultText by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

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
            val nextTopUp = getNextTopUpText(user?.lastTopUpTime ?: 0, user?.autoTopUpFrequency ?: "daily")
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

        Spacer(modifier = Modifier.height(12.dp))

        // Donation card
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SteamMediumBlue).padding(20.dp)
        ) {
            Text("🎮 玩爽了，支持一下", color = SteamTextPrimary, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text("如果这个应用给你带来了快乐，欢迎支持一下开发者", color = SteamTextMuted, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = { showDonationDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamLightBlue)
            ) { Text("☕ 支持一下") }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Top-up settings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SteamMediumBlue)
                .padding(20.dp)
        ) {
            Text("每天自动到账", color = SteamTextPrimary, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(16.dp))

            // Amount
            var amountText by remember(user?.autoTopUpAmount) {
                mutableStateOf(user?.autoTopUpAmount?.toInt()?.toString() ?: "50")
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                label = { Text("每天可支配的零花钱（元），上限1000") },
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

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (amount > 0 && amount <= 1000) {
                        viewModel.updateTopUpSettings(amount, "daily")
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
                "游戏时长的增加是随机数，同时会随机触发游戏成就的解锁",
                color = SteamTextMuted, fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(20.dp))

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
                    val intVal = v.toInt().coerceAtLeast(1)
                    sliderMax = intVal
                    viewModel.updatePlayTimeConfig(intVal)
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

        // Cache management
        var cacheSize by remember { mutableStateOf(-1L) }
        var isClearingCache by remember { mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                cacheSize = getCacheSize(context.cacheDir)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SteamMediumBlue).padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("缓存管理", color = SteamTextPrimary, fontSize = 16.sp)
                Text(
                    when {
                        cacheSize < 0 -> "计算中..."
                        cacheSize < 1024 -> "$cacheSize B"
                        cacheSize < 1024 * 1024 -> "%.1f KB".format(cacheSize / 1024.0)
                        else -> "%.1f MB".format(cacheSize / (1024.0 * 1024.0))
                    },
                    color = SteamTextSecondary,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("包括图片缓存、网络缓存等", color = SteamTextMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    isClearingCache = true
                    scope.launch(Dispatchers.IO) {
                        context.cacheDir.deleteRecursively()
                        context.cacheDir.mkdirs()
                        cacheSize = 0
                        isClearingCache = false
                        snackbarHostState.showSnackbar("缓存已清理")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                enabled = cacheSize > 0 && !isClearingCache,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
            ) {
                Text(if (isClearingCache) "清理中..." else "清理缓存")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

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

    SnackbarHost(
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

    // Donation result
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.donationResult.collect { result ->
            donationResultText = result
        }
    }

    // Amount selection dialog
    if (showDonationDialog) {
        val amounts = listOf(1.0, 3.0, 6.0)
        var selectedAmount by remember { mutableStateOf(1.0) }
        var customAmount by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDonationDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    donationAmount = if (customAmount.isNotBlank()) (customAmount.toDoubleOrNull() ?: 1.0).coerceIn(1.0, 999.0) else selectedAmount
                    showDonationDialog = false
                    showPaymentDialog = true
                }) { Text("下一步", color = SteamLightBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showDonationDialog = false }) { Text("取消", color = SteamTextSecondary) }
            },
            containerColor = SteamDarkNavy,
            title = { Text("选择金额", color = SteamTextPrimary) },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        amounts.forEach { a ->
                            OutlinedButton(
                                onClick = { selectedAmount = a; customAmount = "" },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (selectedAmount == a && customAmount.isEmpty()) SteamLightBlue else SteamTextSecondary
                                )
                            ) { Text("¥%.0f".format(a)) }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customAmount,
                        onValueChange = { v ->
                            customAmount = v.filter { c -> c.isDigit() || c == '.' }
                            if (customAmount.isNotBlank()) selectedAmount = 0.0
                        },
                        label = { Text("自定义金额") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SteamLightBlue, unfocusedBorderColor = SteamTextMuted,
                            focusedLabelColor = SteamLightBlue, unfocusedLabelColor = SteamTextMuted,
                            cursorColor = SteamLightBlue, focusedTextColor = SteamTextPrimary, unfocusedTextColor = SteamTextPrimary
                        )
                    )
                }
            }
        )
    }

    // Payment method dialog
    if (showPaymentDialog) {
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("取消", color = SteamTextSecondary) }
            },
            containerColor = SteamDarkNavy,
            title = { Text("选择支付方式", color = SteamTextPrimary) },
            text = {
                Column {
                    Text("捐赠金额：¥%.2f".format(donationAmount), color = SteamTextMuted, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.donate(context, donationAmount, "alipay")
                            showPaymentDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamLightBlue)
                    ) { Text("支付宝") }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.donate(context, donationAmount, "wechat")
                            showPaymentDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamLightBlue)
                    ) { Text("微信支付") }
                }
            }
        )
    }

    // Success dialog
    if (donationResultText.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { donationResultText = "" },
            containerColor = SteamDarkNavy,
            title = { Text("🎉 感谢支持！", color = SteamTextPrimary) },
            text = { Text(donationResultText, color = SteamTextMuted) },
            confirmButton = {
                TextButton(onClick = { donationResultText = "" }) { Text("确定", color = SteamLightBlue) }
            }
        )
    }
}

private fun getNextTopUpText(lastTopUpTime: Long, frequency: String): String {
    val intervalMs = when (frequency) {
        "daily" -> 24L * 60 * 60 * 1000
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

private fun getCacheSize(dir: java.io.File): Long {
    if (!dir.exists()) return 0
    return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}
