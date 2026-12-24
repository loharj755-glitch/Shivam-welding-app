package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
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

enum class WeldingCategory(
    val labelEn: String,
    val labelHi: String,
    val defaultImageKey: String,
    val typicalRate: Long,
) {
    SHUTTER("Rolling Shutter", "रोलिंग शटर", "rolling_shutter", 165L),
    GATE("Main Gate", "मेन गेट", "iron_gate", 220L),
    GRILL("Window Grill", "खिड़की ग्रिल", "grill_railing", 145L),
    RAILING("Balcony Railing", "बालकनी रेलिंग", "grill_railing", 260L),
    SHED("Tin Shed", "टिन शेड", "workshop_hero", 110L),
    DOOR("Steel Door", "लोहे का दरवाज़ा", "iron_gate", 195L),
    CUSTOM("Custom Work", "कस्टम काम", "workshop_hero", 150L);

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
    val imageKey: String = "rolling_shutter",
    val status: String = DesignStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: WeldingCategory get() = WeldingCategory.fromRaw(category)
    val statusEnum: DesignStatus get() = DesignStatus.fromRaw(status)
    fun displayTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.HI && titleHi.isNotBlank()) titleHi else title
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
    val status: String = OrderStatus.PENDING.name,
    val hasReferencePhoto: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: WeldingCategory get() = WeldingCategory.fromRaw(category)
    val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val balanceDue: Long get() = (quotedPrice - advancePaid).coerceAtLeast(0L)

    fun measurementFormatted(): String {
        val w = if (widthIn > 0) "${widthFt}' ${widthIn}\"" else "${widthFt}'"
        val h = if (heightIn > 0) "${heightFt}' ${heightIn}\"" else "${heightFt}'"
        return "$w × $h"
    }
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

val MATERIAL_OPTIONS = listOf(
    "Galvanized Iron (GI)",
    "Mild Steel (MS)",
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
    "Solid Bar 12mm",
)

val IMAGE_KEY_OPTIONS = listOf(
    "rolling_shutter" to "Shutter Photo",
    "iron_gate" to "Gate Photo",
    "grill_railing" to "Grill / Railing Photo",
    "workshop_hero" to "Workshop / Shed Photo",
)

object StarterCatalog {
    val designs: List<DesignItem> = listOf(
        DesignItem(
            id = "starter_shutter_heavy",
            ownerId = "starter",
            title = "Heavy GI Rolling Shutter",
            titleHi = "हैवी जीआई रोलिंग शटर",
            category = WeldingCategory.SHUTTER.name,
            description = "Interlocking galvanized steel slats with double lock ring, smooth grease spring box, and anti-rust primer finish. Ideal for shops and godowns.",
            material = "Galvanized Iron (GI)",
            gauge = "18 Gauge (Standard)",
            ratePerSqFt = 165L,
            imageKey = "rolling_shutter",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_shutter_motor",
            ownerId = "starter",
            title = "Gear / Motorized Rolling Shutter",
            titleHi = "गियर / मोटर रोलिंग शटर",
            category = WeldingCategory.SHUTTER.name,
            description = "Heavy 16-gauge shop shutter compatible with side motor or chain pulley gear system. Extra-strong side guide channels included.",
            material = "Galvanized Iron (GI)",
            gauge = "16 Gauge (Heavy)",
            ratePerSqFt = 215L,
            imageKey = "rolling_shutter",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_gate_cnc",
            ownerId = "starter",
            title = "Modern CNC Laser Main Gate",
            titleHi = "मॉडर्न CNC मेन गेट",
            category = WeldingCategory.GATE.name,
            description = "Matte black double-leaf entrance gate featuring laser-cut geometric panels, brushed steel center strips, and bronze accent highlights.",
            material = "Mild Steel (MS)",
            gauge = "Square Pipe 2\"",
            ratePerSqFt = 240L,
            imageKey = "iron_gate",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_gate_sliding",
            ownerId = "starter",
            title = "Heavy Iron Sliding Compound Gate",
            titleHi = "स्लाइडिंग लोहे का गेट",
            category = WeldingCategory.GATE.name,
            description = "Smooth roller-track compound gate built with heavy square pipe frame, rust-proof epoxy primer, and strong latch bolt.",
            material = "Mild Steel (MS)",
            gauge = "Square Pipe 2\"",
            ratePerSqFt = 195L,
            imageKey = "iron_gate",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_grill_window",
            ownerId = "starter",
            title = "Modern Geometric Window Grill",
            titleHi = "मॉडर्न खिड़की सेफ्टी ग्रिल",
            category = WeldingCategory.GRILL.name,
            description = "Clean horizontal steel bars with SS accent strips for maximum airflow, sunlight, and home safety. Custom sizes made to order.",
            material = "Mild Steel (MS)",
            gauge = "Solid Bar 12mm",
            ratePerSqFt = 145L,
            imageKey = "grill_railing",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_railing_ss",
            ownerId = "starter",
            title = "SS & Iron Balcony Railing",
            titleHi = "स्टील व लोहे की बालकनी रेलिंग",
            category = WeldingCategory.RAILING.name,
            description = "Contemporary brushed stainless steel handrail paired with matte-black geometric wrought-iron panels for stairs and balconies.",
            material = "Stainless Steel 304 (SS)",
            gauge = "Square Pipe 1.5\"",
            ratePerSqFt = 285L,
            imageKey = "grill_railing",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_shed_roof",
            ownerId = "starter",
            title = "Heavy Truss Tin Shed Roof",
            titleHi = "मजबूत टिन शेड व छत",
            category = WeldingCategory.SHED.name,
            description = "Weatherproof color-coated profile sheet roofing over welded angle-truss frame for parking, rooftop, warehouse, or shop frontage.",
            material = "Color-Coated Sheet",
            gauge = "16 Gauge (Heavy)",
            ratePerSqFt = 115L,
            imageKey = "workshop_hero",
            status = DesignStatus.PUBLISHED.name,
        ),
        DesignItem(
            id = "starter_door_steel",
            ownerId = "starter",
            title = "Security Steel Safety Door",
            titleHi = "मजबूत सेफ्टी लोहे का दरवाज़ा",
            category = WeldingCategory.DOOR.name,
            description = "Welded heavy-frame steel door with decorative panel work, tower bolts, and concealed hinge pins for main or back entry.",
            material = "Mild Steel (MS)",
            gauge = "18 Gauge (Standard)",
            ratePerSqFt = 195L,
            imageKey = "iron_gate",
            status = DesignStatus.PUBLISHED.name,
        ),
    )
}
