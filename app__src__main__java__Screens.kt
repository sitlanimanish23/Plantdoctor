package com.stwstudio.plantdoctor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.UUID

// ---------- common bits ----------

@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)?,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Aurora {
        Column(Modifier.fillMaxSize()) {
            TopBar(title, onBack, trailing)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                content = content
            )
        }
    }
}

@Composable
fun IconBadge(icon: ImageVector, size: Dp = 52.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(PD.lime, PD.emerald))),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = PD.ink, modifier = Modifier.size(size * 0.5f)) }
}

@Composable
fun Thumb(file: File, size: Dp = 84.dp) {
    val img = remember(file) { ImageUtil.loadScaled(file, 400)?.asImageBitmap() }
    if (img != null) {
        Image(
            img, contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(18.dp)),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun PdField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    onSend: (() -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        placeholder = { Txt(hint, 15, color = PD.muted) },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(imeAction = if (onSend != null) ImeAction.Send else ImeAction.Default),
        keyboardActions = KeyboardActions(onSend = { onSend?.invoke() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White.copy(alpha = 0.09f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = PD.text,
            unfocusedTextColor = PD.text,
            cursorColor = PD.lime
        )
    )
}

@Composable
fun StepRow(s: Step) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            if (s.strong) Icons.Filled.CheckCircle else Icons.Filled.Info,
            contentDescription = null,
            tint = if (s.strong) PD.lime else PD.amber,
            modifier = Modifier.size(22.dp).padding(top = 2.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Txt(s.text, 16)
            Txt(
                if (s.strong) "Pakka asar karta hai" else "Thodi madad karta hai", 12,
                color = if (s.strong) PD.lime else PD.amber
            )
        }
    }
}

@Composable
fun ErrorNote(msg: String) {
    Glass(Modifier.fillMaxWidth(), corner = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = PD.danger)
            Spacer(Modifier.width(10.dp))
            Txt(msg, 14, color = PD.danger)
        }
    }
    Spacer(Modifier.height(12.dp))
}

// ---------- home ----------

@Composable
fun HomeScreen(nav: NavController) {
    val plants = Services.store.plants
    val noKey = Services.settings.apiKey.isBlank()
    Aurora {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(R.drawable.app_logo), contentDescription = null,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(percent = 20))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("Plant Doctor", 22, FontWeight.ExtraBold, serif = true)
                    Txt("by STW Studio", 12, color = PD.muted)
                }
                IconButton(onClick = { nav.navigate("settings") }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = PD.muted)
                }
            }
            Spacer(Modifier.height(26.dp))
            Txt("Aaj kaunsa paudha dekhein?", 30, FontWeight.Bold, serif = true)
            Spacer(Modifier.height(18.dp))

            if (noKey) {
                Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("settings") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = PD.amber)
                        Spacer(Modifier.width(12.dp))
                        Txt("Pehle Settings mein free Gemini key daalo. Uske bina pehchan nahi chalegi.", 14, color = PD.amber)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("scan") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Filled.CameraAlt)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Txt("Paudha pehchano", 19, FontWeight.Bold)
                        Txt("2 photo lo. Naam aur roshni pata chalegi.", 13, color = PD.muted)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("doctor") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Filled.LocalHospital)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Txt("Doctor", 19, FontWeight.Bold)
                        Txt("Patte peele, tips brown? Photo lo, ilaaj lo.", 13, color = PD.muted)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("ask?autostart=true") }, corner = 34.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Txt("Bol kar poochho", 21, FontWeight.Bold, serif = true)
                        Spacer(Modifier.height(4.dp))
                        Txt("\"Money plant ki tips peeli pad rahi hain\"", 13, color = PD.muted)
                    }
                    MicOrb(listening = false, orb = 72.dp) { nav.navigate("ask?autostart=true") }
                }
            }
            Spacer(Modifier.height(14.dp))
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("plants") }, corner = 22.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Grass, contentDescription = null, tint = PD.lime)
                    Spacer(Modifier.width(12.dp))
                    Txt("Mere paudhe", 17, FontWeight.Medium, modifier = Modifier.weight(1f))
                    Txt(plants.size.toString(), 17, FontWeight.Bold, PD.lime)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------- scan ----------

