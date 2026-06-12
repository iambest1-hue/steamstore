package com.iambest1.steamstore.ui.detail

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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.ui.components.ErrorScreen
import com.iambest1.steamstore.ui.components.LoadingScreen
import com.iambest1.steamstore.ui.components.UiState
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamDiscountGreen
import com.iambest1.steamstore.ui.theme.SteamDiscountText
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import com.iambest1.steamstore.ui.theme.SteamTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    onBack: () -> Unit,
    viewModel: GameDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isOwned by viewModel.isOwned.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.purchaseMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = SteamTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SteamDarkNavy)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SteamDarkBlue
    ) { paddingValues ->
        when (val state = uiState) {
            is UiState.Loading -> LoadingScreen(modifier = Modifier.padding(paddingValues))
            is UiState.Error -> ErrorScreen(
                message = state.message,
                onRetry = viewModel::retry,
                modifier = Modifier.padding(paddingValues)
            )
            is UiState.Success -> {
                GameDetailContent(
                    game = state.data,
                    isOwned = isOwned,
                    onPurchase = viewModel::purchase,
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }
}

@Composable
private fun GameDetailContent(
    game: GameInfo,
    isOwned: Boolean,
    onPurchase: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        if (game.screenshots.isNotEmpty()) {
            ScreenshotCarousel(screenshots = game.screenshots)
        } else {
            AsyncImage(
                model = game.headerImage,
                contentDescription = game.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
        }

        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = game.name,
                color = SteamTextPrimary,
                fontSize = 22.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            PriceSection(game = game)

            Spacer(modifier = Modifier.height(12.dp))

            // Purchase button
            PurchaseButton(game = game, isOwned = isOwned, onPurchase = onPurchase)

            Spacer(modifier = Modifier.height(16.dp))

            if (game.publishers.isNotEmpty()) {
                InfoRow(label = "发行商", value = game.publishers.joinToString(", "))
            }
            if (game.releaseDate.isNotEmpty()) {
                InfoRow(label = "发行日期", value = game.releaseDate)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = game.shortDescription,
                color = SteamTextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun PurchaseButton(
    game: GameInfo,
    isOwned: Boolean,
    onPurchase: () -> Unit
) {
    when {
        isOwned -> {
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = SteamMediumBlue,
                    disabledContentColor = SteamTextMuted
                )
            ) {
                Text("已拥有")
            }
        }
        game.isFree -> {
            Button(
                onClick = onPurchase,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary)
            ) {
                Text("免费获取")
            }
        }
        else -> {
            Button(
                onClick = onPurchase,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary)
            ) {
                Text("购买 ${game.finalPrice}")
            }
        }
    }
}

@Composable
private fun ScreenshotCarousel(
    screenshots: List<String>,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { screenshots.size })

    Box(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) { page ->
            AsyncImage(
                model = screenshots[page],
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (screenshots.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(screenshots.size.coerceAtMost(10)) { index ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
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
}

@Composable
private fun PriceSection(game: GameInfo, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (game.discountPercent > 0) {
            Box(
                modifier = Modifier
                    .background(SteamDiscountGreen, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "-${game.discountPercent}%",
                    color = SteamDiscountText,
                    fontSize = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (game.originalPrice.isNotEmpty()) {
                Text(
                    text = game.originalPrice,
                    color = SteamTextMuted,
                    fontSize = 14.sp,
                    textDecoration = TextDecoration.LineThrough
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        Text(
            text = game.finalPrice,
            color = SteamTextPrimary,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = "$label：",
            color = SteamTextMuted,
            fontSize = 13.sp
        )
        Text(
            text = value,
            color = SteamTextSecondary,
            fontSize = 13.sp
        )
    }
}
