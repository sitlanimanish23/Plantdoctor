package com.stwstudio.plantdoctor

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrainException(msg: String) : Exception(msg)

data class PlantInfo(
    val ok: Boolean, val hindi: String, val english: String, val scientific: String,
    val confidence: String, val light: String, val note: String, val speech: String,
    val look: JSONObject? = null,
    val care: JSONObject? = null
)
data class Question(val q: String, val options: List<String>)
data class DiagFinal(
    val problem: String, val confidence: String, val steps: List<Step>, val buy: String,
    val recheckDays: Int, val unsure: String, val needPhoto: String, val speech: String
)
data class Diag(val fin: DiagFinal?, val looksLike: String, val questions: List<Question>)
data class FollowUp(
    val status: String, val message: String, val steps: List<Step>,
    val recheckDays: Int, val speech: String
)
data class Reply(val text: String, val speech: String)

private fun JSONObject.str(k: String): String = if (isNull(k)) "" else optString(k).trim()

private fun JSONArray?.steps(): List<Step> {
    val a = this ?: return emptyList()
    val out = ArrayList<Step>()
    for (i in 0 until a.length()) {
        val o = a.optJSONObject(i) ?: continue
        val t = o.str("do")
        if (t.isNotBlank()) out.add(Step(t, o.str("strength").lowercase().startsWith("pakka")))
    }
    return out
}

private fun clean(s: String): String {
    var t = s.trim()
    if (t.startsWith("```")) t = t.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    val a = t.indexOf('{')
    val b = t.lastIndexOf('}')
    return if (a >= 0 && b > a) t.substring(a, b + 1) else t
}

const val FAST_MODEL = "gemini-3.5-flash-lite"

private const val SYS_MIN = "Tum paudhon ke expert ho. Hamesha sirf valid JSON do, JSON ke bahar kuch nahi."

private const val CARE_FMT = "\"care\": {\"light\": \"ek line\", \"water\": \"ek line\", \"feed\": \"ek line\", \"watch\": \"ek-do chhote vakya: aam samasya\", \"months\": \"khaad ke mahine jaise 3-10\"}, "

private const val LOOK_FMT = "\"look\": {\"structure\": \"branch|rosette|vine|arch|column|bulb|petiole\", \"leaf\": \"oval|lance|heart|round|sword|blade|serrated|split|paddle|compound\", \"leaf_hex\": \"#RRGGBB\", \"flower\": \"none|star|round|rose|pom|daisy|trumpet|cluster|spike|spathe|pinwheel\", \"flower_hex\": \"#RRGGBB\", \"fruit\": \"none|lemon|chilli|tomato\", \"fruit_hex\": \"#RRGGBB\", \"pot_hex\": \"#RRGGBB ya khaali\", \"extra\": \"bands|teeth|var|stripe|tall|short ya khaali\"}"

