package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

object ShopInfo {
    const val SHOP_NAME_EN = "Shivam Welding Works"
    const val SHOP_NAME_HI = "शिवम वेल्डिंग वर्क्स"
    const val OWNER_NAME_EN = "Laxmi Lal ji Lohar"
    const val OWNER_NAME_HI = "लक्ष्मी लाल जी लोहार"
    const val OWNER_PHONE = "9982311911"
    const val OWNER_PHONE_WA = "919982311911"
    const val OWNER_ADMIN_EMAIL = "loharj755@gmail.com"
}

enum class AppLanguage {
    HI,
    EN;

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: HI
    }
}

enum class MaterialGroup(val labelEn: String, val labelHi: String) {
    IRON("Iron (MS / GI)", "लोहा (MS/GI)"),
    STEEL("Stainless Steel (SS)", "स्टील (SS)");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): MaterialGroup =
            entries.firstOrNull { it.name == raw } ?: IRON
    }
}

enum class RateUnit(val labelEn: String, val labelHi: String, val shortLabel: String) {
    SQFT("Per Sq.Ft.", "प्रति वर्ग फुट", "sq.ft"),
    RFT("Per Rft.", "प्रति रनिंग फुट", "rft"),
    KG("Per Kg", "प्रति किलो", "kg"),
    PCS("Per Piece", "प्रति पीस", "pcs");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): RateUnit =
            entries.firstOrNull { it.name == raw } ?: SQFT
    }
}

enum class WeldingCategory(
    val labelEn: String,
    val labelHi: String,
    val defaultImageKey: String,
    val typicalRate: Long,
    val materialGroup: MaterialGroup = MaterialGroup.IRON,
    val defaultUnit: RateUnit = RateUnit.SQFT,
) {
    SHUTTER("Rolling Shutter", "रोलिंग शटर", "rolling_shutter", 175L, MaterialGroup.IRON, RateUnit.SQFT),
    GATE("Main Gate", "मेन गेट", "iron_gate", 220L, MaterialGroup.IRON, RateUnit.SQFT),
    WINDOW("Window / Frame", "खिड़की / चौखट", "grill_railing", 155L, MaterialGroup.IRON, RateUnit.SQFT),
    GRILL("Window Grill", "खिड़की ग्रिल", "grill_railing", 145L, MaterialGroup.IRON, RateUnit.SQFT),
    RAILING("Iron Railing", "लोहे की रेलिंग", "grill_railing", 240L, MaterialGroup.IRON, RateUnit.RFT),
    SS_RAILING("SS Railing", "स्टील रेलिंग (SS)", "grill_railing", 650L, MaterialGroup.STEEL, RateUnit.RFT),
    SS_GRILL("SS Window/Grill", "स्टील खिड़की/ग्रिल", "grill_railing", 580L, MaterialGroup.STEEL, RateUnit.SQFT),
    SHED("Tin Shed", "टिन शेड", "workshop_hero", 115L, MaterialGroup.IRON, RateUnit.SQFT),
    DOOR("Steel Door", "लोहे का दरवाज़ा", "iron_gate", 195L, MaterialGroup.IRON, RateUnit.SQFT),
    CUSTOM("Pipe/Angle Work", "पाइप/एंगल/पत्ती काम", "workshop_hero", 115L, MaterialGroup.IRON, RateUnit.KG);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): WeldingCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class OrderStatus(val labelEn: String, val labelHi: String, val stepIndex: Int) {
    PENDING("Pending", "पेंडिंग", 0),
    QUOTED("Quoted", "रेट तय", 1),
    IN_PROGRESS("In Work", "काम चालू", 2),
    READY("Ready", "तैयार", 3),
    COMPLETED("Delivered", "पूरा हुआ", 4),
    CANCELLED("Cancelled", "कैंसल", -1);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class DesignStatus(val labelEn: String, val labelHi: String) {
    PUBLISHED("Visible", "कस्टमर को दिख रहा"),
    HIDDEN("Hidden", "छिपा हुआ");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): DesignStatus =
            entries.firstOrNull { it.name == raw } ?: PUBLISHED
    }
}