@Composable
fun InfoCard(info: PlantInfo) {
    Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
        if (!info.ok || info.hindi.isBlank()) {
            Txt("Pakka nahi pata", 24, FontWeight.Bold, PD.amber, serif = true)
            Spacer(Modifier.height(8.dp))
            Txt(info.note.ifBlank { "Patti ki saaf photo lo, achhi roshni mein." }, 15, color = PD.muted)
        } else {
            Txt(info.hindi, 36, FontWeight.ExtraBold, serif = true)
            val sci = if (info.scientific.isNotBlank()) "  |  " + info.scientific else ""
            Txt(info.english + sci, 15, color = PD.muted)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.WbSunny, contentDescription = null, tint = PD.amber)
                Spacer(Modifier.width(10.dp))
                Txt(info.light, 16, modifier = Modifier.weight(1f))
            }
            if (info.confidence == "low") {
                Spacer(Modifier.height(10.dp))
                Txt("Yeh andaza hai, pakka nahi. Doosri photo se phir check karo.", 13, color = PD.amber)
            } else if (info.confidence == "medium") {
                Spacer(Modifier.height(10.dp))
                Txt("Zyada chance yahi hai.", 13, color = PD.muted)
            }
            if (info.note.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Txt(info.note, 13, color = PD.muted)
            }
        }
    }
}

