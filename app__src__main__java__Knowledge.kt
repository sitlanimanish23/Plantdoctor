package com.stwstudio.plantdoctor

data class Step(val text: String, val strong: Boolean)

data class KbPlant(
    val keys: List<String>,
    val hindi: String,
    val english: String,
    val light: String,
    val water: String,
    val feed: String,
    val months: Set<Int>,
    val watch: String
)

val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private fun m(a: Int, b: Int): Set<Int> = (a..b).toSet()

private fun p(
    keys: String, hindi: String, english: String, light: String, water: String,
    feed: String, months: Set<Int>, watch: String
) = KbPlant(keys.split(",").map { it.trim().lowercase() }, hindi, english, light, water, feed, months, watch)

object Kb {
    val plants: List<KbPlant> = listOf(
        p("tulsi,tulasi,holy basil,ocimum", "Tulsi", "Holy Basil",
            "Tez dhoop, roz 5-6 ghante ya zyada",
            "Mitti halki geeli rakho. Upar ki 1-2 cm sookhe to paani do. Garmi mein roz, sardi mein 3-4 din mein.",
            "Vermicompost 1-2 muththi, har 4-6 hafte.", m(3, 10),
            "Manjari (phool ki dandi) tod do to paudha ghana rehta hai. Keede ya whitefly: neem tel spray. Sardi mein patte jhadna aam hai."),
        p("gulab,rose,rosa", "Gulab", "Rose",
            "Tez dhoop, roz 6 ghante ya zyada (subah ki dhoop sabse achhi)",
            "Gehra paani, sirf jad mein. Upar ki 3-4 cm sookhe to do. Patton par paani nahi.",
            "Vermicompost 2 muththi + bone meal 1 chhoti muththi, har 4-6 hafte.", m(2, 10),
            "Kaale daag (black spot): daag wale patte hatao, patton par paani mat daalo. Aphid: sabun paani. Chhatai Feb mein."),
        p("mogra,mogara,arabian jasmine,jasminum sambac,beli", "Mogra", "Arabian Jasmine",
            "Tez dhoop, roz 5-6 ghante",
            "Garmi mein roz ya ek din chhod kar. Sardi mein kam.",
            "Vermicompost 2 muththi + bone meal 1 chhoti muththi, har 4-6 hafte.", m(3, 10),
            "Naye patte peele aur nasein hari = iron ki kami. Kali ke keede ya whitefly: neem tel. Phool ke baad halki chhatai."),
        p("money plant,pothos,manimani,epipremnum", "Money Plant", "Pothos",
            "Ujaala, seedhi dhoop nahi (kam roshni bhi chalegi)",
            "Upar ki 2-3 cm sookhe to paani. Paani mein bhi ug jaata hai.",
            "Aadhi dose NPK 19:19:19 (0.5 gram per litre) ya vermicompost 1 muththi, mahine mein ek baar.", m(3, 10),
            "Peele patte = aksar zyada paani. Brown nok = sookhi hawa ya mitti mein namak. Mealybug aa sakta hai."),
        p("snake plant,sansevieria,dracaena trifasciata,mother in law tongue", "Snake Plant", "Sansevieria",
            "Kam se tez ujaala, thodi dhoop bhi chalegi",
            "Mitti poori sookhne par hi. Garmi mein 10-14 din, sardi mein 3-4 hafte mein ek baar.",
            "Saal mein 2-3 baar aadhi dose khaad kaafi hai.", m(4, 9),
            "Neeche se gal kar girna = zyada paani. Sabse aam galti zyada paani hai."),
        p("zz plant,zamioculcas,zz", "ZZ Plant", "Zamioculcas",
            "Kam se madhyam ujaala, seedhi dhoop nahi",
            "Mitti poori sookhne par, 2-3 hafte mein ek baar.",
            "Saal mein 2-3 baar aadhi dose.", m(4, 9),
            "Peele patte = zyada paani. Dheere badhta hai, ye normal hai."),
        p("aloe vera,aloe,ghritkumari,gwarpatha,ghikumari", "Ghritkumari", "Aloe Vera",
            "Tez ujaala, roz 4-6 ghante dhoop",
            "Mitti poori sookhne par. Garmi mein 10-14 din, sardi mein 3-4 hafte.",
            "Saal mein 2 baar halki vermicompost (Mar aur Sep).", m(3, 9),
            "Patte naram ya bhoore = zyada paani. Patte patle aur jhuke = dhoop kam. Ret wali achhe nikaas wali mitti rakho."),
        p("jade,jade plant,crassula,lucky plant", "Jade Plant", "Crassula",
            "Tez ujaala, 4+ ghante dhoop",
            "Mitti poori sookhne par; sardi mein bahut kam.",
            "Saal mein 2-3 baar aadhi dose.", m(4, 9),
            "Patte jhurrite ya girna = zyada ya kam paani, mitti check karo."),
        p("peace lily,spathiphyllum", "Peace Lily", "Spathiphyllum",
            "Kam se madhyam ujaala, seedhi dhoop nahi",
            "Mitti halki geeli rakho. Patte jhuk jaayein to paani maango, paani ke baad seedhe ho jaate hain.",
            "Aadhi dose NPK, mahine mein ek baar.", m(3, 10),
            "Brown nok = tap ke paani ka chlorine ya fluoride, ya sookhi hawa. Phool nahi = roshni kam."),
        p("areca palm,areca,dypsis,butterfly palm", "Areca Palm", "Areca Palm",
            "Tez ujaala, seedhi tez dhoop nahi",
            "Upar ki 2-3 cm sookhe to; sardi mein kam.",
            "Vermicompost 2 muththi, 6 hafte mein ek baar.", m(3, 10),
            "Brown nok = sookhi hawa ya namak. Spider mite: patte dho do aur neem spray."),
        p("spider plant,chlorophytum", "Spider Plant", "Chlorophytum",
            "Tez ujaala, seedhi dhoop nahi",
            "Upar ki 2-3 cm sookhe to; mitti halki geeli.",
            "Aadhi dose NPK, mahine mein ek baar.", m(3, 10),
            "Brown nok = tap ke paani ka fluoride ya namak: filter ya baarish ka paani do."),
        p("rubber plant,ficus elastica,rubber", "Rubber Plant", "Ficus Elastica",
            "Tez ujaala, subah ki dhoop theek",
            "Upar ki 3-4 cm sookhe to; sardi mein kam.",
            "NPK aadhi dose, 4-6 hafte mein.", m(3, 10),
            "Achanak patte girna = jagah ya paani badalne ka tanaav. Patte saaf kapde se pochho."),
        p("monstera,swiss cheese plant", "Monstera", "Monstera Deliciosa",
            "Tez ujaala, seedhi dhoop nahi",
            "Upar ki 3-4 cm sookhe to.",
            "NPK aadhi dose, mahine mein ek baar.", m(3, 10),
            "Patte mein kataan nahi = roshni kam. Peele patte = zyada paani."),
        p("guldaudi,gulda udi,chrysanthemum,mums,guldawari", "Guldaudi", "Chrysanthemum",
            "Tez dhoop, roz 5-6 ghante",
            "Mitti geeli rakho par paani jama nahi.",
            "Shuru mein NPK 19:19:19 aadhi dose; kali aane par bone meal ya 0:52:34 aadhi dose. Har 15 din.", m(7, 11),
            "Nok todna (pinching) 2-3 baar ghana banata hai. Leaf miner: neem tel. Patton par daag: fungicide."),
        p("gudhal,hibiscus,jaswand,jasud", "Gudhal", "Hibiscus",
            "Tez dhoop, roz 5-6 ghante ya zyada",
            "Garmi mein roz paani; mitti geeli rakho.",
            "Vermicompost 2 muththi, har 3-4 hafte; phool ke liye bone meal 1 chhoti muththi.", m(3, 10),
            "Kaliyan jhadna = paani ki kami, thrips ya achanak badlav. Mealybug aur aphid: sabun ya neem spray."),
        p("genda,marigold,gendha", "Genda", "Marigold",
            "Tez dhoop, roz 5-6 ghante",
            "Mitti halki geeli, sirf jad mein paani.",
            "Shuru mein vermicompost; kali aane par nitrogen band, bone meal 1 chhoti muththi.", m(9, 12) + m(1, 2),
            "Murjhaye phool tod do. Mite ya fungus: neem tel, patton par paani nahi."),
        p("bougainvillea,bougainvilia,baganbel,bagan bel,paper flower", "Bougainvillea", "Bougainvillea",
            "Tez dhoop, roz 6 ghante ya zyada",
            "Kam paani. Mitti poori sookhne par; thoda tanaav phool badhata hai.",
            "Phool ke liye bone meal 1 chhoti muththi. Zyada nitrogen ya paani se sirf patte aate hain.", m(3, 10),
            "Phool nahi = zyada paani ya nitrogen, ya dhoop kam. Phool ke baad halki chhatai."),
        p("chameli,jasmine,jasminum officinale", "Chameli", "Jasmine",
            "Tez dhoop, roz 5-6 ghante",
            "Mitti halki geeli rakho; sardi mein kam.",
            "Vermicompost 2 muththi + bone meal 1 chhoti muththi, har 4-6 hafte.", m(3, 10),
            "Phool ke baad chhatai. Aphid ya whitefly: neem ya sabun spray."),
        p("adenium,desert rose,adenium obesum", "Adenium", "Desert Rose",
            "Tez dhoop, roz 6 ghante ya zyada",
            "Mitti poori sookhne par; sardi mein bahut kam ya band.",
            "Phool ke liye bone meal 1 chhoti muththi ya 0:52:34 aadhi dose, 4 hafte mein.", m(4, 9),
            "Tana narm ya peela = jad sadna (zyada paani). Sardi mein patte girna normal."),
        p("portulaca,moss rose,nau baje ka phool,nine o clock,luni", "Nau Baje Ka Phool", "Portulaca",
            "Tez dhoop, dhoop mein hi khilta hai",
            "Kam paani, ret wali mitti.",
            "Khaad ki zaroorat kam; mahine mein ek baar halki.", m(3, 9),
            "Zyada paani se tana sadta hai."),
        p("kadi patta,curry leaf,curry patta,meetha neem,kadipatta", "Kadi Patta", "Curry Leaf",
            "Tez dhoop, roz 5-6 ghante",
            "Upar ki 2-3 cm sookhe to; paani jama nahi.",
            "Vermicompost 2-3 muththi ya neem khali 1 muththi, har 4-6 hafte.", m(3, 10),
            "Peele patte = nitrogen ya iron ki kami, ya jama paani. Patte murre = aphid ya psyllid: neem tel spray."),
        p("pudina,mint,peppermint", "Pudina", "Mint",
            "Aadhi dhoop (3-4 ghante), tez dopahar se bachao",
            "Mitti hamesha halki geeli.",
            "Vermicompost 1-2 muththi, mahine mein ek baar.", m(2, 11),
            "Upar se katte raho to ghana hota hai. Patton par jang jaise daag (rust): daag wale patte hatao."),
        p("nimbu,lemon,kagzi nimbu,lime", "Nimbu", "Lemon",
            "Tez dhoop, roz 6-8 ghante",
            "Gehra paani, upar ki 3-4 cm sookhe to; paani jama nahi.",
            "Vermicompost 3-4 muththi + neem khali 1 muththi, har 6 hafte.", m(2, 10),
            "Patton par chaandi jaisi surang = leaf miner: nayi patti par neem tel. Naye patte peele = iron ya zinc ki kami."),
        p("mirchi,chilli,chili,hari mirch,lal mirch", "Mirchi", "Chilli",
            "Tez dhoop, 6+ ghante",
            "Mitti halki geeli; sookhne mat do.",
            "Shuru mein vermicompost; phool aane par bone meal 1 chhoti muththi ya 0:52:34 aadhi dose.", m(2, 11),
            "Patte murre ya chhote = mite ya thrips: neem tel spray. Phool jhadna = garmi ya paani ki kami."),
        p("tamatar,tomato", "Tamatar", "Tomato",
            "Tez dhoop, 6-8 ghante",
            "Roz ek jaisa paani; kabhi sookha kabhi geela nahi.",
            "Vermicompost + phool aane par bone meal; ande ka chhilka kuchal kar mila do.", m(9, 12) + m(1, 3),
            "Patte murre = whitefly ya virus. Phal ke neeche kaala gaddha = paani ya calcium ka asantulan."),
        p("fern,boston fern,nephrolepis", "Fern", "Boston Fern",
            "Tez ujaala, seedhi dhoop nahi",
            "Mitti hamesha halki geeli.",
            "Aadhi dose NPK, mahine mein ek baar.", m(3, 10),
            "Patte sookhe ya kurkure = sookhi hawa ya paani ki kami."),
        p("cactus,kaktus,succulent,thor,nagphani", "Kaktus", "Cactus",
            "Tez dhoop, roz 5-6 ghante",
            "Poori sookhne par; sardi mein lagbhag band.",
            "Saal mein 2 baar bahut halki.", m(4, 9),
            "Narm ya bhoora = zyada paani."),
        p("crossandra,aboli,kanakambaram", "Aboli", "Crossandra",
            "Tez ujaala, 4-5 ghante dhoop",
            "Mitti halki geeli.",
            "Vermicompost 2 muththi + phool ke liye bone meal, har 4 hafte.", m(3, 10),
            "Thand se patte girte hain, sardi mein bachao."),
        p("sadabahar,sadabahaar,periwinkle,vinca,catharanthus", "Sadabahar", "Periwinkle",
            "Tez dhoop",
            "Kam paani; sookhne par.",
            "Bahut halki, mahine mein ek baar.", m(3, 10),
            "Zyada paani se fungus. Ye mazboot paudha hai."),
        p("rugmini,ixora", "Rugmini", "Ixora",
            "Tez dhoop se aadhi dhoop",
            "Mitti halki geeli.",
            "Vermicompost 2 muththi, har 4-6 hafte. Thodi khatti mitti pasand (chai patti ki khaad).", m(3, 10),
            "Naye patte peele aur nasein hari = iron ki kami."),
        p("champa,plumeria,frangipani,temple tree", "Champa", "Plumeria",
            "Tez dhoop, 6+ ghante",
            "Garmi mein hafte mein 1-2 baar; sardi mein band (patte girna normal).",
            "Phool ke liye bone meal 1 chhoti muththi ya 0:52:34 aadhi dose; zyada nitrogen nahi.", m(4, 9),
            "Patton par narangi jang jaisa powder = rust fungus: daag wale patte hatao, fungicide."),
        p("lemongrass,lemon grass,gavti chai,gawati chaha", "Lemongrass", "Lemongrass",
            "Tez dhoop, 6+ ghante",
            "Roz ya ek din chhod kar; mitti halki geeli.",
            "Vermicompost 2-3 muththi, har 4 hafte (nitrogen pasand hai).", m(3, 10),
            "Sookhe patte neeche se hata do. Jhund bade hon to baant do.")
    )

