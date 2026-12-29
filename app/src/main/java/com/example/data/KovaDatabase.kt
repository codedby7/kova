package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "settings_store")
data class SettingsEntity(
    @PrimaryKey val id: Int,
    val payloadJson: String,
)

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings_store WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings_store WHERE id = 1")
    suspend fun getSettingsOnce(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SettingsEntity)
}

@Database(
    entities = [SettingsEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class KovaDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var instance: KovaDatabase? = null

        /** v1 -> v2: Quick Notes feature removed; drop its table. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS quick_notes")
            }
        }

        fun getInstance(context: Context): KovaDatabase =
            instance ?: synchronized(this) {
                instance ?: run {
                    val appContext = context.applicationContext
                    System.loadLibrary("sqlcipher")
                    val passphrase = SecureKeyManager.getOrCreatePassphrase(appContext)
                    Room.databaseBuilder(
                        appContext,
                        KovaDatabase::class.java,
                        "kova_secure.db",
                    )
                        .openHelperFactory(
                            net.zetetic.database.sqlcipher.SupportOpenHelperFactory(passphrase),
                        )
                        .addMigrations(MIGRATION_1_2)
                        .build()
                }.also { instance = it }
            }
    }
}
