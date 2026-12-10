package mg.tahiry

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

fun answersOf(s: JSONObject): List<JSONObject> =
    s.optJSONArray("answers")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()
fun xpOf(h: List<JSONObject>) = h.sumOf { it.getInt("good") * 10 + 20 }
fun levelName(xp: Int) = listOf("Mpianatra", "Mpikaroka", "Mahay", "Manam-pahaizana", "Raiamandreny")[(xp / 500).coerceAtMost(4)]
@Composable
fun catIcon(id: String) = ImageVector.vectorResource(when (id) {
    "histoire" -> R.drawable.art_histoire
    "geographie" -> R.drawable.art_geographie
    "mozika" -> R.drawable.art_mozika
    "nature" -> R.drawable.art_nature
    "culture" -> R.drawable.art_culture
    "sport" -> R.drawable.art_sport
    "sakafo" -> R.drawable.art_sakafo
    "science" -> R.drawable.art_science
    else -> R.drawable.art_ravinala
})

fun dailyStreak(h: List<JSONObject>, today: Long): Int {
    val days = h.filter { it.getString("mode") == Mode.DAILY.title }.map { it.optLong("day") }.toSet()
    var d = if (today in days) today else today - 1
    var n = 0
    while (d in days) { n++; d-- }
    return n
}

@Composable
fun Bars(title: String, data: List<Pair<String, Int>>, unit: String = "") {
    var sel by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val max = data.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Title(title)
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    Row(Modifier.fillMaxWidth().height(100.dp), Arrangement.spacedBy(2.dp), androidx.compose.ui.Alignment.Bottom) {
        data.forEach { d ->
            val part by animateFloatAsState(if (go) (d.second.toFloat() / max).coerceAtLeast(0.02f) else 0f, tween(700), label = "bar")
            Box(Modifier.weight(1f).fillMaxHeight().clickable { sel = d }, androidx.compose.ui.Alignment.BottomCenter) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(part).background(MaterialTheme.colorScheme.primary))
            }
        }
    }
    Text(sel?.let { "${it.first}: ${it.second}$unit" } ?: "Tsindrio ny tsanganana raha hijery ny antsipiriany")
}

@Composable
fun Review(repo: Repo, answers: List<JSONObject>) = answers.forEach { a ->
    repo.byId(a.getString("id"))?.let { q ->
        val given = a.optString("a").ifEmpty { "tsy voavaly" }
        Text("${q.text}\nValinteninao: $given\nValiny marina: ${q.answer}\n${q.explanation}")
        HorizontalDivider()
    }
}

@Composable
fun Stats(repo: Repo) {
    val h = remember { repo.history() }
    var open by remember { mutableStateOf<JSONObject?>(null) }
    val all = h.flatMap { answersOf(it) }
    Page("Antontan'isa") {
        val good = h.sumOf { it.getInt("good") }
        val total = h.sumOf { it.getInt("total") }
        val expired = all.count { it.getInt("r") == 2 }
        Text("Lalao: ${h.size}\nFanontaniana: $total\nMarina: $good\nDiso: ${total - good - expired}\nLany fotoana: $expired\nTotalin'ny isa: ${h.sumOf { it.getInt("score") }}\nFahombiazana: ${if (total > 0) good * 100 / total else 0}%\nFotoana antonony: ${all.map { it.getLong("ms") }.average().let { if (it.isNaN()) 0 else (it / 1000).toInt() }} s")
        listOf(7, 30).forEach { n ->
            Bars("Isa tao anatin'ny $n andro", (n - 1 downTo 0).map { back ->
                val day = repo.today() - back
                "$back andro lasa" to h.filter { it.optLong("day") == day }.sumOf { it.getInt("score") }
            })
        }
        Bars("Fahombiazana isaky ny sokajy", repo.categories.map { c ->
            val a = all.filter { it.getString("c") == c.id }
            c.title to if (a.isEmpty()) 0 else a.count { it.getInt("r") == 1 } * 100 / a.size
        }, "%")
        Bars("Fizarana ny valiny", listOf("Marina" to good, "Diso" to total - good - expired, "Lany fotoana" to expired))
        Bars("Fotoana antonony (lalao 20 farany)", h.take(20).reversed().mapIndexed { i, s ->
            "Lalao ${i + 1}" to answersOf(s).map { it.getLong("ms") }.average().let { if (it.isNaN()) 0 else (it / 1000).toInt() }
        }, " s")
        Title("Tantaran'ny lalao")
        h.take(50).forEach { s ->
            val t = s.getInt("total").coerceAtLeast(1)
            Card(onClick = { open = if (open == s) null else s }, modifier = Modifier.fillMaxWidth()) {
                Text("${DateFormat.getDateTimeInstance(3, 3).format(Date(s.getLong("date")))}  |  ${s.getString("mode")}\nIsa ${s.getInt("score")}  |  Marina ${s.getInt("good")}  |  ${s.getInt("good") * 100 / t}%  |  ${s.optLong("seconds")} s", Modifier.padding(12.dp))
            }
            if (open == s) Review(repo, answersOf(s))
        }
    }
}

