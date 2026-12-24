package com.example.ui

import com.example.data.AppLanguage
import com.example.data.ShopInfo

class AppStrings(val lang: AppLanguage) {
    private fun t(hi: String, en: String): String = if (lang == AppLanguage.HI) hi else en

    val shopName: String get() = t(ShopInfo.SHOP_NAME_HI, ShopInfo.SHOP_NAME_EN)
    val appTitle: String get() = t("शिवम वेल्डिंग", "Shivam Welding")
    val ownerName: String get() = t(ShopInfo.OWNER_NAME_HI, ShopInfo.OWNER_NAME_EN)
    val ownerTitle: String get() = t("प्रोपराइटर • सीधा संपर्क", "Proprietor • Direct Contact")
    val langToggleLabel: String get() = if (lang == AppLanguage.HI) "EN" else "हिंदी"

    // Auth
    val customerBadge: String get() = t("ग्राहक ऐप • शिवम वेल्डिंग वर्क्स", "Customer App • Shivam Welding")
    val welcomeTagline: String
        get() = t(
            "रोलिंग शटर • मेन गेट • ग्रिल • लोहा • SS स्टील",
            "Rolling Shutter • Main Gate • Grill • Iron • SS Steel",
        )
    val welcomeDesc: String
        get() = t(
            "असली डिज़ाइन और लाइव भाव देखें, अपना नाप भेजें और अपने ऑर्डर की लाइव स्थिति जानें।",
            "Browse real designs & live rates, send your measurements, and track your order live.",
        )
    val signInWithGoogle: String get() = t("Google से साइन इन करें", "Sign in with Google")
    val signingIn: String get() = t("साइन इन हो रहा है...", "Signing in...")
    val quickCallNote: String get() = t("तुरंत जानकारी या कॉल के लिए", "Need a quick quote or call?")

    // 4 Bottom Navigation Tabs (strictly Customer-only)
    val navDesigns: String get() = t("डिज़ाइन", "Designs")
    val navRates: String get() = t("भाव", "Rates")
    val navOrder: String get() = t("ऑर्डर", "Order")
    val navMyOrders: String get() = t("मेरे ऑर्डर", "My Orders")

    // Common actions
    val callNow: String get() = t("कॉल करें", "Call")
    val whatsapp: String get() = t("WhatsApp", "WhatsApp")
    val share: String get() = t("शेयर", "Share")
    val orderThisDesign: String get() = t("ऑर्डर दें", "Order This Design")
    val customOrderCta: String get() = t("अपना नाप भेजें", "Send Measurements")
    val allCategories: String get() = t("सभी", "All")
    val submitOrder: String get() = t("ऑर्डर भेजें", "Submit Order")
    val saveChanges: String get() = t("बदलाव सेव करें", "Save Changes")
    val sendOnWhatsApp: String get() = t("WhatsApp पर भेजें", "Share on WhatsApp")
    val cancelOrder: String get() = t("कैंसल करें", "Cancel Order")
    val editMeasurements: String get() = t("नाप बदलें", "Edit Size")
    val cancel: String get() = t("रद्द करें", "Cancel")
    val close: String get() = t("बंद करें", "Close")
    val save: String get() = t("सेव करें", "Save")
    val signOut: String get() = t("लॉग आउट", "Sign Out")
    val designsCountSuffix: String get() = t("डिज़ाइन", "designs")

    // Labels
    val materialLabel: String get() = t("मटेरियल", "Material")
    val gaugeLabel: String get() = t("गेज / पाइप", "Gauge / Pipe")
    val measurementsTitle: String get() = t("नाप (मेजरमेंट्स)", "Measurements")
    val widthFt: String get() = t("चौड़ाई (फुट)", "Width (ft)")
    val widthIn: String get() = t("इंच (0-11)", "in (0-11)")
    val heightFt: String get() = t("ऊंचाई (फुट)", "Height (ft)")
    val heightIn: String get() = t("इंच (0-11)", "in (0-11)")
    val lengthFt: String get() = t("लंबाई (फुट)", "Length (ft)")
    val weightKg: String get() = t("वज़न (किलो)", "Weight (kg)")
    val quantity: String get() = t("संख्या (पीस)", "Quantity (pcs)")
    val totalArea: String get() = t("कुल एरिया", "Total Area")
    val totalLength: String get() = t("कुल लंबाई", "Total Length")
    val approxEstimate: String get() = t("अनुमानित खर्च", "Est. Cost")
    val customerDetails: String get() = t("आपकी जानकारी", "Your Details")
    val customerName: String get() = t("आपका नाम *", "Your Name *")
    val customerPhone: String get() = t("मोबाइल नंबर *", "Mobile Number *")
    val siteAddress: String get() = t("साइट / पता", "Site / Address")
    val whatToBuild: String get() = t("विशेष विवरण / नोट्स", "Work Details / Notes")
    val designNameLabel: String get() = t("डिज़ाइन / काम का नाम", "Design / Item Name")
    val photoSectionTitle: String get() = t("साइट या रेफरेंस फोटो (वैकल्पिक)", "Site / Reference Photo (Optional)")
    val pickPhoto: String get() = t("गैलरी से फोटो चुनें", "Pick Photo from Gallery")
    val photoSelectedHint: String
        get() = t(
            "फोटो जुड़ गया! ऑर्डर भेजने के बाद WhatsApp पर सीधे शेयर करें।",
            "Photo attached! Share it directly on WhatsApp after submitting.",
        )

