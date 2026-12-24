package com.example.roomit.ui.order

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.example.roomit.data.ReviewRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.roomit.ui.components.Frame
import com.example.roomit.ui.components.ProductPhoto
import com.example.roomit.ui.components.SectionTitle
import com.example.roomit.ui.theme.RoomitYellow

@Composable
internal fun ReviewScreen(productName: String, image: String?, productId: Long, reviews: ReviewRepository, back: () -> Unit) {
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var content by rememberSaveable { mutableStateOf("") }
    var id by rememberSaveable { mutableStateOf<Long?>(null) }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    LaunchedEffect(productId, reviews, retry) {
        if (loaded) return@LaunchedEffect
        error = null
        try {
            reviews.mine(productId)?.let {
                id = it.reviewId
                rating = it.rating
                content = it.content
            }
            loaded = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = "내 후기를 불러오지 못했어요."
        }
    }
    if (!loaded) {
        Frame("내 후기", back) {
            if (error == null) CircularProgressIndicator()
            else {
                Text(error.orEmpty())
                TextButton(onClick = { retry++ }) { Text("다시 시도") }
            }
        }
        return
    }

    fun submit(delete: Boolean) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                if (delete) reviews.delete(productId, checkNotNull(id))
                else reviews.save(productId, id, rating, content)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = when ((e as? HttpException)?.code()) {
                    400, 409 -> "후기를 저장할 수 없어요. 이미 등록했다면 화면을 다시 열어 주세요."
                    401 -> "다시 로그인해 주세요."
                    403 -> "내가 작성한 후기만 변경할 수 있어요."
                    404 -> "상품이나 후기가 사라졌어요. 화면을 다시 열어 주세요."
                    else -> "요청을 완료하지 못했어요. 연결을 확인하고 다시 시도해 주세요."
                }
                busy = false
                return@launch
            }
            Toast.makeText(context, if (delete) "후기를 삭제했어요." else "후기를 저장했어요.", Toast.LENGTH_SHORT).show()
            back()
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("후기를 삭제할까요?") },
            text = { Text("삭제한 후기는 복구할 수 없어요.") },
            confirmButton = { TextButton(onClick = { confirm = false; submit(true) }) { Text("삭제") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("취소") } },
        )
    }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().imePadding()) {
        Frame(if (id == null) "후기 작성" else "후기 수정", back, action = {
            Column(Modifier.fillMaxWidth()) {
                error?.let { Text(it, color = colors.error) }
                Button(onClick = { submit(false) }, enabled = !busy && rating in 1..5 && content.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()) {
                    Text(if (busy) "처리 중…" else if (id == null) "후기 등록하기" else "수정 내용 저장")
                }
            }
        }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ProductPhoto(image, productName, Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)))
                Text(productName, style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            ReviewFields(rating, content, busy, { rating = it }, { content = it })
            if (id != null) {
                TextButton(enabled = !busy, onClick = { confirm = true }) {
                    Text("후기 삭제", color = colors.error)
                }
            }
        }
    }
}

@Composable
internal fun ReviewFields(
    rating: Int, content: String, busy: Boolean,
    onRating: (Int) -> Unit, onContent: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("상품은 어떠셨나요?", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.selectableGroup().padding(vertical = 8.dp)) {
            for (score in 1..5) {
                Box(
                    Modifier.size(48.dp).selectable(
                        selected = rating == score, enabled = !busy,
                        role = Role.RadioButton,
                        onClick = { onRating(score) },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("★", fontSize = 38.sp, lineHeight = 44.sp,
                        color = if (score <= rating) RoomitYellow else colors.outlineVariant,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = "${score}점" })
                }
            }
        }
        Text(
            listOf("별점을 선택해 주세요", "많이 아쉬워요", "아쉬워요", "보통이에요", "만족해요", "아주 만족해요")[rating],
            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
        )
    }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    SectionTitle("상품 후기")
    OutlinedTextField(
        value = content, enabled = !busy,
        onValueChange = { if (it.length <= 1000) onContent(it) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        minLines = 5, maxLines = 8,
        placeholder = { Text("색감이나 크기, 실제로 사용해 본 느낌을 알려주세요.") },
        supportingText = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text("${content.length} / 1000")
            }
        },
    )
}
