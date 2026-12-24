package com.example.roomit.ui.home

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.example.roomit.ui.components.rememberFocus
import kotlinx.coroutines.*

internal typealias HomeImages = LoadCache<ImageBitmap>

private fun HomeImages.requestImage(id: Int, resources: Resources, retry: Boolean = false) {
    request(id, retry) {
        withContext(Dispatchers.IO) {
            requireNotNull(BitmapFactory.decodeResource(resources, id)).asImageBitmap()
        }
    }
}

@Composable
internal fun HomeImageSlot(
    id: Int?,
    images: HomeImages?,
    placeholder: @Composable (Boolean) -> Unit,
    modifier: Modifier,
    content: @Composable (ImageBitmap?, State<Float>?) -> Unit,
) {
    if (images == null || id == null) {
        content(null, null)
        return
    }
    val resources = LocalContext.current.applicationContext.resources
    key(id) {
        val state = images[id]
        val cached = remember { state is LoadState.Ready }
        LaunchedEffect(images, id) { images.requestImage(id, resources) }
        when (state) {
            LoadState.Pending -> placeholder(false)
            LoadState.Loading -> placeholder(true)
            is LoadState.Error -> Box(modifier, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("이미지 로딩 실패", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { images.requestImage(id, resources, retry = true) }) { Text("다시 시도") }
                }
            }
            is LoadState.Ready -> content(state.value, if (cached) null else rememberFocus())
        }
    }
}
