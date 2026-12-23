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
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Phone ki sabse achhi Hindi awaaz chunta hai. Hindi voice na ho to chup rehta hai. */
class Speaker(ctx: Context) {
    private var tts: TextToSpeech? = null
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

    fun speak(text: String) {
        if (hindiReady && text.isNotBlank()) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pd")
    }

    fun stop() {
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
