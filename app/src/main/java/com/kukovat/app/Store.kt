package com.kukovat.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class HistoryItem(val startEpochDay: Long, val months: Int, val elapsed: Int, val total: Int)

class Store(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("contract", Context.MODE_PRIVATE)

    fun contract(): Contract? {
        val s = sp.getLong("start", -1L)
        val m = sp.getInt("months", 0)
        return if (s < 0 || m <= 0) null else Contract(s, m)
    }

    fun save(c: Contract, resetNotify: Boolean = true) {
        val e = sp.edit().putLong("start", c.startEpochDay).putInt("months", c.months)
        if (resetNotify) e.putInt("notified", -1)
        e.apply()
    }

    fun clear() {
        sp.edit().remove("start").remove("months").putInt("notified", -1).apply()
    }

    var notified: Int
        get() = sp.getInt("notified", -1)
        set(v) { sp.edit().putInt("notified", v).apply() }

    var survived: Boolean
        get() = sp.getBoolean("survived", false)
        set(v) { sp.edit().putBoolean("survived", v).apply() }

    fun history(): List<HistoryItem> {
        val arr = JSONArray(sp.getString("history", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            HistoryItem(o.getLong("s"), o.getInt("m"), o.getInt("e"), o.getInt("t"))
        }
    }

    fun addHistory(h: HistoryItem) {
        val arr = JSONArray(sp.getString("history", "[]"))
        arr.put(JSONObject().put("s", h.startEpochDay).put("m", h.months).put("e", h.elapsed).put("t", h.total))
        sp.edit().putString("history", arr.toString()).apply()
    }

    var phase: Phase
        get() = try {
            Phase.valueOf(sp.getString("phase", null) ?: if (contract() != null) "CONTRACT" else "NONE")
        } catch (e: Exception) {
            Phase.NONE
        }
        set(v) { sp.edit().putString("phase", v.name).apply() }

    var homeSince: Long
        get() = sp.getLong("homeSince", -1L)
        set(v) { sp.edit().putLong("homeSince", v).apply() }

    fun homeSinceDate(fallback: LocalDate): LocalDate =
        if (homeSince < 0) fallback else LocalDate.ofEpochDay(homeSince)

    var leaveDays: Int
        get() = sp.getInt("leaveDays", 0)
        set(v) { sp.edit().putInt("leaveDays", v).apply() }

    fun leaveTotal(): Int = if (leaveDays > 0) leaveDays else (history().lastOrNull()?.total ?: 180)

    var departure: Long
        get() = sp.getLong("departure", -1L)
        set(v) { sp.edit().putLong("departure", v).apply() }

    fun departureDate(): LocalDate? = if (departure < 0) null else LocalDate.ofEpochDay(departure)

    var callNotified: Boolean
        get() = sp.getBoolean("callNotified", false)
        set(v) { sp.edit().putBoolean("callNotified", v).apply() }

    var homeCount: Int
        get() = sp.getInt("homeCount", 0)
        set(v) { sp.edit().putInt("homeCount", v).apply() }

    fun trip(): Trip? = tripFromJson(sp.getString("trip", null))

    fun saveTrip(t: Trip?) {
        val e = sp.edit()
        if (t == null) e.remove("trip") else e.putString("trip", t.toJson())
        e.apply()
    }

    var alarmCodes: String
        get() = sp.getString("alarmCodes", "") ?: ""
        set(v) { sp.edit().putString("alarmCodes", v).apply() }

    var windowSeats: Int
        get() = sp.getInt("windowSeats", 0)
        set(v) { sp.edit().putInt("windowSeats", v).apply() }

    var maxSegments: Int
        get() = sp.getInt("maxSegments", 0)
        set(v) { sp.edit().putInt("maxSegments", v).apply() }

    var tripsDone: Int
        get() = sp.getInt("tripsDone", 0)
        set(v) { sp.edit().putInt("tripsDone", v).apply() }

    var jokesRead: Int
        get() = sp.getInt("jokesRead", 0)
        set(v) { sp.edit().putInt("jokesRead", v).apply() }

    var secrets: Int
        get() = sp.getInt("secrets", 0)
        set(v) { sp.edit().putInt("secrets", v).apply() }

    var shakes: Int
        get() = sp.getInt("shakes", 0)
        set(v) { sp.edit().putInt("shakes", v).apply() }

    var earlySea: Int
        get() = sp.getInt("earlySea", 0)
        set(v) { sp.edit().putInt("earlySea", v).apply() }

    var postponed: Int
        get() = sp.getInt("postponed", 0)
        set(v) { sp.edit().putInt("postponed", v).apply() }

    var resets: Int
        get() = sp.getInt("resets", 0)
        set(v) { sp.edit().putInt("resets", v).apply() }

    var nightOwl: Boolean
        get() = sp.getBoolean("nightOwl", false)
        set(v) { sp.edit().putBoolean("nightOwl", v).apply() }

    var jokesPush: Boolean
        get() = sp.getBoolean("jokesPush", true)
        set(v) { sp.edit().putBoolean("jokesPush", v).apply() }
}