@Composable
fun ScanScreen(nav: NavController) {
    val scope = rememberCoroutineScope()
    val photos = remember { mutableStateListOf<File>() }
    var state by remember { mutableStateOf<Op<PlantInfo>>(Op.Idle) }
    val shoot = rememberCamera { if (photos.size < 3) photos.add(it) }
    DisposableEffect(Unit) { onDispose { photos.forEach { it.delete() } } }
    val labels = listOf("Patti ki saaf close-up", "Poora paudha", "Phool (agar hai)")

    fun identify() {
        val files = photos.toList()
        scope.launch {
            state = Op.Loading
            val r = runOp { Services.brain.identify(encodePhotos(files)) }
            state = r
            if (r is Op.Done && Services.settings.voiceOn) Services.speaker.speak(r.v.speech)
        }
    }

    Page("Paudha pehchano", { nav.popBackStack() }) {
        when (val s = state) {
            is Op.Loading -> Thinking("Pehchaan raha hoon...")
            is Op.Done -> {
                InfoCard(s.v)
                Spacer(Modifier.height(16.dp))
                if (s.v.ok && s.v.hindi.isNotBlank()) {
                    GlowButton("Mere paudhon mein save karo", Modifier.fillMaxWidth(), Icons.Filled.Add) {
                        val p = Plant(UUID.randomUUID().toString(), s.v.hindi, s.v.english, s.v.light)
                        Services.store.add(p)
                        nav.navigate("plant/" + p.id) { popUpTo("home") }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                SoftButton("Phir se pehchano", Modifier.fillMaxWidth()) { photos.forEach { it.delete() }; photos.clear(); state = Op.Idle }
            }
            else -> {
                if (s is Op.Fail) ErrorNote(s.msg)
                if (photos.size < 3) {
                    Glass(Modifier.fillMaxWidth()) {
                        Txt("Photo " + (photos.size + 1), 13, color = PD.lime)
                        Txt(labels[photos.size], 20, FontWeight.Bold, serif = true)
                        Spacer(Modifier.height(4.dp))
                        Txt(
                            if (photos.size < 2) "Achhi roshni mein, paas se, dhundhli nahi." else "Optional. Phool nahi hai to seedha Pehchano dabao.",
                            13, color = PD.muted
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
                if (photos.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { photos.forEach { Thumb(it) } }
                    Spacer(Modifier.height(16.dp))
                }
                if (photos.size < 3) {
                    GlowButton("Photo lo", Modifier.fillMaxWidth(), Icons.Filled.CameraAlt) { shoot() }
                    Spacer(Modifier.height(12.dp))
                }
                if (photos.size >= 2) {
                    GlowButton("Pehchano", Modifier.fillMaxWidth(), Icons.Filled.Search) { identify() }
                    Spacer(Modifier.height(12.dp))
                }
                if (photos.isNotEmpty()) {
                    SoftButton("Photos hatao", Modifier.fillMaxWidth()) { photos.forEach { it.delete() }; photos.clear() }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------- doctor ----------

@Composable
fun FinalCard(f: DiagFinal) {
    Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
        Txt(f.problem, 21, FontWeight.Bold, serif = true)
        if (f.confidence == "low") {
            Spacer(Modifier.height(6.dp))
            Txt("Pakka nahi hai, andaza hai.", 13, color = PD.amber)
        }
        Spacer(Modifier.height(14.dp))
        f.steps.forEach { StepRow(it); Spacer(Modifier.height(12.dp)) }
        if (f.buy.isNotBlank()) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = PD.amber, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Txt("Dukaan se: " + f.buy, 15, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
        if (f.unsure.isNotBlank()) Txt("Check karo: " + f.unsure, 14, color = PD.muted)
    }
}

@Composable
fun DoctorScreen(nav: NavController, plantId: String?, followup: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sel by remember { mutableStateOf(plantId) }
    val plant = Services.store.get(sel)
    val openNote = plant?.notes?.lastOrNull { it.open }
    val isFollow = followup && openNote != null
    var photo by remember { mutableStateOf<File?>(null) }
    var s1 by remember { mutableStateOf<Op<DiagStart>>(Op.Idle) }
    var start by remember { mutableStateOf<DiagStart?>(null) }
    val answers = remember { mutableStateMapOf<Int, String>() }
    var s2 by remember { mutableStateOf<Op<DiagFinal>>(Op.Idle) }
    var fu by remember { mutableStateOf<Op<FollowUp>>(Op.Idle) }
    var saved by remember { mutableStateOf(false) }
    val shoot = rememberCamera {
        photo?.delete()
        photo = it
        s1 = Op.Idle; s2 = Op.Idle; fu = Op.Idle
        start = null; saved = false
        answers.clear()
    }
    DisposableEffect(Unit) { onDispose { photo?.delete() } }

    fun runFinal() {
        val f = photo ?: return
        scope.launch {
            s2 = Op.Loading
            val qa = (start?.questions ?: emptyList()).mapIndexed { i, q -> q.q to (answers[i] ?: "pata nahi") }
            val r = runOp { Services.brain.diagnoseFinal(encodePhotos(listOf(f)).first(), plant, start?.looksLike ?: "", qa) }
            s2 = r
            if (r is Op.Done && Services.settings.voiceOn) Services.speaker.speak(r.v.speech)
        }
    }

    fun runStart() {
        val f = photo ?: return
        scope.launch {
            s1 = Op.Loading
            val r = runOp { Services.brain.diagnoseStart(encodePhotos(listOf(f)).first(), plant) }
            s1 = r
            if (r is Op.Done) {
                start = r.v
                if (r.v.questions.isEmpty()) runFinal()
            }
        }
    }

    fun runFollow() {
        val f = photo ?: return
        val p = plant ?: return
        val note = openNote ?: return
        scope.launch {
            fu = Op.Loading
            val days = ((System.currentTimeMillis() - note.savedAt) / 86_400_000L).toInt()
            val r = runOp { Services.brain.followUp(encodePhotos(listOf(f)).first(), p, note, days) }
            fu = r
            if (r is Op.Done) {
                val v = r.v
                val better = v.status == "better"
                val nextDays = if (v.recheckDays > 0) v.recheckDays else 3
                val updated = p.notes.map {
                    if (it.savedAt == note.savedAt) it.copy(open = !better, recheckDays = nextDays) else it
                }
                Services.store.update(p.copy(notes = updated))
                if (better) cancelFollowUp(ctx, p.id) else scheduleFollowUp(ctx, p.id, p.hindi, nextDays)
                if (Services.settings.voiceOn) Services.speaker.speak(v.speech.ifBlank { v.message })
            }
        }
    }

    fun saveNote(f: DiagFinal) {
        val p = plant ?: return
        val n = PlantNote(
            f.problem, f.steps.joinToString("; ") { it.text },
            System.currentTimeMillis(), f.recheckDays, f.recheckDays > 0
        )
        Services.store.update(p.copy(notes = (p.notes + n).takeLast(10)))
        if (f.recheckDays > 0) scheduleFollowUp(ctx, p.id, p.hindi, f.recheckDays)
        saved = true
    }

    Page(if (isFollow) "Phir se dekhte hain" else "Doctor", { nav.popBackStack() }) {
        val s1v = s1
        val s2v = s2
        val fuv = fu
        val ph = photo
        val st = start
        val working = s1v is Op.Loading || s2v is Op.Loading || fuv is Op.Loading
        val err = (s1v as? Op.Fail)?.msg ?: (s2v as? Op.Fail)?.msg ?: (fuv as? Op.Fail)?.msg
        val fresh = s1v is Op.Idle && s2v is Op.Idle && fuv is Op.Idle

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

        if (!isFollow && fresh && Services.store.plants.isNotEmpty()) {
            Txt("Kaun sa paudha?", 15, color = PD.muted)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Naya / pata nahi", sel == null) { sel = null }
                Services.store.plants.forEach { p -> Pill(p.hindi, sel == p.id) { sel = p.id } }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (err != null) ErrorNote(err)

        if (ph == null) {
            Glass(Modifier.fillMaxWidth()) {
                Txt(if (isFollow) "Ab ki saaf photo lo" else "Samasya wale hisse ki photo", 20, FontWeight.Bold, serif = true)
                Spacer(Modifier.height(4.dp))
                Txt("Achhi roshni mein, paas se. Patti ya tana jahan dikkat hai.", 13, color = PD.muted)
            }
            Spacer(Modifier.height(16.dp))
            GlowButton("Photo lo", Modifier.fillMaxWidth(), Icons.Filled.CameraAlt) { shoot() }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumb(ph, 96.dp)
                Spacer(Modifier.width(14.dp))
                if (!working) SoftButton("Dobara photo lo") { shoot() }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (ph != null) {
            val fin = (s2v as? Op.Done)?.v
            val fol = (fuv as? Op.Done)?.v
            when {
                working -> Thinking(if (s1v is Op.Loading) "Photo dekh raha hoon..." else "Ilaaj soch raha hoon...")
                fol != null -> {
                    val label = when (fol.status) {
                        "better" -> "Sudhar ho raha hai"
                        "same" -> "Abhi waisa hi hai"
                        "worse" -> "Bigad raha hai"
                        else -> "Photo se pakka nahi pata"
                    }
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
                fin != null -> {
                    FinalCard(fin)
                    Spacer(Modifier.height(16.dp))
                    if (plant != null && fin.recheckDays > 0 && !saved) {
                        GlowButton(
                            fin.recheckDays.toString() + " din baad yaad dilana", Modifier.fillMaxWidth(), Icons.Filled.Add
                        ) { saveNote(fin) }
                    } else if (saved) {
                        Txt("Note ho gaya. " + fin.recheckDays + " din baad yaad dilaunga.", 14, color = PD.lime)
                    } else if (plant == null && fin.recheckDays > 0) {
                        Txt("Upar se paudha chuno to follow-up yaad dila sakta hoon.", 13, color = PD.muted)
                    }
                }
                st != null && st.questions.isNotEmpty() -> {
                    Glass(Modifier.fillMaxWidth(), corner = 28.dp) {
                        if (st.looksLike.isNotBlank()) {
                            Txt(st.looksLike, 15, color = PD.muted)
                            Spacer(Modifier.height(12.dp))
                        }
                        st.questions.forEachIndexed { i, q ->
                            Txt(q.q, 17, FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                q.options.forEach { o -> Pill(o, answers[i] == o) { answers[i] = o } }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    GlowButton("Ilaaj batao", Modifier.fillMaxWidth(), Icons.Filled.LocalHospital) { runFinal() }
                }
                else -> {
                    if (isFollow) {
                        GlowButton("Dekho, sudhra ya nahi", Modifier.fillMaxWidth(), Icons.Filled.Search) { runFollow() }
                    } else {
                        GlowButton("Check karo", Modifier.fillMaxWidth(), Icons.Filled.LocalHospital) { runStart() }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------- ask (mic + type) ----------

data class ChatMsg(val fromUser: Boolean, val text: String)

@Composable
fun Bubble(m: ChatMsg) {
    val shape = RoundedCornerShape(22.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
        if (m.fromUser) {
            Box(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(PD.lime, PD.emerald)))
                    .padding(14.dp)
            ) { Txt(m.text, 16, color = PD.ink) }
        } else {
            Glass(Modifier.widthIn(max = 330.dp), corner = 22.dp) { Txt(m.text, 16) }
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

    val total = msgs.size + (if (busy) 1 else 0)
    LaunchedEffect(total) { if (total > 0) listState.animateScrollToItem(total - 1) }

    fun send(q: String) {
        val text = q.trim()
        if (text.isBlank() || busy) return
        err = null
        Services.speaker.stop()
        val hist = msgs.map { (if (it.fromUser) "user" else "model") to it.text }
        msgs.add(ChatMsg(true, text))
        busy = true
        scope.launch {
            val r = runOp { Services.brain.ask(text, plant, hist) }
            busy = false
            if (r is Op.Done) {
                msgs.add(ChatMsg(false, r.v.text))
                if (Services.settings.voiceOn) Services.speaker.speak(r.v.speech.ifBlank { r.v.text })
            } else if (r is Op.Fail) {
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
        "Patte ki tips brown ho rahi hain",
        "Kitni dhoop chahiye?"
    )

    Aurora {
        Column(Modifier.fillMaxSize()) {
            TopBar("Poochho", { nav.popBackStack() }) {
                if (plant != null) { Pill(plant.hindi, true) {}; Spacer(Modifier.width(8.dp)) }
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
                            suggestions.forEach { s -> Pill(s, false) { send(s) } }
                        }
                    }
                }
                items(msgs) { m -> Bubble(m) }
                if (busy) item { Thinking("Soch raha hoon...") }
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

// ---------- plants ----------

@Composable
fun PlantsScreen(nav: NavController) {
    val scope = rememberCoroutineScope()
    val plants = Services.store.plants
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var st by remember { mutableStateOf<Op<PlantInfo>>(Op.Idle) }

    fun find() {
        val n = name.trim()
        if (n.isBlank()) return
        scope.launch {
            st = Op.Loading
            st = runOp { Services.brain.addByName(n) }
        }
    }

    Page("Mere paudhe (" + plants.size + ")", { nav.popBackStack() }) {
        if (!adding) {
            GlowButton("Naya paudha jodo", Modifier.fillMaxWidth(), Icons.Filled.Add) { adding = true }
        } else {
            Glass(Modifier.fillMaxWidth()) {
                Txt("Paudhe ka naam likho", 17, FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                PdField(name, { name = it }, "Jaise: Mogra, Money plant", Modifier.fillMaxWidth(), onSend = { find() })
                Spacer(Modifier.height(12.dp))
                when (val s = st) {
                    is Op.Loading -> Thinking("Dhoondh raha hoon...")
                    is Op.Done -> {
                        InfoCard(s.v)
                        Spacer(Modifier.height(12.dp))
                        if (s.v.ok && s.v.hindi.isNotBlank()) {
                            GlowButton("Save karo", Modifier.fillMaxWidth(), Icons.Filled.Add) {
                                Services.store.add(Plant(UUID.randomUUID().toString(), s.v.hindi, s.v.english, s.v.light))
                                adding = false; name = ""; st = Op.Idle
                            }
                        }
                    }
                    is Op.Fail -> Txt(s.msg, 14, color = PD.danger)
                    else -> {}
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlowButton("Dhundho", icon = Icons.Filled.Search) { find() }
                    SoftButton("Band karo") { adding = false; name = ""; st = Op.Idle }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (plants.isEmpty()) {
            Spacer(Modifier.height(24.dp))
            Txt("Abhi koi paudha nahi. Scan karo ya naam se jodo.", 15, color = PD.muted)
        }
        plants.forEach { p ->
            Spacer(Modifier.height(12.dp))
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("plant/" + p.id) }, corner = 24.dp) {
                Txt(p.hindi, 22, FontWeight.Bold, serif = true)
                Txt(p.english, 14, color = PD.muted)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.WbSunny, contentDescription = null, tint = PD.amber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Txt(p.light, 13, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun PlantDetailScreen(nav: NavController, id: String) {
    val ctx = LocalContext.current
    val plant = Services.store.get(id)
    if (plant == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    val month = remember { Calendar.getInstance().get(Calendar.MONTH) + 1 }
    var fertBusy by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(id, month) {
        val p = Services.store.get(id) ?: return@LaunchedEffect
        if (p.fertMonth != month && Services.settings.apiKey.isNotBlank()) {
            fertBusy = true
            val r = runOp { Services.brain.fertLine(p) }
            fertBusy = false
            if (r is Op.Done && r.v.isNotBlank()) {
                Services.store.get(id)?.let { Services.store.update(it.copy(fert = r.v, fertMonth = month)) }
            }
        }
    }

    val openNote = plant.notes.lastOrNull { it.open }

    Page(plant.hindi, { nav.popBackStack() }) {
        Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
            Txt(plant.hindi, 38, FontWeight.ExtraBold, serif = true)
            Txt(plant.english, 16, color = PD.muted)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.WbSunny, contentDescription = null, tint = PD.amber)
                Spacer(Modifier.width(10.dp))
                Txt(plant.light, 16, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 24.dp) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Grass, contentDescription = null, tint = PD.lime)
                Spacer(Modifier.width(10.dp))
                Txt(
                    when {
                        fertBusy -> "Khaad ki salah soch raha hoon..."
                        plant.fert.isNotBlank() -> plant.fert
                        Services.settings.apiKey.isBlank() -> "Key daalo to khaad ki salah milegi."
                        else -> "Khaad ki salah abhi nahi aayi."
                    },
                    16, modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlowButton("Doctor", Modifier.weight(1f), Icons.Filled.LocalHospital) { nav.navigate("doctor?plantId=" + plant.id) }
            GlowButton("Poochho", Modifier.weight(1f), Icons.Filled.Mic) { nav.navigate("ask?plantId=" + plant.id) }
        }

        if (openNote != null) {
            Spacer(Modifier.height(16.dp))
            val days = ((System.currentTimeMillis() - openNote.savedAt) / 86_400_000L).toInt()
            Glass(Modifier.fillMaxWidth(), corner = 24.dp) {
                Txt("Chal rahi samasya (" + days + " din se)", 13, color = PD.amber)
                Spacer(Modifier.height(4.dp))
                Txt(openNote.problem, 17, FontWeight.Bold, serif = true)
                Spacer(Modifier.height(4.dp))
                Txt(openNote.remedy, 14, color = PD.muted)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlowButton("Phir dikhao", icon = Icons.Filled.CameraAlt) {
                        nav.navigate("doctor?plantId=" + plant.id + "&followup=true")
                    }
                    SoftButton("Theek ho gaya") {
                        Services.store.update(
                            plant.copy(notes = plant.notes.map { if (it.savedAt == openNote.savedAt) it.copy(open = false) else it })
                        )
                        cancelFollowUp(ctx, plant.id)
                    }
                }
            }
        }

        val past = plant.notes.filter { !it.open }.takeLast(3).reversed()
        if (past.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Txt("Pehle ki samasya", 14, color = PD.muted)
            past.forEach {
                Spacer(Modifier.height(6.dp))
                Txt("- " + it.problem, 14)
            }
        }

        Spacer(Modifier.height(28.dp))
        if (!confirmDelete) {
            SoftButton("Paudha hatao", Modifier.fillMaxWidth()) { confirmDelete = true }
        } else {
            GlowButton("Pakka hatana hai?", Modifier.fillMaxWidth(), Icons.Filled.Delete) {
                cancelFollowUp(ctx, plant.id)
                Services.store.remove(plant.id)
                nav.popBackStack()
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------- settings ----------

@Composable
fun SettingsScreen(nav: NavController) {
    val s = Services.settings
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf(s.apiKey) }
    var model by remember { mutableStateOf(s.model) }
    var show by remember { mutableStateOf(false) }
    var test by remember { mutableStateOf<Op<Boolean>>(Op.Idle) }

    Page("Settings", { nav.popBackStack() }) {
        Glass(Modifier.fillMaxWidth()) {
            Txt("Gemini key (free)", 18, FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Txt("aistudio.google.com/apikey par free mein banao aur yahan paste karo.", 13, color = PD.muted)
            Spacer(Modifier.height(12.dp))
            PdField(key, { key = it }, "API key", Modifier.fillMaxWidth(), password = !show)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                SoftButton(if (show) "Chhupao" else "Dikhao") { show = !show }
                GlowButton("Save + test") {
                    s.apiKey = key.trim()
                    s.model = model.trim().ifBlank { "gemini-3.8-flash" }
                    s.save()
                    scope.launch {
                        test = Op.Loading
                        test = runOp { Services.brain.ping() }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            when (val t = test) {
                is Op.Loading -> Txt("Check ho raha hai...", 13, color = PD.muted)
                is Op.Done -> Txt("Key theek hai. Save ho gayi.", 14, color = PD.lime)
                is Op.Fail -> Txt(t.msg, 14, color = PD.danger)
                else -> {}
            }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 24.dp) {
            Txt("Model", 16, FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            PdField(model, { model = it }, "gemini-3.8-flash", Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Txt("Free limit bhar jaye to app apne aap gemini-3.5-flash-lite par chala jata hai.", 12, color = PD.muted)
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 24.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt("Awaaz mein jawab", 16, FontWeight.Bold, modifier = Modifier.weight(1f))
                Switch(
                    checked = s.voiceOn,
                    onCheckedChange = { s.voiceOn = it; s.save() },
                    colors = SwitchDefaults.colors(checkedThumbColor = PD.ink, checkedTrackColor = PD.lime)
                )
            }
            if (!Services.speaker.hindiReady) {
                Spacer(Modifier.height(8.dp))
                Txt(
                    "Is phone mein Hindi awaaz nahi mili. Phone Settings > Text-to-speech > Google > Hindi voice install karo.",
                    13, color = PD.amber
                )
            }
            Spacer(Modifier.height(10.dp))
            SoftButton("Awaaz test") { Services.speaker.speak("नमस्ते, मैं प्लांट डॉक्टर हूँ। बताइए, कौन सा पौधा देखना है?") }
        }
        Spacer(Modifier.height(14.dp))
        Txt("Photo sirf pehchan ke liye Google ke AI ko jaati hai. Phone mein save nahi hoti.", 12, color = PD.muted)
        Spacer(Modifier.height(24.dp))
    }
}
