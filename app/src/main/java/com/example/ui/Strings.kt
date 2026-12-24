package com.example.ui

import com.example.data.AppLanguage
import com.example.data.ShopInfo

class AppStrings(val lang: AppLanguage) {
    private fun t(hi: String, en: String): String = if (lang == AppLanguage.HI) hi else en

    val shopName: String get() = t(ShopInfo.SHOP_NAME_HI, ShopInfo.SHOP_NAME_EN)
    val ownerAppTitle: String get() = t("शिवम ओनर", "Shivam Owner")
    val ownerName: String get() = t(ShopInfo.OWNER_NAME_HI, ShopInfo.OWNER_NAME_EN)
    val ownerTitle: String get() = t("प्रोपराइटर / ओनर", "Proprietor / Owner")
    val langToggleLabel: String get() = if (lang == AppLanguage.HI) "EN" else "हिंदी"

    // Auth & Access Restricted
    val welcomeTagline: String
        get() = t(
            "ओनर मैनेजमेंट ऐप • शटर • गेट • लोहा • SS स्टील",
            "Owner Control App • Shutter • Gate • Iron • SS Steel",
        )
    val welcomeDesc: String
        get() = t(
            "ऑर्डर, डिज़ाइन फोटो, लाइव भाव कार्ड, खाता-बही, स्टॉक और 3 कारीगरों का पूरा हिसाब यहीं से संभालें।",
            "Manage orders, live catalog photos, rate card, khata ledger, stock inventory, and workers in one place.",
        )
    val signInWithGoogle: String get() = t("ओनर Google खाते से लॉगिन करें", "Sign in with Owner Google")
    val signingIn: String get() = t("साइन इन हो रहा है...", "Signing in...")
    val quickCallNote: String get() = t("दुकान का नंबर", "Shop Contact")
    val accessRestrictedTitle: String get() = t("यह केवल ओनर ऐप है", "Owner Access Only")
    val accessRestrictedDesc: String
        get() = t(
            "यह ऐप सिर्फ़ शिवम वेल्डिंग वर्क्स के ओनर खाते के लिए है। कृपया सही ओनर Gmail से साइन इन करें या दुकान पर संपर्क करें।",
            "This app is exclusively for the Shivam Welding Works owner account. Please sign in with the owner Gmail or contact the shop.",
        )

    // Bottom Navigation (5 Owner-only tabs)
    val navDashboard: String get() = t("ऑर्डर", "Orders")
    val navCatalog: String get() = t("कैटलॉग", "Catalog")
    val navKhata: String get() = t("खाता", "Khata")
    val navStock: String get() = t("स्टॉक", "Stock")
    val navWorkers: String get() = t("कारीगर", "Workers")
    val navRates: String get() = t("भाव", "Rates")
    val navAccount: String get() = t("खाता/ऐप", "Account")

    // Compatibility strings (kept for secondary screens)
    val modeOwner: String get() = t("ओनर पैनल", "Owner")
    val navDesigns: String get() = t("डिज़ाइन", "Designs")
    val navOrder: String get() = t("नाप/ऑर्डर", "Order")
    val navMyOrders: String get() = t("मेरे ऑर्डर", "My Orders")
    val navShop: String get() = t("दुकान", "Shop")
    val designsCountSuffix: String get() = t("डिज़ाइन उपलब्ध", "designs")

