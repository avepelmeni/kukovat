package com.kukovat.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun GlassField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caps: Boolean = false,
    onChange: (String) -> Unit
) {
    Column(modifier) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
        )
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(
                capitalization = if (caps) KeyboardCapitalization.Characters else KeyboardCapitalization.Sentences
            ),
            modifier = Modifier
                .fillMaxWidth()
                .glass(RoundedCornerShape(16.dp), 0.1f)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        )
    }
}

@Composable
fun TimerCounter(headline: String, time: String, unit: String, line: String) {
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(36.dp), 0.14f).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = headline,
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) },
            label = "tHeadline"
        ) { h ->
            Text(h, color = Color.White.copy(alpha = 0.9f), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
        Text(time, color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        AnimatedContent(
            targetState = unit,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
            label = "tUnit"
        ) { u -> Text(u, color = Color(0xFFB7E3FF), fontSize = 18.sp) }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = line,
            transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(300)) },
            label = "tLine"
        ) { t ->
            Text(t, color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun SegmentCard(seg: Segment, dep: Long, arr: Long, active: Boolean) {
    Box(Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp), if (active) 0.22f else 0.08f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(seg.type.emoji + " " + seg.type.title, color = Color(0xFFB7E3FF), fontSize = 13.sp)
            val route = listOf(seg.from, seg.to).filter { it.isNotBlank() }.joinToString(" → ")
            if (route.isNotEmpty()) {
                Text(route, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                fmtTime(dep) + " → " + fmtTime(arr) + "  (" + fmtDur(seg.durMin) + ")",
                color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp
            )
            val place: String? = when (seg.type) {
                Transport.PLANE -> listOfNotNull(
                    seg.row.takeIf { it.isNotBlank() }?.let { "Ряд $it" },
                    seg.seat.takeIf { it.isNotBlank() }?.let { "место $it" }
                ).joinToString(" · ").ifBlank { null }
                Transport.TRAIN, Transport.BUS -> seg.seat.takeIf { it.isNotBlank() }?.let { "Место $it" }
                else -> null
            }
            if (place != null) {
                Text(place, color = Color.White, fontSize = 14.sp)
            }
            val phrase = if (seg.type == Transport.PLANE) seatPhrase(seg.seat) else null
            if (phrase != null) {
                Text(phrase, color = Color(0xFF7DF9C2), fontSize = 13.sp)
            }
        }
        if (seg.number.isNotBlank()) {
            Text(
                seg.number,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp)
            )
        }
    }
}

@Composable
fun TripSection(
    trip: Trip,
    toHome: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onArrive: () -> Unit
) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var exact by remember { mutableStateOf(TripAlarms.canExact(ctx)) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            exact = TripAlarms.canExact(ctx)
            delay(1000)
        }
    }
    val ts = tripStatus(trip, now)
    val v = tripView(ts, trip.segments[ts.seg], toHome, LocalDate.now(), now)
    val time = if (ts.kind == Kind.DONE) "🏁" else fmtCountdown(ts.targetMs - now)
    TimerCounter(v.headline, time, v.unit, v.line)
    Spacer(Modifier.height(12.dp))
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp), 0.1f).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Настроение: ${v.mood}", color = Color.White, fontSize = 15.sp)
        Text("«${v.quote}»", color = Color(0xFFB7E3FF), fontSize = 13.sp)
    }
    Spacer(Modifier.height(12.dp))
    trip.segments.forEachIndexed { i, seg ->
        if (i > 0 && seg.layoverMin > 0) {
            Text(
                "🔁 Пересадка: " + fmtDur(seg.layoverMin),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
            )
        }
        SegmentCard(seg, trip.departMs(i), trip.arriveMs(i), ts.seg == i && ts.kind != Kind.DONE)
        Spacer(Modifier.height(8.dp))
    }
    if (!exact && Build.VERSION.SDK_INT >= 31) {
        GlassButton("⏰ Разрешить точные напоминания", Modifier.fillMaxWidth(), Color(0xFFFBBF24)) {
            try {
                ctx.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName))
                )
            } catch (e: Exception) {
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassButton("✏️ Изменить", Modifier.weight(1f)) { onEdit() }
        GlassButton("🗑 Убрать", Modifier.weight(1f)) { onRemove() }
    }
    Spacer(Modifier.height(12.dp))
    GlassButton(
        if (toHome) "🏡 Наконец-то дома" else "⚓ Я на судне",
        Modifier.fillMaxWidth(),
        Color(0xFF34D399)
    ) { onArrive() }
}

