package com.example.roomit.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import com.example.roomit.ui.theme.RoomitBrown
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.roomit.ui.theme.RoomitGray100
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ActionBottomSheet(
    bottomInsetApplied: Boolean = false,
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable (bottomInset: Dp) -> Unit,
) {
    val state = rememberStandardBottomSheetState(initialValue = SheetValue.Expanded)
    val scope = rememberCoroutineScope()
    val isExpanded = state.currentValue == SheetValue.Expanded
    val handleHeight = 28.dp
    var actionsHeight by remember { mutableIntStateOf(0) }
    // 시스템 바 높이를 시트 자체에 포함해 펼친 버튼과 접힌 손잡이를 보호한다.
    val bottomInsets = if (bottomInsetApplied) WindowInsets(0) else WindowInsets.safeDrawing
        .union(WindowInsets.navigationBarsIgnoringVisibility)
        .only(WindowInsetsSides.Bottom)
    val bottomSpace = bottomInsets.asPaddingValues().calculateBottomPadding()
    val peek = handleHeight + bottomSpace
    val handle: @Composable () -> Unit = {
        Box(
            Modifier.fillMaxWidth().height(handleHeight).clickable(
                onClickLabel = if (isExpanded) "접기" else "펼치기",
            ) {
                scope.launch {
                    if (isExpanded) state.partialExpand() else state.expand()
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_right),
                contentDescription = if (isExpanded) "하단 메뉴 접기" else "하단 메뉴 펼치기",
                tint = RoomitBrown,
                modifier = Modifier.size(18.dp).rotate(if (isExpanded) 90f else -90f),
            )
        }
    }
    BottomSheetScaffold(
        modifier = Modifier.fillMaxSize()
            .background(RoomitGray100)
            .consumeWindowInsets(bottomInsets)
            .drawWithContent {
                // 접거나 드래그할 때 버튼이 투명한 시스템 바 뒤로 비치지 않게 한다.
                clipRect(bottom = (size.height - bottomSpace.toPx()).coerceAtLeast(0f)) {
                    this@drawWithContent.drawContent()
                }
            },
        scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = state),
        sheetPeekHeight = peek,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetContainerColor = Color.Transparent,
        sheetContentColor = MaterialTheme.colorScheme.onSurface,
        sheetShadowElevation = 0.dp,
        sheetDragHandle = null,
        sheetContent = {
            handle()
            Column(
                Modifier.fillMaxWidth()
                    .onSizeChanged { actionsHeight = it.height }
                    .background(RoomitGray100, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(top = 16.dp)
                    .padding(bottom = bottomSpace)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = actions,
            )
        },
    ) {
        // 투명한 손잡이는 본문 위에 겹치고, 버튼 영역과 시스템 바만 비워 둔다.
        val actionsInset = with(LocalDensity.current) { actionsHeight.toDp() }
        content(if (isExpanded) maxOf(actionsInset, bottomSpace) else bottomSpace)
    }
}

@Composable
internal fun SheetOutlinedButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = ButtonDefaults.outlinedButtonColors()
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = colors,
        border = BorderStroke(1.dp, if (enabled) colors.contentColor else colors.disabledContentColor),
        content = content,
    )
}
