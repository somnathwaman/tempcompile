// =====================================================
// Hingoli Connect - Super app - Website Application
// =====================================================

const CONFIG = {
    SUPPORT_PHONE: '9595340263',
    WHATSAPP_MESSAGE: (title) => `Hi, I'm interested in "${title}" on Hingoli Connect - Super app.`,
    LIVE_CHAT_ENABLED: false
};

const R2_CAT_BASE = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/category_images/';
const R2_TRAVEL_BASE = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/';
const R2_TRAVEL_GALLERY = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/';

const MINI_APP_THEMES = {
    home: {
        grad: 'linear-gradient(135deg, #084B8C 0%, #0B63B8 100%)',
        accent: '#0B63B8',
        titleMr: 'Hingoli Connect - Super app',
        titleEn: 'Hingoli Connect - Super app',
        subMr: '📍 हिंगोली, महाराष्ट्र • सुपर अ‍ॅप',
        subEn: '📍 Hingoli, MH • City Super App',
        badgeMr: '📍 हिंगोली शहर व जिल्हा • Hingoli Connect v1.0.8',
        badgeEn: '📍 Hingoli City & District • Hingoli Connect v1.0.8',
        heroTitleMr: 'हिंगोलीचे ऑल-इन-वन सुपर अ‍ॅप',
        heroTitleEn: "Hingoli's All-in-One City Super App",
        heroDescMr: 'घरगुती व प्रोफेशनल सेवा, हिंगोली बाजार ऑनलाइन शॉपिंग, ऑटो-टूर कॅब व शिफ्टिंग टेम्पो, व्यवसाय डिरेक्टरी व नोकऱ्या एकाच ठिकाणी.',
        heroDescEn: 'Home & professional services, Hingoli Bazaar online shopping, Auto, Tour Cab & Shifting Tempo, Directory & Jobs in Hingoli.'
    },
    seva: {
        grad: 'linear-gradient(135deg, #0F766E 0%, #0D9488 100%)',
        accent: '#0D9488',
        titleMr: 'हिंगोली सेवा • Services',
        titleEn: 'Hingoli Services',
        subMr: 'घरगुती सेवा, रूम व हॉटेल, डिजिटल व इव्हेंट्स',
        subEn: 'Home Care, Rooms & Hotels, Digital & Events',
        badgeMr: '🛠️ खात्रीशीर स्थानिक सेवा • Pay After Service',
        badgeEn: '🛠️ Verified Local Pros • Pay After Service',
        heroTitleMr: 'घरपोच दर्जेदार सेवा • थेट बुकिंग',
        heroTitleEn: 'Trusted Home & Local Services in Hingoli',
        heroDescMr: 'इलेक्ट्रिशियन, प्लंबर, AC रिपेअर, रूम व हॉटेल बुकिंग, सलून, इव्हेंट्स आणि ऑटोमोटिव्ह तज्ञ थेट शोधा.',
        heroDescEn: 'Browse Electricians, Plumbers, AC Repair, Rooms & Hotels, Salon, Events, Tutoring and Automotive pros.'
    },
    bazaar: {
        grad: 'linear-gradient(135deg, #C2410C 0%, #EA580C 100%)',
        accent: '#EA580C',
        titleMr: 'हिंगोली बाजार • Shopping',
        titleEn: 'Hingoli Bazaar • Shopping',
        subMr: 'किराणा, मोबाईल, इलेक्ट्रॉनिक्स, फॅशन व घरगुती वस्तू',
        subEn: 'Grocery, Mobiles, Electronics, Fashion & Home',
        badgeMr: '🛍️ New on Hingoli Bazaar • 160+ वस्तू स्टॉकमध्ये',
        badgeEn: '🛍️ New on Hingoli Bazaar • 160+ In Stock',
        heroTitleMr: 'हिंगोली बाजार — ऑनलाइन खरेदी',
        heroTitleEn: 'Hingoli Bazaar — Online Local Shopping',
        heroDescMr: 'किराणा, भाजीपाला, मोबाईल, इलेक्ट्रॉनिक्स, फॅशन, फर्निचर व पुस्तके — सुरक्षित Razorpay ऑनलाइन पेमेंटसह ऑर्डर करा.',
        heroDescEn: 'Shop Grocery, Mobiles, Electronics, Fashion, Furniture, Medicine & Kitchen online with secure Razorpay checkout.'
    },
    auto: {
        grad: 'linear-gradient(135deg, #166534 0%, #16A34A 100%)',
        accent: '#16A34A',
        titleMr: 'हिंगोली ऑटो व टूर कॅब',
        titleEn: 'Hingoli Auto & Tour Cab',
        subMr: 'ऑटो राइड, टूर साठी कॅब & शिफ्टिंग टेम्पो',
        subEn: 'City Auto, Tour Cab & Shifting Tempo',
        badgeMr: '🛺 हिंगोली ऑटो • टूर कॅब • शिफ्टिंग टेम्पो',
        badgeEn: '🛺 City Auto • Tour Cab • Shifting Tempo',
        heroTitleMr: 'झटपट ऑटो, टूर कॅब आणि शिफ्टिंग टेम्पो बुकिंग',
        heroTitleEn: 'Auto Rides, Tour Cabs & Shifting Tempo in Hingoli',
        heroDescMr: 'हिंगोली शहरातील अचूक पिन लोकेशन व 4-चाकी रूटनुसार अंतर, जवळपासचे ऑटो-कॅब आणि Google Verified ट्रॅव्हल एजन्सीज.',
        heroDescEn: 'Live route fares in Hingoli plus verified Tours & Travels cab fleets and shifting tempo providers.'
    },
    account: {
        grad: 'linear-gradient(135deg, #0F172A 0%, #1E293B 100%)',
        accent: '#1E293B',
        titleMr: 'खाते व शहर माहिती',
        titleEn: 'Account & City Hub',
        subMr: 'व्यवसाय डिरेक्टरी, नोकऱ्या, मंडी भाव व कायदेशीर माहिती',
        subEn: 'Directory, Jobs, Mandi Updates & Account',
        badgeMr: '👤 तुमचे खाते, व्यवसाय डिरेक्टरी व नोकरी पोर्टल',
        badgeEn: '👤 Your Account, City Directory & Jobs Portal',
        heroTitleMr: 'खाते, हिंगोली डिरेक्टरी आणि नोकरी संधी',
        heroTitleEn: 'Account, City Directory & Hingoli Jobs',
        heroDescMr: 'तुमच्या ऑर्डर्स, पत्ते, शहर व्यवसाय डिरेक्टरी, स्थानिक नोकऱ्या आणि अ‍ॅप गोपनीयता/अटी एकाच ठिकाणी पहा.',
        heroDescEn: 'Manage orders & addresses, explore Hingoli businesses and jobs, and review Play Store compliance docs.'
    }
};

