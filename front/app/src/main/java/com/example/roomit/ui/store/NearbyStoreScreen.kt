package com.example.roomit.ui.store

import com.example.roomit.hasLocationPermission
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.roomit.R
import com.example.roomit.data.remote.StoreInfo
import com.example.roomit.ui.components.LocalTabBarInset
import com.google.android.gms.maps.model.*
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch

private val StoreInfo.point get() = LatLng(latitude, longitude)
private val StoreInfo.stock: String get() {
    val count = quantity ?: return "재고 미확인"
    return when {
        count == 0 -> "품절 · 0개"
        stockStatus == "LOW_STOCK" -> "재고 부족 · ${count}개"
        else -> "재고 ${count}개"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NearbyStoreScreen(model: NearbyStoreViewModel, productId: Long, name: String?, goBack: () -> Unit) {
    val context = LocalContext.current
    val allowed = context.hasLocationPermission()
    var refresh by remember { mutableIntStateOf(0) }
    val state by produceState<StoreState>(StoreState.Loading, allowed, refresh, productId) {
        value = StoreState.Loading
        value = model.load(productId, if (allowed) currentLocation(context) else null)
    }

    Scaffold(modifier = Modifier.padding(bottom = LocalTabBarInset.current), topBar = {
        TopAppBar(
            title = { Text("가까운 매장 찾기") },
            navigationIcon = {
                IconButton(onClick = goBack) {
                    Icon(painterResource(R.drawable.ic_left), "뒤로 가기", Modifier.size(18.dp))
                }
            },
            actions = { TextButton(onClick = { refresh++ }) { Text("새로고침") } },
        )
    }) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name ?: "상품별 매장 재고", style = MaterialTheme.typography.titleMedium, maxLines = 1)
            when (val result = state) {
                StoreState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                StoreState.Failed -> {
                    Text("매장 정보를 불러오지 못했어요. 서버 연결을 확인해 주세요.")
                    Button(onClick = { refresh++ }) { Text("다시 시도") }
                }
                is StoreState.Ready -> {
                    if (result.location == null) {
                        TextButton(onClick = { refresh++ }) {
                            Text(if (!allowed) "설정에서 위치 권한 허용 후 다시 찾기" else "위치를 찾지 못했어요 · 다시 찾기")
                        }
                    }
                    else if (result.stores.isEmpty()) Text("100km 이내에 이 상품을 전시하는 매장이 없어요.")
                    else key(result) { StoreMap(result) }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.StoreMap(result: StoreState.Ready) {
    val stores = result.stores
    var selected by remember { mutableStateOf(stores.first()) }
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(selected.point, 15f)
    }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    fun focus(store: StoreInfo) {
        selected = store
        camera.position = CameraPosition.fromLatLngZoom(store.point, 15f)
    }
    Card(Modifier.fillMaxWidth().weight(1f)) {
        GoogleMap(Modifier.fillMaxSize(), cameraPositionState = camera) {
            result.location?.let {
                Marker(state = rememberUpdatedMarkerState(LatLng(it.latitude, it.longitude)),
                    title = "내 위치", icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
            }
            stores.forEachIndexed { index, store ->
                key(store.storeId) {
                    Marker(
                        state = rememberUpdatedMarkerState(store.point),
                        title = store.name, snippet = store.stock,
                        zIndex = if (store == selected) 1f else 0f,
                        onClick = {
                            selected = store
                            scope.launch { list.animateScrollToItem(index) }
                            false
                        },
                    )
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("${stores.size}개 매장" + if (result.location != null) " · 100km 이내 직선거리순" else "",
            modifier = Modifier.align(androidx.compose.ui.Alignment.CenterVertically))
        result.location?.let {
            TextButton(onClick = {
                camera.position = CameraPosition.fromLatLngZoom(LatLng(it.latitude, it.longitude), 15f)
            }) { Text("내 위치") }
        }
    }
    LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(stores, key = { _, store -> store.storeId }) { _, store ->
            Card(onClick = { focus(store) }, modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (selected == store)
                    MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(store.name + (store.distanceKm?.let { " · $it km" } ?: ""),
                        style = MaterialTheme.typography.titleMedium)
                    Text(store.address, style = MaterialTheme.typography.bodySmall)
                    Text(store.stock, color = if (store.quantity == 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
