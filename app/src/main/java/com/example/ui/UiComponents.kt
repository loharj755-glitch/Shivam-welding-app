package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppLanguage
import com.example.data.OrderStatus
import com.example.data.PhotoCompressor
import com.example.data.ShopInfo
import com.example.data.ShopRateItem
import com.example.data.StockItem
import com.example.data.WeldingOrder
import com.example.data.WorkerProfile
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledFg
import com.example.ui.theme.StatusDoneBg
import com.example.ui.theme.StatusDoneFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusProgressBg
import com.example.ui.theme.StatusProgressFg
import com.example.ui.theme.StatusQuotedBg
import com.example.ui.theme.StatusQuotedFg
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.SteelSlate
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

@DrawableRes
fun drawableForImageKey(imageKey: String): Int = when (imageKey) {
    "rolling_shutter" -> R.drawable.img_rolling_shutter
    "iron_gate" -> R.drawable.img_iron_gate
    "grill_railing" -> R.drawable.img_grill_railing
    "workshop_hero" -> R.drawable.img_hero_workshop
    else -> R.drawable.img_rolling_shutter
}

fun formatInr(amount: Long): String {
    val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    return "₹${formatter.format(amount)}"
}

object ShopIntents {
    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Phone dialer unavailable: $clean", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val digits = phone.filter { it.isDigit() }
        val waNumber = if (digits.length == 10) "91$digits" else digits
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (waNumber.isNotBlank()) {
            Uri.parse("https://wa.me/$waNumber?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "WhatsApp not available", Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePhotoWithText(context: Context, imageUri: Uri, message: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(sendIntent, "Share via WhatsApp"))
        } catch (_: Exception) {
            openWhatsApp(context, ShopInfo.OWNER_PHONE_WA, message)
        }
    }

    fun buildOrderWhatsAppMessage(order: WeldingOrder, lang: AppLanguage): String {
        return if (lang == AppLanguage.HI) {
            buildString {
                appendLine("*${ShopInfo.SHOP_NAME_HI} - ऑर्डर विवरण*")
                appendLine("काम: ${order.designTitle} (${order.categoryEnum.labelHi})")
                appendLine("नाप: ${order.measurementFormatted()} × ${order.quantity} पीस (${order.areaSqFt} sq.ft.)")
                appendLine("मटेरियल: ${order.material} | ${order.gauge}")
                if (order.quotedPrice > 0) appendLine("तय रेट: ${formatInr(order.quotedPrice)}")
                if (order.advancePaid > 0) appendLine("एडवांस: ${formatInr(order.advancePaid)} | बाकी: ${formatInr(order.balanceDue)}")
                if (order.deliveryDate.isNotBlank()) appendLine("डिलीवरी तारीख: ${order.deliveryDate}")
                if (order.assignedWorkerName.isNotBlank()) appendLine("कारीगर: ${order.assignedWorkerName}")
                appendLine("स्थिति: ${order.statusEnum.labelHi}")
                if (order.ownerNote.isNotBlank()) appendLine("नोट: ${order.ownerNote}")
                appendLine("नाम: ${order.customerName} (${order.customerPhone})")
                if (order.address.isNotBlank()) appendLine("पता: ${order.address}")
                if (order.customerNotes.isNotBlank()) appendLine("विवरण: ${order.customerNotes}")
            }
        } else {
            buildString {
                appendLine("*${ShopInfo.SHOP_NAME_EN} - Order Summary*")
                appendLine("Item: ${order.designTitle} (${order.categoryEnum.labelEn})")
                appendLine("Size: ${order.measurementFormatted()} × ${order.quantity} pcs (${order.areaSqFt} sq.ft.)")
                appendLine("Material: ${order.material} | ${order.gauge}")
                if (order.quotedPrice > 0) appendLine("Quote: ${formatInr(order.quotedPrice)}")
                if (order.advancePaid > 0) appendLine("Advance: ${formatInr(order.advancePaid)} | Balance: ${formatInr(order.balanceDue)}")
                if (order.deliveryDate.isNotBlank()) appendLine("Delivery: ${order.deliveryDate}")
                if (order.assignedWorkerName.isNotBlank()) appendLine("Assigned: ${order.assignedWorkerName}")
                appendLine("Status: ${order.statusEnum.labelEn}")
                if (order.ownerNote.isNotBlank()) appendLine("Shop Note: ${order.ownerNote}")
                appendLine("Customer: ${order.customerName} (${order.customerPhone})")
                if (order.address.isNotBlank()) appendLine("Address: ${order.address}")
                if (order.customerNotes.isNotBlank()) appendLine("Notes: ${order.customerNotes}")
            }
        }
    }

