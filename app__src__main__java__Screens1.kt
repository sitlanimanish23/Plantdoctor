package com.stwstudio.plantdoctor

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.UUID

private val WATER_BLUE = Color(0xFF6EC6FF)

fun currentMonth(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1

fun PlantInfo.toPlant(): Plant {
    val kb = Kb.find(hindi) ?: Kb.find(english) ?: Kb.find(scientific)
    return if (kb != null) plantFromKb(kb)
    else Plant(UUID.randomUUID().toString(), hindi.ifBlank { "Paudha" }, english, light)
}

// ---------- common ----------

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
    singleLine: Boolean = true,
    onSend: (() -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        placeholder = { Txt(hint, 15, color = PD.muted) },
        singleLine = singleLine,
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
fun InfoRow(icon: ImageVector, tint: Color, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Txt(title, 12, color = PD.muted)
            Txt(text, 15)
        }
    }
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

@Composable
fun FinalCard(f: DiagFinal, tag: String) {
    Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
        Txt(tag, 12, color = PD.lime)
        Spacer(Modifier.height(4.dp))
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
        if (f.needPhoto.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Txt("Behtar jawab ke liye: " + f.needPhoto, 14, color = PD.amber)
        }
    }
}

// ---------- home ----------

@Composable
fun HomeScreen(nav: NavController) {
    val noKey = Services.settings.apiKey.isBlank()
    Aurora {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 130.dp)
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
            Spacer(Modifier.height(24.dp))
            Txt("Aaj kaunsa paudha dekhein?", 30, FontWeight.Bold, serif = true)
            Spacer(Modifier.height(18.dp))
            if (noKey) {
                Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("settings") }, corner = 22.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = PD.amber)
                        Spacer(Modifier.width(12.dp))
                        Txt("Photo wale features ke liye Settings mein free Gemini key daalo.", 14, color = PD.amber)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            ScanHero { nav.navigate("scan") }
            Spacer(Modifier.height(22.dp))
            Txt("Seedha batao kya dikha", 15, FontWeight.Medium)
            Txt("Turant jawab, net ke bina.", 12, color = PD.muted)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Protos.symptoms.forEach { sy -> Pill(sy.label, false) { nav.navigate("doctor?symptom=" + sy.id) } }
            }
        }
        Dock(
            Modifier.align(Alignment.BottomCenter),
            onPlants = { nav.navigate("plants") },
            onMic = { nav.navigate("ask?autostart=true") },
            onDoctor = { nav.navigate("doctor") }
        )
    }
}

// ---------- scan ----------

