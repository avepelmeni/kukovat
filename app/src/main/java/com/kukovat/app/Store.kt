package com.kukovat.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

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
}
