// =====================================================
// Hingoli Connect - Super app - Full 5-Screen Web App
// =====================================================

const CONFIG = {
    SUPPORT_PHONE: '02456796460',
    SUPPORT_WHATSAPP: '912456796460',
    WHATSAPP_MESSAGE: (title) => `Hi, I'm interested in "${title}" on Hingoli Connect - Super app.`,
    LIVE_CHAT_ENABLED: false
};

const R2_CAT_BASE = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/category_images/';
const R2_TRAVEL_BASE = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/travel/';
const R2_TRAVEL_GALLERY = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/travel_agencies/';

const HINGOLI_LANDMARKS = [
    { lat: 19.7157, lng: 77.1494, en: 'Gandhi Chowk, Hingoli', mr: 'गांधी चौक, हिंगोली' },
    { lat: 19.7192, lng: 77.1462, en: 'Hingoli Bus Stand', mr: 'हिंगोली बस स्टँड' },
    { lat: 19.7082, lng: 77.1525, en: 'Hingoli Railway Station', mr: 'रेल्वे स्टेशन, हिंगोली' },
    { lat: 19.7235, lng: 77.1430, en: 'APMC Market Yard', mr: 'मार्केट यार्ड, हिंगोली' },
    { lat: 19.7115, lng: 77.1518, en: 'Civil Hospital Hingoli', mr: 'सिव्हिल हॉस्पिटल, हिंगोली' },
    { lat: 19.7285, lng: 77.1420, en: 'Akola Road / Vasmat Phata', mr: 'अकोला रोड, हिंगोली' },
    { lat: 19.7010, lng: 77.1498, en: 'Nanded Road / Paltan', mr: 'नांदेड रोड, हिंगोली' },
    { lat: 19.7210, lng: 77.1355, en: 'Risod Road / Santosh Nagar', mr: 'रिसोड रोड, हिंगोली' },
    { lat: 19.7128, lng: 77.1506, en: 'Station Road, Hingoli', mr: 'स्टेशन रोड, हिंगोली' },
    { lat: 19.7165, lng: 77.1458, en: 'Jawahar Nagar, Hingoli', mr: 'जवाहर नगर, हिंगोली' },
    { lat: 19.7140, lng: 77.1538, en: 'Shastri Nagar, Hingoli', mr: 'शास्त्री नगर, हिंगोली' },
    { lat: 19.7185, lng: 77.1545, en: 'Adarsh Colony, Hingoli', mr: 'आदर्श कॉलनी, हिंगोली' },
    { lat: 19.7136, lng: 77.1476, en: 'Azad Maidan, Hingoli', mr: 'आझाद मैदान, हिंगोली' },
    { lat: 19.7204, lng: 77.1505, en: 'Collector Office, Hingoli', mr: 'जिल्हाधिकारी कार्यालय, हिंगोली' },
    { lat: 19.7270, lng: 77.1585, en: 'MIDC Area, Hingoli', mr: 'एमआयडीसी, हिंगोली' }
];

const BAZAAR_SECTIONS = [
    { id: 1, matchIds: [1, 2, 3, 4, 5, 6], mr: 'किराणा व भाजी', en: 'Grocery & Daily' },
    { id: 7, matchIds: [7], mr: 'मोबाईल व अ‍ॅक्सेसरीज', en: 'Mobiles' },
    { id: 8, matchIds: [8], mr: 'इलेक्ट्रॉनिक्स', en: 'Electronics' },
    { id: 10, matchIds: [10], mr: 'फॅशन', en: 'Fashion' },
    { id: 9, matchIds: [9], mr: 'घर, किचन व फर्निचर', en: 'Home, Kitchen & Furniture' },
    { id: 12, matchIds: [12], mr: 'औषधे व केअर', en: 'Medicines & Health' },
    { id: 11, matchIds: [11], mr: 'सौंदर्य व केअर', en: 'Beauty & Personal Care' },
    { id: 13, matchIds: [13], mr: 'क्रीडा व खेळणी', en: 'Sports & Toys' },
    { id: 16, matchIds: [16], mr: 'पुस्तके व स्टेशनरी', en: 'Books & Stationery' }
];

const MINI_APP_THEMES = {
    home: { grad: 'linear-gradient(135deg, #084B8C 0%, #0B63B8 100%)', accent: '#0B63B8', titleMr: 'Hingoli Connect - Super app', titleEn: 'Hingoli Connect - Super app', subMr: 'तुमचे शहर • सर्व सेवा एकाच अ‍ॅपमध्ये', subEn: 'Your City • All Services in One App' },
    seva: { grad: 'linear-gradient(135deg, #0F766E 0%, #0D9488 100%)', accent: '#0D9488', titleMr: 'हिंगोली सेवा • Services', titleEn: 'Hingoli Services', subMr: 'घरगुती, रूम व हॉटेल, डिजिटल व इव्हेंट्स', subEn: 'Home Care, Rooms & Hotels, Digital & Events' },
    bazaar: { grad: 'linear-gradient(135deg, #C2410C 0%, #EA580C 100%)', accent: '#EA580C', titleMr: 'हिंगोली बाजार • Shopping', titleEn: 'Hingoli Bazaar • Shopping', subMr: 'किराणा, मोबाईल, इलेक्ट्रॉनिक्स व घरगुती वस्तू', subEn: 'Grocery, Mobiles, Electronics & Fashion' },
    auto: { grad: 'linear-gradient(135deg, #166534 0%, #16A34A 100%)', accent: '#16A34A', titleMr: 'हिंगोली ऑटो व टूर कॅब', titleEn: 'Hingoli Auto & Tour Cab', subMr: 'ऑटो राइड, टूर कॅब व शिफ्टिंग टेम्पो', subEn: 'Auto Rides, Tour Cabs & Shifting Tempo' },
    account: { grad: 'linear-gradient(135deg, #0F172A 0%, #1E293B 100%)', accent: '#1E293B', titleMr: 'खाते व शहर माहिती', titleEn: 'Account & Hingoli Hub', subMr: 'ऑर्डर्स, व्यवसाय डिरेक्टरी, नोकऱ्या व मंडी भाव', subEn: 'Orders, Directory, Jobs & Mandi Updates' }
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
    { key: 'SWIFT DZIRE', seats: '5 Seater', rate: '₹11-12/km', img: `${R2_TRAVEL_BASE}car_dzire.png` },
    { key: 'ERTIGA', seats: '7 Seater', rate: '₹13-14/km', img: `${R2_TRAVEL_BASE}car_ertiga.png` },
    { key: 'KIA CARENS', seats: '7 Seater', rate: '₹15-16/km', img: `${R2_TRAVEL_BASE}car_carens.png` },
    { key: 'SCORPIO', seats: '7 Seater', rate: '₹15-16/km', img: `${R2_TRAVEL_BASE}car_scorpio.png` },
    { key: 'CRETA', seats: '5 Seater', rate: '₹14-15/km', img: `${R2_TRAVEL_BASE}car_creta.png` },
    { key: 'FORCE CRUISER', seats: '12 Seater', rate: '₹17-18/km', img: `${R2_TRAVEL_BASE}car_cruiser.png` },
    { key: 'TEMPO TRAVELLER', seats: '20 Seater', rate: '₹25-27/km', img: `${R2_TRAVEL_BASE}car_traveller.png` },
    { key: 'FORCE URBANIA', seats: '17 Seater', rate: '₹37/km AC', img: `${R2_TRAVEL_BASE}car_urbania.png` }
];

const TEMPO_FLEET = [
    { key: 'Tata Ace', mr: 'छोटा हत्ती (Tata Ace)', seats: '750 kg Mini', rate: '₹250+ / ₹18/km', img: `${R2_TRAVEL_BASE}tempo_ace.png` },
    { key: 'Bolero Pik-Up', mr: 'बोलेरो पिकअप', seats: '1,500 kg', rate: '₹450+ / ₹22/km', img: `${R2_TRAVEL_BASE}tempo_pickup.png` },
    { key: 'Eicher Tempo', mr: 'आयशर टेम्पो', seats: '3,000 kg', rate: '₹900+ / ₹32/km', img: `${R2_TRAVEL_BASE}tempo_eicher.png` },
    { key: 'Cargo Auto', mr: 'लोडिंग ऑटो', seats: '500 kg City', rate: '₹180+ / ₹14/km', img: `${R2_TRAVEL_BASE}tempo_cargo_auto.png` }
];

