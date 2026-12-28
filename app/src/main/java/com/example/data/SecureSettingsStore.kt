package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.legacySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SecureSettingsStore.LEGACY_NAME,
)

/**
 * Settings storage backed by the SQLCipher-encrypted [KovaDatabase].
 *
 * The whole preferences map is serialized (with per-value type tags) into a
 * single row, so existing repository code that works with
 * [Preferences] / [MutablePreferences] keeps compiling and behaving the
 * same. On first use, legacy plaintext DataStore + notes DB contents are
 * migrated into the encrypted store and the plaintext files are deleted.
 */
class SecureSettingsStore(context: Context) {
    private val appContext: Context = context.applicationContext
    private val mutex = Mutex()

    @Volatile
    private var migrated = false

    private fun database(): KovaDatabase = KovaDatabase.getInstance(appContext)
    private fun settingsDao(): SettingsDao = database().settingsDao()

    val data: Flow<Preferences> = flow {
        ensureMigrated()
        emitAll(settingsDao().observeSettings().map { decodePayload(it?.payloadJson) })
    }

    suspend fun edit(transform: suspend (MutablePreferences) -> Unit) {
        mutex.withLock {
            ensureMigratedLocked()
            val mutable = decodePayload(settingsDao().getSettingsOnce()?.payloadJson)
                .toMutablePreferences()
            transform(mutable)
            settingsDao().upsert(SettingsEntity(SETTINGS_ROW_ID, encodePayload(mutable.asMap())))
        }
    }

    suspend fun ensureMigrated() {
        if (migrated) return
        mutex.withLock { ensureMigratedLocked() }
    }

    suspend fun exportSettingsPayload(): String {
        ensureMigrated()
        return mutex.withLock {
            settingsDao().getSettingsOnce()?.payloadJson ?: encodePayload(emptyMap())
        }
    }

    suspend fun importSettingsPayload(payloadJson: String) {
        // Validate by decoding before committing anything.
        decodePayload(payloadJson)
        mutex.withLock {
            ensureMigratedLocked()
            settingsDao().upsert(SettingsEntity(SETTINGS_ROW_ID, payloadJson))
        }
    }

    private suspend fun ensureMigratedLocked() {
        if (migrated) return
        val settingsOk = runCatching { migrateSettingsIfNeeded() }
            .onFailure { Log.w(TAG, "Legacy settings migration failed; will retry next launch", it) }
            .getOrDefault(false)
        val notesOk = runCatching { migrateNotesIfNeeded() }
            .onFailure { Log.w(TAG, "Legacy notes migration failed; will retry next launch", it) }
            .getOrDefault(false)
        if (settingsOk && notesOk) {
            migrated = true
        }
    }

    private suspend fun migrateSettingsIfNeeded(): Boolean {
        if (settingsDao().getSettingsOnce() != null) {
            deleteLegacyDataStoreFiles()
            return true
        }
        val legacyFile = legacyDataStoreFile()
        if (!legacyFile.isFile) return true
        val legacyPrefs = appContext.legacySettingsDataStore.data.first()
        if (legacyPrefs.asMap().isEmpty()) {
            deleteLegacyDataStoreFiles()
            return true
        }
        settingsDao().upsert(SettingsEntity(SETTINGS_ROW_ID, encodePayload(legacyPrefs.asMap())))
        if (settingsDao().getSettingsOnce() == null) return false
        deleteLegacyDataStoreFiles()
        return true
    }

    private suspend fun migrateNotesIfNeeded(): Boolean {
        val legacyDb = appContext.getDatabasePath(LEGACY_NOTES_DB)
        if (!legacyDb.isFile) return true
        val notes = readLegacyNotes(legacyDb)
        val dao = database().noteDao()
        notes.forEach { dao.insert(it) }
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            File(legacyDb.path + suffix).delete()
        }
        return true
    }

    private fun readLegacyNotes(dbFile: File): List<NoteEntity> {
        val out = mutableListOf<NoteEntity>()
        SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT id, text, isDone, createdAt FROM quick_notes", null).use { cursor ->
                while (cursor.moveToNext()) {
                    out += NoteEntity(
                        id = cursor.getLong(0),
                        text = cursor.getString(1).orEmpty(),
                        isDone = cursor.getInt(2) != 0,
                        createdAt = cursor.getLong(3),
                    )
                }
            }
        }
        return out
    }

    private fun legacyDataStoreFile(): File =
        File(appContext.filesDir, "datastore/$LEGACY_NAME.preferences_pb")

    private fun deleteLegacyDataStoreFiles() {
        val base = legacyDataStoreFile()
        listOf("", ".lock", ".tmp").forEach { File(base.path + it).delete() }
    }

    private fun encodePayload(values: Map<Preferences.Key<*>, Any?>): String {
        val obj = JSONObject()
        values.forEach { (key, value) ->
            val entry = JSONObject()
            when (value) {
                is String -> entry.put("t", "s").put("v", value)
                is Boolean -> entry.put("t", "b").put("v", value)
                is Int -> entry.put("t", "i").put("v", value)
                is Long -> entry.put("t", "l").put("v", value)
                is Double -> entry.put("t", "d").put("v", value)
                is Float -> entry.put("t", "f").put("v", value.toDouble())
                is Set<*> -> {
                    val arr = JSONArray()
                    value.forEach { arr.put(it.toString()) }
                    entry.put("t", "S").put("v", arr)
                }
                else -> return@forEach
            }
            obj.put(key.name, entry)
        }
        return obj.toString()
    }

    private fun decodePayload(raw: String?): Preferences {
        if (raw.isNullOrBlank()) return mutablePreferencesOf()
        return runCatching {
            val obj = JSONObject(raw)
            val mutable = mutablePreferencesOf()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                val entry = obj.optJSONObject(name) ?: continue
                when (entry.optString("t")) {
                    "s" -> mutable[stringPreferencesKey(name)] = entry.optString("v")
                    "b" -> mutable[booleanPreferencesKey(name)] = entry.optBoolean("v")
                    "i" -> mutable[intPreferencesKey(name)] = entry.optInt("v")
                    "l" -> mutable[longPreferencesKey(name)] = entry.optLong("v")
                    "d" -> mutable[doublePreferencesKey(name)] = entry.optDouble("v")
                    "f" -> mutable[floatPreferencesKey(name)] = entry.optDouble("v").toFloat()
                    "S" -> {
                        val arr = entry.optJSONArray("v") ?: JSONArray()
                        mutable[stringSetPreferencesKey(name)] = buildSet {
                            for (i in 0 until arr.length()) add(arr.optString(i))
                        }
                    }
                }
            }
            mutable.toPreferences()
        }.getOrDefault(mutablePreferencesOf())
    }

    companion object {
        const val LEGACY_NAME = "kova_prefs"
        private const val LEGACY_NOTES_DB = "kova_launcher.db"
        private const val SETTINGS_ROW_ID = 1
        private const val TAG = "SecureSettingsStore"
    }
}
