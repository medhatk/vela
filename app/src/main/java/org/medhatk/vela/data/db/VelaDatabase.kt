package org.medhatk.vela.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val itemKey: String,
    val isPinned: Boolean = false,
    val pinOrder: Int = Int.MAX_VALUE,
    val tabOverride: Int = 0,
    val lastLaunchedAtMillis: Long = 0L,
    val isHidden: Boolean = false,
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

@Database(
    entities = [AppMetadataEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class VelaDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
}