enum class LedgerPartyType(val labelEn: String, val labelHi: String) {
    CUSTOMER("Customer", "ग्राहक"),
    SUPPLIER("Supplier", "सप्लायर / मंडी"),
    EXPENSE("Shop Expense", "दुकान खर्च");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): LedgerPartyType =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class LedgerEntryType(val labelEn: String, val labelHi: String) {
    RECEIVE_DUE("Bill / Due to Receive", "लेना है (उधार)"),
    RECEIVED("Payment Received", "पैसे मिले"),
    PAY_DUE("Bill / Due to Pay", "देना है (बाकी)"),
    PAID("Payment Paid", "पैसे दिए");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): LedgerEntryType =
            entries.firstOrNull { it.name == raw } ?: RECEIVE_DUE
    }
}

enum class StockCategory(val labelEn: String, val labelHi: String) {
    IRON("Iron (MS)", "लोहा (पाइप/एंगल/पत्ती)"),
    STEEL("Steel (SS)", "स्टील (SS 202/304)"),
    SHUTTER_PARTS("Shutter Parts", "शटर सामान"),
    CONSUMABLE("Consumables", "वेल्डिंग/कटर"),
    PAINT("Paint / Primer", "पेंट / प्राइमर");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): StockCategory =
            entries.firstOrNull { it.name == raw } ?: IRON
    }
}

enum class StockUnit(val labelEn: String, val labelHi: String) {
    KG("kg", "किलो"),
    PCS("pcs", "पीस"),
    FT("ft", "फुट"),
    BOX("box", "डिब्बा"),
    LTR("ltr", "लीटर"),
    BUNDLE("bundle", "बंडल");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): StockUnit =
            entries.firstOrNull { it.name == raw } ?: PCS
    }
}

enum class WorkerRole(val labelEn: String, val labelHi: String) {
    MASTER("Master Karigar", "मास्टर कारीगर"),
    WELDER("Welder", "वेल्डर"),
    FITTER("Fitter", "फ़िटर"),
    HELPER("Helper", "हेल्पर");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): WorkerRole =
            entries.firstOrNull { it.name == raw } ?: WELDER
    }
}

enum class WorkerEntryType(val labelEn: String, val labelHi: String, val shortCode: String) {
    PRESENT("Present", "हाज़िर", "P"),
    HALF_DAY("Half Day", "आधा दिन", "H"),
    ABSENT("Absent", "ग़ैरहाज़िर", "A"),
    ADVANCE("Advance (Kharchi)", "खर्ची / एडवांस", "₹"),
    PAYMENT("Salary Paid", "सैलरी दी", "✓");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): WorkerEntryType =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val phone: String = "",
    val address: String = "",
    val preferredLanguage: String = AppLanguage.HI.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DesignItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val titleHi: String = "",
    val category: String = WeldingCategory.SHUTTER.name,
    val description: String = "",
    val material: String = "Galvanized Iron (GI)",
    val gauge: String = "18 Gauge",
    val ratePerSqFt: Long = 165L,
    val rateUnit: String = RateUnit.SQFT.name,
    val materialGroup: String = MaterialGroup.IRON.name,
    val imageKey: String = "rolling_shutter",
    val photoBase64: String = "",
    val status: String = DesignStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: WeldingCategory get() = WeldingCategory.fromRaw(category)
    val statusEnum: DesignStatus get() = DesignStatus.fromRaw(status)
    val rateUnitEnum: RateUnit get() = RateUnit.fromRaw(rateUnit)
    val materialGroupEnum: MaterialGroup get() = MaterialGroup.fromRaw(materialGroup)
    fun displayTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.HI && titleHi.isNotBlank()) titleHi else title
}

@Keep
@IgnoreExtraProperties
data class ShopRateItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nameEn: String = "",
    val nameHi: String = "",
    val category: String = WeldingCategory.GATE.name,
    val materialGroup: String = MaterialGroup.IRON.name,
    val spec: String = "",
    val unit: String = RateUnit.SQFT.name,
    val rate: Long = 0L,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: WeldingCategory get() = WeldingCategory.fromRaw(category)
    val materialGroupEnum: MaterialGroup get() = MaterialGroup.fromRaw(materialGroup)
    val unitEnum: RateUnit get() = RateUnit.fromRaw(unit)
    fun displayName(lang: AppLanguage): String =
        if (lang == AppLanguage.HI && nameHi.isNotBlank()) nameHi else nameEn
}

