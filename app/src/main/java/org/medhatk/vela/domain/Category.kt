package org.medhatk.vela.domain

import kotlinx.coroutines.flow.Flow

data class Category(
    val id: String,
    val name: String,
    val backgroundUri: String? = null,
    val sortOrder: Int = 0,
)

enum class LibrarySortMode(val rawValue: Int) {
    NAME(0),
    RECENTLY_ADDED(1),
    ;

    fun toggled(): LibrarySortMode = if (this == NAME) RECENTLY_ADDED else NAME

    companion object {
        fun fromRaw(raw: Int): LibrarySortMode = entries.firstOrNull { it.rawValue == raw } ?: NAME
    }
}

interface CategoryRepository {
    val categories: Flow<List<Category>>
    val membershipsByCategory: Flow<Map<String, Set<String>>>

    suspend fun createCategory(name: String): Category?
    suspend fun renameCategory(categoryId: String, newName: String)
    suspend fun deleteCategory(categoryId: String)
    suspend fun setCategoryBackground(categoryId: String, backgroundUri: String?)
    suspend fun toggleMembership(categoryId: String, itemKey: String)
}
