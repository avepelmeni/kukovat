package com.kukovat.app

import android.Manifest
import android.content.Context
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.VideoView
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.sqrt

fun hasVideo(ctx: Context, name: String): Boolean =
    ctx.resources.getIdentifier(name, "raw", ctx.packageName) != 0

val SECRETS = listOf(
    MemeData("🫡", "Ты нашёл секрет", "Капитан в курсе. Но никому не говори"),
    MemeData("🤡", "Дурак ты, боцман, и шутки твои дурацкие"),
    MemeData("⛵", "Капитан, попутный ветер! Время отплывать кукухой!"),
    MemeData("🐙", "Кракен передаёт привет", "Он тоже хочет домой"),
    MemeData("🏴‍☠️", "Йо-хо-хо и бутылка… компота", "Пьём строго по расписанию"),
    MemeData("🧽", "Драить палубу — лучшее средство от мыслей о доме"),
    MemeData("🦜", "Попугай боцмана выучил новое слово", "Тебе лучше не знать, какое"),
    MemeData("⚓", "Якорь тебе в порт приписки, дорогой"),
    MemeData("🌊", "Волна сказала: «Держись»", "Ты и так держишься"),
    MemeData("🍝", "В столовой опять макароны по-флотски", "Кок собой гордится"),
    MemeData("🧭", "Компас показывает на дом", "Рулевой делает вид, что не замечает"),
    MemeData("🐟", "Рыба не клюёт, контракт не кончается", "Баланс во Вселенной"),
    MemeData("📡", "Связь появилась на три секунды", "Ты успел моргнуть"),
    MemeData("🍺", "Боцман сказал: «Завтра отдохнём»", "Это было вчера"),
    MemeData("🐳", "Кит в курсе твоего контракта", "И сочувствует"),
    MemeData("🔔", "Пробили склянки", "Что они означали, никто не понял")
)

enum class Dlg { NONE, ACH, HIST, HOME }

data class MemeData(
    val emoji: String,
    val caption: String,
    val sub: String? = null,
    val res: String? = null,
    val next: MemeData? = null
)