@Keep
@IgnoreExtraProperties
data class WeldingOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val address: String = "",
    val category: String = WeldingCategory.SHUTTER.name,
    val designId: String = "",
    val designTitle: String = "",
    val imageKey: String = "rolling_shutter",
    val widthFt: Long = 0L,
    val widthIn: Long = 0L,
    val heightFt: Long = 0L,
    val heightIn: Long = 0L,
    val quantity: Long = 1L,
    val areaSqFt: Double = 0.0,
    val material: String = "Galvanized Iron (GI)",
    val gauge: String = "18 Gauge",
    val customerNotes: String = "",
    val ownerNote: String = "",
    val quotedPrice: Long = 0L,
    val advancePaid: Long = 0L,
    val estimatedDays: Long = 0L,
    val materialCost: Long = 0L,
    val laborCost: Long = 0L,
    val deliveryDate: String = "",
    val assignedWorkerId: String = "",
    val assignedWorkerName: String = "",
    val rateUnit: String = RateUnit.SQFT.name,
    val status: String = OrderStatus.PENDING.name,
    val hasReferencePhoto: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: WeldingCategory get() = WeldingCategory.fromRaw(category)
    val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val rateUnitEnum: RateUnit get() = RateUnit.fromRaw(rateUnit)
    val balanceDue: Long get() = (quotedPrice - advancePaid).coerceAtLeast(0L)
    val totalCost: Long get() = materialCost + laborCost
    val estimatedProfit: Long get() = quotedPrice - totalCost

    fun measurementFormatted(): String {
        val w = if (widthIn > 0) "${widthFt}' ${widthIn}\"" else "${widthFt}'"
        val h = if (heightIn > 0) "${heightFt}' ${heightIn}\"" else "${heightFt}'"
        return "$w × $h"
    }
}

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val partyName: String = "",
    val partyPhone: String = "",
    val partyType: String = LedgerPartyType.CUSTOMER.name,
    val entryType: String = LedgerEntryType.RECEIVE_DUE.name,
    val amount: Long = 0L,
    val note: String = "",
    val linkedOrderId: String = "",
    val dateIso: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val partyTypeEnum: LedgerPartyType get() = LedgerPartyType.fromRaw(partyType)
    val entryTypeEnum: LedgerEntryType get() = LedgerEntryType.fromRaw(entryType)
}

@Keep
@IgnoreExtraProperties
data class StockItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nameEn: String = "",
    val nameHi: String = "",
    val category: String = StockCategory.IRON.name,
    val unit: String = StockUnit.PCS.name,
    val quantity: Long = 0L,
    val minQuantity: Long = 5L,
    val lastRate: Long = 0L,
    val supplierNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: StockCategory get() = StockCategory.fromRaw(category)
    val unitEnum: StockUnit get() = StockUnit.fromRaw(unit)
    val isLowStock: Boolean get() = quantity <= minQuantity
    fun displayName(lang: AppLanguage): String =
        if (lang == AppLanguage.HI && nameHi.isNotBlank()) nameHi else nameEn
}

@Keep
@IgnoreExtraProperties
data class WorkerProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val phone: String = "",
    val role: String = WorkerRole.WELDER.name,
    val dailyWage: Long = 500L,
    val email: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: WorkerRole get() = WorkerRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class WorkerEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val monthKey: String = "",
    val dateIso: String = "",
    val entryType: String = WorkerEntryType.PRESENT.name,
    val amount: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val entryTypeEnum: WorkerEntryType get() = WorkerEntryType.fromRaw(entryType)
}

fun calculateAreaSqFt(
    widthFt: Long,
    widthIn: Long,
    heightFt: Long,
    heightIn: Long,
    quantity: Long,
): Double {
    val w = widthFt + (widthIn.coerceIn(0L, 11L) / 12.0)
    val h = heightFt + (heightIn.coerceIn(0L, 11L) / 12.0)
    val qty = quantity.coerceAtLeast(1L)
    val raw = w * h * qty
    return (raw * 10.0).roundToLong() / 10.0
}