    fun buildRateCardWhatsAppMessage(rates: List<ShopRateItem>, lang: AppLanguage): String = buildString {
        appendLine("*${if (lang == AppLanguage.HI) ShopInfo.SHOP_NAME_HI else ShopInfo.SHOP_NAME_EN} - लाइव रेट लिस्ट*")
        appendLine("${if (lang == AppLanguage.HI) "ओनर" else "Owner"}: ${ShopInfo.OWNER_NAME_HI} (${ShopInfo.OWNER_PHONE})")
        appendLine("----------------------")
        rates.forEach { r ->
            appendLine("• ${r.displayName(lang)}: ${formatInr(r.rate)}/${r.unitEnum.shortLabel}${if (r.spec.isNotBlank()) " (${r.spec})" else ""}")
        }
        appendLine("----------------------")
        appendLine(if (lang == AppLanguage.HI) "* अंतिम रेट नाप और गेज के अनुसार तय होगा।" else "* Final quote depends on exact site size & gauge.")
    }

    fun buildMandiListWhatsAppMessage(lowItems: List<StockItem>, lang: AppLanguage): String = buildString {
        appendLine("*${ShopInfo.SHOP_NAME_HI} - मंडी ऑर्डर लिस्ट*")
        lowItems.forEachIndexed { idx, s ->
            val need = (s.minQuantity * 2 - s.quantity).coerceAtLeast(1L)
            appendLine("${idx + 1}. ${s.displayName(lang)} — अभी: ${s.quantity} ${s.unitEnum.label(lang)} (लगभग $need मंगाना)")
        }
        appendLine("संपर्क: ${ShopInfo.OWNER_PHONE}")
    }

    fun buildLedgerReminderMessage(
        partyName: String,
        balance: Long,
        isReceivable: Boolean,
        lang: AppLanguage,
    ): String = if (isReceivable) {
        if (lang == AppLanguage.HI) {
            "नमस्ते $partyName जी,\n${ShopInfo.SHOP_NAME_HI} के खाते अनुसार आपका *${formatInr(balance)}* बाकी है। कृपया सुविधा अनुसार भुगतान कर दें।\nधन्यवाद — ${ShopInfo.OWNER_NAME_HI} (${ShopInfo.OWNER_PHONE})"
        } else {
            "Hello $partyName,\nAs per ${ShopInfo.SHOP_NAME_EN} ledger, your pending balance is *${formatInr(balance)}*. Please clear it at your convenience.\nThanks — ${ShopInfo.OWNER_NAME_EN} (${ShopInfo.OWNER_PHONE})"
        }
    } else {
        "नमस्ते $partyName जी, ${ShopInfo.SHOP_NAME_HI} खाता अपडेट: देय राशि *${formatInr(balance)}* (${ShopInfo.OWNER_PHONE})"
    }

    fun buildWorkerSalarySlip(
        worker: WorkerProfile,
        monthLabel: String,
        presentDays: Int,
        halfDays: Int,
        earned: Long,
        advances: Long,
        paid: Long,
        balance: Long,
    ): String = buildString {
        appendLine("*${ShopInfo.SHOP_NAME_HI} - कारीगर हिसाब ($monthLabel)*")
        appendLine("नाम: ${worker.name} (${worker.roleEnum.labelHi})")
        appendLine("दिहाड़ी: ${formatInr(worker.dailyWage)}/दिन")
        appendLine("हाज़िरी: $presentDays पूरे दिन, $halfDays आधे दिन")
        appendLine("कुल कमाई: ${formatInr(earned)}")
        appendLine("खर्ची/एडवांस: ${formatInr(advances)}")
        appendLine("सैलरी दी: ${formatInr(paid)}")
        appendLine("*बाकी हिसाब: ${formatInr(balance)}*")
    }
}

