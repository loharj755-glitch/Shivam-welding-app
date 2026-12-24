package com.example.ui

import com.example.data.AppLanguage
import com.example.data.ShopInfo

class AppStrings(val lang: AppLanguage) {
    private fun t(hi: String, en: String): String = if (lang == AppLanguage.HI) hi else en

    val shopName: String get() = t(ShopInfo.SHOP_NAME_HI, ShopInfo.SHOP_NAME_EN)
    val ownerName: String get() = t(ShopInfo.OWNER_NAME_HI, ShopInfo.OWNER_NAME_EN)
    val ownerTitle: String get() = t("प्रोपराइटर / ओनर", "Proprietor / Owner")
    val langToggleLabel: String get() = if (lang == AppLanguage.HI) "EN" else "हिंदी"

    // Auth
    val welcomeTagline: String
        get() = t(
            "रोलिंग शटर • मेन गेट • ग्रिल • रेलिंग • टिन शेड",
            "Rolling Shutters • Main Gates • Grills • Railings • Tin Sheds",
        )
    val welcomeDesc: String
        get() = t(
            "डिज़ाइन देखें, अपने नाप (मेजरमेंट) के साथ ऑर्डर भेजें और काम की लाइव स्थिति जानें।",
            "Browse designs, submit your exact measurements, and track fabrication progress live.",
        )
    val signInWithGoogle: String get() = t("Google से साइन इन करें", "Sign in with Google")
    val signingIn: String get() = t("साइन इन हो रहा है...", "Signing in...")
    val quickCallNote: String get() = t("सीधा कॉल या WhatsApp करें", "Call or WhatsApp directly")

    // Role switch
    val modeCustomer: String get() = t("कस्टमर", "Customer")
    val modeOwner: String get() = t("ओनर पैनल", "Owner")

    // Bottom Navigation
    val navDesigns: String get() = t("डिज़ाइन", "Designs")
    val navOrder: String get() = t("नाप/ऑर्डर", "Order")
    val navMyOrders: String get() = t("मेरे ऑर्डर", "My Orders")
    val navShop: String get() = t("दुकान", "Shop")
    val navDashboard: String get() = t("ऑर्डर पैनल", "Orders")
    val navCatalog: String get() = t("कैटलॉग", "Catalog")

    // Actions
    val callNow: String get() = t("कॉल करें", "Call")
    val whatsapp: String get() = t("WhatsApp", "WhatsApp")
    val orderThisDesign: String get() = t("इस डिज़ाइन का ऑर्डर दें", "Order This Design")
    val customOrderCta: String get() = t("अपना नाप भेजें", "Send Measurements")
    val allCategories: String get() = t("सभी", "All")
    val submitOrder: String get() = t("ऑर्डर भेजें", "Submit Order")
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
    val customerName: String get() = t("आपका नाम *", "Full Name *")
    val customerPhone: String get() = t("मोबाइल नंबर *", "Mobile Number *")
    val siteAddress: String get() = t("जगह / पता", "Site / Address")
    val whatToBuild: String get() = t("क्या बनवाना है / नोट्स", "Work Details / Notes")
    val designNameLabel: String get() = t("डिज़ाइन का नाम", "Selected Design")
    val photoSectionTitle: String get() = t("साइट या डिज़ाइन फोटो (वैकल्पिक)", "Site / Reference Photo (Optional)")
    val pickPhoto: String get() = t("गैलरी से फोटो चुनें", "Pick Photo from Gallery")
    val photoSelectedHint: String
        get() = t(
            "फोटो तैयार है! ऑर्डर सेव करने के बाद WhatsApp से सीधे ओनर को भेजें।",
            "Photo attached! After submitting, share it straight to the owner on WhatsApp.",
        )

    // Customer Home
    val heroBadge: String get() = t("विश्वसनीय वेल्डिंग वर्कशॉप", "TRUSTED WELDING WORKSHOP")
    val heroTitle: String get() = t("मज़बूत शटर, गेट और स्टील काम", "Strong Shutters, Gates & Fabrication")
    val heroSub: String
        get() = t(
            "ओनर: लक्ष्मी लाल जी लोहार • 9982311911",
            "Owner: Laxmi Lal ji Lohar • 9982311911",
        )
    val browseCatalogTitle: String get() = t("डिज़ाइन कैटलॉग", "Design Catalog")
    val rateCalculatorTitle: String get() = t("तुरंत अनुमान कैलकुलेटर", "Quick Area Calculator")

