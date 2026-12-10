package mg.tahiry

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

val Gold = Color(0xFFE8C170)
val Teal = Color(0xFF00473F)
val Mint = Color(0xFF9ED2C6)
private fun light() = lightColorScheme(primary = Teal, onPrimary = Color.White, secondary = Teal, primaryContainer = Mint,
    background = Color(0xFFEFF0F4), surface = Color.White, onSurface = Color(0xFF17202A), onBackground = Color(0xFF17202A),
    surfaceVariant = Color.White, surfaceContainerHighest = Color.White, secondaryContainer = Mint)
private val Light = light()
private val Theme = darkColorScheme(primary = Color(0xFF5FB8A6), secondary = Mint, primaryContainer = Color(0xFF1F5C52),
    background = Color(0xFF0E1A19), surface = Color(0xFF172624), surfaceVariant = Color(0xFF172624), surfaceContainerHighest = Color(0xFF172624))

enum class Mode(val title: String, val rule: String, val icon: ImageVector) {
    CLASSIC("Lalao tsotra", "Fanontaniana 15, segondra 20 isaky ny iray", Icons.Filled.Quiz),
    SURVIVAL("Lalao fiaretana", "Aina 3 no anananao", Icons.Filled.Favorite),
    SPRINT("Lalao haingana", "Segondra 60 ho an'ny lalao iray", Icons.Filled.Bolt),
    TRAINING("Fanazarana", "Tsy misy fetran'ny fotoana", Icons.Filled.School),
    DAILY("Fanamby isan'andro", "Andiany iray isan'andro", Icons.Filled.Today),
    DUEL("Fifaninanana roa", "Mpilalao roa, finday iray", Icons.Filled.People)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val repo = Repo.get(applicationContext)
        setContent {
            var dark by remember { mutableStateOf(repo.flag("dark", false)) }
            var splash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(1500); splash = false }
            MaterialTheme(colorScheme = if (dark) Theme else Light, typography = AppType) {
                Surface(Modifier.fillMaxSize()) {
                    androidx.compose.animation.Crossfade(splash, label = "splash") { s ->
                        if (s) Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                            Image(painterResource(R.drawable.logo), null, Modifier.size(180.dp))
                            Title("Tahiry")
                            Text("Haren'ny kolontsaina malagasy")
                        } else App(repo) { dark = it }
                    }
                }
            }
        }
    }
}

private val Dome = GenericShape { size, _ ->
    lineTo(size.width, 0f); lineTo(size.width, size.height)
    quadraticBezierTo(size.width / 2, size.height * 0.5f, 0f, size.height); close()
}

@Composable
fun Header(title: String, back: Boolean, height: Int = 112, extra: @Composable () -> Unit = {}) {
    val owner = LocalOnBackPressedDispatcherOwner.current
    Column(Modifier.fillMaxWidth().heightIn(min = height.dp).background(Color(0xFF4E8C87), Dome).statusBarsPadding().padding(bottom = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(56.dp), Alignment.Center) {
            if (back) IconButton({ owner?.onBackPressedDispatcher?.onBackPressed() }, Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.Filled.ArrowBackIosNew, "Hiverina", tint = Color.White)
            }
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        extra()
    }
}

@Composable
fun Page(header: String? = null, back: Boolean = true, top: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (header != null) Header(header, back, extra = top)
        Column(Modifier.fillMaxWidth().navigationBarsPadding().then(if (header == null) Modifier.statusBarsPadding() else Modifier).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }

@Composable
fun Title(t: String) = Text(t, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)

@Composable
fun Tile(title: String, sub: String, icon: ImageVector, onClick: () -> Unit) =
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(16.dp))
            Column { Text(title, fontWeight = FontWeight.Bold); Text(sub, fontSize = 13.sp) }
        }
    }

