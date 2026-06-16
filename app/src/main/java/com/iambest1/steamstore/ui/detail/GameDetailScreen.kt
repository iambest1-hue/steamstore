package com.iambest1.steamstore.ui.detail

import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.data.api.model.EditionInfo
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.data.api.model.Review
import com.iambest1.steamstore.data.api.model.ReviewSummary
import com.iambest1.steamstore.data.api.model.SteamNewsItem
import com.iambest1.steamstore.data.repository.RefundResult
import com.iambest1.steamstore.ui.components.ErrorScreen
import com.iambest1.steamstore.ui.components.LoadingScreen
import com.iambest1.steamstore.ui.components.UiState
import com.iambest1.steamstore.ui.navigation.CartFabViewModel
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamCardBackground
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
    onNavigateToCart: (() -> Unit)? = null,
    onNavigateToStore: (() -> Unit)? = null,
    onNavigateToLibrary: (() -> Unit)? = null,
    viewModel: GameDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isOwned by viewModel.isOwned.collectAsState()
    val isInCart by viewModel.isInCart.collectAsState()
    val isInWishlist by viewModel.isInWishlist.collectAsState()
    val isActionProcessing by viewModel.isActionProcessing.collectAsState()
    val reviewSummary by viewModel.reviewSummary.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val helpfulReviews by viewModel.helpfulReviews.collectAsState()
    val userTags by viewModel.userTags.collectAsState()
    val ownedEditionIds by viewModel.ownedEditionIds.collectAsState()
    val inCartEditionIds by viewModel.inCartEditionIds.collectAsState()
    val playerCount by viewModel.playerCount.collectAsState()
    val newsItems by viewModel.newsItems.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showRefundDialog by remember { mutableStateOf(false) }
    var showWishlistRemoveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.message.collect { snackbarHostState.showSnackbar(it) }
    }

    val cartFabViewModel = hiltViewModel<CartFabViewModel>()
    val cartCount by cartFabViewModel.cartCount.collectAsState()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SteamDarkBlue,
        floatingActionButton = {
            if (onNavigateToCart != null) {
                Box {
                    FloatingActionButton(
                        onClick = onNavigateToCart,
                        containerColor = SteamButtonBlue,
                        contentColor = SteamTextPrimary,
                        shape = CircleShape,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = "购物车", modifier = Modifier.size(24.dp))
                    }
                    if (cartCount > 0) {
                        Badge(
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp),
                            containerColor = Color(0xFFFF4444)
                        ) {
                            Text(cartCount.toString(), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            when (val state = uiState) {
                is UiState.Loading -> LoadingScreen()
                is UiState.Error -> ErrorScreen(
                    message = state.message, onRetry = viewModel::retry
                )
                is UiState.Success -> {
                    GameDetailContent(
                        game = state.data,
                        isOwned = isOwned,
                        isInCart = isInCart,
                        isInWishlist = isInWishlist,
                        isProcessing = isActionProcessing,
                        onAddToCart = viewModel::addToCart,
                        onAddEditionToCart = viewModel::addEditionToCart,
                        onToggleWishlist = {
                            if (isInWishlist) showWishlistRemoveDialog = true
                            else viewModel.toggleWishlist()
                        },
                        onNavigateToCart = onNavigateToCart,
                        onRefundClick = { showRefundDialog = true },
                        reviewSummary = reviewSummary,
                        helpfulReviews = helpfulReviews,
                        reviews = reviews,
                        userTags = userTags,
                        playerCount = playerCount,
                        newsItems = newsItems,
                        ownedEditionIds = ownedEditionIds,
                        inCartEditionIds = inCartEditionIds
                    )
                }
            }
        }
    }

    if (showRefundDialog) {
        RefundBottomSheet(
            onDismiss = { showRefundDialog = false },
            onSubmit = { reason -> viewModel.requestRefund(reason) },
            onNavigateToStore = onNavigateToStore,
            onNavigateToLibrary = onNavigateToLibrary,
            isProcessing = isActionProcessing,
            viewModel = viewModel,
            snackbarHostState = snackbarHostState
        )
    }

    if (showWishlistRemoveDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showWishlistRemoveDialog = false },
            containerColor = SteamDarkNavy,
            title = { Text("移除心愿单", color = SteamTextPrimary) },
            text = { Text("确定要将此游戏从心愿单中移除吗？", color = SteamTextMuted) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    viewModel.toggleWishlist()
                    showWishlistRemoveDialog = false
                }) { Text("确认移除", color = SteamButtonBlue) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showWishlistRemoveDialog = false }) {
                    Text("取消", color = SteamTextMuted)
                }
            }
        )
    }
}