    // Actions
    val callNow: String get() = t("कॉल करें", "Call")
    val whatsapp: String get() = t("WhatsApp", "WhatsApp")
    val orderThisDesign: String get() = t("इस डिज़ाइन का ऑर्डर दें", "Order This Design")
    val customOrderCta: String get() = t("अपना नाप भेजें", "Send Measurements")
    val allCategories: String get() = t("सभी", "All")
    val submitOrder: String get() = t("ऑर्डर सेव करें", "Save Order")
    val saveChanges: String get() = t("सेव करें", "Save Changes")
    val sendOnWhatsApp: String get() = t("WhatsApp पर भेजें", "Share on WhatsApp")
    val cancelOrder: String get() = t("ऑर्डर कैंसल करें", "Cancel Order")
    val editMeasurements: String get() = t("नाप बदलें", "Edit Size")
    val delete: String get() = t("हटाएं", "Delete")
    val cancel: String get() = t("रद्द करें", "Cancel")
    val signOut: String get() = t("लॉग आउट", "Sign Out")
    val addDesign: String get() = t("नया डिज़ाइन जोड़ें", "Add Design")
    val editDesign: String get() = t("डिज़ाइन बदलें", "Edit Design")
    val walkInOrder: String get() = t("नया ऑर्डर लें", "Take Order")
    val seedStarter: String get() = t("स्टार्टर डिज़ाइन लोड करें", "Load Starter Designs")
    val retry: String get() = t("फिर कोशिश करें", "Retry")

    // Labels
    val perSqFt: String get() = t("प्रति वर्ग फुट", "per sq.ft.")
    val approxRate: String get() = t("अनुमानित दर", "Approx. Rate")
    val materialLabel: String get() = t("मटेरियल", "Material")
    val gaugeLabel: String get() = t("गेज / मोटाई", "Gauge / Pipe")
    val measurementsTitle: String get() = t("नाप (मेजरमेंट्स)", "Measurements")
    val widthFt: String get() = t("चौड़ाई (फुट)", "Width (ft)")
    val widthIn: String get() = t("इंच", "in")
    val heightFt: String get() = t("ऊंचाई (फुट)", "Height (ft)")
    val heightIn: String get() = t("इंच", "in")
    val quantity: String get() = t("संख्या (पीस)", "Quantity (pcs)")
    val totalArea: String get() = t("कुल एरिया", "Total Area")
    val approxEstimate: String get() = t("अनुमानित खर्च", "Est. Cost")
    val customerDetails: String get() = t("ग्राहक जानकारी", "Customer Details")
    val customerName: String get() = t("ग्राहक का नाम *", "Customer Name *")
    val customerPhone: String get() = t("मोबाइल नंबर *", "Mobile Number *")
    val siteAddress: String get() = t("जगह / पता", "Site / Address")
    val whatToBuild: String get() = t("क्या बनवाना है / नोट्स", "Work Details / Notes")
    val designNameLabel: String get() = t("डिज़ाइन / काम का नाम", "Design / Item Name")
    val photoSectionTitle: String get() = t("साइट या डिज़ाइन फोटो (वैकल्पिक)", "Site / Reference Photo (Optional)")
    val pickPhoto: String get() = t("गैलरी से असली फोटो चुनें", "Upload Real Photo from Gallery")
    val removePhoto: String get() = t("फोटो हटाएं", "Remove Photo")
    val photoSelectedHint: String
        get() = t(
            "असली फोटो तैयार है! सेव करते ही कस्टमर ऐप में लाइव दिखेगी।",
            "Photo ready! It will sync live to the Customer app when saved.",
        )

