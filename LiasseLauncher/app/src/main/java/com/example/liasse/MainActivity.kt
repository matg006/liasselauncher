package com.example.liasse

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val GOALS = intArrayOf(5000, 100000, 500000)
val INK = Color(0xFF241A3D)
val PUR = Color(0xFF6D3FE0)
val BG = Color(0xFFF4F0FB)

fun fmt(n: Int) = NumberFormat.getIntegerInstance(Locale.FRANCE).format(n) + " $"

class Store(private val p: SharedPreferences) {
    var cash by mutableIntStateOf(p.getInt("cash", 1500))
    var chk by mutableIntStateOf(p.getInt("chk", 3000))
    var sav by mutableIntStateOf(p.getInt("sav", 0))
    var tier by mutableIntStateOf(p.getInt("tier", 0))
    val log = mutableStateListOf<String>().apply { addAll(p.getString("log", "Compte ouvert;3000")!!.split("|")) }
    private fun persist() {
        p.edit().putInt("cash", cash).putInt("chk", chk).putInt("sav", sav).putInt("tier", tier)
            .putString("log", log.joinToString("|")).apply()
    }
    private fun note(t: String, a: Int) {
        log.add(0, "$t;$a"); while (log.size > 30) log.removeAt(log.lastIndex); persist()
    }
    fun deposit(v: Int): String {
        if (v <= 0) return "Entre un montant valide."; if (v > cash) return "Pas assez de cash."
        cash -= v; chk += v; note("Dépôt", v); return "Dépôt de ${fmt(v)}."
    }
    fun withdraw(v: Int): String {
        if (v <= 0) return "Entre un montant valide."; if (v > chk) return "Solde insuffisant."
        chk -= v; cash += v; note("Retrait", -v); return "Retrait de ${fmt(v)}."
    }
    fun toSavings(v: Int): String {
        if (v <= 0) return "Entre un montant valide."; if (v > chk) return "Solde insuffisant."
        if (sav + v > GOALS[tier]) return "Plafond d'épargne atteint."
        chk -= v; sav += v; note("Vers épargne", -v); return "${fmt(v)} mis de côté."
    }
    fun fromSavings(v: Int): String {
        if (v <= 0) return "Entre un montant valide."; if (v > sav) return "Pas assez d'épargne."
        sav -= v; chk += v; note("Depuis épargne", v); return "${fmt(v)} récupérés."
    }
    fun job(): String {
        val g = 500 + (Math.random() * 4500).toInt(); cash += g; note("Butin (cash)", g); return "Tu empoches ${fmt(g)} en cash."
    }
    fun nextGoal(): String {
        if (tier < GOALS.size - 1) tier++; persist(); return "Objectif d'épargne : ${fmt(GOALS[tier])}."
    }
}

fun Context.open(i: Intent) {
    try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (e: Exception) { Toast.makeText(this, "Appli indisponible", Toast.LENGTH_SHORT).show() }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val st = remember { Store(ctx.getSharedPreferences("liasse", Context.MODE_PRIVATE)) }
    var screen by remember { mutableStateOf("home") }
    BackHandler(screen != "home") { screen = "home" }
    MaterialTheme {
        when (screen) {
            "bank" -> Bank(st) { screen = "home" }
            "apps" -> Drawer { screen = "home" }
            else -> Home(st) { screen = it }
        }
    }
}

@Composable
fun Bubble(emoji: String, colors: List<Color>, onClick: () -> Unit) {
    Box(
        Modifier.size(64.dp).clip(CircleShape).background(Brush.linearGradient(colors))
            .border(3.dp, Color.White, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(emoji, fontSize = 28.sp) }
}

@Composable
fun Home(st: Store, go: (String) -> Unit) {
    val ctx = LocalContext.current
    val time by produceState("") {
        while (true) { value = SimpleDateFormat("h:mm a", Locale.US).format(Date()).lowercase(); delay(30000) }
    }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFDFF1EC), Color(0xFFF2F8F6), Color(0xFFD6ECE6))))
            .statusBarsPadding().navigationBarsPadding().padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(time, fontWeight = FontWeight.SemiBold, color = INK); Text("☀ 27°", color = INK)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF2D2C4D)).padding(16.dp)) {
            Text("✳ Rappels", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text("${st.log.size} notifications", color = Color(0xCCFFFFFF), fontSize = 14.sp)
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Bubble("🏦", listOf(PUR, Color(0xFFD255C9))) { go("bank") }
            Bubble("⋯", listOf(Color(0xFF8D8D99), Color(0xFF55555F))) { go("apps") }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            Bubble("📞", listOf(Color(0xFF43C463), Color(0xFF1E9A4A))) { ctx.open(Intent(Intent.ACTION_DIAL)) }
            Bubble("💬", listOf(Color(0xFF4FC3F7), Color(0xFF2D8FE0))) {
                ctx.open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING))
            }
            Bubble("📷", listOf(Color(0xFF3A3A44), Color(0xFF6A6A76))) { ctx.open(Intent(MediaStore.ACTION_IMAGE_CAPTURE)) }
            Bubble("🌐", listOf(Color(0xFFFF9A3C), Color(0xFFE04F7C))) {
                ctx.open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER))
            }
        }
    }
}