@Composable
fun Profile(repo: Repo) = Page("Mombamomba ahy") {
    val h = remember { repo.history() }
    var name by remember { mutableStateOf(repo.name) }
    OutlinedTextField(name, { name = it.take(20); repo.name = name }, label = { Text("Anarana") })
    val xp = xpOf(h)
    Text("${levelName(xp)}  |  XP $xp  |  mila ${500 - xp % 500} XP ho an'ny ambaratonga manaraka\nLalao: ${h.size}\nAndiany marina lava indrindra: ${h.maxOfOrNull { it.optInt("streak") } ?: 0}")
    Title("Firaketana")
    h.groupBy { it.getString("mode") }.forEach { (m, l) -> Text("$m: ${l.maxOf { it.getInt("score") }}") }
    Title("Mari-pankasitrahana")
    val days = h.map { it.optLong("day") }.toSet()
    val chrono = h.reversed().map { it.getInt("score") }
    listOf(
        "Lalao voalohany" to h.isNotEmpty(),
        "Valiny marina 10 misesy" to h.any { it.optInt("streak") >= 10 },
        "Valiny marina 100" to (h.sumOf { it.getInt("good") } >= 100),
        "Lalao tsy misy diso" to h.any { it.getInt("total") >= 15 && it.getInt("good") == it.getInt("total") },
        "Firaketana vaovao" to chrono.indices.any { i -> i > 0 && chrono[i] > chrono.take(i).max() },
        "Sokajy rehetra voatsidika" to (h.flatMap { answersOf(it) }.map { it.getString("c") }.toSet().size >= repo.categories.size),
        "Andro 3 misesy" to days.any { it - 1 in days && it - 2 in days }
    ).forEach { (label, won) ->
        ListItem(headlineContent = { Text(label) }, supportingContent = { Text(if (won) "Azo" else "Mbola mihidy") },
            leadingContent = { Icon(if (won) Icons.Filled.WorkspacePremium else Icons.Filled.Lock, null) })
    }
}

@Composable
fun Avatar(label: String, size: Int, ring: Color) = Box(Modifier.size(size.dp).background(Mint, CircleShape).border(3.dp, ring, CircleShape),
    androidx.compose.ui.Alignment.Center) {
    Text(label.take(1).uppercase(), color = Teal, fontSize = (size / 2.4f).sp, fontWeight = FontWeight.Bold)
}

@Composable
fun Board(repo: Repo) {
    val top = remember { repo.history().sortedByDescending { it.getInt("score") }.take(10) }
    fun result(s: JSONObject) = "${s.getInt("score")} isa"
    Page("Laharana", top = {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.SpaceEvenly, androidx.compose.ui.Alignment.Bottom) {
            listOf(1, 0, 2).forEach { k ->
                val s = top.getOrNull(k)
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = if (k == 0) 28.dp else 0.dp)) {
                    if (k == 0) Icon(Icons.Filled.EmojiEvents, null, tint = Gold)
                    Avatar(if (s == null) "-" else repo.name, if (k == 0) 92 else 70, if (k == 0) Gold else Teal)
                    Text("${k + 1}. " + (s?.getString("mode") ?: "-"), color = Color.White, fontSize = 11.sp)
                    Text(s?.let { result(it) } ?: "", color = Color.White, fontSize = 11.sp)
                }
            }
        }
    }) {
        if (top.isEmpty()) Text("Mbola tsy misy lalao vita.")
        top.drop(3).forEachIndexed { n, s ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("${n + 4}", fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                    Avatar(repo.name, 40, Mint)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(repo.name); Text(s.getString("mode"), fontSize = 12.sp) }
                    Text(result(s), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