@Composable
fun App() {
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    val scope = rememberCoroutineScope()
    var contract by remember { mutableStateOf(store.contract()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var overlay by remember { mutableStateOf<MemeData?>(null) }
    var fx by remember { mutableIntStateOf(0) }
    var banner by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var unitIdx by remember { mutableIntStateOf(0) }
    var lastSecret by remember { mutableIntStateOf(-1) }
    var dialog by remember { mutableStateOf(Dlg.NONE) }
    var job by remember { mutableStateOf<Job?>(null) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            delay(60_000)
        }
    }
    LaunchedEffect(banner) {
        if (banner != null) {
            delay(3000)
            banner = null
        }
    }

    fun say(t: String) {
        banner = Pair((banner?.first ?: 0) + 1, t)
    }

    fun celebrate(first: MemeData?, then: MemeData?) {
        job?.cancel()
        fx++
        Sfx.win(ctx)
        job = scope.launch {
            if (first != null) {
                overlay = first
                delay(2800)
            } else {
                delay(2600)
            }
            overlay = then
        }
    }

    fun mock() {
        job?.cancel()
        val nono = MemeData("🐟", "No no no, mister fish, you won't go to your family", null, "meme_nonono")
        if (hasVideo(ctx, "meme_cat_laugh")) {
            overlay = MemeData("😹", "Ахахахахах!", null, "meme_cat_laugh", nono)
        } else {
            Sfx.laugh(ctx)
            overlay = MemeData("😹", "Ахахахахах!", null, "meme_cat_laugh")
            job = scope.launch {
                delay(2600)
                overlay = nono
            }
        }
    }

    fun dismiss() {
        job?.cancel()
        overlay = null
    }

    fun videoEnded(m: MemeData) {
        if (overlay != m) return
        job?.cancel()
        job = scope.launch {
            if (m.next != null) {
                delay(350)
                overlay = m.next
            } else {
                delay(900)
                overlay = null
            }
        }
    }

    ShakeEffect { say(SHAKES.random()) }

    val c = contract
    val st = if (c != null) computeState(c, today) else null
    val stage = if (st != null) stageOf(st) else null
    val canLeave = stage == Stage.AT_100 || stage == Stage.OVER || stage == Stage.DISASTER

    GlassBackground {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "⚓ Контракт",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onLongPress = {
                            job?.cancel()
                            fx++
                            Sfx.win(ctx)
                            var pick: Int
                            do {
                                pick = SECRETS.indices.random()
                            } while (pick == lastSecret && SECRETS.size > 1)
                            lastSecret = pick
                            overlay = SECRETS[pick]
                        })
                    }
            )

            if (c == null || st == null || stage == null) {
                SetupCard(today) { nc ->
                    store.save(nc, true)
                    contract = nc
                    unitIdx = 0
                    ContractWidget.updateAll(ctx)
                    if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    say("Поехали! Счётчик запущен ⚓")
                }
            } else {
                CounterCard(st, stage, unitIdx) { unitIdx = (unitIdx + 1) % UNITS.size }
                Spacer(Modifier.height(16.dp))
                ShipProgress(st.percent, stage)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Прошло ${st.elapsed} из ${st.total} дн. • ${st.percent.toInt()}%",
                    color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp
                )
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp), 0.1f).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Настроение: ${mood(stage)}", color = Color.White, fontSize = 15.sp)
                    Text(
                        (if (st.isOver) "Плановая дата была: " else "Домой: ") + formatDate(c.end),
                        color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp
                    )
                    Text("«${quoteOfDay(today)}»", color = Color(0xFFB7E3FF), fontSize = 13.sp)
                }
                Spacer(Modifier.height(16.dp))

                if (canLeave) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassButton("Сегодня уеду", Modifier.weight(1f), Color(0xFF34D399)) {
                            if (stage == Stage.DISASTER) {
                                store.survived = true
                                celebrate(
                                    MemeData("🎉", "Ты выжил", null, null),
                                    MemeData("🎮", "Поздравляю, вы прошли игру", null, "meme_win")
                                )
                            } else {
                                celebrate(null, MemeData("🏠", "Я буду дома вовремя", null, "meme_home"))
                            }
                        }
                        GlassButton("Сегодня не уеду", Modifier.weight(1f), Color(0xFFF87171)) {
                            if (stage == Stage.DISASTER) {
                                job?.cancel()
                                overlay = MemeData("🦊🍸", "Соболезную, блять", null, "meme_fox")
                            } else {
                                mock()
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                GlassButton("🏠 Поехал домой", Modifier.fillMaxWidth(), Color(0xFF38BDF8)) { dialog = Dlg.HOME }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassButton("🏆 Ачивки", Modifier.weight(1f)) { dialog = Dlg.ACH }
                    GlassButton("📜 История", Modifier.weight(1f)) { dialog = Dlg.HIST }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassButton("📤 Поделиться", Modifier.weight(1f)) {
                        shareCounter(
                            ctx, headline(stage), displayDays(st).toString(),
                            "дней • " + stageText(stage), formatDate(c.end)
                        )
                    }
                    GlassButton("➕ +1 месяц", Modifier.weight(1f)) {
                        val nc = c.copy(months = c.months + 1)
                        store.save(nc, false)
                        contract = nc
                        ContractWidget.updateAll(ctx)
                        say("Продлили на месяц. Сочувствую 🫡")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Тапни по числу — сменятся единицы. Потряси телефон. Подержи заголовок.",
                    color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        FireworksOverlay(fx)
        MemeOverlay(overlay, onDismiss = { dismiss() }, onVideoEnd = { m -> videoEnded(m) })
        BannerPill(banner)
    }

    // ---------- Диалоги ----------
    if (dialog == Dlg.HOME && c != null && st != null) {
        AlertDialog(
            onDismissRequest = { dialog = Dlg.NONE },
            containerColor = Color(0xFF10263F),
            title = { Text("Поехал домой?") },
            text = {
                Text(
                    if (st.elapsed < st.total) "Контракт ещё не закончился. Начальство точно в курсе?"
                    else "Контракт закрыт. Счастливой дороги!"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (stage == Stage.DISASTER) store.survived = true
                    store.addHistory(HistoryItem(c.startEpochDay, c.months, st.elapsed, st.total))
                    store.clear()
                    contract = null
                    dialog = Dlg.NONE
                    ContractWidget.updateAll(ctx)
                    celebrate(null, MemeData("🏠", "Счастливого пути домой!", "Береговая жизнь ждёт"))
                }) { Text("Да, еду") }
            },
            dismissButton = { TextButton(onClick = { dialog = Dlg.NONE }) { Text("Ещё посижу") } }
        )
    }

    if (dialog == Dlg.ACH) {
        val hist = store.history()
        val maxEl = maxOf(st?.elapsed ?: 0, hist.maxOfOrNull { it.elapsed } ?: 0)
        val maxPct = maxOf(
            st?.percent ?: 0.0,
            hist.maxOfOrNull { if (it.total > 0) it.elapsed * 100.0 / it.total else 0.0 } ?: 0.0
        )
        val list = achievements(maxEl, maxPct, hist.size, store.survived)
        AlertDialog(
            onDismissRequest = { dialog = Dlg.NONE },
            containerColor = Color(0xFF10263F),
            title = { Text("🏆 Ачивки") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    list.forEach { a ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (a.done) a.emoji else "🔒", fontSize = 26.sp)
                            Column {
                                Text(a.title, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = if (a.done) 1f else 0.45f))
                                Text(a.desc, fontSize = 12.sp, color = Color.White.copy(alpha = if (a.done) 0.7f else 0.35f))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = Dlg.NONE }) { Text("Закрыть") } }
        )
    }

    if (dialog == Dlg.HIST) {
        val hist = store.history().reversed()
        AlertDialog(
            onDismissRequest = { dialog = Dlg.NONE },
            containerColor = Color(0xFF10263F),
            title = { Text("📜 История контрактов") },
            text = {
                if (hist.isEmpty()) {
                    Text("Пока пусто. Первый контракт ещё идёт.")
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        hist.forEach { h ->
                            val d = LocalDate.ofEpochDay(h.startEpochDay)
                            Column {
                                Text("${d.dayOfMonth} ${MONTHS_GEN[d.monthValue - 1]} ${d.year}", fontWeight = FontWeight.Bold)
                                Text("Срок ${h.months} мес. • прожито ${h.elapsed} из ${h.total} дн.", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = Dlg.NONE }) { Text("Закрыть") } }
        )
    }
}

@Composable
fun ShakeEffect(onShake: () -> Unit) {
    val ctx = LocalContext.current
    val cb = rememberUpdatedState(onShake)
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var last = 0L
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val x = e.values[0]
                val y = e.values[1]
                val z = e.values[2]
                val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                if (g > 2.7f && now - last > 2500) {
                    last = now
                    cb.value()
                }
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(l) }
    }
}

