package com.stwstudio.plantdoctor

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- log + crash ----------

object AppLog {
    var entries by mutableStateOf<List<String>>(emptyList())
        private set
    var lastCrash by mutableStateOf("")
        private set
    private var file: File? = null
    private var crashFile: File? = null

    private fun stamp(): String = SimpleDateFormat("dd MMM HH:mm:ss", Locale.ENGLISH).format(Date())

    fun init(ctx: Context) {
        val f = File(ctx.filesDir, "app.log")
        val c = File(ctx.filesDir, "crash.txt")
        file = f
        crashFile = c
        try { if (f.exists()) entries = f.readLines().takeLast(60).reversed() } catch (e: Exception) { }
        try { if (c.exists()) lastCrash = c.readText() } catch (e: Exception) { }
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { c.writeText(stamp() + "\n" + e.stackTraceToString().take(3000)) } catch (x: Exception) { }
            prev?.uncaughtException(t, e)
        }
    }

    fun add(level: String, msg: String) {
        val line = stamp() + " [" + level + "] " + msg.take(300)
        entries = (listOf(line) + entries).take(60)
        try {
            val f = file ?: return
            if (f.length() > 100_000) f.writeText("")
            f.appendText(line + "\n")
        } catch (e: Exception) { }
    }

    fun clearLog() {
        entries = emptyList()
        try { file?.writeText("") } catch (e: Exception) { }
    }

    fun clearCrash() {
        lastCrash = ""
        try { crashFile?.delete() } catch (e: Exception) { }
    }
}

// ---------- PlantNet (doosri raay) ----------

data class PnResult(val scientific: String, val genus: String, val common: String, val score: Double)

object PlantNet {
    suspend fun identify(key: String, files: List<File>): List<PnResult> = withContext(Dispatchers.IO) {
        val jpgs = files.map { ImageUtil.jpegBytes(it) }.filter { it.isNotEmpty() }
        if (jpgs.isEmpty()) return@withContext emptyList<PnResult>()
        val defaults = listOf("leaf", "habit", "flower")
        var organs = jpgs.indices.map { defaults.getOrElse(it) { "auto" } }
        var attempt = 0
        while (attempt < 2) {
            attempt++
            val (code, txt) = post(key, jpgs, organs)
            if (code == 200) return@withContext parse(txt)
            if (code == 404) return@withContext emptyList<PnResult>()
            if (code == 400 && attempt == 1) {
                organs = jpgs.indices.map { "auto" }
                continue
            }
            if (code == 401 || code == 403) throw BrainException("PlantNet key galat hai. Settings mein check karo.")
            AppLog.add("W", "PlantNet " + code + ": " + txt.take(120))
            return@withContext emptyList<PnResult>()
        }
        emptyList<PnResult>()
    }

    private fun post(key: String, jpgs: List<ByteArray>, organs: List<String>): Pair<Int, String> {
        val boundary = "----pd" + System.nanoTime()
        val out = ByteArrayOutputStream()
        fun w(s: String) { out.write(s.toByteArray()) }
        jpgs.forEachIndexed { i, b ->
            w("--" + boundary + "\r\n")
            w("Content-Disposition: form-data; name=\"images\"; filename=\"img" + i + ".jpg\"\r\n")
            w("Content-Type: image/jpeg\r\n\r\n")
            out.write(b)
            w("\r\n")
        }
        organs.forEach { o ->
            w("--" + boundary + "\r\n")
            w("Content-Disposition: form-data; name=\"organs\"\r\n\r\n")
            w(o + "\r\n")
        }
        w("--" + boundary + "--\r\n")
        val u = "https://my-api.plantnet.org/v2/identify/all?api-key=" + URLEncoder.encode(key, "UTF-8") + "&nb-results=3&lang=en"
        val c = URL(u).openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 15000
        c.readTimeout = 60000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary)
        c.outputStream.use { it.write(out.toByteArray()) }
        val code = c.responseCode
        val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        return code to txt
    }

    private fun parse(txt: String): List<PnResult> {
        val arr = JSONObject(txt).optJSONArray("results") ?: return emptyList()
        val out = ArrayList<PnResult>()
        for (i in 0 until minOf(arr.length(), 3)) {
            val r = arr.optJSONObject(i) ?: continue
            val sp = r.optJSONObject("species") ?: continue
            val common = sp.optJSONArray("commonNames")?.optString(0) ?: ""
            out.add(
                PnResult(
                    sp.optString("scientificNameWithoutAuthor"),
                    sp.optJSONObject("genus")?.optString("scientificNameWithoutAuthor") ?: "",
                    common, r.optDouble("score", 0.0)
                )
            )
        }
        return out
    }
}

