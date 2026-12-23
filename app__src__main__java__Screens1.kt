package com.stwstudio.plantdoctor

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.UUID

private val WATER_BLUE = Color(0xFF1E88E5)

fun currentMonth(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1

fun PlantInfo.toPlant(): Plant {
    val kb = Kb.find(hindi) ?: Kb.find(english) ?: Kb.find(scientific)
    return if (kb != null) plantFromKb(kb)
    else Plant(UUID.randomUUID().toString(), hindi.ifBlank { "Paudha" }, english, light)
}

fun lightStyle(light: String): Pair<String, Color> {
    val l = light.lowercase()
    return when {
        l.contains("kam se") -> "Low light" to PD.purple
        l.contains("seedhi") && l.contains("nahi") -> "Bright light" to PD.cyan
        l.contains("aadhi") -> "Part sun" to PD.green
        l.contains("tez dhoop") || l.contains("dhoop mein hi") -> "Sun lover" to PD.pink
        l.contains("ujaala") || l.contains("roshni") -> "Bright light" to PD.cyan
        else -> "Sun" to PD.yellow
    }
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
        val shape = RoundedCornerShape(14.dp)
        Image(
            img, contentDescription = null,
            modifier = Modifier.size(size).clip(shape).border(3.dp, Color.Black, shape),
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
    val shape = RoundedCornerShape(14.dp)
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.border(2.5.dp, Color.Black, shape),
        textStyle = TextStyle(fontFamily = BodyFont, fontSize = 15.sp, color = PD.ink),
        placeholder = { Txt(hint, 14, color = PD.muted) },
        singleLine = singleLine,
        shape = shape,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(imeAction = if (onSend != null) ImeAction.Send else ImeAction.Default),
        keyboardActions = KeyboardActions(onSend = { onSend?.invoke() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = PD.ink,
            unfocusedTextColor = PD.ink,
            cursorColor = PD.ink
        )
    )
}

@Composable
fun InfoRow(icon: ImageVector, fill: Color, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        IconBadge(icon, fill, 38.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Txt(title, 11, FontWeight.Bold, PD.muted, caps = true)
            Txt(text, 15, FontWeight.Medium)
        }
    }
}

@Composable
fun StepRow(s: Step) {
    Row(verticalAlignment = Alignment.Top) {
        IconBadge(
            if (s.strong) Icons.Filled.CheckCircle else Icons.Filled.Info,
            if (s.strong) PD.green else PD.yellow, 32.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Txt(s.text, 15, FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Txt(if (s.strong) "Pakka asar karta hai" else "Thodi madad karta hai", 11, FontWeight.Bold, PD.muted, caps = true)
        }
    }
}

@Composable
fun ErrorNote(msg: String) {
    Glass(Modifier.fillMaxWidth(), corner = 16.dp, fill = PD.pink) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = PD.ink)
            Spacer(Modifier.width(10.dp))
            Txt(msg, 14, FontWeight.Medium)
        }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
fun FinalCard(f: DiagFinal, tag: String) {
    Glass(Modifier.fillMaxWidth(), corner = 26.dp, fill = PD.yellow) {
        Tag(tag, Color.White)
        Spacer(Modifier.height(8.dp))
        Txt(f.problem, 21, serif = true)
        if (f.confidence == "low") {
            Spacer(Modifier.height(6.dp))
            Txt("Pakka nahi hai, andaza hai.", 13, FontWeight.Bold, PD.amber)
        }
        Spacer(Modifier.height(14.dp))
        f.steps.forEach { StepRow(it); Spacer(Modifier.height(12.dp)) }
        if (f.buy.isNotBlank()) {
            Row(verticalAlignment = Alignment.Top) {
                IconBadge(Icons.Filled.ShoppingCart, PD.cyan, 32.dp)
                Spacer(Modifier.width(12.dp))
                Txt("Dukaan se: " + f.buy, 14, FontWeight.Medium, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
        if (f.unsure.isNotBlank()) Txt("Check karo: " + f.unsure, 13, color = PD.muted)
        if (f.needPhoto.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Txt("Behtar jawab ke liye: " + f.needPhoto, 13, FontWeight.Bold, PD.amber)
        }
    }
}

// ---------- home ----------

@Composable
fun HomeScreen(nav: NavController) {
    val noKey = Services.settings.apiKey.isBlank()
    val plants = Services.store.plants
    Aurora {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 140.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeoBox(fill = PD.yellow, corner = 16.dp, shadow = 3.dp, border = 2.5.dp, pad = PaddingValues(4.dp)) {
                    Image(
                        painterResource(R.drawable.app_logo), contentDescription = null,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(percent = 20))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("Plant Doctor", 20, serif = true, caps = true)
                    Tag("by STW Studio", PD.green)
                }
                NeoBox(
                    fill = Color.White, corner = 14.dp, shadow = 3.dp, border = 2.5.dp,
                    pad = PaddingValues(8.dp), onClick = { nav.navigate("settings") }
                ) { Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = PD.ink) }
            }
            Spacer(Modifier.height(16.dp))
            Ticker("PAUDHE  ◆  DOCTOR  ◆  KHAAD  ◆  ROSHNI  ◆  BOL KAR POOCHHO  ◆  AI + PLANTNET  ◆  PAUDHE  ◆  DOCTOR  ◆  KHAAD  ◆  ROSHNI  ◆  ")
            Spacer(Modifier.height(20.dp))
            Txt("Aaj kaunsa", 38, serif = true, caps = true)
            Spacer(Modifier.height(4.dp))
            NeoBox(fill = PD.yellow, corner = 12.dp, shadow = 4.dp, pad = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Txt("paudha dekhein?", 30, serif = true, caps = true)
            }
            Spacer(Modifier.height(14.dp))

            if (AppLog.lastCrash.isNotBlank()) {
                Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("appdoctor") }, corner = 16.dp, fill = PD.red) {
                    Txt("App pichhli baar crash hui thi. App Doctor kholo.", 13, FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
            }
            if (noKey) {
                Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("settings") }, corner = 16.dp, fill = PD.pink) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = PD.ink)
                        Spacer(Modifier.width(10.dp))
                        Txt("Photo wale features ke liye Settings mein free Gemini key daalo.", 13, FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            ScanHero { nav.navigate("scan") }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBox(plants.size.toString(), "Mere paudhe", PD.yellow, Modifier.weight(1f))
                StatBox(Kb.plants.size.toString(), "Library", PD.cyan, Modifier.weight(1f))
                StatBox(Protos.all.size.toString(), "Pakke ilaaj", PD.pink, Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            Txt("Seedha batao kya dikha", 18, serif = true, caps = true)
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
    val light = kb?.light ?: info.light
    val st = lightStyle(light)
    Glass(Modifier.fillMaxWidth(), corner = 26.dp, fill = if (!info.ok || info.hindi.isBlank()) PD.pink else st.second) {
        if (!info.ok || info.hindi.isBlank()) {
            Txt("Pakka nahi pata", 26, serif = true, caps = true)
            Spacer(Modifier.height(8.dp))
            Txt(info.note.ifBlank { "Patti ki saaf photo lo, achhi roshni mein." }, 14, FontWeight.Medium)
        } else {
            Tag(st.first, Color.White)
            Spacer(Modifier.height(8.dp))
            Txt(kb?.hindi ?: info.hindi, 34, serif = true, caps = true)
            val sci = if (info.scientific.isNotBlank()) "  |  " + info.scientific else ""
            Txt((kb?.english ?: info.english) + sci, 14, FontWeight.Medium)
            Spacer(Modifier.height(16.dp))
            Glass(Modifier.fillMaxWidth(), corner = 18.dp) {
                InfoRow(Icons.Filled.WbSunny, PD.yellow, "Roshni", light)
                if (kb != null) {
                    Spacer(Modifier.height(12.dp))
                    InfoRow(Icons.Filled.WaterDrop, PD.cyan, "Paani", kb.water)
                    Spacer(Modifier.height(12.dp))
                    InfoRow(Icons.Filled.Grass, PD.green, "Khaad (abhi)", Kb.fert(kb, month))
                }
            }
            if (info.confidence == "high") {
                Spacer(Modifier.height(10.dp))
                Tag("Pakki pehchan", PD.green)
            } else if (info.confidence == "low") {
                Spacer(Modifier.height(10.dp))
                Tag("Andaza hai, pakka nahi", PD.red)
            }
            if (info.note.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Txt(info.note, 12, FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ScanScreen(nav: NavController) {
    val scope = rememberCoroutineScope()
    val photos = remember { mutableStateListOf<File>() }
    var state by remember { mutableStateOf<Op<PlantInfo>>(Op.Idle) }
    var nick by remember { mutableStateOf("") }
    var spot by remember { mutableStateOf("") }
    val shoot = rememberCamera { if (photos.size < 3) photos.add(it) }
    DisposableEffect(Unit) { onDispose { photos.forEach { it.delete() } } }
    val labels = listOf("Patti ki saaf close-up", "Poora paudha", "Phool (agar hai)")

    fun identify() {
        val files = photos.toList()
        scope.launch {
            state = Op.Loading
            val r = runOp {
                coroutineScope {
                    val ai = async { Services.brain.identify(encodePhotos(files)) }
                    val pnKey = Services.settings.plantnetKey
                    val pn = async {
                        if (pnKey.isBlank()) emptyList<PnResult>()
                        else try {
                            PlantNet.identify(pnKey, files)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            AppLog.add("W", "PlantNet: " + (e.message ?: e.toString()))
                            emptyList<PnResult>()
                        }
                    }
                    reconcile(ai.await(), pn.await())
                }
            }
            state = r
            if (r is Op.Done && Services.settings.voiceOn) Services.speaker.speak(r.v.speech)
        }
    }

    Page("Paudha pehchano", { nav.popBackStack() }) {
        when (val s = state) {
            is Op.Loading -> Thinking("Pehchaan raha hoon")
            is Op.Done -> {
                Appear { InfoCard(s.v) }
                Spacer(Modifier.height(16.dp))
                if (s.v.ok && s.v.hindi.isNotBlank()) {
                    PdField(nick, { nick = it }, "Nickname (optional), jaise: Chhat wali Tulsi", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    PdField(spot, { spot = it }, "Jagah (optional), jaise: chhat, left", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    GlowButton("Mere paudhon mein save karo", Modifier.fillMaxWidth(), Icons.Filled.Add) {
                        val p = s.v.toPlant().copy(nick = nick.trim(), spot = spot.trim())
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
                    Glass(Modifier.fillMaxWidth(), fill = PD.yellow) {
                        Tag("Photo " + (photos.size + 1), Color.White)
                        Spacer(Modifier.height(8.dp))
                        Txt(labels[photos.size], 22, serif = true, caps = true)
                        Spacer(Modifier.height(4.dp))
                        Txt(
                            if (photos.size < 2) "Achhi roshni mein, paas se, dhundhli nahi." else "Optional. Phool nahi hai to seedha Pehchano dabao.",
                            13, FontWeight.Medium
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
                    GlowButton("Pehchano", Modifier.fillMaxWidth(), Icons.Filled.Search, fill = PD.cyan) { identify() }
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
            Glass(Modifier.fillMaxWidth(), fill = PD.cyan) {
                Txt("Paudhe ka naam likho", 18, serif = true, caps = true)
                Spacer(Modifier.height(10.dp))
                PdField(name, { name = it; st = Op.Idle }, "Jaise: Mogra, Money plant", Modifier.fillMaxWidth(), onSend = { find() })
                Spacer(Modifier.height(12.dp))
                when (val s = st) {
                    is Op.Loading -> Thinking("Dhoondh raha hoon")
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
                    is Op.Fail -> Txt(s.msg, 14, FontWeight.Bold, PD.danger)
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
            Spacer(Modifier.height(14.dp))
            PdField(query, { query = it }, "Paudha dhundho...", Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(8.dp))
        if (plants.isEmpty()) {
            Spacer(Modifier.height(24.dp))
            Txt("Abhi koi paudha nahi. Scan karo ya naam se jodo.", 15, color = PD.muted)
        }
        val shown = plants.filter {
            query.isBlank() || it.hindi.contains(query, true) || it.english.contains(query, true) ||
                it.nick.contains(query, true) || it.spot.contains(query, true)
        }
        shown.forEachIndexed { i, p ->
            Spacer(Modifier.height(10.dp))
            val style = lightStyle(p.light)
            Glass(Modifier.fillMaxWidth(), onClick = { nav.navigate("plant/" + p.id) }, corner = 22.dp, fill = style.second) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeoBox(fill = Color.White, corner = 8.dp, shadow = 2.dp, border = 2.dp, pad = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Txt((i + 1).toString().padStart(2, '0'), 12, FontWeight.Bold)
                    }
                    Spacer(Modifier.weight(1f))
                    if (p.notes.any { it.open }) {
                        Tag("Samasya", PD.red)
                        Spacer(Modifier.width(6.dp))
                    }
                    Tag(style.first, Color.White)
                }
                Spacer(Modifier.height(10.dp))
                Txt(p.label(), 24, serif = true, caps = true)
                Txt(p.english + (if (p.nick.isNotBlank()) " | " + p.hindi else ""), 13, FontWeight.Medium)
                if (p.spot.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Tag(p.spot, Color.White)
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
    var editing by remember { mutableStateOf(false) }
    var nick by remember(plant.id) { mutableStateOf(plant.nick) }
    var spot by remember(plant.id) { mutableStateOf(plant.spot) }
    val openNote = plant.notes.lastOrNull { it.open }
    val style = lightStyle(plant.light)

    Page(plant.label(), { nav.popBackStack() }) {
        Glass(Modifier.fillMaxWidth(), corner = 28.dp, fill = style.second) {
            Row {
                Tag(style.first, Color.White)
                if (plant.spot.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Tag(plant.spot, Color.White)
                }
            }
            Spacer(Modifier.height(10.dp))
            Txt(plant.label(), 34, serif = true, caps = true)
            Txt(plant.english + (if (plant.nick.isNotBlank()) " | " + plant.hindi else ""), 14, FontWeight.Medium)
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp) {
            InfoRow(Icons.Filled.WbSunny, PD.yellow, "Roshni", plant.light)
            if (kb != null) {
                Spacer(Modifier.height(14.dp))
                InfoRow(Icons.Filled.WaterDrop, PD.cyan, "Paani", kb.water)
            }
            Spacer(Modifier.height(14.dp))
            InfoRow(Icons.Filled.Grass, PD.green, "Khaad (abhi)", Kb.fert(kb, month))
            if (kb != null) {
                Spacer(Modifier.height(14.dp))
                InfoRow(Icons.Filled.Info, PD.purple, "Dhyan do", kb.watch)
            }
        }
        if (kb == null) {
            Spacer(Modifier.height(8.dp))
            Txt("Is paudhe ki poori detail library mein nahi. Poochho se kuch bhi pooch sakte ho.", 12, color = PD.muted)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlowButton("Doctor", Modifier.weight(1f), Icons.Filled.LocalHospital, fill = PD.yellow) { nav.navigate("doctor?plantId=" + plant.id) }
            GlowButton("Poochho", Modifier.weight(1f), Icons.Filled.Mic, fill = PD.pink) { nav.navigate("ask?plantId=" + plant.id) }
        }

        if (openNote != null) {
            Spacer(Modifier.height(16.dp))
            val days = ((System.currentTimeMillis() - openNote.savedAt) / 86_400_000L).toInt()
            Glass(Modifier.fillMaxWidth(), corner = 22.dp, fill = PD.red) {
                Tag("Chal rahi samasya, " + days + " din se", Color.White)
                Spacer(Modifier.height(8.dp))
                Txt(openNote.problem, 18, serif = true)
                Spacer(Modifier.height(4.dp))
                Txt(openNote.remedy, 13, FontWeight.Medium)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlowButton("Phir dikhao", icon = Icons.Filled.CameraAlt, fill = Color.White) {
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
            Txt("Pehle ki samasya", 13, FontWeight.Bold, PD.muted, caps = true)
            past.forEach {
                Spacer(Modifier.height(6.dp))
                Txt("- " + it.problem + (if (it.outcome.isNotBlank()) " (" + it.outcome + ")" else ""), 14)
            }
        }

        Spacer(Modifier.height(18.dp))
        if (!editing) {
            SoftButton("Nickname aur jagah badlo", Modifier.fillMaxWidth()) { editing = true }
        } else {
            Glass(Modifier.fillMaxWidth(), corner = 20.dp, fill = PD.cyan) {
                Txt("Kaun si " + plant.hindi + "?", 15, FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                PdField(nick, { nick = it }, "Nickname, jaise: Chhat wali Tulsi", Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                PdField(spot, { spot = it }, "Jagah, jaise: chhat, left", Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GlowButton("Save", Modifier.fillMaxWidth()) {
                    Services.store.update(plant.copy(nick = nick.trim(), spot = spot.trim()))
                    editing = false
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (!confirmDelete) {
            SoftButton("Paudha hatao", Modifier.fillMaxWidth()) { confirmDelete = true }
        } else {
            GlowButton("Pakka hatana hai?", Modifier.fillMaxWidth(), Icons.Filled.Delete, fill = PD.red) {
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
    val ctx = LocalContext.current
    val s = Services.settings
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf(s.apiKey) }
    var pnKey by remember { mutableStateOf(s.plantnetKey) }
    var model by remember { mutableStateOf(s.model) }
    var routine by remember { mutableStateOf(s.routine) }
    var show by remember { mutableStateOf(false) }
    var test by remember { mutableStateOf<Op<Boolean>>(Op.Idle) }
    var backupMsg by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            backupMsg = try {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(Services.store.exportJson().toByteArray()) }
                "Backup ban gaya."
            } catch (e: Exception) {
                AppLog.add("E", "Backup: " + e)
                "Backup nahi ban paaya."
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            backupMsg = try {
                val t = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                Services.store.importJson(t).toString() + " paudhe wapas aa gaye."
            } catch (e: Exception) {
                AppLog.add("E", "Restore: " + e)
                "Ye backup file sahi nahi lagti."
            }
        }
    }

    fun saveAll() {
        s.apiKey = key.trim()
        s.plantnetKey = pnKey.trim()
        s.model = model.trim().ifBlank { "gemini-3.8-flash" }
        s.routine = routine.trim().ifBlank { DEFAULT_ROUTINE }
        s.save()
    }

    Page("Settings", { nav.popBackStack() }) {
        Glass(Modifier.fillMaxWidth(), fill = PD.yellow) {
            Txt("Gemini key (free)", 18, serif = true, caps = true)
            Spacer(Modifier.height(4.dp))
            Txt("aistudio.google.com/apikey par free mein banao aur yahan paste karo.", 13, FontWeight.Medium)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PdField(key, { key = it }, "API key", Modifier.weight(1f), password = !show)
                IconButton(onClick = { show = !show }) {
                    Icon(
                        if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Dikhao ya chhupao", tint = PD.ink
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            GlowButton("Save + test", Modifier.fillMaxWidth()) {
                saveAll()
                scope.launch {
                    test = Op.Loading
                    test = runOp { Services.brain.ping() }
                }
            }
            Spacer(Modifier.height(10.dp))
            when (val t = test) {
                is Op.Loading -> Txt("Check ho raha hai...", 13, color = PD.muted)
                is Op.Done -> Txt("Key theek hai. Save ho gayi.", 14, FontWeight.Bold, PD.lime)
                is Op.Fail -> Txt(t.msg, 14, FontWeight.Bold, PD.danger)
                else -> {}
            }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp, fill = PD.green) {
            Txt("PlantNet key (optional)", 16, serif = true, caps = true)
            Spacer(Modifier.height(4.dp))
            Txt("my.plantnet.org par free account banao. Key daalne par pehchan AI aur PlantNet dono se hogi aur zyada pakki.", 12, FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            PdField(pnKey, { pnKey = it }, "PlantNet API key", Modifier.fillMaxWidth(), password = !show)
            Spacer(Modifier.height(8.dp))
            SoftButton("Save") { saveAll() }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp) {
            Txt("Paani dene ki aapki aadat", 16, serif = true, caps = true)
            Spacer(Modifier.height(4.dp))
            Txt("AI isse samajhta hai ki kis paudhe ko zyada ya kam paani mil raha hai.", 12, color = PD.muted)
            Spacer(Modifier.height(8.dp))
            PdField(routine, { routine = it }, DEFAULT_ROUTINE, Modifier.fillMaxWidth(), singleLine = false)
            Spacer(Modifier.height(8.dp))
            SoftButton("Save") { saveAll() }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp, fill = PD.pink) {
            Txt("Awaaz", 16, serif = true, caps = true)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt("Awaaz mein jawab", 15, FontWeight.Bold, modifier = Modifier.weight(1f))
                Switch(
                    checked = s.voiceOn,
                    onCheckedChange = { s.voiceOn = it; s.save() },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PD.ink, checkedBorderColor = PD.ink)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt("Premium AI awaaz", 15, FontWeight.Bold)
                    Txt("Gemini ki natural Hindi awaaz. Fail ho to phone ki awaaz.", 11, FontWeight.Medium)
                }
                Switch(
                    checked = s.premiumVoice,
                    onCheckedChange = { s.premiumVoice = it; s.save() },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PD.ink, checkedBorderColor = PD.ink)
                )
            }
            Spacer(Modifier.height(10.dp))
            SoftButton("Awaaz test") { Services.speaker.speak("नमस्ते, मैं प्लांट डॉक्टर हूँ। बताइए, कौन सा पौधा देखना है?") }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp, fill = PD.cyan) {
            Txt("Backup", 16, serif = true, caps = true)
            Spacer(Modifier.height(4.dp))
            Txt("Phone badle ya app hataye to paudhe na jaayein. File Drive ya WhatsApp par save kar lo.", 12, FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftButton("Backup banao") { exportLauncher.launch("plant-doctor-backup.json") }
                SoftButton("Wapas lao") { importLauncher.launch(arrayOf("application/json", "*/*")) }
            }
            if (backupMsg.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Txt(backupMsg, 13, FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp) {
            Txt("Model", 16, serif = true, caps = true)
            Spacer(Modifier.height(8.dp))
            PdField(model, { model = it }, "gemini-3.8-flash", Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Txt("Model ka naam badal jaaye to App Doctor khud theek kar deta hai.", 12, color = PD.muted)
            Spacer(Modifier.height(8.dp))
            SoftButton("Save") { saveAll() }
        }
        Spacer(Modifier.height(14.dp))
        GlowButton("App Doctor kholo", Modifier.fillMaxWidth(), Icons.Filled.LocalHospital, fill = PD.yellow) { nav.navigate("appdoctor") }
        Spacer(Modifier.height(14.dp))
        Txt("Photo sirf pehchan ke liye Google (aur PlantNet) ko jaati hai. Phone mein save nahi hoti.", 12, color = PD.muted)
        Spacer(Modifier.height(24.dp))
    }
}
