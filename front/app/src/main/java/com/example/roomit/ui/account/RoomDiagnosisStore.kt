package com.example.roomit.ui.account

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Entity(tableName = "diagnoses")
internal data class Diagnosis(@PrimaryKey val account: String, val tags: String)

@Dao
internal interface DiagnosisDao {
    @Query("SELECT tags FROM diagnoses WHERE account = :account")
    fun read(account: String): String?

    @Upsert
    fun save(result: Diagnosis)

    @Query("DELETE FROM diagnoses WHERE account = :account")
    fun clear(account: String)
}

@Database(entities = [Diagnosis::class], version = 1, exportSchema = false)
internal abstract class DiagnosisDatabase : RoomDatabase() {
    abstract fun diagnoses(): DiagnosisDao
}

internal class RoomDiagnosisStore(context: Context, email: String) {
    private val app = context.applicationContext
    private val account = email.trim().lowercase()

    companion object {
        private val lock = Any()
        private var database: DiagnosisDatabase? = null
    }

    // Serialize migration with edits so a deleted result cannot be imported again.
    private suspend fun <T> access(block: (DiagnosisDao) -> T): T = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val db = database ?: Room.databaseBuilder(app, DiagnosisDatabase::class.java,
                "room_diagnosis.db").build().also { database = it }
            val dao = db.diagnoses()
            val prefs = app.getSharedPreferences("room_diagnosis", Context.MODE_PRIVATE)
            val key = "photo:$account"
            prefs.getString(key, null)?.let { tags ->
                if (dao.read(account) == null) dao.save(Diagnosis(account, tags))
                if (!prefs.edit().remove(key).commit()) throw SQLiteException("Migration incomplete")
            }
            block(dao)
        }
    }

    suspend fun read(): List<String> = access { it.read(account)?.split('|').orEmpty() }

    suspend fun save(tags: List<String>): Boolean = try {
        access { it.save(Diagnosis(account, tags.joinToString("|"))) }
        true
    } catch (e: SQLiteException) {
        false
    }

    suspend fun clear() = access { it.clear(account) }
}
