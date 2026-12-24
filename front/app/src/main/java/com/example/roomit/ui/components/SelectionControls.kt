package com.example.roomit.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roomit.data.*
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.*

@Composable
internal fun OptionList(options: List<String>, selected: List<String>, choose: (String) -> Unit) {
    options.forEach { option ->
        val checked = option in selected
        Surface(
            onClick = { choose(option) },
            shape = MaterialTheme.shapes.medium,
            border =
                BorderStroke(
                    1.dp,
                    if (checked) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
            color =
                if (checked) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surface,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(option, Modifier.weight(1f))
                RadioButton(checked, null)
            }
        }
    }
}

@Composable
internal fun ChoiceStrip(options: List<String>, selected: String, choose: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            Surface(
                selected = option == selected,
                onClick = { choose(option) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                color =
                    if (option == selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(option, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