    // Customer Home / Orders
    val heroBadge: String get() = t("विश्वसनीय वेल्डिंग वर्कशॉप", "TRUSTED WELDING WORKSHOP")
    val heroTitle: String get() = t("मज़बूत शटर, गेट और स्टील काम", "Strong Shutters, Gates & Fabrication")
    val heroSub: String get() = t("ओनर: लक्ष्मी लाल जी लोहार • 9982311911", "Owner: Laxmi Lal ji Lohar • 9982311911")
    val browseCatalogTitle: String get() = t("डिज़ाइन कैटलॉग", "Design Catalog")
    val rateCalculatorTitle: String get() = t("तुरंत अनुमान कैलकुलेटर", "Quick Estimate Calculator")
    val noOrdersTitle: String get() = t("अभी कोई ऑर्डर नहीं है", "No orders yet")
    val noOrdersDesc: String get() = t("नया ऑर्डर जोड़ें या ग्राहक का ऑर्डर यहाँ दिखेगा।", "Add a walk-in order or customer orders will appear here.")
    val quotedPriceLabel: String get() = t("तय रेट (कुल)", "Quoted Price")
    val advancePaidLabel: String get() = t("एडवांस जमा", "Advance Paid")
    val balanceDueLabel: String get() = t("बाकी राशि", "Balance Due")
    val materialCostLabel: String get() = t("माल खर्च (₹)", "Material Cost (₹)")
    val laborCostLabel: String get() = t("मज़दूरी / कारीगरी (₹)", "Labor Cost (₹)")
    val deliveryDateLabel: String get() = t("डिलीवरी तारीख (YYYY-MM-DD)", "Delivery Date (YYYY-MM-DD)")
    val assignWorkerLabel: String get() = t("कारीगर सौंपें", "Assign Worker")
    val estimatedProfitLabel: String get() = t("अनुमानित मुनाफा", "Est. Profit")
    val estimatedDaysLabel: String get() = t("तैयारी दिन", "Est. Days")
    val ownerMessageLabel: String get() = t("ओनर का नोट", "Owner Note")
    val awaitingQuote: String get() = t("रेट तय होना बाकी", "Awaiting Quote")

    // Owner Dashboard
    val pendingLabel: String get() = t("पेंडिंग", "Pending")
    val activeLabel: String get() = t("चालू", "In Work")
    val readyLabel: String get() = t("तैयार", "Ready")
    val totalOrdersLabel: String get() = t("कुल ऑर्डर", "Total")
    val balanceToCollectLabel: String get() = t("ऑर्डर से बाकी राशि", "Order Balance Due")
    val filterPending: String get() = t("पेंडिंग", "Pending")
    val filterActive: String get() = t("चालू", "Active")
    val filterReady: String get() = t("तैयार", "Ready")
    val filterAll: String get() = t("सभी", "All")
    val manageOrderTitle: String get() = t("ऑर्डर मैनेज करें", "Manage Order")
    val updateStatusLabel: String get() = t("काम की स्थिति बदलें", "Order Status")
    val noOwnerOrders: String get() = t("इस फ़िल्टर में कोई ऑर्डर नहीं", "No orders in this filter")
    val shareCatalogNote: String
        get() = t(
            "यहाँ से अपनी असली फोटो वाले शटर, गेट, लोहा व SS स्टील डिज़ाइन जोड़ें — कस्टमर ऐप में तुरंत दिखेंगे।",
            "Upload real Iron & SS design photos here — changes sync live to the Customer app.",
        )
    val starterBanner: String
        get() = t(
            "अभी डिफ़ॉल्ट कैटलॉग दिख रहा है। इन्हें लाइव डेटाबेस में सेव करने के लिए नीचे टैप करें।",
            "Showing default catalog previews. Tap below to save them to your live database.",
        )

    // Rate Card
    val rateCardTitle: String get() = t("लाइव भाव कार्ड", "Live Rate Card")
    val rateCardSub: String
        get() = t(
            "लोहा (MS/Pipe/Angle/Patti) और स्टील (SS 202/304) के भाव बदलें — कस्टमर ऐप में लाइव अपडेट होंगे।",
            "Edit Iron (MS) & Steel (SS) rates live — synced straight to the Customer app.",
        )
    val addRate: String get() = t("नया भाव जोड़ें", "Add Rate")
    val editRate: String get() = t("भाव बदलें", "Edit Rate")
    val seedStarterRates: String get() = t("स्टार्टर भाव लोड करें", "Load Starter Rates")
    val shareRateCard: String get() = t("भाव कार्ड WhatsApp करें", "Share Rates on WhatsApp")

