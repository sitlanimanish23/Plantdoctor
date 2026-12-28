package com.stwstudio.plantdoctor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ======================= data =======================

val ART_STRUCTS = setOf("branch", "rosette", "vine", "arch", "column", "bulb", "petiole")
val ART_LEAVES = setOf("oval", "lance", "heart", "round", "sword", "blade", "serrated", "split", "paddle", "compound")
val ART_FLOWERS = setOf("none", "star", "round", "rose", "pom", "daisy", "trumpet", "cluster", "spike", "spathe", "pinwheel")
val ART_FRUITS = setOf("none", "lemon", "chilli", "tomato")
val ART_EXTRAS = setOf("bands", "teeth", "var", "fat", "palm", "fern", "lily", "stripe", "tall", "red", "short", "jade", "adenium", "plumeria")
val POT_COLORS = intArrayOf(0xFF7A59, 0x4F8CFF, 0xFFE500, 0xFF8FB1, 0x8DF53A, 0xC4B1FF, 0xFFFFFF, 0xFF4F6D)

data class ArtSpec(
    val structure: String = "branch",
    val leaf: String = "oval",
    val leafHex: Int = 0x3FAE4A,
    val flower: String = "none",
    val flowerHex: Int = 0xFFFFFF,
    val fruit: String = "none",
    val fruitHex: Int = 0xE53935,
    val potHex: Int = 0xFF7A59,
    val potStyle: Int = 0,
    val seed: Int = 1,
    val extra: String = ""
) {
    fun encode(): String = listOf(
        structure, leaf, hex6(leafHex), flower, hex6(flowerHex), fruit, hex6(fruitHex), hex6(potHex),
        potStyle.toString(), seed.toString(), extra
    ).joinToString(",")

    companion object {
        fun decode(s: String): ArtSpec? {
            val p = s.split(",")
            if (p.size < 10) return null
            return try {
                ArtSpec(
                    p[0], p[1], p[2].toInt(16), p[3], p[4].toInt(16), p[5], p[6].toInt(16), p[7].toInt(16),
                    p[8].toInt(), p[9].toInt(), if (p.size > 10) p[10] else ""
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

private fun hex6(v: Int): String = (v and 0xFFFFFF).toString(16).padStart(6, '0')

fun parseHex(s: String?): Int? {
    if (s == null) return null
    val t = s.trim().removePrefix("#")
    if (t.length != 6) return null
    return t.toIntOrNull(16)
}

object Art {
    private const val RECIPE_TEXT = """
tulsi|branch|serrated|3FAE4A|spike|9B59D0|none|000000|
gulab|branch|compound|2F9E44|rose|E8344E|none|000000|
mogra|branch|oval|2E8B4A|star|FFFFFF|none|000000|
money plant|vine|heart|5DBB3A|none|000000|none|000000|var
snake plant|rosette|sword|2E8B57|none|000000|none|000000|bands
zz plant|arch|oval|1F8A4C|none|000000|none|000000|fat
ghritkumari|rosette|lance|6DBE6A|none|000000|none|000000|teeth
jade plant|bulb|round|4CAF50|none|000000|none|000000|jade
peace lily|rosette|lance|1E7B45|spathe|FFFFFF|none|000000|lily
areca palm|arch|lance|4FB04E|none|000000|none|000000|palm
spider plant|rosette|blade|6CC24A|none|000000|none|000000|stripe
rubber plant|petiole|paddle|1D5E3A|none|000000|none|000000|red
monstera|petiole|split|2E9E5B|none|000000|none|000000|
guldaudi|branch|serrated|3A9E3F|daisy|F6B6E3|none|000000|
gudhal|branch|serrated|2E8B3A|trumpet|FF2D4F|none|000000|
genda|branch|serrated|3A9E3F|pom|FF9F1C|none|000000|
bougainvillea|branch|oval|3C9A4A|cluster|E0218A|none|000000|
chameli|branch|oval|2E8B4A|star|FFFFFF|none|000000|
adenium|bulb|lance|2E8B4A|pinwheel|FF5D8F|none|000000|adenium
nau baje ka phool|branch|round|58B848|round|FF4FA3|none|000000|short
kadi patta|branch|compound|2D8A3E|none|000000|none|000000|
pudina|branch|serrated|3FBF5B|none|000000|none|000000|
nimbu|branch|oval|2F9E44|none|000000|lemon|FFE500|
mirchi|branch|lance|2E9E3E|none|000000|chilli|E5252A|
tamatar|branch|compound|3E9B3E|none|000000|tomato|E53935|
fern|arch|oval|3CB04A|none|000000|none|000000|fern
kaktus|column|none|3E9B5A|round|FF5DA2|none|000000|
aboli|branch|oval|3B9A4C|pinwheel|FF8A3D|none|000000|
sadabahar|branch|oval|2E8B4A|round|FF7FB5|none|000000|
rugmini|branch|oval|2F8F46|cluster|FF3B30|none|000000|
champa|bulb|paddle|2E8B57|pinwheel|FFFFFF|none|000000|plumeria
lemongrass|rosette|blade|8BC34A|none|000000|none|000000|tall
rajnigandha|rosette|blade|4FA84A|spike|FFFFFF|none|000000|tall
kaner|branch|lance|2E8B3A|star|FF6FA5|none|000000|
madhumalti|vine|oval|3E9B3E|cluster|FF4F7B|none|000000|
tagar|branch|oval|1F7A3C|star|FFFFFF|none|000000|
dahlia|branch|serrated|2F8F3E|pom|E91E8C|none|000000|
petunia|branch|oval|4CAF50|trumpet|B14FE0|none|000000|short
zinnia|branch|oval|3A9E3F|daisy|FF6B35|none|000000|
cosmos|branch|lance|4FB04E|daisy|FF8FB1|none|000000|
gulmehndi|branch|lance|3E9B3E|round|FF5DA2|none|000000|
canna|petiole|paddle|2E8B57|trumpet|FF5A1F|none|000000|
geranium|branch|round|3E9B3E|round|E8344E|none|000000|
lantana|branch|serrated|3A9E3F|cluster|FF9F1C|none|000000|
gerbera|rosette|serrated|3A9E3F|daisy|FF6B35|none|000000|
orchid|rosette|paddle|2E8B57|pinwheel|C26BFF|none|000000|
surajmukhi|branch|heart|3A9E3F|daisy|FFD43B|none|000000|big
gaillardia|branch|lance|3E9B3E|daisy|E8344E|none|000000|
hydrangea|branch|oval|2E8B57|cluster|6EA8FF|none|000000|
lavender|branch|lance|7A9E5A|spike|8E6FE0|none|000000|
pansy|branch|round|3E9B3E|round|8E44AD|none|000000|short
dracaena|bulb|lance|2E8B57|none|000000|none|000000|
croton|branch|paddle|D9731A|none|000000|none|000000|
calathea|branch|paddle|2F7A4A|none|000000|none|000000|bands
philodendron|petiole|heart|2E8B57|none|000000|none|000000|
syngonium|petiole|heart|6CC24A|none|000000|none|000000|
anthurium|petiole|heart|1F7A45|spathe|E8344E|none|000000|
aglaonema|rosette|lance|2F7A4A|none|000000|none|000000|var
dieffenbachia|petiole|paddle|3E9B3E|none|000000|none|000000|var
parlor palm|arch|lance|3FA34D|none|000000|none|000000|palm
english ivy|vine|heart|2F7A4A|none|000000|none|000000|
tradescantia|vine|oval|8E44AD|none|000000|none|000000|
coleus|branch|serrated|B5338A|none|000000|none|000000|
begonia|branch|heart|2E8B57|round|FF6FA5|none|000000|
lal pari|branch|oval|2E8B3A|cluster|E0201C|none|000000|
kalanchoe|branch|round|3E9B5A|cluster|FF7A30|none|000000|
echeveria|rosette|paddle|8FBF9F|none|000000|none|000000|short
haworthia|rosette|lance|2E7D4F|none|000000|none|000000|short+bands
thor|column|none|4CAF70|none|000000|none|000000|
dhaniya|branch|compound|5CBF4A|cluster|FFFFFF|none|000000|short
methi|branch|round|4FB04E|none|000000|none|000000|short
ajwain|branch|serrated|5CBF4A|none|000000|none|000000|
krishna tulsi|branch|serrated|6B3FA0|spike|C9A6FF|none|000000|
ashwagandha|branch|oval|5E9E4A|none|000000|tomato|FF9F1C|
giloy|vine|heart|3E9B3E|none|000000|none|000000|
brahmi|branch|round|5CBF4A|star|FFFFFF|none|000000|short
karela|vine|serrated|3E9B3E|star|FFD43B|none|000000|
baingan|branch|paddle|5E8E4A|star|9B59D0|tomato|6A1B9A|
bhindi|branch|serrated|3E9B3E|trumpet|FFF176|chilli|7CB342|
palak|rosette|oval|2E8B3A|none|000000|none|000000|short
adrak|rosette|blade|3E9B3E|none|000000|none|000000|tall
haldi|rosette|lance|2E9E4A|spike|FF8FB1|none|000000|
strawberry|branch|serrated|2E8B3A|star|FFFFFF|tomato|E53935|short
anar|branch|lance|3E9B3E|trumpet|FF5A1F|tomato|D32F2F|
bodhi|petiole|heart|3E9B3E|none|000000|none|000000|
lucky bamboo|column|none|6BBF59|none|000000|none|000000|plain
harsingar|branch|lance|3E8B3A|star|FFFFFF|none|000000|
kela|petiole|paddle|4CAF50|none|000000|none|000000|
"""

    val recipes: Map<String, ArtSpec> by lazy {
        val m = HashMap<String, ArtSpec>()
        for (line in RECIPE_TEXT.trim().lines()) {
            val f = line.split("|")
            if (f.size < 8) continue
            m[f[0].trim()] = ArtSpec(
                structure = f[1], leaf = f[2], leafHex = f[3].toInt(16), flower = f[4], flowerHex = f[5].toInt(16),
                fruit = f[6], fruitHex = f[7].toInt(16), extra = if (f.size > 8) f[8].trim() else ""
            )
        }
        m
    }

    fun seedOf(id: String): Int = (id.hashCode().toLong() and 0x7FFFFFFFL).toInt() % 100000 + 1

    private fun pickPot(seed: Int): Pair<Int, Int> {
        val r = ArtRng(seed * 7 + 3)
        val pot = POT_COLORS[(r.f() * POT_COLORS.size).toInt().coerceIn(0, POT_COLORS.size - 1)]
        return pot to (r.f() * 4).toInt().coerceIn(0, 3)
    }

    /** Paudhe ka asli "look": library recipe + AI ne photo se jo dekha. */
    fun build(plantId: String, kb: KbPlant?, lookIn: JSONObject?): ArtSpec {
        val look = lookIn ?: Learned.lookOf(kb)
        val seed = seedOf(plantId)
        val rec = kb?.let { recipes[it.hindi.lowercase()] }
        var base = rec ?: ArtSpec(leafHex = 0x2F9E44 + (seed % 5) * 0x050A03)
        if (look != null) {
            if (rec == null) {
                val st = look.optString("structure"); if (st in ART_STRUCTS) base = base.copy(structure = st)
                val lf = look.optString("leaf"); if (lf in ART_LEAVES) base = base.copy(leaf = lf)
                val fl = look.optString("flower"); if (fl in ART_FLOWERS) base = base.copy(flower = fl)
                val fr = look.optString("fruit"); if (fr in ART_FRUITS) base = base.copy(fruit = fr)
                val ex = look.optString("extra").split("+", ",", " ").filter { it in ART_EXTRAS }.joinToString("+")
                base = base.copy(extra = ex)
            }
            parseHex(look.optString("leaf_hex"))?.let { base = base.copy(leafHex = it) }
            if (base.flower != "none") parseHex(look.optString("flower_hex"))?.let { base = base.copy(flowerHex = it) }
            if (base.fruit != "none") parseHex(look.optString("fruit_hex"))?.let { base = base.copy(fruitHex = it) }
        }
        val pp = pickPot(seed)
        val pot = parseHex(look?.optString("pot_hex")) ?: pp.first
        return base.copy(seed = seed, potHex = pot, potStyle = pp.second)
    }

    fun forPlant(p: Plant): ArtSpec {
        if (p.art.isNotBlank()) ArtSpec.decode(p.art)?.let { return it }
        return build(p.id, Kb.forPlant(p), null)
    }
}

// ======================= generator =======================

class Cmd(val kind: Int, val pts: FloatArray, val fill: Int, val lw: Float, val color: Int) {
    var path: Path? = null
}

class ArtLayers(val back: List<Cmd>, val pot: List<Cmd>, val front: List<Cmd>)

class ArtRng(seed: Int) {
    private var s: Long = (seed.toLong() * 2654435761L + 12345L) and 0xFFFFFFFFL
    fun f(): Double {
        s = (s * 1664525L + 1013904223L) and 0xFFFFFFFFL
        return s.toDouble() / 4294967296.0
    }
    fun r(a: Double, b: Double): Double = a + (b - a) * f()
}

private data class P(val x: Double, val y: Double)

private fun shade(c: Int, f: Double): Int {
    val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
    fun cl(v: Int): Int = max(0, min(255, (v * f).toInt()))
    return (cl(r) shl 16) or (cl(g) shl 8) or cl(b)
}

private fun mix(c: Int, d: Int, t: Double): Int {
    fun ch(s: Int): Int { val a = (c shr s) and 255; val b = (d shr s) and 255; return (a + (b - a) * t).toInt() }
    return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun tx(pts: List<P>, x: Double, y: Double, ang: Double): List<P> {
    val ca = cos(ang); val sa = sin(ang)
    return pts.map { P(x + (it.x * ca - it.y * sa), y + (it.x * sa + it.y * ca)) }
}

private fun nn(v: Double): Double = if (v < 0.0) 0.0 else v

private fun prof(kind: String, t: Double): Double = when (kind) {
    "oval" -> nn(sin(PI * t)).pow(0.85)
    "lance" -> nn(sin(PI * t.pow(0.75))).pow(1.1)
    "sword" -> min(1.0, t * 8) * nn(1 - t.pow(3.0)).pow(0.6)
    "paddle" -> nn(sin(PI * t)).pow(0.6)
    "serrated" -> nn(sin(PI * t)).pow(0.85) * (1 + 0.1 * sin(t * PI * 12))
    "split" -> {
        var n = 0.0
        for (k in doubleArrayOf(0.3, 0.5, 0.7)) n += exp(-(((t - k) / 0.045).pow(2.0)))
        nn(sin(PI * t)).pow(0.8) * (1 - 0.7 * n)
    }
    else -> nn(sin(PI * t)).pow(0.85)
}

private fun leafPts(kind: String, ln: Double, w: Double): List<P> {
    val n0 = if (kind == "serrated") 30 else 16
    if (kind == "heart") {
        val p = ArrayList<P>()
        for (i in 0 until n0 * 2) {
            val th = 2 * PI * i / (n0 * 2)
            val x = 16 * sin(th).pow(3.0)
            val y = 13 * cos(th) - 5 * cos(2 * th) - 2 * cos(3 * th) - cos(4 * th)
            p.add(P(x / 16 * w / 2, -(5 - y) / 22 * ln))
        }
        return p
    }
    if (kind == "round") {
        return (0 until 20).map { i -> P(ln / 2 * sin(2 * PI * i / 20), -ln / 2 - ln / 2 * cos(2 * PI * i / 20)) }
    }
    val left = (0..n0).map { i -> P(-prof(kind, i.toDouble() / n0) * w / 2, -ln * i / n0) }
    val right = (n0 downTo 0).map { i -> P(prof(kind, i.toDouble() / n0) * w / 2, -ln * i / n0) }
    return left + right
}

private fun bladePts(ln: Double, w: Double, bend: Double): Pair<List<P>, List<P>> {
    val n = 12
    val cl = (0..n).map { i -> P(bend * (i.toDouble() / n).pow(2.0) * ln, -ln * i / n * (1 - 0.15 * abs(bend))) }
    val left = ArrayList<P>(); val right = ArrayList<P>()
    for ((i, c) in cl.withIndex()) {
        val t = i.toDouble() / n
        val ww = w / 2 * (1 - t).pow(0.7) * min(1.0, t * 6 + 0.35)
        left.add(P(c.x - ww, c.y)); right.add(P(c.x + ww, c.y))
    }
    return (left + right.reversed()) to cl
}

class ArtGen(private val sp: ArtSpec) {
    private val r = ArtRng(sp.seed)
    private val back = ArrayList<Cmd>()
    private val pot = ArrayList<Cmd>()
    private val front = ArrayList<Cmd>()
    private val lc = sp.leafHex
    private val dark = shade(sp.leafHex, 0.62)
    private val stem = shade(sp.leafHex, 0.7)
    private val ink = 0x0D0D0D

    private fun flat(pts: List<P>): FloatArray {
        val a = FloatArray(pts.size * 2)
        for ((i, p) in pts.withIndex()) { a[i * 2] = p.x.toFloat(); a[i * 2 + 1] = p.y.toFloat() }
        return a
    }
    private fun poly(l: MutableList<Cmd>, pts: List<P>, fill: Int, lw: Double = 1.4) { l.add(Cmd(0, flat(pts), fill, lw.toFloat(), 0)) }
    private fun line(l: MutableList<Cmd>, pts: List<P>, color: Int, lw: Double) { l.add(Cmd(1, flat(pts), 0, lw.toFloat(), color)) }
    private fun circ(l: MutableList<Cmd>, x: Double, y: Double, rad: Double, fill: Int, lw: Double = 1.2) {
        l.add(Cmd(2, floatArrayOf(x.toFloat(), y.toFloat(), rad.toFloat()), fill, lw.toFloat(), 0))
    }
    private fun tube(l: MutableList<Cmd>, pts: List<P>, lw: Double, color: Int) { line(l, pts, ink, lw + 2.2); line(l, pts, color, lw) }
    private fun pt(x: Double, y: Double) = P(x, y)

    private fun leafSize(kind: String): Pair<Double, Double> = when (kind) {
        "oval" -> 11.0 to 7.0
        "lance" -> 14.0 to 5.0
        "heart" -> 11.0 to 10.5
        "round" -> 7.0 to 7.0
        "serrated" -> 10.5 to 6.5
        "paddle" -> 16.0 to 7.0
        "compound" -> 14.0 to 12.0
        "sword" -> 30.0 to 7.0
        "blade" -> 30.0 to 4.0
        "split" -> 22.0 to 22.0
        else -> 11.0 to 7.0
    }

    private fun leaf(l: MutableList<Cmd>, kind: String, x: Double, y: Double, ang: Double, ln: Double, w: Double,
                     col0: Int? = null, mid: Boolean = true, opts: String = "") {
        val col = col0 ?: lc
        if (kind == "compound") { compound(l, x, y, ang, ln, w, col); return }
        if (kind == "blade") {
            val (pts, _) = bladePts(ln, w, 0.0)
            poly(l, tx(pts, x, y, ang), col)
            return
        }
        poly(l, tx(leafPts(kind, ln, w), x, y, ang), col)
        if (mid && kind != "round") line(l, tx(listOf(pt(0.0, 0.0), pt(0.0, -ln * 0.82)), x, y, ang), shade(col, 0.6), 0.7)
        if ("bands" in opts) {
            for (t in doubleArrayOf(0.2, 0.36, 0.52, 0.68, 0.84)) {
                val ww = prof(kind, t) * w / 2 * 0.85
                line(l, tx(listOf(pt(-ww, -ln * t), pt(ww, -ln * t - 1.2)), x, y, ang), shade(col, 0.55), 0.9)
            }
        }
        if ("teeth" in opts) {
            for (t in doubleArrayOf(0.2, 0.35, 0.5, 0.65, 0.8)) {
                val ww = prof(kind, t) * w / 2
                for (sd in intArrayOf(-1, 1)) {
                    val q = tx(listOf(pt(sd * ww, -ln * t)), x, y, ang)[0]
                    circ(l, q.x, q.y, 0.55, 0xFFFFFF, 0.5)
                }
            }
        }
        if ("var" in opts) {
            for ((k, t) in doubleArrayOf(0.35, 0.65).withIndex()) {
                val sgn = if (k % 2 == 0) 1.0 else -1.0
                val q = tx(listOf(pt(sgn * w * 0.12, -ln * t)), x, y, ang)[0]
                circ(l, q.x, q.y, w * 0.1, 0xF4E96B, 0.0)
            }
        }
    }

    private fun compound(l: MutableList<Cmd>, x: Double, y: Double, ang: Double, ln: Double, w: Double, col: Int) {
        line(l, tx(listOf(pt(0.0, 0.0), pt(0.0, -ln)), x, y, ang), stem, 0.9)
        for (t in doubleArrayOf(0.3, 0.62)) {
            for (sd in intArrayOf(-1, 1)) {
                val q = tx(listOf(pt(0.0, -ln * t)), x, y, ang)[0]
                leaf(l, "oval", q.x, q.y, ang + sd * 0.95, ln * 0.5, ln * 0.3, col, false)
            }
        }
        val q = tx(listOf(pt(0.0, -ln * 0.92)), x, y, ang)[0]
        leaf(l, "oval", q.x, q.y, ang, ln * 0.55, ln * 0.32, col, false)
    }

    private fun flower(l: MutableList<Cmd>, kind: String, x: Double, y: Double, rr: Double, col: Int, a: Double = 0.0) {
        val d = shade(col, 0.72); val ye = 0xFFD43B
        when (kind) {
            "star" -> {
                for (k in 0 until 5) poly(l, tx(leafPts("lance", rr, rr * 0.8), x, y, a + k * 1.2566), col, 1.0)
                circ(l, x, y, rr * 0.2, ye, 0.8)
            }
            "round" -> {
                for (k in 0 until 5) {
                    val q = tx(listOf(pt(0.0, -rr * 0.55)), x, y, a + k * 1.2566)[0]
                    circ(l, q.x, q.y, rr * 0.48, col, 1.0)
                }
                circ(l, x, y, rr * 0.28, ye, 0.8)
            }
            "rose" -> {
                circ(l, x, y, rr, col, 1.2)
                circ(l, x + rr * 0.08, y - rr * 0.05, rr * 0.7, shade(col, 0.88), 0.9)
                circ(l, x - rr * 0.05, y + rr * 0.05, rr * 0.42, shade(col, 0.78), 0.9)
                line(l, listOf(pt(x - rr * 0.25, y), pt(x, y - rr * 0.25), pt(x + rr * 0.22, y)), d, 0.8)
            }
            "pom" -> {
                for (k in 0 until 10) {
                    val q = tx(listOf(pt(0.0, -rr * 0.68)), x, y, a + k * 0.6283)[0]
                    circ(l, q.x, q.y, rr * 0.36, col, 0.9)
                }
                for (k in 0 until 6) {
                    val q = tx(listOf(pt(0.0, -rr * 0.34)), x, y, a + 0.3 + k * 1.047)[0]
                    circ(l, q.x, q.y, rr * 0.3, if (col != 0xFFFFFF) shade(col, 1.1) else col, 0.7)
                }
                circ(l, x, y, rr * 0.16, d, 0.6)
            }
            "daisy" -> {
                for (k in 0 until 12) poly(l, tx(leafPts("oval", rr, rr * 0.3), x, y, a + k * 0.5236), col, 0.8)
                circ(l, x, y, rr * 0.28, ye, 0.9)
            }
            "trumpet" -> {
                for (k in 0 until 5) poly(l, tx(leafPts("oval", rr, rr * 0.95), x, y, a + k * 1.2566), col, 1.1)
                circ(l, x, y, rr * 0.2, d, 0.6)
                val e = tx(listOf(pt(0.0, -rr * 0.9)), x, y, a + 0.9)[0]
                line(l, listOf(pt(x, y), pt(e.x, e.y)), 0xFFD43B, 1.0)
                circ(l, e.x, e.y, rr * 0.1, 0xFFD43B, 0.6)
            }
            "cluster" -> {
                val offs = arrayOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(-1.0, 0.5), doubleArrayOf(1.0, 0.5), doubleArrayOf(-0.5, -0.8),
                    doubleArrayOf(0.5, -0.8), doubleArrayOf(0.0, 1.2), doubleArrayOf(-1.1, -0.2))
                for (o in offs) circ(l, x + o[0] * rr * 0.55, y + o[1] * rr * 0.5, rr * 0.36, col, 0.9)
            }
            "spike" -> {
                for (i in 0 until 6) {
                    val yy = y - i * rr * 0.5
                    for (sd in intArrayOf(-1, 1)) poly(l, tx(leafPts("oval", rr * 0.55, rr * 0.38), x, yy, sd * 1.2), col, 0.8)
                }
                circ(l, x, y - 6 * rr * 0.5, rr * 0.22, col, 0.8)
            }
            "spathe" -> {
                poly(l, tx(leafPts("lance", rr * 2.4, rr * 1.5), x, y, a), col, 1.2)
                poly(l, tx(leafPts("oval", rr * 1.0, rr * 0.4), x, y - rr * 0.2, a), 0xF2C94C, 0.9)
            }
            "pinwheel" -> {
                for (k in 0 until 5) poly(l, tx(leafPts("paddle", rr, rr * 0.62), x, y, a + k * 1.2566 + 0.25), col, 1.0)
                circ(l, x, y, rr * 0.2, 0xFFD43B, 0.8)
            }
        }
    }

    private fun fruit(l: MutableList<Cmd>, kind: String, x: Double, y: Double, rr: Double, col: Int) {
        when (kind) {
            "lemon" -> poly(l, tx(leafPts("oval", rr * 2.1, rr * 1.5), x, y, 1.57), col, 1.1)
            "chilli" -> {
                poly(l, listOf(pt(x - rr * .3, y), pt(x + rr * .3, y), pt(x + rr * .6, y + rr * 2.0), pt(x + rr * .1, y + rr * 3.0), pt(x - rr * .1, y + rr * 2.0)), col, 1.1)
                circ(l, x, y, rr * 0.33, 0x2E7D32, 0.7)
            }
            "tomato" -> {
                circ(l, x, y, rr * 1.2, col, 1.2)
                for (k in 0 until 5) poly(l, tx(leafPts("lance", rr * 0.7, rr * 0.4), x, y - rr * 1.0, k * 1.2566), 0x2E7D32, 0.6)
            }
        }
    }

    private fun potDraw() {
        val l = pot; val c = sp.potHex; val cx = 50.0; val top = 70.0
        val wt = 38.0; val wb = 27.0; val h = 24.0
        val body = listOf(pt(cx - wt / 2 + 2, top + 4), pt(cx + wt / 2 - 2, top + 4), pt(cx + wb / 2, top + h), pt(cx - wb / 2, top + h))
        poly(l, body.map { P(it.x + 3, it.y + 3) }, ink, 0.0)
        poly(l, body, c, 1.6)
        when (sp.potStyle % 4) {
            1 -> for (k in intArrayOf(-8, -3, 3, 8)) line(l, listOf(pt(cx + k, top + 5), pt(cx + k * 0.72, top + h - 1)), shade(c, 0.6), 1.2)
            2 -> for (k in intArrayOf(-7, 0, 7)) circ(l, cx + k, top + 14, 2.4, 0xFFFFFF, 1.0)
            3 -> poly(l, listOf(pt(cx - 15.5, top + 12), pt(cx + 15.5, top + 12), pt(cx + 14.3, top + 17), pt(cx - 14.3, top + 17)), mix(c, 0xFFFFFF, 0.55), 1.0)
        }
        val rim = listOf(pt(cx - wt / 2 - 1.5, top), pt(cx + wt / 2 + 1.5, top), pt(cx + wt / 2 + 1.5, top + 6), pt(cx - wt / 2 - 1.5, top + 6))
        poly(l, rim.map { P(it.x + 3, it.y + 3) }, ink, 0.0)
        poly(l, rim, if (c != 0xFFFFFF) shade(c, 1.12) else shade(c, 0.96), 1.6)
    }

    private fun quad(p0: P, c: P, p2: P, n: Int): List<P> = (0..n).map { k ->
        val t = k.toDouble() / n
        P((1 - t).pow(2.0) * p0.x + 2 * (1 - t) * t * c.x + t * t * p2.x, (1 - t).pow(2.0) * p0.y + 2 * (1 - t) * t * c.y + t * t * p2.y)
    }

    private fun tang(a: P, b: P): Double = atan2(b.x - a.x, -(b.y - a.y))

    fun generate(): ArtLayers {
        when (sp.structure) {
            "rosette" -> stRosette()
            "vine" -> stVine()
            "arch" -> stArch()
            "column" -> stColumn()
            "bulb" -> stBulb()
            "petiole" -> stPetiole()
            else -> stBranch()
        }
        potDraw()
        return ArtLayers(back, pot, front)
    }

    private fun stBranch() {
        val ex = sp.extra
        val short = "short" in ex
        val n = if (short) 8 else 4 + (r.f() * 3).toInt()
        val hh = if (short) 20.0 else 34.0
        val (lk, wk) = leafSize(sp.leaf)
        val tips = ArrayList<P>()
        for (i in 0 until n) {
            val ang = (-34 + 68.0 * i / (n - 1) + r.r(-5.0, 5.0)) * PI / 180
            val h = hh * r.r(0.72, 1.0)
            val tip = P(50 + sin(ang) * h * 0.85, 70 - cos(ang) * h)
            val ctrl = P(50 + sin(ang * 0.35) * h * 0.4, 70 - h * 0.55)
            val pts = quad(P(50.0, 70.0), ctrl, tip, 8)
            tube(back, pts, 1.7, stem)
            val m = if (short) 2 else if (sp.leaf == "compound") 3 else 4
            for (k in 0 until m) {
                val t = 0.3 + 0.62 * k / (m - 1)
                val j = min(7, (t * 8).toInt())
                val sd = if (k % 2 == 0) 1 else -1
                val f = 1 - 0.22 * t
                leaf(back, sp.leaf, pts[j].x, pts[j].y, tang(pts[j], pts[j + 1]) + sd * 0.95, lk * f, wk * f, null, true, ex)
            }
            leaf(back, sp.leaf, tip.x, tip.y, tang(pts[7], tip), lk * 0.8, wk * 0.8, null, false, ex)
            if (sp.fruit != "none" && i % 2 == 0) {
                val q = pts[5]
                line(back, listOf(q, P(q.x + 3, q.y + 4)), stem, 0.9)
                fruit(back, sp.fruit, q.x + 3, q.y + 4.5, 2.4, sp.fruitHex)
            }
            tips.add(tip)
        }
        if (sp.flower != "none") {
            val fr = ArtRng(sp.seed + 99)
            var big = when (sp.flower) {
                "rose" -> 5.4; "trumpet" -> 7.4; "pom" -> 5.2; "daisy" -> 5.6; "star" -> 3.6; "round" -> 4.2
                "pinwheel" -> 4.6; "cluster" -> 4.4; "spike" -> 3.0; "spathe" -> 3.6; else -> 4.5
            }
            if ("big" in ex) big *= 1.5
            for (tip in tips) {
                val a = fr.r(0.0, 1.0)
                if (sp.flower == "spike") flower(back, "spike", tip.x, tip.y - 1, big, sp.flowerHex)
                else flower(back, sp.flower, tip.x, tip.y - 3, big, sp.flowerHex, a)
            }
        }
    }

    private fun stRosette() {
        val ex = sp.extra
        val n = 7 + (r.f() * 4).toInt()
        val tall = if ("tall" in ex) 1.25 else 1.0
        var (lk, wk) = leafSize(sp.leaf)
        if (sp.leaf == "lance") { lk = 27.0; wk = 9.5 }
        val sc = if ("short" in ex) 0.7 else 1.0
        lk *= sc; wk *= sc
        val spread = when (sp.leaf) { "sword" -> 40.0; "lance" -> 75.0; "blade" -> 68.0; else -> 55.0 }
        val order = (0 until n).sortedBy { -abs(it.toDouble() / (n - 1) - 0.5) }
        for (i in order) {
            val u = i.toDouble() / (n - 1) - 0.5
            val ang = (u * 2 * spread + r.r(-4.0, 4.0)) * PI / 180
            val ln = lk * (1.0 - 0.45 * abs(u)) * r.r(0.85, 1.05) * tall
            val x0 = 50 + u * 6
            if (sp.leaf == "blade") {
                val bend = 0.5 * (if (u >= 0) 1 else -1) * (0.5 + abs(u))
                val (pts, cl) = bladePts(ln, 4.2 * sc, bend * 0.9)
                poly(back, tx(pts, x0, 70.0, ang * 0.55), lc, 1.4)
                if ("stripe" in ex) line(back, tx(cl, x0, 70.0, ang * 0.55), 0xF2F2C8, 0.9)
            } else {
                leaf(back, sp.leaf, x0, 70.0, ang, ln, wk, null, true, ex)
            }
        }
        if ("lily" in ex) {
            for (sd in intArrayOf(-1, 1)) {
                val tipx = 50.0 + sd * 9; val tipy = 70.0 - 40.0
                tube(back, listOf(P(50.0 + sd * 2, 70.0), P(50.0 + sd * 6, 55.0), P(tipx, tipy)), 1.3, stem)
                flower(back, "spathe", tipx, tipy + 1, 4.2, 0xFFFFFF, sd * 0.25)
            }
        }
        if (sp.flower != "none" && "lily" !in ex) {
            val hs = if ("short" in ex) 0.7 else 1.0
            for ((sd, hh) in listOf(-1 to 44.0, 1 to 36.0)) {
                val tipx = 50.0 + sd * 7; val tipy = 70.0 - hh * hs
                tube(back, listOf(P(50.0 + sd * 2, 70.0), P(50.0 + sd * 4, 56.0), P(tipx, tipy)), 1.3, stem)
                val rad = when (sp.flower) { "spike" -> 3.4; "daisy" -> 5.4; "pinwheel" -> 5.0; else -> 4.6 }
                if (sp.flower == "spike") flower(back, "spike", tipx, tipy, rad, sp.flowerHex)
                else flower(back, sp.flower, tipx, tipy - 2, rad, sp.flowerHex, sd * 0.3)
            }
        }
    }

    private fun stVine() {
        val ex = sp.extra
        val dirs = intArrayOf(-1, 1, -1)
        for (vi in 0 until 3) {
            val d = dirs[vi]
            val x0 = 50.0 + d * (6 + vi * 3)
            val amp = 30.0 - vi * 6; val reach = 20.0 + vi * 4
            val pts = (0..12).map { k ->
                val t = k / 12.0
                P(x0 + d * reach * t, 70 - amp * sin(PI * t * 0.92) + 20 * t.pow(1.4))
            }
            tube(front, pts, 1.3, stem)
            for (k in 2..12) {
                if (k % 2 == 1 && vi == 2) continue
                val tg = tang(pts[k - 1], pts[k])
                val sd = if (k % 2 == 1) 1 else -1
                val kind = if (sp.leaf == "oval" || sp.leaf == "round" || sp.leaf == "serrated" || sp.leaf == "lance") sp.leaf else "heart"
                val lv = when (kind) { "heart" -> 9.5; "oval" -> 8.5; "round" -> 6.5; "serrated" -> 8.5; else -> 10.0 }
                val wv = when (kind) { "heart" -> 9.0; "oval" -> 5.5; "round" -> 6.5; "serrated" -> 5.5; else -> 3.6 }
                leaf(front, kind, pts[k].x, pts[k].y, tg + sd * 1.1, lv * r.r(0.85, 1.05), wv, null, true, ex)
                if (sp.flower != "none" && k % 4 == 0) flower(front, sp.flower, pts[k].x, pts[k].y - 2, 3.2, sp.flowerHex)
            }
        }
    }

    private fun stArch() {
        val ex = sp.extra
        val palm = "palm" in ex; val fern = "fern" in ex
        val n = if (palm) 6 else if (fern) 7 else 5
        for (i in 0 until n) {
            val u = i.toDouble() / (n - 1) - 0.5
            val ang = u * 2 * 62 * PI / 180 + r.r(-0.05, 0.05)
            val h = (if (palm) 36.0 else 30.0) * r.r(0.85, 1.05)
            val tip = P(50 + sin(ang) * h * 1.0, 70 - cos(ang) * h * 0.85 + abs(u) * 2 * 9)
            val ctrl = P(50 + sin(ang) * h * 0.35, 70 - h * 0.95)
            val pts = quad(P(50.0, 70.0), ctrl, tip, 10)
            tube(back, pts, if ("fat" in ex) 2.4 else 1.6, stem)
            val m = if (palm) 7 else if (fern) 8 else 3
            for (k in 0 until m) {
                val t = 0.25 + 0.72 * k / (m - 1)
                val j = min(9, (t * 10).toInt())
                val tg = tang(pts[j], pts[j + 1])
                val f = if (!fern) 1 - 0.45 * t else 1 - 0.55 * t
                for (sd in intArrayOf(-1, 1)) {
                    if (palm) leaf(back, "lance", pts[j].x, pts[j].y, tg + sd * 1.15, 12 * f, 3.0, null, false)
                    else if (fern) leaf(back, "oval", pts[j].x, pts[j].y, tg + sd * 1.2, 7.5 * f, 3.4, null, false)
                    else leaf(back, "oval", pts[j].x, pts[j].y, tg + sd * 0.95, 12 * f, 7.2, null, true)
                }
            }
            leaf(back, if (palm) "lance" else "oval", pts[10].x, pts[10].y, tang(pts[9], pts[10]), 8.0, 3.6, null, false)
        }
    }

    private fun stColumn() {
        val col = sp.leafHex; val h = 36.0
        if ("plain" in sp.extra) {
            for ((dx, hh) in listOf(-8 to 30.0, 0 to 38.0, 8 to 26.0)) {
                tube(back, listOf(P(50.0 + dx, 70.0), P(50.0 + dx, 70 - hh)), 6.0, col)
                for (yy in doubleArrayOf(10.0, 20.0)) line(back, listOf(P(50.0 + dx - 3, 70 - yy), P(50.0 + dx + 3, 70 - yy)), shade(col, 0.6), 0.8)
                leaf(back, "lance", 50.0 + dx, 70 - hh, -0.5, 9.0, 3.2, null, false)
                leaf(back, "lance", 50.0 + dx, 70 - hh, 0.5, 9.0, 3.2, null, false)
            }
            return
        }
        tube(back, listOf(P(50.0, 70.0), P(50.0, 70 - h)), 15.0, col)
        for (dx in intArrayOf(-4, 0, 4)) line(back, listOf(P(50.0 + dx, 68.0), P(50 + dx * 0.8, 70 - h + 3)), shade(col, 0.62), 0.8)
        val arms = arrayOf(doubleArrayOf(-1.0, 52.0, 13.0), doubleArrayOf(1.0, 45.0, 12.0))
        for (a in arms) {
            val sd = a[0]; val yy = a[1]; val ln = a[2]
            tube(back, listOf(P(50 + sd * 6, yy), P(50 + sd * (6 + ln), yy), P(50 + sd * (6 + ln), yy - 12)), 8.5, col)
        }
        val sp2 = arrayOf(doubleArrayOf(46.0, 58.0), doubleArrayOf(54.0, 50.0), doubleArrayOf(47.0, 44.0), doubleArrayOf(53.0, 62.0),
            doubleArrayOf(44.0, 49.0), doubleArrayOf(56.0, 56.0), doubleArrayOf(39.0, 49.0), doubleArrayOf(61.0, 42.0))
        for (q in sp2) line(back, listOf(P(q[0], q[1]), P(q[0] + 1.2, q[1] - 1.6)), 0xFFF3C4, 0.8)
        if (sp.flower != "none") flower(back, sp.flower, 50.0, 70 - h - 3, 4.6, sp.flowerHex)
    }

    private fun stBulb() {
        val ex = sp.extra
        val adenium = "adenium" in ex
        val bark = if (adenium) 0xC8A27C else 0x9C6B3F
        if (adenium) poly(back, (0 until 20).map { i -> val a = i * 0.314; P(50 + 11 * sin(a), 66 - 7 * cos(a)) }, bark, 1.5)
        val n = if (adenium) 3 else 4
        for (i in 0 until n) {
            val u = i.toDouble() / (n - 1) - 0.5
            val ang = u * 2 * 34 * PI / 180
            val h = 28 * r.r(0.8, 1.05)
            val tip = P(50 + sin(ang) * h * 0.9, 68 - cos(ang) * h)
            tube(back, listOf(P(50 + u * 6, 68.0), P((50 + tip.x) / 2, 68 - h * 0.5), tip), if (adenium) 3.0 else 4.2, bark)
            if (sp.leaf == "round") {
                for (k in 0 until 7) leaf(back, "round", tip.x + r.r(-8.0, 8.0), tip.y + r.r(-5.0, 8.0), 0.0, 8.0, 8.0, null, false)
            } else if (sp.leaf == "paddle") {
                for (k in 0 until 5) leaf(back, "paddle", tip.x, tip.y, (k - 2) * 0.55 + u * 0.6, 18.0, 7.5, null, true)
            } else {
                for (k in 0 until 6) leaf(back, "lance", tip.x, tip.y, (k - 2.5) * 0.5, 11.0, 4.0, null, true)
            }
            if (sp.flower != "none") flower(back, sp.flower, tip.x, tip.y - 5, 5.2, sp.flowerHex, r.r(0.0, 1.0))
        }
    }

    private fun stPetiole() {
        val ex = sp.extra
        val split = sp.leaf == "split"
        val n = if (split) 5 else 6
        for (i in 0 until n) {
            val u = i.toDouble() / (n - 1) - 0.5
            val ang = u * 2 * 38 * PI / 180 + r.r(-0.06, 0.06)
            val h = (if (split) 30.0 else 27.0) * r.r(0.75, 1.05) * (1 - 0.18 * abs(u))
            val tip = P(50 + sin(ang) * h * 0.9, 70 - cos(ang) * h)
            tube(back, listOf(P(50 + u * 4, 70.0), P(50 + sin(ang) * h * 0.35, 70 - h * 0.6), tip), 1.6, stem)
            if (split) {
                leaf(back, "split", tip.x, tip.y, ang * 0.8 + u * 0.4, 20.0, 22.0, null, true)
            } else {
                val lk = if (sp.leaf == "heart" || sp.leaf == "oval") sp.leaf else "paddle"
                val ln = when (lk) { "heart" -> 19.0; "oval" -> 20.0; else -> 22.0 }
                val wn = if (lk == "heart") 17.0 else 11.0
                leaf(back, lk, tip.x, tip.y, ang, ln, wn, null, false, ex)
                line(back, tx(listOf(pt(0.0, 0.0), pt(0.0, -ln * 0.86)), tip.x, tip.y, ang), if ("red" in ex) 0xB5483C else dark, 1.0)
            }
            if (i == n - 1 && sp.flower != "none") flower(back, sp.flower, 50.0, 32.0, 6.0, sp.flowerHex)
        }
    }
}

// ======================= drawing =======================

private val OUTLINE = Color(0xFF0D0D0D)
private fun colOf(h: Int) = Color(0xFF000000L or (h.toLong() and 0xFFFFFFL))

private fun buildPath(p: FloatArray, close: Boolean): Path {
    val path = Path()
    var i = 0
    while (i + 1 < p.size) {
        if (i == 0) path.moveTo(p[0], p[1]) else path.lineTo(p[i], p[i + 1])
        i += 2
    }
    if (close) path.close()
    return path
}

private fun DrawScope.drawCmds(cmds: List<Cmd>) {
    for (c in cmds) {
        when (c.kind) {
            0 -> {
                val p = c.path ?: buildPath(c.pts, true).also { c.path = it }
                drawPath(p, colOf(c.fill))
                if (c.lw > 0f) drawPath(p, OUTLINE, style = Stroke(c.lw * 0.62f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            1 -> {
                val p = c.path ?: buildPath(c.pts, false).also { c.path = it }
                drawPath(p, colOf(c.color), style = Stroke(c.lw * 0.62f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            else -> {
                val ctr = Offset(c.pts[0], c.pts[1])
                drawCircle(colOf(c.fill), c.pts[2], ctr)
                if (c.lw > 0f) drawCircle(OUTLINE, c.pts[2], ctr, style = Stroke(c.lw * 0.62f))
            }
        }
    }
}

private const val ZOOM = 1.22f

/** Paudhe ka drawing card panel. sway = degrees (tap par hilne ke liye). */
@Composable
fun PlantArt(spec: ArtSpec, bg: Color, modifier: Modifier = Modifier, sway: () -> Float = { 0f }) {
    val bgHex = bg.toArgb() and 0xFFFFFF
    val fixed = if (spec.potHex == bgHex) spec.copy(potHex = 0xFFFFFF) else spec
    val layers = remember(fixed.encode()) { ArtGen(fixed).generate() }
    val sun = lerp(bg, Color.White, 0.38f)
    val dots = remember(spec.seed) {
        val rr = ArtRng(spec.seed * 31 + 7)
        (0 until 4).map { i ->
            var x = 8 + rr.f() * 84
            val y = 8 + rr.f() * 40
            val rad = 1.6 + rr.f() * 1.2
            if (abs(x - 50) < 30 && y > 25) x = 8 + rr.f() * 14
            floatArrayOf(x.toFloat(), y.toFloat(), rad.toFloat(), i.toFloat())
        }
    }
    Canvas(modifier.aspectRatio(1f).clipToBounds()) {
        val u = size.width / 100f
        drawRect(bg)
        scale(u, u, Offset.Zero) {
            drawOval(sun, topLeft = Offset(16f, 8f), size = Size(68f, 68f))
            for (d in dots) {
                val c = Offset(d[0], d[1])
                drawCircle(if (d[3].toInt() % 2 == 0) Color.White else Color(0xFF8DF53A), d[2], c)
                drawCircle(OUTLINE, d[2], c, style = Stroke(0.5f))
            }
        }
        withTransform({
            scale(u, u, Offset.Zero)
            scale(ZOOM, ZOOM, Offset(50f, 88f))
        }) {
            rotate(sway(), Offset(50f, 70f)) { drawCmds(layers.back) }
            drawCmds(layers.pot)
            rotate(sway(), Offset(50f, 70f)) { drawCmds(layers.front) }
        }
    }
}
