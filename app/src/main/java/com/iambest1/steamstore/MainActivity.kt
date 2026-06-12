package com.iambest1.steamstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.iambest1.steamstore.ui.navigation.AppNavigation
import com.iambest1.steamstore.ui.theme.SteamStoreTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SteamStoreTheme {
                AppNavigation()
            }
        }
    }
}