    // Khata-Bahi
    val khataTitle: String get() = t("खाता-बही (हिसाब)", "Khata-Bahi Ledger")
    val totalReceivable: String get() = t("लेना है (ग्राहक)", "To Receive")
    val totalPayable: String get() = t("देना है (सप्लायर)", "To Pay")
    val shopExpensesLabel: String get() = t("दुकान खर्च", "Expenses")
    val addKhataEntry: String get() = t("नई एंट्री जोड़ें", "Add Entry")
    val khataEmpty: String get() = t("अभी खाता-बही खाली है। ग्राहक उधार, मंडी बिल या खर्च जोड़ें।", "No khata entries yet. Record customer dues, supplier bills, or expenses.")

    // Stock / Mandi
    val stockTitle: String get() = t("स्टॉक और मंडी लिस्ट", "Stock & Mandi List")
    val lowStockAlert: String get() = t("कम स्टॉक — मंडी से मंगाना है!", "Low Stock — Order from Mandi!")
    val whatsappMandiList: String get() = t("मंडी लिस्ट WhatsApp करें", "Share Mandi List")
    val addStockItem: String get() = t("नया स्टॉक आइटम", "Add Stock Item")
    val seedStarterStock: String get() = t("स्टार्टर स्टॉक लोड करें", "Load Starter Stock")

    // Workers
    val workersTitle: String get() = t("कारीगर मैनेजमेंट", "Workers & Salary")
    val addWorker: String get() = t("कारीगर जोड़ें", "Add Worker")
    val editWorker: String get() = t("कारीगर बदलें", "Edit Worker")
    val dailyWageLabel: String get() = t("रोज़ की मज़दूरी (₹)", "Daily Wage (₹)")
    val addKharchi: String get() = t("खर्ची/एडवांस", "Advance")
    val paySalary: String get() = t("सैलरी दी", "Pay Salary")
    val workerEmailHint: String get() = t("कारीगर का Gmail (भविष्य के Worker ऐप के लिए)", "Worker Gmail (optional, for Worker app)")
    val workersEmpty: String get() = t("अपने 3 कारीगरों के नाम और रोज़ की मज़दूरी यहाँ जोड़ें।", "Add your 3 workers and their daily wage to track attendance and salary.")

    // Shop info / Account
    val servicesTitle: String get() = t("हमारी सेवाएं", "Our Services")
    val hoursTitle: String get() = t("दुकान का समय", "Workshop Hours")
    val hoursValue: String get() = t("सोम - शनि: सुबह 9:00 से शाम 7:30 तक", "Mon - Sat: 9:00 AM - 7:30 PM")
    val rateDisclaimer: String
        get() = t(
            "* अंतिम रेट नाप, गेज और डिज़ाइन के अनुसार तय किया जाता है।",
            "* Final quote depends on exact measurements, gauge, and design.",
        )
    val accountTitle: String get() = t("ओनर खाता", "Owner Account")
    val languageLabel: String get() = t("ऐप की भाषा", "App Language")
    val orderSubmittedSuccess: String get() = t("ऑर्डर सफलतापूर्वक सेव हुआ!", "Order saved successfully!")
    val orderUpdatedSuccess: String get() = t("ऑर्डर अपडेट हो गया", "Order updated")
    val designSavedSuccess: String get() = t("डिज़ाइन सेव हो गया", "Design saved")
    val rateSavedSuccess: String get() = t("भाव अपडेट हो गया", "Rate updated")
    val ledgerSavedSuccess: String get() = t("खाता एंट्री सेव हो गई", "Ledger entry saved")
    val stockSavedSuccess: String get() = t("स्टॉक अपडेट हो गया", "Stock updated")
    val workerSavedSuccess: String get() = t("कारीगर जानकारी सेव हुई", "Worker saved")
    val requiredFieldError: String
        get() = t("कृपया नाम और सही मोबाइल नंबर (कम से कम 8 अंक) भरें", "Please enter name and valid mobile number (min 8 digits)")
    val invalidSizeError: String
        get() = t("कृपया सही चौड़ाई और ऊंचाई भरें", "Please enter valid width and height")
}
