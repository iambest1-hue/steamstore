package com.iambest1.steamstore.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import com.iambest1.steamstore.ui.theme.SteamTextSecondary

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SteamDarkBlue)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Avatar
        Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = null,
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(SteamMediumBlue)
                .padding(16.dp),
            tint = SteamLightBlue
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Username
        Text(
            text = user?.userName ?: "",
            style = MaterialTheme.typography.headlineMedium,
            color = SteamTextPrimary
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Balance card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SteamMediumBlue)
                .padding(20.dp)
        ) {
            Text(
                text = "钱包余额",
                color = SteamTextMuted,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "¥ %.2f".format(user?.balance ?: 0.0),
                color = SteamTextPrimary,
                fontSize = 28.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.topUp(50.0) },
                    colors = ButtonDefaults.buttonColors(containerColor = SteamLightBlue),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("+¥50")
                }
                Button(
                    onClick = { viewModel.topUp(200.0) },
                    colors = ButtonDefaults.buttonColors(containerColor = SteamLightBlue),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("+¥200")
                }
                Button(
                    onClick = { viewModel.topUp(500.0) },
                    colors = ButtonDefaults.buttonColors(containerColor = SteamLightBlue),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("+¥500")
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Info
        Text(
            text = "V0.2 · 模拟演示 · 非真实Steam账号",
            color = SteamTextMuted,
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Logout
        OutlinedButton(
            onClick = { viewModel.logout() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SteamTextSecondary)
        ) {
            Text("退出登录")
        }
    }
}
