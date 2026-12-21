<?php
declare(strict_types=1);

/**
 * Shared English <-> Marathi <-> Hinglish Synonym Engine for Hingoli Connect.
 * Used across ALL search endpoints: listings, products, businesses, real_estate, sell_old.
 */

function hc_synonym_groups(): array
{
    static $groups = null;
    if ($groups !== null) {
        return $groups;
    }

    $groups = [
        // Real Estate & Property
        ['plot', 'plots', 'ploat', 'प्लॉट', 'प्लोट', 'जागा', 'खुली जागा', 'open plot', 'na plot'],
        ['house', 'home', 'ghar', 'bungalow', 'bangla', 'flat', 'apartment', 'villa', 'row house', '1bhk', '2bhk', '3bhk', 'घर', 'बंगला', 'फ्लॅट', 'निवास', 'सदनिका'],
        ['farm', 'farmland', 'agriculture', 'agri', 'land', 'shet', 'sheti', 'sheth', 'jamin', 'शेत', 'शेती', 'जमीन', 'बागायती', 'जिरायती', 'शेतजमीन'],
        ['shop', 'store', 'showroom', 'gala', 'dukan', 'dukaan', 'outlet', 'commercial', 'दुकान', 'गाला', 'शोरूम', 'स्टोअर', 'कॉमर्शियल'],
        ['rent', 'rental', 'lease', 'bhadyane', 'bhadya', 'bhade', 'kirayane', 'kiraya', 'भाड्याने', 'भाडे', 'किरायाने', 'किराया'],
        ['sale', 'sell', 'buy', 'purchase', 'vikri', 'vikne', 'kharedi', 'विक्री', 'विक्रीसाठी', 'विकणे', 'खरेदी'],
        ['room', 'rooms', 'pg', 'hostel', '1rk', 'kholi', 'खोली', 'रूम', 'वसतिगृह', 'हॉस्टेल', 'पीजी'],
        ['corner', 'कॉर्नर', 'कोपरा'],
        ['main road', 'highway', 'मुख्य रस्ता', 'रस्ता', 'हायवे'],

        // Transport, Auto & Vehicles
        ['auto', 'rickshaw', 'riksha', 'autorickshaw', 'ऑटो', 'रिक्षा', 'ऑटोरिक्षा'],
        ['cab', 'car', 'taxi', 'gadi', 'gaadi', 'four wheeler', 'कार', 'कॅब', 'टॅक्सी', 'गाडी', 'चारचाकी'],
        ['tempo', 'pickup', 'goods', 'loading', 'transport', 'carrier', 'truck', 'टेम्पो', 'मालवाहू', 'ट्रान्सपोर्ट', 'वाहतूक', 'लोडिंग', 'पिकअप'],
        ['travel', 'travels', 'tour', 'tours', 'trip', 'ट्रॅव्हल्स', 'टूर्स', 'प्रवास'],
        ['bus', 'st', 'msrtc', 'बस', 'एस.टी', 'एसटी'],
        ['bike', 'motorcycle', 'two wheeler', 'scooter', 'scooty', 'activa', 'splendor', 'pulsar', 'बाईक', 'दुचाकी', 'स्कूटर', 'गाडी', 'मोटारसायकल'],
        ['cycle', 'bicycle', 'सायकल'],
        ['tractor', 'harvester', 'ट्रॅक्टर', 'हार्वेस्टर'],

        // Home & Local Services
        ['electrician', 'electric', 'electrical', 'electricals', 'wiring', 'light', 'इलेक्ट्रिशियन', 'इलेक्ट्रिक', 'इलेक्ट्रिकल', 'वायरिंग', 'वीज', 'लाईट'],
        ['plumber', 'plumbing', 'pipe', 'tap', 'nal', 'water', 'प्लंबर', 'प्लंबिंग', 'नळ', 'पाईप'],
        ['ac', 'air conditioner', 'fridge', 'refrigerator', 'cooler', 'repair', 'cooling', 'एसी', 'फ्रिज', 'कुलर', 'दुरुस्ती', 'रिपेअर', 'सर्व्हिस'],
        ['carpenter', 'furniture', 'wood', 'wooden', 'sofa', 'bed', 'chair', 'table', 'cupboard', 'almari', 'सुतार', 'फर्निचर', 'लाकडी', 'सोफा', 'बेड', 'पलंग', 'खुर्ची', 'टेबल', 'कपाट'],
        ['painter', 'painting', 'paint', 'color', 'colour', 'putty', 'पेंटर', 'पेंटिंग', 'रंगकाम', 'रंग'],
        ['clean', 'cleaning', 'cleaner', 'wash', 'car wash', 'laundry', 'सफाई', 'स्वच्छता', 'वॉश', 'धुलाई', 'लॉन्ड्री'],
        ['pest', 'pest control', 'termite', 'पेस्ट', 'पेस्ट कंट्रोल', 'कीटक'],
        ['mechanic', 'garage', 'servicing', 'puncture', 'tyre', 'battery', 'मेकॅनिक', 'गॅरेज', 'सर्व्हिसिंग', 'पंक्चर', 'टायर', 'बॅटरी'],
        ['salon', 'saloon', 'barber', 'hair', 'parlour', 'parlor', 'beauty', 'bridal', 'mehendi', 'makeup', 'सलून', 'ब्युटी पार्लर', 'पार्लर', 'मेकअप', 'मेहंदी', 'ब्युटी'],
        ['photo', 'photography', 'studio', 'camera', 'video', 'drone', 'frame', 'फोटो', 'फोटोग्राफी', 'स्टुडिओ', 'कॅमेरा', 'व्हिडिओ', 'फ्रेम'],
        ['catering', 'caterer', 'event', 'wedding', 'mandap', 'decor', 'decoration', 'dj', 'band', 'sound', 'कॅटरिंग', 'इव्हेंट', 'लग्न', 'मंडप', 'डेकोरेशन', 'डीजे', 'बँड', 'साऊंड'],
        ['ro purifier', 'water purifier', 'purifier', 'water filter', 'फिल्टर', 'वॉटर प्युरिफायर', 'पाणी'],
        ['cctv', 'security', 'camera', 'automation', 'सीसीटीव्ही', 'सुरक्षा'],
        ['borewell', 'motor', 'rewinding', 'pump', 'बोअरवेल', 'मोटर', 'पंप'],
        ['glass', 'aluminium', 'aluminum', 'steel', 'railing', 'welding', 'fabrication', 'fiber door', 'काच', 'अ‍ॅल्युमिनियम', 'स्टील', 'रेलिंग', 'वेल्डिंग', 'दरवाजे'],
        ['architect', 'engineer', 'planner', 'interior', 'construction', 'contractor', 'आर्किटेक्ट', 'इंजिनियर', 'बांधकाम', 'कॉन्ट्रॅक्टर'],
        ['advocate', 'lawyer', 'legal', 'notary', 'ca', 'tax', 'gst', 'audit', 'auditor', 'lic', 'insurance', 'loan', 'वकील', 'टॅक्स', 'ऑडिट', 'विमा', 'कर्ज', 'लोन'],

        // Health & Medical
        ['doctor', 'dr.', 'clinic', 'physician', 'opd', 'डॉक्टर', 'दवाखाना', 'क्लिनिक', 'वैद्य'],
        ['hospital', 'nursing', 'maternity', 'icu', 'rugna', 'rugnalay', 'हॉस्पिटल', 'रुग्णालय', 'मॅटर्निटी', 'नर्सिंग'],
        ['dental', 'dentist', 'tooth', 'teeth', 'daat', 'cbct', 'दात', 'डेंटल', 'दंत'],
        ['medical', 'pharmacy', 'chemist', 'medicine', 'tablet', 'drug', 'मेडिकल', 'औषध', 'फार्मसी', 'गोळ्या'],
        ['lab', 'pathology', 'diagnostic', 'blood', 'test', 'sonography', 'xray', 'x-ray', 'लॅब', 'तपासणी', 'रक्त', 'सोनोग्राफी', 'पॅथॉलॉजी'],
        ['skin', 'derma', 'dermatologist', 'hair', 'cosmetic', 'laser', 'त्वचा', 'केस', 'स्किन'],
        ['child', 'kids', 'pediatric', 'balrugnalay', 'बालरुग्ण', 'बालरुग्णालय', 'लहान मुले'],
        ['eye', 'optical', 'spectacles', 'chasma', 'डोळे', 'चष्मा', 'नेत्र'],
        ['ortho', 'orthopedic', 'bone', 'joint', 'हाडे', 'ऑर्थो'],
        ['gym', 'fitness', 'workout', 'yoga', 'nutrition', 'जिम', 'फिटनेस', 'व्यायाम', 'योगा'],

        // Education & Jobs
        ['school', 'vidyalaya', 'highschool', 'high school', 'cbse', 'english medium', 'शाळा', 'विद्यालय', 'स्कूल'],
        ['college', 'mahavidyalaya', 'institute', 'nursing college', 'कॉलेज', 'महाविद्यालय', 'संस्था'],
        ['class', 'classes', 'tuition', 'coaching', 'academy', 'spoken english', 'क्लास', 'क्लासेस', 'शिकवणी', 'अकॅडमी'],
        ['library', 'abhyasika', 'reading room', 'पुस्तकालय', 'अभ्यासिका', 'वाचनालय', 'लायब्ररी'],
        ['job', 'jobs', 'vacancy', 'bharti', 'recruitment', 'naukri', 'nokri', 'नोकरी', 'भरती', 'काम', 'जॉब'],
        ['teacher', 'tutor', 'faculty', 'शिक्षक', 'सर', 'मॅडम'],
        ['driver', 'chauffeur', 'ड्रायव्हर', 'चालक'],
        ['accountant', 'tally', 'back office', 'telecaller', 'sales', 'executive', 'अकाउंटंट', 'सेल्स', 'टेलिकॉलर'],

        // Food, Hotels & Shopping
        ['hotel', 'restaurant', 'lodge', 'lodging', 'resort', 'stay', 'room', 'inn', 'yatri nivas', 'हॉटेल', 'रेस्टॉरंट', 'लॉज', 'लॉजिंग', 'रिसॉर्ट', 'यात्री निवास'],
        ['dhaba', 'mess', 'bhojanalay', 'bhojnalay', 'tiffin', 'food', 'lunch', 'dinner', 'veg', 'nonveg', 'thali', 'ढाबा', 'मेस', 'भोजनालय', 'टिफिन', 'जेवण', 'खानावळ'],
        ['cafe', 'tea', 'coffee', 'chai', 'nashta', 'snacks', 'udpi', 'dosa', 'idli', 'कॅफे', 'चहा', 'नाष्टा', 'कॉफी', 'डोसा', 'इडली'],
        ['cake', 'bakery', 'icecream', 'ice cream', 'sweet', 'sweets', 'mithai', 'modak', 'pizza', 'fast food', 'केक', 'बेकरी', 'आईस्क्रीम', 'मिठाई', 'मोदक', 'पिझ्झा'],
        ['dairy', 'milk', 'dudh', 'doodh', 'paneer', 'ghee', 'curd', 'दूध', 'डेअरी', 'पनीर', 'तूप', 'दही'],
        ['kirana', 'grocery', 'supermarket', 'mart', 'general store', 'provision', 'किराणा', 'सुपरमार्केट', 'जनरल स्टोअर', 'धान्य'],
        ['mobile', 'phone', 'smartphone', 'iphone', 'samsung', 'redmi', 'vivo', 'oppo', 'charger', 'earphone', 'मोबाईल', 'फोन', 'स्मार्टफोन', 'चार्जर'],
        ['electronics', 'electronic', 'appliance', 'appliances', 'tv', 'kettle', 'iron', 'mixer', 'fan', 'geyser', 'washing machine', 'इलेक्ट्रॉनिक्स', 'टीव्ही', 'मिक्सर', 'इस्त्री', 'पंखा', 'केटली'],
        ['computer', 'laptop', 'pc', 'printer', 'संगणक', 'कम्प्युटर', 'लॅपटॉप', 'प्रिंटर'],
        ['cloth', 'clothes', 'clothing', 'garment', 'fashion', 'saree', 'shirt', 'dress', 'textile', 'kapad', 'kapde', 'कापड', 'कपडे', 'साडी', 'फॅशन', 'ड्रेस'],
        ['jewellery', 'jewelry', 'gold', 'silver', 'sonar', 'दागिने', 'सोने', 'चांदी', 'ज्वेलरी', 'सोनार'],
        ['hardware', 'cement', 'tiles', 'sanitary', 'plywood', 'हार्डवेअर', 'सिमेंट', 'टाईल्स'],
        ['agro', 'agriculture', 'seed', 'seeds', 'fertilizer', 'pesticide', 'pashu khadya', 'khadya', 'कृषी', 'बियाणे', 'खते', 'औषधे', 'पशुखाद्य'],
        ['book', 'books', 'stationery', 'pen', 'notebook', 'puja', 'pooja', 'gift', 'toy', 'toys', 'पुस्तक', 'पुस्तके', 'बुक', 'स्टेशनरी', 'पूजा', 'गिफ्ट', 'खेळणी'],
        ['watch', 'shoe', 'shoes', 'footwear', 'bag', 'bottle', 'घड्याळ', 'शूज', 'चप्पल', 'बॅग'],
        ['flour mill', 'chakki', 'girni', 'चक्की', 'गिरणी', 'पिठ'],
        ['drone', 'ड्रोन'],
        ['cleaning', 'phenyl', 'detergent', 'soap', 'साबण', 'फिनाईल', 'डिटर्जंट'],

        // Print & Xerox
        ['xerox', 'photocopy', 'copy', 'झेरॉक्स', 'कॉपी'],
        ['print', 'printing', 'printers', 'pdf', 'document', 'book print', 'प्रिंट', 'प्रिंटिंग', 'प्रिंटर्स', 'बुक प्रिंट'],
        ['banner', 'flex', 'vinyl', 'hoarding', 'radium', 'board', 'बॅनर', 'फ्लेक्स', 'रेडियम', 'बोर्ड'],
        ['visiting card', 'card', 'invitation', 'wedding card', 'rubber stamp', 'stamp', 'कार्ड', 'व्हिजिटिंग कार्ड', 'लग्नपत्रिका', 'स्टॅम्प'],
        ['binding', 'spiral', 'lamination', 'बायंडिंग', 'लॅमिनेशन', 'स्पायरल'],

        // Hingoli Localities & Nearby Towns
        ['hingoli', 'हिंगोली'],
        ['nanded naka', 'नांदेड नाका'],
        ['akola bypass', 'akola road', 'अकोला बायपास', 'अकोला रोड'],
        ['station road', 'railway station', 'स्टेशन रोड', 'रेल्वे स्टेशन'],
        ['bus stand', 'st stand', 'बस स्टँड'],
        ['gandhi chowk', 'गांधी चौक'],
        ['shivaji chowk', 'shivaji nagar', 'शिवाजी चौक', 'शिवाजी नगर'],
        ['ntc', 'tapdiya', 'एनटीसी', 'तापडिया'],
        ['jijamata nagar', 'जिजामाता नगर'],
        ['siddharth nagar', 'सिद्धार्थ नगर'],
        ['new mondha', 'mondha', 'नवा मोंढा', 'मोंढा'],
        ['risala bazar', 'risala', 'रिसाला बाजार', 'रिसाला'],
        ['kalamnuri', 'कळमनुरी'],
        ['basmath', 'basmat', 'wasmat', 'वसमत', 'बसमत'],
        ['aundha', 'aundha nagnath', 'औंढा', 'औंढा नागनाथ'],
        ['sengaon', 'सेनगाव'],
        ['jintur', 'जिंतूर'],
        ['parbhani', 'परभणी'],
        ['washim', 'वाशिम'],
        ['nanded', 'नांदेड'],
        ['paltan', 'पलटण'],
        ['karwadi', 'करवाडी'],
        ['khatkali', 'खटकाळी'],
        ['anand nagar', 'आनंद नगर'],
        ['bangar nagar', 'बंगार नगर'],
        ['bhagya nagar', 'भाग्य नगर'],
    ];

    return $groups;
}

