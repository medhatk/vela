package org.medhatk.vela.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.medhatk.vela.data.db.CategoryDao
import org.medhatk.vela.data.db.CategoryEntity
import org.medhatk.vela.data.db.CategoryMembershipEntity
import org.medhatk.vela.domain.Category
import org.medhatk.vela.domain.CategoryRepository
import java.util.UUID

class RoomCategoryRepository(
    private val dao: CategoryDao,
) : CategoryRepository {

    override val categories: Flow<List<Category>> = dao.observeCategories().map { entities ->
        entities.map { entity ->
            Category(
                id = entity.id,
                name = entity.name,
                backgroundUri = entity.backgroundUri,
                sortOrder = entity.sortOrder,
            )
        }
    }

    override val membershipsByCategory: Flow<Map<String, Set<String>>> = dao.observeMemberships().map { rows ->
        rows.groupBy({ it.categoryId }, { it.itemKey }).mapValues { (_, keys) -> keys.toSet() }
    }

    override suspend fun createCategory(name: String): Category? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val nextOrder = (dao.maxSortOrder() ?: -1) + 1
        val entity = CategoryEntity(
            id = UUID.randomUUID().toString(),
            name = clean,
            sortOrder = nextOrder,
        )
        dao.upsertCategory(entity)
        return Category(id = entity.id, name = entity.name, sortOrder = entity.sortOrder)
    }

    override suspend fun renameCategory(categoryId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            dao.updateName(categoryId, clean)
        }
    }

    override suspend fun deleteCategory(categoryId: String) {
        dao.deleteCategory(categoryId)
    }

    override suspend fun setCategoryBackground(categoryId: String, backgroundUri: String?) {
        dao.updateBackgroundUri(categoryId, backgroundUri)
    }

    override suspend fun toggleMembership(categoryId: String, itemKey: String) {
        if (dao.membershipCount(categoryId, itemKey) > 0) {
            dao.deleteMembership(categoryId, itemKey)
        } else {
            dao.insertMembership(CategoryMembershipEntity(categoryId = categoryId, itemKey = itemKey))
        }
    }
}
