package com.florilegia.ui.screens.store.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.florilegia.data.model.CategoryItem
import com.florilegia.data.model.GenreItem
import com.florilegia.data.model.LanguageItem
import com.florilegia.domain.BookSortOption
import com.florilegia.domain.CatalogFilterState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookstoreFilterSheet(
    currentFilter: CatalogFilterState,
    genres: List<GenreItem>,
    categories: List<CategoryItem>,
    languages: List<LanguageItem>,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onApply: (
        genreId: String?,
        categoryId: String?,
        languageId: String?,
        minPrice: Double?,
        maxPrice: Double?,
        sortOption: BookSortOption,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedGenreId by remember(currentFilter) { mutableStateOf(currentFilter.genreId) }
    var selectedCategoryId by remember(currentFilter) { mutableStateOf(currentFilter.categoryId) }
    var selectedLanguageId by remember(currentFilter) { mutableStateOf(currentFilter.languageId) }
    var minPriceText by remember(currentFilter) {
        mutableStateOf(currentFilter.minPrice?.toString().orEmpty())
    }
    var maxPriceText by remember(currentFilter) {
        mutableStateOf(currentFilter.maxPrice?.toString().orEmpty())
    }
    var sortOption by remember(currentFilter) { mutableStateOf(currentFilter.sortOption) }
    var priceError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Filter & Sort",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Sort By", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BookSortOption.entries.forEach { opt ->
                        FilterChip(
                            selected = sortOption == opt,
                            onClick = { sortOption = opt },
                            label = { Text(opt.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Price Range (USD)", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = minPriceText,
                        onValueChange = {
                            minPriceText = it
                            priceError = null
                        },
                        label = { Text("Min ($)") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = {
                            maxPriceText = it
                            priceError = null
                        },
                        label = { Text("Max ($)") },
                        placeholder = { Text("50.00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                priceError?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (genres.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Genre", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedGenreId == null,
                            onClick = { selectedGenreId = null },
                            label = { Text("All") },
                        )
                        genres.forEach { genre ->
                            FilterChip(
                                selected = selectedGenreId == genre.id,
                                onClick = {
                                    selectedGenreId = if (selectedGenreId == genre.id) null else genre.id
                                },
                                label = { Text(genre.name) },
                            )
                        }
                    }
                }
            }

            if (categories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedCategoryId == null,
                            onClick = { selectedCategoryId = null },
                            label = { Text("All") },
                        )
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = {
                                    selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                                },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
            }

            if (languages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Language", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedLanguageId == null,
                            onClick = { selectedLanguageId = null },
                            label = { Text("All") },
                        )
                        languages.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguageId == lang.id,
                                onClick = {
                                    selectedLanguageId = if (selectedLanguageId == lang.id) null else lang.id
                                },
                                label = { Text("${lang.name} (${lang.code.uppercase()})") },
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Reset")
                }
                Button(
                    onClick = {
                        val minTrim = minPriceText.trim().replace(',', '.')
                        val maxTrim = maxPriceText.trim().replace(',', '.')
                        val parsedMin = if (minTrim.isEmpty()) null else minTrim.toDoubleOrNull()
                        val parsedMax = if (maxTrim.isEmpty()) null else maxTrim.toDoubleOrNull()

                        when {
                            minTrim.isNotEmpty() && (parsedMin == null || parsedMin < 0.0) ->
                                priceError = "Enter a valid minimum price."
                            maxTrim.isNotEmpty() && (parsedMax == null || parsedMax < 0.0) ->
                                priceError = "Enter a valid maximum price."
                            parsedMin != null && parsedMax != null && parsedMin > parsedMax ->
                                priceError = "Minimum price cannot exceed maximum price."
                            else -> {
                                onApply(
                                    selectedGenreId,
                                    selectedCategoryId,
                                    selectedLanguageId,
                                    parsedMin,
                                    parsedMax,
                                    sortOption,
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.weight(1.4f).height(48.dp),
                ) {
                    Text("Apply Filters")
                }
            }
        }
    }
}