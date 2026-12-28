package com.stwstudio.plantdoctor

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Premium: Gemini ki natural awaaz. Fail ho to phone ki Hindi awaaz. */
class Speaker(ctx: Context) {
    private var tts: TextToSpeech? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var track: AudioTrack? = null
    var hindiReady by mutableStateOf(false)
        private set

    init {
        tts = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val t = tts
                val r = t?.setLanguage(Locale("hi", "IN"))
                hindiReady = r != null && r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                if (hindiReady && t != null) {
                    try {
                        val best = t.voices
                            ?.filter { it.locale.language == "hi" && it.features?.contains("notInstalled") != true }
                            ?.maxByOrNull { it.quality }
                        if (best != null) t.voice = best
                    } catch (e: Exception) {
                        // default voice hi chalegi
                    }
                    t.setSpeechRate(0.95f)
                }
            }
        }
    }

    private fun sys(text: String) {
        val en = Services.settings.lang == "English"
        val r = tts?.setLanguage(if (en) Locale("en", "IN") else Locale("hi", "IN"))
        val ok = r != null && r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        if (ok) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pd")
    }

    fun speak(text: String) {
        stop()
        if (text.isBlank()) return
        val s = Services.settings
        if (!(s.premiumVoice && s.apiKey.isNotBlank())) {
            sys(text)
            return
        }
        job = scope.launch {
            try {
                val (pcm, rate) = Services.brain.tts(text)
                play(pcm, rate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.add("W", "Premium awaaz fail: " + (e.message ?: e.toString()))
                sys(text)
            }
        }
    }

    /** Shuru mein halka fade-in, aakhir mein fade-out + thodi khaamoshi: click/pop nahi aayega. */
    private fun polish(pcm: ByteArray, rate: Int): ByteArray {
        val n = pcm.size / 2
        val pad = (rate * 0.15).toInt()
        val out = ByteArray((n + pad) * 2)
        val ib = java.nio.ByteBuffer.wrap(pcm).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val ob = java.nio.ByteBuffer.wrap(out).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val fin = maxOf(1, (rate * 0.008).toInt())
        val fout = maxOf(1, (rate * 0.06).toInt())
        for (i in 0 until n) {
            var g = 1.0
            if (i < fin) g = i.toDouble() / fin
            val rem = n - 1 - i
            if (rem < fout) g = minOf(g, rem.toDouble() / fout)
            ob.putShort(i * 2, (ib.getShort(i * 2) * g).toInt().toShort())
        }
        return out
    }

    private suspend fun play(raw: ByteArray, rate: Int) = withContext(Dispatchers.IO) {
        val pcm = polish(raw, rate)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(pcm, 0, pcm.size)
        track = t
        t.play()
    }

    fun stop() {
        job?.cancel()
        job = null
        try {
            track?.stop()
            track?.release()
        } catch (e: Exception) {
            // ignore
        }
        track = null
        tts?.stop()
    }
}

/** Mic se bolna: Android ka apna speech recognizer, Hindi (hi-IN). */
class MicController(private val ctx: Context) {
    var listening by mutableStateOf(false)
        private set
    var partial by mutableStateOf("")
        private set
    private var rec: SpeechRecognizer? = null

    fun start(done: (String) -> Unit, fail: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            fail("Is phone mein voice recognition nahi mila. Likh kar poochho.")
            return
        }
        stop()
        partial = ""
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        rec = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                fail(
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Kuch sunai nahi diya. Phir bolo."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Net check karo."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic ki permission do."
                        else -> "Mic mein dikkat (" + error + ")."
                    }
                )
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t.isNullOrBlank()) fail("Kuch sunai nahi diya. Phir bolo.") else done(t)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        r.startListening(i)
    }

    fun stop() {
        rec?.destroy()
        rec = null
        listening = false
    }
}

object Notifier {
    private const val CHANNEL = "followup"

    fun followUp(ctx: Context, plantId: String, name: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Plant follow-up", NotificationManager.IMPORTANCE_DEFAULT))
        val intent = Intent(ctx, MainActivity::class.java).apply {
            putExtra("plantId", plantId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, plantId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_leaf)
            .setContentTitle("Plant Doctor")
            .setContentText(name + " ko dobara dikhao. Theek hua?")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(plantId.hashCode(), n)
    }
}

class FollowUpWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("plantId") ?: return Result.success()
        val name = inputData.getString("name") ?: "Paudha"
        Notifier.followUp(applicationContext, id, name)
        return Result.success()
    }
}

fun scheduleFollowUp(ctx: Context, plantId: String, name: String, days: Int) {
    val req = OneTimeWorkRequestBuilder<FollowUpWorker>()
        .setInitialDelay(days.toLong(), TimeUnit.DAYS)
        .setInputData(workDataOf("plantId" to plantId, "name" to name))
        .build()
    WorkManager.getInstance(ctx.applicationContext)
        .enqueueUniqueWork("followup_" + plantId, ExistingWorkPolicy.REPLACE, req)
}

fun cancelFollowUp(ctx: Context, plantId: String) {
    WorkManager.getInstance(ctx.applicationContext).cancelUniqueWork("followup_" + plantId)
}
