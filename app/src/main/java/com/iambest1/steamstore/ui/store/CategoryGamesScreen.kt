package com.iambest1.steamstore.ui.store

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamDiscountGreen
import com.iambest1.steamstore.ui.theme.SteamDiscountText
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryGamesScreen(
    title: String,
    games: List<GameInfo>,
    onBack: () -> Unit,
    onGameClick: (Int) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, color = SteamTextPrimary) },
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
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)
        ) {
            items(games) { game ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SteamCardBackground)
                        .clickable { onGameClick(game.appId) }
                ) {
                    AsyncImage(
                        model = game.headerImage,
                        contentDescription = game.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(460f / 215f)
                    )
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(game.name, color = SteamTextPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (game.discountPercent > 0) {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier
                                        .background(SteamDiscountGreen, RoundedCornerShape(2.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) { Text("-${game.discountPercent}%", color = SteamDiscountText, fontSize = 11.sp) }
                                Spacer(modifier = Modifier.width(4.dp))
                                if (game.originalPrice.isNotEmpty()) {
                                    Text(game.originalPrice, color = SteamTextMuted, fontSize = 11.sp, textDecoration = TextDecoration.LineThrough)
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                            }
                            Text(game.finalPrice, color = SteamTextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "— 已显示全部 ${games.size} 款游戏 —",
                    color = SteamTextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
