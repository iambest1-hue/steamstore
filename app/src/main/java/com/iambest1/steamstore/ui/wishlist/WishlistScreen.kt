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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.local.WishlistEntity
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary

@Composable
fun WishlistScreen(
    onGameClick: (Int) -> Unit,
    viewModel: WishlistViewModel = hiltViewModel()
) {
    val wishlist by viewModel.wishlist.collectAsState()

    Box(
        modifier = Modifier.fillMaxSize().background(SteamDarkBlue)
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
                        onRemove = { viewModel.remove(item.appId) }
                    )
                }
            }
        }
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
            Text(item.price, color = SteamTextMuted, fontSize = 12.sp)
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, contentDescription = "移除", tint = SteamTextMuted, modifier = Modifier.size(18.dp))
        }
    }
}
