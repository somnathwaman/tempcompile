package com.hingoli.core.search

/**
 * Shared English <-> Marathi <-> Hinglish Synonym Matcher for Hingoli Connect.
 * Mirrors web/api/v1/helpers/search_synonyms.php so instant client-side filters
 * match English, Devanagari Marathi, and Hinglish queries identically.
 */
object BilingualSearch {

    private val synonymGroups: List<List<String>> = listOf(
        // Real Estate & Property
        listOf("plot", "plots", "ploat", "प्लॉट", "प्लोट", "जागा", "खुली जागा"),
        listOf("house", "home", "ghar", "bungalow", "bangla", "flat", "apartment", "villa", "1bhk", "2bhk", "3bhk", "घर", "बंगला", "फ्लॅट", "निवास", "सदनिका"),
        listOf("farm", "farmland", "agriculture", "agri", "land", "shet", "sheti", "sheth", "jamin", "शेत", "शेती", "जमीन", "बागायती", "जिरायती"),
        listOf("shop", "store", "showroom", "gala", "dukan", "dukaan", "commercial", "दुकान", "गाला", "शोरूम", "स्टोअर", "कॉमर्शियल"),
        listOf("rent", "rental", "lease", "bhadyane", "bhade", "kirayane", "kiraya", "भाड्याने", "भाडे", "किरायाने", "किराया"),
        listOf("sale", "sell", "buy", "vikri", "vikne", "kharedi", "विक्री", "विक्रीसाठी", "विकणे", "खरेदी"),
        listOf("room", "rooms", "pg", "hostel", "1rk", "kholi", "खोली", "रूम", "वसतिगृह", "हॉस्टेल", "पीजी"),
        listOf("corner", "कॉर्नर", "कोपरा"),

        // Transport, Auto & Vehicles
        listOf("auto", "rickshaw", "riksha", "autorickshaw", "ऑटो", "रिक्षा"),
        listOf("cab", "car", "taxi", "gadi", "gaadi", "कार", "कॅब", "टॅक्सी", "गाडी", "चारचाकी"),
        listOf("tempo", "pickup", "goods", "loading", "transport", "carrier", "truck", "टेम्पो", "मालवाहू", "ट्रान्सपोर्ट", "वाहतूक", "लोडिंग"),
        listOf("travel", "travels", "tour", "tours", "ट्रॅव्हल्स", "टूर्स", "प्रवास"),
        listOf("bus", "st", "msrtc", "बस", "एसटी"),
        listOf("bike", "motorcycle", "scooter", "scooty", "activa", "splendor", "pulsar", "बाईक", "दुचाकी", "स्कूटर", "मोटारसायकल"),
        listOf("cycle", "bicycle", "सायकल"),
        listOf("tractor", "harvester", "ट्रॅक्टर", "हार्वेस्टर"),

        // Home & Local Services
        listOf("electrician", "electric", "electrical", "wiring", "light", "इलेक्ट्रिशियन", "इलेक्ट्रिक", "वायरिंग", "वीज", "लाईट"),
        listOf("plumber", "plumbing", "pipe", "tap", "nal", "प्लंबर", "प्लंबिंग", "नळ", "पाईप"),
        listOf("ac", "air conditioner", "fridge", "refrigerator", "cooler", "repair", "एसी", "फ्रिज", "कुलर", "दुरुस्ती", "रिपेअर"),
        listOf("carpenter", "furniture", "wood", "sofa", "bed", "chair", "table", "cupboard", "सुतार", "फर्निचर", "लाकडी", "सोफा", "बेड", "पलंग", "खुर्ची", "टेबल", "कपाट"),
        listOf("painter", "painting", "paint", "color", "colour", "पेंटर", "पेंटिंग", "रंगकाम", "रंग"),
        listOf("clean", "cleaning", "cleaner", "wash", "laundry", "सफाई", "स्वच्छता", "वॉश", "धुलाई"),
        listOf("pest", "pest control", "termite", "पेस्ट", "कीटक"),
        listOf("mechanic", "garage", "puncture", "tyre", "battery", "मेकॅनिक", "गॅरेज", "पंक्चर", "टायर", "बॅटरी"),
        listOf("salon", "barber", "hair", "parlour", "parlor", "beauty", "bridal", "mehendi", "makeup", "सलून", "ब्युटी पार्लर", "पार्लर", "मेकअप", "मेहंदी"),
        listOf("photo", "photography", "studio", "camera", "video", "drone", "frame", "फोटो", "फोटोग्राफी", "स्टुडिओ", "कॅमेरा", "व्हिडिओ", "फ्रेम", "ड्रोन"),
        listOf("catering", "event", "wedding", "mandap", "decor", "dj", "band", "sound", "कॅटरिंग", "इव्हेंट", "लग्न", "मंडप", "डेकोरेशन", "डीजे", "बँड"),
        listOf("ro purifier", "water purifier", "purifier", "water filter", "फिल्टर", "वॉटर प्युरिफायर"),
        listOf("cctv", "security", "सीसीटीव्ही", "सुरक्षा"),
        listOf("borewell", "motor", "pump", "बोअरवेल", "मोटर", "पंप"),
        listOf("glass", "aluminium", "steel", "railing", "welding", "काच", "स्टील", "रेलिंग", "वेल्डिंग"),
        listOf("advocate", "lawyer", "legal", "ca", "tax", "gst", "lic", "insurance", "loan", "वकील", "टॅक्स", "विमा", "कर्ज", "लोन"),

        // Health & Medical
        listOf("doctor", "dr.", "clinic", "physician", "डॉक्टर", "दवाखाना", "क्लिनिक"),
        listOf("hospital", "nursing", "maternity", "icu", "rugnalay", "हॉस्पिटल", "रुग्णालय", "मॅटर्निटी"),
        listOf("dental", "dentist", "tooth", "teeth", "daat", "दात", "डेंटल", "दंत"),
        listOf("medical", "pharmacy", "chemist", "medicine", "मेडिकल", "औषध", "फार्मसी"),
        listOf("lab", "pathology", "diagnostic", "blood", "sonography", "लॅब", "तपासणी", "रक्त", "सोनोग्राफी"),
        listOf("skin", "dermatologist", "त्वचा", "स्किन"),
        listOf("child", "pediatric", "balrugnalay", "बालरुग्ण", "बालरुग्णालय"),
        listOf("eye", "optical", "chasma", "डोळे", "चष्मा"),
        listOf("ortho", "bone", "हाडे", "ऑर्थो"),
        listOf("gym", "fitness", "yoga", "जिम", "फिटनेस", "व्यायाम", "योगा"),

        // Education & Jobs
        listOf("school", "vidyalaya", "highschool", "cbse", "शाळा", "विद्यालय", "स्कूल"),
        listOf("college", "mahavidyalaya", "institute", "कॉलेज", "महाविद्यालय", "संस्था"),
        listOf("class", "classes", "tuition", "coaching", "academy", "क्लास", "क्लासेस", "शिकवणी", "अकॅडमी"),
        listOf("library", "abhyasika", "पुस्तकालय", "अभ्यासिका", "वाचनालय"),
        listOf("job", "jobs", "vacancy", "bharti", "naukri", "nokri", "नोकरी", "भरती", "काम", "जॉब"),
        listOf("teacher", "tutor", "शिक्षक"),
        listOf("driver", "ड्रायव्हर", "चालक"),
        listOf("accountant", "tally", "sales", "telecaller", "अकाउंटंट", "सेल्स", "टेलिकॉलर"),

        // Food, Hotels & Shopping
        listOf("hotel", "restaurant", "lodge", "lodging", "resort", "हॉटेल", "रेस्टॉरंट", "लॉज", "रिसॉर्ट"),
        listOf("dhaba", "mess", "bhojanalay", "tiffin", "food", "thali", "ढाबा", "मेस", "भोजनालय", "टिफिन", "जेवण"),
        listOf("cafe", "tea", "coffee", "chai", "dosa", "idli", "udpi", "कॅफे", "चहा", "नाष्टा", "कॉफी", "डोसा", "इडली"),
        listOf("cake", "bakery", "icecream", "sweet", "mithai", "modak", "pizza", "केक", "बेकरी", "आईस्क्रीम", "मिठाई", "मोदक", "पिझ्झा"),
        listOf("dairy", "milk", "dudh", "paneer", "ghee", "दूध", "डेअरी", "पनीर", "तूप"),
        listOf("kirana", "grocery", "supermarket", "mart", "किराणा", "सुपरमार्केट", "धान्य"),
        listOf("mobile", "phone", "smartphone", "iphone", "samsung", "redmi", "charger", "मोबाईल", "फोन", "चार्जर"),
        listOf("electronics", "appliance", "tv", "kettle", "iron", "mixer", "fan", "geyser", "इलेक्ट्रॉनिक्स", "टीव्ही", "मिक्सर", "इस्त्री", "पंखा", "केटली"),
        listOf("computer", "laptop", "printer", "संगणक", "कम्प्युटर", "लॅपटॉप", "प्रिंटर"),
        listOf("cloth", "clothes", "garment", "fashion", "saree", "shirt", "dress", "kapad", "कापड", "कपडे", "साडी", "फॅशन"),
        listOf("jewellery", "jewelry", "gold", "silver", "sonar", "दागिने", "सोने", "चांदी", "ज्वेलरी", "सोनार"),
        listOf("hardware", "cement", "tiles", "हार्डवेअर", "सिमेंट", "टाईल्स"),
        listOf("agro", "seed", "fertilizer", "pashu khadya", "कृषी", "बियाणे", "खते", "पशुखाद्य"),
        listOf("book", "books", "stationery", "puja", "gift", "toy", "toys", "पुस्तक", "पुस्तके", "बुक", "स्टेशनरी", "पूजा", "गिफ्ट", "खेळणी"),
        listOf("watch", "shoe", "shoes", "footwear", "bag", "bottle", "घड्याळ", "शूज", "चप्पल", "बॅग"),
        listOf("flour mill", "chakki", "girni", "चक्की", "गिरणी"),

        // Print & Xerox
        listOf("xerox", "photocopy", "copy", "झेरॉक्स", "कॉपी"),
        listOf("print", "printing", "printers", "pdf", "प्रिंट", "प्रिंटिंग", "प्रिंटर्स"),
        listOf("banner", "flex", "vinyl", "radium", "बॅनर", "फ्लेक्स", "रेडियम"),
        listOf("visiting card", "card", "stamp", "कार्ड", "व्हिजिटिंग कार्ड", "लग्नपत्रिका", "स्टॅम्प"),

        // Hingoli Localities
        listOf("hingoli", "हिंगोली"),
        listOf("nanded naka", "नांदेड नाका"),
        listOf("akola bypass", "akola road", "अकोला बायपास", "अकोला रोड"),
        listOf("station road", "railway station", "स्टेशन रोड", "रेल्वे स्टेशन"),
        listOf("bus stand", "बस स्टँड"),
        listOf("gandhi chowk", "गांधी चौक"),
        listOf("shivaji chowk", "shivaji nagar", "शिवाजी चौक", "शिवाजी नगर"),
        listOf("ntc", "एनटीसी"),
        listOf("jijamata nagar", "जिजामाता नगर"),
        listOf("siddharth nagar", "सिद्धार्थ नगर"),
        listOf("new mondha", "mondha", "नवा मोंढा", "मोंढा"),
        listOf("risala bazar", "risala", "रिसाला बाजार", "रिसाला"),
        listOf("kalamnuri", "कळमनुरी"),
        listOf("basmath", "basmat", "wasmat", "वसमत", "बसमत"),
        listOf("aundha", "औंढा"),
        listOf("sengaon", "सेनगाव"),
        listOf("nanded", "नांदेड"),
        listOf("parbhani", "परभणी"),
        listOf("washim", "वाशिम"),
    )

