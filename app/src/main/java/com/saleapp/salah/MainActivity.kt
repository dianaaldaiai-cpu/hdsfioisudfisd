package com.saleapp.salah

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val Bg get() = Th.bgBottom
private val Sky get() = Th.bgTop
private val CardC get() = Color(0xFF121B33).copy(alpha = Th.cardAlpha)
private val Card2 = Color(0xFF182446)
private val LineC = Color(0xFF24325A)
private val Gold get() = Th.accent
private val Mute = Color(0xFF9AA6C2)
private val Ok = Color(0xFF7FD8CC)

val duaLines = listOf(
    "أَسْتَغْفِرُ اللَّهَ (ثلاث مرات)",
    "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
    "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
    "سُبْحَانَ اللَّهِ (33)، الْحَمْدُ لِلَّهِ (33)، اللَّهُ أَكْبَرُ (33)",
    "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
)

private val cities = listOf(
    Place(24.7136, 46.6753, "الرياض"), Place(21.3891, 39.8579, "مكة المكرمة"), Place(24.5247, 39.5692, "المدينة المنورة"),
    Place(21.4858, 39.1925, "جدة"), Place(25.2048, 55.2708, "دبي"), Place(29.3759, 47.9774, "الكويت"),
    Place(31.9454, 35.9284, "عمّان"), Place(33.3152, 44.3661, "بغداد"), Place(30.0444, 31.2357, "القاهرة"),
    Place(34.0522, -118.2437, "لوس أنجلوس"), Place(40.7128, -74.006, "نيويورك"), Place(42.3223, -83.1763, "ديربورن"),
)

class MainActivity : ComponentActivity() {
    private lateinit var model: Model

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        UiStore.init(this)
        CrashLog.read(this)?.let { showCrash(it); return }
        model = Model(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        Scheduler.scheduleAll(this)
        setContent {
            val dens = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(dens.density, dens.fontScale * Th.fontScale),
            ) {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = Gold, onPrimary = Color.Black, background = Bg, surface = Bg,
                        onSurface = Color.White, onBackground = Color.White,
                    )
                ) { Surface(color = Bg, contentColor = Color.White) { SalahApp(model) } }
            }
        }
    }

    private fun showCrash(text: String) {
        val tv = android.widget.TextView(this).apply {
            this.text = "صار خطأ في المرة الماضية. صوّر هذي الشاشة وأرسلها للمطور:\n\n" + text.take(3500)
            textSize = 12f; setTextIsSelectable(true); setTextColor(0xFFFFFFFF.toInt()); setPadding(32, 32, 32, 32)
            layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
        }
        val btn = android.widget.Button(this).apply {
            this.text = "حاول افتح التطبيق من جديد"
            setOnClickListener { CrashLog.clear(this@MainActivity); recreate() }
        }
        val box = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(0xFF0A1224.toInt()); setPadding(0, 96, 0, 0)
            addView(btn); addView(tv)
        }
        setContentView(android.widget.ScrollView(this).apply { addView(box) })
    }

    override fun onResume() {
        super.onResume()
        if (!::model.isInitialized) return
        model.reload()
        Scheduler.scheduleAll(this)
    }
}

@Composable
private fun T(
    text: String, size: Int = 16, color: Color = Color.White, bold: Boolean = false,
    align: TextAlign? = null, modifier: Modifier = Modifier, serif: Boolean = false, line: Int = 0,
) = Text(
    text, color = color, fontSize = size.sp, textAlign = align, modifier = modifier,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    fontFamily = if (serif) FontFamily.Serif else FontFamily.Default,
    lineHeight = if (line > 0) line.sp else 20.sp * (size / 14f).coerceAtLeast(1f),
)

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val s = RoundedCornerShape(22.dp)
    Column(modifier.fillMaxWidth().clip(s).background(CardC).border(1.dp, LineC, s).padding(16.dp)) { content() }
}

@Composable
private fun Pill(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) Gold else Card2).clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { T(text, 14, if (selected) Color.Black else Color.White, bold = selected) }
}

private fun fmtTime(ms: Long, tz: java.util.TimeZone): String {
    val f = SimpleDateFormat("h:mm a", Locale.forLanguageTag("ar-SA-u-nu-latn")); f.timeZone = tz
    return f.format(java.util.Date(ms))
}

private fun hijri(ms: Long): String = try {
    val f = android.icu.text.SimpleDateFormat("EEEE، d MMMM y", Locale.forLanguageTag("ar-SA-u-ca-islamic-umalqura-nu-latn"))
    f.format(java.util.Date(ms))
} catch (e: Exception) { "" }

