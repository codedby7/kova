package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "quick_notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM quick_notes ORDER BY isDone ASC, createdAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("SELECT COUNT(*) FROM quick_notes")
    suspend fun count(): Int
}

@Database(
    entities = [NoteEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class KovaDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var instance: KovaDatabase? = null

        fun getInstance(context: Context): KovaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KovaDatabase::class.java,
                    "kova_launcher.db",
                ).build().also { instance = it }
            }
    }
}

class NotesRepository(private val dao: NoteDao) {
    val notes: Flow<List<NoteItem>> = dao.observeAll().map { entities ->
        entities.map { NoteItem(it.id, it.text, it.isDone, it.createdAt) }
    }

    suspend fun seedIfEmpty() {
        if (dao.count() == 0) {
            val now = System.currentTimeMillis()
            dao.insert(NoteEntity(text = "Draft Kova gesture rules", isDone = false, createdAt = now))
            dao.insert(NoteEntity(text = "Finalize zero-disturbance", isDone = false, createdAt = now - 1000L))
        }
    }

    suspend fun addNote(text: String) {
        val cleaned = text.trim()
        if (cleaned.isNotEmpty()) {
            dao.insert(NoteEntity(text = cleaned))
        }
    }

    suspend fun toggleDone(note: NoteItem) {
        dao.update(
            NoteEntity(
                id = note.id,
                text = note.text,
                isDone = !note.isDone,
                createdAt = note.createdAt,
            )
        )
    }

    suspend fun delete(note: NoteItem) {
        dao.delete(
            NoteEntity(
                id = note.id,
                text = note.text,
                isDone = note.isDone,
                createdAt = note.createdAt,
            )
        )
    }
}
