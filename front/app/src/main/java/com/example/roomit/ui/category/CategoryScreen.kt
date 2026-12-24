package com.example.roomit.ui.category

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roomit.data.*
import com.example.roomit.ui.components.*

@Composable
internal fun CategoryScreen(
    model: CategoryViewModel,
    onOpenList: () -> Unit,
    onSearch: () -> Unit,
) {
    val (group, category, subcategory) = model.uiState
    val tabInset = LocalTabBarInset.current
    val groupCategories = model.groupCategories
    Scaffold(
        topBar = { RoomitTopBar("카테고리", onSearch = onSearch) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (groupCategories.isEmpty()) {
                Text("등록된 카테고리가 없어요.", Modifier.padding(16.dp))
                return@Column
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                groupCategories.keys.forEach { item ->
                    FilterChip(
                        group == item,
                        { model.selectGroup(item) },
                        { Text(item) },
                        Modifier.weight(1f),
                        colors = categoryChipColors(),
                        border = categoryChipBorder(group == item),
                    )
                }
            }
            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier.width(100.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = tabInset)
                ) {
                    groupCategories.getValue(group).keys.forEach { item ->
                        Text(
                            item,
                            Modifier.fillMaxWidth()
                                .clickable {
                                    model.selectCategory(item)
                                    if (groupCategories.getValue(group).getValue(item).size == 1) {
                                        onOpenList()
                                    }
                                }
                                .background(
                                    if (category == item) MaterialTheme.colorScheme.surfaceVariant
                                    else MaterialTheme.colorScheme.surface
                                )
                                .padding(16.dp),
                            fontWeight =
                                if (category == item) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(bottom = tabInset).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionTitle(category)
                    Choices(groupCategories.getValue(group).getValue(category), listOf(subcategory)) {
                        model.selectSubcategory(it)
                        onOpenList()
                    }
                }
            }
        }
    }
}
