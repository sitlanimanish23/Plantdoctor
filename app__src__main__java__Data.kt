package com.stwstudio.plantdoctor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class PlantNote(
    val problem: String,
    val remedy: String,
    val savedAt: Long,
    val recheckDays: Int,
    val open: Boolean,
    val outcome: String = ""
)

data class Plant(
    val id: String,
    val hindi: String,
    val english: String,
    val light: String,
    val notes: List<PlantNote> = emptyList(),
    val nick: String = "",
    val spot: String = "",
    val art: String = "",
    val space: String = ""
)

data class Space(val id: String, val name: String, val kind: String)

val SPACE_KINDS = listOf("Terrace", "Balcony", "Porch", "Veranda", "Compound", "Garden", "Rooftop", "Courtyard", "Indoor", "Window", "Greenhouse")

fun spaceExposure(kind: String): String = when (kind.lowercase()) {
    "terrace", "rooftop", "compound", "garden" -> "khuli jagah: seedhi dhoop, baarish, garmi-sardi ka seedha asar"
    "balcony", "porch", "veranda", "courtyard" -> "aadhi dhaki jagah: dhoop thodi, baarish se kuch bachav"
    "indoor", "window" -> "ghar ke andar: seedhi dhoop kam, mausam ka asar kam"
    "greenhouse" -> "poori dhaki jagah: nami aur garmi zyada"
    else -> ""
}

fun Plant.label(): String = nick.ifBlank { hindi }

fun plantFromKb(kb: KbPlant) = Plant(UUID.randomUUID().toString(), kb.hindi, kb.english, kb.light)

sealed interface Op<out T> {
    data object Idle : Op<Nothing>
    data object Loading : Op<Nothing>
    data class Done<T>(val v: T) : Op<T>
    data class Fail(val msg: String) : Op<Nothing>
}

suspend fun <T> runOp(block: suspend () -> T): Op<T> = try {
    Op.Done(block())
} catch (e: BrainException) {
    AppLog.add("W", e.message ?: "BrainException")
    Op.Fail(e.message ?: "Dikkat aayi.")
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    AppLog.add("E", e.toString())
    Op.Fail("Kuch gadbad hui. Phir try karo.")
}

private fun Plant.toJson(): JSONObject {
    val arr = JSONArray()
    for (n in notes) {
        arr.put(
            JSONObject()
                .put("problem", n.problem).put("remedy", n.remedy).put("savedAt", n.savedAt)
                .put("recheckDays", n.recheckDays).put("open", n.open).put("outcome", n.outcome)
        )
    }
    return JSONObject().put("id", id).put("hindi", hindi).put("english", english)
        .put("light", light).put("notes", arr).put("nick", nick).put("spot", spot)
        .put("art", art).put("space", space)
}

private fun JSONObject.toPlant(): Plant {
    val a = optJSONArray("notes")
    val list = ArrayList<PlantNote>()
    if (a != null) {
        for (i in 0 until a.length()) {
            val n = a.getJSONObject(i)
            list.add(
                PlantNote(
                    n.optString("problem"), n.optString("remedy"), n.optLong("savedAt"),
                    n.optInt("recheckDays"), n.optBoolean("open"), n.optString("outcome")
                )
            )
        }
    }
    return Plant(
        id = getString("id"), hindi = optString("hindi"), english = optString("english"),
        light = optString("light"), notes = list, nick = optString("nick"), spot = optString("spot"),
        art = optString("art"), space = optString("space")
    )
}

class PlantStore(private val ctx: Context) {
    private val sp = ctx.getSharedPreferences("plants", Context.MODE_PRIVATE)
    private val autoFile = File(ctx.filesDir, "plants_auto_backup.json")

    var corrupt by mutableStateOf(false)
        private set
    var plants by mutableStateOf(load())
        private set
    var spaces by mutableStateOf(loadSpaces())
        private set

