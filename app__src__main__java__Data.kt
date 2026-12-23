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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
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
    val notes: List<PlantNote> = emptyList()
)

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
    Op.Fail(e.message ?: "Dikkat aayi.")
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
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
        .put("light", light).put("notes", arr)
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
    return Plant(getString("id"), optString("hindi"), optString("english"), optString("light"), list)
}

class PlantStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("plants", Context.MODE_PRIVATE)
    var plants by mutableStateOf(load())
        private set

    init {
        if (!sp.getBoolean("seeded", false)) {
            plants = listOf("tulsi", "gulab", "mogra").mapNotNull { Kb.find(it) }.map { plantFromKb(it) }
            save()
            sp.edit().putBoolean("seeded", true).apply()
        }
    }

    fun get(id: String?): Plant? = if (id == null) null else plants.firstOrNull { it.id == id }
    fun add(p: Plant) { plants = plants + p; save() }
    fun update(p: Plant) { plants = plants.map { if (it.id == p.id) p else it }; save() }
    fun remove(id: String) { plants = plants.filter { it.id != id }; save() }

    private fun save() {
        val arr = JSONArray()
        plants.forEach { arr.put(it.toJson()) }
        sp.edit().putString("list", arr.toString()).apply()
    }

    private fun load(): List<Plant> {
        val s = sp.getString("list", null) ?: return emptyList()
        return try {
            val arr = JSONArray(s)
            (0 until arr.length()).map { arr.getJSONObject(it).toPlant() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

const val DEFAULT_ROUTINE =
    "Har 2 din mein paani deta hoon. Jis paudhe ko zyada chahiye usme zyada, baaki mein sirf halka geela."

class AppSettings(ctx: Context) {
    private val sp = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var apiKey by mutableStateOf(sp.getString("gemini", "") ?: "")
    var model by mutableStateOf(sp.getString("model", "gemini-3.8-flash") ?: "gemini-3.8-flash")
    var routine by mutableStateOf(sp.getString("routine", DEFAULT_ROUTINE) ?: DEFAULT_ROUTINE)
    var voiceOn by mutableStateOf(sp.getBoolean("voice", true))
    fun save() {
        sp.edit()
            .putString("gemini", apiKey.trim())
            .putString("model", model.trim().ifBlank { "gemini-3.8-flash" })
            .putString("routine", routine.trim().ifBlank { DEFAULT_ROUTINE })
            .putBoolean("voice", voiceOn)
            .apply()
    }
}

object Services {
    lateinit var store: PlantStore
    lateinit var settings: AppSettings
    lateinit var brain: Brain
    lateinit var speaker: Speaker
    private var ready = false

    fun init(ctx: Context) {
        if (ready) return
        val c = ctx.applicationContext
        File(c.cacheDir, "photos").deleteRecursively()
        settings = AppSettings(c)
        store = PlantStore(c)
        brain = Brain({ settings.apiKey }, { settings.model }, { settings.routine })
        speaker = Speaker(c)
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

    fun b64(file: File): String {
        val bmp = loadScaled(file, 1024) ?: return ""
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}

/** Photos ek saath (parallel) chhoti karke encode hoti hain. */
suspend fun encodePhotos(files: List<File>): List<String> = coroutineScope {
    files.map { f -> async(Dispatchers.Default) { ImageUtil.b64(f) } }.awaitAll().filter { it.isNotEmpty() }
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