fun dateIsoToday(): String {
    val cal = Calendar.getInstance()
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
}

fun monthKeyToday(): String = dateIsoToday().take(7)

fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
    val parts = monthKey.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val cal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        add(Calendar.MONTH, deltaMonths)
    }
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun formatMonthLabel(monthKey: String, lang: AppLanguage): String {
    val parts = monthKey.split("-")
    val year = parts.getOrNull(0) ?: ""
    val monthIdx = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
    val monthsHi = listOf("जन", "फ़र", "मार्च", "अप्रै", "मई", "जून", "जुला", "अग", "सित", "अक्टू", "नव", "दिस")
    val monthsEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val name = if (lang == AppLanguage.HI) monthsHi[monthIdx] else monthsEn[monthIdx]
    return "$name $year"
}

val MATERIAL_OPTIONS = listOf(
    "Galvanized Iron (GI)",
    "Mild Steel (MS)",
    "MS Pipe / Angle / Patti",
    "Stainless Steel 304 (SS)",
    "Stainless Steel 202 (SS)",
    "Wrought Iron",
    "Color-Coated Sheet",
)

val GAUGE_OPTIONS = listOf(
    "16 Gauge (Heavy)",
    "18 Gauge (Standard)",
    "20 Gauge (Light)",
    "Square Pipe 1.5\"",
    "Square Pipe 2\"",
    "Angle 40×40×5mm",
    "Flat Patti 25×5mm",
    "Solid Bar 12mm",
)

val IMAGE_KEY_OPTIONS = listOf(
    "rolling_shutter" to "Shutter",
    "iron_gate" to "Gate",
    "grill_railing" to "Grill / SS",
    "workshop_hero" to "Shed / Shop",
)

object StarterCatalog {
    val designs: List<DesignItem> = listOf(
        DesignItem(
            id = "starter_shutter_heavy",
            ownerId = "starter",
            title = "Heavy GI Rolling Shutter",
            titleHi = "हैवी जीआई रोलिंग शटर",
            category = WeldingCategory.SHUTTER.name,
            description = "Interlocking galvanized steel slats with double lock ring, smooth grease spring box, and anti-rust primer finish.",
            material = "Galvanized Iron (GI)",
            gauge = "18 Gauge (Standard)",
            ratePerSqFt = 175L,
            rateUnit = RateUnit.SQFT.name,
            materialGroup = MaterialGroup.IRON.name,
            imageKey = "rolling_shutter",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_shutter_motor",
            ownerId = "starter",
            title = "Gear / Motorized Rolling Shutter",
            titleHi = "गियर / मोटर रोलिंग शटर",
            category = WeldingCategory.SHUTTER.name,
            description = "Heavy 16-gauge shop shutter compatible with side motor or chain pulley gear system.",
            material = "Galvanized Iron (GI)",
            gauge = "16 Gauge (Heavy)",
            ratePerSqFt = 225L,
            rateUnit = RateUnit.SQFT.name,
            materialGroup = MaterialGroup.IRON.name,
            imageKey = "rolling_shutter",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_gate_cnc",
            ownerId = "starter",
            title = "Modern CNC Laser Main Gate",
            titleHi = "मॉडर्न CNC मेन गेट",
            category = WeldingCategory.GATE.name,
            description = "Matte black double-leaf entrance gate featuring laser-cut panels, pipe frame, and bronze highlights.",
            material = "Mild Steel (MS)",
            gauge = "Square Pipe 2\"",
            ratePerSqFt = 240L,
            rateUnit = RateUnit.SQFT.name,
            materialGroup = MaterialGroup.IRON.name,
            imageKey = "iron_gate",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_window_grill",
            ownerId = "starter",
            title = "MS Angle Window & Safety Grill",
            titleHi = "लोहे की खिड़की व सेफ्टी ग्रिल",
            category = WeldingCategory.GRILL.name,
            description = "Strong angle frame window fitted with solid bar/patti safety grill for homes and shops.",
            material = "MS Pipe / Angle / Patti",
            gauge = "Angle 40×40×5mm",
            ratePerSqFt = 145L,
            rateUnit = RateUnit.SQFT.name,
            materialGroup = MaterialGroup.IRON.name,
            imageKey = "grill_railing",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_ss_railing",
            ownerId = "starter",
            title = "SS 304 Mirror Balcony Railing",
            titleHi = "SS 304 स्टील बालकनी रेलिंग",
            category = WeldingCategory.SS_RAILING.name,
            description = "Rust-free SS 304 round pipe handrail with sleek horizontal rods for balcony and staircase.",
            material = "Stainless Steel 304 (SS)",
            gauge = "Square Pipe 1.5\"",
            ratePerSqFt = 650L,
            rateUnit = RateUnit.RFT.name,
            materialGroup = MaterialGroup.STEEL.name,
            imageKey = "grill_railing",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_ss_grill",
            ownerId = "starter",
            title = "SS 202 Window Grill",
            titleHi = "SS 202 स्टील खिड़की ग्रिल",
            category = WeldingCategory.SS_GRILL.name,
            description = "Low-maintenance bright stainless steel grill for modern residential windows.",
            material = "Stainless Steel 202 (SS)",
            gauge = "18 Gauge (Standard)",
            ratePerSqFt = 540L,
            rateUnit = RateUnit.SQFT.name,
            materialGroup = MaterialGroup.STEEL.name,
            imageKey = "grill_railing",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_shed_roof",
            ownerId = "starter",
            title = "Heavy Truss Tin Shed",
            titleHi = "मज़बूत टिन शेड व ट्रस",
            category = WeldingCategory.SHED.name,
            description = "Weatherproof profile sheet roofing over welded MS angle-pipe truss frame.",
            material = "Color-Coated Sheet",
            gauge = "Angle 40×40×5mm",
            ratePerSqFt = 115L,
            rateUnit = RateUnit.SQFT.name,
            materialGroup = MaterialGroup.IRON.name,
            imageKey = "workshop_hero",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_door_steel",
            ownerId = "starter",
            title = "Heavy Steel Door & Frame",
            titleHi = "लोहे का दरवाज़ा व चौखट",
            category = WeldingCategory.DOOR.name,
            description = "Heavy-frame welded iron door with lock box, tower bolts, and primer coat.",
            material = "Mild Steel (MS)",
            gauge = "18 Gauge (Standard)",
            ratePerSqFt = 195L,
            rateUnit = RateUnit.SQFT.name,
            materialGroup = MaterialGroup.IRON.name,
            imageKey = "iron_gate",
            status = DesignStatus.PUBLISHED.name,
        ),
    )

