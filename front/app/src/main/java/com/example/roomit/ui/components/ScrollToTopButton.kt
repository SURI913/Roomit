package com.example.roomit.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.roomit.ui.theme.RoomitBrown
import com.example.roomit.ui.theme.RoomitWhite
import kotlinx.coroutines.launch

@Composable
internal fun ScrollToTopButton(grid: LazyGridState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val showTop by remember(grid) { derivedStateOf { grid.firstVisibleItemIndex > 0 } }
    ScrollToTopButton(showTop, modifier) { scope.launch { grid.animateScrollToItem(0) } }
}

@Composable
internal fun ScrollToTopButton(scroll: ScrollState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val showTop by remember(scroll) {
        derivedStateOf { scroll.viewportSize > 0 && scroll.value >= scroll.viewportSize }
    }
    ScrollToTopButton(showTop, modifier) { scope.launch { scroll.animateScrollTo(0) } }
}

@Composable
private fun ScrollToTopButton(visible: Boolean, modifier: Modifier, onClick: () -> Unit) {
    AnimatedVisibility(visible = visible, modifier = modifier) {
        SmallFloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = RoomitBrown,
            contentColor = RoomitWhite,
        ) {
            Icon(painterResource(R.drawable.ic_right), "맨 위로 이동", Modifier.size(16.dp).rotate(-90f))
        }
    }
}