@Composable
fun SetupCard(today: LocalDate, onStart: (Contract) -> Unit) {
    val years = remember { (today.year - 2..today.year + 1).toList() }
    var d by remember { mutableIntStateOf(today.dayOfMonth - 1) }
    var m by remember { mutableIntStateOf(today.monthValue - 1) }
    var y by remember { mutableIntStateOf(2) }
    var dur by remember { mutableIntStateOf(5) }
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(32.dp), 0.14f).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Когда сел на судно?", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassDropdown("Число", (d + 1).toString(), (1..31).map { it.toString() }, Modifier.weight(0.8f)) { d = it }
            GlassDropdown("Месяц", MONTHS_NOM[m], MONTHS_NOM, Modifier.weight(1.6f)) { m = it }
            GlassDropdown("Год", years[y].toString(), years.map { it.toString() }, Modifier.weight(1.1f)) { y = it }
        }
        GlassDropdown("Длительность контракта", DURATIONS[dur], DURATIONS, Modifier.fillMaxWidth()) { dur = it }
        GlassButton("Поехали ⚓", Modifier.fillMaxWidth(), Color(0xFF38BDF8)) {
            val len = YearMonth.of(years[y], m + 1).lengthOfMonth()
            val date = LocalDate.of(years[y], m + 1, minOf(d + 1, len))
            onStart(Contract(date.toEpochDay(), dur + 1))
        }
    }
}