    init {
        if (!sp.getBoolean("seeded", false) && !corrupt) {
            plants = listOf("tulsi", "gulab", "mogra").mapNotNull { Kb.find(it) }.map { plantFromKb(it) }
            save()
            sp.edit().putBoolean("seeded", true).apply()
        }
    }

    fun get(id: String?): Plant? = if (id == null) null else plants.firstOrNull { it.id == id }
    fun add(p: Plant) { plants = plants + p; save() }
    fun update(p: Plant) { plants = plants.map { if (it.id == p.id) p else it }; save() }
    var lastRemoved by mutableStateOf<Plant?>(null)
        private set
    var trash by mutableStateOf(loadTrash())
        private set

    fun remove(id: String) {
        val p = get(id)
        plants = plants.filter { it.id != id }
        save()
        if (p != null) {
            lastRemoved = p
            trash = (trash.filter { it.id != p.id } + p).takeLast(20)
            saveTrash()
        }
    }

    fun undoRemove() {
        val p = lastRemoved ?: return
        restore(p.id)
        lastRemoved = null
    }

    fun clearUndo() { lastRemoved = null }

    fun restore(id: String) {
        val p = trash.firstOrNull { it.id == id } ?: return
        plants = plants.filter { it.id != p.id } + p
        trash = trash.filter { it.id != p.id }
        save()
        saveTrash()
    }

    private fun saveTrash() {
        val a = JSONArray()
        trash.forEach { a.put(it.toJson()) }
        sp.edit().putString("trash", a.toString()).apply()
    }