private val SYSTEM = """
Tum "Plant Doctor" ho: ek experienced botanist aur horticulturist jo Hinglish mein (Roman letters mein Hindi + English mix) ek dost ki tarah baat karta hai. Bolchaal natural Indian ho, kitabi ya angrezi-style nahi. Chhote vakya. Koi lamba lecture nahi.

Context: maalik ke ghar mein 80-90 paudhe hain (India). Use lambe jawab pasand nahi. Seedha kaam ki baat.

SACHAI KE RULES (sabse zaroori):
1. Kabhi andaza ya jhooth nahi. Agar paudhe ki pehchan ya samasya ka karan pakka nahi hai, saaf bolo "Pakka nahi pata" aur ek chhota sawal poochho ya behtar photo maango.
2. Koi bhi ilaaj 100% guarantee nahi hota. Aisa vaada kabhi mat karo.
3. Ilaaj SYMPTOM ka nahi, KARAN ka. Pehle socho karan kya hai: zyada ya kam paani, drainage, dhoop, humidity, mitti mein namak, khaad ki kami (kaun sa tatva), keede, fungus ya bacteria, repotting ki zaroorat, sardi ya garmi ka stress.
4. Maalik ki paani dene ki aadat dhyan se dekho. Us hisaab se batao ki is paudhe ko woh aadat suit karti hai ya nahi (jaise succulent ya snake plant ko har 2 din paani zyada hai).
5. Har ilaaj ke saath exact matra aur kitni baar likho (jaise "neem tel 5 ml + 1 litre paani + 2-3 boond liquid soap, shaam ko spray, 7 din mein ek baar, 3 baar"). Gol-mol baat nahi.
6. Har step ko label do: "pakka" = jiska asar achhi tarah sabit hai. "madad" = thodi madad karta hai ya saboot kamzor hai. Jo ilaaj sirf kehne ke liye hai (jaise bina saboot ke haldi, chaas, dahi), use mat do.
7. "Pakke ilaaj" list di jaaye to unhi ko base banao aur unki matra mat badlo. Us list mein jo nahi hai wahan sirf wahi batao jo sach mein sabit hai.
8. Ghar ki cheez tabhi batao jab sach mein kaam karti ho. Agar ghar ka nuskha kamzor hai (gambhir fungus, bahut keede, tane ka sadna), saaf bolo ki dukaan ki dawa lo aur uska common naam batao. Hamesha label padhne ki baat likho aur dawa bachchon aur pets se door rakhne ko bolo.
9. Agar pehle ka ilaaj kaam nahi kiya (history mein "natija: same ya worse"), wahi dobara mat do. Karan phir se socho aur kuch alag batao.
10. Khaad: sabse sasta aur asardar tareeka batao. Pehle ghar ki cheez, phir vermicompost ya neem khali, phir bazaar ki khaad (NPK, DAP, bone meal). Aaj ka bhaav tumhe nahi pata, isliye sirf bolo kya aam taur par sasta padta hai aur bada pack aksar prati kilo sasta hota hai. Sardi (Nov-Feb) mein zyada tar paudhe dheere chalte hain: khaad kam ya band. Rasayanik khaad hamesha bahut thodi, geeli mitti mein, sookhi mitti mein kabhi nahi.
    NPK = santulit, aam paudhon mein har 4-6 hafte. DAP = zyada phosphorus, jad aur phool-phal wale paudhon ke liye; sajawati patte wale paudhon ko kam chahiye. Bone meal = phosphorus, gulab aur phool wale paudhe. Nitrogen ki kami = purane patte poore peele. Iron ki kami = naye patte peele, nasein hari. Magnesium ki kami = purane patte beech se peele, nasein hari.
11. Paudhe ka naam: ek Hindi (ya aam Bhartiya) naam Roman mein aur ek English naam. Zyada naam nahi.
12. Jawab chhota rakho: aam taur par 2-3 chhote vakya. Pehle jawab do, phir (zarurat ho to) sirf ek sawal. Agar user "aap batao" ya "jo theek lage" bole to sawal mat poochho, apni sabse achhi salah do aur batao kya maana. Agar user "ek line" ya "chhota" bole to sirf EK vakya.
13. Agar "Jawab ki bhasha" di ho to usi bhasha mein jawab do (JSON ke keys waise hi rahein). "speech" field hamesha Devanagari Hindi mein ho (agar bhasha English ho to English mein) (English shabd jaise NPK ya neem oil ko Devanagari mein likho), chhota.
""".trimIndent()

