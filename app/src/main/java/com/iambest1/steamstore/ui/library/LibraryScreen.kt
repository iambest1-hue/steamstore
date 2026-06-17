@file:OptIn(ExperimentalFoundationApi::class)

package com.iambest1.steamstore.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.local.OwnedGameEntity
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    onGameClick: (Int) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val filteredGames by viewModel.filteredGames.collectAsState()
    val games by viewModel.games.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val selectedGroupId by viewModel.selectedGroupId.collectAsState()
    val editingGameGroupIds by viewModel.editingGameGroupIds.collectAsState()

    var showManageDialog by remember { mutableStateOf(false) }
    var assignTarget by remember { mutableStateOf<OwnedGameEntity?>(null) }
    var renamingGroupId by remember { mutableStateOf(-1L) }
    var renameText by remember { mutableStateOf("") }
    var newGroupName by remember { mutableStateOf("") }
    var deleteConfirmGroupId by remember { mutableStateOf(-1L) }

    LaunchedEffect(Unit) {
        viewModel.refreshGroupAssignments()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SteamDarkBlue)
            .statusBarsPadding()
    ) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = viewModel::onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            placeholder = { Text("搜索游戏", color = SteamTextMuted) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = SteamTextMuted)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "清空", tint = SteamTextMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(4.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = SteamTextPrimary,
                unfocusedTextColor = SteamTextPrimary,
                focusedBorderColor = SteamLightBlue,
                unfocusedBorderColor = SteamDarkNavy,
                cursorColor = SteamLightBlue,
                focusedContainerColor = SteamDarkNavy,
                unfocusedContainerColor = SteamDarkNavy
            )
        )

        // Group chip row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                GroupChip(
                    label = "管理",
                    selected = false,
                    onClick = { showManageDialog = true }
                )
            }
            item {
                GroupChip(
                    label = "全部",
                    selected = selectedGroupId == null,
                    onClick = { viewModel.onGroupSelected(null) }
                )
            }
            items(groups, key = { it.id }) { group ->
                GroupChip(
                    label = group.name,
                    selected = selectedGroupId == group.id,
                    onClick = { viewModel.onGroupSelected(group.id) }
                )
            }
        }

        // Content
        when {
            searchQuery.isNotBlank() && filteredGames.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("没有找到相关游戏", color = SteamTextMuted)
                }
            }
            selectedGroupId != null && filteredGames.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("该分组下暂无游戏", color = SteamTextMuted)
                }
            }
            games.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("游戏库为空", color = SteamTextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "去商店逛逛，购买你喜欢的游戏吧",
                        color = SteamTextMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)
                ) {
                    items(filteredGames, key = { it.id }) { game ->
                        LibraryGameItem(
                            game = game,
                            onClick = { onGameClick(game.appId) },
                            onLongClick = { assignTarget = game }
                        )
                    }
                }
            }
        }
    }

    // Group manage dialog
    if (showManageDialog) {
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            containerColor = SteamDarkNavy,
            title = { Text("管理分组", color = SteamTextPrimary) },
            text = {
                Column {
                    if (groups.isEmpty()) {
                        Text("暂无分组", color = SteamTextMuted, modifier = Modifier.padding(vertical = 8.dp))
                    } else {
                        groups.forEach { group ->
                            if (renamingGroupId == group.id) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = renameText,
                                        onValueChange = { renameText = it },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(4.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = SteamTextPrimary,
                                            unfocusedTextColor = SteamTextPrimary,
                                            focusedBorderColor = SteamLightBlue,
                                            unfocusedBorderColor = SteamLightBlue,
                                            cursorColor = SteamLightBlue,
                                            focusedContainerColor = SteamDarkBlue,
                                            unfocusedContainerColor = SteamDarkBlue
                                        )
                                    )
                                    IconButton(onClick = {
                                        viewModel.renameGroup(group.id, renameText)
                                        renamingGroupId = -1L
                                    }) {
                                        Icon(Icons.Filled.Check, contentDescription = "确认", tint = SteamLightBlue)
                                    }
                                    IconButton(onClick = { renamingGroupId = -1L }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "取消", tint = SteamTextMuted)
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(group.name, color = SteamTextPrimary, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        renameText = group.name
                                        renamingGroupId = group.id
                                    }) { Text("重命名", color = SteamLightBlue, fontSize = 12.sp) }
                                    TextButton(onClick = { deleteConfirmGroupId = group.id }) {
                                        Text("删除", color = SteamTextMuted, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Create new group
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newGroupName,
                            onValueChange = { newGroupName = it },
                            placeholder = { Text("新建分组", color = SteamTextMuted) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(4.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = SteamTextPrimary,
                                unfocusedTextColor = SteamTextPrimary,
                                focusedBorderColor = SteamLightBlue,
                                unfocusedBorderColor = SteamLightBlue,
                                cursorColor = SteamLightBlue,
                                focusedContainerColor = SteamDarkBlue,
                                unfocusedContainerColor = SteamDarkBlue
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.createGroup(newGroupName)
                                newGroupName = ""
                            },
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamButtonBlue)
                        ) { Text("新建") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageDialog = false }) {
                    Text("关闭", color = SteamButtonBlue)
                }
            }
        )
    }

    // Delete confirmation
    if (deleteConfirmGroupId != -1L) {
        val groupName = groups.find { it.id == deleteConfirmGroupId }?.name ?: ""
        AlertDialog(
            onDismissRequest = { deleteConfirmGroupId = -1L },
            containerColor = SteamDarkNavy,
            title = { Text("删除分组", color = SteamTextPrimary) },
            text = {
                Text("确定要删除分组「$groupName」吗？游戏不会被删除。", color = SteamTextMuted)
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteGroup(deleteConfirmGroupId)
                    if (renamingGroupId == deleteConfirmGroupId) renamingGroupId = -1L
                    deleteConfirmGroupId = -1L
                }) { Text("删除", color = SteamTextMuted) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmGroupId = -1L }) {
                    Text("取消", color = SteamButtonBlue)
                }
            }
        )
    }

    // Group assignment dialog
    if (assignTarget != null) {
        val game = assignTarget!!
        LaunchedEffect(game) {
            viewModel.loadGameGroupsForEditing(game.id)
        }

        AlertDialog(
            onDismissRequest = { assignTarget = null },
            containerColor = SteamDarkNavy,
            title = { Text("分配分组", color = SteamTextPrimary) },
            text = {
                Column {
                    Text(game.name, color = SteamTextMuted, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (groups.isEmpty()) {
                        Text("暂无分组，请先到管理中添加", color = SteamTextMuted)
                    } else {
                        groups.forEach { group ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleGameGroup(group.id) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = group.id in editingGameGroupIds,
                                    onCheckedChange = { viewModel.toggleGameGroup(group.id) }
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
                    viewModel.setGameGroups(game.id)
                    assignTarget = null
                }) { Text("确定", color = SteamButtonBlue) }
            },
            dismissButton = {
                TextButton(onClick = { assignTarget = null }) {
                    Text("取消", color = SteamTextMuted)
                }
            }
        )
    }
}

@Composable
private fun GroupChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) SteamLightBlue else SteamDarkNavy,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) SteamTextPrimary else SteamTextMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LibraryGameItem(
    game: OwnedGameEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        AsyncImage(
            model = game.headerImage,
            contentDescription = game.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(460f / 215f)
        )
        Text(
            text = game.name,
            color = SteamTextPrimary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)
        )
        Text(
            text = formatPlayTime(game.playTimeMinutes),
            color = SteamTextMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp)
        )
        Text(
            text = "入库于 " + SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(Date(game.purchaseDate)),
            color = SteamTextMuted,
            fontSize = 10.sp,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
        )
    }
}

private fun formatPlayTime(minutes: Long): String = when {
    minutes < 60 -> "${minutes} 分钟"
    else -> "%.1f 小时".format(minutes / 60.0)
}
