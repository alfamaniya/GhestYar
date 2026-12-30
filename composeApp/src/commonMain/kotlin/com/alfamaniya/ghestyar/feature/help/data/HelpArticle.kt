package com.alfamaniya.ghestyar.feature.help.data

import com.alfamaniya.ghestyar.ui.navigation.AppScreen

/**
 * Help content is plain data. The renderer does not know how an article is written
 * and can display articles added by any feature module.
 */
data class HelpArticle(
    val id: String,
    val category: String,
    val title: String,
    val summary: String,
    val keywords: List<String>,
    val sections: List<HelpSection>,
    val destination: AppScreen? = null,
    val relatedArticleIds: List<String> = emptyList()
)

data class HelpSection(
    /** Stable in-app anchor. Do not change it after the article is published. */
    val id: String,
    val title: String,
    val body: String
)
