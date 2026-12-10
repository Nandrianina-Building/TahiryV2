package mg.tahiry

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun Game(repo: Repo, mode: Mode, cat: String?, seed: Long, first: Int?, replay: (Int) -> Unit, quit: () -> Unit) {
    val questions = remember {
        val l = repo.pick(cat, repo.unverified, seed)
        if (mode == Mode.SURVIVAL || mode == Mode.SPRINT) l else l.take(15)
    }
    var i by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var good by remember { mutableIntStateOf(0) }
    var done by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var chosen by remember { mutableStateOf<String?>(null) }
    var over by remember { mutableStateOf(questions.isEmpty()) }
    var left by remember { mutableLongStateOf(if (mode == Mode.SPRINT) 60000L else 20000L) }
    val sprintEnd = remember { SystemClock.elapsedRealtime() + 60000L }

    val answers = remember { org.json.JSONArray() }
    var streak by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(0) }
    var shown by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val started = remember { SystemClock.elapsedRealtime() }
    var seconds by remember { mutableLongStateOf(0L) }
    var review by remember { mutableStateOf(false) }
    val record = remember { repo.history().filter { it.getString("mode") == mode.title }.maxOfOrNull { it.getInt("score") } ?: 0 }
    val view = androidx.compose.ui.platform.LocalView.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val tone = remember { android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 60) }
    DisposableEffect(Unit) { onDispose { tone.release() } }

    val resumable = mode != Mode.SPRINT && mode != Mode.DUEL
    remember {
        val p = repo.pending()
        if (resumable && p != null && p.getLong("seed") == seed && p.getString("mode") == mode.name) {
            val a = p.getJSONArray("answers")
            for (k in 0 until a.length()) {
                val o = a.getJSONObject(k)
                answers.put(o)
                done++
                if (o.getInt("r") == 1) { good++; streak++; score += repo.byId(o.getString("id"))?.points ?: 0 }
                else { streak = 0; if (mode == Mode.SURVIVAL) lives-- }
                best = maxOf(best, streak)
            }
            i = done.coerceAtMost((questions.size - 1).coerceAtLeast(0))
        }
        true
    }

    fun finish() {
        if (over) return
        over = true
        if (resumable) repo.setPending(null)
        seconds = (SystemClock.elapsedRealtime() - started) / 1000
        if (mode != Mode.TRAINING && done > 0) repo.save(mode.title, score, good, done, answers, best, seconds)
    }
    fun answer(a: String) {
        if (chosen != null || over) return
        chosen = a
        done++
        val ok = a == questions[i].answer
        answers.put(org.json.JSONObject().put("id", questions[i].id).put("c", questions[i].cat).put("a", a)
            .put("r", if (ok) 1 else if (a == "") 2 else 0).put("ms", SystemClock.elapsedRealtime() - shown))
        if (resumable) repo.setPending(org.json.JSONObject().put("seed", seed).put("mode", mode.name).put("cat", cat ?: "").put("answers", answers))
        streak = if (ok) streak + 1 else 0
        best = maxOf(best, streak)
        if (repo.flag("sound")) tone.startTone(if (ok) android.media.ToneGenerator.TONE_PROP_ACK else android.media.ToneGenerator.TONE_PROP_NACK, 150)
        if (repo.flag("vibrate")) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        if (a == questions[i].answer) { good++; score += questions[i].points }
        else if (mode == Mode.SURVIVAL) lives--
    }
    fun next() {
        if (i + 1 >= questions.size || (mode == Mode.SURVIVAL && lives == 0)) finish()
        else { i++; chosen = null; shown = SystemClock.elapsedRealtime() }
    }

    LaunchedEffect(Unit) { if (done > 0 && (done >= questions.size || lives <= 0)) finish() }
    if (mode != Mode.TRAINING) LaunchedEffect(if (mode == Mode.SPRINT) -1 else i) {
        val end = if (mode == Mode.SPRINT) sprintEnd else SystemClock.elapsedRealtime() + 20000L
        while (!over && (mode == Mode.SPRINT || chosen == null)) {
            left = (end - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            if (left == 0L) { if (mode == Mode.SPRINT) finish() else answer(""); break }
            delay(50)
        }
    }
    if (mode == Mode.SPRINT && chosen != null) LaunchedEffect(i) { delay(700); next() }

    if (over) {
        Page("Valin'ny lalao") {
            Text(if (questions.isEmpty()) "Tsy misy fanontaniana azo ampiasaina." else "Isa azo: $score", fontSize = 28.sp)
            val list = (0 until answers.length()).map { answers.getJSONObject(it) }
            val expired = list.count { it.getInt("r") == 2 }
            val avg = if (list.isEmpty()) 0 else list.sumOf { it.getLong("ms") } / list.size / 1000
            Text("Isa azo atao: ${questions.take(done).sumOf { it.points }}\nMarina: $good\nDiso: ${done - good - expired}\nLany fotoana: $expired\nFahombiazana: ${if (done > 0) good * 100 / done else 0}%\nFotoana antonony: $avg s\nFaharetana: $seconds s\nAndiany lava indrindra: $best\nIsa ambony indrindra: ${maxOf(record, score)}")
            if (mode != Mode.TRAINING && done > 0) Text("XP azo: ${good * 10 + 20}")
            if (score > record && record > 0) Text("Mari-pankasitrahana: Firaketana vaovao")
            if (first != null) Text(if (score == first) "Sahala: $first - $score" else "Mpandresy: Mpilalao ${if (first > score) 1 else 2} ($first - $score)", fontSize = 22.sp)
            val duel1 = mode == Mode.DUEL && first == null
            if (mode != Mode.DAILY) Button({ replay(score) }, Modifier.fillMaxWidth()) { Text(if (duel1) "Anjaran'ny mpilalao faharoa" else "Hamerina hilalao") }
            OutlinedButton({ review = !review }, Modifier.fillMaxWidth()) { Text("Hijery ny valiny") }
            OutlinedButton({
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(android.content.Intent.EXTRA_TEXT, "Tahiry, ${mode.title}: isa $score, marina $good/$done")
                context.startActivity(android.content.Intent.createChooser(send, "Zarao"))
            }, Modifier.fillMaxWidth()) { Text("Zarao ny vokatra") }
            OutlinedButton(quit, Modifier.fillMaxWidth()) { Text("Fandraisana") }
            if (review) Review(repo, list)
        }
        return
    }
    var back by remember(i) { mutableStateOf<Int?>(null) }
    val old = back?.let { answers.getJSONObject(it) }
    val q = old?.let { repo.byId(it.getString("id")) } ?: questions[i]
    val picked = old?.getString("a") ?: chosen
    val number = back?.let { it + 1 } ?: (i + 1)
    val fixed = mode == Mode.CLASSIC || mode == Mode.TRAINING || mode == Mode.DAILY || mode == Mode.DUEL
    Page {
        Box(Modifier.fillMaxWidth()) {
            val prev = (back ?: if (chosen != null) done - 1 else done) - 1
            if (prev >= 0 && mode != Mode.SPRINT) TextButton({ back = prev }, Modifier.align(Alignment.CenterStart)) { Text("< Teo aloha") }
            Text(if (fixed) "$number/${questions.size}" else "$number", Modifier.align(Alignment.Center), fontWeight = FontWeight.Bold)
            TextButton({ finish() }, Modifier.align(Alignment.CenterEnd)) { Text("Atsaharo") }
        }
        Text((if (mode == Mode.DUEL) "Mpilalao ${if (first == null) 1 else 2}  |  " else "") + (if (mode == Mode.SURVIVAL) "Aina $lives  |  " else "") + "Isa $score",
            Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 13.sp)
        Box(Modifier.fillMaxWidth(), Alignment.TopCenter) {
            Card(Modifier.fillMaxWidth().padding(top = 40.dp).heightIn(min = 190.dp), shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(8.dp)) {
                Text(q.text, Modifier.padding(start = 22.dp, end = 22.dp, top = 60.dp, bottom = 24.dp), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(Modifier.size(80.dp).background(MaterialTheme.colorScheme.surface, CircleShape), Alignment.Center) {
                CircularProgressIndicator(progress = { if (mode == Mode.TRAINING) 1f else left / if (mode == Mode.SPRINT) 60000f else 20000f },
                    modifier = Modifier.size(70.dp), color = MaterialTheme.colorScheme.primary, trackColor = Mint, strokeWidth = 6.dp)
                Text(if (mode == Mode.TRAINING) "-" else "${(left + 999) / 1000}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        q.options.forEach { o ->
            val right = picked != null && o == q.answer
            val wrong = picked == o && o != q.answer
            val fill = if (right) MaterialTheme.colorScheme.primaryContainer else if (wrong) Color(0xFFF2B8B5) else MaterialTheme.colorScheme.surface
            Surface({ answer(o) }, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = picked == null, shape = RoundedCornerShape(16.dp), color = fill) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(o, Modifier.weight(1f), color = if (right || wrong) MaterialTheme.colorScheme.onSurface else Color.Unspecified, fontWeight = FontWeight.SemiBold)
                    Icon(if (right) Icons.Filled.CheckCircle else if (wrong) Icons.Filled.Cancel else Icons.Filled.RadioButtonUnchecked,
                        if (right) "marina" else if (wrong) "diso" else null)
                }
            }
        }
        if (picked != null && mode != Mode.SPRINT) {
            Text(if (picked == q.answer) "Valiny marina" else if (picked == "") "Tapitra ny fotoana" else "Valiny diso", fontWeight = FontWeight.Bold)
            Text(q.explanation)
        }
        Button({ if (back != null) back = null else next() }, Modifier.fillMaxWidth().height(56.dp), enabled = back != null || chosen != null,
            shape = RoundedCornerShape(16.dp)) { Text("Manaraka") }
    }
}