    // Designs tab
    val heroBadge: String get() = t("विश्वसनीय वेल्डिंग वर्कशॉप", "TRUSTED WELDING WORKSHOP")
    val heroTitle: String get() = t("मज़बूत शटर, गेट और स्टील काम", "Strong Shutters, Gates & Steel Work")
    val heroSub: String get() = t("ओनर: लक्ष्मी लाल जी लोहार • 9982311911", "Owner: Laxmi Lal ji Lohar • 9982311911")
    val browseCatalogTitle: String get() = t("लाइव डिज़ाइन कैटलॉग", "Live Design Catalog")
    val liveSyncedBadge: String get() = t("लाइव अपडेट", "Live Synced")
    val emptyDesignsTitle: String get() = t("अभी इस फ़िल्टर में कोई डिज़ाइन नहीं है", "No published designs found")
    val emptyDesignsDesc: String
        get() = t(
            "दूसरा फ़िल्टर चुनें या सीधे अपना नाप भेजकर रेट पूछें।",
            "Try another filter or send your measurements directly for a quote.",
        )

    // Rates tab
    val rateCardTitle: String get() = t("लाइव भाव कार्ड", "Live Rate Card")
    val rateCardSub: String
        get() = t(
            "दुकान द्वारा अपडेट किए गए ताज़ा लोहा (MS/GI) और स्टील (SS) रेट।",
            "Latest Iron (MS/GI) & Stainless Steel (SS) rates updated live by the shop.",
        )
    val rateCalculatorTitle: String get() = t("तुरंत अनुमान कैलकुलेटर", "Quick Estimate Calculator")
    val selectRateHint: String get() = t("अनुमान के लिए नीचे कोई रेट चुनें", "Tap any rate item to estimate")
    val requestQuoteBtn: String get() = t("ऑर्डर बनाएं", "Create Order")
    val shareEstimateBtn: String get() = t("अनुमान WhatsApp करें", "Share Estimate")
    val emptyRatesTitle: String get() = t("भाव कार्ड अभी अपडेट हो रहा है", "Rate card is being updated")
    val emptyRatesDesc: String
        get() = t(
            "ताज़ा भाव जानने के लिए लक्ष्मी लाल जी लोहार को कॉल या WhatsApp करें।",
            "Call or WhatsApp Laxmi Lal ji Lohar for today's exact fabrication rates.",
        )
    val rateDisclaimer: String
        get() = t(
            "* अंतिम रेट नाप, गेज, मटेरियल वज़न और डिज़ाइन के अनुसार तय होता है।",
            "* Final quote depends on exact measurements, gauge, weight, and design.",
        )

    // Orders tab
    val noOrdersTitle: String get() = t("अभी आपका कोई ऑर्डर नहीं है", "No orders yet")
    val noOrdersDesc: String
        get() = t(
            "डिज़ाइन चुनें या अपना नाप भेजें — यहाँ लाइव स्टेटस दिखेगा।",
            "Pick a design or send your measurements to track your order live here.",
        )
    val quotedPriceLabel: String get() = t("तय रेट", "Quoted Price")
    val advancePaidLabel: String get() = t("एडवांस जमा", "Advance")
    val balanceDueLabel: String get() = t("बाकी राशि", "Balance Due")
    val deliveryDateLabel: String get() = t("डिलीवरी तारीख", "Delivery Date")
    val estDaysLabel: String get() = t("अनुमानित दिन", "Est. Days")
    val assignedKarigarLabel: String get() = t("कारीगर", "Assigned")
    val ownerMessageLabel: String get() = t("दुकान का संदेश", "Shop Note")
    val awaitingQuote: String get() = t("रेट तय होना बाकी", "Awaiting Quote")
    val orderSubmittedDialogTitle: String get() = t("ऑर्डर सफलतापूर्वक भेजा गया!", "Order Submitted!")
    val orderSubmittedDialogDesc: String
        get() = t(
            "लक्ष्मी लाल जी लोहार जल्द ही रेट तय करेंगे। चाहें तो अभी WhatsApp पर फोटो व नाप भेज दें।",
            "Laxmi Lal ji Lohar will review and send your quote soon. You can also share details & photo on WhatsApp now.",
        )

    // Account / Shop dialog
    val accountTitle: String get() = t("दुकान और खाता", "Shop & Account")
    val hoursTitle: String get() = t("दुकान का समय", "Shop Hours")
    val hoursValue: String get() = t(ShopInfo.HOURS_HI, ShopInfo.HOURS_EN)
    val languageLabel: String get() = t("ऐप की भाषा", "App Language")
    val profileDetailsTitle: String get() = t("मेरा संपर्क विवरण", "My Contact Info")

    // Messages
    val orderSubmittedSuccess: String get() = t("ऑर्डर सफलतापूर्वक भेजा गया!", "Order submitted successfully!")
    val orderUpdatedSuccess: String get() = t("नाप अपडेट हो गया", "Order updated")
    val orderCancelledSuccess: String get() = t("ऑर्डर कैंसल कर दिया गया", "Order cancelled")
    val profileSavedSuccess: String get() = t("जानकारी सेव हो गई", "Profile saved")
    val requiredFieldError: String
        get() = t("कृपया नाम और सही मोबाइल नंबर (8-20 अंक) भरें", "Please enter name and valid mobile number (8-20 digits)")
    val invalidSizeError: String
        get() = t("कृपया सही चौड़ाई और ऊंचाई भरें", "Please enter valid width and height")
    val loadMoreDesigns: String get() = t("और डिज़ाइन देखें", "Load More Designs")
    val loadMoreOrders: String get() = t("और ऑर्डर देखें", "Load More Orders")
    val loadingMore: String get() = t("लोड हो रहा है...", "Loading...")
}