const SERVICE_GROUPS = [
    {
        key: 'home_services',
        titleMr: 'घरगुती सेवा',
        titleEn: 'Home Services',
        cards: [
            { key: 'electrician', mr: 'इलेक्ट्रिशियन', en: 'Electrician', img: `${R2_CAT_BASE}electrician.jpg`, kw: ['electr', 'wiring', 'inverter', 'fan'] },
            { key: 'plumber', mr: 'प्लंबर', en: 'Plumber', img: `${R2_CAT_BASE}plumber.jpg`, kw: ['plumb', 'pipe', 'tap', 'water'] },
            { key: 'ac', mr: 'AC व फ्रिज', en: 'AC & Fridge', img: `${R2_CAT_BASE}ac-repair.jpg`, kw: ['ac ', 'ac&', 'cool', 'fridge', 'wash', 'appli'] },
            { key: 'carpenter', mr: 'सुतार सेवा', en: 'Carpenter', img: `${R2_CAT_BASE}carpenter.jpg`, kw: ['carpenter', 'wood', 'furniture', 'plywood'] },
            { key: 'painter', mr: 'पेंटर्स', en: 'Painters', img: `${R2_CAT_BASE}painter.jpg`, kw: ['paint', 'whitewash', 'color'] },
            { key: 'cleaning', mr: 'पेस्ट व सफाई', en: 'Pest & Clean', img: `${R2_CAT_BASE}pest-control.jpg`, kw: ['clean', 'safai', 'pest', 'tank'] },
            { key: 'construction', mr: 'बांधकाम', en: 'Construction', img: `${R2_CAT_BASE}contractor.jpg`, kw: ['mason', 'construct', 'weld', 'tile', 'contractor'] },
            { key: 'daily', mr: 'टिफिन व घरकाम', en: 'Tiffin & Care', img: `${R2_CAT_BASE}tiffin-service.jpg`, kw: ['tiffin', 'cook', 'chef', 'milk', 'daily'] }
        ]
    },
    {
        key: 'stay',
        titleMr: 'रूम व हॉटेल बुकिंग',
        titleEn: 'Room & Hotel Booking',
        cards: [
            { key: 'room', mr: 'रूम बुकिंग', en: 'Room Book', img: `${R2_CAT_BASE}room-booking.jpg`, kw: ['room', 'pg', 'hostel', 'rent', '1bhk'] },
            { key: 'hotel', mr: 'हॉटेल बुकिंग', en: 'Hotel Book', img: `${R2_CAT_BASE}hotel-booking.jpg`, kw: ['hotel', 'lodge', 'lodging', 'resort', 'guest'] }
        ]
    },
    {
        key: 'personal',
        titleMr: 'पर्सनल सेवा',
        titleEn: 'Personal Care',
        cards: [
            { key: 'salon', mr: 'सलून व ब्युटी', en: 'Salon', img: `${R2_CAT_BASE}salon.jpg`, kw: ['salon', 'hair', 'parl', 'beauty'] },
            { key: 'bridal', mr: 'ब्रायडल मेकअप', en: 'Bridal Makeup', img: `${R2_CAT_BASE}bridal-makeup.jpg`, kw: ['bridal', 'makeup', 'dulhan'] },
            { key: 'mehendi', mr: 'मेहंदी आर्टिस्ट', en: 'Mehendi', img: `${R2_CAT_BASE}mehendi-artist.jpg`, kw: ['mehendi', 'mehndi', 'henna'] },
            { key: 'spa', mr: 'स्पा व मसाज', en: 'Spa & Massage', img: `${R2_CAT_BASE}spa-massage.jpg`, kw: ['spa', 'massage', 'wellness'] }
        ]
    },
    {
        key: 'digital',
        titleMr: 'डिजिटल सेवा',
        titleEn: 'Digital Services',
        cards: [
            { key: 'computer', mr: 'कॉम्प्युटर रिपेअर', en: 'Computer', img: `${R2_CAT_BASE}computer-repair.jpg`, kw: ['computer', 'laptop', 'printer'] },
            { key: 'mobile_rep', mr: 'मोबाईल रिपेअर', en: 'Mobile Repair', img: `${R2_CAT_BASE}mobile-repair.jpg`, kw: ['mobile', 'phone repair', 'screen'] },
            { key: 'cctv', mr: 'CCTV बसवणे', en: 'CCTV Setup', img: `${R2_CAT_BASE}cctv-installation.jpg`, kw: ['cctv', 'camera', 'dvr'] },
            { key: 'wifi', mr: 'वायफाय व वेब', en: 'WiFi & Web', img: `${R2_CAT_BASE}wifi-internet-setup.jpg`, kw: ['wifi', 'internet', 'website', 'broadband'] }
        ]
    },
    {
        key: 'professional',
        titleMr: 'प्रोफेशनल सेवा',
        titleEn: 'Professional',
        cards: [
            { key: 'lawyer', mr: 'वकील व कायदे', en: 'Advocate', img: `${R2_CAT_BASE}advocate-lawyer.jpg`, kw: ['advocate', 'lawyer', 'legal', 'notary'] },
            { key: 'ca', mr: 'CA व टॅक्स', en: 'CA & Tax', img: `${R2_CAT_BASE}ca-tax-consultant.jpg`, kw: ['ca ', 'tax', 'gst', 'audit', 'account'] },
            { key: 'realestate', mr: 'रिअल इस्टेट', en: 'Real Estate', img: `${R2_CAT_BASE}real-estate-agent.jpg`, kw: ['real estate', 'property', 'plot', 'flat'] },
            { key: 'finance', mr: 'विमा व कर्ज', en: 'Insurance/Loan', img: `${R2_CAT_BASE}insurance-agent.jpg`, kw: ['insurance', 'lic', 'loan', 'finance'] }
        ]
    },
    {
        key: 'tutoring',
        titleMr: 'ट्यूटरिंग व शिक्षण',
        titleEn: 'Tutoring',
        cards: [
            { key: 'tutor', mr: 'होम ट्यूटर', en: 'Home Tutor', img: `${R2_CAT_BASE}home-tutor.jpg`, kw: ['tutor', 'tuition', 'teacher'] },
            { key: 'coaching', mr: 'कोचिंग क्लासेस', en: 'Coaching', img: `${R2_CAT_BASE}coaching-classes.jpg`, kw: ['coaching', 'academy', 'classes', 'mpsc'] },
            { key: 'comp_edu', mr: 'कॉम्प्युटर क्लास', en: 'Computer Edu', img: `${R2_CAT_BASE}computer-training.jpg`, kw: ['computer training', 'mscit', 'tally'] },
            { key: 'english', mr: 'इंग्रजी व कला', en: 'English & Arts', img: `${R2_CAT_BASE}english-speaking.jpg`, kw: ['english', 'spoken', 'music', 'dance'] }
        ]
    },
    {
        key: 'events',
        titleMr: 'इव्हेंट्स व कार्यक्रम',
        titleEn: 'Events',
        cards: [
            { key: 'photo', mr: 'फोटोग्राफी', en: 'Photography', img: `${R2_CAT_BASE}photography.jpg`, kw: ['photo', 'video', 'wedding'] },
            { key: 'catering', mr: 'केटरिंग सेवा', en: 'Catering', img: `${R2_CAT_BASE}catering-service.jpg`, kw: ['catering', 'cater', 'thali', 'bhojan'] },
            { key: 'tent', mr: 'मंडप व सजावट', en: 'Tent & Decor', img: `${R2_CAT_BASE}tent-decoration.jpg`, kw: ['tent', 'mandap', 'decor'] },
            { key: 'dj', mr: 'डीजे व साऊंड', en: 'DJ & Sound', img: `${R2_CAT_BASE}dj-sound-system.jpg`, kw: ['dj', 'sound', 'music', 'band'] }
        ]
    },
    {
        key: 'automotive',
        titleMr: 'ऑटोमोटिव्ह सेवा',
        titleEn: 'Automotive',
        cards: [
            { key: 'bike', mr: 'बाईक गॅरेज', en: 'Bike Garage', img: `${R2_CAT_BASE}bike-repair.jpg`, kw: ['bike', 'scooter', 'garage'] },
            { key: 'car_mech', mr: 'कार मेकॅनिक', en: 'Car Mechanic', img: `${R2_CAT_BASE}car-mechanic.jpg`, kw: ['car mechanic', 'mechan', 'dent'] },
            { key: 'car_wash', mr: 'कार वॉश व पंक्चर', en: 'Wash & Puncture', img: `${R2_CAT_BASE}car-wash.jpg`, kw: ['wash', 'puncture', 'tyre', 'towing'] },
            { key: 'tractor', mr: 'ट्रॅक्टर दुरुस्ती', en: 'Tractor Repair', img: `${R2_CAT_BASE}tractor-repair.jpg`, kw: ['tractor', 'agri', 'farm'] }
        ]
    }
];

