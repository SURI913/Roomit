package com.example.roomit.ui.account

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.roomit.R
import com.example.roomit.data.*
import com.example.roomit.ui.components.ProductImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationScreen(
    back: () -> Unit,
    settings: () -> Unit,
    product: (Long) -> Product?,
    orders: () -> Unit,
    detail: (Long) -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val items by NotificationInbox.items.collectAsState()
    var loaded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { NotificationInbox.load(context) }
        loaded = true
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("알림") },
                navigationIcon = {
                    IconButton(onClick = back) {
                        Icon(painterResource(R.drawable.ic_left), "뒤로 가기", Modifier.size(18.dp))
                    }
                },
                actions = {
                    IconButton(onClick = settings) {
                        Icon(painterResource(R.drawable.ic_settings), "알림 설정", Modifier.size(21.dp))
                    }
                },
            )
        },
    ) { padding ->
        val viewport = Modifier.fillMaxSize().padding(padding)
        if (loaded && items.isEmpty()) {
            Column(viewport, Arrangement.Center, Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.ic_bell), null, Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Text("아직 받은 알림이 없어요.")
            }
        } else if (items.isNotEmpty()) {
            LazyColumn(viewport) {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.End) {
                        TextButton(enabled = items.any { !it.read }, onClick = {
                            scope.launch(Dispatchers.IO) { NotificationInbox.update(context) { it.markRead() } }
                        }) { Text("모두 읽음") }
                    }
                }
                items(items, key = { it.id }) { item ->
                    val target = product(item.productId)
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    NotificationInbox.update(context) { it.markRead(item.id) }
                                }
                                if (item.orderId != null) orders()
                                else if (target != null) detail(item.productId)
                                else snackbar.showSnackbar("상품을 찾을 수 없습니다.")
                            }
                        }.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (target != null) ProductImage(target, Modifier.size(64.dp))
                        else Icon(painterResource(R.drawable.ic_bell), null, Modifier.size(48.dp))
                        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(item.body, style = MaterialTheme.typography.bodyMedium)
                            Text(DateUtils.getRelativeTimeSpanString(item.receivedAt, maxOf(now, item.receivedAt),
                                DateUtils.MINUTE_IN_MILLIS).toString(), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!item.read) {
                            Box(Modifier.align(Alignment.Top).padding(top = 6.dp).size(8.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                .semantics { contentDescription = "읽지 않음" })
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}