@Composable
fun App(repo: Repo, setDark: (Boolean) -> Unit) {
    var screen by remember { mutableStateOf("home") }
    var game by remember { mutableStateOf<Pair<Mode, String?>?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf<Int?>(null) }
    var seed by remember { mutableLongStateOf(0L) }
    fun start(m: Mode, c: String? = null) {
        if (m == Mode.DAILY && !repo.dailyOpen()) return
        first = null
        seed = if (m == Mode.DAILY) repo.today() else System.nanoTime()
        if (m == Mode.DAILY) repo.markDaily()
        game = m to c
    }
    BackHandler(screen != "home" || game != null) { if (game != null) game = null else screen = "home" }
    val g = game
    if (g != null) {
        key(round) {
            Game(repo, g.first, g.second, seed, first,
                { score -> if (g.first == Mode.DUEL && first == null) first = score else start(g.first, g.second); round++ },
                { game = null })
        }
        return
    }
    when (screen) {
        "home" -> Page("Tahiry", back = false) {
            Tile("Laharana", "Ny isa ambony indrindra", Icons.Filled.Leaderboard) { screen = "board" }
            val h = repo.history()
            val xp = xpOf(h)
            Text("${repo.name}  |  ${levelName(xp)} (ambaratonga ${xp / 500 + 1})  |  XP $xp")
            LinearProgressIndicator(progress = { (xp % 500) / 500f }, modifier = Modifier.fillMaxWidth())
            Text("Isa ambony indrindra: ${h.maxOfOrNull { it.getInt("score") } ?: 0}")
            repo.pending()?.let { p ->
                val m = Mode.valueOf(p.getString("mode"))
                Tile("Tohizo ny lalao", m.title, Icons.Filled.PlayArrow) {
                    first = null
                    seed = p.getLong("seed")
                    game = m to p.optString("cat").ifEmpty { null }
                }
            }
            Text("Fanamby nifanesy: andro ${dailyStreak(h, repo.today())}")
            Mode.entries.forEach { m -> Tile(m.title, if (m == Mode.DAILY && !repo.dailyOpen()) "Efa vita androany" else m.rule, m.icon) { start(m) } }
            Tile("Sokajy", "Misafidiana lohahevitra", Icons.Filled.Category) { screen = "cats" }
            Tile("Mombamomba ahy", "Mari-pankasitrahana sy firaketana", Icons.Filled.EmojiEvents) { screen = "profile" }
            Tile("Antontan'isa", "Ny vokatrao sy ny tantaran'ny lalao", Icons.Filled.BarChart) { screen = "stats" }
            Tile("Fikirana", "Safidy ao amin'ny lalao", Icons.Filled.Settings) { screen = "settings" }
        }
        "cats" -> Page("Sokajy") {
            val h = repo.history()
            repo.categories.forEach { c ->
                val qs = repo.pick(c.id, repo.unverified)
                val seen = h.flatMap { answersOf(it) }.filter { it.getString("c") == c.id && it.getInt("r") == 1 }.map { it.getString("id") }.toSet()
                val best = h.filter { s -> answersOf(s).let { a -> a.isNotEmpty() && a.all { it.getString("c") == c.id } } }.maxOfOrNull { it.getInt("score") } ?: 0
                Tile(c.title, "Fanontaniana ${qs.size}  |  Hainao ${seen.size}  |  Tsara indrindra $best", catIcon(c.id)) { if (qs.isNotEmpty()) start(Mode.CLASSIC, c.id) }
            }
        }
        "stats" -> Stats(repo)
        "profile" -> Profile(repo)
        "board" -> Board(repo)
        else -> Page("Fikirana") {
            var u by remember { mutableStateOf(repo.unverified) }
            var confirm by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ampidiro ny fanontaniana mbola tsy voamarina", Modifier.weight(1f))
                Switch(u, { u = it; repo.unverified = it })
            }
            listOf("sound" to "Feo", "vibrate" to "Hovitrovitra", "effects" to "Hetsika an-tsary", "dark" to "Endrika maizina").forEach { (k, label) ->
                var on by remember { mutableStateOf(repo.flag(k, k != "dark")) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f))
                    Switch(on, { on = it; repo.setFlag(k, it); if (k == "dark") setDark(it) })
                }
            }
            Title("Mombamomba ny rindranasa")
            Text("Tahiry 1.1: lalao fanontaniana momba an'i Madagasikara, tsy mila aterineto.")
            Title("Tsiambaratelo")
            Text("Tsy manangona na mandefa angona ny rindranasa. Ao amin'ny findainao ihany no voatahiry ny vokatra.")
            OutlinedButton({ if (confirm) repo.reset(); confirm = !confirm }) {
                Text(if (confirm) "Tsindrio indray raha hamafa" else "Fafao ny antontan'isa")
            }
        }
    }
}