    private fun expandToken(token: String): List<String> {
        val tok = token.trim().lowercase()
        if (tok.isEmpty()) return emptyList()
        val result = linkedSetOf(tok)
        for (group in synonymGroups) {
            val matched = group.any { w ->
                w == tok || (tok.length >= 3 && (w.startsWith(tok) || w.contains(tok)))
            }
            if (matched) {
                result.addAll(group)
            }
        }
        return result.toList()
    }

    /**
     * Returns true if [haystacks] match [query] using direct substring OR English<->Marathi<->Hinglish synonyms.
     * Multi-word queries require every token's synonym group to match (or the full phrase verbatim).
     */
    fun matches(query: String, vararg haystacks: String?): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        val combined = haystacks.filterNotNull().joinToString(" ").lowercase()
        if (combined.isEmpty()) return false
        if (combined.contains(q)) return true

        // Direct multi-word phrase group match (e.g. "nanded naka", "visiting card")
        for (group in synonymGroups) {
            if (group.any { it == q }) {
                return group.any { combined.contains(it) }
            }
        }

        val tokens = q.split(Regex("[\\s,/&+\\-]+")).filter { it.length >= 2 }.take(4)
        if (tokens.isEmpty()) return combined.contains(q)
        return tokens.all { tok ->
            expandToken(tok).any { candidate -> combined.contains(candidate) }
        }
    }
}