const CAB_FLEET = [
    { name: 'SWIFT DZIRE', seats: '5 Seater', rate: '₹11 - ₹12/km', img: `${R2_TRAVEL_BASE}car_dzire.png` },
    { name: 'ERTIGA', seats: '7 Seater', rate: '₹13 - ₹14/km', img: `${R2_TRAVEL_BASE}car_ertiga.png` },
    { name: 'KIA CARENS', seats: '7 Seater', rate: '₹15 - ₹16/km', img: `${R2_TRAVEL_BASE}car_carens.png` },
    { name: 'SCORPIO', seats: '7 Seater', rate: '₹15 - ₹16/km', img: `${R2_TRAVEL_BASE}car_scorpio.png` },
    { name: 'FORCE CRUISER', seats: '12 Seater', rate: '₹17 - ₹18/km', img: `${R2_TRAVEL_BASE}car_cruiser.png` },
    { name: 'TEMPO TRAVELLER', seats: '20 Seater', rate: '₹25 - ₹27/km', img: `${R2_TRAVEL_BASE}car_traveller.png` },
    { name: 'FORCE URBANIA', seats: '17 Seater', rate: '₹37/km AC', img: `${R2_TRAVEL_BASE}car_urbania.png` }
];

const TEMPO_FLEET = [
    { name: 'छोटा हत्ती (Tata Ace)', seats: '750 kg Mini', rate: '₹250+ / ₹18/km', img: `${R2_TRAVEL_BASE}tempo_ace.png` },
    { name: 'बोलेरो पिकअप (Pik-Up)', seats: '1,500 kg', rate: '₹450+ / ₹22/km', img: `${R2_TRAVEL_BASE}tempo_pickup.png` },
    { name: 'आयशर टेम्पो (Eicher)', seats: '3,000 kg', rate: '₹900+ / ₹32/km', img: `${R2_TRAVEL_BASE}tempo_eicher.png` },
    { name: 'लोडिंग ऑटो (Cargo)', seats: '500 kg City', rate: '₹180+ / ₹14/km', img: `${R2_TRAVEL_BASE}tempo_cargo_auto.png` }
];

