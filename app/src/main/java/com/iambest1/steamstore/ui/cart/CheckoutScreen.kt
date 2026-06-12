package com.iambest1.steamstore.ui.cart

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.iambest1.steamstore.ui.theme.SteamButtonBlue
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamLightBlue
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: CheckoutViewModel = hiltViewModel()
) {
    val items by viewModel.cartItems.collectAsState()
    val user by viewModel.user.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    var agreedToTerms by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val total = items.sumOf { it.price }

    LaunchedEffect(Unit) {
        viewModel.checkoutEvent.collect { event ->
            when (event) {
                is CheckoutEvent.Success -> onSuccess()
                is CheckoutEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("确认付款", color = SteamTextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = SteamTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SteamDarkNavy)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SteamDarkBlue
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
            // Order summary
            Text("订单摘要", color = SteamTextPrimary, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(SteamCardBackground)
                    .padding(12.dp)
            ) {
                items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = item.headerImage,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(60.dp, 28.dp).clip(RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(item.name, color = SteamTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("¥%.2f".format(item.price), color = SteamTextPrimary, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = SteamMediumBlue)
            Spacer(modifier = Modifier.height(16.dp))

            // Payment method
            Text("支付方式", color = SteamTextPrimary, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(SteamCardBackground)
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Steam 钱包", color = SteamTextPrimary, fontSize = 14.sp)
                    Text("当前余额：¥%.2f".format(user?.balance ?: 0.0), color = SteamTextMuted, fontSize = 12.sp)
                }
                Text("¥%.2f".format(total), color = SteamTextPrimary, fontSize = 16.sp)
            }

            if ((user?.balance ?: 0.0) < total) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("余额不足，无法完成购买", color = androidx.compose.ui.graphics.Color(0xFFFF6B6B), fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Terms agreement
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = agreedToTerms,
                    onCheckedChange = { agreedToTerms = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = SteamLightBlue,
                        uncheckedColor = SteamTextMuted
                    )
                )
                Text(
                    text = "我同意《Steam 订户协议》中的条款（模拟）",
                    color = SteamTextMuted,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Purchase button
            Button(
                onClick = { viewModel.confirmPurchase() },
                enabled = agreedToTerms && !isProcessing && (user?.balance ?: 0.0) >= total,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SteamButtonBlue,
                    contentColor = SteamTextPrimary,
                    disabledContainerColor = SteamMediumBlue,
                    disabledContentColor = SteamTextMuted
                )
            ) {
                Text(if (isProcessing) "处理中..." else "确认购买")
            }
        }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SteamLightBlue, strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("正在处理您的订单...", color = SteamTextPrimary, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