@Composable
fun CounterCard(st: ContractState, stage: Stage, unitIdx: Int, onUnit: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(36.dp), 0.14f).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = headline(stage),
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) },
            label = "headline"
        ) { h ->
            Text(h, color = Color.White.copy(alpha = 0.9f), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
        val value = convertUnits(displayDays(st), unitIdx)
        var target by remember { mutableIntStateOf(0) }
        LaunchedEffect(value) { target = value }
        val shown by animateIntAsState(target, tween(1200, easing = FastOutSlowInEasing), label = "num")
        Text(
            shown.toString(),
            color = Color.White,
            fontSize = 96.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.pointerInput(Unit) { detectTapGestures { onUnit() } }
        )
        AnimatedContent(
            targetState = UNITS[unitIdx],
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
            label = "unit"
        ) { u -> Text(u, color = Color(0xFFB7E3FF), fontSize = 18.sp) }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = stageText(stage),
            transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(300)) },
            label = "stage"
        ) { t ->
            Text(t, color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun ShipProgress(percent: Double, stage: Stage) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(percent) { target = (percent / 100.0).coerceIn(0.0, 1.0).toFloat() }
    val f by animateFloatAsState(target, tween(1600, easing = FastOutSlowInEasing), label = "ship")
    val inf = rememberInfiniteTransition(label = "bob")
    val rot by inf.animateFloat(
        -5f, 5f,
        infiniteRepeatable(tween(1400, easing = EaseInOut), RepeatMode.Reverse),
        label = "rot"
    )
    val emoji = when (stage) {
        Stage.AT_100, Stage.OVER -> "⚓"
        Stage.DISASTER -> "🆘"
        else -> "🚢"
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(60.dp)) {
        val trackW = maxWidth
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(14.dp)
                .glass(RoundedCornerShape(7.dp), 0.1f)
        )
        Box(
            Modifier.align(Alignment.BottomStart).width(trackW * f).height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF7DF9C2))))
        )
        Box(
            Modifier.align(Alignment.BottomStart).offset(x = trackW * 0.5f - 1.dp)
                .width(2.dp).height(22.dp).background(Color.White.copy(alpha = 0.6f))
        )
        Text(
            emoji,
            fontSize = 28.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (trackW - 34.dp) * f)
                .graphicsLayer { rotationZ = rot }
        )
    }
}

@Composable
fun MemeOverlay(meme: MemeData?, onDismiss: () -> Unit, onVideoEnd: (MemeData) -> Unit) {
    val holder = remember { object { var v: MemeData? = null } }
    if (meme != null) holder.v = meme
    AnimatedVisibility(
        visible = meme != null,
        enter = fadeIn(tween(160)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.85f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.92f)
    ) {
        Box(
            Modifier.fillMaxSize().background(Color(0xAA000000)).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            val m = holder.v
            if (m != null) {
                Column(
                    Modifier.padding(28.dp).glass(RoundedCornerShape(32.dp), 0.16f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MemeImage(m) { onVideoEnd(m) }
                    Text(m.caption, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    if (m.sub != null) {
                        Text(m.sub, color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, textAlign = TextAlign.Center)
                    }
                    Text("тапни, чтобы закрыть", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun MemeImage(m: MemeData, onEnd: () -> Unit = {}) {
    val ctx = LocalContext.current
    val videoId = remember(m.res) {
        if (m.res == null) 0 else ctx.resources.getIdentifier(m.res, "raw", ctx.packageName)
    }
    val imageId = remember(m.res) {
        if (m.res == null) 0 else ctx.resources.getIdentifier(m.res, "drawable", ctx.packageName)
    }
    key(m.res ?: m.caption) {
        if (videoId != 0) {
            val holder = remember { arrayOfNulls<VideoView>(1) }
            val end = rememberUpdatedState(onEnd)
            DisposableEffect(Unit) { onDispose { holder[0]?.stopPlayback() } }
            AndroidView(
                modifier = Modifier.size(280.dp),
                factory = { c ->
                    val frame = FrameLayout(c)
                    val vv = VideoView(c)
                    holder[0] = vv
                    vv.visibility = View.INVISIBLE
                    vv.setVideoURI(Uri.parse("android.resource://${c.packageName}/$videoId"))
                    vv.setOnCompletionListener { end.value() }
                    vv.setOnErrorListener { _, _, _ ->
                        end.value()
                        true
                    }
                    frame.addView(
                        vv,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            Gravity.CENTER
                        )
                    )
                    frame
                }
            )
            LaunchedEffect(Unit) {
                delay(240)
                holder[0]?.let {
                    it.visibility = View.VISIBLE
                    it.start()
                }
            }
        } else if (imageId != 0) {
            Image(
                painterResource(imageId), contentDescription = null,
                modifier = Modifier.size(260.dp).clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(m.emoji, fontSize = 96.sp)
        }
    }
}

@Composable
fun BannerPill(banner: Pair<Int, String>?) {
    val holder = remember { object { var v: String = "" } }
    if (banner != null) holder.v = banner.second
    Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = banner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Text(
                holder.v,
                color = Color.White,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xF0123A5E))
                    .glass(RoundedCornerShape(24.dp), 0.18f)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}
