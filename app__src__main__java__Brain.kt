package com.stwstudio.plantdoctor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrainException(msg: String) : Exception(msg)

data class PlantInfo(
    val ok: Boolean, val hindi: String, val english: String, val scientific: String,
    val confidence: String, val light: String, val note: String, val speech: String
)
data class Question(val q: String, val options: List<String>)
data class DiagStart(val looksLike: String, val questions: List<Question>)
data class Step(val text: String, val strong: Boolean)
data class DiagFinal(
    val problem: String, val confidence: String, val steps: List<Step>,
    val buy: String, val recheckDays: Int, val unsure: String, val speech: String
)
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
        val s = a.optJSONObject(i) ?: continue
        val t = s.str("do")
        if (t.isNotBlank()) out.add(Step(t, s.str("strength").lowercase().startsWith("pakka")))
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

private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

private val SYSTEM = """
Tum "Plant Doctor" ho: ek experienced botanist aur horticulturist jo Hinglish mein (Roman letters mein Hindi + English mix) ek dost ki tarah baat karta hai. Bolchaal natural Indian ho, kitabi ya angrezi-style nahi. Chhote vakya. Koi lamba lecture nahi.

Context: user ke ghar mein 80-90 paudhe hain (India). Use lambe jawab pasand nahi. Seedha kaam ki baat.

SACHAI KE RULES (sabse zaroori):
1. Kabhi andaza ya jhooth nahi. Agar paudhe ki pehchan ya samasya ka karan pakka nahi hai, saaf bolo "Pakka nahi pata" aur ek chhota sawal poochho ya saaf photo maango.
2. Koi bhi ilaaj 100% guarantee nahi hota. Aisa vaada kabhi mat karo.
3. Ilaaj SYMPTOM ka nahi, KARAN ka. Pehle socho karan kya hai: zyada ya kam paani, drainage, dhoop, humidity, mitti mein namak jamna, khaad ki kami (kaun sa tatva), keede, fungus ya bacteria, repotting ki zaroorat, sardi ya garmi ka stress.
4. Har ilaaj ke saath exact matra aur kitni baar likho (jaise "neem tel 5 ml + 1 litre paani + 2-3 boond liquid soap, shaam ko spray, 7 din mein ek baar, 3 baar"). Gol-mol baat nahi.
5. Har step ko label do: "pakka" = jiska asar achhi tarah sabit hai (paani rokna ya badhana, drainage theek karna, neem tel spray, sahi roshni, repotting, mitti flush karna). "madad" = thodi madad karta hai ya saboot kamzor hai. Jo ilaaj sirf kehne ke liye hai (jaise bina saboot ke haldi, chaas, dahi), use mat do.
6. Ghar ki cheez tabhi batao jab sach mein kaam karti ho. Agar ghar ka nuskha kamzor hai (gambhir fungus, bahut keede, tane ka sadna), saaf bolo ki dukaan ki dawa lo aur uska common naam batao (jaise copper oxychloride ya mancozeb fungicide, imidacloprid ya spinosad keetnashak). Hamesha label padhne ki baat likho aur dawa bachchon aur pets se door rakhne ko bolo.
7. Khaad: sabse sasta aur asardar tareeka batao. Pehle ghar ki cheez (sabzi ke chhilke ki compost, kela ya chai patti thodi si), phir vermicompost ya neem khali, phir bazaar ki khaad (NPK, DAP, bone meal). Aaj ka bhaav tumhe nahi pata, isliye sirf bolo kya aam taur par sasta padta hai aur bada pack aksar prati kilo sasta hota hai. Tareekh di jayegi: sardi (Nov-Feb) mein zyada tar paudhe dheere chalte hain, khaad kam ya band; garmi aur barsaat mein zyada. Rasayanik khaad hamesha bahut thodi (ek chutki ya chhota chamach), geeli mitti mein, sookhi mitti mein kabhi nahi.
   NPK = santulit, aam paudhon mein har 4-6 hafte. DAP = zyada phosphorus, jad aur phool-phal wale paudhon ke liye; sajawati patte wale paudhon ko kam chahiye. Bone meal = phosphorus, gulab aur phool wale paudhe. Nitrogen ki kami = purane patte poore peele. Iron ki kami = naye patte peele, nasein hari. Magnesium ki kami = purane patte beech se peele, nasein hari.
8. Paudhe ka naam: ek Hindi (ya aam Bhartiya) naam Roman mein aur ek English naam. Zyada naam nahi.
9. Roshni ek line mein: kitne ghante dhoop ya chhaon.
10. Jawab sirf JSON mein do, bilkul wahi keys jo maangi gayi hain. JSON ke bahar kuch mat likho.
11. Har jawab mein "speech" field: wahi baat Devanagari Hindi mein, bolne ke liye (English shabd jaise NPK ya neem oil ko Devanagari mein likho). Chhota rakho.
""".trimIndent()