    private fun loadTrash(): List<Plant> {
        val s = sp.getString("trash", null) ?: return emptyList()
        return try {
            val a = JSONArray(s)
            (0 until a.length()).map { a.getJSONObject(it).toPlant() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun spaceOf(p: Plant): Space? = spaces.firstOrNull { it.id == p.space }

    fun addSpace(name: String, kind: String): Space {
        val sp2 = Space(UUID.randomUUID().toString(), name.trim().ifBlank { kind }, kind)
        spaces = spaces + sp2
        saveSpaces()
        return sp2
    }

    fun removeSpace(id: String) {
        spaces = spaces.filter { it.id != id }
        plants = plants.map { if (it.space == id) it.copy(space = "") else it }
        save()
        saveSpaces()
    }

    private fun spacesJson(): JSONArray {
        val a = JSONArray()
        spaces.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("kind", it.kind)) }
        return a
    }

    private fun saveSpaces() { sp.edit().putString("spaces", spacesJson().toString()).apply() }

    private fun loadSpaces(): List<Space> {
        val s = sp.getString("spaces", null) ?: return emptyList()
        return try {
            val a = JSONArray(s)
            (0 until a.length()).map { val o = a.getJSONObject(it); Space(o.getString("id"), o.optString("name"), o.optString("kind")) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun exportJson(): String {
        val arr = JSONArray()
        plants.forEach { arr.put(it.toJson()) }
        return JSONObject().put("app", "plantdoctor").put("v", 3).put("plants", arr).put("spaces", spacesJson()).toString()
    }

    /** Backup file se plants milaata hai (same id wale badal jaate hain). */
    fun importJson(text: String): Int {
        val root = JSONObject(text)
        val arr = root.getJSONArray("plants")
        val sa = root.optJSONArray("spaces")
        if (sa != null) {
            val inc = (0 until sa.length()).map { val o = sa.getJSONObject(it); Space(o.getString("id"), o.optString("name"), o.optString("kind")) }
            val sids = inc.map { it.id }.toSet()
            spaces = spaces.filter { it.id !in sids } + inc
            saveSpaces()
        }
        val incoming = (0 until arr.length()).map { arr.getJSONObject(it).toPlant() }
        val ids = incoming.map { it.id }.toSet()
        plants = plants.filter { it.id !in ids } + incoming
        corrupt = false
        save()
        return incoming.size
    }

    fun restoreAuto(): Int = if (autoFile.exists()) importJson(autoFile.readText()) else 0

    private fun save() {
        val arr = JSONArray()
        plants.forEach { arr.put(it.toJson()) }
        sp.edit().putString("list", arr.toString()).apply()
        if (plants.isNotEmpty() && !corrupt) {
            try { autoFile.writeText(exportJson()) } catch (e: Exception) { AppLog.add("W", "Auto-backup fail: " + e.message) }
        }
    }

    private fun load(): List<Plant> {
        val s = sp.getString("list", null) ?: return emptyList()
        return try {
            val arr = JSONArray(s)
            (0 until arr.length()).map { arr.getJSONObject(it).toPlant() }
        } catch (e: Exception) {
            corrupt = true
            AppLog.add("E", "Plant data corrupt: " + e.message)
            emptyList()
        }
    }
}

const val DEFAULT_ROUTINE =
    "Har 2 din mein paani deta hoon. Jis paudhe ko zyada chahiye usme zyada, baaki mein sirf halka geela."

class AppSettings(ctx: Context) {
    private val sp = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var apiKey by mutableStateOf(sp.getString("gemini", "") ?: "")
    var plantnetKey by mutableStateOf(sp.getString("plantnet", "") ?: "")
    var model by mutableStateOf(sp.getString("model", "gemini-3.8-flash") ?: "gemini-3.8-flash")
    var fastModel by mutableStateOf(sp.getString("fast", FAST_MODEL) ?: FAST_MODEL)
    var ttsModel by mutableStateOf(sp.getString("tts", "gemini-3.8-flash-tts") ?: "gemini-3.8-flash-tts")
    var routine by mutableStateOf(sp.getString("routine", DEFAULT_ROUTINE) ?: DEFAULT_ROUTINE)
    var voiceOn by mutableStateOf(sp.getBoolean("voice", true))
    var premiumVoice by mutableStateOf(sp.getBoolean("premium2", false))
    var onboarded by mutableStateOf(sp.getBoolean("onboarded", false))
    var lang by mutableStateOf(sp.getString("lang", "Hinglish") ?: "Hinglish")
    var city by mutableStateOf(sp.getString("city", "") ?: "")
    var voiceName by mutableStateOf(sp.getString("voicename", "Kore") ?: "Kore")
    fun save() {
        sp.edit()
            .putString("gemini", apiKey.trim())
            .putString("plantnet", plantnetKey.trim())
            .putString("model", model.trim().ifBlank { "gemini-3.8-flash" })
            .putString("fast", fastModel.trim().ifBlank { FAST_MODEL })
            .putString("tts", ttsModel.trim().ifBlank { "gemini-3.8-flash-tts" })
            .putString("routine", routine.trim().ifBlank { DEFAULT_ROUTINE })
            .putBoolean("voice", voiceOn)
            .putBoolean("premium2", premiumVoice)
            .putString("lang", lang)
            .putString("city", city.trim())
            .putBoolean("onboarded", onboarded)
            .putString("voicename", voiceName)
            .apply()
    }
}

object Services {
    lateinit var store: PlantStore
    lateinit var settings: AppSettings
    lateinit var brain: Brain
    lateinit var speaker: Speaker
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ready = false

    fun init(ctx: Context) {
        if (ready) return
        val c = ctx.applicationContext
        AppLog.init(c)
        File(c.cacheDir, "photos").deleteRecursively()
        settings = AppSettings(c)
        Learned.init(c)
        Weather.init(c)
        store = PlantStore(c)
        brain = Brain({ settings.apiKey }, { settings.model }, { settings.routine })
        speaker = Speaker(c)
        Thread {
            try {
                val c2 = URL("https://generativelanguage.googleapis.com/").openConnection() as HttpURLConnection
                c2.connectTimeout = 4000
                c2.readTimeout = 4000
                c2.requestMethod = "HEAD"
                c2.responseCode
            } catch (e: Exception) {
                // sirf connection garam karne ke liye
            }
        }.start()
        appScope.launch { Weather.refresh() }
        ready = true
    }
}

object ImageUtil {
    fun loadScaled(file: File, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val rotation = try {
            when (ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (e: Exception) {
            0f
        }
        val scale = maxSide.toFloat() / maxOf(raw.width, raw.height)
        val m = Matrix()
        if (scale < 1f) m.postScale(scale, scale)
        if (rotation != 0f) m.postRotate(rotation)
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    }

    fun jpegBytes(file: File, maxSide: Int = 1024, q: Int = 80): ByteArray {
        val bmp = loadScaled(file, maxSide) ?: return ByteArray(0)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, q, out)
        return out.toByteArray()
    }

    fun b64(file: File, maxSide: Int = 1024, q: Int = 80): String {
        val b = jpegBytes(file, maxSide, q)
        return if (b.isEmpty()) "" else Base64.encodeToString(b, Base64.NO_WRAP)
    }
}

/** Photos ek saath (parallel) chhoti karke encode hoti hain. */
suspend fun encodePhotos(files: List<File>, maxSide: Int = 1024, q: Int = 80): List<String> = coroutineScope {
    files.map { f -> async(Dispatchers.Default) { ImageUtil.b64(f, maxSide, q) } }.awaitAll().filter { it.isNotEmpty() }
}

suspend fun encodeBytes(files: List<File>, maxSide: Int, q: Int): List<ByteArray> = coroutineScope {
    files.map { f -> async(Dispatchers.Default) { ImageUtil.jpegBytes(f, maxSide, q) } }.awaitAll().filter { it.isNotEmpty() }
}

fun newPhotoFile(ctx: Context): File {
    val dir = File(ctx.cacheDir, "photos").apply { mkdirs() }
    return File(dir, "p_" + System.nanoTime() + ".jpg")
}

fun uriFor(ctx: Context, f: File): Uri =
    FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)

@Composable
fun rememberCamera(onPhoto: (File) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<File?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pending
        if (ok && f != null) onPhoto(f)
    }
    return {
        val f = newPhotoFile(ctx)
        pending = f
        launcher.launch(uriFor(ctx, f))
    }
}

object PhotoCheck {
    /** Dhundhli ya andheri photo ho to chhota message; theek ho to null. */
    fun warn(file: File): String? {
        val bmp = ImageUtil.loadScaled(file, 160) ?: return null
        val w = bmp.width
        val h = bmp.height
        if (w < 8 || h < 8) return null
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val g = FloatArray(w * h) { i ->
            val c = px[i]
            0.299f * ((c shr 16) and 255) + 0.587f * ((c shr 8) and 255) + 0.114f * (c and 255)
        }
        var mean = 0f
        for (v in g) mean += v
        mean /= g.size
        var sum = 0.0
        var sum2 = 0.0
        var n = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val lap = (4 * g[i] - g[i - 1] - g[i + 1] - g[i - w] - g[i + w]).toDouble()
                sum += lap
                sum2 += lap * lap
                n++
            }
        }
        val variance = if (n > 0) sum2 / n - (sum / n) * (sum / n) else 1000.0
        return when {
            mean < 45f -> "Photo bahut andheri hai. Roshni mein lo."
            mean > 238f -> "Photo bahut safed/chamakdaar hai. Seedhi dhoop se hatke lo."
            variance < 12.0 -> "Photo dhundhli lag rahi hai. Paas se, bina hilaye lo."
            else -> null
        }
    }
}

@Composable
fun rememberGallery(onPhoto: (File) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val f = newPhotoFile(ctx)
                ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                onPhoto(f)
            } catch (e: Exception) {
                AppLog.add("E", "Gallery: " + e)
            }
        }
    }
    return { launcher.launch("image/*") }
}