@Composable
fun DesignPhoto(
    photoBase64: String,
    imageKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val decodedBitmap = remember(photoBase64) {
        if (photoBase64.isNotBlank()) PhotoCompressor.decodeDataUrl(photoBase64) else null
    }
    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        WeldingImage(
            drawableRes = drawableForImageKey(imageKey),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}

@Composable
fun WeldingImage(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    val request = remember(context, drawableRes) {
        ImageRequest.Builder(context)
            .data(drawableRes)
            .crossfade(150)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        modifier = modifier,
        contentScale = contentScale,
    )
}

@Composable
fun StatusChip(status: OrderStatus, lang: AppLanguage, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> StatusPendingBg to StatusPendingFg
        OrderStatus.QUOTED -> StatusQuotedBg to StatusQuotedFg
        OrderStatus.IN_PROGRESS -> StatusProgressBg to StatusProgressFg
        OrderStatus.READY -> StatusReadyBg to StatusReadyFg
        OrderStatus.COMPLETED -> StatusDoneBg to StatusDoneFg
        OrderStatus.CANCELLED -> StatusCancelledBg to StatusCancelledFg
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = status.label(lang),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun OrderProgressStepper(status: OrderStatus, lang: AppLanguage, modifier: Modifier = Modifier) {
    if (status == OrderStatus.CANCELLED) return
    val steps = listOf(
        OrderStatus.PENDING,
        OrderStatus.QUOTED,
        OrderStatus.IN_PROGRESS,
        OrderStatus.READY,
        OrderStatus.COMPLETED,
    )
    val currentStep = status.stepIndex
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEachIndexed { idx, step ->
            val reached = idx <= currentStep
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                when {
                                    idx == 0 -> Color.Transparent
                                    idx <= currentStep -> ForgeAmber
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (reached) ForgeAmber else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = 2.dp,
                                color = if (reached) ForgeAmber else MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (idx < currentStep) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                when {
                                    idx == steps.lastIndex -> Color.Transparent
                                    idx < currentStep -> ForgeAmber
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = step.label(lang),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (idx == currentStep) FontWeight.Bold else FontWeight.Normal,
                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun OwnerQuickContactCard(strings: AppStrings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondary,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = Color(0xFFFFB074),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.ownerTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFD1AD),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.ownerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = ShopInfo.OWNER_PHONE,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD9E3EE),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = ForgeAmber,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { ShopIntents.dialPhone(context, ShopInfo.OWNER_PHONE) }
                        .testTag("call_owner_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = stringResource(R.string.cd_call_owner),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Surface(
                    color = WhatsAppGreen,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            ShopIntents.openWhatsApp(
                                context,
                                ShopInfo.OWNER_PHONE_WA,
                                "नमस्ते ${ShopInfo.OWNER_NAME_HI}, मुझे शिवम वेल्डिंग वर्क्स से काम के बारे में जानकारी चाहिए।",
                            )
                        }
                        .testTag("whatsapp_owner_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = stringResource(R.string.cd_whatsapp_owner),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    language: AppLanguage = AppLanguage.HI,
    onToggleLanguage: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = remember(language) { AppStrings(language) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(1200L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SteelSlate),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3.1f),
            ) {
                WeldingImage(
                    drawableRes = R.drawable.img_hero_workshop,
                    contentDescription = stringResource(R.string.cd_workshop_hero),
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x66121A22),
                                    Color(0x22121A22),
                                    SteelSlate,
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        color = Color(0xAA1E2A36),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onToggleLanguage() }
                            .testTag("auth_language_toggle"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        ) {
                            Text(
                                text = strings.langToggleLabel,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 24.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CircleShape,
                    color = ForgeAmber,
                    modifier = Modifier.size(64.dp),
                    shadowElevation = 6.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Hardware,
                            contentDescription = stringResource(R.string.cd_app_logo),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = ForgeAmber,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = strings.ownerAppTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.shopName,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${strings.ownerName} • ${ShopInfo.OWNER_PHONE}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFFC89E),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0x28FFFFFF),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = strings.welcomeTagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE7ECF2),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.welcomeDesc,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFBDC9D6),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(26.dp))

                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                isLoading = false
                            },
                        )
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForgeAmber,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 15.dp, horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(strings.signingIn, style = MaterialTheme.typography.titleMedium)
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.signInWithGoogle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = StatusCancelledBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = StatusCancelledFg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = strings.quickCallNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9FB0C2),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { ShopIntents.dialPhone(context, ShopInfo.OWNER_PHONE) },
                        border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_call_button"),
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.callNow)
                    }
                    Button(
                        onClick = {
                            ShopIntents.openWhatsApp(
                                context,
                                ShopInfo.OWNER_PHONE_WA,
                                "नमस्ते ${ShopInfo.OWNER_NAME_HI}, मुझे शिवम वेल्डिंग वर्क्स से काम के बारे में पूछना है।",
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_whatsapp_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.whatsapp)
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}
