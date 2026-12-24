package com.example.roomit.ui.components

import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.roomit.data.Product

internal enum class ProductSort(val label: String, val order: Comparator<Product>) {
    Latest("최신순", compareByDescending { it.id }),
    Cheapest("낮은 가격순", compareBy { it.priceWon }),
    Highest("높은 가격순", compareByDescending { it.priceWon }),
    Name("상품명순", compareBy { it.name }),
}

@Composable
internal fun ProductHeader(title: String, sort: ProductSort, onSelect: (ProductSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(sort.label)
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(R.drawable.ic_right), null, Modifier.size(14.dp).rotate(90f))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                ProductSort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label, fontWeight = if (option == sort) FontWeight.Bold else FontWeight.Normal) },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        },
                    )
                }
            }
        }
    }
}
