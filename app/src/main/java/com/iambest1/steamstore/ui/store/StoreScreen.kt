package com.iambest1.steamstore.ui.store

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.data.repository.StoreSection
import com.iambest1.steamstore.ui.components.ErrorScreen
import com.iambest1.steamstore.ui.components.LoadingScreen
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDiscountGreen
import com.iambest1.steamstore.ui.theme.SteamDiscountText
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import kotlinx.coroutines.delay

@Composable
fun StoreScreen(
    onGameClick: (Int) -> Unit,
    onSearchClick: () -> Unit = {},
    onViewMore: (Int) -> Unit = {},
    viewModel: StoreViewModel = hiltViewModel()
) {
    val homeData by viewModel.homeData.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val error by viewModel.error.collectAsState()
    val hasMoreYearlyGames by viewModel.hasMoreYearlyGames.collectAsState()
    val randomRecommendations by viewModel.randomRecommendations.collectAsState()
    val isLoadingRandom by viewModel.isLoadingRandom.collectAsState()

    Box(
        modifier = Modifier.fillMaxSize().background(SteamDarkBlue).statusBarsPadding()
    ) {
        when {
            homeData != null -> {
                @OptIn(ExperimentalMaterial3Api::class)
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    StoreContent(
                        data = homeData!!,
                        onGameClick = onGameClick,
                        onSearchClick = onSearchClick,
                        onViewMore = onViewMore,
                        isLoadingMore = isLoadingMore,
                        hasMoreYearlyGames = hasMoreYearlyGames,
                        onLoadMore = viewModel::loadMoreYearly,
                        randomRecommendations = randomRecommendations,
                        isLoadingRandom = isLoadingRandom,
                        onRefreshRandom = viewModel::refreshRandomRecommendation
                    )
                }
            }
            isLoading -> LoadingScreen()
            error != null -> ErrorScreen(message = error!!, onRetry = viewModel::retry)
            else -> ErrorScreen(message = "无法加载游戏数据，请刷新", onRetry = viewModel::retry)
        }
    }
}

@Composable
private fun StoreContent(
    data: com.iambest1.steamstore.data.repository.StoreHomeData,
    onGameClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onViewMore: (Int) -> Unit,
    isLoadingMore: Boolean,
    hasMoreYearlyGames: Boolean,
    onLoadMore: () -> Unit,
    randomRecommendations: List<GameInfo>,
    isLoadingRandom: Boolean,
    onRefreshRandom: () -> Unit
) {
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            hasMoreYearlyGames && totalItems > 0 && lastVisible >= totalItems - 2
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Search bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(SteamMediumBlue)
                    .clickable(onClick = onSearchClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = SteamTextMuted, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("搜索游戏", color = SteamTextMuted, fontSize = 14.sp)
            }
        }

        // Banner carousel
        if (data.bannerGames.isNotEmpty()) {
            item {
                BannerCarousel(games = data.bannerGames, onGameClick = onGameClick)
            }
        }

        // Category sections — insert random recommendations after "热销商品"
        val hotSellingIndex = data.sections.indexOfFirst { it.title == "热销商品" }
        data.sections.forEachIndexed { index, section ->
            item {
                CategorySection(
                    section = section,
                    onGameClick = onGameClick,
                    onViewMore = { onViewMore(index) }
                )
            }
            if (index == hotSellingIndex) {
                item {
                    RandomRecommendSection(
                        games = randomRecommendations,
                        isLoading = isLoadingRandom,
                        onRefresh = onRefreshRandom,
                        onGameClick = onGameClick
                    )
                }
            }
        }
        // Fallback: if no "热销商品" section, append at end
        if (hotSellingIndex == -1) {
            item {
                RandomRecommendSection(
                    games = randomRecommendations,
                    isLoading = isLoadingRandom,
                    onRefresh = onRefreshRandom,
                    onGameClick = onGameClick
                )
            }
        }

        // Footer
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    isLoadingMore -> {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = SteamLightBlue,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("正在加载更多...", color = SteamTextMuted, fontSize = 13.sp)
                    }
                    !hasMoreYearlyGames -> {
                        Text("没有更多了", color = SteamTextMuted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerCarousel(
    games: List<GameInfo>,
    onGameClick: (Int) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { games.size })

    LaunchedEffect(pagerState) {
        while (true) {
            delay(5000)
            val next = (pagerState.currentPage + 1) % games.size
            pagerState.animateScrollToPage(next)
        }
    }

    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(460f / 215f)
        ) { page ->
            AsyncImage(
                model = games[page].headerImage,
                contentDescription = games[page].name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onGameClick(games[page].appId) }
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(games.size) { index ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == pagerState.currentPage) SteamLightBlue
                            else SteamTextMuted.copy(alpha = 0.5f)
                        )
                )
            }
        }
    }
}

@Composable
private fun CategorySection(
    section: StoreSection,
    onGameClick: (Int) -> Unit,
    onViewMore: () -> Unit
) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = section.title, color = SteamTextPrimary, fontSize = 18.sp)
            Text(
                text = "查看更多 >",
                color = SteamLightBlue,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onViewMore)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(section.games.distinctBy { it.appId }) { game ->
                CategoryGameCard(game = game, onClick = { onGameClick(game.appId) })
            }
        }
    }
}

@Composable
private fun RandomRecommendSection(
    games: List<GameInfo>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onGameClick: (Int) -> Unit
) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "🎲 随机推荐热销", color = SteamTextPrimary, fontSize = 18.sp)
            IconButton(onClick = onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = "刷新推荐", tint = SteamLightBlue)
            }
        }

        if (isLoading && games.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SteamLightBlue, strokeWidth = 2.dp)
            }
        } else if (games.isEmpty()) {
            Text(
                text = "暂无推荐",
                color = SteamTextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                games.distinctBy { it.appId }.chunked(2).forEach { rowGames ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowGames.forEach { game ->
                            CategoryGameCard(
                                game = game,
                                onClick = { onGameClick(game.appId) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowGames.size < 2) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGameCard(
    game: GameInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(150.dp)
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = game.headerImage,
            contentDescription = game.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(460f / 215f)
        )

        Column(modifier = Modifier.padding(6.dp)) {
            Text(
                text = game.name,
                color = SteamTextPrimary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (game.discountPercent > 0) {
                    Box(
                        modifier = Modifier
                            .background(SteamDiscountGreen, RoundedCornerShape(2.dp))
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        Text("-${game.discountPercent}%", color = SteamDiscountText, fontSize = 10.sp)
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                }
                Text(
                    text = game.finalPrice,
                    color = SteamTextPrimary,
                    fontSize = 11.sp
                )
            }
        }
    }
}
