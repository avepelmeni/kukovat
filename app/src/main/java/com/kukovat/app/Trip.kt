package com.kukovat.app

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Transport(val emoji: String, val title: String) {
    BOAT("⛴️", "Катер"),
    PLANE("✈️", "Самолёт"),
    TRAIN("🚆", "Поезд"),
    TAXI("🚕", "Такси"),
    BUS("🚌", "Автобус")
}

data class Segment(
    val type: Transport,
    val from: String,
    val to: String,
    val durMin: Int,
    val layoverMin: Int,
    val number: String,
    val row: String,
    val seat: String
)

data class Trip(val firstDepartMs: Long, val segments: List<Segment>) {
    /** Отправление i-го рейса: первое отправление + длительности и пересадки до него. */
    fun departMs(i: Int): Long {
        var t = firstDepartMs
        for (k in 0 until i) {
            t += segments[k].durMin * 60_000L + segments[k + 1].layoverMin * 60_000L
        }
        return t
    }

    fun arriveMs(i: Int): Long = departMs(i) + segments[i].durMin * 60_000L
}

fun Trip.toJson(): String {
    val arr = JSONArray()
    segments.forEach { s ->
        arr.put(
            JSONObject()
                .put("t", s.type.name)
                .put("f", s.from)
                .put("to", s.to)
                .put("d", s.durMin)
                .put("l", s.layoverMin)
                .put("n", s.number)
                .put("r", s.row)
                .put("s", s.seat)
        )
    }
    return JSONObject().put("first", firstDepartMs).put("segs", arr).toString()
}

fun tripFromJson(src: String?): Trip? {
    if (src == null) return null
    return try {
        val o = JSONObject(src)
        val arr = o.getJSONArray("segs")
        val list = (0 until arr.length()).map {
            val s = arr.getJSONObject(it)
            Segment(
                Transport.valueOf(s.getString("t")),
                s.getString("f"), s.getString("to"),
                s.getInt("d"), s.getInt("l"),
                s.getString("n"), s.getString("r"), s.getString("s")
            )
        }
        if (list.isEmpty()) null else Trip(o.getLong("first"), list)
    } catch (e: Exception) {
        null
    }
}

enum class Kind { WAIT, MOVE, DONE }

data class TripStatus(val kind: Kind, val seg: Int, val targetMs: Long, val isLast: Boolean)

fun tripStatus(t: Trip, now: Long): TripStatus {
    val last = t.segments.size - 1
    for (i in 0..last) {
        val dep = t.departMs(i)
        val arr = t.arriveMs(i)
        if (now < dep) return TripStatus(Kind.WAIT, i, dep, i == last)
        if (now < arr) return TripStatus(Kind.MOVE, i, arr, i == last)
    }
    return TripStatus(Kind.DONE, last, t.arriveMs(last), true)
}

fun fmtDur(min: Int): String {
    val h = min / 60
    val m = min % 60
    return when {
        h > 0 && m > 0 -> "$h ч $m мин"
        h > 0 -> "$h ч"
        else -> "$m мин"
    }
}

fun fmtCountdown(ms: Long): String {
    val total = maxOf(0L, ms / 1000)
    val d = total / 86400
    val h = (total % 86400) / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (d > 0) String.format(Locale.US, "%d д %02d:%02d:%02d", d, h, m, s)
    else String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM HH:mm")

fun fmtTime(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(TIME_FMT)

/** Схема 3+3: A/F — окно, B/E — середина, C/D — проход. */
fun seatPosition(seat: String): Int? {
    val ch = seat.trim().uppercase().lastOrNull { it.isLetter() } ?: return null
    return when (ch) {
        'A', 'А', 'F' -> 0
        'B', 'В', 'E', 'Е' -> 1
        'C', 'С', 'D' -> 2
        else -> null
    }
}

fun seatPhrase(seat: String): String? = when (seatPosition(seat)) {
    0 -> "Ура, у окошка, наслаждаемся видами"
    1 -> "В тесноте, да не в обиде"
    2 -> "Зато ноги вытянешь"
    else -> null
}
