package com.example.roomit.ui.components

import androidx.compose.material3.Icon
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun ExpandableSearchField(
    query: String,
    onQueryChange: ((String) -> Unit)?,
    onSearch: (() -> Unit)?,
    modifier: Modifier = Modifier,
    placeholder: String = "상품 검색",
    collapsedTitle: (@Composable () -> Unit)? = null,
) {
    var requestInputFocus by rememberSaveable { mutableStateOf(true) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = MaterialTheme.colorScheme
    LaunchedEffect(Unit) {
        if (onQueryChange != null && requestInputFocus) {
            focusRequester.requestFocus()
            keyboard?.show()
            requestInputFocus = false
        }
    }

    Box(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (onQueryChange != null) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth()
                    .focusRequester(focusRequester)
                    .semantics { contentDescription = placeholder },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).border(
                            width = 1.dp,
                            color = colors.outline,
                            shape = RoundedCornerShape(24.dp),
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f).padding(start = 14.dp, top = 8.dp, bottom = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    modifier = Modifier.clearAndSetSemantics {},
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                            innerTextField()
                        }
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(40.dp).semantics { contentDescription = "검색어 지우기" },
                        ) {
                            Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(16.dp).rotate(45f))
                        }
                    }
                },
            )
        } else {
            Box(Modifier.align(Alignment.CenterStart).padding(end = 48.dp)) { collapsedTitle?.invoke() }
            IconButton(
                onClick = { onSearch?.invoke() },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "검색 열기" },
            ) {
                Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp), tint = colors.primary)
            }
        }
    }
}