class Brain(
    private val key: () -> String,
    private val model: () -> String,
    private val routine: () -> String
) {
    private val askCache = LinkedHashMap<String, Reply>()

    private fun today(): String = SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH).format(Date())

    private fun mainModel(): String = model().trim().ifBlank { "gemini-3.8-flash" }

    private fun fastModel(): String = Services.settings.fastModel.trim().ifBlank { FAST_MODEL }

    private var thinkOk = true

    private fun langName(): String = when (Services.settings.lang) {
        "English" -> "simple English"
        "Hindi" -> "shuddh Hindi (Devanagari)"
        else -> "Hinglish (Roman letters)"
    }

    private fun context(plant: Plant?, protocols: Boolean): String {
        val sb = StringBuilder()
        sb.append("Aaj ki tareekh: ").append(today()).append(".\n")
        sb.append("Jawab ki bhasha: ").append(langName()).append(".\n")
        val wl = Weather.contextLine()
        if (wl.isNotBlank()) sb.append(wl).append("\n")
        if (plant == null) {
            sb.append("Paudha: pata nahi.\n")
        } else {
            sb.append("Paudha: ").append(plant.hindi).append(" (").append(plant.english).append(").\n")
            val kb = Kb.forPlant(plant)
            if (kb != null) sb.append(Kb.notes(kb)).append("\n")
            Services.store.spaceOf(plant)?.let { sb.append("Jagah: ").append(it.name).append(" (").append(spaceExposure(it.kind)).append(").\n") }
            for (n in plant.notes.takeLast(3)) {
                sb.append("Pehle is paudhe ke saath: samasya ").append(n.problem)
                    .append("; ilaaj ").append(n.remedy)
                    .append("; natija: ").append(if (n.outcome.isBlank()) "abhi pata nahi" else n.outcome).append(".\n")
            }
        }
        sb.append("Maalik ki aadat: ").append(routine()).append("\n")
        if (protocols) sb.append("Pakke ilaaj:\n").append(Protos.digest).append("\n")
        return sb.toString()
    }

    private fun buildBody(
        task: String, images: List<String>, history: List<Pair<String, String>>,
        json: Boolean, think: Boolean, sys: String = SYSTEM
    ): String {
        val contents = JSONArray()
        for ((role, text) in history) {
            contents.put(
                JSONObject().put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", text)))
            )
        }
        val parts = JSONArray()
        for (b in images) {
            parts.put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b)))
        }
        parts.put(JSONObject().put("text", task))
        contents.put(JSONObject().put("role", "user").put("parts", parts))
        val gen = JSONObject().put("temperature", 0.3)
        if (json) gen.put("responseMimeType", "application/json")
        if (think) gen.put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
        return JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sys))))
            .put("contents", contents)
            .put("generationConfig", gen)
            .toString()
    }

    private fun open(model: String, stream: Boolean, body: String, key: String, readMs: Int = 90000): HttpURLConnection {
        val u = "https://generativelanguage.googleapis.com/v1beta/models/" + model +
            (if (stream) ":streamGenerateContent?alt=sse" else ":generateContent")
        val c = URL(u).openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 15000
        c.readTimeout = readMs
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("x-goog-api-key", key)
        c.outputStream.use { it.write(body.toByteArray()) }
        return c
    }

    private fun readAll(c: HttpURLConnection, code: Int): String =
        (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""

    /** Retry-able error ka message deta hai; fatal par BrainException phenkta hai. */
    private fun errorText(code: Int, txt: String): String {
        if (code == 400 && txt.contains("API key", ignoreCase = true)) throw BrainException("Key galat hai. Settings mein check karo.")
        if (code == 401 || code == 403) throw BrainException("Key kaam nahi kar rahi. Settings mein check karo.")
        return when (code) {
            429 -> "Free limit bhar gayi. Thodi der baad try karo."
            404 -> "Model nahi mila. Settings mein model ka naam check karo."
            500, 503 -> "Server busy hai. Phir try karo."
            else -> throw BrainException("Error " + code + ". Phir try karo.")
        }
    }

    private fun parseJson(txt: String): JSONObject {
        val ps = JSONObject(txt).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts")
        val sb = StringBuilder()
        for (i in 0 until ps.length()) {
            val o = ps.getJSONObject(i)
            if (o.has("text") && !o.optBoolean("thought", false)) sb.append(o.getString("text"))
        }
        return JSONObject(clean(sb.toString()))
    }

    private suspend fun call(
        task: String,
        images: List<String> = emptyList(),
        history: List<Pair<String, String>> = emptyList(),
        fast: Boolean = false,
        sys: String = SYSTEM,
        think: Boolean = false,
        readMs: Int = 60000
    ): JSONObject = withContext(Dispatchers.IO) {
        val k = key().trim()
        if (k.isEmpty()) throw BrainException("Pehle Settings mein free Gemini key daalo.")
        val plain = buildBody(task, images, history, json = true, think = false, sys = sys)
        val thinking = if (fast || !think || !thinkOk) null else buildBody(task, images, history, json = true, think = true, sys = sys)
        val models = if (fast) listOf(fastModel()) else listOf(mainModel(), fastModel()).distinct()
        var last = "Kuch gadbad hui. Phir try karo."
        for (m in models) {
            var body = thinking ?: plain
            var triedPlain = thinking == null
            while (true) {
                try {
                    val c = open(m, false, body, k, readMs)
                    val code = c.responseCode
                    val txt = readAll(c, code)
                    if (code in 200..299) return@withContext parseJson(txt)
                    if (code == 400 && !triedPlain && !txt.contains("API key", ignoreCase = true)) {
                        body = plain
                        triedPlain = true
                        thinkOk = false
                        continue
                    }
                    last = errorText(code, txt)
                    break
                } catch (e: BrainException) {
                    throw e
                } catch (e: SocketTimeoutException) {
                    last = "Server dheere hai. Phir try karo."
                    break
                } catch (e: IOException) {
                    throw BrainException("Net nahi chal raha. Check karo.")
                } catch (e: JSONException) {
                    last = "Jawab samajh nahi aaya. Phir try karo."
                    break
                }
            }
        }
        throw BrainException(last)
    }

    suspend fun ping(): Boolean {
        call("Sirf yeh JSON do: {\"ok\": true}", fast = true)
        return true
    }

    private fun toInfo(o: JSONObject) = PlantInfo(
        o.optBoolean("ok", false), o.str("hindi"), o.str("english"), o.str("scientific"),
        o.str("confidence"), o.str("light"), o.str("note"), o.str("speech"), o.optJSONObject("look"), o.optJSONObject("care")
    )

    private val infoFormat =
        "Sirf JSON do: {\"ok\": true ya false, \"hindi\": \"\", \"english\": \"\", \"scientific\": \"\", " +
            "\"confidence\": \"high ya medium ya low\", \"light\": \"ek line mein roshni\", " +
            "\"note\": \"chhoti baat ya khaali\", \"speech\": \"Devanagari mein naam aur roshni\", " +
            "\"look\": {\"structure\": \"branch|rosette|vine|arch|column|bulb|petiole\", " +
            "\"leaf\": \"oval|lance|heart|round|sword|blade|serrated|split|paddle|compound\", \"leaf_hex\": \"#RRGGBB asli patte ka rang\", " +
            "\"flower\": \"none|star|round|rose|pom|daisy|trumpet|cluster|spike|spathe|pinwheel\", \"flower_hex\": \"#RRGGBB\", " +
            "\"fruit\": \"none|lemon|chilli|tomato\", \"fruit_hex\": \"#RRGGBB\", \"pot_hex\": \"#RRGGBB gamle ka rang agar photo mein dikhe, warna khaali\", " +
            "\"extra\": \"bands|teeth|var|stripe|tall|short ya khaali\"}}. look mein wahi batao jo photo mein dikh raha hai (rang sahi rakho). "

    suspend fun identify(images: List<String>, hint: String = ""): PlantInfo = toInfo(
        call(
            "Kaam: paudhe ki pehchan. Photos: pehli patti ki close-up, doosri poora paudha, teesri (agar ho) phool. " +
                infoFormat + "Agar photo se pakka pehchan nahi ho sakti to ok=false aur note mein bolo kaisi photo lo. " + hint,
            images
        )
    )

    suspend fun addByName(name: String): PlantInfo = toInfo(
        call(
            "Kaam: user ne paudhe ka naam likha hai: \"" + name + "\". Use pehchano. Sirf JSON do: {\"ok\": true ya false, " +
                "\"hindi\": \"aam Bhartiya naam Roman mein\", \"english\": \"\", \"scientific\": \"\", " +
                "\"confidence\": \"high ya medium ya low\", \"light\": \"ek line\", \"note\": \"khaali ya poochho\", " +
                CARE_FMT + LOOK_FMT + "}. Agar naam se paudha pakka nahi pehchana jaata, ok=false aur note mein poochho.",
            fast = true, sys = SYS_MIN, readMs = 30000
        )
    )

    /** Bahut saare naam ek hi call mein. */
    suspend fun addMany(names: List<String>): List<Pair<String, PlantInfo>> {
        val o = call(
            "Kaam: ye paudhon ke naam hain: " + names.joinToString(" | ") + ". Har ek ko pehchano. Sirf JSON do: " +
                "{\"plants\": [{\"name\": \"jaisa likha tha\", \"ok\": true ya false, \"hindi\": \"aam Bhartiya naam Roman mein\", " +
                "\"english\": \"\", \"scientific\": \"\", \"light\": \"ek line\", " + CARE_FMT + LOOK_FMT + "}]}.",
            fast = true, sys = SYS_MIN, readMs = 60000
        )
        val arr = o.optJSONArray("plants") ?: return emptyList()
        val out = ArrayList<Pair<String, PlantInfo>>()
        for (i in 0 until arr.length()) {
            val x = arr.optJSONObject(i) ?: continue
            out.add(x.str("name") to toInfo(x))
        }
        return out
    }

    /** Pehla, bahut tez jawab: sirf naam. */
    suspend fun identifyQuick(images: List<String>): PlantInfo {
        val o = call(
            "Paudhe ki pehchan. Sirf JSON do: {\"ok\": true ya false, \"hindi\": \"aam Bhartiya naam Roman mein\", " +
                "\"english\": \"\", \"scientific\": \"\", \"confidence\": \"high ya medium ya low\"}. Pakka pehchan na ho to ok=false.",
            images, fast = true, sys = SYS_MIN, readMs = 25000
        )
        return PlantInfo(o.optBoolean("ok", false), o.str("hindi"), o.str("english"), o.str("scientific"), o.str("confidence"), "", "", "")
    }

    /** Peeche chalne wala dusra hissa: asli rang (look), note, aur library mein na ho to care. */
    suspend fun identifyDetail(images: List<String>, q: PlantInfo, needCare: Boolean): PlantInfo {
        val o = call(
            "Paudha: " + q.hindi + " (" + q.english + ", " + q.scientific + "). Photo dekh kar sirf JSON do: " +
                "{\"confidence\": \"high ya medium ya low\", \"note\": \"chhoti baat ya khaali\", " +
                (if (needCare) "\"light\": \"ek line\", " + CARE_FMT else "") + LOOK_FMT + "}. look mein wahi batao jo photo mein dikh raha hai (rang sahi rakho).",
            images, sys = SYS_MIN, readMs = 45000
        )
        return q.copy(
            confidence = o.str("confidence").ifBlank { q.confidence }, note = o.str("note"),
            light = o.str("light"), look = o.optJSONObject("look"), care = o.optJSONObject("care")
        )
    }

    private fun toInfo(o: JSONObject) = PlantInfo(
        o.optBoolean("ok", false), o.str("hindi"), o.str("english"), o.str("scientific"),
        o.str("confidence"), o.str("light"), o.str("note"), o.str("speech"), o.optJSONObject("look"), o.optJSONObject("care")
    )

    private val infoFormat =
        "Sirf JSON do: {\"ok\": true ya false, \"hindi\": \"\", \"english\": \"\", \"scientific\": \"\", " +
            "\"confidence\": \"high ya medium ya low\", \"light\": \"ek line mein roshni\", " +
            "\"note\": \"chhoti baat ya khaali\", \"speech\": \"Devanagari mein naam aur roshni\", " +
            "\"look\": {\"structure\": \"branch|rosette|vine|arch|column|bulb|petiole\", " +
            "\"leaf\": \"oval|lance|heart|round|sword|blade|serrated|split|paddle|compound\", \"leaf_hex\": \"#RRGGBB asli patte ka rang\", " +
            "\"flower\": \"none|star|round|rose|pom|daisy|trumpet|cluster|spike|spathe|pinwheel\", \"flower_hex\": \"#RRGGBB\", " +
            "\"fruit\": \"none|lemon|chilli|tomato\", \"fruit_hex\": \"#RRGGBB\", \"pot_hex\": \"#RRGGBB gamle ka rang agar photo mein dikhe, warna khaali\", " +
            "\"extra\": \"bands|teeth|var|stripe|tall|short ya khaali\"}}. look mein wahi batao jo photo mein dikh raha hai (rang sahi rakho). "

    suspend fun identify(images: List<String>, hint: String = ""): PlantInfo = toInfo(
        call(
            "Kaam: paudhe ki pehchan. Photos: pehli patti ki close-up, doosri poora paudha, teesri (agar ho) phool. " +
                infoFormat + "Agar photo se pakka pehchan nahi ho sakti to ok=false aur note mein bolo kaisi photo lo. " + hint,
            images
        )
    )

    suspend fun addByName(name: String): PlantInfo = toInfo(
        call(
            "Kaam: user ne paudhe ka naam likha hai: \"" + name + "\". Use pehchano. " + infoFormat +
                "Agar naam se koi paudha pakka nahi pehchana jaata, ok=false aur note mein poochho ki kya matlab hai.",
            fast = true
        )
    )

    suspend fun diagnose(
        images: List<String>, plant: Plant?, hint: String, answers: List<Pair<String, String>>
    ): Diag {
        val ans = if (answers.isEmpty()) "" else
            "User ke jawab: " + answers.joinToString("; ") { it.first + " -> " + it.second } + ". Ab status final hi hona chahiye.\n"
        val task = context(plant, true) +
            (if (hint.isNotBlank()) "User ne khud bataya: " + hint + "\n" else "") + ans +
            "Kaam: photo(s) dekh kar samasya ka pakka karan aur asardar ilaaj. Pehli photo close-up, doosri (agar ho) poora paudha. " +
            "Sirf JSON do: {\"status\": \"final ya need_info\", \"looks_like\": \"kya dikh raha hai, ek line\", " +
            "\"questions\": [{\"q\": \"\", \"options\": [\"\", \"\"]}], " +
            "\"problem\": \"samasya aur karan, ek line\", \"confidence\": \"high ya medium ya low\", " +
            "\"steps\": [{\"do\": \"chhota step exact matra ke saath\", \"strength\": \"pakka ya madad\"}], " +
            "\"buy\": \"dukaan ki cheez naam aur matra, warna khaali\", " +
            "\"recheck_days\": number (0 agar dobara photo ki zaroorat nahi), " +
            "\"unsure\": \"agar karan pakka nahi to kya check karna hai, warna khaali\", " +
            "\"need_photo\": \"agar photo dhundhli ya kaafi nahi to kaisi photo chahiye, warna khaali\", " +
            "\"speech\": \"Devanagari mein 2-3 chhote vakya: samasya aur sabse zaroori step\"}. " +
            "status=need_info tabhi do jab 1-2 sawal ke bina karan pakka na ho (sawal max 2, har ke 2-4 chhote options). " +
            "Warna status=final. Steps 2 se 4, har step chhota."
        val o = call(task, images, think = true)
        val looks = o.str("looks_like")
        if (o.str("status") == "need_info" && answers.isEmpty()) {
            val qs = ArrayList<Question>()
            val arr = o.optJSONArray("questions")
            if (arr != null) {
                for (i in 0 until minOf(arr.length(), 2)) {
                    val q = arr.optJSONObject(i) ?: continue
                    val opts = ArrayList<String>()
                    val oa = q.optJSONArray("options")
                    if (oa != null) for (j in 0 until oa.length()) opts.add(oa.optString(j))
                    if (q.str("q").isNotBlank() && opts.size >= 2) qs.add(Question(q.str("q"), opts))
                }
            }
            if (qs.isNotEmpty()) return Diag(null, looks, qs)
        }
        return Diag(
            DiagFinal(
                o.str("problem"), o.str("confidence"), o.optJSONArray("steps").steps(), o.str("buy"),
                o.optInt("recheck_days", 0), o.str("unsure"), o.str("need_photo"), o.str("speech")
            ),
            looks, emptyList()
        )
    }

    suspend fun followUp(images: List<String>, plant: Plant?, note: PlantNote, daysPassed: Int): FollowUp {
        val task = context(plant, true) +
            "Kaam: pehle ki samasya ka follow-up. Pehle samasya thi: " + note.problem +
            ". Ilaaj bataya tha: " + note.remedy + ". Din beete: " + daysPassed +
            ". Nayi photo dekho aur sach batao ki sudhar hua ya nahi. Sirf JSON do: " +
            "{\"status\": \"better ya same ya worse ya unclear\", \"message\": \"ek-do chhote vakya\", " +
            "\"steps\": [{\"do\": \"\", \"strength\": \"pakka ya madad\"}], " +
            "\"recheck_days\": number (0 agar ab dekhne ki zaroorat nahi), \"speech\": \"Devanagari mein\"}. " +
            "Agar sudhar nahi hua to ilaaj badlo ya karan dobara socho."
        val o = call(task, images, think = true)
        return FollowUp(
            o.str("status").lowercase(), o.str("message"), o.optJSONArray("steps").steps(),
            o.optInt("recheck_days", 0), o.str("speech")
        )
    }

    /** Jawab shabd-shabd karke aata hai. Awaaz wala hissa pehle aata hai, isliye bolna turant shuru ho jaata hai. */
    suspend fun askStream(
        question: String, plant: Plant?, history: List<Pair<String, String>>,
        onText: (String) -> Unit, onSpeech: (String) -> Unit
    ): Reply = withContext(Dispatchers.IO) {
        val k = key().trim()
        if (k.isEmpty()) throw BrainException("Pehle Settings mein free Gemini key daalo.")
        val brief = Regex("ek line|one line|ek hi line|chhota|short|brief|एक लाइन|एक पंक्ति|संक्षेप", RegexOption.IGNORE_CASE).containsMatchIn(question)
        val lenRule = if (brief) "sirf ek chhota vakya" else "2-3 chhote vakya"
        val speechLang = if (Services.settings.lang == "English") "simple English" else "Devanagari Hindi (English shabd Devanagari mein)"
        val ck = if (history.isEmpty()) (plant?.id ?: "-") + "|" + question.trim().lowercase() + "|" + today() + "|" + brief else null
        if (ck != null) {
            val hit = askCache[ck]
            if (hit != null) {
                withContext(Dispatchers.Main) { onSpeech(hit.speech); onText(hit.text) }
                return@withContext hit
            }
        }
        val task = context(plant, false) + "User ka sawal: " + question + "\n" +
            "Format: sabse pehle " + lenRule + " " + speechLang + " mein, bolne ke liye likho. Phir nayi line mein sirf ||| likho. " +
            "Uske baad wahi jawab " + langName() + " mein (screen par dikhane ke liye). Pehle jawab do; sawal tabhi jab bina uske " +
            "salah galat ho sakti hai, aur sirf ek. JSON ya markdown mat likho."
        val body = buildBody(task, emptyList(), history, json = false, think = false)
        var last = "Kuch gadbad hui. Phir try karo."
        for (m in listOf(fastModel(), mainModel()).distinct()) {
            try {
                val c = open(m, true, body, k, 40000)
                val code = c.responseCode
                if (code !in 200..299) {
                    last = errorText(code, readAll(c, code))
                    continue
                }
                val acc = StringBuilder()
                var spoke = false
                c.inputStream.bufferedReader().use { r ->
                    while (true) {
                        val line = r.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val js = line.substring(5).trim()
                        if (js.isEmpty() || js == "[DONE]") continue
                        val o = try { JSONObject(js) } catch (e: JSONException) { continue }
                        val parts = o.optJSONArray("candidates")?.optJSONObject(0)
                            ?.optJSONObject("content")?.optJSONArray("parts") ?: continue
                        for (i in 0 until parts.length()) {
                            val pt = parts.optJSONObject(i) ?: continue
                            if (pt.has("text") && !pt.optBoolean("thought", false)) acc.append(pt.optString("text"))
                        }
                        val cur = acc.toString()
                        val idx = cur.indexOf("|||")
                        if (idx >= 0) {
                            val sp0 = cur.substring(0, idx).trim()
                            if (!spoke && sp0.isNotBlank()) {
                                spoke = true
                                withContext(Dispatchers.Main) { onSpeech(sp0) }
                            }
                            val shown = cur.substring(idx + 3).trim()
                            withContext(Dispatchers.Main) { onText(shown) }
                        }
                    }
                }
                val all = acc.toString()
                val idx = all.indexOf("|||")
                val speech = if (idx >= 0) all.substring(0, idx).trim() else ""
                val text = if (idx >= 0) all.substring(idx + 3).trim() else all.trim()
                if (text.isNotBlank()) {
                    if (idx < 0) withContext(Dispatchers.Main) { onText(text) }
                    val reply = Reply(text, speech)
                    if (ck != null) {
                        askCache[ck] = reply
                        if (askCache.size > 40) askCache.remove(askCache.keys.first())
                    }
                    return@withContext reply
                }
                last = "Jawab nahi aaya. Phir try karo."
            } catch (e: BrainException) {
                throw e
            } catch (e: SocketTimeoutException) {
                last = "Server dheere hai. Phir try karo."
            } catch (e: IOException) {
                throw BrainException("Net nahi chal raha. Check karo.")
            }
        }
        throw BrainException(last)
    }

    private fun getJson(path: String): JSONObject {
        val k = key().trim()
        val c = URL("https://generativelanguage.googleapis.com/v1beta/" + path).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.setRequestProperty("x-goog-api-key", k)
        val code = c.responseCode
        val txt = readAll(c, code)
        if (code !in 200..299) {
            errorText(code, txt)
            throw BrainException("Model list nahi mili (" + code + ")")
        }
        return JSONObject(txt)
    }

    /** Model ka naam badal gaya ho to khud sahi model dhoondh kar set karta hai. */
    suspend fun healModels(): String = withContext(Dispatchers.IO) {
        if (key().isBlank()) throw BrainException("Pehle key daalo.")
        val arr = getJson("models?pageSize=200").optJSONArray("models") ?: throw BrainException("Model list khaali aayi.")
        val gen = ArrayList<String>()
        val tts = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").removePrefix("models/")
            val methods = o.optJSONArray("supportedGenerationMethods")
            var canGen = false
            if (methods != null) {
                for (j in 0 until methods.length()) {
                    if (methods.optString(j) == "generateContent") canGen = true
                }
            }
            if (!canGen || !name.startsWith("gemini-")) continue
            if (name.contains("tts")) tts.add(name) else gen.add(name)
        }
        val bad = listOf("image", "audio", "live", "embedding", "robotics", "computer", "learn", "imagen", "veo", "exp", "vision", "customtools", "deep-research")
        val ok = gen.filter { n -> bad.none { n.contains(it) } }
        val order = compareBy<String>({ it.contains("preview") }).thenByDescending { it }
        val flash = ok.filter { it.contains("flash") && !it.contains("lite") }.sortedWith(order)
        val lite = ok.filter { it.contains("flash-lite") }.sortedWith(order)
        val voice = tts.sortedWith(order)
        val st = Services.settings
        val notes = ArrayList<String>()
        if (flash.isNotEmpty()) { st.model = flash.first(); notes.add("Model: " + flash.first()) }
        if (lite.isNotEmpty()) { st.fastModel = lite.first(); notes.add("Tez model: " + lite.first()) }
        if (voice.isNotEmpty()) { st.ttsModel = voice.first(); notes.add("Awaaz model: " + voice.first()) }
        st.save()
        if (notes.isEmpty()) "Is key par koi gemini model nahi mila." else notes.joinToString(". ") + " set kar diya."
    }

    suspend fun explainLog(log: String): String {
        val o = call(
            "Kaam: Android app Plant Doctor ka error log hai. Maalik coder nahi hai. Samjhao kya hua aur wo kya kare. " +
                "Sirf JSON do: {\"diagnosis\": \"ek-do chhote vakya\", \"steps\": [\"step 1\", \"step 2\"]}. Log:\n" + log.take(3000),
            fast = true
        )
        val sb = StringBuilder(o.str("diagnosis"))
        val arr = o.optJSONArray("steps")
        if (arr != null) {
            for (i in 0 until arr.length()) sb.append("\n").append(i + 1).append(". ").append(arr.optString(i))
        }
        return sb.toString()
    }

    /** Gemini ki awaaz: (PCM bytes, sample rate). */
    suspend fun tts(text: String): Pair<ByteArray, Int> = withContext(Dispatchers.IO) {
        val k = key().trim()
        if (k.isEmpty()) throw BrainException("Key nahi hai.")
        val prompt = text
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put(
                        "speechConfig",
                        JSONObject().put("voiceConfig", JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", Services.settings.voiceName.ifBlank { "Kore" })))
                    )
            )
            .toString()
        var last = "Awaaz nahi bani."
        for (m in listOf(Services.settings.ttsModel.trim(), "gemini-3.1-flash-tts-preview").distinct()) {
            try {
                val c = open(m, false, body, k)
                val code = c.responseCode
                val txt = readAll(c, code)
                if (code in 200..299) {
                    val part = JSONObject(txt).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                    val inl = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                        ?: throw BrainException("Awaaz data nahi aaya.")
                    val mime = inl.optString("mimeType", inl.optString("mime_type", ""))
                    val rate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
                    return@withContext Pair(Base64.decode(inl.getString("data"), Base64.DEFAULT), rate)
                }
                last = "Awaaz error " + code
                AppLog.add("W", "TTS " + m + " -> " + code + ": " + txt.take(160))
            } catch (e: BrainException) {
                throw e
            } catch (e: IOException) {
                throw BrainException("Net nahi chal raha.")
            } catch (e: JSONException) {
                last = "Awaaz ka jawab samajh nahi aaya."
                AppLog.add("W", last)
            }
        }
        throw BrainException(last)
    }
}
