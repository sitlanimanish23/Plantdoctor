package com.stwstudio.plantdoctor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import java.io.File

fun Protocol.toFinal() = DiagFinal(title, "medium", steps, buy, recheckDays, "", "", speech)

@Composable
fun SaveRow(plant: Plant?, fin: DiagFinal, saved: Boolean, onSave: () -> Unit) {
    if (fin.recheckDays <= 0) return
    if (saved) {
        Txt("Note ho gaya. " + fin.recheckDays + " din baad yaad dilaunga.", 14, color = PD.lime)
    } else if (plant != null) {
        GlowButton(fin.recheckDays.toString() + " din baad yaad dilana", Modifier.fillMaxWidth(), Icons.Filled.Add) { onSave() }
    } else {
        Txt("Upar se paudha chuno to follow-up yaad dila sakta hoon.", 13, color = PD.muted)
    }
}

// ---------- doctor ----------

@Composable
fun DoctorScreen(nav: NavController, plantId: String?, followup: Boolean, symptomId: String?) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sel by remember { mutableStateOf(plantId) }
    val plant = Services.store.get(sel)
    val openNote = plant?.notes?.lastOrNull { it.open }
    val isFollow = followup && openNote != null

    var sym by remember { mutableStateOf(Protos.symptom(symptomId)) }
    var node by remember { mutableStateOf<Node?>(Protos.symptom(symptomId)?.tree) }
    val trail = remember { mutableStateListOf<String>() }
    var showPhoto by remember { mutableStateOf(false) }

    val photos = remember { mutableStateListOf<File>() }
    var d1 by remember { mutableStateOf<Op<Diag>>(Op.Idle) }
    var qs by remember { mutableStateOf<List<Question>>(emptyList()) }
    var looks by remember { mutableStateOf("") }
    val answers = remember { mutableStateMapOf<Int, String>() }
    var d2 by remember { mutableStateOf<Op<Diag>>(Op.Idle) }
    var fu by remember { mutableStateOf<Op<FollowUp>>(Op.Idle) }
    var savedKey by remember { mutableStateOf("") }

    val onPhoto: (File) -> Unit = { f ->
        if (photos.size < 2) {
            photos.add(f)
            d1 = Op.Idle; d2 = Op.Idle; fu = Op.Idle
            qs = emptyList()
            answers.clear()
        }
    }
    val shoot = rememberCamera(onPhoto)
    val pick = rememberGallery(onPhoto)
    DisposableEffect(Unit) { onDispose { photos.forEach { it.delete() } } }
    LaunchedEffect(node) {
        val nd = node
        if (nd is Node.R && Services.settings.voiceOn) Services.speaker.speak(nd.p.speech)
    }

    val sy = sym
    val hint = if (sy == null) "" else sy.label + (if (trail.isEmpty()) "" else ": " + trail.joinToString(", "))

    fun resetTree() {
        sym = null
        node = null
        trail.clear()
        showPhoto = false
        savedKey = ""
    }

    fun runAi() {
        val files = photos.toList()
        val qa = if (qs.isEmpty()) emptyList<Pair<String, String>>() else qs.mapIndexed { i, q -> q.q to (answers[i] ?: "pata nahi") }
        scope.launch {
            val second = qa.isNotEmpty()
            if (second) d2 = Op.Loading else d1 = Op.Loading
            val r = runOp { Services.brain.diagnose(encodePhotos(files), plant, hint, qa) }
            if (second) d2 = r else d1 = r
            if (r is Op.Done) {
                if (r.v.questions.isNotEmpty()) {
                    qs = r.v.questions
                    looks = r.v.looksLike
                } else if (Services.settings.voiceOn) {
                    Services.speaker.speak(r.v.fin?.speech ?: "")
                }
            }
        }
    }

    fun runFollow() {
        val files = photos.toList()
        val p = plant ?: return
        val note = openNote ?: return
        scope.launch {
            fu = Op.Loading
            val days = ((System.currentTimeMillis() - note.savedAt) / 86_400_000L).toInt()
            val r = runOp { Services.brain.followUp(encodePhotos(files), p, note, days) }
            fu = r
            if (r is Op.Done) {
                val v = r.v
                val better = v.status == "better"
                val nextDays = if (v.recheckDays > 0) v.recheckDays else 3
                val updated = p.notes.map {
                    if (it.savedAt == note.savedAt) it.copy(open = !better, recheckDays = nextDays, outcome = v.status) else it
                }
                Services.store.update(p.copy(notes = updated))
                if (better) cancelFollowUp(ctx, p.id) else scheduleFollowUp(ctx, p.id, p.hindi, nextDays)
                if (Services.settings.voiceOn) Services.speaker.speak(v.speech.ifBlank { v.message })
            }
        }
    }

    fun saveNote(f: DiagFinal, key: String) {
        val p = plant ?: return
        val n = PlantNote(
            f.problem, f.steps.joinToString("; ") { it.text },
            System.currentTimeMillis(), f.recheckDays, f.recheckDays > 0
        )
        Services.store.update(p.copy(notes = (p.notes + n).takeLast(10)))
        if (f.recheckDays > 0) scheduleFollowUp(ctx, p.id, p.hindi, f.recheckDays)
        savedKey = key
    }

    Page(if (isFollow) "Phir se dekhte hain" else "Doctor", { nav.popBackStack() }) {
        val d1v = d1
        val d2v = d2
        val fuv = fu
        val nd = node
        val working = d1v is Op.Loading || d2v is Op.Loading || fuv is Op.Loading
        val err = (d1v as? Op.Fail)?.msg ?: (d2v as? Op.Fail)?.msg ?: (fuv as? Op.Fail)?.msg
        val aiFin = (d2v as? Op.Done)?.v?.fin ?: (d1v as? Op.Done)?.v?.fin
        val fol = (fuv as? Op.Done)?.v

        if (isFollow && openNote != null && plant != null) {
            Glass(Modifier.fillMaxWidth()) {
                Txt(plant.hindi, 24, FontWeight.Bold, serif = true)
                Spacer(Modifier.height(6.dp))
                Txt("Samasya: " + openNote.problem, 14, color = PD.muted)
                Spacer(Modifier.height(4.dp))
                Txt("Ilaaj: " + openNote.remedy, 14, color = PD.muted)
            }
            Spacer(Modifier.height(16.dp))
        }

        if (!isFollow && Services.store.plants.isNotEmpty()) {
            PlantPicker(sel) { sel = it }
            Spacer(Modifier.height(16.dp))
        }

        if (err != null) ErrorNote(err)

        // --- A: turant jawab (offline decision tree) ---
        if (!isFollow) {
            when (nd) {
                null -> {
                    Txt("Seedha batao kya dikha", 17, FontWeight.Bold)
                    Txt("Turant jawab, net ke bina.", 12, color = PD.muted)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Protos.symptoms.forEach { x -> Pill(x.label, false) { sym = x; node = x.tree; trail.clear() } }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                is Node.Q -> {
                    Glass(Modifier.fillMaxWidth(), corner = 28.dp) {
                        if (sy != null) Txt(sy.label, 13, color = PD.lime)
                        Spacer(Modifier.height(4.dp))
                        Txt(nd.q, 20, FontWeight.Bold, serif = true)
                        Spacer(Modifier.height(12.dp))
                        nd.opts.forEach { (label, next) ->
                            Pill(label, false) { trail.add(label); node = next }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SoftButton("Shuru se") { resetTree() }
                    Spacer(Modifier.height(20.dp))
                }
                is Node.R -> {
                    val fin = nd.p.toFinal()
                    Appear { FinalCard(fin, "Aapke bataye lakshan se (turant)") }
                    Spacer(Modifier.height(14.dp))
                    SaveRow(plant, fin, savedKey == "local") { saveNote(fin, "local") }
                    Spacer(Modifier.height(10.dp))
                    if (!showPhoto && photos.isEmpty()) {
                        SoftButton("Photo se pakka karo", Modifier.fillMaxWidth()) { showPhoto = true }
                        Spacer(Modifier.height(10.dp))
                    }
                    SoftButton("Doosra lakshan", Modifier.fillMaxWidth()) { resetTree() }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        // --- B: photo se AI ---
        if (isFollow || nd == null || showPhoto || photos.isNotEmpty()) {
            val labels = listOf(
                if (isFollow) "Ab ki saaf photo" else "Samasya wale hisse ki close-up",
                "Poora paudha (optional, behtar jawab ke liye)"
            )
            if (photos.size < 2 && !working && aiFin == null && fol == null) {
                Glass(Modifier.fillMaxWidth()) {
                    Txt("Photo " + (photos.size + 1), 13, color = PD.lime)
                    Txt(labels[photos.size], 18, FontWeight.Bold, serif = true)
                    Spacer(Modifier.height(4.dp))
                    Txt("Achhi roshni mein, paas se, dhundhli nahi.", 13, color = PD.muted)
                }
                Spacer(Modifier.height(12.dp))
            }
            if (photos.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { photos.forEach { Thumb(it, 90.dp) } }
                photos.forEach { PhotoWarn(it) }
                Spacer(Modifier.height(12.dp))
            }
            if (!working) {
                if (photos.size < 2 && aiFin == null && fol == null) {
                    GlowButton("Photo lo", Modifier.fillMaxWidth(), Icons.Filled.CameraAlt) { shoot() }
                    Spacer(Modifier.height(8.dp))
                    SoftButton("Gallery se lo", Modifier.fillMaxWidth()) { pick() }
                    Spacer(Modifier.height(10.dp))
                }
                if (photos.isNotEmpty() && aiFin == null && fol == null && qs.isEmpty()) {
                    if (isFollow) {
                        GlowButton("Dekho, sudhra ya nahi", Modifier.fillMaxWidth(), Icons.Filled.Search) { runFollow() }
                    } else {
                        GlowButton("AI se check karo", Modifier.fillMaxWidth(), Icons.Filled.LocalHospital) { runAi() }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            when {
                working -> Thinking(if (fuv is Op.Loading) "Sudhar dekh raha hoon..." else if (d2v is Op.Loading) "Ilaaj soch raha hoon..." else "Photo dekh raha hoon...")
                fol != null -> {
                    val label = when (fol.status) {
                        "better" -> "Sudhar ho raha hai"
                        "same" -> "Abhi waisa hi hai"
                        "worse" -> "Bigad raha hai"
                        else -> "Photo se pakka nahi pata"
                    }
                    Appear {
                        Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
                            Txt(label, 22, FontWeight.Bold, if (fol.status == "better") PD.lime else PD.amber, serif = true)
                            Spacer(Modifier.height(8.dp))
                            Txt(fol.message, 16)
                            if (fol.steps.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                fol.steps.forEach { StepRow(it); Spacer(Modifier.height(12.dp)) }
                            }
                            Spacer(Modifier.height(4.dp))
                            Txt(
                                if (fol.status == "better") "Note band kar diya. Ab yaad dilane ki zaroorat nahi."
                                else "Agla check " + (if (fol.recheckDays > 0) fol.recheckDays else 3) + " din baad yaad dilaunga.",
                                13, color = PD.muted
                            )
                        }
                    }
                }
                aiFin != null -> {
                    Appear { FinalCard(aiFin, "Photo se AI ne dekha") }
                    Spacer(Modifier.height(14.dp))
                    SaveRow(plant, aiFin, savedKey == "ai") { saveNote(aiFin, "ai") }
                }
                qs.isNotEmpty() -> {
                    Glass(Modifier.fillMaxWidth(), corner = 28.dp) {
                        if (looks.isNotBlank()) {
                            Txt(looks, 15, color = PD.muted)
                            Spacer(Modifier.height(12.dp))
                        }
                        qs.forEachIndexed { i, q ->
                            Txt(q.q, 17, FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                q.options.forEach { o -> Pill(o, answers[i] == o) { answers[i] = o } }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    GlowButton("Ilaaj batao", Modifier.fillMaxWidth(), Icons.Filled.LocalHospital) { runAi() }
                }
                else -> {}
            }
            if (!working && photos.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                SoftButton("Photos hatao, phir se", Modifier.fillMaxWidth()) {
                    photos.forEach { it.delete() }
                    photos.clear()
                    d1 = Op.Idle; d2 = Op.Idle; fu = Op.Idle
                    qs = emptyList()
                    answers.clear()
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------- ask (mic + type, streaming) ----------

data class ChatMsg(val fromUser: Boolean, val text: String)

@Composable
fun Bubble(m: ChatMsg) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
        if (m.fromUser) {
            NeoBox(
                Modifier.widthIn(max = 300.dp), fill = PD.cyan, corner = 18.dp, shadow = 3.dp, border = 2.5.dp,
                pad = PaddingValues(12.dp)
            ) { Txt(m.text, 15, FontWeight.Medium) }
        } else {
            NeoBox(
                Modifier.widthIn(max = 330.dp), fill = Color.White, corner = 18.dp, shadow = 3.dp, border = 2.5.dp,
                pad = PaddingValues(12.dp)
            ) {
                if (m.text.isBlank()) {
                    ShimmerBar(Modifier.width(220.dp))
                    Spacer(Modifier.height(8.dp))
                    ShimmerBar(Modifier.width(150.dp))
                } else {
                    Txt(m.text, 15, FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun AskScreen(nav: NavController, plantId: String?, autostart: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val plant = Services.store.get(plantId)
    val msgs = remember { mutableStateListOf<ChatMsg>() }
    var busy by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val mic = remember { MicController(ctx) }
    val listState = rememberLazyListState()
    DisposableEffect(Unit) { onDispose { mic.stop(); Services.speaker.stop() } }

    val total = msgs.size
    val lastLen = msgs.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(total, lastLen) { if (total > 0) listState.scrollToItem(total - 1) }

    fun send(q: String) {
        val text = q.trim()
        if (text.isBlank() || busy) return
        err = null
        Services.speaker.stop()
        val hist = msgs.filter { it.text.isNotBlank() }.map { (if (it.fromUser) "user" else "model") to it.text }
        msgs.add(ChatMsg(true, text))
        msgs.add(ChatMsg(false, ""))
        val idx = msgs.size - 1
        busy = true
        var spoken = false
        scope.launch {
            val r = runOp {
                Services.brain.askStream(
                    text, plant, hist,
                    { shown -> if (idx < msgs.size) msgs[idx] = ChatMsg(false, shown) },
                    { sp -> if (Services.settings.voiceOn) { spoken = true; Services.speaker.speak(sp) } }
                )
            }
            busy = false
            if (r is Op.Done) {
                msgs[idx] = ChatMsg(false, r.v.text)
                if (!spoken && Services.settings.voiceOn) Services.speaker.speak(r.v.speech.ifBlank { r.v.text })
            } else if (r is Op.Fail) {
                if (idx < msgs.size) msgs.removeAt(idx)
                err = r.msg
            }
        }
    }

    fun startMic() {
        err = null
        Services.speaker.stop()
        mic.start(done = { send(it) }, fail = { err = it })
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { startMic() } else { err = "Mic ki permission do." }
    }

    fun tapMic() {
        if (mic.listening) { mic.stop(); return }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startMic()
        else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(Unit) { if (autostart) tapMic() }

    val suggestions = listOf(
        "Is paudhe ko khaad ki kami hai, kya daalun?",
        "NPK ya DAP kab dena chahiye?",
        "Offer mein bone meal mili, kis paudhe mein daalun?",
        "Kitni dhoop chahiye?"
    )

    Aurora {
        Column(Modifier.fillMaxSize()) {
            TopBar("Poochho", { nav.popBackStack() }) {
                if (plant != null) {
                    Pill(plant.label(), true) {}
                    Spacer(Modifier.width(8.dp))
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (msgs.isEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Txt("Mic dabao aur bolo, ya likho.", 16, color = PD.muted)
                            suggestions.forEach { x -> Pill(x, false) { send(x) } }
                        }
                    }
                }
                items(msgs) { m -> Bubble(m) }
                val e = err
                if (e != null) item { Txt(e, 14, color = PD.danger) }
            }
            if (mic.listening) {
                Txt(
                    if (mic.partial.isBlank()) "Sun raha hoon..." else mic.partial, 15, color = PD.lime,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
                )
            }
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PdField(typed, { typed = it }, "Yahan likho...", Modifier.weight(1f), onSend = { send(typed); typed = "" })
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = { send(typed); typed = "" }) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Bhejo", tint = PD.lime)
                }
                MicOrb(listening = mic.listening, orb = 56.dp) { tapMic() }
                Spacer(Modifier.width(6.dp))
            }
        }
    }
}