const TRAVEL_AGENCIES = [
    {
        id: 'tuljai', type: 'cab', nameMr: 'तुळजाई टूर्स अँड ट्रॅव्हल्स', nameEn: 'Tuljai Tours & Travels',
        addressMr: 'श्री नगर, हिंगोली 431513', addressEn: 'Shree Nagar, Hingoli 431513',
        rating: '5.0', reviewsCount: 44,
        banner: `${R2_TRAVEL_GALLERY}gb_tuljai_0_e79b4ba7af.jpg`,
        gallery: ['gb_tuljai_0_e79b4ba7af.jpg', 'gb_tuljai_1_cc5a1c0bc7.jpg', 'gb_tuljai_2_3a1181d821.jpg', 'gb_tuljai_3_e997935f5a.jpg'],
        routes: ['हिंगोली ↔ पुणे / मुंबई', 'औंढा नागनाथ व परळी वैजनाथ दर्शन', 'नांदेड विमानतळ पिकअप व ड्रॉप'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'KIA CARENS (₹15-16/km)', 'SCORPIO (₹15-16/km)', 'FORCE CRUISER (₹17-18/km)', 'TEMPO TRAVELLER (₹25-27/km)', 'FORCE URBANIA (₹37/km)'],
        reviews: [{ author: 'Sarang Sethiya', text: 'Clean car, polite & punctual service for Aundha Nagnath and Parli Vaijnath darshan.' }, { author: 'Pammu Kumar', text: 'Pickup on time and polite driver.' }]
    },
    {
        id: 'akshad', type: 'cab', nameMr: 'अक्षद टूर्स अँड ट्रॅव्हल्स', nameEn: 'Akshad Tours and Travells',
        addressMr: 'तपडिया नगर, हिंगोली 431513', addressEn: 'Tapdiya Nagar, Hingoli 431513',
        rating: '5.0', reviewsCount: 2,
        banner: `${R2_TRAVEL_GALLERY}gb_akshad_0_d888df5126.jpg`,
        gallery: ['gb_akshad_0_d888df5126.jpg', 'gb_akshad_1_459dc9a425.jpg', 'gb_akshad_2_c0906f6f66.jpg', 'gb_akshad_3_b9eb76199d.jpg'],
        routes: ['हिंगोली ↔ पुणे / छत्रपती संभाजीनगर', 'फॅमिली व बिझनेस कॅब बुकिंग'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'SCORPIO (₹15-16/km)', 'CRETA (₹14-15/km)'],
        reviews: [{ author: 'Gajanan Jadhav', text: 'New car, clean interior, experienced driver.' }]
    },
    {
        id: 'amol', type: 'cab', nameMr: 'अमोल टूर्स अँड ट्रॅव्हल्स', nameEn: 'Amol Tours And Travels',
        addressMr: 'बांगर नगर बस स्टॉपजवळ, हिंगोली', addressEn: 'Near Bus Stop, Bangar Nagar, Hingoli',
        rating: '5.0', reviewsCount: 103,
        banner: `${R2_TRAVEL_BASE}travel_agency_banner.png`,
        gallery: [],
        routes: ['हिंगोली ↔ पुणे / मुंबई / नागपूर', 'ग्रुप ट्रिप व लग्न कार्य ट्रॅव्हलर'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'KIA CARENS (₹15-16/km)', 'FORCE CRUISER (₹17-18/km)', 'TEMPO TRAVELLER (₹25-27/km)'],
        reviews: [{ author: 'Sagar Wankhede', text: 'Great pleasure traveling with Amol Tours and Travels, highly recommended!' }, { author: 'Rohidas Khandare', text: 'Comfortable and clean traveller, skillful driver.' }]
    },
    {
        id: 'nikesh', type: 'cab', nameMr: 'निकेश टूर्स अँड ट्रॅव्हल्स', nameEn: 'Nikesh tours and travels',
        addressMr: 'आनंद नगर, वाशिम-अकोला रोड, हिंगोली', addressEn: 'Anand Nagar, Washim-Akola Rd, Hingoli',
        rating: '5.0', reviewsCount: 56,
        banner: `${R2_TRAVEL_GALLERY}gb_nikesh_0_cfe75c70b0.jpg`,
        gallery: ['gb_nikesh_0_cfe75c70b0.jpg'],
        routes: ['हिंगोली ↔ अकोला / वाशिम / नागपूर', 'सर्व प्रकारच्या गाड्या उपलब्ध'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'SCORPIO (₹15-16/km)', 'FORCE CRUISER (₹17-18/km)'],
        reviews: [{ author: 'Nitin Pawar', text: 'Very reliable agency for travel bookings in Hingoli.' }]
    },
    {
        id: 'omsai', type: 'cab', nameMr: 'ओम साई टूर अँड ट्रॅव्हल हिंगोली', nameEn: 'Om Sai Tour & Travel Hingoli',
        addressMr: 'खटकाळी बायपास, रघुनंदन कॉलनी, हिंगोली', addressEn: 'Khatkali Bypass, Raghunandan Colony, Hingoli',
        rating: '4.9', reviewsCount: 24,
        banner: `${R2_TRAVEL_GALLERY}gb_omsai_0_af9844271d.jpg`,
        gallery: ['gb_omsai_0_af9844271d.jpg', 'gb_omsai_1_9dd25b99d2.jpg', 'gb_omsai_2_10551780d4.jpg', 'gb_omsai_3_01414e64ff.jpg'],
        routes: ['२४ तास आउटस्टेशन कॅब सेवा', 'ज्योतिर्लिंग दर्शन व एअरपोर्ट ड्रॉप'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'KIA CARENS (₹15-16/km)', 'CRETA (₹14-15/km)', 'TEMPO TRAVELLER (₹25-27/km)'],
        reviews: [{ author: 'Ankush Jadhav', text: 'Very good condition vehicle and experienced driver.' }]
    },
    {
        id: 'sstours', type: 'cab', nameMr: 'एस.एस. टूर्स हिंगोली', nameEn: "SS Tour's Hingoli",
        addressMr: 'खटकाळी बायपास, एसआरपी कॅम्प, हिंगोली', addressEn: 'Khatkali Bypass, SRP Camp, Hingoli',
        rating: '4.8', reviewsCount: 13,
        banner: `${R2_TRAVEL_GALLERY}gb_sstours_0_3ceec78b6f.jpg`,
        gallery: ['gb_sstours_0_3ceec78b6f.jpg', 'gb_sstours_1_02b3b9c260.jpg', 'gb_sstours_2_6ee0627ca3.jpg', 'gb_sstours_3_e6ab9eeeae.jpg'],
        routes: ['हिंगोली ↔ नांदेड / हैदराबाद / मुंबई', 'वेळेवर पिकअप व आरामदायी प्रवास'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'SCORPIO (₹15-16/km)', 'FORCE URBANIA (₹37/km AC)'],
        reviews: [{ author: 'Pitar Swami', text: 'Reliable agency in Hingoli, punctual schedule.' }]
    },
    {
        id: 'vinod', type: 'cab', nameMr: 'विनोद टूर्स अँड ट्रॅव्हल्स हिंगोली', nameEn: 'Vinod tours and travels Hingoli',
        addressMr: 'नाईक नगर, तपडिया नगर, हिंगोली', addressEn: 'Naik Nagar, Tapdiya Nagar, Hingoli',
        rating: '5.0', reviewsCount: 11,
        banner: `${R2_TRAVEL_GALLERY}gb_vinod_0_f422e25c99.jpg`,
        gallery: ['gb_vinod_0_f422e25c99.jpg', 'gb_vinod_1_3cc5238a34.jpg', 'gb_vinod_2_00763262f1.jpg', 'gb_vinod_3_643dd77a46.jpg'],
        routes: ['हिंगोली शहर व महाराष्ट्रात सर्वत्र प्रवास', 'स्वच्छ गाड्या व अनुभवी ड्रायव्हर'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'FORCE CRUISER (₹17-18/km)', 'CRETA (₹14-15/km)'],
        reviews: [{ author: 'Vinod Bhagat', text: 'Nice ride and amazing journey!' }]
    },
    {
        id: 'balaji_tempo', type: 'tempo', nameMr: 'बालाजी ट्रान्सपोर्ट व टेम्पो सर्व्हिस', nameEn: 'Balaji Goods & Tempo Transport',
        addressMr: 'मार्केट यार्ड रोड, हिंगोली', addressEn: 'Market Yard Road, Hingoli',
        rating: '4.8', reviewsCount: 142,
        banner: `${R2_TRAVEL_BASE}tempo_pickup.png`,
        gallery: [],
        routes: ['शहर घर शिफ्टिंग व सामान वाहतूक', 'हिंगोली ↔ नांदेड / परभणी / अकोला मालवाहतूक'],
        vehicles: ['छोटा हत्ती Tata Ace (₹250+ / ₹18/km)', 'बोलेरो पिकअप (₹450+ / ₹22/km)', 'आयशर टेम्पो (₹900+ / ₹32/km)', 'लोडिंग ऑटो Cargo (₹180+ / ₹14/km)'],
        reviews: [{ author: 'गणेश शिंदे', text: 'घर शिफ्टिंगसाठी बोलेरो पिकअप वेळेवर मिळाला आणि सुरक्षित पोहोचवले.' }]
    }
];

