package mg.tahiry

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*

@Entity(tableName = "sessions")
data class Session(@PrimaryKey(autoGenerate = true) val id: Long = 0, val date: Long, val mode: String,
    val score: Int, val good: Int, val total: Int, val answers: String, val streak: Int, val seconds: Long, val day: Long)

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY date DESC, id DESC") suspend fun all(): List<Session>
    @Insert suspend fun insert(list: List<Session>)
    @Query("DELETE FROM sessions") suspend fun clear()
}

@Database(entities = [Session::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() { abstract fun sessions(): SessionDao }

val Context.store by preferencesDataStore("settings", produceMigrations = { listOf(SharedPreferencesMigration(it, "tahiry")) })
