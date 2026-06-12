package com.iambest1.steamstore.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.iambest1.steamstore.ui.detail.GameDetailScreen
import com.iambest1.steamstore.ui.login.LoginScreen
import com.iambest1.steamstore.ui.profile.ProfileScreen
import com.iambest1.steamstore.ui.library.LibraryScreen
import com.iambest1.steamstore.ui.store.StoreScreen
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Store : Screen("store", "商店", Icons.Filled.Store)
    data object Library : Screen("library", "库", Icons.Filled.PlayArrow)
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

    val bottomTabs = listOf(Screen.Store, Screen.Library, Screen.Profile)
    val showBottomBar = currentDestination?.route in bottomTabs.map { it.route }

    Scaffold(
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
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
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
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Store.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Store.route) {
                StoreScreen(
                    onGameClick = { appId ->
                        navController.navigate("detail/$appId")
                    }
                )
            }
            composable(Screen.Library.route) {
                LibraryScreen(
                    onGameClick = { appId ->
                        navController.navigate("detail/$appId")
                    }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen()
            }
            composable(
                route = "detail/{appId}",
                arguments = listOf(navArgument("appId") { type = NavType.IntType })
            ) {
                GameDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