    // Orders
    val noOrdersTitle: String get() = t("अभी कोई ऑर्डर नहीं है", "No orders yet")
    val noOrdersDesc: String
        get() = t(
            "अपना नाप और काम की जानकारी भेजें, हम आपको तुरंत रेट और समय बताएंगे।",
            "Submit your measurements and work details to get an instant quote.",
        )
    val quotedPriceLabel: String get() = t("तय रेट (कुल)", "Quoted Price")
    val advancePaidLabel: String get() = t("एडवांस जमा", "Advance Paid")
    val balanceDueLabel: String get() = t("बाकी राशि", "Balance Due")
    val estimatedDaysLabel: String get() = t("तैयारी का समय (दिन)", "Est. Days")
    val ownerMessageLabel: String get() = t("ओनर का संदेश", "Owner Note")
    val awaitingQuote: String get() = t("रेट तय होना बाकी", "Awaiting Quote")

    // Owner Dashboard
    val pendingLabel: String get() = t("पेंडिंग ऑर्डर", "Pending")
    val activeLabel: String get() = t("काम चालू", "In Work")
    val readyLabel: String get() = t("तैयार", "Ready")
    val totalOrdersLabel: String get() = t("कुल ऑर्डर", "Total")
    val balanceToCollectLabel: String get() = t("कुल बाकी राशि", "Balance Due")
    val filterPending: String get() = t("पेंडिंग", "Pending")
    val filterActive: String get() = t("चालू", "Active")
    val filterReady: String get() = t("तैयार", "Ready")
    val filterAll: String get() = t("सभी", "All")
    val manageOrderTitle: String get() = t("ऑर्डर मैनेज करें", "Manage Order")
    val updateStatusLabel: String get() = t("काम की स्थिति बदलें", "Order Status")
    val noOwnerOrders: String get() = t("इस फ़िल्टर में कोई ऑर्डर नहीं", "No orders in this filter")
    val designsCountSuffix: String get() = t("डिज़ाइन उपलब्ध", "designs")
    val shareCatalogNote: String
        get() = t(
            "ग्राहकों को दिखाने के लिए नए शटर, गेट, ग्रिल व रेलिंग डिज़ाइन यहाँ से जोड़ें।",
            "Add and manage shutter, gate, grill & railing designs shown to customers.",
        )
    val starterBanner: String
        get() = t(
            "अभी डिफ़ॉल्ट कैटलॉग दिख रहा है। इन्हें अपने खाते में सेव करने के लिए नीचे टैप करें।",
            "Showing default catalog previews. Tap below to save them to your live shop catalog.",
        )

    // Shop info
    val servicesTitle: String get() = t("हमारी सेवाएं", "Our Services")
    val rateCardTitle: String get() = t("अनुमानित रेट लिस्ट (प्रति वर्ग फुट)", "Approx. Rate Guide (per sq.ft.)")
    val hoursTitle: String get() = t("दुकान का समय", "Workshop Hours")
    val hoursValue: String get() = t("सोम - शनि: सुबह 9:00 से शाम 7:30 तक", "Mon - Sat: 9:00 AM - 7:30 PM")
    val rateDisclaimer: String
        get() = t(
            "* अंतिम रेट नाप, गेज और डिज़ाइन के अनुसार साइट देखने के बाद तय किया जाएगा।",
            "* Final quote is confirmed based on exact site measurements, steel gauge, and design.",
        )
    val accountTitle: String get() = t("आपका खाता", "Your Account")
    val languageLabel: String get() = t("ऐप की भाषा", "App Language")
    val orderSubmittedSuccess: String
        get() = t("ऑर्डर सफलतापूर्वक भेज दिया गया!", "Order submitted successfully!")
    val orderUpdatedSuccess: String
        get() = t("ऑर्डर अपडेट हो गया", "Order updated")
    val designSavedSuccess: String
        get() = t("डिज़ाइन सेव हो गया", "Design saved")
    val requiredFieldError: String
        get() = t("कृपया नाम और सही मोबाइल नंबर (कम से कम 8 अंक) भरें", "Please enter name and valid mobile number (min 8 digits)")
    val invalidSizeError: String
        get() = t("कृपया सही चौड़ाई और ऊंचाई भरें", "Please enter valid width and height")
}