    fun find(name: String): KbPlant? {
        val n = name.trim().lowercase()
        if (n.length < 3) return null
        return plants.firstOrNull { pl -> pl.keys.any { it == n } }
            ?: plants.firstOrNull { pl -> pl.keys.any { it.length >= 4 && (n.contains(it) || it.contains(n)) } }
    }

    fun forPlant(pl: Plant): KbPlant? = find(pl.hindi) ?: find(pl.english)

    fun fert(kb: KbPlant?, month: Int): String {
        val winter = month == 11 || month == 12 || month == 1 || month == 2
        if (kb == null) {
            return if (winter) "Abhi sardi hai: khaad mat do. Paudha dheere chal raha hai."
            else "Vermicompost 1-2 muththi upar se mila do, har 4-6 hafte. Rasayanik khaad (NPK ya DAP) ho to sirf ek chutki, geeli mitti mein."
        }
        if (month in kb.months) return kb.feed
        var next = month
        for (i in 1..12) {
            next = if (next == 12) 1 else next + 1
            if (next in kb.months) break
        }
        return "Abhi khaad mat do, " + kb.hindi + " is mausam mein dheere chalta hai. Agli khaad " + MONTH_NAMES[next - 1] + " se."
    }

    /** AI ko bheja jaane wala bharosemand context. */
    fun notes(kb: KbPlant?): String =
        if (kb == null) "" else
            "Bharosemand notes (" + kb.hindi + "): Roshni: " + kb.light + ". Paani: " + kb.water +
                ". Khaad: " + kb.feed + ". Dhyan do: " + kb.watch
}