@Composable
fun SalahApp(model: Model) {
    var tab by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var maint by remember { mutableStateOf<Remote.Cfg?>(null) }
    var reminder by remember { mutableStateOf<Ev?>(null) }
    var snoozed by remember { mutableLongStateOf(0L) }
    var ping by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    LaunchedEffect(Unit) { if (Remote.enabled) while (true) { Remote.fetch()?.let { maint = it }; delay(60_000) } }
    LaunchedEffect(Unit) { while (true) { UiStore.poll(); delay(8_000) } }
    LaunchedEffect(Th.pingId) { if (Th.online) UiStore.takePing()?.let { ping = it } }
    LaunchedEffect(Th.showAzkar) { if (!Th.showAzkar && tab == 1) tab = 0 }

    val st = model.state(now)
    LaunchedEffect(now / 5000) {
        val c = st.cur
        if (reminder == null && now > snoozed && c != null && now - c.at < 3_600_000L && c.id !in model.done) reminder = c
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Sky, Bg)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
            when (tab) {
                0 -> TodayScreen(model, st, now)
                1 -> AzkarScreen()
                else -> SettingsScreen(model)
            }
            Spacer(Modifier.height(110.dp))
        }
        TabBar(tab, Th.showAzkar) { tab = it }
        reminder?.let { r ->
            ReminderScreen(r, model, onSnooze = { snoozed = System.currentTimeMillis() + 300_000L; reminder = null }, onClose = { reminder = null })
        }
        ping?.let { PingScreen(it) { ping = null } }
        if (Th.maintenance) MaintenanceScreen(Th.maintMsg) {}
        else maint?.takeIf { it.on }?.let { MaintenanceScreen(it.message) { /* next poll updates */ } }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.TabBar(sel: Int, showAzkar: Boolean, onSel: (Int) -> Unit) {
    val items = listOf(0 to "اليوم", 1 to "الأذكار", 2 to "الإعدادات").filter { showAzkar || it.first != 1 }
    val s = RoundedCornerShape(32.dp)
    Row(
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp)
            .clip(s).background(Color(0xFF121B33).copy(alpha = Th.barAlpha)).border(1.dp, LineC, s).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (i, t) ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(26.dp))
                    .background(if (sel == i) Gold.copy(alpha = 0.2f) else Color.Transparent)
                    .clickable { onSel(i) }.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) { T(t, 14, if (sel == i) Gold else Mute, bold = sel == i) }
        }
    }
}

@Composable
private fun TodayScreen(model: Model, st: St, now: Long) {
    var vi by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column {
            T(Th.title, 26, bold = true)
            T(hijri(now), 13, Mute)
        }
        Box(Modifier.clip(CircleShape).background(Card2).padding(horizontal = 12.dp, vertical = 4.dp)) { T(model.place.name, 13, Mute) }
    }

    if (Th.banner.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Card { T(Th.banner, 15, Gold) }
    }

    // ring
    val total = (st.next.at - st.prev.at).toFloat()
    val p = ((now - st.prev.at) / total).coerceIn(0f, 1f)
    val s = maxOf(0L, (st.next.at - now) / 1000)
    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(236.dp)) {
                val sw = 7.dp.toPx()
                val tl = Offset(sw / 2, sw / 2); val sz = Size(size.width - sw, size.height - sw)
                drawArc(LineC, 0f, 360f, false, tl, sz, style = Stroke(sw))
                drawArc(Gold, -90f, 360f * p, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T("الصلاة الجاية", 12, Mute)
                T(st.next.p.ar, 30, Gold, bold = true)
                T("%02d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60), 34, bold = true)
                T(fmtTime(st.next.at, model.tz), 13, Mute)
            }
        }
    }

    // verse
    val key = st.cur?.takeIf { now - it.at < 90 * 60_000L }?.p?.key ?: st.next.p.key
    var list = allVerses.filter { key in it.tags }
    if (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY)
        list = listOf(Verse("الكهف", "سورة كاملة", "", "اليوم جمعة، والسنة قراءة سورة الكهف فيه.", emptyList())) + list
    val v = list[vi % maxOf(1, list.size)]
    if (Th.showVerse) Card {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            T("اقرأ الحين", 18, bold = true)
            Pill("غيرها") { vi++ }
        }
        T("سورة ${v.surah} • ${v.ayah}", 13, Gold)
        Spacer(Modifier.height(6.dp))
        T(if (v.text.isEmpty()) "اقرأها كاملة من مصحفك" else v.text, 22, serif = true, line = 38)
        Spacer(Modifier.height(4.dp))
        T(v.why, 13, Mute)
    }
    if (Th.showVerse) Spacer(Modifier.height(14.dp))

    // times
    Card {
        T("مواقيت اليوم", 18, bold = true)
        Spacer(Modifier.height(6.dp))
        st.today.forEach { e ->
            val cur = st.cur?.id == e.id
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                T(e.p.ar, 16, if (cur) Gold else Color.White, bold = cur, modifier = Modifier.weight(1f))
                T(fmtTime(e.at, model.tz), 15, Mute)
                Spacer(Modifier.width(10.dp))
                if (e.p.isPrayer && e.at <= now) {
                    val d = e.id in model.done
                    Box(
                        Modifier.width(84.dp).clip(RoundedCornerShape(10.dp)).background(if (d) Ok else Card2)
                            .clickable { if (d) model.unmarkDone(e.id) else model.markDone(e.id) }.padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) { T(if (d) "✓ صليت" else "صليت؟", 13, if (d) Color.Black else Color.White, bold = true) }
                } else Spacer(Modifier.width(84.dp))
            }
        }
    }
}

