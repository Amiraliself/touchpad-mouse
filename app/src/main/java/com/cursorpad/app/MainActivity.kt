package com.cursorpad.app

import android.Manifest
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// ---------- زبان ----------

val LocalLang = compositionLocalOf { "fa" }

@Composable
fun tr(fa: String, en: String): String = if (LocalLang.current == "en") en else fa

// ---------- رنگ‌ها ----------

private val Page = Color(0xFFF2F2F7)
private val Ink = Color(0xFF1C1C1E)
private val Mute = Color(0xFF8E8E93)
private val Hair = Color(0xFFE5E5EA)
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

private fun openBazaar(ctx: Context, action: String, uri: String, fail: String) {
    openIntent(ctx, Intent(action, Uri.parse(uri)).setPackage("com.farsitel.bazaar"), fail)
}

private fun notifAllowed(ctx: Context): Boolean {
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return nm.areNotificationsEnabled()
}

private fun hsvOf(c: Int): FloatArray {
    val a = FloatArray(3)
    android.graphics.Color.colorToHSV(c, a)
    return a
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(0, 0),
            navigationBarStyle = SystemBarStyle.light(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())
        )
        val prefs = Prefs(this)
        if (prefs.notif) askNotif()
        setContent {
            var lang by remember { mutableStateOf(prefs.lang) }
            CompositionLocalProvider(
                LocalLang provides lang,
                LocalLayoutDirection provides
                    (if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl)
            ) {
                MaterialTheme(colorScheme = lightColorScheme(primary = Blue, surface = Color.White)) {
                    App(prefs, tick.intValue, { l ->
                        lang = l
                        prefs.lang = l
                    }, { askNotif() })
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
fun App(p: Prefs, tick: Int, onLang: (String) -> Unit, askNotif: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var welcome by remember { mutableStateOf(!p.welcomeDone) }
    if (welcome) {
        Welcome(onLang) {
            p.welcomeDone = true
            welcome = false
        }
    } else {
        Column(Modifier.fillMaxSize().background(Page).statusBarsPadding()) {
            TopBar(onLang)
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> HomeTab(p, tick, askNotif)
                    1 -> GuideTab()
                    else -> SupportTab()
                }
            }
            BottomBar(tab) { tab = it }
        }
    }
}

@Composable
fun Badge(emoji: String, c: Color, size: Dp = 32.dp, font: TextUnit = 17.sp, radius: Dp = 9.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(radius)).background(c.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = font)
    }
}

@Composable
fun TopBar(onLang: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge("🖱️", Blue, 48.dp, 26.sp, 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("نشانگر موس", "Mouse Pointer"), color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(tr("موس و تاچ‌پد برای گوشی", "Mouse and touchpad for your phone"), color = Mute, fontSize = 13.sp)
        }
        LangPill(LocalLang.current, onLang)
    }
}

@Composable
fun LangPill(lang: String, onLang: (String) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(Modifier.clip(shape).background(Color.White).border(1.dp, Hair, shape).padding(2.dp)) {
        listOf("fa" to "فارسی", "en" to "EN").forEach { (code, label) ->
            val sel = lang == code
            Box(
                Modifier
                    .clip(shape)
                    .background(if (sel) Blue else Color.Transparent)
                    .clickable { onLang(code) }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(label, color = if (sel) Color.White else Mute, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BottomBar(sel: Int, onSel: (Int) -> Unit) {
    val items = listOf(
        Triple("⚙️", tr("تنظیمات", "Settings"), Blue),
        Triple("📖", tr("آموزش", "Guide"), Green),
        Triple("💬", tr("پشتیبانی", "Support"), Orange)
    )
    Column(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Hair))
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEachIndexed { i, item ->
                val on = i == sel
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) item.third.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onSel(i) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(item.first, fontSize = 21.sp)
                    Text(
                        item.second,
                        color = if (on) item.third else Mute,
                        fontSize = 12.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// ---------- اجزای مشترک ----------

@Composable
fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth()) {
        if (title.isNotBlank()) {
            Text(
                title.uppercase(), color = Mute, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
            )
        }
        Column(
            Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(Color.White),
            content = content
        )
    }
}

@Composable
fun HDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp).background(Hair))
}

@Composable
fun ToggleRow(emoji: String, c: Color, title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge(emoji, c)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = Ink, fontSize = 16.sp)
            if (sub != null) Text(sub, color = Mute, fontSize = 13.sp, lineHeight = 19.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Green,
                checkedThumbColor = Color.White,
                checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = Color(0xFFE0E0E5),
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun SliderRow(
    emoji: String,
    c: Color,
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(emoji, c)
            Spacer(Modifier.width(12.dp))
            Text(title, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            if (valueText.isNotEmpty()) {
                Text(valueText, color = Mute, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Blue,
                activeTrackColor = Blue,
                inactiveTrackColor = Hair
            )
        )
    }
}

@Composable
fun LinkRow(emoji: String, c: Color, title: String, sub: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge(emoji, c)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = Ink, fontSize = 16.sp)
            if (sub != null) Text(sub, color = Mute, fontSize = 13.sp, lineHeight = 19.sp)
        }
        Text(if (LocalLang.current == "en") "›" else "‹", color = Mute, fontSize = 24.sp)
    }
}