data class Protocol(
    val title: String,
    val steps: List<Step>,
    val buy: String,
    val recheckDays: Int,
    val speech: String
)

sealed interface Node {
    data class Q(val q: String, val opts: List<Pair<String, Node>>) : Node
    data class R(val p: Protocol) : Node
}

data class Symptom(val id: String, val label: String, val tree: Node)

private fun s(t: String) = Step(t, true)
private fun w(t: String) = Step(t, false)

object Protos {
    val OVER = Protocol(
        "Zyada paani (jad sadne ka khatra)",
        listOf(
            s("Paani abhi band. Upar ki 3-5 cm mitti sookhne tak ruko (succulent ya snake plant mein poori mitti sookhne tak)."),
            s("Gamle ke neeche ke chhed check karo, band hon to saaf karo. Plate ya tray mein ruka paani phenk do."),
            s("Mitti se badbu aaye ya jadein kaali aur galti dikhein to paudha nikaalo, galti jadein saaf kainchi se kaato, aur nayi halki mitti (mitti + cocopeat + ret ya perlite) mein lagao."),
            w("Repot ke baad 1 hafte chhaon mein rakho. Nayi patti aane tak khaad mat do.")
        ),
        "", 7,
        "पानी अभी बंद करें। ऊपर की मिट्टी सूखने दें और गमले के छेद साफ़ करें। जड़ें सड़ी हों तो काटकर नई मिट्टी में लगाएँ।"
    )
    val UNDER = Protocol(
        "Paani ki kami",
        listOf(
            s("Gamle ko paani se bhar do jab tak neeche se paani na nikle. Mitti bahut sookhi ho aur paani na pakadti ho to gamla 20-30 minute paani ki baalti mein rakho."),
            s("Phir upar ki 2-3 cm mitti sookhne par hi paani do. Ungli mitti mein daal kar check karo."),
            w("Upar 1-2 cm sookhe patte ya naariyal ka bhoosa bichha do, nami zyada der tikegi.")
        ),
        "", 3,
        "गमले को तब तक पानी दें जब तक नीचे से न निकले। फिर ऊपर की मिट्टी सूखने पर ही पानी दें।"
    )
    val NITRO = Protocol(
        "Nitrogen ki kami (neeche ke purane patte poore peele)",
        listOf(
            s("Vermicompost 2-3 muththi gamle ki upar ki mitti mein mila do (ya sadi gobar ki khaad)."),
            s("Tez asar ke liye ghulansheel NPK 19:19:19: aadha chhota chamach (lagbhag 1-2 gram) 1 litre paani mein, geeli mitti par, 15 din mein ek baar, 2-3 baar. Packet ki matra se zyada nahi."),
            w("Chai ki patti (dho kar sukhi hui) ya kele ka chhilka thoda thoda mitti mein milao, dheere asar karta hai.")
        ),
        "Ghulansheel NPK 19:19:19 (chhota pack kaafi) ya vermicompost", 14,
        "नीचे के पुराने पत्ते पीले हैं, यानी नाइट्रोजन की कमी। वर्मीकम्पोस्ट दें, या हल्का एनपीके पानी में घोलकर डालें।"
    )
    val IRON = Protocol(
        "Iron ki kami (naye patte peele, nasein hari)",
        listOf(
            s("Chelated iron (Fe-EDTA) 0.5-1 gram 1 litre paani mein, mitti mein daalo ya shaam ko patton par spray karo. 15 din mein ek baar, 2 baar."),
            s("Tap ka paani kadak (alkaline) ho to kabhi kabhi baarish ya filter ka paani do."),
            w("Ghar ki compost mitti sudharti hai, par dheere.")
        ),
        "Chelated iron (Fe-EDTA) ya micronutrient mix", 14,
        "नए पत्ते पीले और नसें हरी हैं, यानी आयरन की कमी। चीलेटेड आयरन पानी में घोलकर दें।"
    )
    val SALT = Protocol(
        "Mitti mein namak jama (tips brown)",
        listOf(
            s("Mitti ko saaf paani se flush karo: gamle ke aayatan ka 3 guna paani dheere dheere daalo, jab tak neeche se saaf paani na nikle."),
            s("4 hafte khaad band. Phir sirf aadhi matra mein."),
            s("Peace lily, spider plant, dracaena jaise paudhon ko filter ya baarish ka paani do. Tap ka chlorine ya fluoride tips jalata hai."),
            w("Brown nok ko saaf kainchi se patti ke asli aakar mein kaat do. Kati nok hari nahi hogi, par nayi patti theek aayegi.")
        ),
        "", 21,
        "मिट्टी में नमक जमा है। गमले को तीन गुना साफ़ पानी से धो दें और चार हफ़्ते खाद बंद रखें।"
    )
    val HUMID = Protocol(
        "Sookhi hawa (nok brown)",
        listOf(
            s("Paudha AC ya heater ke seedhe jhonke se door rakho."),
            w("Kai paudhe paas paas rakho, ya gamle ke neeche kankar-paani ki tray (gamla paani mein na doobe)."),
            w("Hafte mein 1-2 baar subah patton par halka paani chhidko, phoolon par nahi."),
            s("Brown nok saaf kainchi se kaat do.")
        ),
        "", 14,
        "हवा सूखी है। पौधे को एसी या हीटर की सीधी हवा से दूर रखें और भूरी नोक काट दें।"
    )
    val FUNGAL = Protocol(
        "Fungus se patte par daag",
        listOf(
            s("Daag wale patte tod kar kachre mein phenko (compost mein nahi)."),
            s("Paani sirf jad mein, subah ke time do. Patton par paani na jaaye. Paudhon ke beech hawa aane do."),
            s("Fungicide spray: copper oxychloride 3 gram ya mancozeb 2.5 gram 1 litre paani mein, patti ke dono taraf. 10-14 din ke gap se 2-3 baar. Packet ke label ke hisaab se."),
            w("Neem tel 5 ml + 1 litre paani + 2-3 boond liquid soap sirf bachav ke liye. Gambhir fungus mein akela kaafi nahi.")
        ),
        "Copper oxychloride ya mancozeb fungicide. Dastane pehno, bachchon aur pets se door rakho.", 10,
        "पत्तों पर फफूंद के दाग हैं। दाग वाले पत्ते हटाएँ, पानी सिर्फ़ जड़ में दें, और कॉपर ऑक्सीक्लोराइड या मैंकोज़ेब का स्प्रे करें।"
    )
    val MILDEW = Protocol(
        "Safed powder jaisi fungus (powdery mildew)",
        listOf(
            s("Zyada kharab patte tod do."),
            s("Wettable sulphur 2 gram 1 litre paani mein spray, 7-10 din mein, 2-3 baar. Tez dhoop ya 35 degree se upar garmi mein spray mat karo."),
            w("Halka maamla ho to baking soda 1 chhota chamach + 2-3 boond liquid soap 1 litre paani mein, ya neem tel 5 ml per litre, hafte mein ek baar."),
            s("Paudhe bheed mein na rakho aur shaam ko patton par paani mat daalo.")
        ),
        "Wettable sulphur fungicide (gambhir hone par)", 7,
        "सफ़ेद पाउडर जैसी फफूंद है। ज़्यादा ख़राब पत्ते हटाएँ और गंधक वाला फफूंदनाशक छिड़कें। तेज़ धूप में स्प्रे न करें।"
    )
    val MEALY = Protocol(
        "Mealybug (rui jaise safed keede)",
        listOf(
            s("Har keede par ear-bud ya rui ki baati spirit (70% isopropyl alcohol) mein bhigo kar lagao. Keede mar jaate hain."),
            s("Phir neem tel 5 ml + 1 litre paani + 2-3 boond liquid soap, patton ke neeche bhi, 7 din mein ek baar, 3 baar."),
            w("Naya paudha ghar laane par 2 hafte alag rakho.")
        ),
        "Spirit ya isopropyl alcohol (medical shop)", 7,
        "सफ़ेद रुई जैसे कीड़े हैं। हर कीड़े पर स्पिरिट लगी रुई छुआएँ, फिर हफ़्ते में एक बार नीम तेल का स्प्रे करें।"
    )
    val APHID = Protocol(
        "Aphid (naram tanon par chhote hare ya kaale keede)",
        listOf(
            s("Paani ki tez dhaar se keede dho do, subah ke time."),
            s("Phir halka sabun paani: 5 ml liquid soap + 1 litre paani, spray, 3-4 din mein, 3 baar."),
            s("Neem tel 5 ml per litre ka spray beech beech mein."),
            w("Chiti hon to unka raasta rokna, kyunki wo aphid paalti hain.")
        ),
        "", 7,
        "छोटे हरे कीड़े हैं। पानी की तेज़ धार से धोएँ और फिर साबुन के पानी का स्प्रे करें।"
    )
    val WHITE = Protocol(
        "Whitefly (patton ke neeche chhoti safed makkhi)",
        listOf(
            s("Peele sticky trap (chipchipe peele card) paudhe ke paas laga do."),
            s("Neem tel 5 ml + 1 litre paani + 2-3 boond soap, patton ke NEECHE ki taraf, shaam ko, 5-7 din mein, 3-4 baar."),
            w("Bahut zyada ho to pehle paani ki dhaar se patte neeche se dho do.")
        ),
        "Peele sticky trap (garden shop)", 7,
        "सफ़ेद मक्खी है। पीले चिपचिपे कार्ड लगाएँ और पत्तों के नीचे नीम तेल का स्प्रे करें।"
    )
    val MITES = Protocol(
        "Spider mite (patton par mahin jaale)",
        listOf(
            s("Poore paudhe ko paani se dho do, patton ke neeche bhi. Mite sookhi garm hawa mein badhte hain."),
            s("Neem tel 5 ml + 1 litre paani + soap, ya sirf sabun paani, har 5 din mein, 3-4 baar, patti ke neeche zaroor."),
            w("Paudhe ke aas-paas nami badhao."),
            s("Bahut bura ho to miticide (garden shop) label ke hisaab se.")
        ),
        "Sirf gambhir hone par miticide", 5,
        "पत्तों पर महीन जाले हैं, यानी माइट्स। पौधे को पानी से धोएँ और पाँच दिन में नीम तेल का स्प्रे करें।"
    )
    val HEAT = Protocol(
        "Garmi ka tanaav",
        listOf(
            s("Dopahar ki tez dhoop se bachao: 40-50% shade net ya halki chhaon."),
            s("Paani subah ya shaam ko do, dopahar mein nahi. Gamla garm deewar ya farsh se door rakho."),
            w("Mitti par sookhe patton ki mulch bichha do.")
        ),
        "", 3,
        "गर्मी का तनाव है। दोपहर की तेज़ धूप से बचाएँ और पानी सुबह या शाम को दें।"
    )
    val STRESS = Protocol(
        "Jagah ya mausam badalne ka tanaav",
        listOf(
            s("Paudhe ko baar baar mat hilao. Ek jagah, ek jaisi roshni rakho."),
            s("Paani tabhi do jab upar ki mitti sookhe. Na zyada, na kam."),
            w("2-3 hafte intezaar karo. Nayi patti aane lage to sab theek hai.")
        ),
        "", 14,
        "पौधा जगह या मौसम बदलने से तनाव में है। उसे बार बार न हिलाएँ और दो से तीन हफ़्ते इंतज़ार करें।"
    )
    val WINTER = Protocol(
        "Sardi ka asar (patte girna)",
        listOf(
            s("Paani kam do: upar ki 3-4 cm mitti sookhne par hi."),
            s("Khaad abhi band. Paudha dheere chal raha hai, khaad se jad jal sakti hai."),
            w("Bahut thandi raat (8 degree se neeche) mein paudhe ko kapde se dhak do ya andar le aao."),
            w("Girte patte utha kar saaf rakho, fungus na pale.")
        ),
        "", 14,
        "सर्दी में पत्ते गिरना आम बात है। पानी कम दें, खाद बंद रखें और ठंडी रात में पौधा ढक दें।"
    )
    val FLOWER = Protocol(
        "Phool nahi aa rahe",
        listOf(
            s("Roz kam se kam 5-6 ghante seedhi dhoop mein rakho (phool wale paudhe)."),
            s("Nitrogen zyada ho to patte bante hain, phool nahi. Nitrogen band karo, phosphorus-potash do: bone meal 1 chhoti muththi, ya ghulansheel 10:52:10 ya 0:52:34, 1 gram per litre, 15 din mein ek baar."),
            w("Murjhaye phool tod do, nayi kaliyan aati hain.")
        ),
        "Bone meal ya ghulansheel 0:52:34 / 10:52:10", 21,
        "फूल के लिए रोज़ पाँच से छह घंटे सीधी धूप चाहिए। नाइट्रोजन बंद करें और बोन मील जैसी फॉस्फोरस वाली खाद दें।"
    )

