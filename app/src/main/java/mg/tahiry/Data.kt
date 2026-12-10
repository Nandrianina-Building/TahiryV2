package mg.tahiry

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

data class Q(val id: String, val cat: String, val text: String, val options: List<String>,
    val answer: String, val explanation: String, val points: Int, val verified: Boolean)
data class Cat(val id: String, val title: String)

class Repo(private val ctx: Context) {
    private fun read(f: String) = JSONArray(ctx.assets.open(f).bufferedReader().use { it.readText() })
    private fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }
    private val raw = read("categories.json").objs()
    val categories = raw.map { Cat(it.getString("category_id"), it.getString("title")) }
    private val all = raw.flatMap { read(it.getString("file")).objs() }.map { o ->
        val a = o.getJSONArray("options")
        Q(o.getString("id"), o.getString("category_id"), o.getString("question"),
            (0 until a.length()).map { a.getString(it) }, o.getString("correct_answer"),
            o.optString("explanation"), o.optInt("points", 10),
            o.optString("verification_status").equals("Verified", true))
    }.filter { it.answer in it.options }.distinctBy { it.id }

    fun byId(id: String) = all.firstOrNull { it.id == id }
    fun pick(cat: String?, unverified: Boolean, seed: Long? = null): List<Q> {
        val r = if (seed == null) kotlin.random.Random.Default else kotlin.random.Random(seed)
        return all.filter { (cat == null || it.cat == cat) && (unverified || it.verified) }
            .shuffled(r).map { it.copy(options = it.options.shuffled(r)) }
    }
    private val dao = Room.databaseBuilder(ctx, Db::class.java, "tahiry.db").build().sessions()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private lateinit var cache: MutablePreferences
    private val sessions = mutableListOf<JSONObject>()

    init {
        runBlocking(Dispatchers.IO) {
            cache = ctx.store.data.first().toMutablePreferences()
            cache[stringPreferencesKey("history")]?.let { old ->
                if (dao.all().isEmpty()) dao.insert(JSONArray(old).objs().map { it.toSession() })
                ctx.store.edit { it.remove(stringPreferencesKey("history")) }
            }
            sessions.addAll(dao.all().map { it.toJson() })
        }
    }

    private fun JSONObject.toSession() = Session(date = getLong("date"), mode = getString("mode"), score = getInt("score"),
        good = getInt("good"), total = getInt("total"), answers = optJSONArray("answers")?.toString() ?: "[]",
        streak = optInt("streak"), seconds = optLong("seconds"), day = optLong("day"))
    private fun Session.toJson() = JSONObject().put("date", date).put("mode", mode).put("score", score).put("good", good)
        .put("total", total).put("answers", JSONArray(answers)).put("streak", streak).put("seconds", seconds).put("day", day)

    private fun write(block: suspend () -> Unit) { scope.launch { lock.withLock { block() } } }
    private fun <T> put(key: Preferences.Key<T>, v: T) { cache[key] = v; write { ctx.store.edit { it[key] = v } } }

    fun flag(k: String, d: Boolean = true) = cache[booleanPreferencesKey(k)] ?: d
    fun setFlag(k: String, v: Boolean) = put(booleanPreferencesKey(k), v)
    var unverified: Boolean
        get() = flag("unverified", false)
        set(v) = setFlag("unverified", v)
    var name: String
        get() = cache[stringPreferencesKey("name")] ?: "Mpilalao"
        set(v) = put(stringPreferencesKey("name"), v)
    fun today(): Long { val now = System.currentTimeMillis(); return (now + java.util.TimeZone.getDefault().getOffset(now)) / 86400000L }
    fun dailyOpen() = today() > (cache[longPreferencesKey("daily")] ?: 0L)
    fun markDaily() = put(longPreferencesKey("daily"), today())

    fun history(): List<JSONObject> = sessions.toList()
    fun save(mode: String, score: Int, good: Int, total: Int, answers: JSONArray, streak: Int, seconds: Long) {
        val s = Session(date = System.currentTimeMillis(), mode = mode, score = score, good = good, total = total,
            answers = answers.toString(), streak = streak, seconds = seconds, day = today())
        sessions.add(0, s.toJson())
        write { dao.insert(listOf(s)) }
    }
    fun pending() = cache[stringPreferencesKey("pending")]?.let { JSONObject(it) }
    fun setPending(p: JSONObject?) {
        if (p != null) put(stringPreferencesKey("pending"), p.toString())
        else {
            cache.remove(stringPreferencesKey("pending"))
            write { ctx.store.edit { it.remove(stringPreferencesKey("pending")) } }
        }
    }
    fun reset() {
        sessions.clear()
        write { dao.clear() }
        setPending(null)
    }

    companion object {
        private var instance: Repo? = null
        fun get(ctx: Context) = instance ?: Repo(ctx.applicationContext).also { instance = it }
    }
}