class AppInfo(val label: String, val pkg: String, val icon: ImageBitmap)

@Composable
fun Drawer(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val apps by produceState(emptyList<AppInfo>()) {
        value = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm).toBitmap(96, 96).asImageBitmap()) }
                .sortedBy { it.label.lowercase() }
        }
    }
    Column(Modifier.fillMaxSize().background(BG).statusBarsPadding().navigationBarsPadding()) {
        Text("‹ Toutes les applis", Modifier.clickable(onClick = onBack).padding(16.dp), color = PUR, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        LazyColumn {
            items(apps) { a ->
                Row(
                    Modifier.fillMaxWidth().clickable { ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { ctx.open(it) } }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(a.icon, a.label, Modifier.size(40.dp)); Spacer(Modifier.width(14.dp)); Text(a.label, color = INK, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun Bank(st: Store, onBack: () -> Unit) {
    var amt by remember { mutableStateOf("100") }
    var msg by remember { mutableStateOf("") }
    val v = amt.toIntOrNull() ?: 0
    val goal = GOALS[st.tier]
    val dark = st.chk >= 100000
    LazyColumn(
        Modifier.fillMaxSize().background(BG).statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("‹ Banque", Modifier.clickable(onClick = onBack), color = PUR, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(
                    Brush.linearGradient(if (dark) listOf(Color(0xFF1C1626), Color(0xFF3B3340)) else listOf(PUR, Color(0xFFD255C9)))
                ).padding(16.dp)
            ) {
                Text(if (dark) "Liasse Premium" else "Liasse", color = Color(0xD9FFFFFF), fontSize = 14.sp)
                Text(fmt(st.chk), Modifier.fillMaxWidth().padding(vertical = 10.dp), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                Box(Modifier.fillMaxWidth().border(1.5.dp, Color(0xB3FFFFFF), CircleShape).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text("Compte courant", color = Color.White)
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().border(2.dp, INK, RoundedCornerShape(20.dp)).background(Color.White, RoundedCornerShape(20.dp)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(fmt(st.sav), color = PUR, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { (st.sav / goal.toFloat()).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = PUR)
                Text(if (st.sav >= goal) "Objectif de ${fmt(goal)} atteint" else "${fmt(goal - st.sav)} avant l'objectif suivant", color = Color(0xFF7A7090), fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().border(1.5.dp, Color(0xFFD8CFF0), CircleShape).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text("Épargne familiale", color = INK)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cash en poche : ${fmt(st.cash)}", color = INK)
                OutlinedTextField(amt, { amt = it.filter(Char::isDigit).take(9) }, Modifier.fillMaxWidth(), label = { Text("Montant ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                if (msg.isNotEmpty()) Text(msg, color = PUR, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ msg = st.deposit(v) }, Modifier.weight(1f)) { Text("Déposer") }
                    OutlinedButton({ msg = st.withdraw(v) }, Modifier.weight(1f)) { Text("Retirer") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ msg = st.toSavings(v) }, Modifier.weight(1f)) { Text("Épargner") }
                    OutlinedButton({ msg = st.fromSavings(v) }, Modifier.weight(1f)) { Text("Récupérer") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ msg = st.job() }, Modifier.weight(1f)) { Text("Casse (test)") }
                    OutlinedButton({ msg = st.nextGoal() }, Modifier.weight(1f)) { Text("Objectif suivant") }
                }
            }
        }
        item { Text("Transactions", color = INK, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
        items(st.log) { l ->
            val p = l.split(";"); val a = p.getOrNull(1)?.toIntOrNull() ?: 0
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(p[0], color = INK)
                Text((if (a >= 0) "+" else "") + fmt(a), color = if (a >= 0) Color(0xFF12A37F) else Color(0xFFD6334F), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
