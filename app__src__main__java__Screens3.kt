package com.stwstudio.plantdoctor

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat

fun inSpace(p: Plant, sel: String?, spaces: List<Space>): Boolean = when (sel) {
    null -> true
    "none" -> p.space.isBlank() || spaces.none { it.id == p.space }
    else -> p.space == sel
}

fun lightLevel(tag: String): Int = when (tag) {
    "Low light" -> 1
    "Bright light" -> 2
    "Part sun" -> 3
    else -> 4
}

@Composable
fun PhotoWarn(file: File) {
    val warn by produceState<String?>(null, file) {
        value = withContext(Dispatchers.Default) { PhotoCheck.warn(file) }
    }
    val m = warn
    if (m != null) {
        Spacer(Modifier.height(8.dp))
        Glass(Modifier.fillMaxWidth(), corner = 12.dp, fill = PD.yellow) { Txt(m, 12, FontWeight.Bold) }
    }
}

@Composable
fun SpaceChips(selected: String?, onSelect: (String?) -> Unit, showAll: Boolean = true) {
    val plants = Services.store.plants
    val spaces = Services.store.spaces
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showAll) Pill("Sab (" + plants.size + ")", selected == null) { onSelect(null) }
        spaces.forEach { s ->
            Pill(s.name + " (" + plants.count { it.space == s.id } + ")", selected == s.id) { onSelect(s.id) }
        }
        val none = plants.count { it.space.isBlank() || spaces.none { s -> s.id == it.space } }
        if (spaces.isNotEmpty() && none > 0) Pill("Bina jagah (" + none + ")", selected == "none") { onSelect("none") }
    }
}

/** Paudhe ko jagah dena. Jagah na ho to ek tap mein nayi bana lo. */
@Composable
fun SpaceAssign(current: String, onPick: (String) -> Unit) {
    val spaces = Services.store.spaces
    if (spaces.isNotEmpty()) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spaces.forEach { s -> Pill(s.name, current == s.id) { onPick(s.id) } }
        }
        Spacer(Modifier.height(8.dp))
    }
    Txt("Nayi jagah banao", 11, FontWeight.Bold, PD.muted, caps = true)
    Spacer(Modifier.height(6.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SPACE_KINDS.filter { k -> spaces.none { it.name.equals(k, true) } }.forEach { k ->
            Pill("+ " + k, false) { onPick(Services.store.addSpace(k, k).id) }
        }
    }
}