    val rates: List<ShopRateItem> = listOf(
        ShopRateItem("rate_shutter_gi", "starter", "GI Rolling Shutter (Manual)", "GI रोलिंग शटर (सादा)", WeldingCategory.SHUTTER.name, MaterialGroup.IRON.name, "18G Slat + Spring", RateUnit.SQFT.name, 175L, 1L),
        ShopRateItem("rate_shutter_gear", "starter", "Gear / Motor Shutter", "गियर / मोटर शटर", WeldingCategory.SHUTTER.name, MaterialGroup.IRON.name, "16G Heavy Channel", RateUnit.SQFT.name, 225L, 2L),
        ShopRateItem("rate_ms_gate_kg", "starter", "MS Pipe / Angle Main Gate", "लोहा पाइप / एंगल मेन गेट", WeldingCategory.GATE.name, MaterialGroup.IRON.name, "With Primer & Fitting", RateUnit.KG.name, 115L, 3L),
        ShopRateItem("rate_ms_grill_kg", "starter", "MS Window Grill & Patti", "खिड़की ग्रिल / पत्ती काम", WeldingCategory.GRILL.name, MaterialGroup.IRON.name, "12mm Bar / Flat Patti", RateUnit.KG.name, 110L, 4L),
        ShopRateItem("rate_ms_window", "starter", "Iron Window / Chaukhat", "लोहे की खिड़की / चौखट", WeldingCategory.WINDOW.name, MaterialGroup.IRON.name, "Angle Frame", RateUnit.SQFT.name, 155L, 5L),
        ShopRateItem("rate_iron_railing", "starter", "Iron Balcony Railing", "लोहे की बालकनी रेलिंग", WeldingCategory.RAILING.name, MaterialGroup.IRON.name, "MS Pipe Design", RateUnit.RFT.name, 240L, 6L),
        ShopRateItem("rate_tin_shed", "starter", "Tin Shed Roofing", "टिन शेड व ट्रस", WeldingCategory.SHED.name, MaterialGroup.IRON.name, "Profile Sheet + Frame", RateUnit.SQFT.name, 115L, 7L),
        ShopRateItem("rate_ss304_railing", "starter", "SS 304 Balcony/Stair Railing", "SS 304 स्टील रेलिंग", WeldingCategory.SS_RAILING.name, MaterialGroup.STEEL.name, "Rust-Free 304 Grade", RateUnit.RFT.name, 650L, 8L),
        ShopRateItem("rate_ss202_railing", "starter", "SS 202 Railing", "SS 202 स्टील रेलिंग", WeldingCategory.SS_RAILING.name, MaterialGroup.STEEL.name, "202 Grade Indoor", RateUnit.RFT.name, 480L, 9L),
        ShopRateItem("rate_ss_grill", "starter", "SS Window Grill", "स्टील खिड़की ग्रिल", WeldingCategory.SS_GRILL.name, MaterialGroup.STEEL.name, "SS 202/304 Pipe", RateUnit.SQFT.name, 540L, 10L),
        ShopRateItem("rate_ms_custom_kg", "starter", "Custom Pipe/Angle/Patti Work", "कस्टम पाइप/एंगल/पत्ती काम", WeldingCategory.CUSTOM.name, MaterialGroup.IRON.name, "Fabrication + Welding", RateUnit.KG.name, 112L, 11L),
    )