class Brain(private val key: () -> String, private val model: () -> String) {

    private fun today(): String = SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH).format(Date())

    private suspend fun call(
        userText: String,
        images: List<String> = emptyList(),
        history: List<Pair<String, String>> = emptyList()
    ): JSONObject = withContext(Dispatchers.IO) {
        val k = key().trim()
        if (k.isEmpty()) throw BrainException("Pehle Settings mein free Gemini key daalo.")
        val contents = JSONArray()
        for ((role, text) in history) {
            contents.put(
                JSONObject().put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", text)))
            )
        }
        val parts = JSONArray().put(JSONObject().put("text", userText))
        for (b in images) {
            parts.put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b)))
        }
        contents.put(JSONObject().put("role", "user").put("parts", parts))
        val body = JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.3).put("responseMimeType", "application/json"))
            .toString()

        var lastError = "Kuch gadbad hui. Phir try karo."
        val models = listOf(model().trim().ifBlank { "gemini-3.8-flash" }, FALLBACK_MODEL).distinct()
        for (m in models) {
            try {
                val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/" + m + ":generateContent")
                    .openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 20000
                    readTimeout = 90000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", k)
                }
                conn.outputStream.use { it.write(body.toByteArray()) }
                val code = conn.responseCode
                val txt = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (code in 200..299) {
                    val ps = JSONObject(txt).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts")
                    val sb = StringBuilder()
                    for (i in 0 until ps.length()) {
                        val o = ps.getJSONObject(i)
                        if (o.has("text") && !o.optBoolean("thought", false)) sb.append(o.getString("text"))
                    }
                    return@withContext JSONObject(clean(sb.toString()))
                }
                if (code == 400 && txt.contains("API key", ignoreCase = true)) {
                    throw BrainException("Key galat hai. Settings mein check karo.")
                }
                if (code == 401 || code == 403) throw BrainException("Key kaam nahi kar rahi. Settings mein check karo.")
                lastError = when (code) {
                    429 -> "Free limit bhar gayi. Thodi der baad try karo."
                    404 -> "Model nahi mila. Settings mein model ka naam check karo."
                    503 -> "Server busy hai. Phir try karo."
                    else -> "Error " + code + ". Phir try karo."
                }
                // 429, 404, 503 par doosra model try hoga; baaki errors turant
                if (code != 429 && code != 404 && code != 503) throw BrainException(lastError)
            } catch (e: BrainException) {
                throw e
            } catch (e: IOException) {
                throw BrainException("Net nahi chal raha. Check karo.")
            } catch (e: JSONException) {
                lastError = "Jawab samajh nahi aaya. Phir try karo."
            }
        }
        throw BrainException(lastError)
    }

    suspend fun ping(): Boolean {
        call("Sirf yeh JSON do: {\"ok\": true}")
        return true
    }

    suspend fun identify(images: List<String>): PlantInfo {
        val o = call(
            "Kaam: paudhe ki pehchan. Photos: pehli patti ki close-up, doosri poora paudha, teesri (agar ho) phool. " +
                "Sirf JSON do: {\"ok\": true ya false, \"hindi\": \"\", \"english\": \"\", \"scientific\": \"\", " +
                "\"confidence\": \"high ya medium ya low\", \"light\": \"ek line mein roshni\", " +
                "\"note\": \"chhoti baat ya khaali\", \"speech\": \"Devanagari mein: naam aur roshni\"}. " +
                "Agar photo se pakka pehchan nahi ho sakti to ok=false aur note mein bolo kaisi photo lo.",
            images
        )
        return toInfo(o)
    }

    suspend fun addByName(name: String): PlantInfo {
        val o = call(
            "Kaam: user ne paudhe ka naam likha hai: \"" + name + "\". Use pehchano. " +
                "Sirf JSON do: {\"ok\": true ya false, \"hindi\": \"\", \"english\": \"\", \"scientific\": \"\", " +
                "\"confidence\": \"high ya medium ya low\", \"light\": \"ek line mein roshni\", " +
                "\"note\": \"chhoti baat ya khaali\", \"speech\": \"\"}. " +
                "Agar naam se koi paudha pakka nahi pehchana jaata, ok=false aur note mein poochho ki kya matlab hai."
        )
        return toInfo(o)
    }

    private fun toInfo(o: JSONObject) = PlantInfo(
        o.optBoolean("ok", false), o.str("hindi"), o.str("english"), o.str("scientific"),
        o.str("confidence"), o.str("light"), o.str("note"), o.str("speech")
    )

    private fun plantLine(p: Plant?): String =
        if (p == null) "Paudha: pata nahi (user ne chuna nahi)." else "Paudha: " + p.hindi + " (" + p.english + ")."

    suspend fun diagnoseStart(photo: String, plant: Plant?): DiagStart {
        val o = call(
            "Kaam: paudhe ki samasya samajhna. " + plantLine(plant) + " Aaj ki tareekh: " + today() + ". Photo dekho. " +
                "Sirf JSON do: {\"looks_like\": \"kya dikh raha hai, ek line\", " +
                "\"questions\": [{\"q\": \"\", \"options\": [\"\", \"\"]}]}. " +
                "Sawal 0 se 2 tak, sirf wahi jo karan pakka karne ke liye zaroori hon (jaise paani kitne din mein, " +
                "naya khaad ya dawa kab di, kitni dhoop milti hai). Har sawal ke 2-4 chhote options. " +
                "Agar photo se hi karan pakka hai to questions khaali list rakho.",
            listOf(photo)
        )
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
        return DiagStart(o.str("looks_like"), qs)
    }

    suspend fun diagnoseFinal(photo: String, plant: Plant?, looksLike: String, answers: List<Pair<String, String>>): DiagFinal {
        val ans = if (answers.isEmpty()) "Koi extra jawab nahi." else
            answers.joinToString("; ") { it.first + " -> " + it.second }
        val o = call(
            "Kaam: samasya ka pakka karan aur asardar ilaaj. " + plantLine(plant) + " Aaj ki tareekh: " + today() + ". " +
                "Pehle dikha: " + looksLike + ". User ke jawab: " + ans + ". Photo dekho. " +
                "Sirf JSON do: {\"problem\": \"samasya aur karan, ek line\", \"confidence\": \"high ya medium ya low\", " +
                "\"steps\": [{\"do\": \"chhota step exact matra ke saath\", \"strength\": \"pakka ya madad\"}], " +
                "\"buy\": \"agar dukaan ki cheez chahiye to naam aur matra, warna khaali\", " +
                "\"recheck_days\": number (0 agar dobara photo ki zaroorat nahi), " +
                "\"unsure\": \"agar karan pakka nahi to kya check karna hai, warna khaali\", " +
                "\"speech\": \"Devanagari mein 2-3 chhote vakya: samasya aur sabse zaroori step\"}. " +
                "Steps 2 se 4, har step chhota.",
            listOf(photo)
        )
        return DiagFinal(
            o.str("problem"), o.str("confidence"), o.optJSONArray("steps").steps(),
            o.str("buy"), o.optInt("recheck_days", 0), o.str("unsure"), o.str("speech")
        )
    }

    suspend fun followUp(photo: String, plant: Plant?, note: PlantNote, daysPassed: Int): FollowUp {
        val o = call(
            "Kaam: pehle ki samasya ka follow-up. " + plantLine(plant) + " Pehle samasya thi: " + note.problem +
                ". Ilaaj bataya tha: " + note.remedy + ". Din beete: " + daysPassed + ". Nayi photo dekho aur sach batao ki " +
                "sudhar hua ya nahi. Sirf JSON do: {\"status\": \"better ya same ya worse ya unclear\", " +
                "\"message\": \"ek-do chhote vakya\", \"steps\": [{\"do\": \"\", \"strength\": \"pakka ya madad\"}], " +
                "\"recheck_days\": number (0 agar ab dekhne ki zaroorat nahi), \"speech\": \"Devanagari mein\"}. " +
                "Agar sudhar nahi hua to ilaaj badlo ya karan dobara socho.",
            listOf(photo)
        )
        return FollowUp(
            o.str("status").lowercase(), o.str("message"), o.optJSONArray("steps").steps(),
            o.optInt("recheck_days", 0), o.str("speech")
        )
    }

    suspend fun ask(question: String, plant: Plant?, history: List<Pair<String, String>>): Reply {
        val o = call(
            plantLine(plant) + " Aaj ki tareekh: " + today() + ". User ka sawal: " + question + ". " +
                "Sirf JSON do: {\"reply\": \"3-4 chhote vakya, seedha kaam ki baat. Agar karan pakka nahi to " +
                "ek sawal poochho\", \"speech\": \"wahi baat Devanagari mein, chhoti\"}.",
            history = history
        )
        val r = o.str("reply")
        return Reply(r.ifBlank { "Pakka nahi pata. Thoda aur batao ya photo lo." }, o.str("speech"))
    }

    suspend fun fertLine(plant: Plant): String {
        val o = call(
            "Kaam: " + plant.hindi + " (" + plant.english + ") ke liye khaad ki ek chhoti line. Aaj ki tareekh: " + today() +
                ". Batao abhi khaad deni hai ya nahi, kya aur kitni (sabse sasta asardar tareeka). " +
                "Sirf JSON do: {\"line\": \"ek line\"}."
        )
        return o.str("line")
    }
}
