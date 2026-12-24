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
    const val HOURS_HI = "सोम - शनि: सुबह 9:00 से शाम 7:30 तक"
    const val HOURS_EN = "Mon - Sat: 9:00 AM - 7:30 PM"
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

data class PagedResult<T>(
    val items: List<T> = emptyList(),
    val hasMore: Boolean = false,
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
    val ratePerSqFt: Long = 0L,
    val rateUnit: String = RateUnit.SQFT.name,
    val materialGroup: String = MaterialGroup.IRON.name,
    val imageKey: String = "rolling_shutter",
    val photoBase64: String = "",
    val status: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: WeldingCategory get() = WeldingCategory.fromRaw(category)
    val rateUnitEnum: RateUnit get() = RateUnit.fromRaw(rateUnit)
    val materialGroupEnum: MaterialGroup get() = MaterialGroup.fromRaw(materialGroup)
    fun displayTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.HI && titleHi.isNotBlank()) titleHi else title.ifBlank { titleHi }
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
        if (lang == AppLanguage.HI && nameHi.isNotBlank()) nameHi else nameEn.ifBlank { nameHi }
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
    val deliveryDate: String = "",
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

fun calculateRunningFt(
    lengthFt: Long,
    lengthIn: Long,
    quantity: Long,
): Double {
    val len = lengthFt + (lengthIn.coerceIn(0L, 11L) / 12.0)
    val qty = quantity.coerceAtLeast(1L)
    val raw = len * qty
    return (raw * 10.0).roundToLong() / 10.0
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