    val stockItems: List<StockItem> = listOf(
        StockItem("stk_ms_pipe_15", "starter", "MS Square Pipe 1.5\"", "MS चौकोर पाइप 1.5\"", StockCategory.IRON.name, StockUnit.PCS.name, 12L, 5L, 540L, "20ft length"),
        StockItem("stk_ms_angle_40", "starter", "MS Angle 40x40x5mm", "MS एंगल 40x40", StockCategory.IRON.name, StockUnit.PCS.name, 8L, 5L, 620L, "20ft length"),
        StockItem("stk_ms_patti_25", "starter", "Flat Patti 25x5mm", "पत्ती 25x5mm", StockCategory.IRON.name, StockUnit.KG.name, 65L, 25L, 74L, "Local iron mandi"),
        StockItem("stk_ss304_pipe", "starter", "SS 304 Round Pipe 2\"", "SS 304 गोल पाइप 2\"", StockCategory.STEEL.name, StockUnit.PCS.name, 6L, 4L, 1450L, "20ft polish pipe"),
        StockItem("stk_ss202_pipe", "starter", "SS 202 Pipe 1\"", "SS 202 पाइप 1\"", StockCategory.STEEL.name, StockUnit.PCS.name, 10L, 5L, 680L, "Balcony / grill"),
        StockItem("stk_shutter_slat", "starter", "GI Shutter Slat 18G", "GI शटर पट्टी 18G", StockCategory.SHUTTER_PARTS.name, StockUnit.BUNDLE.name, 3L, 2L, 2600L, "Interlocking strip"),
        StockItem("stk_shutter_spring", "starter", "Shutter Spring & Lock Set", "शटर स्प्रिंग व लॉक सेट", StockCategory.SHUTTER_PARTS.name, StockUnit.PCS.name, 4L, 2L, 950L, "Double ring lock"),
        StockItem("stk_welding_rod", "starter", "Welding Electrodes (Box)", "वेल्डिंग रॉड डिब्बा", StockCategory.CONSUMABLE.name, StockUnit.BOX.name, 3L, 2L, 420L, "10G / 12G MS"),
        StockItem("stk_cut_wheel", "starter", "Cutting & Grinding Wheel", "कटिंग / ग्राइंडिंग व्हील", StockCategory.CONSUMABLE.name, StockUnit.BOX.name, 2L, 2L, 550L, "4-inch / 14-inch"),
        StockItem("stk_red_oxide", "starter", "Red Oxide Primer (4L)", "रेड ऑक्साइड प्राइमर", StockCategory.PAINT.name, StockUnit.LTR.name, 6L, 4L, 240L, "Anti-rust coat"),
    )
}
