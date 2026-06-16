package com.iambest1.steamstore.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Badge
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.iambest1.steamstore.ui.cart.CartScreen
import com.iambest1.steamstore.ui.cart.CheckoutScreen
import com.iambest1.steamstore.ui.cart.PurchaseSuccessScreen
import com.iambest1.steamstore.ui.detail.GameDetailScreen
import com.iambest1.steamstore.data.repository.StoreRepository
import com.iambest1.steamstore.ui.library.GameManageScreen
import com.iambest1.steamstore.ui.library.LibraryScreen
import com.iambest1.steamstore.ui.login.LoginScreen
import com.iambest1.steamstore.ui.profile.ProfileScreen
import com.iambest1.steamstore.ui.records.RecordsScreen
import com.iambest1.steamstore.ui.search.SearchScreen
import com.iambest1.steamstore.ui.store.CategoryGamesScreen
import com.iambest1.steamstore.ui.store.CategoryViewModel
import com.iambest1.steamstore.ui.store.StoreScreen
import com.iambest1.steamstore.ui.transaction.TransactionScreen
import com.iambest1.steamstore.ui.wishlist.WishlistScreen
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Store : Screen("store", "商店", Icons.Filled.Store)
    data object Library : Screen("library", "库", Icons.Filled.PlayArrow)
    data object Records : Screen("records", "记录", Icons.Filled.History)
    data object Wishlist : Screen("wishlist", "心愿单", Icons.Filled.FavoriteBorder)
    data object Profile : Screen("profile", "个人资料", Icons.Filled.Person)
}

@Composable
fun AppNavigation(
    viewModel: AuthViewModel = hiltViewModel()
) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsState(initial = false)

    if (!isLoggedIn) {
        LoginScreen()
    } else {
        MainContent()
    }
}

@Composable
private fun MainContent() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomTabs = listOf(Screen.Store, Screen.Library, Screen.Records, Screen.Wishlist, Screen.Profile)
    val showBottomBar = currentDestination?.route in bottomTabs.map { it.route }

    val tapViewModel = hiltViewModel<TapInterceptorViewModel>()

    // Intercept taps at Window level — before Compose touch handling, zero overhead
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = (context as? android.app.Activity)?.window ?: return@DisposableEffect onDispose {}
        val original = window.callback ?: return@DisposableEffect onDispose {}
        window.callback = object : android.view.Window.Callback by original {
            override fun dispatchTouchEvent(event: android.view.MotionEvent?): Boolean {
                if (event?.action == android.view.MotionEvent.ACTION_UP) {
                    tapViewModel.onTap()
                }
                return original.dispatchTouchEvent(event)
            }
        }
        onDispose {
            window.callback = original
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = SteamDarkNavy) {
                    bottomTabs.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.label) },
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(Screen.Store.route)
                                    launchSingleTop = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SteamLightBlue,
                                selectedTextColor = SteamLightBlue,
                                unselectedIconColor = SteamTextMuted,
                                unselectedTextColor = SteamTextMuted,
                                indicatorColor = SteamDarkNavy
                            )
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showBottomBar && currentDestination?.route == Screen.Store.route) {
                CartFab(
                    viewModel = hiltViewModel<CartFabViewModel>(),
                    onClick = { navController.navigate("cart") }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Store.route,
            modifier = Modifier.padding(
                bottom = innerPadding.calculateBottomPadding()
            )
        ) {
            composable(Screen.Store.route) {
                StoreScreen(
                    onGameClick = { appId -> navController.navigate("detail/$appId") },
                    onSearchClick = { navController.navigate("search") },
                    onViewMore = { index -> navController.navigate("category/$index") }
                )
            }
            composable(Screen.Library.route) {
                LibraryScreen(
                    onGameClick = { appId -> navController.navigate("game-manage/$appId") }
                )
            }
            composable(Screen.Records.route) {
                RecordsScreen()
            }
            composable(Screen.Wishlist.route) {
                WishlistScreen(
                    onGameClick = { appId -> navController.navigate("detail/$appId") }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onTransactionClick = { navController.navigate("transactions") }
                )
            }
            composable("search") {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onGameClick = { appId -> navController.navigate("detail/$appId") }
                )
            }
            composable(
                route = "category/{index}",
                arguments = listOf(navArgument("index") { type = NavType.IntType })
            ) {
                val vm = hiltViewModel<CategoryViewModel>()
                val section = vm.section
                if (section != null) {
                    CategoryGamesScreen(
                        title = section.title,
                        games = section.games,
                        onBack = { navController.popBackStack() },
                        onGameClick = { appId -> navController.navigate("detail/$appId") }
                    )
                }
            }
            composable(
                route = "detail/{appId}",
                arguments = listOf(navArgument("appId") { type = NavType.IntType })
            ) {
                GameDetailScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToCart = { navController.navigate("cart") },
                    onNavigateToStore = {
                        navController.popBackStack(Screen.Store.route, false)
                        navController.navigate(Screen.Store.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToLibrary = {
                        navController.popBackStack(Screen.Store.route, false)
                        navController.navigate(Screen.Library.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("transactions") {
                TransactionScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = "game-manage/{appId}",
                arguments = listOf(navArgument("appId") { type = NavType.IntType })
            ) {
                GameManageScreen(
                    onBack = { navController.popBackStack() },
                    onViewInStore = { appId -> navController.navigate("detail/$appId") }
                )
            }
            composable("cart") {
                CartScreen(
                    onBack = { navController.popBackStack() },
                    onCheckout = { navController.navigate("checkout") }
                )
            }
            composable("checkout") {
                CheckoutScreen(
                    onBack = { navController.popBackStack() },
                    onSuccess = {
                        navController.navigate("purchase-success") {
                            popUpTo("cart") { inclusive = true }
                        }
                    }
                )
            }
            composable("purchase-success") {
                PurchaseSuccessScreen(
                    onBackToStore = {
                        navController.popBackStack(Screen.Store.route, true)
                        navController.navigate(Screen.Store.route) {
                            launchSingleTop = true
                        }
                    },
                    onBackToLibrary = {
                        navController.popBackStack(Screen.Store.route, false)
                        navController.navigate(Screen.Library.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CartFab(viewModel: CartFabViewModel, onClick: () -> Unit) {
    val cartCount by viewModel.cartCount.collectAsState()
    Box {
        FloatingActionButton(
            onClick = onClick,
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
                containerColor = androidx.compose.ui.graphics.Color(0xFFFF4444)
            ) {
                Text(cartCount.toString(), fontSize = 10.sp)
            }
        }
    }
}