/**
 * Expand a single token (lowercase) into unique bilingual synonym terms (including itself).
 */
function hc_expand_token(string $token, int $maxTerms = 14): array
{
    $tok = trim(mb_strtolower($token, 'UTF-8'));
    if ($tok === '') return [];
    $terms = [$tok => true];

    foreach (hc_synonym_groups() as $group) {
        $matched = false;
        foreach ($group as $word) {
            $w = mb_strtolower($word, 'UTF-8');
            if ($w === $tok || (mb_strlen($tok, 'UTF-8') >= 3 && (str_starts_with($w, $tok) || str_contains($w, $tok)))) {
                $matched = true;
                break;
            }
        }
        if ($matched) {
            foreach ($group as $word) {
                $w = mb_strtolower($word, 'UTF-8');
                $terms[$w] = true;
                if (count($terms) >= $maxTerms) {
                    return array_keys($terms);
                }
            }
        }
    }

    return array_keys($terms);
}

/**
 * Build a parameterized SQL WHERE clause matching a query across multiple columns
 * using English <-> Marathi <-> Hinglish synonyms.
 *
 * Returns [sqlFragment, params] — e.g. ["((c1 LIKE ? OR c2 LIKE ?))", ["%plot%", ...]].
 * Multi-word queries require each word's synonym group to match (AND across tokens, OR inside each group).
 */
