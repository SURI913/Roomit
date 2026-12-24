package com.example.roomit.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

internal object PhoneNumberFormat : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = buildString {
            text.text.forEachIndexed { index, digit ->
                if (index == 3 || index == 7) append('-')
                append(digit)
            }
        }
        val offsets = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = when {
                offset <= 3 -> offset
                offset <= 7 -> offset + 1
                else -> offset + 2
            }

            override fun transformedToOriginal(offset: Int) = when {
                offset <= 3 -> offset
                offset <= 8 -> offset - 1
                else -> offset - 2
            }
        }
        return TransformedText(AnnotatedString(formatted), offsets)
    }
}
