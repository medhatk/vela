package org.medhatk.vela.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val itemKey: String,
    val isPinned: Boolean = false,
    val pinOrder: Int = Int.MAX_VALUE,
    val tabOverride: Int = 0,
    val lastLaunchedAtMillis: Long = 0L,
    val isHidden: Boolean = false,
    val customArtworkUri: String? = null,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val backgroundUri: String? = null,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "category_memberships",
    primaryKeys = ["categoryId", "itemKey"],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("itemKey")],
)
data class CategoryMembershipEntity(
    val categoryId: String,
    val itemKey: String,
)

@Dao
interface AppMetadataDao {
    @Query("SELECT * FROM app_metadata")
    fun observeAll(): Flow<List<AppMetadataEntity>>

    @Query("SELECT * FROM app_metadata WHERE itemKey = :itemKey LIMIT 1")
    suspend fun findByKey(itemKey: String): AppMetadataEntity?

    @Query("SELECT MIN(pinOrder) FROM app_metadata WHERE isPinned = 1")
    suspend fun minPinOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AppMetadataEntity>)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM category_memberships")
    fun observeMemberships(): Flow<List<CategoryMembershipEntity>>

    @Query("SELECT MAX(sortOrder) FROM categories")
    suspend fun maxSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(entity: CategoryEntity)

    @Query("UPDATE categories SET name = :name WHERE id = :categoryId")
    suspend fun updateName(categoryId: String, name: String)

    @Query("UPDATE categories SET backgroundUri = :backgroundUri WHERE id = :categoryId")
    suspend fun updateBackgroundUri(categoryId: String, backgroundUri: String?)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: String)

    @Query("SELECT COUNT(*) FROM category_memberships WHERE categoryId = :categoryId AND itemKey = :itemKey")
    suspend fun membershipCount(categoryId: String, itemKey: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMembership(entity: CategoryMembershipEntity)

    @Query("DELETE FROM category_memberships WHERE categoryId = :categoryId AND itemKey = :itemKey")
    suspend fun deleteMembership(categoryId: String, itemKey: String)
}

@Entity(tableName = "video_progress")
data class VideoProgressEntity(
    @PrimaryKey val videoUri: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtMillis: Long,
)

@Dao
interface VideoProgressDao {
    @Query("SELECT * FROM video_progress")
    fun observeAll(): Flow<List<VideoProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VideoProgressEntity)

    @Query("DELETE FROM video_progress WHERE videoUri = :videoUri")
    suspend fun deleteByUri(videoUri: String)
}

@Database(
    entities = [
        AppMetadataEntity::class,
        CategoryEntity::class,
        CategoryMembershipEntity::class,
        VideoProgressEntity::class,
        EmulatedGameEntity::class,
        EmulatorFolderEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class VelaDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
    abstract fun categoryDao(): CategoryDao
    abstract fun videoProgressDao(): VideoProgressDao
    abstract fun emulatedGameDao(): EmulatedGameDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `categories` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `backgroundUri` TEXT,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category_memberships` (
                        `categoryId` TEXT NOT NULL,
                        `itemKey` TEXT NOT NULL,
                        PRIMARY KEY(`categoryId`, `itemKey`),
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_category_memberships_itemKey` " +
                        "ON `category_memberships` (`itemKey`)",
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `video_progress` (
                        `videoUri` TEXT NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`videoUri`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `app_metadata` ADD COLUMN `customArtworkUri` TEXT")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `emulated_games` (
                        `id` TEXT NOT NULL,
                        `systemCode` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `contentUri` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `folderUri` TEXT,
                        `addedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `emulator_folders` (
                        `systemCode` TEXT NOT NULL,
                        `folderUri` TEXT NOT NULL,
                        PRIMARY KEY(`systemCode`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `emulated_games` ADD COLUMN `coverArtworkUri` TEXT")
            }
        }
    }
}