@Composable
private fun AzkarScreen() {
    T("أذكار بعد الصلاة", 26, bold = true)
    Spacer(Modifier.height(14.dp))
    Card {
        duaLines.forEach { T(it, 21, align = TextAlign.Center, serif = true, line = 36, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) }
    }
    Spacer(Modifier.height(8.dp))
    T("تأكد من النص من مصحفك وكتب الأذكار.", 13, Mute)
}

private fun fetchLocation(ctx: Context, cb: (Place?) -> Unit) {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        .firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
    if (provider == null) { cb(null); return }
    try {
        val cancel: android.os.CancellationSignal? = null
        val consumer = androidx.core.util.Consumer<android.location.Location> { loc ->
            cb(loc?.let { Place(it.latitude, it.longitude, "موقعي") })
        }
        LocationManagerCompat.getCurrentLocation(lm, provider, cancel, ContextCompat.getMainExecutor(ctx), consumer)
    } catch (e: SecurityException) { cb(null) }
}

@Composable
private fun SettingsScreen(model: Model) {
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("%.4f".format(Locale.US, model.place.lat)) }
    var lng by remember { mutableStateOf("%.4f".format(Locale.US, model.place.lng)) }
    fun use(p: Place) {
        model.updatePlace(p); lat = "%.4f".format(Locale.US, p.lat); lng = "%.4f".format(Locale.US, p.lng)
    }
    val locAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) fetchLocation(ctx) { p -> if (p != null) { use(p); msg = "تم تحديد موقعك." } else msg = "ما قدرت أحدد موقعك. فعّل الموقع أو اكتب الإحداثيات." }
        else msg = "ما أعطيت إذن الموقع. اختر مدينة أو اكتب الإحداثيات."
    }
    val notifAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        msg = if (ok) "تم تفعيل الإشعارات." else "الإشعارات غير مفعلة."
    }

    T("الإعدادات", 26, bold = true)
    Spacer(Modifier.height(14.dp))
    var srv by remember { mutableStateOf(Th.server) }
    Card {
        T("الواجهة", 18, bold = true)
        if (Th.online) { Spacer(Modifier.height(4.dp)); T("خادم الشبكة يتحكم بالواجهة الحين. إعداداتك ترجع لما تطلع من الشبكة.", 13, Ok) }
        Spacer(Modifier.height(8.dp))
        T("لون التمييز", 14, Mute)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UiStore.swatches.forEach { c ->
                val on = Th.accent == c
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(c)
                        .border(if (on) 3.dp else 1.dp, if (on) Color.White else LineC, CircleShape)
                        .clickable { UiStore.setAccent(c) }
                )
            }
        }
        SliderRow("شفافية البار", Th.barAlpha, 0.3f..1f) { UiStore.setBar(it) }
        SliderRow("شفافية البطاقات", Th.cardAlpha, 0.3f..1f) { UiStore.setCard(it) }
        SliderRow("حجم الخط", Th.fontScale, 0.85f..1.3f) { UiStore.setFont(it) }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            srv, { srv = it; UiStore.setServer(it.trim()) }, Modifier.fillMaxWidth(),
            label = { Text("خادم الشبكة (مثال 192.168.1.20:8787)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        Spacer(Modifier.height(4.dp))
        T(if (Th.online) "متصل بالخادم" else if (srv.isBlank()) "اتركه فاضي إذا ما عندك خادم" else "غير متصل", 12, if (Th.online) Ok else Mute)
        Spacer(Modifier.height(8.dp))
        Pill("رجّع الإعدادات الافتراضية") { UiStore.reset() }
    }
    Spacer(Modifier.height(14.dp))
    Card {
        T("موقعك: ${model.place.name}", 18, bold = true)
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { locAsk.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) },
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black),
        ) { Text("حدد موقعي") }
        Spacer(Modifier.height(8.dp))
        cities.chunked(3).forEach { row ->
            Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { c -> Pill(c.name, model.place.name == c.name) { use(c); msg = "" } }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(lat, { lat = it }, Modifier.weight(1f), label = { Text("خط العرض") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(lng, { lng = it }, Modifier.weight(1f), label = { Text("خط الطول") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            val a = lat.toDoubleOrNull(); val b = lng.toDoubleOrNull()
            if (a != null && b != null && a in -66.0..66.0 && b in -180.0..180.0) { model.updatePlace(Place(a, b, "موقعي")); msg = "تم تطبيق موقعك." }
            else msg = "اكتب خط عرض بين -66 و 66، وخط طول بين -180 و 180."
        }) { Text("طبّق إحداثياتي") }
        if (msg.isNotEmpty()) { Spacer(Modifier.height(6.dp)); T(msg, 13, Gold) }
    }
    Spacer(Modifier.height(14.dp))
    Card {
        T("طريقة الحساب", 18, bold = true)
        Spacer(Modifier.height(6.dp))
        M.values().forEach { m ->
            Row(Modifier.padding(vertical = 3.dp)) { Pill(m.ar, model.method == m) { model.updateMethod(m) } }
        }
    }
    Spacer(Modifier.height(14.dp))
    Card {
        T("تعديل الأوقات بالدقائق", 18, bold = true)
        listOf(P.FAJR, P.DHUHR, P.ASR, P.MAGHRIB, P.ISHA).forEach { p ->
            val v = model.offsets[p.key] ?: 0
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                T(p.ar, 16, modifier = Modifier.weight(1f))
                Pill("−") { model.setOffset(p, v - 1) }
                T("$v د", 15, align = TextAlign.Center, modifier = Modifier.width(60.dp))
                Pill("+") { model.setOffset(p, v + 1) }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Card {
        T("التنبيهات", 18, bold = true)
        Spacer(Modifier.height(6.dp))
        T("عشان التنبيه يطلعك من التطبيق اللي أنت فيه، فعّل الخيارات هذي:", 13, Mute)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("فعّل الإشعارات") { if (Build.VERSION.SDK_INT >= 33) notifAsk.launch(Manifest.permission.POST_NOTIFICATIONS) else msg = "الإشعارات مفعلة." }
            Pill("جرّب بعد 5 ثواني") { Scheduler.test(ctx); msg = "بيجيك تنبيه بعد 5 ثواني." }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("الظهور فوق التطبيقات") {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            if (Build.VERSION.SDK_INT >= 34) Pill("ملء الشاشة") {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        Spacer(Modifier.height(6.dp))
        T("«الظهور فوق التطبيقات» هو اللي يفتح التطبيق بالقوة. بعض الأجهزة تحتاج تقفل توفير البطارية للتطبيق.", 12, Mute)
    }
}

@Composable
private fun ReminderScreen(e: Ev, model: Model, onSnooze: () -> Unit, onClose: () -> Unit) {
    var prayed by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Sky, Bg))).pointerInput(Unit) { detectTapGestures { } }) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!prayed) {
                T("روح صلّ يا حلو", 40, Gold, bold = true, align = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                T("حان وقت صلاة ${e.p.ar}", 22, bold = true)
                Spacer(Modifier.height(6.dp))
                T("قم توضأ، والباقي يقدر ينتظر.", 15, Mute)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { model.markDone(e.id); prayed = true }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black),
                ) { Text("صليت الحمد لله", fontSize = 17.sp, modifier = Modifier.padding(6.dp)) }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSnooze, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Card2, contentColor = Color.White),
                ) { Text("ذكرني بعد 5 دقائق", modifier = Modifier.padding(6.dp)) }
            } else {
                T("تقبل الله منك. قل بعد الصلاة:", 20, bold = true, align = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                duaLines.forEach { T(it, 21, align = TextAlign.Center, serif = true, line = 36, modifier = Modifier.padding(vertical = 5.dp)) }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onClose, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black),
                ) { Text("خلصت", modifier = Modifier.padding(6.dp)) }
            }
        }
    }
}

@Composable
private fun MaintenanceScreen(message: String, retry: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Sky, Bg))).pointerInput(Unit) { detectTapGestures { } }) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            T("التطبيق في الصيانة", 30, Gold, bold = true, align = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            T(message.ifEmpty { "نرجع قريب إن شاء الله." }, 16, Mute, align = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            T("يتحدث تلقائيًا كل دقيقة.", 13, Mute)
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        T(label, 14, Mute)
        T("${(value * 100).toInt()}%", 14, Mute)
    }
    Slider(
        value = value, onValueChange = onChange, valueRange = range,
        colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold, inactiveTrackColor = LineC),
    )
}

@Composable
private fun PingScreen(message: String, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Sky, Bg))).pointerInput(Unit) { detectTapGestures { } }) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            T(Th.title, 30, Gold, bold = true, align = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            T(message, 22, align = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onClose, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black),
            ) { Text("تمام", modifier = Modifier.padding(6.dp)) }
        }
    }
}
