package com.cruchigramma.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "puzzles")
data class PuzzleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val author: String,
    val difficulty: String,
    val width: Int,
    val height: Int,
    val gridJson: String,
    val cluesJson: String,
    val source: String,
    val dayIndex: Int?,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "puzzle_progress",
    foreignKeys = [
        ForeignKey(
            entity = PuzzleEntity::class,
            parentColumns = ["id"],
            childColumns = ["puzzleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["puzzleId"], unique = true)]
)
data class PuzzleProgressEntity(
    @PrimaryKey val puzzleId: String,
    val cellsJson: String,
    val elapsedSeconds: Long,
    val isCompleted: Boolean,
    val usedReveal: Boolean,
    val usedAutoCheck: Boolean,
    val usedCheckCount: Int,
    val completedAtEpochMs: Long?,
    val lastPlayedAtEpochMs: Long,
    val dailyDateIso: String?
)

data class PuzzleWithProgressTuple(
    @Embedded val puzzle: PuzzleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "puzzleId"
    )
    val progress: PuzzleProgressEntity?
)

@Dao
interface PuzzleDao {
    @Transaction
    @Query("SELECT * FROM puzzles ORDER BY createdAtEpochMs DESC, dayIndex ASC")
    fun observeAllWithProgress(): Flow<List<PuzzleWithProgressTuple>>

    @Transaction
    @Query("SELECT * FROM puzzles WHERE id = :puzzleId LIMIT 1")
    fun observeByIdWithProgress(puzzleId: String): Flow<PuzzleWithProgressTuple?>

    @Transaction
    @Query("SELECT * FROM puzzles WHERE id = :puzzleId LIMIT 1")
    suspend fun getByIdWithProgress(puzzleId: String): PuzzleWithProgressTuple?

    @Query("SELECT * FROM puzzles WHERE source = 'CURATED' ORDER BY difficulty, dayIndex ASC")
    suspend fun getCuratedPuzzles(): List<PuzzleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(puzzles: List<PuzzleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(puzzle: PuzzleEntity)

    @Query("UPDATE puzzles SET title = :title, subtitle = :subtitle, author = :author WHERE id = :id")
    suspend fun updateMetadata(id: String, title: String, subtitle: String, author: String)

    @Query("SELECT COUNT(*) FROM puzzles WHERE source = 'CURATED'")
    suspend fun countCurated(): Int

    @Query("SELECT COUNT(*) FROM puzzles WHERE source = 'GENERATED'")
    suspend fun countGenerated(): Int
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM puzzle_progress")
    fun observeAll(): Flow<List<PuzzleProgressEntity>>

    @Query("SELECT * FROM puzzle_progress WHERE puzzleId = :puzzleId LIMIT 1")
    suspend fun getByPuzzleId(puzzleId: String): PuzzleProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: PuzzleProgressEntity)

    @Query("DELETE FROM puzzle_progress WHERE puzzleId = :puzzleId")
    suspend fun deleteForPuzzle(puzzleId: String)

    @Query("DELETE FROM puzzle_progress")
    suspend fun deleteAll()
}

@Database(
    entities = [PuzzleEntity::class, PuzzleProgressEntity::class],
    version = 1,
    exportSchema = true
)
abstract class CruchigrammaDatabase : RoomDatabase() {
    abstract fun puzzleDao(): PuzzleDao
    abstract fun progressDao(): ProgressDao
}