@Composable
fun LabelRow(emoji: String, c: Color, title: String, valueText: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge(emoji, c)
        Spacer(Modifier.width(12.dp))
        Text(title, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
        if (valueText.isNotEmpty()) {
            Text(valueText, color = Mute, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun Seg(options: List<String>, sel: Int, onSel: (Int) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(Color(0xFFEFEFF4)).padding(3.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == sel
            val bs = RoundedCornerShape(10.dp)
            Box(
                Modifier
                    .weight(1f)
                    .then(if (on) Modifier.shadow(1.dp, bs) else Modifier)
                    .clip(bs)
                    .background(if (on) Color.White else Color.Transparent)
                    .clickable { onSel(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    o, color = Ink, fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun Swatch(c: Color, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(c)
            .border(if (selected) 3.dp else 1.dp, if (selected) Ink else Hair, CircleShape)
            .clickable { onClick() }
    )
}

@Composable
fun ThemeSwatch(t: PadTheme, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(t.top).copy(alpha = 1f), Color(t.bottom).copy(alpha = 1f))))
            .border(if (selected) 3.dp else 1.dp, if (selected) Ink else Hair, shape)
            .clickable { onClick() }
    )
}

@Composable
fun SolidBtn(text: String, c: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(c).clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun TextBtn(text: String, onClick: () -> Unit) {
    Text(
        text, color = Blue, fontWeight = FontWeight.Bold, fontSize = 14.sp,
        modifier = Modifier.clickable { onClick() }.padding(horizontal = 10.dp, vertical = 8.dp)
    )
}

// ---------- خوش‌آمد ----------

@Composable
fun Welcome(onLang: (String) -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val lang = LocalLang.current
    var page by remember { mutableIntStateOf(0) }
    val fail = tr("باز نشد", "Could not open")
    val emojis = listOf("👋", "👆", "🔐", "🚀")
    val tints = listOf(Blue, Green, Orange, Pink)
    val titles = listOf(
        tr("به نشانگر موس خوش آمدی", "Welcome to Mouse Pointer"),
        tr("حرکات تاچ‌پد", "Touchpad gestures"),
        tr("چرا دسترسی‌پذیری؟", "Why Accessibility?"),
        tr("یک قدم مانده", "One last step")
    )
    val bodies = listOf(
        tr(
            "گوشی‌ات را مثل لپ‌تاپ با یک نشانگر واقعی و تاچ‌پد کنترل کن.",
            "Control your phone like a laptop, with a real cursor and a touchpad."
        ),
        tr(
            "☝️ یک انگشت: حرکت نشانگر\n👆 تپ: کلیک\n🫳 دو تپ و کشیدن: درگ\n✌️ دو انگشت: اسکرول و زوم\n🖱️ دکمه‌ی کلیک راست: پایین تاچ‌پد",
            "☝️ One finger: move the cursor\n👆 Tap: click\n🫳 Double-tap and drag: drag\n✌️ Two fingers: scroll and zoom\n🖱️ Right-click button: bottom of the pad"
        ),
        tr(
            "نمایش نشانگر روی همه‌ی برنامه‌ها و اجرای کلیک، اسکرول و زوم به‌جای انگشت تو فقط از راه «دسترسی‌پذیری» ممکن است.\n\n" +
                "🔒 برنامه اینترنت ندارد و هیچ اطلاعاتی ارسال یا ذخیره نمی‌کند.\n🔒 محتوای صفحه و چیزهایی که تایپ می‌کنی را نمی‌خواند.",
            "Showing a cursor over every app and performing clicks, scrolls and zoom for you is only possible through Accessibility.\n\n" +
                "🔒 The app has no internet access and never sends or stores your data.\n🔒 It does not read the screen or what you type."
        ),
        tr(
            "سرویس «نشانگر موس» را در تنظیمات دسترسی‌پذیری روشن کن.\n\nاگر گزینه خاکستری بود (اندروید ۱۳ به بالا): تنظیمات گوشی ← برنامه‌ها ← نشانگر موس ← سه‌نقطه‌ی بالا ← «اجازه‌ی تنظیمات محدودشده».",
            "Turn on the Mouse Pointer service in Accessibility settings.\n\nIf it is greyed out (Android 13+): Phone settings, Apps, this app, the three-dot menu, then Allow restricted settings."
        )
    )
    Column(Modifier.fillMaxSize().background(Page).systemBarsPadding().padding(24.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LangPill(lang, onLang)
            Text(tr("رد کردن", "Skip"), color = Mute, modifier = Modifier.clickable { onDone() }.padding(8.dp))
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(120.dp).clip(CircleShape).background(tints[page].copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Text(emojis[page], fontSize = 56.sp) }
            Spacer(Modifier.height(24.dp))
            Text(titles[page], color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(bodies[page], color = Mute, fontSize = 16.sp, lineHeight = 27.sp, modifier = Modifier.fillMaxWidth())
            if (page == 3) {
                Spacer(Modifier.height(20.dp))
                SolidBtn(tr("باز کردن تنظیمات دسترسی‌پذیری", "Open Accessibility settings"), Blue, Modifier.fillMaxWidth()) {
                    openIntent(ctx, Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS), fail)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0..3) {
                Box(
                    Modifier
                        .height(7.dp)
                        .width(if (i == page) 24.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (i == page) tints[page] else Hair)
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
fun HomeTab(p: Prefs, tick: Int, askNotif: () -> Unit) {
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val active = remember(tick) { MouseService.instance != null }
    val allowed = remember(tick) { notifAllowed(ctx) }
    val fail = tr("باز نشد", "Could not open")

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
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        if (!active) {
            val ws = RoundedCornerShape(20.dp)
            Column(
                Modifier.fillMaxWidth().clip(ws).background(Color(0xFFFFF3E0))
                    .border(1.dp, Color(0xFFFFD699), ws).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("⚠️", Orange)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("سرویس دسترسی‌پذیری فعال نیست", "Accessibility service is off"), color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Text(
                    tr(
                        "یک‌بار باید سرویس «نشانگر موس» را در تنظیمات دسترسی‌پذیری روشن کنی. اگر گزینه خاکستری بود: تنظیمات ← برنامه‌ها ← نشانگر موس ← سه‌نقطه‌ی بالا ← «اجازه‌ی تنظیمات محدودشده».",
                        "Turn on the Mouse Pointer service once in Accessibility settings. If it is greyed out: Settings, Apps, this app, the three-dot menu, Allow restricted settings."
                    ),
                    color = Mute, fontSize = 13.sp, lineHeight = 20.sp
                )
                SolidBtn(tr("باز کردن تنظیمات دسترسی‌پذیری", "Open Accessibility settings"), Orange, Modifier.fillMaxWidth()) {
                    openIntent(ctx, Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS), fail)
                }
            }
        }

        Group("") {
            ToggleRow(
                "🖱️", Blue,
                tr("نشانگر و تاچ‌پد", "Pointer and touchpad"),
                when {
                    !active -> tr("سرویس دسترسی‌پذیری فعال نیست", "Accessibility service is off")
                    enabled -> tr("روشن است", "On")
                    else -> tr("خاموش است", "Off")
                },
                enabled
            ) { enabled = it; p.enabled = it }
            HDivider()
            ToggleRow(
                "🎥", Red,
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
                            Box(
                                Modifier.weight(1f).height(62.dp).clip(bs)
                                    .background(Brush.linearGradient(listOf(Color(0xFFBFDBFE), Color(0xFFBBF7D0))))
                                    .border(if (sel) 3.dp else 1.dp, if (sel) Blue else Hair, bs)
                                    .clickable { shape = i; p.shape = i }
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
                    Badge("🎨", Pink)
                    Spacer(Modifier.width(12.dp))
                    Text(tr("رنگ نشانگر", "Cursor color"), color = Ink, fontSize = 16.sp)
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
            SliderRow("🌈", Orange, tr("رنگ دلخواه", "Custom hue"), "", hue, 0f..360f) {
                hue = it
                cColor = Color.hsv(hue, 1f, bri).toArgb()
                p.cursorColor = cColor
            }
            SliderRow("💡", Yellow, tr("روشنی رنگ", "Color brightness"), "", bri, 0.3f..1f) {
                bri = it
                cColor = Color.hsv(hue, 1f, bri).toArgb()
                p.cursorColor = cColor
            }
            HDivider()
            SliderRow("📏", Blue, tr("اندازه", "Size"), "${curSize.roundToInt()}", curSize, 14f..64f) {
                curSize = it; p.sizeDp = it.roundToInt()
            }
            SliderRow("👁️", Teal, tr("شفافیت", "Opacity"), "${curAlpha.roundToInt()}%", curAlpha, 20f..100f) {
                curAlpha = it; p.cursorAlpha = it.roundToInt()
            }
            HDivider()
            ToggleRow("🌓", Indigo, tr("سایه", "Shadow"), tr("دیده شدن روی زمینه‌های روشن و تیره", "Easier to see on light and dark backgrounds"), shadow) {
                shadow = it; p.shadow = it
            }
            HDivider()
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("✨", Orange)
                    Spacer(Modifier.width(12.dp))
                    Text(tr("انیمیشن کلیک", "Click animation"), color = Ink, fontSize = 16.sp)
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
            SliderRow("⚡", Orange, tr("سرعت نشانگر", "Cursor speed"), String.format("%.1f", speed), speed, 0.5f..6f) {
                speed = it; p.speed = it
            }
            HDivider()
            ToggleRow("🚀", Red, tr("شتاب", "Acceleration"), tr("حرکت آهسته دقیق، حرکت تند دور", "Slow is precise, fast goes far"), accel) {
                accel = it; p.accel = it
            }
            HDivider()
            ToggleRow("📳", Pink, tr("لرزش هنگام کلیک", "Vibrate on click"), null, haptic) { haptic = it; p.haptic = it }
            HDivider()
            ToggleRow("🖱️", Blue, tr("دکمه‌ی کلیک راست", "Right-click button"), tr("پایین سمت راست تاچ‌پد (لمس طولانی)", "Bottom-right of the pad (long press)"), rightBtn) {
                rightBtn = it; p.rightBtn = it
            }
            HDivider()
            ToggleRow(
                "↔️", Teal, tr("سوایپ از لبه‌ها", "Edge swipes"),
                tr("چپ/راست: بازگشت، پایین: هوم، پایین و نگه‌داشتن: برنامه‌های اخیر", "Left/right: back, bottom: home, bottom and hold: recents"),
                edge
            ) { edge = it; p.edge = it }
            HDivider()
            SliderRow("✋", Indigo, tr("تأخیر قبل از درگ", "Drag hold delay"), "${dragHold.roundToInt()} ms", dragHold, 0f..1000f) {
                dragHold = it; p.dragHold = it.roundToInt()
            }
        }

        Group(tr("اسکرول و زوم", "Scroll and zoom")) {
            ToggleRow(
                "🔄", Green, tr("جهت اسکرول برعکس", "Reverse scroll direction"),
                tr("خاموش: مثل گوشی، روشن: مثل ویندوز", "Off: phone style, On: Windows style"),
                scrollRev
            ) { scrollRev = it; p.scrollReverse = it }
            HDivider()
            SliderRow("📜", Orange, tr("حساسیت اسکرول", "Scroll sensitivity"), String.format("%.1f", scrollSens), scrollSens, 0.4f..3f) {
                scrollSens = it; p.scrollSens = it
            }
            Text(
                tr("اسکرول و زوم بعد از برداشتن انگشت‌ها از تاچ‌پد اجرا می‌شوند.", "Scroll and zoom run after you lift your fingers from the pad."),
                color = Mute, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            )
        }

        Group(tr("تاچ‌پد", "Touchpad")) {
            SliderRow("👁️", Teal, tr("شفافیت", "Opacity"), "${padAlpha.roundToInt()}%", padAlpha, 0f..100f) {
                padAlpha = it; p.padAlpha = it.roundToInt()
            }
            if (padAlpha < 4f) {
                Text(
                    tr("تاچ‌پد نامرئی است ولی همچنان کار می‌کند.", "The pad is invisible but still works."),
                    color = Orange, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                )
            }
            HDivider()
            SliderRow("📐", Blue, tr("اندازه", "Size"), "${padWidth.roundToInt()}", padWidth, 160f..380f) {
                padWidth = it; p.padWidthDp = it.roundToInt()
            }
            HDivider()
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val cur = Themes.pad[theme.coerceIn(0, Themes.pad.size - 1)]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("🎨", Pink)
                    Spacer(Modifier.width(12.dp))
                    Text(tr("رنگ تاچ‌پد", "Pad color"), color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text(if (lang == "en") cur.en else cur.name, color = Mute, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
            ToggleRow("🔒", Red, tr("قفل جای تاچ‌پد", "Lock pad position"), tr("با کشیدن اتفاقی جابه‌جا نشود", "Prevents accidental moving"), locked) {
                locked = it; p.padLocked = it
            }
        }

        Group(tr("اعلان و ماندگاری", "Notification and keep-alive")) {
            ToggleRow(
                "🔔", Red, tr("نمایش اعلان روشن/خاموش", "Show on/off notification"),
                tr("یک اعلان ثابت با دکمه‌ی روشن و خاموش کردن نشانگر", "A persistent notification with an on/off button"),
                notif
            ) {
                notif = it
                p.notif = it
                if (it) askNotif()
            }
            if (notif && !allowed) {
                HDivider()
                LinkRow(
                    "🚫", Orange, tr("اجازه‌ی اعلان داده نشده", "Notifications are blocked"),
                    tr("برای دیدن اعلان، اجازه‌ی اعلان را در تنظیمات روشن کن", "Turn notifications on in system settings to see it")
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
            LinkRow("🔋", Green, tr("تنظیمات باتری", "Battery settings"), tr("برای این برنامه «بدون محدودیت» را انتخاب کن", "Set this app to No restrictions")) {
                openIntent(ctx, Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), fail)
            }
            HDivider()
            LinkRow("ℹ️", Blue, tr("اطلاعات برنامه", "App info"), null) {
                openIntent(
                    ctx,
                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)),
                    fail
                )
            }
        }

        BazaarGroup()

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFDCE8FA))
                .clickable { showDialog = true }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "🔄  " + tr("بازیابی همه‌ی تنظیمات", "Reset all settings"),
                color = Blue, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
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
    Group(tr("بازار", "Bazaar")) {
        LinkRow(
            "⭐", Yellow, tr("امتیاز و نظر در بازار", "Rate and review on Bazaar"),
            tr("اگر برنامه به کارت اومده، نظرت برای ما ارزشمنده", "If you like the app, your review means a lot")
        ) { openBazaar(ctx, Intent.ACTION_EDIT, "bazaar://details?id=" + ctx.packageName, miss) }
        HDivider()
        LinkRow("📱", Blue, tr("صفحه‌ی برنامه در بازار", "App page on Bazaar"), null) {
            openBazaar(ctx, Intent.ACTION_VIEW, "bazaar://details?id=" + ctx.packageName, miss)
        }
        HDivider()
        LinkRow("🧩", Green, tr("برنامه‌های دیگر ما", "More apps from us"), null) {
            openBazaar(ctx, Intent.ACTION_VIEW, "bazaar://collection?slug=by_author&aid=931622196156", miss)
        }
    }
}

// ---------- آموزش ----------

private class Tut(val e: String, val tf: String, val te: String, val bf: String, val be: String)

private val TUTORIALS = listOf(
    Tut(
        "🚀", "شروع سریع", "Quick start",
        "۱) برنامه را باز کن.\n" +
            "۲) در تنظیمات دسترسی‌پذیری گوشی، سرویس «نشانگر موس» را روشن کن (دکمه‌اش در برنامه هست).\n" +
            "۳) اگر گزینه خاکستری بود (اندروید ۱۳ به بالا): تنظیمات گوشی ← برنامه‌ها ← نشانگر موس ← سه‌نقطه‌ی بالا ← «اجازه‌ی تنظیمات محدودشده»، بعد دوباره روشنش کن.\n" +
            "۴) به برنامه برگرد؛ نشانگر و تاچ‌پد روی صفحه ظاهر می‌شوند.\n\nاین کار فقط یک‌بار لازم است.",
        "1) Open the app.\n" +
            "2) In your phone's Accessibility settings, turn on the Mouse Pointer service (the app has a button for it).\n" +
            "3) If it is greyed out (Android 13+): Phone settings, Apps, this app, three-dot menu, Allow restricted settings, then turn it on again.\n" +
            "4) Go back to the app; the cursor and touchpad appear on screen.\n\nYou only do this once."
    ),
    Tut(
        "👆", "حرکات تاچ‌پد", "Touchpad gestures",
        "• یک انگشت: حرکت نشانگر\n• تپ: کلیک\n• دو تپ و بعد کشیدن (تپ دوم را نگه دار و بکش): درگ\n• دو تپ سریع بدون کشیدن: دابل‌کلیک\n• تپ دو انگشتی: لمس طولانی\n• دکمه‌ی «کلیک راست» پایین سمت راست تاچ‌پد: لمس طولانی (اندروید کلیک راست واقعی ندارد)\n• کشیدن دو انگشت: اسکرول\n• جمع یا باز کردن دو انگشت: زوم",
        "• One finger: move the cursor\n• Tap: click\n• Double-tap and drag (hold the second tap): drag\n• Fast double-tap without dragging: double click\n• Two-finger tap: long press\n• Right-click button at the pad's bottom-right: long press (Android has no real right-click)\n• Two-finger drag: scroll\n• Pinch or spread two fingers: zoom"
    ),
    Tut(
        "📜", "اسکرول، درگ و زوم", "Scroll, drag and zoom",
        "اندروید در بیشتر گوشی‌ها اجازه نمی‌دهد وقتی انگشتت روی تاچ‌پد است، لمس شبیه‌سازی‌شده هم‌زمان اجرا شود. برای همین اسکرول، درگ و زوم بعد از برداشتن انگشت اجرا می‌شوند.\n\nاسکرول: دو انگشت را بکش و رها کن. با «حساسیت اسکرول» مقدارش را تنظیم کن و با «جهت اسکرول برعکس» جهت را مثل ویندوز کن.\n\nدرگ: «تأخیر قبل از درگ» مدت نگه‌داشتن اولیه است. برای انتخاب متن و جابه‌جایی آیکون حدود ۴۵۰ میلی‌ثانیه خوب است.\n\nزوم: دو انگشت را از هم دور یا نزدیک کن و رها کن.",
        "On most phones Android does not allow a simulated touch while your real finger is on the pad. So scroll, drag and zoom run after you lift your fingers.\n\nScroll: drag two fingers and release. Adjust it with Scroll sensitivity, and flip the direction with Reverse scroll direction.\n\nDrag: Drag hold delay is the initial hold time. About 450 ms works for selecting text and moving icons.\n\nZoom: spread or pinch two fingers and release."
    ),
    Tut(
        "↔️", "سوایپ لبه‌ها", "Edge swipes",
        "اگر روشن باشد:\n• شروع از لبه‌ی چپ یا راست تاچ‌پد و کشیدن به داخل: بازگشت\n• شروع از لبه‌ی پایین و کشیدن به بالا: هوم\n• همان کشیدن و چند لحظه نگه‌داشتن قبل از برداشتن انگشت: برنامه‌های اخیر\n\nاگر اتفاقی فعال می‌شوند، خاموشش کن.",
        "When enabled:\n• Start at the pad's left or right edge and swipe inward: Back\n• Start at the bottom edge and swipe up: Home\n• Same swipe, then hold briefly before lifting: Recents\n\nTurn it off if it triggers by accident."
    ),
    Tut(
        "🧲", "جابه‌جایی و قفل تاچ‌پد", "Moving and locking the pad",
        "نوار باریک بالای تاچ‌پد را بگیر و بکش تا جابه‌جا شود. جای حالت عمودی و افقی جدا ذخیره می‌شود.\n\nبا «قفل جای تاچ‌پد» دیگر با کشیدن اتفاقی جابه‌جا نمی‌شود. نشانگر نمی‌تواند از صفحه‌ی گوشی بیرون برود.",
        "Grab the thin bar at the top of the pad and drag to move it. Portrait and landscape positions are saved separately.\n\nLock pad position stops accidental moves. The cursor can never leave the phone screen."
    ),
    Tut(
        "🎨", "نشانگر: شکل و رنگ", "Cursor: shape and color",
        "• شکل: ۸ مدل\n• رنگ: ۲۰ رنگ آماده یا رنگ دلخواه با دو نوار «رنگ دلخواه» و «روشنی». حاشیه‌ی نشانگر خودکار سیاه یا سفید می‌شود تا همیشه دیده شود.\n• اندازه، شفافیت و سایه\n• انیمیشن کلیک: خاموش، حلقه یا ضربه، با ۶ رنگ\n• شتاب: حرکت آهسته دقیق و حرکت تند دور، مثل لپ‌تاپ",
        "• Shape: 8 styles\n• Color: 20 presets or any color with the Custom hue and Brightness sliders. The outline automatically turns black or white so the cursor stays visible.\n• Size, opacity and shadow\n• Click animation: off, ring or pulse, in 6 colors\n• Acceleration: slow is precise, fast goes far, like a laptop"
    ),
    Tut(
        "🖼️", "رنگ و شفافیت تاچ‌پد", "Pad color and opacity",
        "۲۶ رنگ آماده داری. شفافیت را تا ۰٪ می‌توانی پایین بیاوری؛ تاچ‌پد نامرئی است ولی همچنان کار می‌کند. اگر جایش را فراموش کردی، شفافیت را از برنامه بالا ببر.",
        "There are 26 color themes. You can lower the opacity to 0%; the pad is then invisible but still works. If you forget where it is, raise the opacity in the app."
    ),
    Tut(
        "🎥", "ضبط صفحه", "Screen recording",
        "برای فیلم‌برداری «حالت ضبط» را روشن کن (از برنامه یا کاشی سریع «حالت ضبط»). تاچ‌پد نامرئی می‌شود ولی همچنان کار می‌کند و فقط نشانگر در فیلم دیده می‌شود. بعد از ضبط خاموشش کن.",
        "Before recording, turn on Record mode (in the app or with the Record mode quick tile). The pad becomes invisible but keeps working, and only the cursor appears in the video. Turn it off afterwards."
    ),
    Tut(
        "🔔", "اعلان و میانبرها", "Notification and shortcuts",
        "• اعلان: در بخش «اعلان و ماندگاری» می‌توانی نمایش اعلان روشن/خاموش را روشن یا خاموش کنی. اندروید ۱۳ به بالا برای نمایش اعلان اجازه می‌خواهد. اگر اعلان را پاک کنی، چند لحظه بعد دوباره ظاهر می‌شود (مگر اینکه نمایش اعلان را خاموش کرده باشی).\n• کاشی‌های سریع: پرده‌ی تنظیمات سریع ← ویرایش (مداد) ← کاشی‌های «نشانگر موس» و «حالت ضبط» را به بالا بکش.",
        "• Notification: in Notification and keep-alive you can turn the on/off notification on or off. Android 13+ asks for permission to show it. If you swipe it away it comes back shortly (unless you turned the notification off).\n• Quick tiles: open Quick Settings, tap Edit (pencil) and drag the Mouse Pointer and Record mode tiles up."
    ),
    Tut(
        "🔋", "خاموش نشدن با بستن برنامه", "Keeping it running",
        "بستن ساده‌ی برنامه مشکلی ایجاد نمی‌کند. ولی ضربدر (پاک‌سازی همه) در لیست برنامه‌های اخیر بعضی گوشی‌ها (مثل شیائومی) برنامه را کامل می‌بندد و اندروید سرویس دسترسی‌پذیری را هم خاموش می‌کند. برای جلوگیری:\n\n۱) برنامه را در لیست برنامه‌های اخیر قفل کن (انگشت را روی کارت برنامه نگه دار ← Lock).\n۲) در تنظیمات باتری برای این برنامه «بدون محدودیت» را انتخاب کن.\n۳) در شیائومی: «شروع خودکار» (Autostart) را روشن کن.",
        "Simply swiping the app away is fine. But on some phones (like Xiaomi) the X (clear all) button in recents kills the app and Android turns the accessibility service off too. To prevent this:\n\n1) Lock the app in recents (long-press its card, Lock).\n2) In battery settings set this app to No restrictions.\n3) On Xiaomi: enable Autostart for the app."
    ),
    Tut(
        "🔒", "حریم خصوصی", "Privacy",
        "برنامه به اینترنت دسترسی ندارد و هیچ اطلاعاتی ارسال یا ذخیره نمی‌کند. محتوای صفحه و چیزهایی که تایپ می‌کنی را نمی‌خواند. دسترسی‌پذیری فقط برای کشیدن نشانگر روی برنامه‌ها و اجرای کلیک، اسکرول، درگ و زوم به‌جای انگشت تو لازم است.",
        "The app has no internet access and never sends or stores your data. It does not read the screen or what you type. Accessibility is only used to draw the cursor over apps and to perform clicks, scrolls, drags and zoom for you."
    ),
    Tut(
        "🛠️", "رفع مشکل", "Troubleshooting",
        "• نشانگر نمی‌آید: سرویس دسترسی‌پذیری و کلید روشن/خاموش را بررسی کن.\n• کلیک کار نمی‌کند: سرویس را یک‌بار از تنظیمات دسترسی‌پذیری خاموش و روشن کن.\n• درگ کار نکرد: «تأخیر قبل از درگ» را کم یا زیاد کن.\n• اعلان نمی‌آید: اجازه‌ی اعلان و کلید نمایش اعلان را بررسی کن.\n• بعضی برنامه‌ها (مثل بانک‌ها) لمس شبیه‌سازی‌شده را مسدود می‌کنند.\n• اگر چیزی درست نشد، از بخش «پشتیبانی» پیام بده.",
        "• No cursor: check the accessibility service and the on/off switch.\n• Clicks don't work: turn the service off and on in Accessibility settings.\n• Drag fails: raise or lower Drag hold delay.\n• No notification: check the notification permission and the Show notification switch.\n• Some apps (like banking apps) block simulated touches.\n• Still stuck? Message us from the Support tab."
    )
)

@Composable
fun AccRow(emoji: String, c: Color, title: String, body: String, startOpen: Boolean) {
    var open by remember { mutableStateOf(startOpen) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Badge(emoji, c)
            Spacer(Modifier.width(12.dp))
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(if (open) "−" else "+", color = Blue, fontSize = 22.sp)
        }
        if (open) {
            Text(
                body, color = Mute, fontSize = 14.sp, lineHeight = 24.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
fun GuideTab() {
    val en = LocalLang.current == "en"
    val cols = listOf(Blue, Green, Orange, Pink, Teal, Indigo)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(tr("📖 آموزش کامل", "📖 Complete guide"), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Group("") {
            TUTORIALS.forEachIndexed { i, t ->
                if (i > 0) HDivider()
                AccRow(t.e, cols[i % cols.size], if (en) t.te else t.tf, if (en) t.be else t.bf, i == 0)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------- پشتیبانی ----------

@Composable
fun ContactRow(
    emoji: String,
    c: Color,
    label: String,
    value: String,
    copyLabel: String,
    openLabel: String,
    onCopy: () -> Unit,
    onOpen: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Badge(emoji, c, 40.dp, 20.sp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Mute, fontSize = 12.sp)
            Text(value, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        TextBtn(copyLabel) { onCopy() }
        TextBtn(openLabel) { onOpen() }
    }
}

@Composable
fun SupportTab() {
    val ctx = LocalContext.current
    val copied = tr("کپی شد", "Copied")
    val fail = tr("باز نشد", "Could not open")
    val subject = tr("پیام درباره‌ی نشانگر موس", "About Mouse Pointer")
    val copyLabel = tr("کپی", "Copy")
    val openLabel = tr("باز کردن", "Open")
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(tr("💬 پشتیبانی", "💬 Support"), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            tr(
                "نظر، پیشنهاد یا گزارش مشکل داری؟ از روبیکا یا ایمیل پیام بده.",
                "Have feedback, ideas or a problem to report? Message us on Rubika or by email."
            ),
            color = Mute, fontSize = 15.sp, lineHeight = 24.sp
        )
        Group(tr("ارتباط با ما", "Contact us")) {
            ContactRow("💬", Blue, "Rubika", "@Amirali_asli_1", copyLabel, openLabel,
                { copyText(ctx, "@Amirali_asli_1", copied) },
                { openIntent(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://rubika.ir/Amirali_asli_1")), fail) })
            HDivider()
            ContactRow("💬", Pink, "Rubika", "@BaLe_KaBiR", copyLabel, openLabel,
                { copyText(ctx, "@BaLe_KaBiR", copied) },
                { openIntent(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://rubika.ir/BaLe_KaBiR")), fail) })
            HDivider()
            ContactRow("✉️", Orange, tr("ایمیل", "Email"), "ameraliking2@gmail.com", copyLabel, tr("ارسال", "Send"),
                { copyText(ctx, "ameraliking2@gmail.com", copied) },
                {
                    openIntent(
                        ctx,
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:ameraliking2@gmail.com"))
                            .putExtra(Intent.EXTRA_SUBJECT, subject),
                        fail
                    )
                })
        }
        BazaarGroup()
        Text(tr("نشانگر موس، نسخه‌ی ۲٫۲", "Mouse Pointer, version 2.2"), color = Mute, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
    }
}