    val all = listOf(OVER, UNDER, NITRO, IRON, SALT, HUMID, FUNGAL, MILDEW, MEALY, APHID, WHITE, MITES, HEAT, STRESS, WINTER, FLOWER)

    /** AI ko diye jaane wale pakke ilaaj (inhi par jawab banao). */
    val digest: String = all.joinToString("\n") { pr ->
        "- " + pr.title + ": " + pr.steps.joinToString(" | ") { it.text }
    }

    private fun pests(): Node = Node.Q(
        "Kya dikh raha hai?",
        listOf(
            "Safed rui jaise gole" to Node.R(MEALY),
            "Chhote hare ya kaale keede" to Node.R(APHID),
            "Patton ke neeche chhoti safed makkhi" to Node.R(WHITE),
            "Mahin jaale, patte chitkabre" to Node.R(MITES)
        )
    )

    val symptoms: List<Symptom> = listOf(
        Symptom("yellow", "Patte peele", Node.Q(
            "Kaunse patte peele hain?",
            listOf(
                "Neeche ke purane patte" to Node.Q(
                    "Mitti kaisi rehti hai?",
                    listOf(
                        "Zyada geeli, der tak geeli" to Node.R(OVER),
                        "Sookhi, paani kam diya" to Node.R(UNDER),
                        "Normal, khaad bahut din se nahi di" to Node.R(NITRO)
                    )
                ),
                "Naye upar ke patte, nasein hari" to Node.R(IRON),
                "Poore paudhe par, chipchipa ya keede" to pests(),
                "Sardi mein ya jagah badalne ke baad" to Node.R(STRESS)
            )
        )),
        Symptom("tips", "Tips brown", Node.Q(
            "Brown nok ke saath kya hai?",
            listOf(
                "Mitti aksar sookhi rehti hai" to Node.R(UNDER),
                "Tap ka paani ya khaad kaafi di, mitti purani" to Node.R(SALT),
                "AC, garmi ya sookhi hawa" to Node.R(HUMID)
            )
        )),
        Symptom("spots", "Daag", Node.Q(
            "Kaise daag hain?",
            listOf(
                "Kaale ya brown, kinare peele" to Node.R(FUNGAL),
                "Safed powder jaisa" to Node.R(MILDEW),
                "Tez dhoop se jale sookhe daag" to Node.R(HEAT)
            )
        )),
        Symptom("pests", "Keede", pests()),
        Symptom("wilt", "Murjha raha", Node.Q(
            "Ungli se mitti dabao, kaisi hai?",
            listOf(
                "Sookhi" to Node.R(UNDER),
                "Geeli ya badbu aa rahi hai" to Node.R(OVER),
                "Normal, par dhoop tez hai" to Node.R(HEAT)
            )
        )),
        Symptom("drop", "Patte jhad rahe", Node.Q(
            "Kab se aur kyun?",
            listOf(
                "Jagah ya mausam badla" to Node.R(STRESS),
                "Paani zyada ho gaya" to Node.R(OVER),
                "Garmi aur tez dhoop" to Node.R(HEAT),
                "Sardi ka mausam" to Node.R(WINTER)
            )
        )),
        Symptom("flower", "Phool nahi", Node.R(FLOWER))
    )

    fun symptom(id: String?): Symptom? = symptoms.firstOrNull { it.id == id }
}
