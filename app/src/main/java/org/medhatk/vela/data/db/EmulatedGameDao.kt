package org.medhatk.vela.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "emulated_games")
data class EmulatedGameEntity(
    @PrimaryKey val id: String,
    val systemCode: String,
    val title: String,
    val contentUri: String,
    val fileName: String,
    val folderUri: String?,
    val addedAtMillis: Long,
    val coverArtworkUri: String? = null,
)

@Entity(tableName = "emulator_folders")
data class EmulatorFolderEntity(
    @PrimaryKey val systemCode: String,
    val folderUri: String,
)

@Dao
interface EmulatedGameDao {
    @Query("SELECT * FROM emulated_games ORDER BY title COLLATE NOCASE ASC")
    fun observeGames(): Flow<List<EmulatedGameEntity>>

    @Query("SELECT * FROM emulator_folders")
    fun observeFolders(): Flow<List<EmulatorFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(entity: EmulatedGameEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGames(entities: List<EmulatedGameEntity>)

    @Query("DELETE FROM emulated_games WHERE systemCode = :systemCode AND folderUri = :folderUri")
    suspend fun deleteByFolder(systemCode: String, folderUri: String)

    @Query("DELETE FROM emulated_games WHERE id = :gameId")
    suspend fun deleteById(gameId: String)

    @Query("UPDATE emulated_games SET coverArtworkUri = :coverArtworkUri WHERE id = :gameId")
    suspend fun updateCoverArtwork(gameId: String, coverArtworkUri: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(entity: EmulatorFolderEntity)

    @Query("DELETE FROM emulator_folders WHERE systemCode = :systemCode")
    suspend fun deleteFolder(systemCode: String)
}
