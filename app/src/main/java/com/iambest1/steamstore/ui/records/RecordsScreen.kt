package com.iambest1.steamstore.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.repository.UnlockedAchievementRecord
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamLightBlue

import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import com.iambest1.steamstore.ui.theme.SteamTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    viewModel: RecordsViewModel = hiltViewModel()
) {
    val playTimeLogs by viewModel.playTimeLogs.collectAsState()
    val achievementRecords by viewModel.achievementRecords.collectAsState()
    val todayAddedMinutes by viewModel.todayAddedMinutes.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("增加时长记录", "成就解锁记录")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SteamDarkBlue)
    ) {
        TopAppBar(
            title = { Text("记录", color = SteamTextPrimary) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = SteamDarkBlue,
                titleContentColor = SteamTextPrimary
            )
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SteamCardBackground,
            contentColor = SteamLightBlue,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = SteamLightBlue
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            "$title（${if (index == 0) playTimeLogs.size else achievementRecords.size}）",
                            color = if (selectedTab == index) SteamLightBlue else SteamTextSecondary,
                            fontSize = 14.sp
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> PlayTimeLogsTab(
                logs = playTimeLogs,
                todayAddedMinutes = todayAddedMinutes,
                onRefresh = { viewModel.refresh() }
            )
            1 -> AchievementRecordsTab(
                records = achievementRecords,
                onRefresh = { viewModel.refresh() }
            )
        }
    }
}

@Composable
private fun PlayTimeLogsTab(
    logs: List<PlayTimeLogDisplay>,
    todayAddedMinutes: Int,
    onRefresh: () -> Unit
) {
    val maxMinutes = 60_000
    val isCapped = todayAddedMinutes >= maxMinutes

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(SteamCardBackground)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            if (isCapped) "今日已达上限" else "今日增加时长",
                            color = if (isCapped) SteamLightBlue else SteamTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (isCapped) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "%.1f".format(todayAddedMinutes / 60.0),
                            color = if (isCapped) SteamLightBlue else SteamTextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            " / 1000 小时",
                            color = SteamTextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.Bottom).padding(bottom = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "每次触摸屏幕随机增加游戏时长",
                    color = SteamTextMuted, fontSize = 12.sp
                )
                TextButton(onClick = onRefresh) {
                    Text("刷新", color = SteamLightBlue, fontSize = 13.sp)
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Text(
                    "暂无记录",
                    color = SteamTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            itemsIndexed(logs.take(50)) { index, log ->
                PlayTimeLogCard(index = index + 1, log = log)
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AchievementRecordsTab(
    records: List<UnlockedAchievementRecord>,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "每次增加时长可概率解锁成就",
                    color = SteamTextMuted, fontSize = 12.sp
                )
                TextButton(onClick = onRefresh) {
                    Text("刷新", color = SteamLightBlue, fontSize = 13.sp)
                }
            }
        }

        if (records.isEmpty()) {
            item {
                Text(
                    "暂无记录",
                    color = SteamTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            itemsIndexed(records.take(50)) { index, record ->
                AchievementRecordCard(index = index + 1, record = record)
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PlayTimeLogCard(index: Int, log: PlayTimeLogDisplay) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$index.",
            color = SteamTextMuted, fontSize = 12.sp,
            modifier = Modifier.width(28.dp)
        )
        AsyncImage(
            model = log.gameHeaderImage,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp, 32.dp)
                .clip(RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(log.gameName, color = SteamTextMuted, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "时长 +${log.addedMinutes}分钟",
                color = SteamLightBlue, fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(1.dp))
            val dateStr = remember(log.timestamp) {
                if (log.timestamp > 0) {
                    SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.CHINA)
                        .format(Date(log.timestamp))
                } else ""
            }
            if (dateStr.isNotEmpty()) {
                Text(dateStr, color = SteamTextMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun AchievementRecordCard(index: Int, record: UnlockedAchievementRecord) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            "$index.",
            color = SteamTextMuted, fontSize = 12.sp,
            modifier = Modifier.width(28.dp)
        )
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
