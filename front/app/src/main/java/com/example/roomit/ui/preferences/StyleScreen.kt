package com.example.roomit.ui.preferences

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roomit.R
import com.example.roomit.ui.components.*
import com.example.roomit.ui.theme.RoomitBrown
import com.example.roomit.ui.theme.RoomitWhite

private val styleRows = listOf(
    "내추럴 우드" to R.drawable.style_natural,
    "미니멀" to R.drawable.style_minimal,
    "모던" to R.drawable.style_modern,
    "앤티크" to R.drawable.style_antique,
    "북유럽" to R.drawable.style_nordic,
    "코지" to R.drawable.style_cozy,
    "인더스트리얼" to R.drawable.style_industrial,
    "컬러풀" to R.drawable.style_colorful,
).chunked(2)

@Composable
internal fun StyleScreen(
    model: PreferenceFlowViewModel,
    goBack: () -> Unit,
    onReset: () -> Unit,
    next: () -> Unit,
) {
    with(model) {
        WizardPage(
            1,
            "스타일 선택",
            "어떤 분위기의 방을 좋아하세요?",
            "마음에 드는 스타일을 선택해 주세요 · 복수 선택",
            goBack,
            next,
            next,
            onReset,
        ) {
            styleRows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (style, photo) ->
                        val isSelected = style in styles
                        val photoScale by animateFloatAsState(
                            targetValue = if (isSelected) 0.95f else 1f,
                            animationSpec = tween(durationMillis = 220),
                            label = "스타일 사진 크기",
                        )
                        Card(
                            onClick = { toggleStyle(style) },
                            modifier = Modifier.weight(1f).semantics { selected = isSelected },
                            border = if (isSelected) BorderStroke(6.dp, RoomitBrown) else null,
                            colors =
                                CardDefaults.cardColors(
                                    containerColor = if (isSelected) RoomitBrown else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isSelected) RoomitWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                        ) {
                            Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                                Image(
                                    painterResource(photo),
                                    contentDescription = null,
                                    modifier = Modifier.matchParentSize().graphicsLayer {
                                        scaleX = photoScale
                                        scaleY = photoScale
                                    },
                                    contentScale = ContentScale.Crop,
                                )
                                if (isSelected) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(26.dp),
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            Text(style, Modifier.padding(12.dp), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}