fun pnHint(pn: List<PnResult>): String =
    if (pn.isEmpty()) "" else "PlantNet ne suggest kiya: " +
        pn.joinToString("; ") { it.scientific + " (" + (it.score * 100).toInt() + "%)" } +
        ". Apni photo-based raay do. Agar dono alag hon to confidence low rakho aur note mein dono naam batao."

/** AI aur PlantNet ko aapas mein milata hai. */
fun reconcile(info: PlantInfo, pn: List<PnResult>): PlantInfo {
    val top = pn.firstOrNull() ?: return info
    val line = "PlantNet: " + top.scientific + " (" + (top.score * 100).toInt() + "%)"
    if (!info.ok && top.score >= 0.5) {
        val kb = Kb.find(top.scientific) ?: Kb.find(top.common)
        return PlantInfo(
            true, kb?.hindi ?: top.common.ifBlank { top.scientific }, kb?.english ?: top.common,
            top.scientific, "medium", kb?.light ?: "", line + ". AI pakka nahi tha, isliye PlantNet ka naam.", ""
        )
    }
    val g = info.scientific.substringBefore(' ').trim().lowercase()
    val same = g.isNotBlank() && g == top.genus.trim().lowercase()
    return if (same) info.copy(
        confidence = if (top.score >= 0.4) "high" else info.confidence,
        note = (info.note + " " + line + " se match.").trim()
    ) else info.copy(
        confidence = "low",
        note = (info.note + " AI aur PlantNet alag bol rahe hain. " + line).trim()
    )
}

// ---------- App Doctor ----------

data class HealthItem(val title: String, val ok: Boolean?, val detail: String, val fix: String = "")

private fun cacheBytes(ctx: Context): Long =
    File(ctx.cacheDir, "photos").walkTopDown().filter { it.isFile }.sumOf { it.length() }

suspend fun runHealth(ctx: Context): List<HealthItem> = withContext(Dispatchers.IO) {
    val out = ArrayList<HealthItem>()
    val s = Services.settings
    val net = try {
        val c = URL("https://generativelanguage.googleapis.com/").openConnection() as HttpURLConnection
        c.connectTimeout = 5000
        c.readTimeout = 5000
        c.requestMethod = "HEAD"
        c.responseCode
        true
    } catch (e: Exception) {
        false
    }
    out.add(HealthItem("Internet", net, if (net) "Theek hai." else "Net nahi chal raha. WiFi ya data check karo."))

    if (s.apiKey.isBlank()) {
        out.add(HealthItem("Gemini key", false, "Key nahi daali. Photo, Poochho aur AI awaaz ke liye zaroori.", "clip"))
    } else if (!net) {
        out.add(HealthItem("Gemini key + model", null, "Net ke bina check nahi ho sakta."))
    } else {
        try {
            Services.brain.ping()
            out.add(HealthItem("Gemini key + model", true, "Kaam kar rahi hai (" + s.model + ")."))
        } catch (e: BrainException) {
            val m = e.message ?: "Dikkat"
            out.add(HealthItem("Gemini key + model", false, m, if (m.contains("Model")) "heal" else if (m.contains("Key")) "clip" else ""))
        } catch (e: Exception) {
            out.add(HealthItem("Gemini key + model", false, e.toString().take(100)))
        }
    }

    out.add(
        HealthItem(
            "Hindi awaaz (phone)", Services.speaker.hindiReady,
            if (Services.speaker.hindiReady) "Mili." else "Phone mein Hindi voice nahi hai. Premium AI awaaz chalegi, ya voice install karo.",
            if (Services.speaker.hindiReady) "" else "tts"
        )
    )
    out.add(HealthItem("Premium AI awaaz", null, "Model: " + s.ttsModel + ". Sunkar test karo.", "voicetest"))

    val mic = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    out.add(HealthItem("Mic permission", mic, if (mic) "Mili." else "Bol kar poochhne ke liye chahiye.", if (mic) "" else "mic"))

    if (Build.VERSION.SDK_INT >= 33) {
        val nt = ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        out.add(HealthItem("Notification permission", nt, if (nt) "Mili." else "Follow-up yaad dilane ke liye chahiye.", if (nt) "" else "notif"))
    }

    val st = Services.store
    out.add(
        HealthItem(
            "Paudhon ka data", !st.corrupt,
            if (st.corrupt) "Data kharab mila. Auto-backup se wapas lao." else st.plants.size.toString() + " paudhe saved. Auto-backup chalu.",
            if (st.corrupt) "restore" else ""
        )
    )

    val cb = cacheBytes(ctx)
    out.add(HealthItem("Photo cache", cb < 5_000_000, (cb / 1024).toString() + " KB", if (cb < 5_000_000) "" else "cache"))

    out.add(
        HealthItem(
            "PlantNet (doosri raay)", if (s.plantnetKey.isBlank()) null else true,
            if (s.plantnetKey.isBlank()) "Optional. Key daalo to pehchan zyada pakki hogi." else "Key daali hui hai."
        )
    )
    if (AppLog.lastCrash.isNotBlank()) out.add(HealthItem("Pichhla crash", false, "App ek baar crash hui thi. Neeche log dekho.", "crash"))
    out
}

