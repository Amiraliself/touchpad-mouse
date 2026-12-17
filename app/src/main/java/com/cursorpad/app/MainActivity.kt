package com.cursorpad.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------- زبان ----------

val LocalLang = compositionLocalOf { "fa" }

@Composable
fun tr(fa: String, en: String): String = if (LocalLang.current == "en") en else fa

// ---------- فونت ----------

private val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold)
)

private fun appTypography(): Typography {
    val d = Typography()
    return d.copy(
        titleLarge = d.titleLarge.copy(fontFamily = Vazir),
        titleMedium = d.titleMedium.copy(fontFamily = Vazir),
        headlineSmall = d.headlineSmall.copy(fontFamily = Vazir),
        bodyLarge = d.bodyLarge.copy(fontFamily = Vazir),
        bodyMedium = d.bodyMedium.copy(fontFamily = Vazir),
        labelLarge = d.labelLarge.copy(fontFamily = Vazir)
    )
}

// ---------- رنگ‌ها ----------

class Pal(
    val dark: Boolean,
    val page: Color,
    val card: Color,
    val ink: Color,
    val mute: Color,
    val hair: Color,
    val seg: Color,
    val soft: Color
)

private val LightPal = Pal(
    false, Color(0xFFF2F2F7), Color.White, Color(0xFF1C1C1E),
    Color(0xFF8E8E93), Color(0xFFE5E5EA), Color(0xFFEFEFF4), Color(0xFF9A9AA2)
)
private val DarkPal = Pal(
    true, Color(0xFF000000), Color(0xFF1C1C1E), Color(0xFFFFFFFF),
    Color(0xFF98989F), Color(0xFF38383A), Color(0xFF2C2C2E), Color(0xFF8E8E96)
)

val LocalPal = compositionLocalOf { LightPal }

private val Blue = Color(0xFF007AFF)
private val Green = Color(0xFF34C759)
private val Orange = Color(0xFFFF9500)
private val Red = Color(0xFFFF3B30)
private val Teal = Color(0xFF30B0C7)
private val Pink = Color(0xFFFF2D55)
private val Indigo = Color(0xFF5856D6)
private val Yellow = Color(0xFFFFB800)

private val PALETTE: List<Int> = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFF9CA3AF, 0xFFEF4444, 0xFFF97316, 0xFFF59E0B, 0xFFFACC15,
    0xFF84CC16, 0xFF22C55E, 0xFF10B981, 0xFF14B8A6, 0xFF06B6D4, 0xFF0EA5E9, 0xFF3B82F6,
    0xFF6366F1, 0xFF8B5CF6, 0xFFA855F7, 0xFFEC4899, 0xFFF43F5E, 0xFF92400E
).map { it.toInt() }

// ---------- کمکی‌ها ----------

private const val CHANNEL_ID = "@Support_iran_Studio"
private const val SUPPORT_MAIL = "SupportiranStudio@gmail.com"
private const val RUBIKA_URL = "https://rubika.ir/Support_iran_Studio"
private const val VIBE_URL = "https://vibegram.chat/Support_iran_Studio"

private fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

private fun copyText(ctx: Context, text: String, msg: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("text", text))
    toast(ctx, msg)
}

private fun openIntent(ctx: Context, i: Intent, fail: String) {
    try {
        ctx.startActivity(i)
    } catch (e: Exception) {
        toast(ctx, fail)
    }
}

private fun openUrl(ctx: Context, url: String, fail: String) {
    openIntent(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)), fail)
}

private fun openBazaar(ctx: Context, action: String, uri: String, fail: String) {
    openIntent(ctx, Intent(action, Uri.parse(uri)).setPackage("com.farsitel.bazaar"), fail)
}

private fun hsvOf(c: Int): FloatArray {
    val a = FloatArray(3)
    android.graphics.Color.colorToHSV(c, a)
    return a
}

/** فشرده شدن نرم هنگام لمس */
fun Modifier.bounce(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, tween(110), label = "bounce")
    this
        .graphicsLayer {
            scaleX = s
            scaleY = s
        }
        .clickable(interactionSource = src, indication = null) { onClick() }
}

// ---------- آیکون‌های تصویری ----------

private fun DrawScope.icon(kind: String, c: Color, s: Float) {
    val st = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun ln(x1: Float, y1: Float, x2: Float, y2: Float) {
        drawLine(c, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), 2f * s, StrokeCap.Round)
    }
    fun poly(vararg v: Float) {
        val p = Path()
        p.moveTo(v[0] * s, v[1] * s)
        var i = 2
        while (i < v.size) {
            p.lineTo(v[i] * s, v[i + 1] * s)
            i += 2
        }
        p.close()
        drawPath(p, c)
    }
    fun ring(cx: Float, cy: Float, r: Float) {
        drawCircle(c, r * s, Offset(cx * s, cy * s), style = st)
    }
    fun dot(cx: Float, cy: Float, r: Float) {
        drawCircle(c, r * s, Offset(cx * s, cy * s))
    }
    fun box(x: Float, y: Float, w: Float, h: Float, r: Float) {
        drawRoundRect(c, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(r * s), style = st)
    }
    fun boxFill(x: Float, y: Float, w: Float, h: Float, r: Float) {
        drawRoundRect(c, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(r * s))
    }
    when (kind) {
        "cursor" -> poly(6f, 3f, 6f, 19f, 10.5f, 15f, 13.5f, 21f, 16f, 20f, 13f, 14f, 19f, 14f)
        "rec" -> {
            ring(12f, 12f, 9f)
            dot(12f, 12f, 4.5f)
        }
        "palette" -> {
            ring(12f, 12f, 9f)
            dot(8f, 10f, 1.7f)
            dot(12f, 7.5f, 1.7f)
            dot(16f, 10f, 1.7f)
            dot(15f, 15.5f, 1.7f)
        }
        "rainbow" -> {
            for (r in listOf(10f, 6.5f, 3f)) {
                drawArc(c, 180f, 180f, false, Offset((12f - r) * s, (17f - r) * s), Size(2f * r * s, 2f * r * s), style = st)
            }
        }
        "sun" -> {
            dot(12f, 12f, 4f)
            for (i in 0 until 8) {
                val a = i * PI / 4
                val ca = cos(a).toFloat()
                val sa = sin(a).toFloat()
                ln(12f + 7f * ca, 12f + 7f * sa, 12f + 9.8f * ca, 12f + 9.8f * sa)
            }
        }
        "size" -> {
            ln(5f, 19f, 19f, 5f)
            ln(13f, 5f, 19f, 5f)
            ln(19f, 5f, 19f, 11f)
            ln(5f, 13f, 5f, 19f)
            ln(5f, 19f, 11f, 19f)
        }
        "eye" -> {
            drawOval(c, Offset(3f * s, 7f * s), Size(18f * s, 10f * s), style = st)
            dot(12f, 12f, 2.8f)
        }
        "contrast" -> {
            ring(12f, 12f, 9f)
            drawArc(c, -90f, 180f, true, Offset(3f * s, 3f * s), Size(18f * s, 18f * s))
        }
        "sparkle" -> poly(12f, 2f, 14f, 10f, 22f, 12f, 14f, 14f, 12f, 22f, 10f, 14f, 2f, 12f, 10f, 10f)
        "bolt" -> poly(13f, 2f, 5f, 13f, 11f, 13f, 10f, 22f, 19f, 10f, 13f, 10f)
        "play" -> {
            ring(12f, 12f, 9f)
            poly(10f, 8f, 10f, 16f, 16.5f, 12f)
        }
        "vibrate" -> {
            box(8f, 4f, 8f, 16f, 2f)
            ln(4f, 8f, 4f, 16f)
            ln(20f, 8f, 20f, 16f)
        }
        "swap" -> {
            ln(4f, 9f, 20f, 9f)
            ln(16f, 5f, 20f, 9f)
            ln(16f, 13f, 20f, 9f)
            ln(20f, 15f, 4f, 15f)
            ln(8f, 11f, 4f, 15f)
            ln(8f, 19f, 4f, 15f)
        }
        "touch" -> {
            dot(12f, 12f, 3f)
            ring(12f, 12f, 8f)
        }
        "refresh" -> {
            drawArc(c, -50f, 280f, false, Offset(4f * s, 4f * s), Size(16f * s, 16f * s), style = st)
            ln(6.9f, 5.9f, 2.7f, 6.8f)
            ln(6.9f, 5.9f, 5.7f, 10.1f)
        }
        "scroll" -> {
            ln(12f, 4f, 12f, 20f)
            ln(8f, 8f, 12f, 4f)
            ln(16f, 8f, 12f, 4f)
            ln(8f, 16f, 12f, 20f)
            ln(16f, 16f, 12f, 20f)
        }
        "lock" -> {
            boxFill(5f, 11f, 14f, 10f, 2.5f)
            drawArc(c, 180f, 180f, false, Offset(8f * s, 4f * s), Size(8f * s, 8f * s), style = st)
            ln(8f, 8f, 8f, 11f)
            ln(16f, 8f, 16f, 11f)
        }
        "bell" -> {
            poly(12f, 3f, 7f, 7f, 7f, 13f, 4f, 17f, 20f, 17f, 17f, 13f, 17f, 7f)
            dot(12f, 20f, 2f)
        }
        "block" -> {
            ring(12f, 12f, 9f)
            ln(5.6f, 5.6f, 18.4f, 18.4f)
        }
        "battery" -> {
            box(3f, 7f, 16f, 10f, 2f)
            boxFill(5.5f, 9.5f, 8f, 5f, 1f)
            boxFill(19.5f, 10f, 2f, 4f, 1f)
        }
        "info" -> {
            ring(12f, 12f, 9f)
            ln(12f, 11f, 12f, 17f)
            dot(12f, 7.6f, 1.3f)
        }
        "star" -> {
            val p = Path()
            for (i in 0 until 10) {
                val a = -PI / 2 + i * PI / 5
                val r = if (i % 2 == 0) 10f else 4.4f
                val x = (12f + r * cos(a).toFloat()) * s
                val y = (12.6f + r * sin(a).toFloat()) * s
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, c)
        }
        "phone" -> {
            box(7f, 2.5f, 10f, 19f, 2.5f)
            ln(10.5f, 18.5f, 13.5f, 18.5f)
        }
        "apps" -> {
            boxFill(4f, 4f, 7f, 7f, 1.8f)
            boxFill(13f, 4f, 7f, 7f, 1.8f)
            boxFill(4f, 13f, 7f, 7f, 1.8f)
            boxFill(13f, 13f, 7f, 7f, 1.8f)
        }
        "gear" -> {
            ring(12f, 12f, 3.5f)
            ring(12f, 12f, 7f)
            for (i in 0 until 8) {
                val a = i * PI / 4
                val ca = cos(a).toFloat()
                val sa = sin(a).toFloat()
                ln(12f + 7.4f * ca, 12f + 7.4f * sa, 12f + 10f * ca, 12f + 10f * sa)
            }
        }
        "book" -> {
            box(5f, 3f, 14f, 18f, 2f)
            ln(9f, 8f, 15f, 8f)
            ln(9f, 12f, 15f, 12f)
            ln(9f, 16f, 13f, 16f)
        }
        "chat" -> {
            box(3f, 4f, 18f, 13f, 3f)
            poly(8f, 17f, 8f, 21f, 12.5f, 17f)
        }
        "warn" -> {
            val p = Path()
            p.moveTo(12f * s, 3f * s)
            p.lineTo(22f * s, 20f * s)
            p.lineTo(2f * s, 20f * s)
            p.close()
            drawPath(p, c, style = st)
            ln(12f, 9f, 12f, 14f)
            dot(12f, 17f, 1.2f)
        }
        "pad" -> {
            box(3f, 6f, 18f, 12f, 3f)
            ln(9f, 15f, 15f, 15f)
        }
        "shield" -> {
            val p = Path()
            p.moveTo(12f * s, 3f * s)
            p.lineTo(19f * s, 6f * s)
            p.lineTo(19f * s, 12f * s)
            p.quadraticBezierTo(19f * s, 18f * s, 12f * s, 21f * s)
            p.quadraticBezierTo(5f * s, 18f * s, 5f * s, 12f * s)
            p.lineTo(5f * s, 6f * s)
            p.close()
            drawPath(p, c, style = st)
            ln(9f, 12f, 11f, 14f)
            ln(11f, 14f, 15f, 10f)
        }
        "mail" -> {
            box(3f, 5f, 18f, 14f, 2.5f)
            ln(4f, 7f, 12f, 13f)
            ln(20f, 7f, 12f, 13f)
        }
        "check" -> {
            ln(5f, 12f, 10f, 17f)
            ln(10f, 17f, 19f, 7f)
        }
        "copy" -> {
            box(9f, 9f, 11f, 11f, 2.5f)
            ln(5f, 13f, 5f, 6.5f)
            ln(6.5f, 5f, 13f, 5f)
        }
        "open" -> {
            box(4f, 6f, 14f, 14f, 3f)
            ln(11f, 13f, 20f, 4f)
            ln(14f, 4f, 20f, 4f)
            ln(20f, 4f, 20f, 10f)
        }
        "send" -> poly(3f, 11f, 21f, 3f, 14f, 21f, 11f, 14f)
    }
}

