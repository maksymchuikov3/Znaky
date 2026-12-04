package com.znaky.core.model

/**
 * A theory page saved from the reader («Зберегти» in the reading menu). It lives in the same
 * bookmarks table as questions, under the id «page:<book>:<section>:<page>|<section title>|<point>», so «Збережене»
 * can list and open it without loading the rules text.
 */
data class SavedPage(val book: String, val section: Int, val page: Int, val sectionTitle: String, val title: String) {
    val bookmarkId: String get() = "$PREFIX$book:$section:$page|$sectionTitle|$title"

    companion object {
        const val PREFIX = "page:"

        fun fromBookmark(id: String): SavedPage? {
            if (!id.startsWith(PREFIX)) return null
            val parts = id.removePrefix(PREFIX).substringBefore('|').split(':')
            if (parts.size != 3) return null
            val section = parts[1].toIntOrNull() ?: return null
            val page = parts[2].toIntOrNull() ?: return null
            val rest = id.substringAfter('|', "")
            return SavedPage(parts[0], section, page, rest.substringBefore('|'), rest.substringAfter('|', ""))
        }
    }
}