private fun fixLabel(code: String): String = when (code) {
    "clip" -> "Clipboard se key lo"
    "heal" -> "Model theek karo"
    "tts" -> "Voice settings kholo"
    "voicetest" -> "Awaaz test"
    "mic", "notif" -> "Permission do"
    "restore" -> "Backup se lao"
    "cache" -> "Saaf karo"
    "crash" -> "Hata do"
    else -> "Theek karo"
}

@Composable
fun AppDoctorScreen(nav: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<HealthItem>>(emptyList()) }
    var busy by remember { mutableStateOf(true) }
    var msg by remember { mutableStateOf("") }
    var ai by remember { mutableStateOf<Op<String>>(Op.Idle) }

    fun refresh() {
        scope.launch {
            busy = true
            items = runHealth(ctx)
            busy = false
        }
    }
    LaunchedEffect(Unit) { items = runHealth(ctx); busy = false }

    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }

    fun doFix(code: String) {
        when (code) {
            "clip" -> {
                val cm = ctx.getSystemService(ClipboardManager::class.java)
                val t = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim() ?: ""
                if (t.startsWith("AIza") && t.length > 20) {
                    Services.settings.apiKey = t
                    Services.settings.save()
                    msg = "Clipboard se key le li."
                    refresh()
                } else {
                    msg = "Clipboard mein key nahi mili. aistudio.google.com/apikey se key copy karo, phir dobara dabao."
                }
            }
            "heal" -> scope.launch {
                msg = try { Services.brain.healModels() } catch (e: Exception) { "Model theek nahi ho paaya: " + (e.message ?: "") }
                refresh()
            }
            "tts" -> try { ctx.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { msg = "Phone Settings > Text-to-speech kholo." }
            "voicetest" -> Services.speaker.speak("नमस्ते, मैं प्लांट डॉक्टर हूँ। मेरी आवाज़ ठीक है?")
            "mic" -> micPerm.launch(Manifest.permission.RECORD_AUDIO)
            "notif" -> if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            "restore" -> {
                val n = try { Services.store.restoreAuto() } catch (e: Exception) { 0 }
                msg = if (n > 0) n.toString() + " paudhe wapas aa gaye." else "Auto-backup nahi mila."
                refresh()
            }
            "cache" -> {
                File(ctx.cacheDir, "photos").deleteRecursively()
                msg = "Photo cache saaf."
                refresh()
            }
            "crash" -> {
                AppLog.clearCrash()
                refresh()
            }
        }
    }

    fun fixAll() {
        scope.launch {
            busy = true
            val notes = ArrayList<String>()
            for (it in runHealth(ctx)) {
                if (it.ok != false) continue
                when (it.fix) {
                    "heal" -> notes.add(try { Services.brain.healModels() } catch (e: Exception) { "Model heal fail" })
                    "cache" -> {
                        File(ctx.cacheDir, "photos").deleteRecursively()
                        notes.add("Cache saaf")
                    }
                    "restore" -> notes.add((try { Services.store.restoreAuto() } catch (e: Exception) { 0 }).toString() + " paudhe wapas")
                }
            }
            msg = if (notes.isEmpty()) "Apne aap theek hone layak kuch nahi mila. Baaki cheezein neeche button se karo." else notes.joinToString(". ")
            items = runHealth(ctx)
            busy = false
        }
    }

    Page("App Doctor", { nav.popBackStack() }) {
        NeoBoxIntro()
        Spacer(Modifier.height(14.dp))
        GlowButton("Sab check karo, apne aap theek karo", Modifier.fillMaxWidth(), Icons.Filled.LocalHospital) { fixAll() }
        if (msg.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Glass(Modifier.fillMaxWidth(), corner = 16.dp, fill = PD.yellow) { Txt(msg, 14, FontWeight.Medium) }
        }
        Spacer(Modifier.height(16.dp))
        if (busy && items.isEmpty()) Thinking("Check ho raha hai")
        items.forEach { h ->
            Glass(Modifier.fillMaxWidth().padding(bottom = 4.dp), corner = 18.dp) {
                Row(verticalAlignment = Alignment.Top) {
                    IconBadge(
                        when (h.ok) { true -> Icons.Filled.CheckCircle; false -> Icons.Filled.Warning; null -> Icons.Filled.Info },
                        when (h.ok) { true -> PD.green; false -> PD.red; null -> PD.yellow }, 36.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(h.title, 15, FontWeight.Bold)
                        Txt(h.detail, 13, color = PD.muted)
                        if (h.fix.isNotBlank() && h.ok != true) {
                            Spacer(Modifier.height(8.dp))
                            SoftButton(fixLabel(h.fix)) { doFix(h.fix) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        val crash = AppLog.lastCrash
        if (crash.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Txt("PICHHLA CRASH", 14, serif = true)
            Spacer(Modifier.height(6.dp))
            Glass(Modifier.fillMaxWidth(), corner = 16.dp, fill = PD.pink) {
                Txt(crash.take(600), 11, color = PD.ink)
            }
        }

        Spacer(Modifier.height(14.dp))
        Txt("ERROR LOG", 14, serif = true)
        Spacer(Modifier.height(6.dp))
        val log = AppLog.entries.take(30)
        Glass(Modifier.fillMaxWidth(), corner = 16.dp) {
            if (log.isEmpty()) Txt("Abhi koi error nahi. Sab theek.", 13, color = PD.muted)
            else log.forEach { Txt(it, 11, color = PD.ink); Spacer(Modifier.height(4.dp)) }
        }
        if (log.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton("Log copy karo") {
                    val cm = ctx.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("plantdoctor-log", log.joinToString("\n") + "\n" + AppLog.lastCrash))
                    msg = "Log copy ho gaya. Mujhe bhej do."
                }
                SoftButton("Log saaf karo") { AppLog.clearLog() }
            }
            Spacer(Modifier.height(10.dp))
            GlowButton("AI se samjho kya hua", Modifier.fillMaxWidth(), Icons.Filled.Info, fill = PD.cyan) {
                scope.launch {
                    ai = Op.Loading
                    ai = runOp { Services.brain.explainLog(log.joinToString("\n") + "\n" + AppLog.lastCrash.take(800)) }
                }
            }
            Spacer(Modifier.height(10.dp))
            when (val a = ai) {
                is Op.Loading -> Thinking("AI log padh raha hai")
                is Op.Done -> Glass(Modifier.fillMaxWidth(), corner = 18.dp, fill = PD.purple) { Txt(a.v, 14) }
                is Op.Fail -> Txt(a.msg, 13, color = PD.danger)
                else -> {}
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun NeoBoxIntro() {
    Glass(Modifier.fillMaxWidth(), corner = 22.dp, fill = PD.green) {
        Txt("App apne aap check karta hai", 18, serif = true)
        Spacer(Modifier.height(4.dp))
        Txt("Internet, key, model, awaaz, permission, data aur crash. Jo apne aap theek ho sakta hai, wo ek tap mein theek.", 13)
    }
}

// ---------- onboarding ----------

@Composable
fun OnboardScreen(onDone: () -> Unit) {
    val pages = listOf(
        Triple("Photo lo.\nNaam pakdo.", "Do photo kheencho. AI aur PlantNet milkar paudha pehchante hain, saath mein roshni, paani aur khaad.", PD.cyan),
        Triple("Bimari?\nTurant ilaaj.", "Lakshan chuno to net ke bina jawab. Photo se AI pakka karta hai, aur kuch din baad khud poochta hai: theek hua?", PD.yellow),
        Triple("Bol kar\npoochho.", "Mic dabao aur Hindi mein bolo. Jawab awaaz mein bhi milega.", PD.pink)
    )
    val state = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    Aurora {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
            Row { Tag("Plant Doctor by STW Studio", PD.green) }
            HorizontalPager(state, Modifier.weight(1f).padding(top = 18.dp)) { i ->
                val (title, body, color) = pages[i]
                NeoBox(Modifier.fillMaxSize(), fill = color, corner = 30.dp, shadow = 7.dp, border = 3.5.dp, pad = PaddingValues(22.dp)) {
                    IconBadge(if (i == 2) Icons.Filled.Mic else if (i == 1) Icons.Filled.LocalHospital else Icons.Filled.Eco, Color.White, 72.dp)
                    Spacer(Modifier.height(28.dp))
                    Txt(title, 40, serif = true, caps = true)
                    Spacer(Modifier.height(16.dp))
                    Txt(body, 17, FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                pages.indices.forEach { i ->
                    Box(
                        Modifier.padding(horizontal = 4.dp).size(14.dp)
                            .background(if (state.currentPage == i) Color.Black else Color.Transparent, CircleShape)
                            .border(2.dp, Color.Black, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            val last = state.currentPage == pages.size - 1
            GlowButton(if (last) "Shuru karo" else "Aage", Modifier.fillMaxWidth(), fill = PD.green) {
                if (last) onDone() else scope.launch { state.animateScrollToPage(state.currentPage + 1) }
            }
        }
    }
}
