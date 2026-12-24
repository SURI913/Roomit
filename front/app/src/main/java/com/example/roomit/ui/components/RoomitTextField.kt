package com.example.roomit.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp

@Composable
internal fun RoomitTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    placeholder: String,
    keyboard: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    maxLength: Int? = null,
    normalize: (String) -> String? = { it },
    rejectedMessage: String? = null,
    transformation: VisualTransformation = VisualTransformation.None,
) {
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    var touched by rememberSaveable { mutableStateOf(false) }
    var rejected by remember { mutableStateOf<String?>(null) }
    val message = rejected ?: error.takeIf { touched && !focused }
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val normalized = normalize(input)
            rejected = when {
                normalized == null -> rejectedMessage
                maxLength != null && normalized.length > maxLength -> "${maxLength}자까지 입력할 수 있어요."
                else -> null
            }
            if (normalized != null && rejected == null) onValueChange(normalized)
        },
        modifier = Modifier.fillMaxWidth().onFocusChanged {
            if (focused && !it.isFocused) {
                touched = true
                rejected = null
            }
            focused = it.isFocused
        },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        isError = message != null,
        supportingText = message?.let { text -> @Composable { Text(text) } },
        visualTransformation = transformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onNext = { focus.moveFocus(FocusDirection.Next) },
            onDone = { focus.clearFocus() },
        ),
    )
}
