package com.iambest1.steamstore.ui.wishlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.local.WishlistEntity
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDiscountGreen
import com.iambest1.steamstore.ui.theme.SteamDiscountText
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary

@Composable
fun WishlistScreen(
    onGameClick: (Int) -> Unit,
    viewModel: WishlistViewModel = hiltViewModel()
) {
    val wishlist by viewModel.wishlist.collectAsState()
    var itemToRemove by remember { mutableStateOf<WishlistEntity?>(null) }

    Box(
        modifier = Modifier.fillMaxSize().background(SteamDarkBlue).statusBarsPadding()
    ) {
        if (wishlist.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("心愿单为空", color = SteamTextPrimary, style = MaterialTheme.typography.titleLarge)
                Text("浏览商店，将感兴趣的游戏加入心愿单", color = SteamTextMuted, modifier = Modifier.padding(top = 8.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(wishlist, key = { it.id }) { item ->
                    WishlistItem(
                        item = item,
                        onClick = { onGameClick(item.appId) },
                        onRemove = { itemToRemove = item }
                    )
                }
            }
        }
    }

    itemToRemove?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToRemove = null },
            containerColor = SteamCardBackground,
            title = { Text("移除心愿单", color = SteamTextPrimary) },
            text = { Text("确定要将「${item.name}」从心愿单中移除吗？", color = SteamTextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.remove(item.appId)
                    itemToRemove = null
                }) { Text("确认移除", color = SteamButtonBlue) }
            },
            dismissButton = {
                TextButton(onClick = { itemToRemove = null }) {
                    Text("取消", color = SteamTextMuted)
                }
            }
        )
    }
}

@Composable
private fun WishlistItem(
    item: WishlistEntity,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.headerImage,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(100.dp, 47.dp).clip(RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, color = SteamTextPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.discountPercent > 0) {
                    Box(
                        modifier = Modifier
                            .background(SteamDiscountGreen, RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text("-${item.discountPercent}%", color = SteamDiscountText, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    if (item.originalPrice.isNotEmpty()) {
                        Text(item.originalPrice, color = SteamTextMuted, fontSize = 11.sp, textDecoration = TextDecoration.LineThrough)
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }
                Text(item.price, color = SteamTextPrimary, fontSize = 12.sp)
            }
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, contentDescription = "移除", tint = SteamTextMuted, modifier = Modifier.size(18.dp))
        }
    }
}
