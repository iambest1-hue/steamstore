package com.iambest1.steamstore.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary

@Composable
fun LoginScreen(
    viewModel: LoginViewModel = hiltViewModel()
) {
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var userName by remember { mutableStateOf("") }

    val backupViewModel = hiltViewModel<com.iambest1.steamstore.ui.profile.BackupViewModel>()
    val context = LocalContext.current

    // Auto-login after successful import
    val backupMessage by backupViewModel.message.collectAsState(initial = null)
    LaunchedEffect(Unit) {
        backupViewModel.importedUserName.collect { userName ->
            if (!userName.isNullOrBlank()) {
                viewModel.login(userName)
            }
        }
    }

    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { backupViewModel.importData(it) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SteamDarkBlue)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Steam模拟商店",
            style = MaterialTheme.typography.headlineLarge,
            color = SteamTextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "输入用户名即可登录或注册",
            style = MaterialTheme.typography.bodyMedium,
            color = SteamTextMuted
        )

        Spacer(modifier = Modifier.height(48.dp))

        OutlinedTextField(
            value = userName,
            onValueChange = { userName = it },
            label = { Text("用户名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SteamLightBlue,
                unfocusedBorderColor = SteamMediumBlue,
                focusedLabelColor = SteamLightBlue,
                unfocusedLabelColor = SteamTextMuted,
                cursorColor = SteamLightBlue,
                focusedTextColor = SteamTextPrimary,
                unfocusedTextColor = SteamTextPrimary
            )
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (backupMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(backupMessage!!, color = SteamLightBlue, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.login(userName) },
            enabled = userName.isNotBlank() && !isLoading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SteamButtonBlue, contentColor = SteamTextPrimary),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(if (isLoading) "登录中..." else "登录 / 注册")
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = { importLauncher.launch(arrayOf("application/json")) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text("从备份文件导入数据", color = SteamTextMuted)
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "本应用为模拟演示，非真实Steam账号",
            style = MaterialTheme.typography.bodySmall,
            color = SteamTextMuted
        )
    }
}