function hc_build_bilingual_search_clause(string $rawQuery, array $columns): array
{
    $q = trim(preg_replace('/\s+/u', ' ', mb_strtolower($rawQuery, 'UTF-8')) ?? '');
    if ($q === '' || empty($columns)) {
        return ['1=1', []];
    }

    // First check if the full phrase matches a multi-word synonym group (e.g. "nanded naka", "visiting card")
    $phraseMatches = [];
    foreach (hc_synonym_groups() as $group) {
        foreach ($group as $word) {
            if (mb_strtolower($word, 'UTF-8') === $q) {
                $phraseMatches = array_slice(array_unique(array_map(fn($w) => mb_strtolower($w, 'UTF-8'), $group)), 0, 12);
                break 2;
            }
        }
    }

    $params = [];
    if (!empty($phraseMatches)) {
        $ors = [];
        foreach ($phraseMatches as $term) {
            $like = '%' . $term . '%';
            foreach ($columns as $col) {
                $ors[] = "{$col} LIKE ?";
                $params[] = $like;
            }
        }
        return ['(' . implode(' OR ', $ors) . ')', $params];
    }

    // Otherwise split into tokens (limit max 4 tokens to keep SQL fast)
    $rawTokens = array_values(array_filter(
        preg_split('/[\s,\/&+\-]+/u', $q) ?: [],
        fn($t) => mb_strlen($t, 'UTF-8') >= 2
    ));
    if (empty($rawTokens)) {
        $rawTokens = [$q];
    }
    $rawTokens = array_slice($rawTokens, 0, 4);

    // Also include full-phrase match as an OR alternative so exact substring always works
    $tokenClauses = [];
    foreach ($rawTokens as $tok) {
        $expanded = hc_expand_token($tok, 12);
        $ors = [];
        foreach ($expanded as $term) {
            $like = '%' . $term . '%';
            foreach ($columns as $col) {
                $ors[] = "{$col} LIKE ?";
                $params[] = $like;
            }
        }
        $tokenClauses[] = '(' . implode(' OR ', $ors) . ')';
    }

    $andClause = '(' . implode(' AND ', $tokenClauses) . ')';
    if (count($rawTokens) > 1) {
        $fullOrs = [];
        $fullLike = '%' . $q . '%';
        foreach ($columns as $col) {
            $fullOrs[] = "{$col} LIKE ?";
            $params[] = $fullLike;
        }
        return ['(' . $andClause . ' OR (' . implode(' OR ', $fullOrs) . '))', $params];
    }

    return [$andClause, $params];
}
