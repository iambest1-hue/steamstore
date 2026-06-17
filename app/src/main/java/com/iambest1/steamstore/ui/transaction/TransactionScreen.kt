package com.iambest1.steamstore.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iambest1.steamstore.data.local.TransactionEntity
import com.iambest1.steamstore.ui.theme.SteamCardBackground
import com.iambest1.steamstore.ui.theme.SteamDarkBlue
import com.iambest1.steamstore.ui.theme.SteamDarkNavy
import com.iambest1.steamstore.ui.theme.SteamMediumBlue
import com.iambest1.steamstore.ui.theme.SteamTextMuted
import com.iambest1.steamstore.ui.theme.SteamTextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionScreen(
    onBack: () -> Unit,
    viewModel: TransactionViewModel = hiltViewModel()
) {
    val transactions by viewModel.transactions.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("交易记录", color = SteamTextPrimary) },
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
        if (transactions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("暂无交易记录", color = SteamTextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text("购买或退款后会在这里显示", color = SteamTextMuted, modifier = Modifier.padding(top = 8.dp))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(transactions) { index, tx ->
                    TransactionItem(index = index + 1, tx = tx)
                }
            }
        }
    }
}

@Composable
private fun TransactionItem(index: Int, tx: TransactionEntity) {
    val isPurchase = tx.type == "purchase"
    val sdf = SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.CHINA)
    val dateStr = sdf.format(Date(tx.timestamp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(SteamCardBackground)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$index.",
            color = SteamTextMuted, fontSize = 12.sp,
            modifier = Modifier.width(28.dp)
        )
        Text(
            text = if (isPurchase) "🛒" else "↩️",
            fontSize = 20.sp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(tx.gameName, color = SteamTextPrimary, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isPurchase) "购买" else "退款",
                color = if (isPurchase) Color(0xFF66CC33) else Color(0xFFFFAA33),
                fontSize = 12.sp
            )
            Text(dateStr, color = SteamTextMuted, fontSize = 11.sp)
        }
        Text(
            text = when {
                tx.amount == 0.0 && isPurchase -> "免费"
                tx.amount == 0.0 -> "¥0.00"
                isPurchase -> "-¥%.2f".format(tx.amount)
                else -> "+¥%.2f".format(tx.amount)
            },
            color = if (isPurchase) SteamTextPrimary else Color(0xFF66CC33),
            fontSize = 15.sp
        )
    }
}
