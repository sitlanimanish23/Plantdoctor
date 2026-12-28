package com.stwstudio.plantdoctor

import kotlinx.coroutines.launch
import java.util.UUID

fun PlantInfo.toKb(): KbPlant? {
    val c = care ?: return null
    if (hindi.isBlank()) return null
    val keys = listOf(hindi, english, scientific).map { it.trim().lowercase() }.filter { it.length >= 3 }.distinct()
    val ltxt = c.optString("light").ifBlank { light }
    return KbPlant(
        keys, hindi, english, ltxt, c.optString("water"), c.optString("feed"),
        parseMonths(c.optString("months", "3-10")), c.optString("watch")
    )
}

/** "Terrace par 5 tulsi, 3 gulab aur 2 money plant" jaisa text samajhna. */
object Bulk {
    private val SPACE_ALIASES = listOf(
        listOf("terrace", "tarace", "chhat", "छत", "टैरेस", "टेरेस") to "Terrace",
        listOf("balcony", "बालकनी") to "Balcony",
        listOf("porch", "पोर्च") to "Porch",
        listOf("veranda", "verandah", "baramda", "barandah", "बरामदा", "बरामदे", "वरांडा") to "Veranda",
        listOf("compound", "कंपाउंड", "कम्पाउंड") to "Compound",
        listOf("garden", "baghicha", "bagicha", "बगीचा", "बगीचे", "गार्डन") to "Garden",
        listOf("rooftop") to "Rooftop",
        listOf("courtyard", "angan", "aangan", "आंगन", "आँगन") to "Courtyard",
        listOf("indoor", "ghar ke andar", "कमरे", "अंदर") to "Indoor",
        listOf("window", "khidki", "खिड़की") to "Window",
        listOf("greenhouse", "ग्रीनहाउस") to "Greenhouse"
    )

    private val FILLER = Regex("\\b(paudhe|paudha|gamle|gamla|hain|hai|hein|total|wale)\\b|पौधे|पौधा|गमले|है|हैं")

    /** (jagah ka kind ya null, jagah ka shabd hata hua text) */
    fun extractSpace(raw: String): Pair<String?, String> {
        var t = raw.lowercase()
        for ((aliases, kind) in SPACE_ALIASES) {
            for (a in aliases) {
                val re = Regex(Regex.escape(a) + "\\s*(par|pe|mein|me|में|पर|पे)?\\s*[:,-]?")
                val m = re.find(t)
                if (m != null) {
                    t = t.removeRange(m.range)
                    return kind to t
                }
            }
        }
        return null to t
    }

    fun parse(raw: String): List<Pair<Int, String>> {
        val t = raw.lowercase().map { c -> if (c in '०'..'९') '0' + (c - '०') else c }.joinToString("")
        val parts = t.split(Regex("[\\n,;+]|\\baur\\b|\\band\\b|और")).map { it.trim() }.filter { it.isNotBlank() }
        val out = ArrayList<Pair<Int, String>>()
        for (seg0 in parts) {
            val seg = seg0.replace(FILLER, " ").replace(Regex("\\s+"), " ").trim()
            if (seg.isEmpty()) continue
            val m1 = Regex("^(\\d{1,3})\\s*(?:x|\\*|nos|no)?\\s*(.+)$").find(seg)
            val m2 = Regex("^(.+?)\\s*(?:x|\\*)?\\s*(\\d{1,3})$").find(seg)
            val q: Int
            val name: String
            if (m1 != null) {
                q = m1.groupValues[1].toInt(); name = m1.groupValues[2].trim()
            } else if (m2 != null) {
                q = m2.groupValues[2].toInt(); name = m2.groupValues[1].trim()
            } else {
                q = 1; name = seg
            }
            if (name.length >= 2) out.add(q.coerceIn(1, 99) to name)
        }
        return out
    }
}

object Adder {
    fun spaceIdFor(kind: String): String {
        val ex = Services.store.spaces.firstOrNull { it.kind.equals(kind, true) } ?: Services.store.addSpace(kind, kind)
        return ex.id
    }

    /** Library wala paudha: turant, bina AI ke. */
    fun addKnown(kb: KbPlant, qty: Int, space: String) {
        repeat(qty) {
            val existing = Services.store.plants.count { it.hindi.equals(kb.hindi, true) }
            var p = plantFromKb(kb).copy(space = space)
            p = p.copy(art = Art.build(p.id, kb, null).encode())
            if (qty > 1 || existing > 0) p = p.copy(nick = kb.hindi + " " + (existing + 1))
            Services.store.add(p)
        }
    }

    /** Anjaan naam: turant card banta hai, details peeche se aati hain. */
    fun addPending(name: String, qty: Int, space: String): List<String> {
        val ids = ArrayList<String>()
        val title = name.trim().split(" ").filter { it.isNotBlank() }.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        repeat(qty) { i ->
            val p = Plant(UUID.randomUUID().toString(), title, "", "", space = space, nick = if (qty > 1) title + " " + (i + 1) else "")
            Services.store.add(p)
            ids.add(p.id)
        }
        return ids
    }

    fun fill(ids: List<String>, info: PlantInfo) {
        val kb = info.toKb()
        if (kb != null) Learned.save(kb, info.look)
        val kbx = Kb.find(info.hindi) ?: Kb.find(info.english) ?: kb
        for (id in ids) {
            val p = Services.store.get(id) ?: continue
            val named = info.ok && info.hindi.isNotBlank()
            val light = (kbx?.light ?: info.light).ifBlank { "Roshni ki detail nahi mili. Poochho se pooch lo." }
            val q = p.copy(
                hindi = if (named) info.hindi else p.hindi,
                english = if (info.english.isNotBlank()) info.english else p.english,
                light = light
            )
            Services.store.update(q.copy(art = Art.build(q.id, kbx, info.look).encode()))
        }
    }

    fun fillOne(ids: List<String>, name: String) {
        Services.appScope.launch {
            val r = runOp { Services.brain.addByName(name) }
            fill(ids, if (r is Op.Done) r.v else PlantInfo(false, "", "", "", "", "", "", ""))
        }
    }

    fun fillMany(pending: Map<String, List<String>>) {
        Services.appScope.launch {
            for (chunk in pending.keys.toList().chunked(12)) {
                val r = runOp { Services.brain.addMany(chunk) }
                val got = if (r is Op.Done) r.v else emptyList()
                for (n in chunk) {
                    val ids = pending[n] ?: continue
                    val info = got.firstOrNull { it.first.trim().equals(n, true) }?.second
                        ?: got.firstOrNull { it.first.isNotBlank() && n.contains(it.first.trim(), true) }?.second
                        ?: PlantInfo(false, "", "", "", "", "", "", "")
                    fill(ids, info)
                }
            }
        }
    }
}