@Composable
fun SpaceManagerCard(onClose: () -> Unit) {
    var kind by remember { mutableStateOf("Terrace") }
    var name by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val spaces = Services.store.spaces
    Glass(Modifier.fillMaxWidth(), corner = 22.dp, fill = PD.green) {
        Txt("Jagah banao", 20, serif = true, caps = true)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SPACE_KINDS.forEach { k -> Pill(k, kind == k) { kind = k } }
        }
        Spacer(Modifier.height(10.dp))
        PdField(name, { name = it }, "Naam (khaali chhodo to: " + kind + ")", Modifier.fillMaxWidth())
        val ex = spaceExposure(kind)
        if (ex.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Txt(ex, 12, FontWeight.Medium)
        }
        Spacer(Modifier.height(10.dp))
        GlowButton("Jagah jodo", Modifier.fillMaxWidth(), Icons.Filled.Add, fill = Color.White) {
            Services.store.addSpace(name, kind)
            name = ""
        }
        if (spaces.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Txt("Meri jagah", 11, FontWeight.Bold, caps = true)
            spaces.forEach { s ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Txt(s.name + "  |  " + s.kind, 14, FontWeight.Medium, modifier = Modifier.weight(1f))
                    SoftButton(if (confirm == s.id) "Pakka?" else "Hatao") {
                        if (confirm == s.id) { Services.store.removeSpace(s.id); confirm = "" } else confirm = s.id
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        SoftButton("Band karo", Modifier.fillMaxWidth()) { onClose() }
    }
}

@Composable
fun PlantCard(p: Plant, num: Int, modifier: Modifier, onClick: () -> Unit) {
    val style = lightStyle(p.light)
    val spec = remember(p.art, p.id) { Art.forPlant(p) }
    val spaceName = Services.store.spaceOf(p)?.name ?: ""
    NeoBox(modifier, fill = Color.White, corner = 20.dp, shadow = 4.dp, border = 3.dp, pad = PaddingValues(0.dp), onClick = onClick) {
        Box {
            PlantArt(spec, style.second, Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.Top) {
                NeoBox(fill = Color.White, corner = 8.dp, shadow = 2.dp, border = 2.dp, pad = PaddingValues(horizontal = 6.dp, vertical = 1.dp)) {
                    Txt(num.toString().padStart(2, '0'), 11, FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                if (p.light.isBlank()) Tag("Details aa rahi hain", PD.yellow) else if (p.notes.any { it.open }) Tag("Samasya", PD.red)
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(Color.Black))
        Column(Modifier.padding(10.dp)) {
            Txt(p.label(), 15, serif = true, caps = true)
            Txt(p.english, 11, FontWeight.Medium, PD.muted)
            if (spaceName.isNotBlank() || p.spot.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Txt(listOf(spaceName, p.spot).filter { it.isNotBlank() }.joinToString(" | "), 10, FontWeight.Bold, PD.muted, caps = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tag(style.first, style.second)
                Spacer(Modifier.weight(1f))
                val lvl = lightLevel(style.first)
                repeat(4) { i ->
                    Box(Modifier.padding(start = 2.dp).size(9.dp).background(if (i < lvl) PD.ink else Color.White).border(1.5.dp, Color.Black))
                }
            }
        }
    }
}

@Composable
fun PlantPicker(selected: String?, onPick: (String?) -> Unit) {
    val plants = Services.store.plants
    val spaces = Services.store.spaces
    var sp by remember { mutableStateOf<String?>(Services.store.get(selected)?.space?.takeIf { it.isNotBlank() }) }
    Txt("Kaun sa paudha?", 15, color = PD.muted)
    Spacer(Modifier.height(8.dp))
    if (spaces.isNotEmpty()) {
        SpaceChips(sp, { sp = it })
        Spacer(Modifier.height(8.dp))
    }
    val list = plants.filter { inSpace(it, sp, spaces) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("Naya / pata nahi", selected == null) { onPick(null) }
        list.forEach { p ->
            Pill(p.label() + (if (p.spot.isNotBlank()) " | " + p.spot else ""), selected == p.id) { onPick(p.id) }
        }
    }
}

@Composable
fun QuickAddCard(defaultSpace: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var bulk by remember { mutableStateOf(false) }
    var space by remember { mutableStateOf(defaultSpace) }
    var msg by remember { mutableStateOf("") }
    val mic = remember { MicController(ctx) }
    DisposableEffect(Unit) { onDispose { mic.stop() } }

    fun startDict() {
        msg = ""
        mic.start(
            done = { t ->
                text = t
                if (Regex("\\d|,|\\baur\\b|और").containsMatchIn(t)) bulk = true
            },
            fail = { msg = it }
        )
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { startDict() } else { msg = "Mic ki permission do." }
    }
    fun tapMic() {
        if (mic.listening) { mic.stop(); return }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startDict()
        else perm.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun addTyped() {
        val name = text.trim()
        if (name.isBlank()) return
        val ids = Adder.addPending(name, 1, space)
        Adder.fillOne(ids, name)
        msg = "\"" + name + "\" jud gaya. Details peeche se aa rahi hain."
        text = ""
    }

    fun addBulk() {
        val (kind, rest) = Bulk.extractSpace(text)
        val sp = if (kind != null) Adder.spaceIdFor(kind) else space
        val items = Bulk.parse(rest)
        if (items.isEmpty()) { msg = "Samajh nahi aaya. Aise likho: 5 tulsi, 3 gulab, 2 money plant"; return }
        var total = 0
        val pending = LinkedHashMap<String, MutableList<String>>()
        for ((q, name) in items) {
            val kb = Kb.find(name)
            if (kb != null) Adder.addKnown(kb, q, sp) else pending.getOrPut(name) { ArrayList() }.addAll(Adder.addPending(name, q, sp))
            total += q
        }
        if (pending.isNotEmpty()) Adder.fillMany(pending)
        msg = total.toString() + " paudhe jud gaye" + (if (pending.isNotEmpty()) ". " + pending.size + " naam AI se pehchan raha hoon." else ".")
        text = ""
    }

    val sugg = if (bulk) emptyList() else Kb.search(text, 6)
    Glass(Modifier.fillMaxWidth(), corner = 22.dp, fill = PD.cyan) {
        Txt("Likh kar jodo", 20, serif = true, caps = true)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Ek paudha", !bulk) { bulk = false }
            Pill("Bahut saare", bulk) { bulk = true }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PdField(
                text, { text = it; msg = "" },
                if (bulk) "Jaise: Terrace par 5 tulsi, 3 gulab, 2 money plant" else "Naam likho ya bolo: tul...",
                Modifier.weight(1f), singleLine = !bulk,
                onSend = { if (bulk) addBulk() else addTyped() }
            )
            Spacer(Modifier.width(10.dp))
            MicOrb(mic.listening, 46.dp) { tapMic() }
        }
        if (mic.listening) {
            Spacer(Modifier.height(6.dp))
            Txt(if (mic.partial.isBlank()) "Sun raha hoon..." else mic.partial, 13, FontWeight.Bold)
        }
        if (!bulk && sugg.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sugg.forEach { kb ->
                    Pill(kb.hindi + "  |  " + kb.english, false) {
                        Adder.addKnown(kb, 1, space)
                        msg = kb.hindi + " jud gaya."
                        text = ""
                    }
                }
            }
        }
        if (!bulk && text.trim().length >= 2) {
            Spacer(Modifier.height(10.dp))
            SoftButton("\"" + text.trim() + "\" hi jodo (AI details lega)", Modifier.fillMaxWidth()) { addTyped() }
        }
        Spacer(Modifier.height(12.dp))
        Txt("Jagah", 11, FontWeight.Bold, caps = true)
        Spacer(Modifier.height(6.dp))
        SpaceAssign(space) { space = it }
        if (bulk) {
            Spacer(Modifier.height(12.dp))
            GlowButton("Sab jodo", Modifier.fillMaxWidth(), Icons.Filled.Add, fill = Color.White) { addBulk() }
            Spacer(Modifier.height(6.dp))
            Txt("Tip: jagah ka naam bhi likh/bol sakte ho. Jaise: \"Terrace par 5 tulsi aur 3 gulab\".", 11, FontWeight.Medium)
        }
        if (msg.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Txt(msg, 13, FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        SoftButton("Band karo", Modifier.fillMaxWidth()) { onClose() }
    }
}

@Composable
fun PlantsScreen(nav: NavController, startSpace: String?) {
    val plants = Services.store.plants
    val spaces = Services.store.spaces
    var sel by remember { mutableStateOf(if (startSpace == "manage" || startSpace == "add") null else startSpace) }
    var managing by remember { mutableStateOf(startSpace == "manage") }
    var adding by remember { mutableStateOf(startSpace == "add") }
    var query by remember { mutableStateOf("") }

    val shown = plants.filter {
        inSpace(it, sel, spaces) && (query.isBlank() || it.hindi.contains(query, true) || it.english.contains(query, true) ||
            it.nick.contains(query, true) || it.spot.contains(query, true))
    }

    Aurora {
        Column(Modifier.fillMaxSize()) {
            TopBar("Mere paudhe (" + shown.size + ")", { nav.popBackStack() })
            LazyColumn(
                Modifier.weight(1f).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 40.dp)
            ) {
                item {
                    Column {
                        SpaceChips(sel, { sel = it })
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftButton(if (managing) "Jagah band karo" else "Jagah banao / hatao") { managing = !managing }
                            SoftButton(if (adding) "Jodna band karo" else "Likh kar jodo") { adding = !adding }
                        }
                    }
                }
                if (managing) item { SpaceManagerCard { managing = false } }
                if (adding) item {
                    val cur = sel
                    QuickAddCard(if (cur != null && cur != "none") cur else "") { adding = false }
                }
                if (plants.size > 6) item { PdField(query, { query = it }, "Paudha dhundho...", Modifier.fillMaxWidth()) }
                if (shown.isEmpty()) item { Txt("Yahan abhi koi paudha nahi.", 15, color = PD.muted) }
                itemsIndexed(shown.chunked(2)) { ri, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEachIndexed { ci, p ->
                            PlantCard(p, ri * 2 + ci + 1, Modifier.weight(1f)) { nav.navigate("plant/" + p.id) }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun PlantDetailScreen(nav: NavController, id: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val plant = Services.store.get(id)
    if (plant == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    val month = remember { currentMonth() }
    val kb = remember(plant.hindi, plant.english) { Kb.forPlant(plant) }
    val spec = remember(plant.art, plant.id) { Art.forPlant(plant) }
    val style = lightStyle(plant.light)
    var confirmDelete by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var nick by remember(plant.id) { mutableStateOf(plant.nick) }
    var spot by remember(plant.id) { mutableStateOf(plant.spot) }
    val openNote = plant.notes.lastOrNull { it.open }
    val spaceName = Services.store.spaceOf(plant)?.name ?: ""

    val sway = remember { Animatable(0f) }
    val idle = rememberInfiniteTransition(label = "idle")
    val idleSway = idle.animateFloat(
        initialValue = -1.1f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "idleSway"
    )
    val tick = rememberHaptic()
    fun saveArt(s: ArtSpec) { Services.store.update(plant.copy(art = s.encode())) }

    Page(plant.label(), { nav.popBackStack() }) {
        NeoBox(Modifier.fillMaxWidth(), fill = style.second, corner = 28.dp, shadow = 7.dp, border = 3.5.dp, pad = PaddingValues(0.dp)) {
            Box {
                PlantArt(
                    spec, style.second,
                    Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        tick()
                        scope.launch {
                            sway.snapTo(9f)
                            sway.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 80f))
                        }
                    },
                    sway = { sway.value + idleSway.value }
                )
                Row(Modifier.padding(12.dp)) {
                    Tag(style.first, Color.White)
                    if (spaceName.isNotBlank()) { Spacer(Modifier.width(6.dp)); Tag(spaceName, Color.White) }
                    if (plant.spot.isNotBlank()) { Spacer(Modifier.width(6.dp)); Tag(plant.spot, Color.White) }
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(12.dp)) { Tag("Chhuo, hilega", Color.White) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp) {
            Txt(plant.label(), 28, serif = true, caps = true)
            Txt(plant.english + (if (plant.nick.isNotBlank()) " | " + plant.hindi else ""), 13, FontWeight.Medium, PD.muted)
            Spacer(Modifier.height(14.dp))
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

        Spacer(Modifier.height(16.dp))
        Glass(Modifier.fillMaxWidth(), corner = 20.dp, fill = PD.cyan) {
            Txt("Jagah", 11, FontWeight.Bold, caps = true)
            Spacer(Modifier.height(6.dp))
            SpaceAssign(plant.space) { Services.store.update(plant.copy(space = it)) }
        }
        Spacer(Modifier.height(12.dp))
        Glass(Modifier.fillMaxWidth(), corner = 20.dp, fill = PD.purple) {
            Txt("Drawing apni pasand ki", 11, FontWeight.Bold, caps = true)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                POT_COLORS.forEach { c ->
                    Box(
                        Modifier.padding(end = 10.dp).size(34.dp).clip(CircleShape)
                            .background(Color(0xFF000000L or c.toLong()))
                            .border(if (spec.potHex == c) 4.dp else 2.dp, Color.Black, CircleShape)
                            .clickable { saveArt(spec.copy(potHex = c)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SoftButton("Naya look (drawing badlo)") {
                saveArt(spec.copy(seed = (spec.seed * 31 + 17) % 99991 + 1, potStyle = (spec.potStyle + 1) % 4))
            }
        }
        Spacer(Modifier.height(12.dp))
        if (!editing) {
            SoftButton("Nickname aur jagah ka naam badlo", Modifier.fillMaxWidth()) { editing = true }
        } else {
            Glass(Modifier.fillMaxWidth(), corner = 20.dp, fill = PD.green) {
                Txt("Kaun si " + plant.hindi + "?", 15, FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                PdField(nick, { nick = it }, "Nickname, jaise: Chhat wali Tulsi", Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                PdField(spot, { spot = it }, "Kona/jagah, jaise: left, gate ke paas", Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GlowButton("Save", Modifier.fillMaxWidth(), fill = Color.White) {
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
