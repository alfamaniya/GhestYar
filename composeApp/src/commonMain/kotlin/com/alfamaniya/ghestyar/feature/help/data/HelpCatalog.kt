package com.alfamaniya.ghestyar.feature.help.data

import com.alfamaniya.ghestyar.feature.help.data.articles.backupHelpArticles
import com.alfamaniya.ghestyar.feature.help.data.articles.calendarArchiveHelpArticles
import com.alfamaniya.ghestyar.feature.help.data.articles.coreHelpArticles
import com.alfamaniya.ghestyar.feature.help.data.articles.settingsHelpArticles

/**
 * Single registration point for independently maintained help modules.
 * Add a new article module here without changing HelpScreen or navigation.
 */
object HelpCatalog {
    val articles: List<HelpArticle> = buildList {
        addAll(coreHelpArticles)
        addAll(calendarArchiveHelpArticles)
        addAll(backupHelpArticles)
        addAll(settingsHelpArticles)
    }

    val categories: List<String>
        get() = listOf("همه") + articles.map { it.category }.distinct()

    fun find(id: String?): HelpArticle? =
        id?.let { articleId -> articles.firstOrNull { it.id == articleId } }

    fun relatedTo(article: HelpArticle): List<HelpArticle> =
        article.relatedArticleIds.mapNotNull(::find)
}

/** Persian-aware normalisation shared by every help module. */
object HelpSearch {
    fun normalize(value: String): String = value
        .lowercase()
        .replace('ي', 'ی')
        .replace('ى', 'ی')
        .replace('ك', 'ک')
        .replace('ۀ', 'ه')
        .replace("هٔ", "ه")
        .replace("\u200c", "")
        .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    fun matches(article: HelpArticle, query: String): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isBlank()) return true

        val searchableText = buildString {
            append(article.title).append(' ')
            append(article.category).append(' ')
            append(article.summary).append(' ')
            article.keywords.forEach { append(it).append(' ') }
            article.sections.forEach { section ->
                append(section.title).append(' ')
                append(section.body).append(' ')
            }
        }
        return normalize(searchableText).contains(normalizedQuery)
    }
}
