package com.alfamaniya.ghestyar.feature.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.alfamaniya.ghestyar.feature.help.data.HelpArticle
import com.alfamaniya.ghestyar.feature.help.data.HelpCatalog
import com.alfamaniya.ghestyar.feature.help.data.HelpSearch
import com.alfamaniya.ghestyar.feature.help.data.HelpSection
import com.alfamaniya.ghestyar.ui.navigation.AppScreen
import kotlinx.coroutines.launch

@Composable
fun HelpScreen(
    selectedArticleId: String?,
    onOpenArticle: (String) -> Unit,
    onBackToIndex: () -> Unit,
    onOpenDestination: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val article = HelpCatalog.find(selectedArticleId)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (article == null) {
            HelpIndexScreen(onOpenArticle = onOpenArticle, modifier = modifier)
        } else {
            HelpArticleScreen(
                article = article,
                onOpenArticle = onOpenArticle,
                onBackToIndex = onBackToIndex,
                onOpenDestination = onOpenDestination,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun HelpIndexScreen(
    onOpenArticle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("همه") }

    val filteredArticles = remember(query, selectedCategory) {
        HelpCatalog.articles.filter { article ->
            (selectedCategory == "همه" || article.category == selectedCategory) &&
                HelpSearch.matches(article, query)
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "راهنمای قسط‌یار",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "پاسخ پرسشت را جست‌وجو کن یا از دسته‌بندی‌ها وارد شو.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Text("⌕", style = MaterialTheme.typography.titleLarge) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    TextButton(onClick = { query = "" }) { Text("پاک‌کردن") }
                }
            },
            placeholder = { Text("جست‌وجو؛ مثل بازیابی، سررسید، اعلان…") },
            shape = MaterialTheme.shapes.large
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(HelpCatalog.categories) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                if (query.isBlank()) "موضوعات راهنما" else "نتایج جست‌وجو",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "\${filteredArticles.size} موضوع",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (filteredArticles.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("مطلبی پیدا نشد", fontWeight = FontWeight.Bold)
                    Text(
                        "عبارت دیگری را امتحان کن یا فیلتر دسته‌بندی را روی «همه» بگذار.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { query = ""; selectedCategory = "همه" }) {
                        Text("پاک‌کردن جست‌وجو و فیلترها")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredArticles, key = { it.id }) { article ->
                    HelpArticleListCard(article = article) {
                        onOpenArticle(article.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpArticleListCard(
    article: HelpArticle,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                article.category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                article.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                article.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    "\${article.sections.size} بخش آموزشی",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "مشاهده راهنما  ←",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HelpArticleScreen(
    article: HelpArticle,
    onOpenArticle: (String) -> Unit,
    onBackToIndex: () -> Unit,
    onOpenDestination: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val relatedArticles = remember(article.id) { HelpCatalog.relatedTo(article) }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "article-header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onBackToIndex,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                ) {
                    Text("← بازگشت به همهٔ راهنماها")
                }
                Text(
                    article.category,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    article.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    article.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                article.destination?.let { destination ->
                    Button(
                        onClick = { onOpenDestination(destination) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("رفتن به بخش «\${destination.title(null)}»")
                    }
                }

                if (article.sections.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "پرش به بخش موردنظر",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(article.sections, key = { _, section -> section.id }) { index, section ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(index + 1)
                                    }
                                },
                                label = { Text(section.title) }
                            )
                        }
                    }
                }
            }
        }

        itemsIndexed(article.sections, key = { _, section -> section.id }) { _, section ->
            HelpSectionCard(section)
        }

        if (relatedArticles.isNotEmpty()) {
            item(key = "related-articles") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "راهنماهای مرتبط",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    relatedArticles.forEach { related ->
                        Card(
                            onClick = { onOpenArticle(related.id) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(related.title, fontWeight = FontWeight.Bold)
                                Text(
                                    related.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpSectionCard(section: HelpSection) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                section.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                section.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