const TRAVEL_AGENCIES = [
    {
        id: 'tuljai', type: 'cab', nameMr: 'तुळजाई टूर्स अँड ट्रॅव्हल्स', nameEn: 'Tuljai Tours & Travels',
        addressMr: 'श्री नगर, हिंगोली 431513', addressEn: 'Shree Nagar, Hingoli 431513', rating: '5.0', reviewsCount: 44,
        banner: `${R2_TRAVEL_GALLERY}gb_tuljai_0_e79b4ba7af.jpg`,
        gallery: ['gb_tuljai_0_e79b4ba7af.jpg', 'gb_tuljai_1_cc5a1c0bc7.jpg', 'gb_tuljai_2_3a1181d821.jpg', 'gb_tuljai_3_e997935f5a.jpg'],
        routes: ['हिंगोली ↔ पुणे / मुंबई', 'औंढा नागनाथ व परळी वैजनाथ दर्शन', 'नांदेड विमानतळ पिकअप व ड्रॉप'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'KIA CARENS (₹15-16/km)', 'SCORPIO (₹15-16/km)', 'FORCE CRUISER (₹17-18/km)', 'TEMPO TRAVELLER (₹25-27/km)', 'FORCE URBANIA (₹37/km)'],
        reviews: [{ author: 'Sarang Sethiya', text: 'Clean car, polite & punctual service for Aundha Nagnath and Parli Vaijnath darshan.' }, { author: 'Pammu Kumar', text: 'Pickup on time and polite driver.' }]
    },
    {
        id: 'akshad', type: 'cab', nameMr: 'अक्षद टूर्स अँड ट्रॅव्हल्स', nameEn: 'Akshad Tours and Travells',
        addressMr: 'तपडिया नगर, हिंगोली 431513', addressEn: 'Tapdiya Nagar, Hingoli 431513', rating: '5.0', reviewsCount: 2,
        banner: `${R2_TRAVEL_GALLERY}gb_akshad_0_d888df5126.jpg`,
        gallery: ['gb_akshad_0_d888df5126.jpg', 'gb_akshad_1_459dc9a425.jpg', 'gb_akshad_2_c0906f6f66.jpg', 'gb_akshad_3_b9eb76199d.jpg'],
        routes: ['हिंगोली ↔ पुणे / छत्रपती संभाजीनगर', 'फॅमिली व बिझनेस कॅब बुकिंग'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'SCORPIO (₹15-16/km)', 'CRETA (₹14-15/km)'],
        reviews: [{ author: 'Gajanan Jadhav', text: 'New car, clean interior, experienced driver.' }]
    },
    {
        id: 'amol', type: 'cab', nameMr: 'अमोल टूर्स अँड ट्रॅव्हल्स', nameEn: 'Amol Tours And Travels',
        addressMr: 'बांगर नगर बस स्टॉपजवळ, हिंगोली', addressEn: 'Near Bus Stop, Bangar Nagar, Hingoli', rating: '5.0', reviewsCount: 103,
        banner: `${R2_TRAVEL_BASE}travel_agency_banner.png`,
        gallery: [],
        routes: ['हिंगोली ↔ पुणे / मुंबई / नागपूर', 'ग्रुप ट्रिप व लग्न कार्य ट्रॅव्हलर'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'KIA CARENS (₹15-16/km)', 'FORCE CRUISER (₹17-18/km)', 'TEMPO TRAVELLER (₹25-27/km)'],
        reviews: [{ author: 'Sagar Wankhede', text: 'Great pleasure traveling with Amol Tours and Travels, highly recommended!' }, { author: 'Rohidas Khandare', text: 'Comfortable and clean traveller, skillful driver.' }]
    },
    {
        id: 'nikesh', type: 'cab', nameMr: 'निकेश टूर्स अँड ट्रॅव्हल्स', nameEn: 'Nikesh tours and travels',
        addressMr: 'आनंद नगर, वाशिम-अकोला रोड, हिंगोली', addressEn: 'Anand Nagar, Washim-Akola Rd, Hingoli', rating: '5.0', reviewsCount: 56,
        banner: `${R2_TRAVEL_GALLERY}gb_nikesh_0_cfe75c70b0.jpg`,
        gallery: ['gb_nikesh_0_cfe75c70b0.jpg'],
        routes: ['हिंगोली ↔ अकोला / वाशिम / नागपूर', 'सर्व प्रकारच्या गाड्या उपलब्ध'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'SCORPIO (₹15-16/km)', 'FORCE CRUISER (₹17-18/km)'],
        reviews: [{ author: 'Nitin Pawar', text: 'Very reliable agency for travel bookings in Hingoli.' }]
    },
    {
        id: 'omsai', type: 'cab', nameMr: 'ओम साई टूर अँड ट्रॅव्हल हिंगोली', nameEn: 'Om Sai Tour & Travel Hingoli',
        addressMr: 'खटकाळी बायपास, रघुनंदन कॉलनी, हिंगोली', addressEn: 'Khatkali Bypass, Raghunandan Colony, Hingoli', rating: '4.9', reviewsCount: 24,
        banner: `${R2_TRAVEL_GALLERY}gb_omsai_0_af9844271d.jpg`,
        gallery: ['gb_omsai_0_af9844271d.jpg', 'gb_omsai_1_9dd25b99d2.jpg', 'gb_omsai_2_10551780d4.jpg', 'gb_omsai_3_01414e64ff.jpg'],
        routes: ['२४ तास आउटस्टेशन कॅब सेवा', 'ज्योतिर्लिंग दर्शन व एअरपोर्ट ड्रॉप'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'KIA CARENS (₹15-16/km)', 'CRETA (₹14-15/km)', 'TEMPO TRAVELLER (₹25-27/km)'],
        reviews: [{ author: 'Ankush Jadhav', text: 'Very good condition vehicle and experienced driver.' }]
    },
    {
        id: 'sstours', type: 'cab', nameMr: 'एस.एस. टूर्स हिंगोली', nameEn: "SS Tour's Hingoli",
        addressMr: 'खटकाळी बायपास, एसआरपी कॅम्प, हिंगोली', addressEn: 'Khatkali Bypass, SRP Camp, Hingoli', rating: '4.8', reviewsCount: 13,
        banner: `${R2_TRAVEL_GALLERY}gb_sstours_0_3ceec78b6f.jpg`,
        gallery: ['gb_sstours_0_3ceec78b6f.jpg', 'gb_sstours_1_02b3b9c260.jpg', 'gb_sstours_2_6ee0627ca3.jpg', 'gb_sstours_3_e6ab9eeeae.jpg'],
        routes: ['हिंगोली ↔ नांदेड / हैदराबाद / मुंबई', 'वेळेवर पिकअप व आरामदायी प्रवास'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'SCORPIO (₹15-16/km)', 'FORCE URBANIA (₹37/km AC)'],
        reviews: [{ author: 'Pitar Swami', text: 'Reliable agency in Hingoli, punctual schedule.' }]
    },
    {
        id: 'vinod', type: 'cab', nameMr: 'विनोद टूर्स अँड ट्रॅव्हल्स हिंगोली', nameEn: 'Vinod tours and travels Hingoli',
        addressMr: 'नाईक नगर, तपडिया नगर, हिंगोली', addressEn: 'Naik Nagar, Tapdiya Nagar, Hingoli', rating: '5.0', reviewsCount: 11,
        banner: `${R2_TRAVEL_GALLERY}gb_vinod_0_f422e25c99.jpg`,
        gallery: ['gb_vinod_0_f422e25c99.jpg', 'gb_vinod_1_3cc5238a34.jpg', 'gb_vinod_2_00763262f1.jpg', 'gb_vinod_3_643dd77a46.jpg'],
        routes: ['हिंगोली शहर व महाराष्ट्रात सर्वत्र प्रवास', 'स्वच्छ गाड्या व अनुभवी ड्रायव्हर'],
        vehicles: ['SWIFT DZIRE (₹11-12/km)', 'ERTIGA (₹13-14/km)', 'FORCE CRUISER (₹17-18/km)', 'CRETA (₹14-15/km)'],
        reviews: [{ author: 'Vinod Bhagat', text: 'Nice ride and amazing journey!' }]
    },
    {
        id: 'balaji_tempo', type: 'tempo', nameMr: 'बालाजी ट्रान्सपोर्ट व टेम्पो सर्व्हिस', nameEn: 'Balaji Goods & Tempo Transport',
        addressMr: 'मार्केट यार्ड रोड, हिंगोली', addressEn: 'Market Yard Road, Hingoli', rating: '4.8', reviewsCount: 142,
        banner: `${R2_TRAVEL_BASE}tempo_pickup.png`,
        gallery: [],
        routes: ['शहर घर शिफ्टिंग व सामान वाहतूक', 'हिंगोली ↔ नांदेड / परभणी / अकोला मालवाहतूक'],
        vehicles: ['Tata Ace (छोटा हत्ती) ₹250+', 'Bolero Pik-Up ₹450+', 'Eicher Tempo ₹900+', 'Cargo Auto ₹180+'],
        reviews: [{ author: 'गणेश शिंदे', text: 'घर शिफ्टिंगसाठी बोलेरो पिकअप वेळेवर मिळाला आणि सुरक्षित पोहोचवले.' }]
    },
    {
        id: 'mahalaxmi_tempo', type: 'tempo', nameMr: 'महालक्ष्मी पॅकर्स व टेम्पो हिंगोली', nameEn: 'Mahalaxmi Packers & Tempo Hingoli',
        addressMr: 'बस स्टँड रोड, हिंगोली', addressEn: 'Bus Stand Road, Hingoli', rating: '4.7', reviewsCount: 68,
        banner: `${R2_TRAVEL_BASE}tempo_ace.png`,
        gallery: [],
        routes: ['ऑफिस व घर शिफ्टिंग सेवा', 'हिंगोली जिल्हा व सर्व तालुके'],
        vehicles: ['Tata Ace (छोटा हत्ती) ₹250+', 'Bolero Pik-Up ₹450+', 'Cargo Auto ₹180+'],
        reviews: [{ author: 'अमोल देशमुख', text: 'सामान सुरक्षित व वेळेवर पोहोचवले.' }]
    }
];