@Composable
fun InfoCard(info: PlantInfo) {
    val kb = remember(info) { Kb.find(info.hindi) ?: Kb.find(info.english) ?: Kb.find(info.scientific) }
    val month = remember { currentMonth() }
    Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
        if (!info.ok || info.hindi.isBlank()) {
            Txt("Pakka nahi pata", 24, FontWeight.Bold, PD.amber, serif = true)
            Spacer(Modifier.height(8.dp))
            Txt(info.note.ifBlank { "Patti ki saaf photo lo, achhi roshni mein." }, 15, color = PD.muted)
        } else {
            Txt(kb?.hindi ?: info.hindi, 36, FontWeight.ExtraBold, serif = true)
            val sci = if (info.scientific.isNotBlank()) "  |  " + info.scientific else ""
            Txt((kb?.english ?: info.english) + sci, 15, color = PD.muted)
            Spacer(Modifier.height(16.dp))
            InfoRow(Icons.Filled.WbSunny, PD.amber, "Roshni", kb?.light ?: info.light)
            if (kb != null) {
                Spacer(Modifier.height(12.dp))
                InfoRow(Icons.Filled.WaterDrop, WATER_BLUE, "Paani", kb.water)
                Spacer(Modifier.height(12.dp))
                InfoRow(Icons.Filled.Grass, PD.lime, "Khaad (abhi)", Kb.fert(kb, month))
            }
            if (info.confidence == "low") {
                Spacer(Modifier.height(12.dp))
                Txt("Yeh andaza hai, pakka nahi. Doosri photo se phir check karo.", 13, color = PD.amber)
            } else if (info.confidence == "medium") {
                Spacer(Modifier.height(12.dp))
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
                Appear { InfoCard(s.v) }
                Spacer(Modifier.height(16.dp))
                if (s.v.ok && s.v.hindi.isNotBlank()) {
                    GlowButton("Mere paudhon mein save karo", Modifier.fillMaxWidth(), Icons.Filled.Add) {
                        val p = s.v.toPlant()
                        Services.store.add(p)
                        nav.navigate("plant/" + p.id) { popUpTo("home") }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                SoftButton("Phir se pehchano", Modifier.fillMaxWidth()) {
                    photos.forEach { it.delete() }
                    photos.clear()
                    state = Op.Idle
                }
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

// ---------- plants ----------

@Composable
fun PlantsScreen(nav: NavController) {
    val scope = rememberCoroutineScope()
    val plants = Services.store.plants
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var st by remember { mutableStateOf<Op<PlantInfo>>(Op.Idle) }

    fun find() {
        val n = name.trim()
        if (n.isBlank()) return
        val kb = Kb.find(n)
        if (kb != null) {
            st = Op.Done(PlantInfo(true, kb.hindi, kb.english, "", "high", kb.light, "", ""))
            return
        }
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
                PdField(name, { name = it; st = Op.Idle }, "Jaise: Mogra, Money plant", Modifier.fillMaxWidth(), onSend = { find() })
                Spacer(Modifier.height(12.dp))
                when (val s = st) {
                    is Op.Loading -> Thinking("Dhoondh raha hoon...")
                    is Op.Done -> {
                        InfoCard(s.v)
                        Spacer(Modifier.height(12.dp))
                        if (s.v.ok && s.v.hindi.isNotBlank()) {
                            GlowButton("Save karo", Modifier.fillMaxWidth(), Icons.Filled.Add) {
                                Services.store.add(s.v.toPlant())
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
        if (plants.size > 6) {
            Spacer(Modifier.height(12.dp))
            PdField(query, { query = it }, "Paudha dhundho...", Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(8.dp))
        if (plants.isEmpty()) {
            Spacer(Modifier.height(24.dp))
            Txt("Abhi koi paudha nahi. Scan karo ya naam se jodo.", 15, color = PD.muted)
        }
        val shown = plants.filter { query.isBlank() || it.hindi.contains(query, true) || it.english.contains(query, true) }
        shown.forEach { p ->
            Spacer(Modifier.height(12.dp))
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("plant/" + p.id) }, corner = 24.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Txt(p.hindi, 22, FontWeight.Bold, serif = true)
                        Txt(p.english, 14, color = PD.muted)
                    }
                    if (p.notes.any { it.open }) Icon(Icons.Filled.Warning, contentDescription = "Samasya chal rahi hai", tint = PD.amber)
                }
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
    val month = remember { currentMonth() }
    val kb = remember(plant.hindi, plant.english) { Kb.forPlant(plant) }
    var confirmDelete by remember { mutableStateOf(false) }
    val openNote = plant.notes.lastOrNull { it.open }

    Page(plant.hindi, { nav.popBackStack() }) {
        Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
            Txt(plant.hindi, 38, FontWeight.ExtraBold, serif = true)
            Txt(plant.english, 16, color = PD.muted)
            Spacer(Modifier.height(16.dp))
            InfoRow(Icons.Filled.WbSunny, PD.amber, "Roshni", plant.light)
            if (kb != null) {
                Spacer(Modifier.height(12.dp))
                InfoRow(Icons.Filled.WaterDrop, WATER_BLUE, "Paani", kb.water)
            }
            Spacer(Modifier.height(12.dp))
            InfoRow(Icons.Filled.Grass, PD.lime, "Khaad (abhi)", Kb.fert(kb, month))
            if (kb != null) {
                Spacer(Modifier.height(12.dp))
                InfoRow(Icons.Filled.Info, PD.emerald, "Dhyan do", kb.watch)
            }
        }
        if (kb == null) {
            Spacer(Modifier.height(8.dp))
            Txt("Is paudhe ki poori detail library mein nahi. Poochho se kuch bhi pooch sakte ho.", 12, color = PD.muted)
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
                            plant.copy(notes = plant.notes.map {
                                if (it.savedAt == openNote.savedAt) it.copy(open = false, outcome = "better") else it
                            })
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
                Txt("- " + it.problem + (if (it.outcome.isNotBlank()) " (" + it.outcome + ")" else ""), 14)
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
    var routine by remember { mutableStateOf(s.routine) }
    var show by remember { mutableStateOf(false) }
    var test by remember { mutableStateOf<Op<Boolean>>(Op.Idle) }

    Page("Settings", { nav.popBackStack() }) {
        Glass(Modifier.fillMaxWidth()) {
            Txt("Gemini key (free)", 18, FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Txt("aistudio.google.com/apikey par free mein banao aur yahan paste karo.", 13, color = PD.muted)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PdField(key, { key = it }, "API key", Modifier.weight(1f), password = !show)
                IconButton(onClick = { show = !show }) {
                    Icon(
                        if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Dikhao ya chhupao", tint = PD.muted
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            GlowButton("Save + test", Modifier.fillMaxWidth()) {
                s.apiKey = key.trim()
                s.model = model.trim().ifBlank { "gemini-3.8-flash" }
                s.routine = routine.trim().ifBlank { DEFAULT_ROUTINE }
                s.save()
                scope.launch {
                    test = Op.Loading
                    test = runOp { Services.brain.ping() }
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
            Txt("Paani dene ki aapki aadat", 16, FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Txt("AI isse samajhta hai ki kis paudhe ko zyada ya kam paani mil raha hai.", 12, color = PD.muted)
            Spacer(Modifier.height(8.dp))
            PdField(routine, { routine = it }, DEFAULT_ROUTINE, Modifier.fillMaxWidth(), singleLine = false)
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 24.dp) {
            Txt("Model", 16, FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            PdField(model, { model = it }, "gemini-3.8-flash", Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Txt("Poochho aur chhote kaam $FAST_MODEL se hote hain (tez). Free limit bhar jaye to photo wale kaam bhi wahi le leta hai.", 12, color = PD.muted)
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
