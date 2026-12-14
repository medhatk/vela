package org.medhatk.vela.ui.library

import org.medhatk.vela.domain.Category
import org.medhatk.vela.domain.LaunchItem
import org.medhatk.vela.domain.LibrarySortMode

data class LibraryHeaderState(
    val categoryName: String?,
    val itemCount: Int,
    val sortMode: LibrarySortMode,
)

data class CategoryPickerState(
    val categories: List<Category>,
    val countsByCategoryId: Map<String, Int>,
    val totalCount: Int,
    val activeCategoryId: String?,
)

data class CategoryPickerCallbacks(
    val onSelectCategory: (String?) -> Unit,
    val onCreateCategory: (String) -> Unit,
    val onRenameCategory: (String, String) -> Unit,
    val onDeleteCategory: (String) -> Unit,
    val onPickBackground: (String) -> Unit,
    val onDismiss: () -> Unit,
)

data class CategoryAssignState(
    val targetApp: LaunchItem,
    val categories: List<Category>,
    val assignedCategoryIds: Set<String>,
)