const app = {
    lang: 'mr',
    activeTab: 'home',
    allProductsCache: [],
    shopCategoriesCache: [],
    selectedServiceKey: '',
    selectedHomeCab: null,
    selectedHomeTempo: null,
    selectedAutoCab: null,
    selectedAutoTempo: null,
    currentSlide: 0,
    bannerInterval: null,

    // Hingoli Location & Auto Map State
    currentLocation: HINGOLI_LANDMARKS[0],
    pickupPoint: HINGOLI_LANDMARKS[0],
    dropPoint: null,
    selectedRideType: 'auto',
    cabSeats: 1,
    leafletMap: null,
    pickupMarker: null,
    dropMarker: null,
    routeLayer: null,
    mascotMarkers: [],

    async init() {
        this.initAuth();
        this.refreshCartBadges();

        const pathTab = this.resolveTabFromPath(window.location.pathname);
        const page = this.getCurrentPage();

        if (pathTab || page === 'index' || page === '') {
            const tabParam = new URLSearchParams(window.location.search).get('tab');
            await this.loadHomePage();
            const initialTab = pathTab || (['home', 'seva', 'bazaar', 'auto', 'account'].includes(tabParam) ? tabParam : 'home');
            if (initialTab !== 'home') {
                this.switchMiniApp(initialTab, false);
            } else {
                this.syncActiveNav('/');
            }
            window.addEventListener('popstate', () => {
                const t = this.resolveTabFromPath(window.location.pathname) || 'home';
                this.switchMiniApp(t, false);
            });
        } else if (page === 'listing-detail') {
            await this.loadListingDetail();
        }

        this.initSearch();
    },

    resolveTabFromPath(pathname) {
        const clean = (pathname || '/').replace(/\/+$/, '').toLowerCase() || '/';
        if (clean === '/' || clean === '/index' || clean === '/index.html') return 'home';
        if (clean === '/service' || clean === '/services') return 'seva';
        if (clean === '/shopping' || clean === '/bazaar') return 'bazaar';
        if (clean === '/auto' || clean === '/travel' || clean === '/rides') return 'auto';
        if (clean === '/account') return 'account';
        return null;
    },

    getPathForTab(tabKey) {
        if (tabKey === 'seva') return '/service';
        if (tabKey === 'bazaar') return '/shopping';
        if (tabKey === 'auto') return '/auto';
        if (tabKey === 'account') return '/account';
        return '/';
    },

    navigateRoute(routePath, event) {
        if (event) event.preventDefault();
        const targetTab = this.resolveTabFromPath(routePath);
        if (targetTab && document.getElementById('screen-home')) {
            if (window.location.pathname !== routePath) {
                window.history.pushState({ tab: targetTab }, '', routePath);
            }
            this.switchMiniApp(targetTab, false);
            return false;
        }
        window.location.href = routePath;
        return false;
    },

    syncActiveNav(routePath) {
        const clean = (routePath || '/').replace(/\/+$/, '').toLowerCase() || '/';
        document.querySelectorAll('.hc-nav-link').forEach(link => {
            const dr = (link.getAttribute('data-route') || '').toLowerCase();
            link.classList.toggle('active', dr === clean || (clean === '/services' && dr === '/service') || (clean === '/bazaar' && dr === '/shopping'));
        });
    },

    toggleMobileDrawer(force) {
        const menu = document.getElementById('hcMobileDrawer');
        if (!menu) return;
        const open = typeof force === 'boolean' ? force : !menu.classList.contains('active');
        menu.classList.toggle('active', open);
        document.body.style.overflow = open ? 'hidden' : '';
    },

    getCurrentPage() {
        const page = window.location.pathname.split('/').pop().replace('.html', '');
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

    openLiveChat() { this.openWhatsApp('General Support Inquiry'); },
    callSupport() { window.location.href = `tel:${CONFIG.SUPPORT_PHONE}`; },
    openWhatsApp(title = '') {
        const msg = CONFIG.WHATSAPP_MESSAGE(title || 'Hingoli Connect - Super app');
        window.open(`https://wa.me/${CONFIG.SUPPORT_WHATSAPP}?text=${encodeURIComponent(msg)}`, '_blank');
    },

    performSearch(query, category = '') {
        const params = new URLSearchParams();
        if (query) params.set('search', query);
        if (category) params.set('type', category);
        window.location.href = `/listings.html?${params.toString()}`;
    },

    goToListings(type = '') {
        if (type === 'business') return (window.location.href = '/directory');
        if (type === 'jobs') return (window.location.href = '/jobs');
        if (type === 'selling') return (window.location.href = '/listings.html?type=selling');
        window.location.href = type ? `/listings.html?type=${type}` : '/listings.html';
    },
    viewListing(id) { window.location.href = `/listing-detail.html?id=${id}`; },
    viewProduct(id) { window.location.href = `/product-detail.html?id=${id}`; },

    toggleWebsiteLanguage() {
        this.lang = this.lang === 'mr' ? 'en' : 'mr';
        document.querySelectorAll('[data-mr][data-en]').forEach(el => {
            el.textContent = el.getAttribute(`data-${this.lang}`);
        });
        this.updateHeaderLocationLabel();
        this.switchMiniApp(this.activeTab);
        this.renderShopCategories();
        this.renderBazaarSections();
        this.renderServicesScreen();
        this.renderFleetStrips();
        this.renderAccountScreen();
        this.loadCityBulletin();
    },

    updateHeaderLocationLabel() {
        const lbl = document.getElementById('headerLocationLabel');
        if (lbl) lbl.textContent = this.lang === 'mr' ? this.currentLocation.mr : this.currentLocation.en;
    },

    // =====================================================
    // Screen Switcher (True 5 Mini-Apps)
    // =====================================================
    switchMiniApp(tabKey, pushUrl = true) {
        this.activeTab = tabKey;
        const targetRoute = this.getPathForTab(tabKey);
        if (pushUrl && document.getElementById('screen-home') && window.location.pathname !== targetRoute) {
            window.history.pushState({ tab: tabKey }, '', targetRoute);
        }
        this.syncActiveNav(targetRoute);

        const theme = MINI_APP_THEMES[tabKey] || MINI_APP_THEMES.home;
        const topbar = document.getElementById('hcTopbar');
        const hero = document.getElementById('hcHero');
        const searchBtn = document.getElementById('hcSearchBtn');
        if (topbar) topbar.style.background = theme.grad;
        if (hero) hero.style.background = theme.grad;
        if (searchBtn) searchBtn.style.background = theme.accent;

        document.querySelectorAll('.hc-tab-btn, .hc-mnav-btn').forEach(b => {
            b.classList.toggle('active', b.dataset.tab === tabKey);
        });

        const isMr = this.lang === 'mr';
        const setTxt = (id, v) => { const e = document.getElementById(id); if (e) e.textContent = v; };
        setTxt('hcHeaderTitle', isMr ? theme.titleMr : theme.titleEn);
        setTxt('hcHeaderSub', isMr ? theme.subMr : theme.subEn);

        const titles = {
            home: 'Hingoli Connect - Super app | Hingoli, Maharashtra',
            seva: 'Services - Hingoli Connect - Super app',
            bazaar: 'Shopping (Hingoli Bazaar) - Hingoli Connect - Super app',
            auto: 'Auto, Cab & Travel - Hingoli Connect - Super app',
            account: 'Account & City Hub - Hingoli Connect - Super app'
        };
        document.title = titles[tabKey] || titles.home;

        ['home', 'seva', 'bazaar', 'auto', 'account'].forEach(k => {
            const el = document.getElementById(`screen-${k}`);
            if (el) {
                el.classList.toggle('hidden', k !== tabKey);
                el.classList.toggle('active', k === tabKey);
            }
        });

        window.scrollTo({ top: 0, behavior: 'smooth' });

        if (tabKey === 'auto') {
            setTimeout(() => this.initHingoliMap(), 120);
        }
        if (tabKey === 'bazaar') {
            this.renderBazaarSections();
        }
        if (tabKey === 'seva') {
            this.renderServicesScreen();
        }
        if (tabKey === 'account') {
            this.renderAccountScreen();
        }
    },

    openServiceFromHome(serviceKey) {
        this.switchMiniApp('seva');
        this.selectedServiceKey = '';
        setTimeout(() => this.expandServiceCategory(serviceKey), 180);
    },

    // =====================================================
    // Data Loaders
    // =====================================================
    async loadHomePage() {
        this.updateHeaderLocationLabel();
        this.renderFleetStrips();
        this.renderServicesScreen();
        this.renderAccountScreen();

        await Promise.all([
            this.loadBanners(),
            this.loadShopCategories(),
            this.loadAllBazaarProducts(),
            this.loadCityBulletin(),
            this.loadAccountDirectory()
        ]);
    },

    async loadBanners() {
        const container = document.getElementById('bannerCarousel');
        if (!container) return;
        try {
            const res = await api.getBanners('home_top');
            const banners = Array.isArray(res.data) ? res.data : [];
            if (res.success && banners.length > 0) {
                container.innerHTML = `
                    <div class="hc-banner-slides">
                        ${banners.map((b, i) => `
                            <a href="javascript:void(0)" onclick="app.handleBannerClick('${components.esc(b.link_url || '')}')" class="hc-banner-slide ${i === 0 ? 'active' : ''}">
                                <img src="${components.esc(b.image_url)}" alt="${components.esc(b.title || 'Hingoli Connect')}" loading="eager">
                            </a>
                        `).join('')}
                    </div>
                    ${banners.length > 1 ? `
                        <button type="button" class="hc-banner-nav prev" onclick="app.stepSlide(-1)">‹</button>
                        <button type="button" class="hc-banner-nav next" onclick="app.stepSlide(1)">›</button>
                        <div class="hc-banner-dots">
                            ${banners.map((_, i) => `<button type="button" class="dot ${i === 0 ? 'active' : ''}" onclick="app.goToSlide(${i})"></button>`).join('')}
                        </div>
                    ` : ''}
                `;
                if (banners.length > 1) this.startBannerRotation(banners.length);
                return;
            }
        } catch (_) {}
        container.parentElement?.classList.add('hidden');
    },

    handleBannerClick(url) {
        if (url === 'services') return this.switchMiniApp('seva');
        if (url === 'market' || url === 'bazaar') return this.switchMiniApp('bazaar');
        if (url === 'transport' || url === 'auto') return this.switchMiniApp('auto');
        this.goToListings('');
    },

    startBannerRotation(n) {
        if (this.bannerInterval) clearInterval(this.bannerInterval);
        this.totalSlides = n;
        this.bannerInterval = setInterval(() => {
            this.currentSlide = (this.currentSlide + 1) % n;
            this.goToSlide(this.currentSlide);
        }, 4200);
    },

    stepSlide(delta) {
        const total = this.totalSlides || 1;
        this.goToSlide((this.currentSlide + delta + total) % total);
    },

    goToSlide(i) {
        this.currentSlide = i;
        document.querySelectorAll('.hc-banner-slide').forEach((s, idx) => s.classList.toggle('active', idx === i));
        document.querySelectorAll('.hc-banner-dots .dot').forEach((d, idx) => d.classList.toggle('active', idx === i));
    },

    async loadShopCategories() {
        try {
            const res = await api.getShopCategories();
            this.shopCategoriesCache = Array.isArray(res.data) ? res.data : [];
            this.renderShopCategories();
        } catch (_) {}
    },

    renderShopCategories() {
        const isMr = this.lang === 'mr';
        const picked = this.shopCategoriesCache.filter(c => [1, 7, 8, 10, 9, 12, 11, 2, 13, 16].includes(Number(c.id))).slice(0, 10);
        const list = picked.length ? picked : this.shopCategoriesCache.slice(0, 10);
        const html = list.map(c => `
            <a href="/listings.html?type=selling&shop_category_id=${c.id}" class="hc-shop-cat-card">
                <div class="hc-shop-cat-thumb">
                    <img src="${components.esc(c.image_url)}" alt="${components.esc(c.name)}" loading="lazy">
                </div>
                <span class="hc-shop-cat-label">${components.esc(isMr && c.name_mr ? c.name_mr : c.name)}</span>
            </a>
        `).join('');
        ['homeShopCategoriesGrid', 'bazaarShopCategoriesGrid'].forEach(id => {
            const el = document.getElementById(id);
            if (el) el.innerHTML = html;
        });
    },

    async loadAllBazaarProducts() {
        try {
            // Initial batch of 100 matching Android pagination rule
            const res = await api.getProducts({ per_page: 100, page: 1 });
            this.allProductsCache = res.data?.products || [];
            this.renderBazaarSections();
        } catch (_) {}
    },

    renderBazaarSections() {
        const qtyMap = components.getCartQuantityMap();
        const products = this.allProductsCache;
        const deals = products.filter(p => Number(p.discounted_price || 0) > 0 && Number(p.discounted_price) < Number(p.price || 0)).slice(0, 12);
        const dealSource = deals.length ? deals : products.slice(0, 10);

        const dealsHtml = dealSource.length
            ? dealSource.map(p => components.bazaarDealCard(p, qtyMap[Number(p.product_id)] || 0, true)).join('')
            : components.emptyState('No deals yet');

        ['homeDealsRow', 'bazaarHotDealsRow'].forEach(id => {
            const el = document.getElementById(id);
            if (el) el.innerHTML = dealsHtml;
        });

        // Render per-category Bazaar horizontal rows inside #bazaarCategorySections
        const secContainer = document.getElementById('bazaarCategorySections');
        if (secContainer && products.length) {
            const isMr = this.lang === 'mr';
            secContainer.innerHTML = BAZAAR_SECTIONS.map(sec => {
                const items = products.filter(p => sec.matchIds.includes(Number(p.shop_category_id))).slice(0, 10);
                if (!items.length) return '';
                return `
                    <section class="hc-panel">
                        <div class="hc-section-hdr">
                            <h2>${isMr ? sec.mr : sec.en}</h2>
                            <a href="/listings.html?type=selling&shop_category_id=${sec.id}" style="font-size:0.82rem;font-weight:700;color:#EA580C;text-decoration:none;">${isMr ? 'सर्व पहा →' : 'See all →'}</a>
                        </div>
                        <div class="hc-hscroll-row">
                            ${items.map(p => components.bazaarDealCard(p, qtyMap[Number(p.product_id)] || 0, true)).join('')}
                        </div>
                    </section>
                `;
            }).join('');
        }
    },

    // =====================================================
    // Bazaar Guest + Logged-In Cart Sync
    // =====================================================
    async addToBazaarCart(encodedPayload) {
        try {
            const decoded = JSON.parse(encodedPayload.replace(/&quot;/g, '"').replace(/&amp;/g, '&'));
            const cart = components.getGuestCart();
            const existing = cart.find(i => Number(i.product_id) === Number(decoded.product_id));
            if (existing) existing.quantity += 1;
            else cart.push({ ...decoded, quantity: 1 });
            components.saveGuestCart(cart);

            if (this.isLoggedIn()) {
                api.addToCart(decoded.product_id, 1).catch(() => {});
            }
            this.refreshCartBadges();
            this.renderBazaarSections();
        } catch (e) { console.error(e); }
    },

    updateBazaarQty(productId, delta) {
        const cart = components.getGuestCart();
        const idx = cart.findIndex(i => Number(i.product_id) === Number(productId));
        if (idx === -1) return;
        cart[idx].quantity += delta;
        if (cart[idx].quantity <= 0) cart.splice(idx, 1);
        components.saveGuestCart(cart);
        this.refreshCartBadges();
        this.renderBazaarSections();
    },

    refreshCartBadges() {
        const cart = components.getGuestCart();
        const count = cart.reduce((s, i) => s + Number(i.quantity || 0), 0);
        const total = cart.reduce((s, i) => s + (Number(i.price || 0) * Number(i.quantity || 0)), 0);

        const topBadge = document.getElementById('topCartCount');
        if (topBadge) {
            topBadge.textContent = count;
            topBadge.style.display = count > 0 ? 'inline-block' : 'none';
        }

        const bar = document.getElementById('floatingBazaarCartBar');
        const title = document.getElementById('floatingCartTitle');
        if (bar && title) {
            if (count > 0) {
                bar.classList.remove('hidden');
                title.textContent = this.lang === 'mr'
                    ? `${count} वस्तू • ₹${components.formatPrice(total)}`
                    : `${count} item${count > 1 ? 's' : ''} • ₹${components.formatPrice(total)}`;
            } else {
                bar.classList.add('hidden');
            }
        }
    },

    // =====================================================
    // Services Screen + Inline Liquid Expand
    // =====================================================
    renderServicesScreen() {
        const grid = document.getElementById('serviceGroupsGrid');
        if (!grid) return;
        const isMr = this.lang === 'mr';
        const q = (document.getElementById('sevaFilterInput')?.value || '').trim().toLowerCase();

        grid.innerHTML = SERVICE_GROUPS.map(grp => {
            const visibleCards = q
                ? grp.cards.filter(c => c.mr.toLowerCase().includes(q) || c.en.toLowerCase().includes(q))
                : grp.cards;
            if (!visibleCards.length) return '';
            const hasActive = visibleCards.some(c => c.key === this.selectedServiceKey);
            return `
                <div class="hc-svc-group">
                    <h3 class="hc-svc-group-title">${isMr ? grp.titleMr : grp.titleEn}</h3>
                    <div class="hc-svc-tiles">
                        ${visibleCards.map(card => `
                            <button type="button" class="hc-svc-tile ${this.selectedServiceKey === card.key ? 'active' : ''}" onclick="app.expandServiceCategory('${card.key}')">
                                <img src="${card.img}" alt="${components.esc(card.en)}" loading="lazy" onerror="this.style.display='none'">
                                <span>${isMr ? card.mr : card.en}</span>
                            </button>
                        `).join('')}
                    </div>
                    ${hasActive ? `<div id="svcExpand_${grp.key}" class="hc-expand-drawer"></div>` : ''}
                </div>
            `;
        }).join('');

        if (this.selectedServiceKey) {
            this.populateActiveServiceDrawer();
        }
    },

    expandServiceCategory(key) {
        this.selectedServiceKey = this.selectedServiceKey === key ? '' : key;
        this.renderServicesScreen();
    },

    async populateActiveServiceDrawer() {
        const grp = SERVICE_GROUPS.find(g => g.cards.some(c => c.key === this.selectedServiceKey));
        if (!grp) return;
        const tile = grp.cards.find(c => c.key === this.selectedServiceKey);
        const box = document.getElementById(`svcExpand_${grp.key}`);
        if (!box || !tile) return;

        const isMr = this.lang === 'mr';
        box.innerHTML = `<div class="hc-expand-hdr"><strong>${isMr ? tile.mr : tile.en}</strong><button type="button" class="hc-close-btn" onclick="app.expandServiceCategory('${tile.key}')">✕</button></div><div class="hc-cards-grid">${Array(3).fill(components.listingCardSkeleton()).join('')}</div>`;
        box.scrollIntoView({ behavior: 'smooth', block: 'nearest' });

        try {
            const res = await api.getListings({ type: 'services', per_page: 50, status: 'active' });
            const all = Array.isArray(res.data) ? res.data : res.data?.listings || [];
            const matched = all.filter(item => {
                const hay = `${item.title || ''} ${item.category_name || ''} ${item.subcategory_name || ''} ${item.description || ''}`.toLowerCase();
                return tile.kw.some(k => hay.includes(k.toLowerCase()));
            });
            const rows = (matched.length ? matched : all).slice(0, 6);
            box.innerHTML = `
                <div class="hc-expand-hdr">
                    <strong>${isMr ? tile.mr : tile.en} (${rows.length})</strong>
                    <div style="display:flex;gap:8px;align-items:center;">
                        <a href="/listings.html?type=services&search=${encodeURIComponent(tile.en)}" style="font-size:0.8rem;font-weight:700;color:#0D9488;text-decoration:none;">${isMr ? 'सर्व पहा →' : 'See All →'}</a>
                        <button type="button" class="hc-close-btn" onclick="app.expandServiceCategory('${tile.key}')">✕</button>
                    </div>
                </div>
                <div class="hc-cards-grid">${rows.map(l => components.listingCard(l)).join('')}</div>
            `;
        } catch (_) {}
    },

    // =====================================================
    // Tour Sathi Cab & Shifting Tempo Liquid Expand
    // =====================================================
    renderFleetStrips() {
        this.renderFleetTarget('homeCabFleetStrip', 'homeCabExpandBox', CAB_FLEET, 'cab', 'selectedHomeCab', 'home');
        this.renderFleetTarget('homeTempoFleetStrip', 'homeTempoExpandBox', TEMPO_FLEET, 'tempo', 'selectedHomeTempo', 'home');
        this.renderFleetTarget('autoCabFleetStrip', 'autoCabExpandBox', CAB_FLEET, 'cab', 'selectedAutoCab', 'auto');
        this.renderFleetTarget('autoTempoFleetStrip', 'autoTempoExpandBox', TEMPO_FLEET, 'tempo', 'selectedAutoTempo', 'auto');

        const autoAgencies = document.getElementById('autoCabAgenciesGrid');
        if (autoAgencies) {
            const isMr = this.lang === 'mr';
            autoAgencies.innerHTML = TRAVEL_AGENCIES.filter(a => a.type === 'cab').map(a => `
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

    renderFleetTarget(stripId, expandId, fleet, type, stateProp, scope) {
        const strip = document.getElementById(stripId);
        const expand = document.getElementById(expandId);
        if (!strip) return;
        const selectedKey = this[stateProp];
        const isMr = this.lang === 'mr';

        strip.innerHTML = fleet.map(v => `
            <div class="hc-fleet-card ${selectedKey === v.key ? 'active' : ''}" onclick="app.toggleVehicleExpand('${stateProp}', '${components.esc(v.key)}', '${type}')">
                <img src="${v.img}" alt="${components.esc(v.key)}" loading="lazy">
                <div class="hc-fleet-name">${components.esc(isMr && v.mr ? v.mr : v.key)}</div>
                <div class="hc-fleet-seats">${components.esc(v.seats)}</div>
                <div class="hc-fleet-rate">${components.esc(v.rate)}</div>
            </div>
        `).join('');

        if (!expand) return;
        if (!selectedKey) {
            expand.classList.add('hidden');
            expand.innerHTML = '';
            return;
        }
        const matches = TRAVEL_AGENCIES.filter(a => a.type === type && a.vehicles.some(vx => vx.toLowerCase().includes(selectedKey.toLowerCase())));
        const finalAgencies = matches.length ? matches : TRAVEL_AGENCIES.filter(a => a.type === type);

        expand.classList.remove('hidden');
        expand.innerHTML = `
            <div class="hc-expand-hdr">
                <strong>${components.esc(selectedKey)} — ${finalAgencies.length} ${isMr ? 'एजन्सीज उपलब्ध' : 'Agencies Available'}</strong>
                <button type="button" class="hc-close-btn" onclick="app.toggleVehicleExpand('${stateProp}', '', '${type}')">✕</button>
            </div>
            <div class="hc-agencies-grid">
                ${finalAgencies.map(a => `
                    <article class="hc-agency-card compact" onclick="app.openAgencyModal('${a.id}')">
                        <div class="hc-agency-body">
                            <div class="hc-agency-top">
                                <h4>${components.esc(isMr ? a.nameMr : a.nameEn)}</h4>
                                <span class="hc-rating-pill">★ ${a.rating}</span>
                            </div>
                            <p class="hc-agency-addr">📍 ${components.esc(isMr ? a.addressMr : a.addressEn)}</p>
                            <div class="hc-agency-foot">
                                <strong>${components.esc(a.vehicles.find(vx => vx.toLowerCase().includes(selectedKey.toLowerCase())) || a.vehicles[0])}</strong>
                                <span class="hc-link-cta">${isMr ? 'माहिती व बुक →' : 'View & Book →'}</span>
                            </div>
                        </div>
                    </article>
                `).join('')}
            </div>
        `;
    },

    toggleVehicleExpand(stateProp, key) {
        this[stateProp] = this[stateProp] === key ? null : (key || null);
        this.renderFleetStrips();
    },

    // =====================================================
    // Agency Detail Modal with Info / Photos / Reviews Tabs
    // =====================================================
    agencyModalTab: 'info',

    openAgencyModal(id, tab = 'info') {
        this.activeAgencyId = id;
        this.agencyModalTab = tab;
        const a = TRAVEL_AGENCIES.find(x => x.id === id);
        const modal = document.getElementById('agencyModal');
        const body = document.getElementById('agencyModalBody');
        if (!a || !modal || !body) return;
        const isMr = this.lang === 'mr';

        let tabHtml = '';
        if (tab === 'photos') {
            tabHtml = a.gallery.length
                ? `<div class="hc-modal-gallery">${a.gallery.map(g => `<img src="${R2_TRAVEL_GALLERY}${g}" alt="Vehicle">`).join('')}</div>`
                : `<div class="hc-modal-gallery">${CAB_FLEET.slice(0, 4).map(c => `<img src="${c.img}" style="object-fit:contain;background:#F8FAFC;" alt="${components.esc(c.key)}">`).join('')}</div>`;
        } else if (tab === 'reviews') {
            tabHtml = `<div class="hc-modal-reviews">${a.reviews.map(r => `<div class="hc-notice-card"><strong>★ ${components.esc(r.author)}</strong><p style="font-size:0.8rem;color:#475569;margin-top:3px;">${components.esc(r.text)}</p></div>`).join('')}</div>`;
        } else {
            tabHtml = `
                <h4>${isMr ? 'उपलब्ध गाड्या व दर (प्रति किमी)' : 'Available Fleet & Per-KM Rates'}</h4>
                <ul class="hc-modal-list">${a.vehicles.map(v => `<li>• ${components.esc(v)}</li>`).join('')}</ul>
                <h4>${isMr ? 'लोकप्रिय मार्ग' : 'Popular Routes'}</h4>
                <ul class="hc-modal-list">${a.routes.map(r => `<li>📍 ${components.esc(r)}</li>`).join('')}</ul>
            `;
        }

        body.innerHTML = `
            <div class="hc-modal-banner" style="background-image:url('${a.banner}')">
                <button type="button" class="hc-modal-close" onclick="app.closeAgencyModal()">✕</button>
                <div class="hc-modal-banner-overlay">
                    <span class="hc-rating-pill">★ ${a.rating} (${a.reviewsCount} Google Reviews)</span>
                    <h3>${components.esc(isMr ? a.nameMr : a.nameEn)}</h3>
                    <p>📍 ${components.esc(isMr ? a.addressMr : a.addressEn)}</p>
                </div>
            </div>
            <div class="hc-modal-tabs">
                <button type="button" class="${tab === 'info' ? 'active' : ''}" onclick="app.openAgencyModal('${a.id}', 'info')">${isMr ? 'माहिती (Info)' : 'Info'}</button>
                <button type="button" class="${tab === 'photos' ? 'active' : ''}" onclick="app.openAgencyModal('${a.id}', 'photos')">${isMr ? 'फोटो (Photos)' : 'Photos'}</button>
                <button type="button" class="${tab === 'reviews' ? 'active' : ''}" onclick="app.openAgencyModal('${a.id}', 'reviews')">${isMr ? 'अभिप्राय (Reviews)' : 'Reviews'}</button>
            </div>
            <div class="hc-modal-content">
                ${tabHtml}
                <div class="hc-modal-actions">
                    <a href="https://play.google.com/store/apps/details?id=com.hingoli.hub" target="_blank" rel="noopener" class="btn btn-primary" style="flex:1;text-align:center;">📞 ${isMr ? 'अ‍ॅपमध्ये कॉल / चॅट बुक करा' : 'Call & Book in App'}</a>
                    <button type="button" class="btn btn-outline" onclick="app.openWhatsApp('${components.esc(a.nameEn)} Booking Inquiry')">💬 WhatsApp</button>
                </div>
            </div>
        `;
        modal.classList.remove('hidden');
    },

    closeAgencyModal() { document.getElementById('agencyModal')?.classList.add('hidden'); },

    // =====================================================
    // Live Leaflet Hingoli Map, Auto/Cab Route & Fare Calc
    // =====================================================
    initHingoliMap() {
        const el = document.getElementById('hingoliLeafletMap');
        if (!el || typeof L === 'undefined') return;
        if (this.leafletMap) {
            this.leafletMap.invalidateSize();
            return;
        }
        this.leafletMap = L.map(el).setView([this.pickupPoint.lat, this.pickupPoint.lng], 14);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; OpenStreetMap'
        }).addTo(this.leafletMap);

        this.updateMapMarkers();

        // Add subtle nearby Auto & Cab mascots on Hingoli center roads
        const nearby = [
            [19.7169, 77.1479, '🛺'], [19.7138, 77.1510, '🛺'],
            [19.7185, 77.1469, '🚕'], [19.7119, 77.1499, '🚕']
        ];
        nearby.forEach(([lat, lng, icon]) => {
            L.marker([lat, lng], {
                icon: L.divIcon({ className: 'hc-map-mascot', html: icon, iconSize: [24, 24] })
            }).addTo(this.leafletMap);
        });
    },

    updateMapMarkers() {
        if (!this.leafletMap) return;
        if (this.pickupMarker) this.leafletMap.removeLayer(this.pickupMarker);
        if (this.dropMarker) this.leafletMap.removeLayer(this.dropMarker);

        this.pickupMarker = L.marker([this.pickupPoint.lat, this.pickupPoint.lng], {
            icon: L.divIcon({ className: 'hc-pin hc-pin-green', html: '📍', iconSize: [28, 28] })
        }).addTo(this.leafletMap).bindPopup(this.pickupPoint.mr);

        if (this.dropPoint) {
            this.dropMarker = L.marker([this.dropPoint.lat, this.dropPoint.lng], {
                icon: L.divIcon({ className: 'hc-pin hc-pin-red', html: '🏁', iconSize: [28, 28] })
            }).addTo(this.leafletMap).bindPopup(this.dropPoint.mr);
            this.fetchDrivingRoute();
        } else {
            if (this.routeLayer) { this.leafletMap.removeLayer(this.routeLayer); this.routeLayer = null; }
            this.leafletMap.setView([this.pickupPoint.lat, this.pickupPoint.lng], 15);
            document.getElementById('autoFareLabel').textContent = '—';
            document.getElementById('cabFareLabel').textContent = '—';
            document.getElementById('routeSummaryStrip')?.classList.add('hidden');
        }
    },

    async fetchDrivingRoute() {
        if (!this.pickupPoint || !this.dropPoint) return;
        let distKm = this.haversineKm(this.pickupPoint, this.dropPoint) * 1.28;
        let etaMin = Math.max(4, Math.round(distKm * 3.2));
        let coords = [[this.pickupPoint.lat, this.pickupPoint.lng], [this.dropPoint.lat, this.dropPoint.lng]];

        try {
            const url = `https://router.project-osrm.org/route/v1/driving/${this.pickupPoint.lng},${this.pickupPoint.lat};${this.dropPoint.lng},${this.dropPoint.lat}?overview=full&geometries=geojson`;
            const res = await fetch(url);
            const data = await res.json();
            if (data.routes?.length) {
                distKm = Math.max(0.8, data.routes[0].distance / 1000);
                etaMin = Math.max(3, Math.round(data.routes[0].duration / 60));
                coords = data.routes[0].geometry.coordinates.map(([lng, lat]) => [lat, lng]);
            }
        } catch (_) {}

        if (this.routeLayer) this.leafletMap.removeLayer(this.routeLayer);
        this.routeLayer = L.polyline(coords, { color: '#16A34A', weight: 5, opacity: 0.9 }).addTo(this.leafletMap);
        this.leafletMap.fitBounds(this.routeLayer.getBounds(), { padding: [36, 36] });

        const autoFare = Math.round((30 + Math.max(0, distKm - 1.5) * 15) / 5) * 5;
        const cabFare = Math.round((99 + Math.max(0, distKm - 2.0) * 22) / 5) * 5;

        document.getElementById('autoFareLabel').textContent = `₹${autoFare}`;
        document.getElementById('cabFareLabel').textContent = `₹${cabFare}`;
        document.getElementById('rideEtaBadge').textContent = `${distKm.toFixed(1)} km • ${etaMin} min`;

        const summary = document.getElementById('routeSummaryStrip');
        if (summary) {
            summary.classList.remove('hidden');
            summary.textContent = `🛣️ ${distKm.toFixed(1)} km • ~${etaMin} mins (4-wheeler Hingoli route)`;
        }
    },

    haversineKm(a, b) {
        const R = 6371;
        const dLat = (b.lat - a.lat) * Math.PI / 180;
        const dLon = (b.lng - a.lng) * Math.PI / 180;
        const s = Math.sin(dLat / 2) ** 2 + Math.cos(a.lat * Math.PI / 180) * Math.cos(b.lat * Math.PI / 180) * Math.sin(dLon / 2) ** 2;
        return 2 * R * Math.atan2(Math.sqrt(s), Math.sqrt(1 - s));
    },

    showLocationSuggestions(field) {
        const input = document.getElementById(field === 'pickup' ? 'autoPickupInput' : 'autoDropInput');
        const box = document.getElementById(field === 'pickup' ? 'pickupSuggestBox' : 'dropSuggestBox');
        const otherBox = document.getElementById(field === 'pickup' ? 'dropSuggestBox' : 'pickupSuggestBox');
        otherBox?.classList.add('hidden');
        if (!input || !box) return;

        const q = input.value.trim().toLowerCase();
        const matches = (q
            ? HINGOLI_LANDMARKS.filter(l => l.en.toLowerCase().includes(q) || l.mr.includes(q))
            : HINGOLI_LANDMARKS).slice(0, 3);

        box.classList.remove('hidden');
        box.innerHTML = matches.length
            ? matches.map((l, idx) => `
                <button type="button" class="hc-suggest-item" onclick="app.pickLandmark('${field}', '${components.esc(l.en)}')">
                    <span>📍</span><span>${this.lang === 'mr' ? l.mr : l.en}</span>
                </button>
            `).join('')
            : `<div class="hc-suggest-item" style="color:#64748B;">Hingoli city places only</div>`;
    },

    pickLandmark(field, enLabel) {
        const lm = HINGOLI_LANDMARKS.find(l => l.en === enLabel);
        if (!lm) return;
        const txt = this.lang === 'mr' ? lm.mr : lm.en;
        if (field === 'pickup') {
            this.pickupPoint = lm;
            document.getElementById('autoPickupInput').value = txt;
            document.getElementById('pickupSuggestBox')?.classList.add('hidden');
        } else {
            this.dropPoint = lm;
            document.getElementById('autoDropInput').value = txt;
            document.getElementById('dropSuggestBox')?.classList.add('hidden');
        }
        this.updateMapMarkers();
    },

    clearRouteField(field) {
        if (field === 'pickup') {
            document.getElementById('autoPickupInput').value = '';
        } else {
            this.dropPoint = null;
            document.getElementById('autoDropInput').value = '';
            this.updateMapMarkers();
        }
        this.showLocationSuggestions(field);
    },

    detectAutoGps() {
        if (!navigator.geolocation) return alert('GPS not supported in this browser.');
        navigator.geolocation.getCurrentPosition(pos => {
            const pt = { lat: pos.coords.latitude, lng: pos.coords.longitude, en: 'Current Hingoli Location', mr: 'सध्याचे हिंगोली लोकेशन' };
            this.pickupPoint = pt;
            document.getElementById('autoPickupInput').value = this.lang === 'mr' ? pt.mr : pt.en;
            document.getElementById('pickupSuggestBox')?.classList.add('hidden');
            this.updateMapMarkers();
        }, () => {
            this.pickLandmark('pickup', 'Gandhi Chowk, Hingoli');
        }, { enableHighAccuracy: false, timeout: 5000 });
    },

    selectRideType(type) {
        this.selectedRideType = type;
        document.getElementById('rideOptAuto')?.classList.toggle('active', type === 'auto');
        document.getElementById('rideOptCab')?.classList.toggle('active', type === 'cab');
        const btn = document.getElementById('bookRideBtn');
        if (btn) {
            btn.textContent = type === 'cab'
                ? (this.lang === 'mr' ? `कॅब बुक करा (${this.cabSeats} प्रवासी)` : `Book Cab (${this.cabSeats} Seats)`)
                : (this.lang === 'mr' ? 'ऑटो बुक करा' : 'Book Auto Now');
        }
    },

    stepCabSeats(delta) {
        this.cabSeats = Math.max(1, Math.min(7, this.cabSeats + delta));
        const el = document.getElementById('cabSeatsCount');
        if (el) el.textContent = String(this.cabSeats);
        this.selectRideType('cab');
    },

    confirmRideBooking() {
        const dropLabel = this.dropPoint ? (this.lang === 'mr' ? this.dropPoint.mr : this.dropPoint.en) : 'Selected Hingoli Drop';
        const pickupLabel = this.lang === 'mr' ? this.pickupPoint.mr : this.pickupPoint.en;
        const msg = `${this.selectedRideType.toUpperCase()} Ride Request on Hingoli Connect - Super app:\nPickup: ${pickupLabel}\nDrop: ${dropLabel}`;
        this.openWhatsApp(msg);
    },

    // Location Modal
    openLocationModal() {
        const modal = document.getElementById('locationModal');
        const list = document.getElementById('locationLandmarksList');
        if (list) {
            list.innerHTML = HINGOLI_LANDMARKS.map(l => `
                <button type="button" class="hc-suggest-item" style="border:1px solid #E2E8F0;border-radius:10px;" onclick="app.setHeaderLocation('${components.esc(l.en)}')">
                    <span>📍</span><span>${this.lang === 'mr' ? l.mr : l.en}</span>
                </button>
            `).join('');
        }
        modal?.classList.remove('hidden');
    },

    closeLocationModal() { document.getElementById('locationModal')?.classList.add('hidden'); },

    setHeaderLocation(enLabel) {
        const lm = HINGOLI_LANDMARKS.find(l => l.en === enLabel);
        if (lm) {
            this.currentLocation = lm;
            this.pickupPoint = lm;
            this.updateHeaderLocationLabel();
        }
        this.closeLocationModal();
    },

    detectHeaderGps() {
        if (!navigator.geolocation) return this.closeLocationModal();
        navigator.geolocation.getCurrentPosition(pos => {
            this.currentLocation = { lat: pos.coords.latitude, lng: pos.coords.longitude, en: 'Hingoli GPS', mr: 'हिंगोली (GPS)' };
            this.pickupPoint = this.currentLocation;
            this.updateHeaderLocationLabel();
            this.closeLocationModal();
        }, () => this.closeLocationModal(), { enableHighAccuracy: false, timeout: 4000 });
    },

    // =====================================================
    // Account, Bulletin & Directory
    // =====================================================
    renderAccountScreen() {
        const banner = document.getElementById('accountProfileBanner');
        if (!banner) return;
        const isMr = this.lang === 'mr';
        if (this.isLoggedIn()) {
            const u = this.getUser();
            banner.innerHTML = `
                <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
                    <div>
                        <strong style="font-size:1.05rem;">👤 ${components.esc(u?.username || 'Hingoli User')}</strong>
                        <p style="font-size:0.8rem;color:#475569;">${components.esc(u?.phone || 'Verified Member')}</p>
                    </div>
                    <div style="display:flex;gap:8px;">
                        <a href="dashboard.html" class="btn btn-primary">Dashboard</a>
                        <button type="button" class="btn btn-outline" onclick="app.logout()">Logout</button>
                    </div>
                </div>
            `;
        } else {
            banner.innerHTML = `
                <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
                    <div>
                        <strong style="font-size:1rem;">👋 ${isMr ? 'हिंगोली कनेक्टमध्ये स्वागत आहे' : 'Welcome to Hingoli Connect - Super app'}</strong>
                        <p style="font-size:0.8rem;color:#475569;">${isMr ? 'ऑर्डर्स, बुकिंग व पत्ते सेव्ह करण्यासाठी लॉगिन करा.' : 'Login to track orders, saved addresses & bookings.'}</p>
                    </div>
                    <div style="display:flex;gap:8px;">
                        <a href="login.html" class="btn btn-primary">${isMr ? 'लॉगिन करा' : 'Login'}</a>
                        <a href="register.html" class="btn btn-outline">${isMr ? 'नोंदणी करा' : 'Register'}</a>
                    </div>
                </div>
            `;
        }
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

    async loadAccountDirectory() {
        const grid = document.getElementById('accountDirectoryGrid');
        if (!grid) return;
        try {
            const res = await api.getListings({ type: 'business', per_page: 8, status: 'active' });
            const list = Array.isArray(res.data) ? res.data : res.data?.listings || [];
            grid.innerHTML = list.length ? list.map(l => components.listingCard(l)).join('') : components.emptyState('No directory items');
        } catch (_) {}
    },

    // =====================================================
    // Shared Helpers for Sub-Pages
    // =====================================================
    filterByCategory(categoryId) {
        const p = new URLSearchParams(window.location.search);
        p.set('category', categoryId);
        window.location.search = p.toString();
    },

    filterByType(type) {
        const p = new URLSearchParams(window.location.search);
        if (type) p.set('type', type);
        else p.delete('type');
        p.delete('category');
        p.delete('shop_category_id');
        window.location.search = p.toString();
    },

    currentListing: null,

    async loadListingDetail() {
        const id = new URLSearchParams(window.location.search).get('id');
        if (!id) {
            document.getElementById('listingDetail').innerHTML = components.errorState('Listing not found');
            return;
        }
        try {
            const res = await api.getListingById(id);
            if (res.success && res.data) {
                this.currentListing = res.data;
                this.renderListingDetail(res.data);
                await this.loadReviews(id);
                if (res.data.listing_type === 'services') await this.loadPriceList(id);
            } else {
                document.getElementById('listingDetail').innerHTML = components.errorState('Listing not found');
            }
        } catch (_) {
            document.getElementById('listingDetail').innerHTML = components.errorState('Failed to load listing');
        }
    },

    renderListingDetail(l) {
        document.title = `${l.title} - Hingoli Connect - Super app`;
        const hero = document.getElementById('heroImage');
        const fallback = 'https://pub-f50d30ee223d4536a0ce3f175f922495.r2.dev/assets/home/hero_bazaar.png';
        if (hero) {
            hero.src = l.main_image_url || fallback;
            hero.onerror = () => hero.src = fallback;
        }
        const setTxt = (id, v) => { const e = document.getElementById(id); if (e) e.textContent = v; };
        setTxt('listingTitle', l.title);
        setTxt('listingCategory', l.category_name || l.listing_type);
        setTxt('listingLocation', l.location || l.city || 'Hingoli');
        setTxt('listingDescription', l.description || 'Verified local listing in Hingoli.');
        if (l.avg_rating > 0) setTxt('listingRating', `★ ${parseFloat(l.avg_rating).toFixed(1)}`);
        setTxt('listingViews', `${l.view_count || 0} views`);
        this.setupContactButtons(l);
    },

    async loadReviews(id) {
        const box = document.getElementById('reviewsContainer');
        if (!box) return;
        try {
            const res = await api.getListingReviews(id);
            if (res.success && res.data?.length) {
                box.innerHTML = res.data.map(r => `
                    <div class="review-card">
                        <div class="review-header">
                            <span class="review-rating">${'★'.repeat(r.rating)}${'☆'.repeat(5 - r.rating)}</span>
                            <span class="review-date">${new Date(r.created_at).toLocaleDateString()}</span>
                        </div>
                        <p class="review-text">${components.esc(r.comment || '')}</p>
                        <p class="review-author">- ${components.esc(r.reviewer_name || 'Verified User')}</p>
                    </div>
                `).join('');
            } else {
                box.innerHTML = '<p class="no-reviews">No reviews yet</p>';
            }
        } catch (_) {}
    },

    async loadPriceList(id) {
        const box = document.getElementById('priceListContainer');
        if (!box) return;
        try {
            const res = await api.getListingPriceList(id);
            if (res.success && res.data?.length) {
                document.getElementById('priceListSection').style.display = 'block';
                box.innerHTML = `<table class="price-table"><thead><tr><th>Service</th><th>Price</th></tr></thead><tbody>${res.data.map(i => `<tr><td>${components.esc(i.name)}</td><td>₹${components.formatPrice(i.price)}</td></tr>`).join('')}</tbody></table>`;
            }
        } catch (_) {}
    },

    setupContactButtons(l) {
        const c = document.getElementById('callButton');
        const w = document.getElementById('whatsappButton');
        const ch = document.getElementById('chatButton');
        if (c) c.onclick = () => this.callSupport();
        if (w) w.onclick = () => this.openWhatsApp(`I want your service: ${l.title}`);
        if (ch) ch.onclick = () => this.openWhatsApp(`Book / Inquiry: ${l.title}`);
    },

    initAuth() {
        const authNav = document.getElementById('authNav');
        if (this.isLoggedIn()) {
            const user = this.getUser();
            if (authNav) {
                authNav.innerHTML = `<div class="user-menu" style="display:flex;align-items:center;gap:8px;"><a href="dashboard.html" style="color:white;text-decoration:none;font-size:13px;">👤 ${components.esc(user?.username || 'User')}</a><button onclick="app.logout()" class="btn btn-white" style="padding:4px 12px;font-size:11px;">Logout</button></div>`;
            }
        } else if (authNav) {
            authNav.innerHTML = `<a href="login.html" class="btn btn-white">👤 Login</a>`;
        }
    },

    isLoggedIn() { return !!localStorage.getItem('auth_token'); },
    getUser() { try { return JSON.parse(localStorage.getItem('user')); } catch { return null; } },
    getToken() { return localStorage.getItem('auth_token'); },
    logout() {
        localStorage.removeItem('auth_token');
        localStorage.removeItem('refresh_token');
        localStorage.removeItem('user');
        window.location.href = 'index.html';
    }
};

document.addEventListener('DOMContentLoaded', () => app.init());
window.app = app;