@Composable
private fun GameDetailContent(
    game: GameInfo,
    isOwned: Boolean,
    isInCart: Boolean,
    isInWishlist: Boolean,
    isProcessing: Boolean,
    onAddToCart: () -> Unit,
    onAddEditionToCart: (EditionInfo) -> Unit,
    onToggleWishlist: () -> Unit,
    onNavigateToCart: (() -> Unit)?,
    onRefundClick: () -> Unit,
    reviewSummary: ReviewSummary?,
    helpfulReviews: List<Review>,
    reviews: List<Review>,
    userTags: List<String>,
    playerCount: Int,
    newsItems: List<SteamNewsItem>,
    ownedEditionIds: Set<Int>,
    inCartEditionIds: Set<Int>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        if (game.screenshots.isNotEmpty()) {
            ScreenshotCarousel(screenshots = game.screenshots)
        } else {
            AsyncImage(
                model = game.headerImage, contentDescription = game.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
            )
        }

        Column(modifier = Modifier.padding(16.dp)) {
            // 1. Game name
            Text(text = game.name, color = SteamTextPrimary, fontSize = 22.sp)
            if (game.englishName.isNotEmpty()) {
                Text(text = game.englishName, color = SteamTextMuted, fontSize = 14.sp)
            }

            // 2. Short description
            if (game.shortDescription.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = game.shortDescription, color = SteamTextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
            }

            // Game info card
            DetailCard {
                if (game.type.isNotEmpty()) InfoRow(label = "类型", value = game.type)
                if (game.developers.isNotEmpty()) InfoRow(label = "开发商", value = game.developers.joinToString(", "))
                if (game.publishers.isNotEmpty()) InfoRow(label = "发行商", value = game.publishers.joinToString(", "))
                if (game.releaseDate.isNotEmpty()) {
                    val dateText = if (game.comingSoon) "未发行（${game.releaseDate}）" else game.releaseDate
                    InfoRow(label = "发行日期", value = dateText)
                }
                if (game.platformWindows || game.platformMac || game.platformLinux) {
                    val platforms = buildList {
                        if (game.platformWindows) add("Windows")
                        if (game.platformMac) add("macOS")
                        if (game.platformLinux) add("Linux")
                    }
                    InfoRow(label = "支持平台", value = platforms.joinToString("、"))
                }
                if (game.achievementCount > 0) InfoRow(label = "Steam 成就", value = "${game.achievementCount} 项")
                if (game.requiredAge > 0) InfoRow(label = "最低年龄", value = "${game.requiredAge}+")
                if (game.website.isNotEmpty()) InfoRow(label = "官方网站", value = game.website)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Player count
            if (playerCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(SteamCardBackground)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("👥", fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("当前在线", color = SteamTextMuted, fontSize = 13.sp)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(formatPlayerCount(playerCount), color = SteamTextPrimary, fontSize = 15.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Price + 4. Action buttons (only when no editions)
            if (game.editions.isEmpty()) {
                PriceSection(game = game)
                Spacer(modifier = Modifier.height(12.dp))

                when {
                isProcessing -> {
                    Button(
                        onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = SteamMediumBlue, disabledContentColor = SteamTextPrimary
                        )
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SteamTextPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("处理中...")
                    }
                }
                isOwned -> {
                    Button(
                        onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = SteamMediumBlue, disabledContentColor = SteamTextMuted
                        )
                    ) { Text("已在库中") }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRefundClick, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
                    ) { Text("申请退款") }
                }
                game.comingSoon -> {
                    Button(
                        onClick = onToggleWishlist, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isInWishlist) SteamMediumBlue else SteamButtonBlue,
                            contentColor = SteamTextPrimary
                        )
                    ) { Text(if (isInWishlist) "♥ 已在心愿单中" else "♡ 添加至心愿单") }
                }
                isInCart -> {
                    Button(
                        onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = SteamMediumBlue, disabledContentColor = SteamTextMuted
                        )
                    ) { Text("已在购物车中") }
                    if (onNavigateToCart != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onNavigateToCart, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamLightBlue)
                        ) { Text("查看购物车") }
                    }
                }
                else -> {
                    Button(
                        onClick = onAddToCart, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary)
                    ) { Text(if (game.isFree) "免费 — 添加至购物车" else "添加至购物车") }
                }
            }
            }

            // 5. Wishlist button (for released, non-free or free, non-owned games)
            if (!isOwned && !isProcessing && !game.comingSoon) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isInWishlist) SteamLightBlue else SteamTextMuted
                    )
                ) { Text(if (isInWishlist) "♥ 已在心愿单" else "♡ 添加至心愿单") }
            }

            // 6. Editions / Packages
            if (game.editions.isNotEmpty() && !game.comingSoon) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("购买选项", color = SteamTextPrimary, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                game.editions.forEach { edition ->
                    EditionCard(
                        edition = edition,
                        isOwned = edition.packageId in ownedEditionIds,
                        isInCart = edition.packageId in inCartEditionIds,
                        isProcessing = isProcessing,
                        onAddToCart = { onAddEditionToCart(edition) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 7. Tags (user tags > genres fallback)
            val tags = userTags.ifEmpty { game.genres }
            if (tags.isNotEmpty()) {
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.take(15).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .background(SteamMediumBlue, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text(tag, color = SteamLightBlue, fontSize = 12.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Reviews & Metacritic
            if (reviewSummary != null || game.metacriticScore > 0) {
                DetailCard {
                    Text("用户评测", color = SteamTextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (reviewSummary != null) {
                        val label = translateReviewScore(reviewSummary.reviewScoreDesc ?: "")
                        val positive = reviewSummary.totalPositive ?: 0
                        val total = reviewSummary.totalReviews ?: 0
                        val pct = if (total > 0) (positive * 100 / total) else 0
                        val labelColor = reviewScoreColor(reviewSummary.reviewScore ?: 0)

                        Text(label, color = labelColor, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${formatCount(total)} 篇评测中有 $pct% 为好评",
                            color = SteamTextMuted, fontSize = 12.sp
                        )
                    }
                    if (game.metacriticScore > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Metacritic：", color = SteamTextMuted, fontSize = 13.sp)
                            Box(
                                modifier = Modifier
                                    .background(metacriticColor(game.metacriticScore), RoundedCornerShape(2.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) { Text("${game.metacriticScore}", color = SteamTextPrimary, fontSize = 13.sp) }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Most helpful reviews
            if (helpfulReviews.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                CollapsibleSection("最有价值的评测（${helpfulReviews.size}）") {
                    helpfulReviews.take(5).forEach { review ->
                        ReviewCard(review = review)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            // User review comments
            if (reviews.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                CollapsibleSection("最新评测（${reviews.size}）") {
                    reviews.take(10).forEach { review ->
                        ReviewCard(review = review)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            // Categories/features
            if (game.categories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                DetailCard {
                    Text("游戏特性", color = SteamTextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    game.categories.forEach { category ->
                        val translated = translateCategory(category)
                        val icon = categoryIcon(category)
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(icon, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(translated, color = SteamTextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }

            // DLC
            if (game.dlcIds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                DetailCard {
                    Text("可下载内容（${game.dlcIds.size} 个 DLC）", color = SteamTextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("进入各 DLC 页面查看详情和价格", color = SteamTextMuted, fontSize = 12.sp)
                }
            }

            // Detailed description
            if (game.detailedDescription.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("关于这款游戏", color = SteamTextPrimary, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                ExpandableText(
                    text = stripHtmlBasic(game.detailedDescription),
                    collapsedMaxLines = 6
                )
            }

            // System requirements
            if (game.pcRequirementsMin.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("系统需求", color = SteamTextPrimary, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                DetailCard {
                    Text("最低配置", color = SteamTextPrimary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpandableText(text = game.pcRequirementsMin, color = SteamTextMuted, fontSize = 12.sp, collapsedMaxLines = 4)
                    if (game.pcRequirementsRec.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("推荐配置", color = SteamTextPrimary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        ExpandableText(text = game.pcRequirementsRec, color = SteamTextMuted, fontSize = 12.sp, collapsedMaxLines = 4)
                    }
                }
            }

            // Supported languages
            if (game.supportedLanguages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                DetailCard {
                    Text("支持的语言", color = SteamTextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LanguageSupportTable(rawText = game.supportedLanguages)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ---- Refund Bottom Sheet (multi-step) ----

private val refundReasons = listOf(
    "游戏不好玩",
    "买错了 / 误购",
    "我的设备无法运行此游戏",
    "游戏存在质量问题",
    "其他原因"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefundBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
    onNavigateToStore: (() -> Unit)?,
    onNavigateToLibrary: (() -> Unit)?,
    isProcessing: Boolean,
    viewModel: GameDetailViewModel,
    snackbarHostState: SnackbarHostState
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedReason by remember { mutableStateOf("") }
    var refundAmount by remember { mutableStateOf(0.0) }

    LaunchedEffect(Unit) {
        viewModel.refundResult.collect { result ->
            when (result) {
                is RefundResult.Success -> {
                    refundAmount = result.amount
                    step = 3
                }
                is RefundResult.Expired -> {
                    snackbarHostState.showSnackbar("不符合退款条件：已超过购买后14天（已购买${result.daysSincePurchase}天）")
                    onDismiss()
                }
                is RefundResult.PlayTimeTooLong -> {
                    snackbarHostState.showSnackbar("不符合退款条件：游玩时间超过2小时（已游玩%.1f小时）".format(result.hours))
                    onDismiss()
                }
                is RefundResult.NotOwned -> {
                    snackbarHostState.showSnackbar("您未拥有此游戏")
                    onDismiss()
                }
                is RefundResult.Error -> {
                    snackbarHostState.showSnackbar(result.message)
                    onDismiss()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (step != 2) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SteamDarkNavy
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            when (step) {
                2 -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = SteamLightBlue, strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("正在处理退款申请...", color = SteamTextPrimary, fontSize = 16.sp)
                    }
                }
                0 -> {
                    Text("选择退款原因", color = SteamTextPrimary, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    refundReasons.forEach { reason ->
                        OutlinedButton(
                            onClick = { selectedReason = reason; step = 1 },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
                        ) { Text(reason) }
                    }
                }
                1 -> {
                    Text("确认退款", color = SteamTextPrimary, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(SteamMediumBlue)
                            .padding(16.dp)
                    ) {
                        InfoRow(label = "退款原因", value = selectedReason)
                        InfoRow(label = "退款去向", value = "Steam 钱包")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "退款将在确认后立即到账（模拟）",
                            color = SteamTextMuted, fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            step = 2
                            onSubmit(selectedReason)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary)
                    ) { Text("提交退款申请") }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { step = 0 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextMuted)
                    ) { Text("返回") }
                }
                3 -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF5CB85C),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("退款成功", color = SteamTextPrimary, fontSize = 20.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "¥%.2f 已退回您的 Steam 钱包".format(refundAmount),
                            color = SteamTextSecondary, fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { onDismiss(); onNavigateToStore?.invoke() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary)
                        ) { Text("返回商店") }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onDismiss(); onNavigateToLibrary?.invoke() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
                        ) { Text("返回游戏库") }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ---- Shared components ----

@Composable
private fun ScreenshotCarousel(screenshots: List<String>, modifier: Modifier = Modifier) {
    val pagerState = rememberPagerState(pageCount = { screenshots.size })
    Box(modifier = modifier) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) { page ->
            AsyncImage(model = screenshots[page], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        if (screenshots.size > 1) {
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(screenshots.size.coerceAtMost(10)) { index ->
                    Box(
                        modifier = Modifier.size(6.dp).clip(CircleShape).background(
                            if (index == pagerState.currentPage) SteamLightBlue else SteamTextMuted.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceSection(game: GameInfo, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (game.discountPercent > 0) {
            Box(modifier = Modifier.background(SteamDiscountGreen, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(text = "-${game.discountPercent}%", color = SteamDiscountText, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (game.originalPrice.isNotEmpty()) {
                Text(text = game.originalPrice, color = SteamTextMuted, fontSize = 14.sp, textDecoration = TextDecoration.LineThrough)
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        Text(text = game.finalPrice, color = SteamTextPrimary, fontSize = 16.sp)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = "$label：", color = SteamTextMuted, fontSize = 13.sp)
        Text(text = value, color = SteamTextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DetailCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(12.dp)
    ) { content() }
}

private fun formatCount(count: Int): String = when {
    count >= 10000 -> "%.1f万".format(count / 10000.0)
    count >= 1000 -> "${count / 1000}千+"
    else -> count.toString()
}

private fun metacriticColor(score: Int): Color = when {
    score >= 75 -> Color(0xFF66CC33)
    score >= 50 -> Color(0xFFFFCC33)
    else -> Color(0xFFFF0000)
}

private fun stripHtmlBasic(html: String): String {
    return html
        .replace(Regex("<br\\s*/?>"), "\n")
        .replace(Regex("<[^>]*>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

private val categoryTranslations = mapOf(
    "Single-player" to "单人",
    "Multi-player" to "多人",
    "Co-op" to "合作",
    "Online Co-op" to "在线合作",
    "Local Co-op" to "本地合作",
    "Online PvP" to "在线PvP",
    "Local PvP" to "本地PvP",
    "Shared/Split Screen PvP" to "同屏/分屏PvP",
    "Shared/Split Screen Co-op" to "同屏/分屏合作",
    "Shared/Split Screen" to "同屏/分屏",
    "Cross-Platform Multiplayer" to "跨平台多人",
    "Steam Achievements" to "Steam 成就",
    "Full controller support" to "完全支持控制器",
    "Partial Controller Support" to "部分支持控制器",
    "Steam Cloud" to "Steam 云存档",
    "Steam Trading Cards" to "Steam 集换式卡牌",
    "Steam Workshop" to "Steam 创意工坊",
    "In-App Purchases" to "应用内购买",
    "Remote Play on Phone" to "手机远程畅玩",
    "Remote Play on Tablet" to "平板远程畅玩",
    "Remote Play on TV" to "电视远程畅玩",
    "Remote Play Together" to "远程同乐",
    "Captions available" to "提供字幕",
    "VR Support" to "VR 支持",
    "VR Supported" to "支持 VR",
    "VR Only" to "仅限 VR",
    "Includes level editor" to "包含关卡编辑器",
    "Commentary available" to "提供评论音轨",
    "Stats" to "数据统计",
    "Includes Source SDK" to "包含 Source SDK",
    "MMO" to "大型多人在线",
    "HDR available" to "支持 HDR",
    "Family Sharing" to "家庭共享"
)

private fun translateCategory(category: String): String {
    return categoryTranslations[category] ?: category
}

private fun categoryIcon(category: String): String = when {
    category.contains("Single") -> "👤"
    category.contains("Multi") || category.contains("PvP") || category.contains("MMO") -> "👥"
    category.contains("Co-op") -> "🤝"
    category.contains("Split") || category.contains("Shared") -> "📺"
    category.contains("controller", true) -> "🎮"
    category.contains("Remote Play") -> "📱"
    category.contains("Achievement") -> "🏆"
    category.contains("Cloud") -> "☁️"
    category.contains("Trading") -> "🃏"
    category.contains("Workshop") -> "🔧"
    category.contains("VR") -> "🥽"
    category.contains("Purchase") -> "💰"
    category.contains("Caption") -> "💬"
    category.contains("HDR") -> "🖥️"
    category.contains("editor", true) -> "🛠️"
    category.contains("Family") -> "👨‍👩‍👧‍👦"
    else -> "✔️"
}

@Composable
private fun ReviewCard(review: Review) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (review.votedUp == true) "👍" else "👎",
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (review.votedUp == true) "推荐" else "不推荐",
                color = if (review.votedUp == true) Color(0xFF66CC33) else Color(0xFFFF4444),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.weight(1f))
            val playtime = review.author?.playtimeForever ?: 0
            if (playtime > 0) {
                Text(
                    text = "游玩 %.1f 小时".format(playtime / 60.0),
                    color = SteamTextMuted,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        ExpandableText(
            text = review.review ?: "",
            collapsedMaxLines = 4
        )
        val ts = review.timestampCreated
        if (ts != null && ts > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            val date = java.text.SimpleDateFormat("yyyy年M月d日", java.util.Locale.CHINA)
                .format(java.util.Date(ts * 1000))
            Text(text = "发布于 $date", color = SteamTextMuted, fontSize = 11.sp)
        }
    }
}

private fun translateReviewScore(desc: String): String = when (desc) {
    "Overwhelmingly Positive" -> "好评如潮"
    "Very Positive" -> "特别好评"
    "Positive" -> "多半好评"
    "Mostly Positive" -> "多半好评"
    "Mixed" -> "褒贬不一"
    "Mostly Negative" -> "多半差评"
    "Negative" -> "差评"
    "Very Negative" -> "特别差评"
    "Overwhelmingly Negative" -> "差评如潮"
    else -> desc.ifEmpty { "暂无评测" }
}

private fun reviewScoreColor(score: Int): Color = when {
    score >= 7 -> Color(0xFF66C0F4)
    score >= 5 -> Color(0xFFB9A074)
    score > 0 -> Color(0xFFC35C2C)
    else -> SteamTextMuted
}

@Composable
private fun ExpandableText(
    text: String,
    color: Color = SteamTextSecondary,
    fontSize: androidx.compose.ui.unit.TextUnit = 13.sp,
    collapsedMaxLines: Int = 5
) {
    var expanded by remember { mutableStateOf(false) }
    var hasOverflow by remember { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        lineHeight = 19.sp,
        maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        onTextLayout = { result -> hasOverflow = result.hasVisualOverflow || expanded }
    )
    if (hasOverflow || expanded) {
        Text(
            text = if (expanded) "收起 ▲" else "展开全部 ▼",
            color = SteamLightBlue,
            fontSize = 13.sp,
            modifier = Modifier
                .padding(top = 4.dp)
                .clickable { expanded = !expanded }
        )
    }
}

@Composable
private fun CollapsibleSection(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = SteamTextPrimary, fontSize = 16.sp)
            Text(if (expanded) "▲" else "▼", color = SteamTextMuted, fontSize = 12.sp)
        }
        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun EditionCard(
    edition: EditionInfo,
    isOwned: Boolean,
    isInCart: Boolean,
    isProcessing: Boolean,
    onAddToCart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(12.dp)
    ) {
        Text(edition.name, color = SteamTextPrimary, fontSize = 14.sp)

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (edition.discountPercent > 0) {
                Box(
                    modifier = Modifier
                        .background(SteamDiscountGreen, RoundedCornerShape(2.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) { Text("-${edition.discountPercent}%", color = SteamDiscountText, fontSize = 14.sp) }
                Spacer(modifier = Modifier.width(8.dp))
                if (edition.originalPriceFormatted.isNotEmpty()) {
                    Text(
                        edition.originalPriceFormatted,
                        color = SteamTextMuted, fontSize = 13.sp,
                        textDecoration = TextDecoration.LineThrough
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
            Text(edition.priceFormatted, color = SteamTextPrimary, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onAddToCart,
            enabled = !isOwned && !isInCart && !isProcessing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SteamButtonBlue, contentColor = SteamTextPrimary,
                disabledContainerColor = SteamMediumBlue, disabledContentColor = SteamTextMuted
            )
        ) { Text(when { isOwned -> "已在库中"; isInCart -> "已在购物车中"; else -> "添加至购物车" }) }
    }
}

@Composable
private fun NewsCard(news: SteamNewsItem) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(12.dp)
    ) {
        Text(news.title ?: "", color = SteamTextPrimary, fontSize = 13.sp)
        if (!news.contents.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stripHtmlBasic(news.contents).take(150),
                color = SteamTextMuted, fontSize = 12.sp,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        val ts = news.date
        if (ts != null && ts > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            val date = java.text.SimpleDateFormat("yyyy年M月d日", java.util.Locale.CHINA)
                .format(java.util.Date(ts * 1000L))
            Text(date, color = SteamTextMuted, fontSize = 11.sp)
        }
    }
}

private fun formatPlayerCount(count: Int): String = when {
    count >= 10000 -> "%.1f 万".format(count / 10000.0)
    else -> count.toString()
}

// ---- Language support table (split by category) ----

private data class LangSection(val category: String, val languages: List<String>)

private fun parseLanguageSections(raw: String): List<LangSection> {
    val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return emptyList()

    val sections = lines.mapNotNull { line ->
        val colonIdx = line.indexOf(": ")
        if (colonIdx > 0) {
            val cat = line.substring(0, colonIdx).trim()
            val langs = line.substring(colonIdx + 2).trim()
                .split(Regex(",\\s*"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { translateLanguageName(it) }
            if (langs.isNotEmpty()) LangSection(cat, langs) else null
        } else {
            // No colon — treat the whole line as a flat comma list
            val items = line.split(Regex(",\\s*")).map { it.trim() }.filter { it.isNotEmpty() }
            if (items.isNotEmpty()) LangSection("", items) else null
        }
    }
    return sections
}

private fun translateLangCategory(cat: String): String = when (cat) {
    "Interface" -> "界面"
    "Full Audio" -> "音频"
    "Subtitles" -> "字幕"
    else -> cat
}

private fun translateLanguageName(name: String): String = when (name) {
    "English" -> "英语"
    "French" -> "法语"
    "Italian" -> "意大利语"
    "German" -> "德语"
    "Spanish - Spain" -> "西班牙语"
    "Spanish" -> "西班牙语"
    "Japanese" -> "日语"
    "Portuguese - Portugal" -> "葡萄牙语"
    "Portuguese - Brazil" -> "巴西葡萄牙语"
    "Russian" -> "俄语"
    "Korean" -> "韩语"
    "Simplified Chinese" -> "简体中文"
    "Traditional Chinese" -> "繁体中文"
    "Thai" -> "泰语"
    "Turkish" -> "土耳其语"
    "Ukrainian" -> "乌克兰语"
    "Bulgarian" -> "保加利亚语"
    "Czech" -> "捷克语"
    "Danish" -> "丹麦语"
    "Dutch" -> "荷兰语"
    "Finnish" -> "芬兰语"
    "Greek" -> "希腊语"
    "Hungarian" -> "匈牙利语"
    "Norwegian" -> "挪威语"
    "Polish" -> "波兰语"
    "Romanian" -> "罗马尼亚语"
    "Swedish" -> "瑞典语"
    "Vietnamese" -> "越南语"
    "Arabic" -> "阿拉伯语"
    "Hindi" -> "印地语"
    "Indonesian" -> "印尼语"
    "Malay" -> "马来语"
    "Croatian" -> "克罗地亚语"
    "Hebrew" -> "希伯来语"
    "Latvian" -> "拉脱维亚语"
    "Lithuanian" -> "立陶宛语"
    "Portuguese" -> "葡萄牙语"
    "Serbian" -> "塞尔维亚语"
    "Slovak" -> "斯洛伐克语"
    "Slovenian" -> "斯洛文尼亚语"
    "Catalan" -> "加泰罗尼亚语"
    "Estonian" -> "爱沙尼亚语"
    "Icelandic" -> "冰岛语"
    "Macedonian" -> "马其顿语"
    "Mongolian" -> "蒙古语"
    "Persian" -> "波斯语"
    "Afrikaans" -> "南非荷兰语"
    "Albanian" -> "阿尔巴尼亚语"
    "Basque" -> "巴斯克语"
    "Belarusian" -> "白俄罗斯语"
    "Galician" -> "加利西亚语"
    "Georgian" -> "格鲁吉亚语"
    "Irish" -> "爱尔兰语"
    "Kazakh" -> "哈萨克语"
    "Kyrgyz" -> "吉尔吉斯语"
    "Luxembourgish" -> "卢森堡语"
    "Maltese" -> "马耳他语"
    "Tajik" -> "塔吉克语"
    "Tatar" -> "鞑靼语"
    "Telugu" -> "泰卢固语"
    "Tamil" -> "泰米尔语"
    "Urdu" -> "乌尔都语"
    "Uzbek" -> "乌兹别克语"
    "Welsh" -> "威尔士语"
    else -> name
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun LanguageSupportTable(rawText: String) {
    val sections = remember(rawText) { parseLanguageSections(rawText) }

    if (sections.isEmpty()) {
        Text(rawText, color = SteamTextMuted, fontSize = 12.sp)
        return
    }

    sections.forEach { section ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (section.category.isNotEmpty()) {
                Text(
                    text = translateLangCategory(section.category),
                    color = SteamTextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.width(56.dp)
                )
            }
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                section.languages.forEach { lang ->
                    Box(
                        modifier = Modifier
                            .background(SteamMediumBlue, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(lang, color = SteamTextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