@Composable
fun Ico(kind: String, c: Color, box: Dp = 20.dp) {
    Canvas(Modifier.size(box)) {
        icon(kind, c, this.size.width / 24f)
    }
}

@Composable
fun Badge(kind: String, c: Color, box: Dp = 32.dp, radius: Dp = 9.dp) {
    Box(
        Modifier.size(box).clip(RoundedCornerShape(radius)).background(c.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, c, box * 0.58f)
    }
}

/** اگر عکسی با این اسم در res/drawable باشد نشان می‌دهد، وگرنه آیکون کشیده‌شده */
@Composable
fun PicBadge(res: String?, kind: String, c: Color, box: Dp = 32.dp, radius: Dp = 9.dp) {
    val ctx = LocalContext.current
    val id = remember(res) {
        if (res == null) 0 else ctx.resources.getIdentifier(res, "drawable", ctx.packageName)
    }
    if (id != 0) {
        Image(
            painter = painterResource(id),
            contentDescription = null,
            modifier = Modifier.size(box).clip(RoundedCornerShape(radius)),
            contentScale = ContentScale.Crop
        )
    } else {
        Badge(kind, c, box, radius)
    }
}

@Composable
fun NumBadge(n: String, c: Color) {
    Box(
        Modifier.size(26.dp).clip(CircleShape).background(c),
        contentAlignment = Alignment.Center
    ) {
        Text(n, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** فلش نازک: به‌صورت پیش‌فرض به راست اشاره می‌کند و با rotation می‌چرخد */
@Composable
fun Chevron(rotation: Float, c: Color, size: Dp = 16.dp) {
    Canvas(Modifier.size(size).graphicsLayer { rotationZ = rotation }) {
        val s = this.size.width / 24f
        val w = 1.7f * s
        drawLine(c, Offset(9f * s, 5f * s), Offset(16f * s, 12f * s), w, StrokeCap.Round)
        drawLine(c, Offset(16f * s, 12f * s), Offset(9f * s, 19f * s), w, StrokeCap.Round)
    }
}

// ---------- اکتیویتی ----------

class MainActivity : ComponentActivity() {
    private val tick = mutableIntStateOf(0)
    private val notifPerm =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            MouseService.instance?.refreshNotification()
            tick.intValue++
        }

    private fun askNotif() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Prefs(this)
        if (prefs.notif && prefs.welcomeDone) askNotif()
        setContent {
            var lang by remember { mutableStateOf(prefs.lang) }
            var themeMode by remember { mutableIntStateOf(prefs.themeMode) }
            val sysDark = isSystemInDarkTheme()
            val dark = when (themeMode) {
                1 -> false
                2 -> true
                else -> sysDark
            }
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(0xFF1C1C1E.toInt())
                    else SystemBarStyle.light(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())
                )
            }
            CompositionLocalProvider(
                LocalLang provides lang,
                LocalLayoutDirection provides
                    (if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl)
            ) {
                MaterialTheme(
                    colorScheme = lightColorScheme(primary = Blue),
                    typography = appTypography()
                ) {
                    ProvideTextStyle(TextStyle(fontFamily = Vazir)) {
                        App(
                            prefs, tick.intValue, dark, themeMode,
                            { m ->
                                themeMode = m
                                prefs.themeMode = m
                            },
                            { l ->
                                lang = l
                                prefs.lang = l
                            },
                            { askNotif() }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tick.intValue++
        MouseService.instance?.refreshNotification()
    }
}

// ---------- قالب کلی ----------

@Composable
fun App(
    p: Prefs,
    tick: Int,
    dark: Boolean,
    themeMode: Int,
    onTheme: (Int) -> Unit,
    onLang: (String) -> Unit,
    askNotif: () -> Unit
) {
    val target = if (dark) DarkPal else LightPal
    val spec = tween<Color>(300)
    val pal = Pal(
        dark,
        animateColorAsState(target.page, spec, label = "pg").value,
        animateColorAsState(target.card, spec, label = "cd").value,
        animateColorAsState(target.ink, spec, label = "ik").value,
        animateColorAsState(target.mute, spec, label = "mt").value,
        animateColorAsState(target.hair, spec, label = "hr").value,
        animateColorAsState(target.seg, spec, label = "sg").value,
        animateColorAsState(target.soft, spec, label = "sf").value
    )
    var tab by remember { mutableIntStateOf(0) }
    var welcome by remember { mutableStateOf(!p.welcomeDone) }
    CompositionLocalProvider(LocalPal provides pal) {
        if (welcome) {
            Welcome(tick, onLang) {
                // نشانگر خودکار روشن نشود: اول خاموش را ثبت می‌کنیم
                p.enabled = false
                p.welcomeDone = true
                welcome = false
                askNotif()
            }
        } else {
            Column(Modifier.fillMaxSize().background(pal.page).statusBarsPadding()) {
                TopBar(onLang)
                Crossfade(targetState = tab, modifier = Modifier.weight(1f), label = "tabs") { t ->
                    when (t) {
                        0 -> HomeTab(p, tick, themeMode, onTheme, askNotif)
                        1 -> GuideTab()
                        else -> SupportTab()
                    }
                }
                BottomBar(tab) { tab = it }
            }
        }
    }
}

@Composable
fun TopBar(onLang: (String) -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge("cursor", Blue, 40.dp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tr("نشانگر موس", "Mouse Pointer"), color = pal.ink,
                fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold
            )
            Text(
                tr("موس و تاچ‌پد برای گوشی", "Mouse and touchpad for your phone"),
                color = pal.soft, fontSize = 12.sp, lineHeight = 16.sp
            )
        }
        LangPill(LocalLang.current, onLang)
    }
}

@Composable
fun LangPill(lang: String, onLang: (String) -> Unit) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(50)
    Row(Modifier.clip(shape).background(pal.card).border(1.dp, pal.hair, shape).padding(2.dp)) {
        listOf("fa" to "فارسی", "en" to "EN").forEach { (code, label) ->
            val sel = lang == code
            val bg by animateColorAsState(if (sel) Blue else Color.Transparent, label = "lang")
            Box(
                Modifier
                    .clip(shape)
                    .background(bg)
                    .clickable { onLang(code) }
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    label, color = if (sel) Color.White else pal.mute,
                    fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun BottomBar(sel: Int, onSel: (Int) -> Unit) {
    val pal = LocalPal.current
    val tabOff = if (pal.dark) Color(0xFFAEAEB2) else Color(0xFF636366)
    val items = listOf(
        Triple("gear", tr("تنظیمات", "Settings"), Blue),
        Triple("book", tr("آموزش", "Guide"), Green),
        Triple("chat", tr("پشتیبانی", "Support"), Orange)
    )
    Column(Modifier.fillMaxWidth().background(pal.card).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(pal.hair))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { i, item ->
                val on = i == sel
                val bg by animateColorAsState(
                    if (on) item.third.copy(alpha = 0.08f) else Color.Transparent, label = "tabbg"
                )
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .bounce { onSel(i) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Ico(item.first, if (on) item.third else tabOff, 22.dp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.second,
                        color = if (on) item.third else tabOff,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ---------- اجزای مشترک ----------

@Composable
fun Group(
    title: String,
    radius: Dp = 20.dp,
    outlined: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(radius)
    Column(Modifier.fillMaxWidth()) {
        if (title.isNotBlank()) {
            Text(
                title,
                color = if (pal.dark) Color(0xFFC7C7CC) else Color(0xFF48484A),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 16.dp)
            )
        }
        val base = if (outlined) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().shadow(1.dp, shape)
        val body = base.clip(shape).background(pal.card)
        Column(
            if (outlined) body.border(1.dp, pal.hair, shape) else body,
            content = content
        )
    }
}

@Composable
fun HDivider(start: Dp = 60.dp) {
    val pal = LocalPal.current
    Box(
        Modifier.fillMaxWidth().padding(start = start).height(0.5.dp)
            .background(pal.hair.copy(alpha = 0.8f))
    )
}

@Composable
fun ToggleRow(kind: String, c: Color, title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge(kind, c)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = pal.ink, fontSize = 16.sp)
            if (sub != null) Text(sub, color = pal.mute, fontSize = 13.sp, lineHeight = 21.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Green,
                checkedThumbColor = Color.White,
                checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = if (pal.dark) Color(0xFF3A3A3C) else Color(0xFFE0E0E5),
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun SliderRow(
    kind: String,
    c: Color,
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val pal = LocalPal.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(kind, c)
            Spacer(Modifier.width(12.dp))
            Text(title, color = pal.ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            if (valueText.isNotEmpty()) {
                Text(valueText, color = pal.mute, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Blue,
                activeTrackColor = Blue,
                inactiveTrackColor = pal.hair
            )
        )
    }
}

@Composable
fun LinkRow(
    kind: String,
    c: Color,
    title: String,
    sub: String?,
    res: String? = null,
    big: Boolean = false,
    onClick: () -> Unit
) {
    val pal = LocalPal.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = if (big) 5.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (big) PicBadge(res, kind, c, 48.dp, 14.dp) else PicBadge(res, kind, c)
        Spacer(Modifier.width(if (big) 14.dp else 12.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = pal.ink, fontSize = 16.sp, lineHeight = 22.sp)
            if (sub != null) {
                Text(sub, color = pal.soft, fontSize = 13.sp, lineHeight = if (big) 18.sp else 21.sp)
            }
        }
        Chevron(if (rtl) 180f else 0f, pal.mute.copy(alpha = 0.6f), 16.dp)
    }
}

@Composable
fun Seg(options: List<String>, sel: Int, onSel: (Int) -> Unit) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(pal.seg).padding(3.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == sel
            val bs = RoundedCornerShape(10.dp)
            val bg by animateColorAsState(
                if (on) (if (pal.dark) Color(0xFF636366) else Color.White) else Color.Transparent,
                label = "seg"
            )
            Box(
                Modifier
                    .weight(1f)
                    .clip(bs)
                    .background(bg)
                    .bounce { onSel(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    o, color = pal.ink, fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun Swatch(c: Color, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val bw by animateDpAsState(if (selected) 3.dp else 1.dp, label = "sw")
    Box(
        modifier
            .aspectRatio(1f)
            .bounce(onClick)
            .clip(CircleShape)
            .background(c)
            .border(bw, if (selected) pal.ink else pal.hair, CircleShape)
    )
}

@Composable
fun ThemeSwatch(t: PadTheme, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(12.dp)
    val bw by animateDpAsState(if (selected) 3.dp else 1.dp, label = "ts")
    Box(
        modifier
            .aspectRatio(1f)
            .bounce(onClick)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(t.top).copy(alpha = 1f), Color(t.bottom).copy(alpha = 1f))))
            .border(bw, if (selected) pal.ink else pal.hair, shape)
    )
}

@Composable
fun SolidBtn(text: String, c: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c)
            .bounce(onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun SmallBtn(text: String, c: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c)
            .bounce(onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun TextBtn(text: String, onClick: () -> Unit) {
    Text(
        text, color = Blue, fontWeight = FontWeight.Bold, fontSize = 14.sp,
        modifier = Modifier.bounce(onClick).padding(horizontal = 10.dp, vertical = 8.dp)
    )
}

/** دکمه‌ی کپسولی شیشه‌ای: آیکون کوچک و متن آبی روی زمینه‌ی نیمه‌شفاف */
@Composable
fun GlassBtn(icon: String, text: String, onClick: () -> Unit) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(50)
    val top = Blue.copy(alpha = if (pal.dark) 0.24f else 0.14f)
    val bottom = Blue.copy(alpha = if (pal.dark) 0.12f else 0.06f)
    Row(
        Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, Blue.copy(alpha = if (pal.dark) 0.38f else 0.22f), shape)
            .bounce(onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Ico(icon, Blue, 14.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, color = Blue, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------- کانال اطلاع‌رسانی ----------

@Composable
fun AppSquare(res: String, letter: String, c: Color) {
    val ctx = LocalContext.current
    val id = remember(res) { ctx.resources.getIdentifier(res, "drawable", ctx.packageName) }
    val shape = RoundedCornerShape(12.dp)
    if (id != 0) {
        Image(
            painter = painterResource(id),
            contentDescription = null,
            modifier = Modifier.size(48.dp).clip(shape),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(Modifier.size(48.dp).clip(shape).background(c), contentAlignment = Alignment.Center) {
            Text(letter, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun ChannelRow(
    res: String,
    letter: String,
    c: Color,
    name: String,
    copyLabel: String,
    joinLabel: String,
    onCopy: () -> Unit,
    onJoin: () -> Unit
) {
    val pal = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppSquare(res, letter, c)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(CHANNEL_ID, color = pal.mute, fontSize = 13.sp, modifier = Modifier.clickable { onCopy() })
        }
        TextBtn(copyLabel) { onCopy() }
        SmallBtn(joinLabel, c) { onJoin() }
    }
}

@Composable
fun ChannelCard() {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val copied = tr("کپی شد", "Copied")
    val fail = tr("باز نشد", "Could not open")
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(pal.card)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(Orange))
            Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PicBadge("ic_channels", "bell", Orange, 36.dp, 10.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("کانال‌های اطلاع‌رسانی", "Announcement channels"), color = pal.ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    tr(
                        "جهت اطلاع از وضعیت و آپدیت‌های برنامه عضو کانال‌های ما در پیام‌رسان روبیکا و وایب شوید.",
                        "To stay up to date on the app's status and updates, join our channels on Rubika and Vibe."
                    ),
                    color = pal.mute, fontSize = 14.sp, lineHeight = 24.sp
                )
                ChannelRow(
                    "ic_rubika", "R", Blue, tr("روبیکا", "Rubika"), tr("کپی", "Copy"), tr("عضویت", "Join"),
                    { copyText(ctx, CHANNEL_ID, copied) },
                    { openUrl(ctx, RUBIKA_URL, fail) }
                )
                ChannelRow(
                    "ic_vibe", "V", Green, tr("وایب", "Vibe"), tr("کپی", "Copy"), tr("عضویت", "Join"),
                    { copyText(ctx, CHANNEL_ID, copied) },
                    { openUrl(ctx, VIBE_URL, fail) }
                )
            }
        }
    }
}

// ---------- خوش‌آمد ----------

@Composable
fun WelcomeArt(page: Int, tint: Color) {
    val t = rememberInfiniteTransition(label = "art")
    val a by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "a"
    )
    Canvas(Modifier.size(width = 260.dp, height = 210.dp)) {
        val w = size.width
        val h = size.height
        val u = 1.dp.toPx()
        drawCircle(tint.copy(alpha = 0.15f), h * 0.48f, Offset(w / 2, h / 2))
        if (page <= 1) {
            val pw = 110 * u
            val ph = 196 * u
            val pl = (w - pw) / 2
            val pt = (h - ph) / 2
            drawRoundRect(Color(0xFF1C1C1E), Offset(pl, pt), Size(pw, ph), CornerRadius(22 * u))
            val sl = pl + 6 * u
            val st = pt + 6 * u
            val sw = pw - 12 * u
            val sh = ph - 12 * u
            drawRoundRect(Color(0xFFEAF2FF), Offset(sl, st), Size(sw, sh), CornerRadius(17 * u))
            val padL = sl + 10 * u
            val padT = st + sh * 0.6f
            val padW = sw - 20 * u
            val padH = sh * 0.34f
            drawRoundRect(Color(0xFF273248), Offset(padL, padT), Size(padW, padH), CornerRadius(12 * u))
            if (page == 0) {
                val cx = sl + sw * (0.25f + 0.45f * a)
                val cy = st + sh * (0.18f + 0.22f * a)
                if (a > 0.85f) {
                    val k = (a - 0.85f) / 0.15f
                    drawCircle(
                        tint.copy(alpha = 0.5f * (1f - k)), 6 * u + k * 22 * u,
                        Offset(cx, cy), style = Stroke(2 * u)
                    )
                }
                drawIntoCanvas { c ->
                    CursorPainter.draw(c.nativeCanvas, 0, -1, true, 24 * u, cx, cy)
                }
                drawCircle(
                    tint.copy(alpha = 0.85f), 8 * u,
                    Offset(padL + padW * (0.25f + 0.45f * a), padT + padH * (0.35f + 0.3f * a))
                )
            } else {
                clipRect(sl, st, sl + sw, padT - 6 * u) {
                    for (i in 0..4) {
                        drawRoundRect(
                            Color(0xFFC7D7F2),
                            Offset(sl + 14 * u, st + (14 + i * 30 - 30 * a) * u),
                            Size(sw - 28 * u, 14 * u), CornerRadius(7 * u)
                        )
                    }
                }
                val fy = padT + padH * (0.72f - 0.42f * a)
                drawCircle(tint.copy(alpha = 0.9f), 8 * u, Offset(padL + padW * 0.38f, fy))
                drawCircle(tint.copy(alpha = 0.9f), 8 * u, Offset(padL + padW * 0.62f, fy))
            }
        } else if (page == 2) {
            val cx = w / 2
            val cy = h / 2
            val s = (1f + 0.05f * a) * u
            val path = Path()
            path.moveTo(cx, cy - 64 * s)
            path.lineTo(cx + 52 * s, cy - 42 * s)
            path.lineTo(cx + 52 * s, cy + 4 * s)
            path.quadraticBezierTo(cx + 52 * s, cy + 46 * s, cx, cy + 68 * s)
            path.quadraticBezierTo(cx - 52 * s, cy + 46 * s, cx - 52 * s, cy + 4 * s)
            path.lineTo(cx - 52 * s, cy - 42 * s)
            path.close()
            drawPath(path, tint)
            val check = Path()
            check.moveTo(cx - 22 * s, cy + 2 * s)
            check.lineTo(cx - 6 * s, cy + 18 * s)
            check.lineTo(cx + 24 * s, cy - 16 * s)
            drawPath(check, Color.White, style = Stroke(width = 9 * s, cap = StrokeCap.Round))
        } else {
            val tw = 120 * u
            val th = 64 * u
            val tl = (w - tw) / 2
            val tt = (h - th) / 2
            drawRoundRect(lerp(Color(0xFFD1D1D6), tint, a), Offset(tl, tt), Size(tw, th), CornerRadius(th / 2))
            drawCircle(Color.White, 25 * u, Offset(tl + 32 * u + (tw - 64 * u) * a, tt + th / 2))
        }
    }
}

@Composable
fun IconLine(kind: String, c: Color, text: String) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Badge(kind, c, 34.dp, 10.dp)
        Spacer(Modifier.width(12.dp))
        Text(text, color = pal.ink, fontSize = 15.sp, lineHeight = 24.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
fun Welcome(tick: Int, onLang: (String) -> Unit, onDone: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val active = remember(tick) { MouseService.instance != null }
    var page by remember { mutableIntStateOf(0) }
    val fail = tr("باز نشد", "Could not open")
    val tints = listOf(Blue, Green, Green, Orange)
    val titles = listOf(
        tr("به نشانگر موس خوش آمدی", "Welcome to Mouse Pointer"),
        tr("حرکات تاچ‌پد", "Touchpad gestures"),
        tr("چرا دسترسی‌پذیری؟", "Why Accessibility?"),
        tr("یک قدم مانده", "One last step")
    )
    Column(Modifier.fillMaxSize().background(pal.page).systemBarsPadding().padding(24.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LangPill(lang, onLang)
            Text(tr("رد کردن", "Skip"), color = pal.mute, modifier = Modifier.clickable { onDone() }.padding(8.dp))
        }
        Crossfade(targetState = page, modifier = Modifier.weight(1f).fillMaxWidth(), label = "welcome") { pg ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WelcomeArt(pg, tints[pg])
                Spacer(Modifier.height(20.dp))
                Text(titles[pg], color = pal.ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                when (pg) {
                    0 -> Text(
                        tr(
                            "گوشی‌ات را مثل لپ‌تاپ با یک نشانگر واقعی و تاچ‌پد کنترل کن.",
                            "Control your phone like a laptop, with a real cursor and a touchpad."
                        ),
                        color = pal.mute, fontSize = 16.sp, lineHeight = 28.sp, textAlign = TextAlign.Center
                    )
                    1 -> Column(Modifier.fillMaxWidth()) {
                        IconLine("cursor", Blue, tr("یک انگشت: حرکت نشانگر", "One finger: move the cursor"))
                        IconLine("touch", Green, tr("تپ: کلیک", "Tap: click"))
                        IconLine("swap", Orange, tr("دو تپ و کشیدن: درگ", "Double-tap and drag: drag"))
                        IconLine("scroll", Pink, tr("دو انگشت: اسکرول و زوم", "Two fingers: scroll and zoom"))
                        IconLine("pad", Teal, tr("دکمه‌ی کلیک راست: پایین تاچ‌پد", "Right-click button: bottom of the pad"))
                    }
                    2 -> Column(Modifier.fillMaxWidth()) {
                        Text(
                            tr(
                                "نمایش نشانگر روی همه‌ی برنامه‌ها و اجرای کلیک، اسکرول و زوم به‌جای انگشت تو فقط از راه «دسترسی‌پذیری» ممکن است.",
                                "Showing a cursor over every app and performing clicks, scrolls and zoom for you is only possible through Accessibility."
                            ),
                            color = pal.mute, fontSize = 15.sp, lineHeight = 26.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        IconLine("shield", Green, tr("برنامه اینترنت ندارد و هیچ اطلاعاتی ارسال یا ذخیره نمی‌کند.", "The app has no internet access and never sends or stores your data."))
                        IconLine("lock", Blue, tr("محتوای صفحه و چیزهایی که تایپ می‌کنی را نمی‌خواند.", "It does not read the screen or what you type."))
                    }
                    else -> Column(Modifier.fillMaxWidth()) {
                        Text(
                            tr(
                                "سرویس «نشانگر موس» را در تنظیمات دسترسی‌پذیری روشن کن. اگر گزینه خاکستری بود (اندروید ۱۳ به بالا): تنظیمات گوشی ← برنامه‌ها ← نشانگر موس ← سه‌نقطه‌ی بالا ← «اجازه‌ی تنظیمات محدودشده».",
                                "Turn on the Mouse Pointer service in Accessibility settings. If it is greyed out (Android 13+): Phone settings, Apps, this app, the three-dot menu, then Allow restricted settings."
                            ),
                            color = pal.mute, fontSize = 15.sp, lineHeight = 26.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        if (active) {
                            IconLine(
                                "check", Green,
                                tr(
                                    "سرویس فعال شد. نشانگر خودکار روشن نمی‌شود؛ بعد از «شروع» خودت از تنظیمات روشنش کن.",
                                    "The service is on. The pointer does not turn on by itself; after Start, switch it on from Settings."
                                )
                            )
                        } else {
                            SolidBtn(tr("باز کردن تنظیمات دسترسی‌پذیری", "Open Accessibility settings"), Blue, Modifier.fillMaxWidth()) {
                                openIntent(ctx, Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS), fail)
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0..3) {
                val w by animateDpAsState(if (i == page) 24.dp else 7.dp, label = "dot")
                Box(
                    Modifier
                        .height(7.dp)
                        .width(w)
                        .clip(CircleShape)
                        .background(if (i == page) tints[page] else pal.hair)
                )
            }
            Spacer(Modifier.weight(1f))
            if (page > 0) TextBtn(tr("قبلی", "Back")) { page -= 1 }
            SolidBtn(if (page < 3) tr("بعدی", "Next") else tr("شروع", "Start"), tints[page]) {
                if (page < 3) page += 1 else onDone()
            }
        }
    }
}

// ---------- تنظیمات ----------

@Composable
fun HomeTab(p: Prefs, tick: Int, themeMode: Int, onTheme: (Int) -> Unit, askNotif: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val active = remember(tick) { MouseService.instance != null }
    val fail = tr("باز نشد", "Could not open")

    var statusTick by remember { mutableIntStateOf(0) }
    val nStatus = remember(tick, statusTick) { MouseService.notifStatus }

    var enabled by remember(tick) { mutableStateOf(p.enabled) }
    var rec by remember(tick) { mutableStateOf(p.recordMode) }
    var shape by remember { mutableIntStateOf(p.shape) }
    var cColor by remember { mutableIntStateOf(p.cursorColor) }
    var hue by remember { mutableFloatStateOf(hsvOf(p.cursorColor)[0]) }
    var bri by remember { mutableFloatStateOf(hsvOf(p.cursorColor)[2].coerceIn(0.3f, 1f)) }
    var curSize by remember { mutableFloatStateOf(p.sizeDp.toFloat()) }
    var curAlpha by remember { mutableFloatStateOf(p.cursorAlpha.toFloat()) }
    var shadow by remember { mutableStateOf(p.shadow) }
    var anim by remember { mutableIntStateOf(p.clickAnim) }
    var animColor by remember { mutableIntStateOf(p.clickColor) }
    var speed by remember { mutableFloatStateOf(p.speed) }
    var accel by remember { mutableStateOf(p.accel) }
    var haptic by remember { mutableStateOf(p.haptic) }
    var edge by remember { mutableStateOf(p.edge) }
    var rightBtn by remember { mutableStateOf(p.rightBtn) }
    var dragHold by remember { mutableFloatStateOf(p.dragHold.toFloat()) }
    var scrollRev by remember { mutableStateOf(p.scrollReverse) }
    var scrollSens by remember { mutableFloatStateOf(p.scrollSens) }
    var padAlpha by remember { mutableFloatStateOf(p.padAlpha.toFloat()) }
    var padWidth by remember { mutableFloatStateOf(p.padWidthDp.toFloat()) }
    var theme by remember { mutableIntStateOf(p.padTheme) }
    var locked by remember { mutableStateOf(p.padLocked) }
    var notif by remember { mutableStateOf(p.notif) }
    var showDialog by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ChannelCard()

        AnimatedVisibility(visible = !active) {
            val ws = RoundedCornerShape(20.dp)
            Column(
                Modifier.fillMaxWidth().clip(ws)
                    .background(if (pal.dark) Color(0xFF3A2A10) else Color(0xFFFFF3E0))
                    .border(1.dp, if (pal.dark) Color(0xFF6B4A12) else Color(0xFFFFD699), ws)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("warn", Orange)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("سرویس دسترسی‌پذیری فعال نیست", "Accessibility service is off"), color = pal.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Text(
                    tr(
                        "یک‌بار باید سرویس «نشانگر موس» را در تنظیمات دسترسی‌پذیری روشن کنی. اگر گزینه خاکستری بود: تنظیمات ← برنامه‌ها ← نشانگر موس ← سه‌نقطه‌ی بالا ← «اجازه‌ی تنظیمات محدودشده».",
                        "Turn on the Mouse Pointer service once in Accessibility settings. If it is greyed out: Settings, Apps, this app, the three-dot menu, Allow restricted settings."
                    ),
                    color = pal.mute, fontSize = 13.sp, lineHeight = 22.sp
                )
                SolidBtn(tr("باز کردن تنظیمات دسترسی‌پذیری", "Open Accessibility settings"), Orange, Modifier.fillMaxWidth()) {
                    openIntent(ctx, Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS), fail)
                }
            }
        }

        Group("") {
            ToggleRow(
                "cursor", Blue,
                tr("نشانگر و تاچ‌پد", "Pointer and touchpad"),
                when {
                    !active -> tr("سرویس دسترسی‌پذیری فعال نیست", "Accessibility service is off")
                    enabled -> tr("روشن است", "On")
                    else -> tr("برای شروع این کلید را روشن کن", "Turn this on to start")
                },
                enabled
            ) { enabled = it; p.enabled = it }
            HDivider()
            ToggleRow(
                "rec", Red,
                tr("حالت ضبط", "Record mode"),
                tr("تاچ‌پد از فیلم صفحه حذف می‌شود ولی کار می‌کند", "The pad is hidden from recordings but still works"),
                rec
            ) { rec = it; p.recordMode = it }
        }

        Group(tr("نشانگر", "Cursor")) {
            Box(
                Modifier.fillMaxWidth().height(100.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFFBFDBFE), Color(0xFFBBF7D0))))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawIntoCanvas { c ->
                        val sz = curSize.dp.toPx()
                        CursorPainter.draw(
                            c.nativeCanvas, shape, cColor, shadow, sz,
                            size.width / 2 + CursorPainter.offX(shape, sz),
                            size.height / 2 + CursorPainter.offY(shape, sz)
                        )
                    }
                }
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0..1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0..3) {
                            val i = row * 4 + col
                            val sel = shape == i
                            val bs = RoundedCornerShape(14.dp)
                            val bw by animateDpAsState(if (sel) 3.dp else 1.dp, label = "shape")
                            Box(
                                Modifier.weight(1f).height(62.dp)
                                    .bounce { shape = i; p.shape = i }
                                    .clip(bs)
                                    .background(Brush.linearGradient(listOf(Color(0xFFBFDBFE), Color(0xFFBBF7D0))))
                                    .border(bw, if (sel) Blue else pal.hair, bs)
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawIntoCanvas { c ->
                                        val sz = 24.dp.toPx()
                                        CursorPainter.draw(
                                            c.nativeCanvas, i, cColor, shadow, sz,
                                            size.width / 2 + CursorPainter.offX(i, sz),
                                            size.height / 2 + CursorPainter.offY(i, sz)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("palette", Pink)
                    Spacer(Modifier.width(12.dp))
                    Text(tr("رنگ نشانگر", "Cursor color"), color = pal.ink, fontSize = 16.sp)
                }
                for (rowItems in PALETTE.chunked(7)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (cc in rowItems) {
                            Swatch(Color(cc), cColor == cc, Modifier.weight(1f)) {
                                cColor = cc
                                p.cursorColor = cc
                                val h = hsvOf(cc)
                                hue = h[0]
                                bri = h[2].coerceIn(0.3f, 1f)
                            }
                        }
                        for (k in rowItems.size until 7) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            SliderRow("rainbow", Orange, tr("رنگ دلخواه", "Custom hue"), "", hue, 0f..360f) {
                hue = it
                cColor = Color.hsv(hue, 1f, bri).toArgb()
                p.cursorColor = cColor
            }
            SliderRow("sun", Yellow, tr("روشنی رنگ", "Color brightness"), "", bri, 0.3f..1f) {
                bri = it
                cColor = Color.hsv(hue, 1f, bri).toArgb()
                p.cursorColor = cColor
            }
            HDivider()
            SliderRow("size", Blue, tr("اندازه", "Size"), "${curSize.roundToInt()}", curSize, 14f..64f) {
                curSize = it; p.sizeDp = it.roundToInt()
            }
            SliderRow("eye", Teal, tr("شفافیت", "Opacity"), "${curAlpha.roundToInt()}%", curAlpha, 20f..100f) {
                curAlpha = it; p.cursorAlpha = it.roundToInt()
            }
            HDivider()
            ToggleRow("contrast", Indigo, tr("سایه", "Shadow"), tr("دیده شدن روی زمینه‌های روشن و تیره", "Easier to see on light and dark backgrounds"), shadow) {
                shadow = it; p.shadow = it
            }
            HDivider()
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("sparkle", Orange)
                    Spacer(Modifier.width(12.dp))
                    Text(tr("انیمیشن کلیک", "Click animation"), color = pal.ink, fontSize = 16.sp)
                }
                Seg(listOf(tr("خاموش", "Off"), tr("حلقه", "Ring"), tr("ضربه", "Pulse")), anim) {
                    anim = it; p.clickAnim = it
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in Themes.accents.indices) {
                        Swatch(Color(Themes.accents[i]), animColor == i, Modifier.weight(1f)) {
                            animColor = i; p.clickColor = i
                        }
                    }
                }
            }
        }

        Group(tr("حرکت و کلیک", "Movement and clicks")) {
            SliderRow("bolt", Orange, tr("سرعت نشانگر", "Cursor speed"), String.format("%.1f", speed), speed, 0.5f..6f) {
                speed = it; p.speed = it
            }
            HDivider()
            ToggleRow("play", Red, tr("شتاب", "Acceleration"), tr("حرکت آهسته دقیق، حرکت تند دور", "Slow is precise, fast goes far"), accel) {
                accel = it; p.accel = it
            }
            HDivider()
            ToggleRow("vibrate", Pink, tr("لرزش هنگام کلیک", "Vibrate on click"), null, haptic) { haptic = it; p.haptic = it }
            HDivider()
            ToggleRow("pad", Blue, tr("دکمه‌ی کلیک راست", "Right-click button"), tr("پایین سمت راست تاچ‌پد (لمس طولانی)", "Bottom-right of the pad (long press)"), rightBtn) {
                rightBtn = it; p.rightBtn = it
            }
            HDivider()
            ToggleRow(
                "swap", Teal, tr("سوایپ از لبه‌ها", "Edge swipes"),
                tr("چپ/راست: بازگشت، پایین: هوم، پایین و نگه‌داشتن: برنامه‌های اخیر", "Left/right: back, bottom: home, bottom and hold: recents"),
                edge
            ) { edge = it; p.edge = it }
            HDivider()
            SliderRow("touch", Indigo, tr("تأخیر قبل از درگ", "Drag hold delay"), "${dragHold.roundToInt()} ms", dragHold, 0f..1000f) {
                dragHold = it; p.dragHold = it.roundToInt()
            }
        }

        Group(tr("اسکرول و زوم", "Scroll and zoom")) {
            ToggleRow(
                "refresh", Green, tr("جهت اسکرول برعکس", "Reverse scroll direction"),
                tr("خاموش: مثل گوشی، روشن: مثل ویندوز", "Off: phone style, On: Windows style"),
                scrollRev
            ) { scrollRev = it; p.scrollReverse = it }
            HDivider()
            SliderRow("scroll", Orange, tr("حساسیت اسکرول", "Scroll sensitivity"), String.format("%.1f", scrollSens), scrollSens, 0.4f..3f) {
                scrollSens = it; p.scrollSens = it
            }
            Text(
                tr("اسکرول و زوم بعد از برداشتن انگشت‌ها از تاچ‌پد اجرا می‌شوند.", "Scroll and zoom run after you lift your fingers from the pad."),
                color = pal.mute, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            )
        }

        Group(tr("تاچ‌پد", "Touchpad")) {
            SliderRow("eye", Teal, tr("شفافیت", "Opacity"), "${padAlpha.roundToInt()}%", padAlpha, 0f..100f) {
                padAlpha = it; p.padAlpha = it.roundToInt()
            }
            AnimatedVisibility(visible = padAlpha < 4f) {
                Text(
                    tr("تاچ‌پد نامرئی است ولی همچنان کار می‌کند.", "The pad is invisible but still works."),
                    color = Orange, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                )
            }
            HDivider()
            SliderRow("size", Blue, tr("اندازه", "Size"), "${padWidth.roundToInt()}", padWidth, 160f..380f) {
                padWidth = it; p.padWidthDp = it.roundToInt()
            }
            HDivider()
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val cur = Themes.pad[theme.coerceIn(0, Themes.pad.size - 1)]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("palette", Pink)
                    Spacer(Modifier.width(12.dp))
                    Text(tr("رنگ تاچ‌پد", "Pad color"), color = pal.ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text(if (lang == "en") cur.en else cur.name, color = pal.mute, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                for (rowItems in Themes.pad.indices.chunked(6)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in rowItems) {
                            ThemeSwatch(Themes.pad[i], theme == i, Modifier.weight(1f)) {
                                theme = i; p.padTheme = i
                            }
                        }
                        for (k in rowItems.size until 6) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            HDivider()
            ToggleRow("lock", Red, tr("قفل جای تاچ‌پد", "Lock pad position"), tr("با کشیدن اتفاقی جابه‌جا نشود", "Prevents accidental moving"), locked) {
                locked = it; p.padLocked = it
            }
        }

        Group(tr("ظاهر برنامه", "App appearance")) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("contrast", Indigo)
                    Spacer(Modifier.width(12.dp))
                    Text(tr("حالت نمایش", "Display mode"), color = pal.ink, fontSize = 16.sp)
                }
                Seg(listOf(tr("سیستم", "System"), tr("روشن", "Light"), tr("تیره", "Dark")), themeMode) { onTheme(it) }
            }
        }

        Group(tr("اعلان و ماندگاری", "Notification and keep-alive")) {
            ToggleRow(
                "bell", Red, tr("نمایش اعلان روشن/خاموش", "Show on/off notification"),
                tr("یک اعلان ثابت با دکمه‌ی روشن و خاموش کردن نشانگر", "A persistent notification with an on/off button"),
                notif
            ) {
                notif = it
                p.notif = it
                if (it) askNotif()
                Handler(Looper.getMainLooper()).postDelayed({ statusTick++ }, 900L)
            }
            if (notif) {
                HDivider()
                val msg = when {
                    !active -> tr(
                        "اعلان فقط وقتی سرویس دسترسی‌پذیری روشن است ساخته می‌شود",
                        "The notification is only created while the accessibility service is on"
                    )
                    nStatus == "shown" -> tr(
                        "اعلان ساخته شد. اگر در پرده‌ی اعلان‌ها نمی‌بینی، تنظیمات اعلان گوشی را بررسی کن",
                        "The notification was posted. If you can't see it, check your phone's notification settings"
                    )
                    nStatus == "blocked" -> tr(
                        "اجازه‌ی اعلان برای برنامه خاموش است",
                        "Notifications are turned off for this app"
                    )
                    nStatus == "channel" -> tr(
                        "دسته‌ی اعلان این برنامه در تنظیمات گوشی خاموش شده",
                        "This app's notification category is turned off in system settings"
                    )
                    nStatus == "error" -> tr(
                        "ساخت اعلان خطا داد؛ دوباره امتحان کن",
                        "Posting the notification failed; try again"
                    )
                    else -> tr("برای ساخت اعلان بزن", "Tap to post the notification")
                }
                LinkRow("bell", Teal, tr("ارسال دوباره‌ی اعلان", "Resend notification"), msg) {
                    MouseService.instance?.refreshNotification()
                    Handler(Looper.getMainLooper()).postDelayed({ statusTick++ }, 700L)
                }
                HDivider()
                LinkRow(
                    "block", Orange, tr("تنظیمات اعلان گوشی", "Phone notification settings"),
                    tr("«نمایش اعلان‌ها» و دسته‌ی اعلان این برنامه را روشن بگذار", "Keep notifications and this app's category turned on")
                ) {
                    openIntent(
                        ctx,
                        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName),
                        fail
                    )
                }
            }
            HDivider()
            LinkRow("battery", Green, tr("تنظیمات باتری", "Battery settings"), tr("برای این برنامه «بدون محدودیت» را انتخاب کن", "Set this app to No restrictions")) {
                openIntent(ctx, Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), fail)
            }
            HDivider()
            LinkRow("info", Blue, tr("اطلاعات برنامه", "App info"), null) {
                openIntent(
                    ctx,
                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)),
                    fail
                )
            }
        }

        BazaarGroup()

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (pal.dark) Color(0xFF16263F) else Color(0xFFDCE8FA))
                .bounce { showDialog = true }
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ico("refresh", Blue, 22.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                tr("بازیابی همه‌ی تنظیمات", "Reset all settings"),
                color = Blue, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = pal.card,
            titleContentColor = pal.ink,
            textContentColor = pal.mute,
            title = { Text(tr("بازیابی تنظیمات", "Reset settings")) },
            text = {
                Text(tr("همه‌ی تنظیمات و جای تاچ‌پد به حالت اولیه برمی‌گردد.", "All settings and the pad position will return to defaults."))
            },
            confirmButton = {
                TextButton(onClick = {
                    p.reset()
                    enabled = p.enabled
                    rec = p.recordMode
                    shape = p.shape
                    cColor = p.cursorColor
                    hue = hsvOf(p.cursorColor)[0]
                    bri = hsvOf(p.cursorColor)[2].coerceIn(0.3f, 1f)
                    curSize = p.sizeDp.toFloat()
                    curAlpha = p.cursorAlpha.toFloat()
                    shadow = p.shadow
                    anim = p.clickAnim
                    animColor = p.clickColor
                    speed = p.speed
                    accel = p.accel
                    haptic = p.haptic
                    edge = p.edge
                    rightBtn = p.rightBtn
                    dragHold = p.dragHold.toFloat()
                    scrollRev = p.scrollReverse
                    scrollSens = p.scrollSens
                    padAlpha = p.padAlpha.toFloat()
                    padWidth = p.padWidthDp.toFloat()
                    theme = p.padTheme
                    locked = p.padLocked
                    notif = p.notif
                    MouseService.instance?.reload()
                    showDialog = false
                }) { Text(tr("بازیابی", "Reset")) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(tr("لغو", "Cancel")) }
            }
        )
    }
}

// ---------- بازار ----------

@Composable
fun BazaarGroup() {
    val ctx = LocalContext.current
    val miss = tr("بازار روی گوشی نصب نیست", "Bazaar is not installed")
    Group(tr("بازار", "Bazaar"), 22.dp, true) {
        LinkRow(
            "star", Yellow, tr("امتیاز و نظر در بازار", "Rate and review on Bazaar"),
            tr("اگر برنامه به کارت اومده، نظرت برای ما ارزشمنده", "If you like the app, your review means a lot"),
            "ic_bazaar_rate", true
        ) { openBazaar(ctx, Intent.ACTION_EDIT, "bazaar://details?id=" + ctx.packageName, miss) }
        HDivider(78.dp)
        LinkRow("phone", Blue, tr("صفحه‌ی برنامه در بازار", "App page on Bazaar"), null, "ic_bazaar_page", true) {
            openBazaar(ctx, Intent.ACTION_VIEW, "bazaar://details?id=" + ctx.packageName, miss)
        }
        HDivider(78.dp)
        LinkRow("apps", Green, tr("برنامه‌های دیگر ما", "More apps from us"), null, "ic_bazaar_more", true) {
            openBazaar(ctx, Intent.ACTION_VIEW, "bazaar://collection?slug=by_author&aid=931622196156", miss)
        }
    }
}

// ---------- آموزش ----------

private class Tut(val k: String, val tf: String, val te: String, val bf: String, val be: String)

private val TUTORIALS = listOf(
    Tut(
        "play", "شروع سریع", "Quick start",
        "۱) برنامه را باز کن.\n" +
            "۲) در تنظیمات دسترسی‌پذیری گوشی، سرویس «نشانگر موس» را روشن کن (دکمه‌اش در برنامه هست).\n" +
            "۳) اگر گزینه خاکستری بود (اندروید ۱۳ به بالا): تنظیمات گوشی ← برنامه‌ها ← نشانگر موس ← سه‌نقطه‌ی بالا ← «اجازه‌ی تنظیمات محدودشده»، بعد دوباره روشنش کن.\n" +
            "۴) به برنامه برگرد و در بخش تنظیمات، کلید «نشانگر و تاچ‌پد» را روشن کن. نشانگر خودکار روشن نمی‌شود.\n\nدسترسی‌پذیری فقط یک‌بار لازم است.",
        "1) Open the app.\n" +
            "2) In your phone's Accessibility settings, turn on the Mouse Pointer service (the app has a button for it).\n" +
            "3) If it is greyed out (Android 13+): Phone settings, Apps, this app, three-dot menu, Allow restricted settings, then turn it on again.\n" +
            "4) Go back to the app and switch on Pointer and touchpad in Settings. The pointer does not turn on by itself.\n\nAccessibility is needed only once."
    ),
    Tut(
        "touch", "حرکات تاچ‌پد", "Touchpad gestures",
        "• یک انگشت: حرکت نشانگر\n• تپ: کلیک\n• دو تپ و بعد کشیدن (تپ دوم را نگه دار و بکش): درگ\n• دو تپ سریع بدون کشیدن: دابل‌کلیک\n• تپ دو انگشتی: لمس طولانی\n• دکمه‌ی «کلیک راست» پایین سمت راست تاچ‌پد: لمس طولانی (اندروید کلیک راست واقعی ندارد)\n• کشیدن دو انگشت: اسکرول\n• جمع یا باز کردن دو انگشت: زوم",
        "• One finger: move the cursor\n• Tap: click\n• Double-tap and drag (hold the second tap): drag\n• Fast double-tap without dragging: double click\n• Two-finger tap: long press\n• Right-click button at the pad's bottom-right: long press (Android has no real right-click)\n• Two-finger drag: scroll\n• Pinch or spread two fingers: zoom"
    ),
    Tut(
        "scroll", "اسکرول، درگ و زوم", "Scroll, drag and zoom",
        "اندروید در بیشتر گوشی‌ها اجازه نمی‌دهد وقتی انگشتت روی تاچ‌پد است، لمس شبیه‌سازی‌شده هم‌زمان اجرا شود. برای همین اسکرول، درگ و زوم بعد از برداشتن انگشت اجرا می‌شوند.\n\nاسکرول: دو انگشت را بکش و رها کن. با «حساسیت اسکرول» مقدارش را تنظیم کن و با «جهت اسکرول برعکس» جهت را مثل ویندوز کن.\n\nدرگ: «تأخیر قبل از درگ» مدت نگه‌داشتن اولیه است. برای انتخاب متن و جابه‌جایی آیکون حدود ۴۵۰ میلی‌ثانیه خوب است.\n\nزوم: دو انگشت را از هم دور یا نزدیک کن و رها کن.",
        "On most phones Android does not allow a simulated touch while your real finger is on the pad. So scroll, drag and zoom run after you lift your fingers.\n\nScroll: drag two fingers and release. Adjust it with Scroll sensitivity, and flip the direction with Reverse scroll direction.\n\nDrag: Drag hold delay is the initial hold time. About 450 ms works for selecting text and moving icons.\n\nZoom: spread or pinch two fingers and release."
    ),
    Tut(
        "swap", "سوایپ لبه‌ها", "Edge swipes",
        "اگر روشن باشد:\n• شروع از لبه‌ی چپ یا راست تاچ‌پد و کشیدن به داخل: بازگشت\n• شروع از لبه‌ی پایین و کشیدن به بالا: هوم\n• همان کشیدن و چند لحظه نگه‌داشتن قبل از برداشتن انگشت: برنامه‌های اخیر\n\nاگر اتفاقی فعال می‌شوند، خاموشش کن.",
        "When enabled:\n• Start at the pad's left or right edge and swipe inward: Back\n• Start at the bottom edge and swipe up: Home\n• Same swipe, then hold briefly before lifting: Recents\n\nTurn it off if it triggers by accident."
    ),
    Tut(
        "pad", "جابه‌جایی و قفل تاچ‌پد", "Moving and locking the pad",
        "نوار باریک بالای تاچ‌پد را بگیر و بکش تا جابه‌جا شود. جای حالت عمودی و افقی جدا ذخیره می‌شود.\n\nبا «قفل جای تاچ‌پد» دیگر با کشیدن اتفاقی جابه‌جا نمی‌شود. نشانگر نمی‌تواند از صفحه‌ی گوشی بیرون برود.",
        "Grab the thin bar at the top of the pad and drag to move it. Portrait and landscape positions are saved separately.\n\nLock pad position stops accidental moves. The cursor can never leave the phone screen."
    ),
    Tut(
        "palette", "نشانگر: شکل و رنگ", "Cursor: shape and color",
        "• شکل: ۸ مدل\n• رنگ: ۲۰ رنگ آماده یا رنگ دلخواه با دو نوار «رنگ دلخواه» و «روشنی». حاشیه‌ی نشانگر خودکار سیاه یا سفید می‌شود تا همیشه دیده شود.\n• اندازه، شفافیت و سایه\n• انیمیشن کلیک: خاموش، حلقه یا ضربه، با ۶ رنگ\n• شتاب: حرکت آهسته دقیق و حرکت تند دور، مثل لپ‌تاپ",
        "• Shape: 8 styles\n• Color: 20 presets or any color with the Custom hue and Brightness sliders. The outline automatically turns black or white so the cursor stays visible.\n• Size, opacity and shadow\n• Click animation: off, ring or pulse, in 6 colors\n• Acceleration: slow is precise, fast goes far, like a laptop"
    ),
    Tut(
        "eye", "رنگ و شفافیت تاچ‌پد", "Pad color and opacity",
        "۲۶ رنگ آماده داری. شفافیت را تا ۰٪ می‌توانی پایین بیاوری؛ تاچ‌پد نامرئی است ولی همچنان کار می‌کند. اگر جایش را فراموش کردی، شفافیت را از برنامه بالا ببر.",
        "There are 26 color themes. You can lower the opacity to 0%; the pad is then invisible but still works. If you forget where it is, raise the opacity in the app."
    ),
    Tut(
        "rec", "ضبط صفحه", "Screen recording",
        "برای فیلم‌برداری «حالت ضبط» را روشن کن (از برنامه یا کاشی سریع «حالت ضبط»). تاچ‌پد نامرئی می‌شود ولی همچنان کار می‌کند و فقط نشانگر در فیلم دیده می‌شود. بعد از ضبط خاموشش کن.",
        "Before recording, turn on Record mode (in the app or with the Record mode quick tile). The pad becomes invisible but keeps working, and only the cursor appears in the video. Turn it off afterwards."
    ),
    Tut(
        "contrast", "ظاهر برنامه", "App appearance",
        "در بخش «ظاهر برنامه» می‌توانی حالت نمایش را روی «سیستم» (پیروی از تنظیم گوشی)، «روشن» یا «تیره» بگذاری.",
        "In App appearance you can set the display mode to System (follows your phone), Light or Dark."
    ),
    Tut(
        "bell", "اعلان و میانبرها", "Notification and shortcuts",
        "• اعلان: در بخش «اعلان و ماندگاری» می‌توانی نمایش اعلان روشن/خاموش را روشن یا خاموش کنی. اندروید ۱۳ به بالا برای نمایش اعلان اجازه می‌خواهد. اگر اعلان را پاک کنی، چند لحظه بعد دوباره ظاهر می‌شود (مگر اینکه نمایش اعلان را خاموش کرده باشی). همان‌جا وضعیت اعلان و دکمه‌ی «ارسال دوباره‌ی اعلان» هست.\n• کاشی‌های سریع: پرده‌ی تنظیمات سریع ← ویرایش (مداد) ← کاشی‌های «نشانگر موس» و «حالت ضبط» را به بالا بکش.",
        "• Notification: in Notification and keep-alive you can turn the on/off notification on or off. Android 13+ asks for permission to show it. If you swipe it away it comes back shortly (unless you turned the notification off). The same section shows the notification status and a Resend button.\n• Quick tiles: open Quick Settings, tap Edit (pencil) and drag the Mouse Pointer and Record mode tiles up."
    ),
    Tut(
        "battery", "خاموش نشدن با بستن برنامه", "Keeping it running",
        "بستن ساده‌ی برنامه مشکلی ایجاد نمی‌کند. ولی ضربدر (پاک‌سازی همه) در لیست برنامه‌های اخیر بعضی گوشی‌ها (مثل شیائومی) برنامه را کامل می‌بندد و اندروید سرویس دسترسی‌پذیری را هم خاموش می‌کند. برای جلوگیری:\n\n۱) برنامه را در لیست برنامه‌های اخیر قفل کن (انگشت را روی کارت برنامه نگه دار ← Lock).\n۲) در تنظیمات باتری برای این برنامه «بدون محدودیت» را انتخاب کن.\n۳) در شیائومی: «شروع خودکار» (Autostart) را روشن کن.",
        "Simply swiping the app away is fine. But on some phones (like Xiaomi) the X (clear all) button in recents kills the app and Android turns the accessibility service off too. To prevent this:\n\n1) Lock the app in recents (long-press its card, Lock).\n2) In battery settings set this app to No restrictions.\n3) On Xiaomi: enable Autostart for the app."
    ),
    Tut(
        "shield", "حریم خصوصی", "Privacy",
        "برنامه به اینترنت دسترسی ندارد و هیچ اطلاعاتی ارسال یا ذخیره نمی‌کند. محتوای صفحه و چیزهایی که تایپ می‌کنی را نمی‌خواند. دسترسی‌پذیری فقط برای کشیدن نشانگر روی برنامه‌ها و اجرای کلیک، اسکرول، درگ و زوم به‌جای انگشت تو لازم است.",
        "The app has no internet access and never sends or stores your data. It does not read the screen or what you type. Accessibility is only used to draw the cursor over apps and to perform clicks, scrolls, drags and zoom for you."
    ),
    Tut(
        "gear", "رفع مشکل", "Troubleshooting",
        "• نشانگر نمی‌آید: سرویس دسترسی‌پذیری و کلید روشن/خاموش را بررسی کن.\n• کلیک کار نمی‌کند: سرویس را یک‌بار از تنظیمات دسترسی‌پذیری خاموش و روشن کن.\n• درگ کار نکرد: «تأخیر قبل از درگ» را کم یا زیاد کن.\n• اعلان نمی‌آید: بخش «اعلان و ماندگاری» را ببین؛ وضعیت اعلان و علتش آنجا نوشته شده.\n• بعضی برنامه‌ها (مثل بانک‌ها) لمس شبیه‌سازی‌شده را مسدود می‌کنند.\n• اگر چیزی درست نشد، از بخش «پشتیبانی» پیام بده.",
        "• No cursor: check the accessibility service and the on/off switch.\n• Clicks don't work: turn the service off and on in Accessibility settings.\n• Drag fails: raise or lower Drag hold delay.\n• No notification: see Notification and keep-alive; the status and its reason are shown there.\n• Some apps (like banking apps) block simulated touches.\n• Still stuck? Message us from the Support tab."
    )
)

private val STEP = Regex("^([۰-۹0-9])\\)\\s*(.*)$")

@Composable
fun RichBody(body: String, c: Color) {
    val pal = LocalPal.current
    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for (line in body.split("\n")) {
            if (line.isBlank()) {
                Spacer(Modifier.height(4.dp))
                continue
            }
            val m = STEP.matchEntire(line)
            if (m != null) {
                Row(verticalAlignment = Alignment.Top) {
                    NumBadge(m.groupValues[1], c)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        m.groupValues[2], color = pal.soft, fontSize = 14.sp, lineHeight = 24.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text(line, color = pal.soft, fontSize = 14.sp, lineHeight = 24.sp)
            }
        }
    }
}

@Composable
fun AccRow(kind: String, c: Color, title: String, body: String, startOpen: Boolean) {
    val pal = LocalPal.current
    var open by remember { mutableStateOf(startOpen) }
    val rot by animateFloatAsState(if (open) 270f else 90f, label = "chev")
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }
                .padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Badge(kind, c, 48.dp, 14.dp)
            Spacer(Modifier.width(14.dp))
            Text(
                title, color = pal.ink, fontSize = 16.sp, lineHeight = 22.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
            )
            Chevron(rot, pal.mute.copy(alpha = 0.6f), 16.dp)
        }
        AnimatedVisibility(visible = open) {
            RichBody(body, c)
        }
    }
}

@Composable
fun GuideTab() {
    val pal = LocalPal.current
    val en = LocalLang.current == "en"
    val cols = listOf(Blue, Green, Orange, Pink, Teal, Indigo)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(tr("آموزش کامل", "Complete guide"), color = pal.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Group("") {
            TUTORIALS.forEachIndexed { i, t ->
                if (i > 0) HDivider(78.dp)
                AccRow(t.k, cols[i % cols.size], if (en) t.te else t.tf, if (en) t.be else t.bf, i == 0)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------- پشتیبانی ----------

@Composable
fun ContactRow(
    kind: String,
    c: Color,
    res: String,
    label: String,
    value: String,
    copyLabel: String,
    openIcon: String,
    openLabel: String,
    onCopy: () -> Unit,
    onOpen: () -> Unit
) {
    val pal = LocalPal.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        PicBadge(res, kind, c, 48.dp, 14.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = pal.soft, fontSize = 12.sp, lineHeight = 16.sp)
            Text(
                value, color = pal.ink, fontSize = 13.sp, lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassBtn("copy", copyLabel, onCopy)
                GlassBtn(openIcon, openLabel, onOpen)
            }
        }
    }
}

@Composable
fun SupportTab() {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val copied = tr("کپی شد", "Copied")
    val fail = tr("باز نشد", "Could not open")
    val subject = tr("پیام درباره‌ی نشانگر موس", "About Mouse Pointer")
    val copyLabel = tr("کپی", "Copy")
    val openLabel = tr("باز کردن", "Open")
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(tr("پشتیبانی", "Support"), color = pal.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            tr(
                "نظر، پیشنهاد یا گزارش مشکل داری؟ از روبیکا، وایب یا ایمیل پیام بده.",
                "Have feedback, ideas or a problem to report? Message us on Rubika, Vibe or by email."
            ),
            color = pal.mute, fontSize = 15.sp, lineHeight = 26.sp
        )
        Group(tr("ارتباط با ما", "Contact us"), 22.dp, true) {
            ContactRow(
                "chat", Blue, "ic_rubika", tr("روبیکا", "Rubika"), CHANNEL_ID,
                copyLabel, "open", openLabel,
                { copyText(ctx, CHANNEL_ID, copied) },
                { openUrl(ctx, RUBIKA_URL, fail) }
            )
            HDivider(78.dp)
            ContactRow(
                "chat", Green, "ic_vibe", tr("وایب", "Vibe"), CHANNEL_ID,
                copyLabel, "open", openLabel,
                { copyText(ctx, CHANNEL_ID, copied) },
                { openUrl(ctx, VIBE_URL, fail) }
            )
            HDivider(78.dp)
            ContactRow(
                "mail", Orange, "ic_gmail", tr("ایمیل", "Email"), SUPPORT_MAIL,
                copyLabel, "send", tr("ارسال", "Send"),
                { copyText(ctx, SUPPORT_MAIL, copied) },
                {
                    openIntent(
                        ctx,
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + SUPPORT_MAIL))
                            .putExtra(Intent.EXTRA_SUBJECT, subject),
                        fail
                    )
                }
            )
        }
        BazaarGroup()
        Text(tr("نشانگر موس، نسخه‌ی ۲٫۵", "Mouse Pointer, version 2.5"), color = pal.mute, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
    }
}