const app = {
    lang: 'mr',
    activeTab: 'home',
    allServicesCache: [],
    selectedServiceKey: '',
    currentSlide: 0,
    bannerInterval: null,

    async init() {
        this.initAuth();
        this.updateTopCartBadge();

        const page = this.getCurrentPage();
        switch (page) {
            case 'index':
            case '':
                await this.loadHomePage();
                break;
            case 'listings':
                await this.loadListingsPage();
                break;
            case 'listing-detail':
                await this.loadListingDetail();
                break;
        }

        this.initSearch();
        this.initLiveChat();
    },

    getCurrentPage() {
        const path = window.location.pathname;
        const page = path.split('/').pop().replace('.html', '');
        return page || 'index';
    },

    initSearch() {
        const searchForm = document.getElementById('searchForm');
        if (searchForm) {
            searchForm.addEventListener('submit', (e) => {
                e.preventDefault();
                const query = document.getElementById('searchInput')?.value?.trim() || '';
                const category = document.getElementById('categorySelect')?.value || '';
                this.performSearch(query, category);
            });
        }
    },

    initLiveChat() {
        if (!CONFIG.LIVE_CHAT_ENABLED) return;
    },

    openLiveChat() {
        this.openWhatsApp('General Support Inquiry');
    },

    callSupport() {
        window.location.href = `tel:+91${CONFIG.SUPPORT_PHONE}`;
    },

    openWhatsApp(listingTitle = '') {
        const message = CONFIG.WHATSAPP_MESSAGE(listingTitle || 'Hingoli Connect - Super app');
        window.open(`https://wa.me/91${CONFIG.SUPPORT_PHONE}?text=${encodeURIComponent(message)}`, '_blank');
    },

    performSearch(query, category = '') {
        const params = new URLSearchParams();
        if (query) params.set('search', query);
        if (category) params.set('type', category);
        window.location.href = `listings.html?${params.toString()}`;
    },

    goToListings(type = '') {
        window.location.href = type ? `listings.html?type=${type}` : 'listings.html';
    },

    viewListing(id) {
        window.location.href = `listing-detail.html?id=${id}`;
    },

    viewProduct(id) {
        window.location.href = `product-detail.html?id=${id}`;
    },

    toggleWebsiteLanguage() {
        this.lang = this.lang === 'mr' ? 'en' : 'mr';
        document.querySelectorAll('[data-mr][data-en]').forEach(el => {
            el.textContent = el.getAttribute(`data-${this.lang}`);
        });
        this.switchMiniApp(this.activeTab);
        this.renderServiceGroups();
        this.renderTravelShowcase(this.activeTravelMode || 'cab');
        this.loadShoppingCategories();
        this.loadCityBulletin();
    },

    async updateTopCartBadge() {
        const badge = document.getElementById('topCartCount');
        if (!badge || !this.isLoggedIn()) return;
        try {
            const res = await api.getCart();
            const cnt = res.data?.item_count || res.data?.items?.length || 0;
            if (res.success && cnt > 0) {
                badge.textContent = cnt;
                badge.style.display = 'inline-block';
            }
        } catch (_) {}
    },

    async loadHomePage() {
        await Promise.all([
            this.loadBanners(),
            this.switchMiniApp('home'),
            this.loadShoppingCategories(),
            this.loadBazaarProducts(),
            this.renderServiceGroups(),
            this.renderTravelShowcase('cab'),
            this.loadCityBulletin()
        ]);
    },

    async loadBanners() {
        const container = document.getElementById('bannerCarousel');
        if (!container) return;

        try {
            const response = await api.getBanners('home_top');
            const banners = Array.isArray(response.data) ? response.data : [];
            if (response.success && banners.length > 0) {
                container.innerHTML = `
                    <div class="hc-banner-slides">
                        ${banners.map((b, i) => `
                            <a href="javascript:void(0)" onclick="app.handleBannerClick('${components.esc(b.link_url || '')}')" class="hc-banner-slide ${i === 0 ? 'active' : ''}">
                                <img src="${components.esc(b.image_url)}" alt="${components.esc(b.title || 'Hingoli Connect')}" loading="eager">
                            </a>
                        `).join('')}
                    </div>
                    ${banners.length > 1 ? `
                        <button type="button" class="hc-banner-nav prev" onclick="app.stepSlide(-1)" aria-label="Previous banner">‹</button>
                        <button type="button" class="hc-banner-nav next" onclick="app.stepSlide(1)" aria-label="Next banner">›</button>
                        <div class="hc-banner-dots">
                            ${banners.map((_, i) => `<button type="button" class="dot ${i === 0 ? 'active' : ''}" onclick="app.goToSlide(${i})"></button>`).join('')}
                        </div>
                    ` : ''}
                `;
                if (banners.length > 1) this.startBannerRotation(banners.length);
                return;
            }
        } catch (err) {
            console.log('Banner fallback active');
        }
        container.parentElement?.classList.add('hidden');
    },

    handleBannerClick(linkUrl) {
        if (linkUrl === 'services') return this.switchMiniApp('seva');
        if (linkUrl === 'market' || linkUrl === 'bazaar') return this.switchMiniApp('bazaar');
        if (linkUrl === 'transport' || linkUrl === 'auto') return this.switchMiniApp('auto');
        this.goToListings('');
    },

    startBannerRotation(totalSlides) {
        if (this.bannerInterval) clearInterval(this.bannerInterval);
        this.totalSlides = totalSlides;
        this.bannerInterval = setInterval(() => {
            this.currentSlide = (this.currentSlide + 1) % totalSlides;
            this.goToSlide(this.currentSlide);
        }, 4200);
    },

    stepSlide(delta) {
        const total = this.totalSlides || document.querySelectorAll('.hc-banner-slide').length || 1;
        this.goToSlide((this.currentSlide + delta + total) % total);
    },

    goToSlide(index) {
        this.currentSlide = index;
        document.querySelectorAll('.hc-banner-slide').forEach((s, i) => s.classList.toggle('active', i === index));
        document.querySelectorAll('.hc-banner-dots .dot').forEach((d, i) => d.classList.toggle('active', i === index));
    },

    async switchMiniApp(tabKey) {
        this.activeTab = tabKey;
        const theme = MINI_APP_THEMES[tabKey] || MINI_APP_THEMES.home;
        const topbar = document.getElementById('hcTopbar');
        const hero = document.getElementById('hcHero');
        if (topbar) topbar.style.background = theme.grad;
        if (hero) hero.style.background = theme.grad;

        document.querySelectorAll('.hc-tab-btn').forEach(btn => {
            btn.classList.toggle('active', btn.dataset.tab === tabKey);
        });

        const isMr = this.lang === 'mr';
        const setTxt = (id, val) => { const el = document.getElementById(id); if (el) el.textContent = val; };
        setTxt('hcHeaderTitle', isMr ? theme.titleMr : theme.titleEn);
        setTxt('hcHeaderSub', isMr ? theme.subMr : theme.subEn);
        setTxt('hcHeroBadge', isMr ? theme.badgeMr : theme.badgeEn);
        setTxt('hcHeroTitle', isMr ? theme.heroTitleMr : theme.heroTitleEn);
        setTxt('hcHeroDesc', isMr ? theme.heroDescMr : theme.heroDescEn);
        const searchBtn = document.getElementById('hcSearchBtn');
        if (searchBtn) searchBtn.style.background = theme.accent;

        const panel = document.getElementById('miniAppCards');
        const ctxBox = document.getElementById('miniAppContextBox');
        const panelTitle = document.getElementById('panelTitle');
        const viewAll = document.getElementById('panelViewAll');
        if (!panel) return;

        // Toggle visibility of home subsections or highlight relevant section cleanly
        if (tabKey === 'auto') {
            if (panelTitle) panelTitle.textContent = isMr ? 'हिंगोली ऑटो, टूर कॅब व शिफ्टिंग टेम्पो' : 'Hingoli Auto, Tour Cab & Shifting Tempo';
            if (viewAll) { viewAll.href = 'https://play.google.com/store/apps/details?id=com.hingoli.hub'; viewAll.textContent = isMr ? 'अ‍ॅपमध्ये बुक करा →' : 'Book in App →'; viewAll.style.color = theme.accent; }
            if (ctxBox) ctxBox.innerHTML = `<div class="hc-notice-card" style="margin-bottom:14px;"><strong>📍 Pickup:</strong> Gandhi Chowk / Bus Stand / Railway Station, Hingoli &nbsp;•&nbsp; <strong>Route:</strong> 4-Wheeler Map Distance + Exact Pin Picker</div>`;
            panel.innerHTML = [
                { img: `${R2_TRAVEL_BASE}car_dzire.png`, title: isMr ? 'ऑटो रिक्षा (3 प्रवासी • शहर राइड)' : 'Auto Rickshaw (3 Passengers • City)', sub: isMr ? 'हिंगोलीत तात्काळ पिकअप • अ‍ॅपद्वारे थेट बुकिंग' : 'Instant Hingoli city pickup via Android app', price: '₹30+' },
                { img: `${R2_TRAVEL_BASE}car_ertiga.png`, title: isMr ? 'टूर साठी कॅब (7 Verified ट्रॅव्हल एजन्सीज)' : 'Tour Cab (7 Verified Hingoli Agencies)', sub: isMr ? 'Dzire, Ertiga, Carens, Scorpio, Urbania उपलब्ध' : 'Dzire, Ertiga, Carens, Scorpio, Urbania', price: '₹11/km+' },
                { img: `${R2_TRAVEL_BASE}tempo_ace.png`, title: isMr ? 'शिफ्टिंग साठी टेम्पो (घर/माल वाहतूक)' : 'Shifting Tempo & Goods Carrier', sub: isMr ? 'छोटा हत्ती, बोलेरो पिकअप, आयशर टेम्पो' : 'Tata Ace, Bolero Pik-Up, Eicher Container', price: '₹180+' }
            ].map(item => `
                <article class="listing-card" style="padding:14px;text-align:center;" onclick="document.getElementById('homeTravelSection')?.scrollIntoView({behavior:'smooth'})">
                    <img src="${item.img}" alt="${components.esc(item.title)}" style="width:100%;height:120px;object-fit:contain;margin-bottom:8px;">
                    <h3 class="listing-title">${item.title}</h3>
                    <p style="font-size:0.78rem;color:#64748B;margin:4px 0 8px;">${item.sub}</p>
                    <div class="listing-price" style="color:#16A34A;font-weight:800;">${item.price}</div>
                </article>
            `).join('');
            return;
        }

        if (tabKey === 'account') {
            const loggedIn = this.isLoggedIn();
            const user = this.getUser();
            if (panelTitle) panelTitle.textContent = isMr ? 'खाते, शहर डिरेक्टरी व नोकऱ्या' : 'Account, City Directory & Jobs';
            if (viewAll) { viewAll.href = loggedIn ? 'dashboard.html' : 'login.html'; viewAll.textContent = loggedIn ? 'Dashboard →' : 'Login →'; viewAll.style.color = theme.accent; }
            if (ctxBox) {
                ctxBox.innerHTML = `
                    <div class="hc-account-quick">
                        <a href="${loggedIn ? 'dashboard.html' : 'login.html'}" class="hc-acc-tile"><span>👤</span><strong>${loggedIn ? (user?.username || 'My Dashboard') : (isMr ? 'लॉगिन / नोंदणी' : 'Login / Register')}</strong></a>
                        <a href="orders.html" class="hc-acc-tile"><span>📦</span><strong>${isMr ? 'माझ्या ऑर्डर्स' : 'My Orders'}</strong></a>
                        <a href="cart.html" class="hc-acc-tile"><span>🛒</span><strong>${isMr ? 'बाजार कार्ट' : 'Bazaar Cart'}</strong></a>
                        <a href="listings.html?type=business" class="hc-acc-tile"><span>📖</span><strong>${isMr ? 'व्यवसाय डिरेक्टरी' : 'Directory'}</strong></a>
                        <a href="listings.html?type=jobs" class="hc-acc-tile"><span>💼</span><strong>${isMr ? 'नोकरी पोर्टल' : 'Hingoli Jobs'}</strong></a>
                        <a href="/privacy-policy.html" class="hc-acc-tile"><span>🔒</span><strong>${isMr ? 'गोपनीयता व अटी' : 'Privacy & Terms'}</strong></a>
                    </div>
                `;
            }
            panel.innerHTML = Array(4).fill(components.listingCardSkeleton()).join('');
            try {
                const res = await api.getListings({ type: 'business', per_page: 8, status: 'active' });
                const list = Array.isArray(res.data) ? res.data : res.data?.listings || [];
                panel.innerHTML = list.length ? list.map(l => components.listingCard(l)).join('') : components.emptyState('No directory listings');
            } catch (_) {
                panel.innerHTML = components.emptyState('Explore Directory & Jobs via links above');
            }
            return;
        }

        if (ctxBox) ctxBox.innerHTML = '';
        panel.innerHTML = Array(4).fill(components.listingCardSkeleton()).join('');

        try {
            if (tabKey === 'bazaar') {
                if (panelTitle) panelTitle.textContent = isMr ? 'हिंगोली बाजार • ऑनलाइन वस्तू' : 'Hingoli Bazaar • Shop Products';
                if (viewAll) { viewAll.href = 'listings.html?type=selling'; viewAll.textContent = isMr ? 'सर्व 160+ वस्तू →' : 'View All 160+ →'; viewAll.style.color = theme.accent; }
                const res = await api.getProducts({ per_page: 8, page: 1 });
                const prods = res.data?.products || [];
                panel.innerHTML = prods.length ? prods.map(p => components.productCard(p)).join('') : components.emptyState('No Bazaar products found');
                return;
            }

            if (tabKey === 'seva') {
                if (panelTitle) panelTitle.textContent = isMr ? 'हिंगोलीतील खात्रीशीर सेवा प्रदाते' : 'Verified Hingoli Service Providers';
                if (viewAll) { viewAll.href = 'listings.html?type=services'; viewAll.textContent = isMr ? 'सर्व सेवा →' : 'View All Services →'; viewAll.style.color = theme.accent; }
                const res = await api.getListings({ type: 'services', per_page: 8, status: 'active' });
                const list = Array.isArray(res.data) ? res.data : res.data?.listings || [];
                this.allServicesCache = list;
                panel.innerHTML = list.length ? list.map(l => components.listingCard(l)).join('') : components.emptyState('No service listings found');
                return;
            }

            // Default Home Tab: Top featured listings across Hingoli
            if (panelTitle) panelTitle.textContent = isMr ? 'हिंगोलीतील प्रमुख सेवा व व्यवसाय' : 'Featured Services & Businesses in Hingoli';
            if (viewAll) { viewAll.href = 'listings.html'; viewAll.textContent = isMr ? 'सर्व पहा →' : 'Explore All →'; viewAll.style.color = theme.accent; }
            const res = await api.getListings({ is_featured: 1, per_page: 8, status: 'active' });
            const list = Array.isArray(res.data) ? res.data : res.data?.listings || [];
            panel.innerHTML = list.length ? list.map(l => components.listingCard(l)).join('') : components.emptyState('Explore Services & Bazaar below');
        } catch (err) {
            panel.innerHTML = components.errorState('Could not load Hingoli listings');
        }
    },

    async loadShoppingCategories() {
        const grid = document.getElementById('shopCategoriesGrid');
        if (!grid) return;
        try {
            const res = await api.getShopCategories();
            const cats = Array.isArray(res.data) ? res.data : [];
            const isMr = this.lang === 'mr';
            // Show top 10 main Bazaar shopping categories cleanly (2 rows x 5 on desktop)
            const picked = cats.filter(c => [1, 7, 8, 10, 9, 12, 11, 2, 13, 16].includes(Number(c.id))).slice(0, 10);
            const list = picked.length ? picked : cats.slice(0, 10);
            grid.innerHTML = list.map(c => `
                <a href="listings.html?type=selling&shop_category_id=${c.id}" class="hc-shop-cat-card">
                    <div class="hc-shop-cat-thumb">
                        <img src="${components.esc(c.image_url)}" alt="${components.esc(c.name)}" loading="lazy">
                    </div>
                    <span class="hc-shop-cat-label">${components.esc(isMr && c.name_mr ? c.name_mr : c.name)}</span>
                </a>
            `).join('');
        } catch (_) {}
    },

    async loadBazaarProducts() {
        const grid = document.getElementById('bazaarProductsGrid');
        if (!grid) return;
        try {
            const res = await api.getProducts({ per_page: 12, page: 1 });
            const products = res.data?.products || [];
            grid.innerHTML = products.length ? products.map(p => components.productCard(p)).join('') : components.emptyState('No products yet');
        } catch (_) {
            grid.innerHTML = components.emptyState('Could not load Hingoli Bazaar products');
        }
    },

    renderServiceGroups() {
        const grid = document.getElementById('serviceGroupsGrid');
        if (!grid) return;
        const isMr = this.lang === 'mr';
        grid.innerHTML = SERVICE_GROUPS.map(grp => `
            <div class="hc-svc-group">
                <h3 class="hc-svc-group-title">${isMr ? grp.titleMr : grp.titleEn}</h3>
                <div class="hc-svc-tiles">
                    ${grp.cards.map(card => `
                        <button type="button" class="hc-svc-tile ${this.selectedServiceKey === card.key ? 'active' : ''}" onclick="app.expandServiceCategory('${card.key}')">
                            <img src="${card.img}" alt="${components.esc(card.en)}" loading="lazy" onerror="this.style.display='none'">
                            <span>${isMr ? card.mr : card.en}</span>
                        </button>
                    `).join('')}
                </div>
            </div>
        `).join('');
    },

    async expandServiceCategory(key) {
        const box = document.getElementById('serviceExpandResults');
        if (!box) return;
        if (this.selectedServiceKey === key && !box.classList.contains('hidden')) {
            this.selectedServiceKey = '';
            box.classList.add('hidden');
            this.renderServiceGroups();
            return;
        }
        this.selectedServiceKey = key;
        this.renderServiceGroups();

        const tile = SERVICE_GROUPS.flatMap(g => g.cards).find(c => c.key === key);
        const isMr = this.lang === 'mr';
        box.classList.remove('hidden');
        box.innerHTML = `<div class="hc-expand-hdr"><strong>${isMr ? tile.mr : tile.en}</strong><button type="button" class="hc-close-btn" onclick="app.expandServiceCategory('${key}')">✕</button></div><div class="hc-cards-grid">${Array(4).fill(components.listingCardSkeleton()).join('')}</div>`;
        box.scrollIntoView({ behavior: 'smooth', block: 'nearest' });

        try {
            const res = await api.getListings({ type: 'services', per_page: 50, status: 'active' });
            const all = Array.isArray(res.data) ? res.data : res.data?.listings || [];
            const matched = all.filter(item => {
                const hay = `${item.title || ''} ${item.category_name || ''} ${item.subcategory_name || ''} ${item.description || ''}`.toLowerCase();
                return tile.kw.some(k => hay.includes(k.toLowerCase()));
            });
            const finalRows = (matched.length ? matched : all).slice(0, 8);
            box.innerHTML = `
                <div class="hc-expand-hdr">
                    <strong>${isMr ? tile.mr : tile.en} (${matched.length || finalRows.length})</strong>
                    <div style="display:flex;gap:8px;align-items:center;">
                        <a href="listings.html?type=services&search=${encodeURIComponent(tile.en)}" style="font-size:0.8rem;font-weight:700;color:#0D9488;text-decoration:none;">${isMr ? 'सर्व पहा →' : 'See All →'}</a>
                        <button type="button" class="hc-close-btn" onclick="app.expandServiceCategory('${key}')">✕</button>
                    </div>
                </div>
                <div class="hc-cards-grid">
                    ${finalRows.map(l => components.listingCard(l)).join('')}
                </div>
            `;
        } catch (_) {
            box.innerHTML = `<div class="hc-expand-hdr"><strong>${isMr ? tile.mr : tile.en}</strong><button type="button" class="hc-close-btn" onclick="app.expandServiceCategory('${key}')">✕</button></div><p style="color:#64748B;font-size:0.85rem;">Unable to load providers right now.</p>`;
        }
    },

    activeTravelMode: 'cab',

    renderTravelShowcase(mode = 'cab') {
        this.activeTravelMode = mode;
        document.getElementById('travelTabCab')?.classList.toggle('active', mode === 'cab');
        document.getElementById('travelTabTempo')?.classList.toggle('active', mode === 'tempo');

        const fleetEl = document.getElementById('travelFleetStrip');
        const agenciesEl = document.getElementById('travelAgenciesGrid');
        const isMr = this.lang === 'mr';

        if (fleetEl) {
            const fleet = mode === 'tempo' ? TEMPO_FLEET : CAB_FLEET;
            fleetEl.innerHTML = fleet.map(v => `
                <div class="hc-fleet-card">
                    <img src="${v.img}" alt="${components.esc(v.name)}" loading="lazy">
                    <div class="hc-fleet-name">${components.esc(v.name)}</div>
                    <div class="hc-fleet-seats">${components.esc(v.seats)}</div>
                    <div class="hc-fleet-rate">${components.esc(v.rate)}</div>
                </div>
            `).join('');
        }

        if (agenciesEl) {
            const list = TRAVEL_AGENCIES.filter(a => a.type === mode);
            agenciesEl.innerHTML = list.map(a => `
                <article class="hc-agency-card" onclick="app.openAgencyModal('${a.id}')">
                    <img src="${a.banner}" alt="${components.esc(a.nameEn)}" class="hc-agency-banner" loading="lazy">
                    <div class="hc-agency-body">
                        <div class="hc-agency-top">
                            <h4>${components.esc(isMr ? a.nameMr : a.nameEn)}</h4>
                            <span class="hc-rating-pill">★ ${a.rating} (${a.reviewsCount})</span>
                        </div>
                        <p class="hc-agency-addr">📍 ${components.esc(isMr ? a.addressMr : a.addressEn)}</p>
                        <div class="hc-agency-foot">
                            <span>${a.vehicles.length} Vehicles</span>
                            <span class="hc-link-cta">${isMr ? 'सर्व गाड्या व दर पहा →' : 'View Fleet & Book →'}</span>
                        </div>
                    </div>
                </article>
            `).join('');
        }
    },

    openAgencyModal(id) {
        const agency = TRAVEL_AGENCIES.find(a => a.id === id);
        const modal = document.getElementById('agencyModal');
        const body = document.getElementById('agencyModalBody');
        if (!agency || !modal || !body) return;
        const isMr = this.lang === 'mr';

        body.innerHTML = `
            <div class="hc-modal-banner" style="background-image:url('${agency.banner}')">
                <button type="button" class="hc-modal-close" onclick="app.closeAgencyModal()">✕</button>
                <div class="hc-modal-banner-overlay">
                    <span class="hc-rating-pill">★ ${agency.rating} (${agency.reviewsCount} Google Reviews)</span>
                    <h3>${components.esc(isMr ? agency.nameMr : agency.nameEn)}</h3>
                    <p>📍 ${components.esc(isMr ? agency.addressMr : agency.addressEn)}</p>
                </div>
            </div>
            <div class="hc-modal-content">
                <h4>${isMr ? 'उपलब्ध गाड्या व दर (प्रति किमी)' : 'Available Fleet & Per-KM Rates'}</h4>
                <ul class="hc-modal-list">${agency.vehicles.map(v => `<li>${components.esc(v)}</li>`).join('')}</ul>

                <h4>${isMr ? 'लोकप्रिय मार्ग' : 'Popular Routes'}</h4>
                <ul class="hc-modal-list">${agency.routes.map(r => `<li>• ${components.esc(r)}</li>`).join('')}</ul>

                ${agency.gallery.length ? `
                    <h4>${isMr ? 'गॅलरी फोटो' : 'Photos'}</h4>
                    <div class="hc-modal-gallery">${agency.gallery.map(g => `<img src="${R2_TRAVEL_GALLERY}${g}" alt="Vehicle">`).join('')}</div>
                ` : ''}

                <h4>${isMr ? 'ग्राहकांचे अभिप्राय' : 'Customer Reviews'}</h4>
                <div class="hc-modal-reviews">
                    ${agency.reviews.map(r => `<div class="hc-notice-card"><strong>★ ${components.esc(r.author)}</strong><p style="font-size:0.8rem;color:#475569;margin-top:3px;">${components.esc(r.text)}</p></div>`).join('')}
                </div>

                <div class="hc-modal-actions">
                    <a href="https://play.google.com/store/apps/details?id=com.hingoli.hub" target="_blank" rel="noopener" class="btn btn-primary" style="flex:1;text-align:center;">📱 ${isMr ? 'अ‍ॅपमध्ये कॉल व चॅट बुक करा' : 'Book & Chat in App'}</a>
                    <button type="button" class="btn btn-outline" onclick="app.openWhatsApp('${components.esc(agency.nameEn)} Booking Inquiry')">💬 WhatsApp</button>
                </div>
            </div>
        `;
        modal.classList.remove('hidden');
    },

    closeAgencyModal() {
        document.getElementById('agencyModal')?.classList.add('hidden');
    },

    async loadCityBulletin() {
        const grid = document.getElementById('cityBulletinGrid');
        if (!grid) return;
        try {
            const res = await api.getSuperAppHub();
            const notices = res.data?.notices || [];
            if (notices.length > 0) {
                const isMr = this.lang === 'mr';
                grid.innerHTML = notices.slice(0, 6).map(n => `
                    <article class="hc-notice-card">
                        <span class="hc-notice-badge">${components.esc((n.category || n.notice_type || 'CITY').toUpperCase())}</span>
                        <h3 style="font-size:0.9rem;font-weight:700;margin-bottom:4px;">${components.esc((isMr && n.title_mr) ? n.title_mr : (n.title || ''))}</h3>
                        <p style="font-size:0.78rem;color:#475569;line-height:1.45;">${components.esc(n.body || n.subtitle || '')}</p>
                    </article>
                `).join('');
            }
        } catch (_) {}
    },

    // =====================================================
    // Listings & Detail Helpers (Shared Across Sub-Pages)
    // =====================================================
    filterByCategory(categoryId) {
        const params = new URLSearchParams(window.location.search);
        params.set('category', categoryId);
        params.delete('page');
        window.location.search = params.toString();
    },

    filterByType(type) {
        const params = new URLSearchParams(window.location.search);
        if (type) params.set('type', type);
        else params.delete('type');
        params.delete('category');
        params.delete('shop_category_id');
        params.delete('page');
        window.location.search = params.toString();
    },

    currentListing: null,

    async loadListingDetail() {
        const params = new URLSearchParams(window.location.search);
        const id = params.get('id');
        if (!id) {
            document.getElementById('listingDetail').innerHTML = components.errorState('Listing not found');
            return;
        }
        try {
            const response = await api.getListingById(id);
            if (response.success && response.data) {
                this.currentListing = response.data;
                this.renderListingDetail(response.data);
                await this.loadReviews(id);
                if (response.data.listing_type === 'services') await this.loadPriceList(id);
            } else {
                document.getElementById('listingDetail').innerHTML = components.errorState('Listing not found');
            }
        } catch (_) {
            document.getElementById('listingDetail').innerHTML = components.errorState('Failed to load listing details');
        }
    },

    renderListingDetail(listing) {
        document.title = `${listing.title} - Hingoli Connect - Super app`;
        const heroImage = document.getElementById('heroImage');
        const fallback = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/home/hero_bazaar.png';
        if (heroImage) {
            heroImage.src = listing.main_image_url || fallback;
            heroImage.onerror = () => heroImage.src = fallback;
        }
        const setTxt = (id, val) => { const el = document.getElementById(id); if (el) el.textContent = val; };
        setTxt('listingTitle', listing.title);
        setTxt('listingCategory', listing.category_name || listing.listing_type);
        setTxt('listingLocation', listing.location || listing.city || 'Hingoli');
        setTxt('listingDescription', listing.description || 'No description provided.');
        if (listing.avg_rating > 0) setTxt('listingRating', `★ ${parseFloat(listing.avg_rating).toFixed(1)}`);
        setTxt('listingViews', `${listing.view_count || 0} views`);
        this.setupContactButtons(listing);
    },

    async loadReviews(listingId) {
        const container = document.getElementById('reviewsContainer');
        if (!container) return;
        try {
            const response = await api.getListingReviews(listingId);
            if (response.success && response.data?.length > 0) {
                container.innerHTML = response.data.map(review => `
                    <div class="review-card">
                        <div class="review-header">
                            <span class="review-rating">${'★'.repeat(review.rating)}${'☆'.repeat(5 - review.rating)}</span>
                            <span class="review-date">${new Date(review.created_at).toLocaleDateString()}</span>
                        </div>
                        <p class="review-text">${components.esc(review.comment || '')}</p>
                        <p class="review-author">- ${components.esc(review.reviewer_name || 'Verified User')}</p>
                    </div>
                `).join('');
            } else {
                container.innerHTML = '<p class="no-reviews">No reviews yet</p>';
            }
        } catch (_) {}
    },

    async loadPriceList(listingId) {
        const container = document.getElementById('priceListContainer');
        if (!container) return;
        try {
            const response = await api.getListingPriceList(listingId);
            if (response.success && response.data?.length > 0) {
                const section = document.getElementById('priceListSection');
                if (section) section.style.display = 'block';
                container.innerHTML = `
                    <table class="price-table">
                        <thead><tr><th>Service</th><th>Price</th></tr></thead>
                        <tbody>
                            ${response.data.map(item => `<tr><td>${components.esc(item.name)}</td><td>₹${components.formatPrice(item.price)}</td></tr>`).join('')}
                        </tbody>
                    </table>
                `;
            }
        } catch (_) {}
    },

    setupContactButtons(listing) {
        const callBtn = document.getElementById('callButton');
        const whatsappBtn = document.getElementById('whatsappButton');
        const chatBtn = document.getElementById('chatButton');
        if (callBtn) callBtn.onclick = () => this.callSupport();
        if (whatsappBtn) whatsappBtn.onclick = () => this.openWhatsApp(listing.title);
        if (chatBtn) chatBtn.onclick = () => this.openLiveChat();
    },

    shareListing(listing) {
        const url = window.location.href;
        const text = `Check out "${listing?.title || 'this listing'}" on Hingoli Connect - Super app!`;
        if (navigator.share) navigator.share({ title: listing?.title, text, url });
        else { navigator.clipboard.writeText(`${text}\n${url}`); alert('Link copied to clipboard!'); }
    },

    // Authentication
    initAuth() {
        const authNav = document.getElementById('authNav');
        const topAuthLink = document.getElementById('topAuthLink');
        if (this.isLoggedIn()) {
            const user = this.getUser();
            if (authNav) {
                authNav.innerHTML = `
                    <div class="user-menu" style="display:flex;align-items:center;gap:8px;">
                        <a href="dashboard.html" style="color:white;text-decoration:none;font-size:13px;">👤 ${components.esc(user?.username || 'User')}</a>
                        <button onclick="app.logout()" class="btn btn-white" style="padding:4px 12px;font-size:11px;">Logout</button>
                    </div>
                `;
            }
            if (topAuthLink) {
                topAuthLink.href = 'dashboard.html';
                topAuthLink.textContent = `👤 ${user?.username || 'Account'}`;
            }
        } else if (authNav) {
            authNav.innerHTML = `<a href="login.html" class="btn btn-white">👤 Login</a>`;
        }
    },

    isLoggedIn() {
        return !!localStorage.getItem('auth_token');
    },

    getUser() {
        try { return JSON.parse(localStorage.getItem('user')); } catch { return null; }
    },

    getToken() {
        return localStorage.getItem('auth_token');
    },

    logout() {
        localStorage.removeItem('auth_token');
        localStorage.removeItem('refresh_token');
        localStorage.removeItem('user');
        window.location.href = 'index.html';
    }
};

document.addEventListener('DOMContentLoaded', () => app.init());
window.app = app;