@Composable
fun TripEditor(
    today: LocalDate,
    initial: Trip?,
    onSeat: (String) -> Unit = {},
    onSave: (Trip) -> Unit,
    onCancel: () -> Unit
) {
    val years = remember { (today.year..today.year + 1).toList() }
    val start = remember(initial) {
        if (initial != null) {
            Instant.ofEpochMilli(initial.firstDepartMs).atZone(ZoneId.systemDefault()).toLocalDateTime()
        } else {
            LocalDateTime.now().plusHours(1).withSecond(0).withNano(0)
        }
    }
    var d by remember { mutableIntStateOf(start.dayOfMonth - 1) }
    var m by remember { mutableIntStateOf(start.monthValue - 1) }
    var y by remember { mutableIntStateOf((start.year - today.year).coerceIn(0, years.size - 1)) }
    var hh by remember { mutableIntStateOf(start.hour) }
    var mi by remember { mutableIntStateOf(start.minute / 5) }
    val segs = remember {
        mutableStateListOf<Segment>().apply { if (initial != null) addAll(initial.segments) }
    }

    val types = remember { Transport.values() }
    var tIdx by remember { mutableIntStateOf(1) }
    var from by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }
    var dh by remember { mutableIntStateOf(2) }
    var dm by remember { mutableIntStateOf(0) }
    var lh by remember { mutableIntStateOf(1) }
    var lm by remember { mutableIntStateOf(0) }
    var number by remember { mutableStateOf("") }
    var row by remember { mutableStateOf("") }
    var seat by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val hours = remember { (0..23).map { "%02d".format(it) } }
    val mins = remember { (0..11).map { "%02d".format(it * 5) } }
    val durHours = remember { (0..48).map { it.toString() } }
    val layHours = remember { (0..24).map { it.toString() } }
    val typeNames = remember { types.map { it.emoji + " " + it.title } }
    val type = types[tIdx]

    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(32.dp), 0.14f).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Маршрут", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)

        Text("Когда первое отправление?", color = Color(0xFFB7E3FF), fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassDropdown("Число", (d + 1).toString(), (1..31).map { it.toString() }, Modifier.weight(0.8f)) { d = it }
            GlassDropdown("Месяц", MONTHS_NOM[m], MONTHS_NOM, Modifier.weight(1.6f)) { m = it }
            GlassDropdown("Год", years[y].toString(), years.map { it.toString() }, Modifier.weight(1.1f)) { y = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassDropdown("Часы", "%02d".format(hh), hours, Modifier.weight(1f)) { hh = it }
            GlassDropdown("Минуты", "%02d".format(mi * 5), mins, Modifier.weight(1f)) { mi = it }
        }

        Text("Рейсы в маршруте", color = Color(0xFFB7E3FF), fontSize = 14.sp)
        if (segs.isEmpty()) {
            Text("Пока пусто. Заполни рейс ниже и нажми «Добавить».", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        segs.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val route = listOf(s.from, s.to).filter { it.isNotBlank() }.joinToString(" → ")
                Text(
                    "${i + 1}. ${s.type.emoji} " + (if (route.isEmpty()) s.type.title else route) + " · " + fmtDur(s.durMin),
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "✕",
                    color = Color(0xFFF87171),
                    fontSize = 18.sp,
                    modifier = Modifier.clickable { segs.removeAt(i) }.padding(8.dp)
                )
            }
        }

        Text("Новый рейс", color = Color(0xFFB7E3FF), fontSize = 14.sp)
        GlassDropdown("Транспорт", typeNames[tIdx], typeNames, Modifier.fillMaxWidth()) { tIdx = it }
        GlassField("Откуда (город, аэропорт, вокзал)", from, Modifier.fillMaxWidth()) { from = it }
        GlassField("Куда", to, Modifier.fillMaxWidth()) { to = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassDropdown("В пути, часов", dh.toString(), durHours, Modifier.weight(1f)) { dh = it }
            GlassDropdown("минут", "%02d".format(dm * 5), mins, Modifier.weight(1f)) { dm = it }
        }
        if (segs.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassDropdown("Пересадка, часов", lh.toString(), layHours, Modifier.weight(1f)) { lh = it }
                GlassDropdown("минут", "%02d".format(lm * 5), mins, Modifier.weight(1f)) { lm = it }
            }
        }
        GlassField("Номер рейса или поезда (необязательно)", number, Modifier.fillMaxWidth(), caps = true) { number = it }
        if (type == Transport.PLANE) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassField("Ряд", row, Modifier.weight(1f), caps = true) { row = it }
                GlassField("Место (буква)", seat, Modifier.weight(1f), caps = true) { seat = it }
            }
        } else if (type == Transport.TRAIN || type == Transport.BUS) {
            GlassField("Место", seat, Modifier.fillMaxWidth(), caps = true) { seat = it }
        }
        if (error.isNotEmpty()) {
            Text(error, color = Color(0xFFF87171), fontSize = 14.sp)
        }
        GlassButton("➕ Добавить рейс в маршрут", Modifier.fillMaxWidth(), Color(0xFF38BDF8)) {
            val dur = dh * 60 + dm * 5
            if (dur <= 0) {
                error = "Укажи, сколько длится поездка"
            } else {
                val t = types[tIdx]
                segs.add(
                    Segment(
                        t, from.trim(), to.trim(), dur,
                        if (segs.isEmpty()) 0 else lh * 60 + lm * 5,
                        number.trim(),
                        if (t == Transport.PLANE) row.trim() else "",
                        if (t == Transport.PLANE || t == Transport.TRAIN || t == Transport.BUS) seat.trim() else ""
                    )
                )
                if (t == Transport.PLANE) {
                    val seatMsg = seatPhrase(seat)
                    if (seatMsg != null) onSeat(seatMsg)
                }
                error = ""
                from = to
                to = ""
                number = ""
                row = ""
                seat = ""
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassButton("Отмена", Modifier.weight(1f)) { onCancel() }
            GlassButton("Сохранить маршрут", Modifier.weight(1f), Color(0xFF34D399)) {
                if (segs.isEmpty()) {
                    error = "Добавь хотя бы один рейс"
                } else {
                    val len = YearMonth.of(years[y], m + 1).lengthOfMonth()
                    val ldt = LocalDateTime.of(years[y], m + 1, minOf(d + 1, len), hh, mi * 5)
                    val ms = ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    onSave(Trip(ms, segs.toList()))
                }
            }
        }
    }
}
