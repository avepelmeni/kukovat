package com.kukovat.app

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

data class Contract(val startEpochDay: Long, val months: Int) {
    val start: LocalDate get() = LocalDate.ofEpochDay(startEpochDay)
    val end: LocalDate get() = start.plusMonths(months.toLong())
}

data class ContractState(val total: Int, val elapsed: Int) {
    val percent: Double get() = if (total <= 0) 100.0 else elapsed * 100.0 / total
    val remaining: Int get() = total - elapsed
    val overdue: Int get() = maxOf(0, elapsed - total)
    val isOver: Boolean get() = elapsed > total
}

fun computeState(c: Contract, today: LocalDate = LocalDate.now()): ContractState {
    val total = ChronoUnit.DAYS.between(c.start, c.end).toInt()
    val elapsed = ChronoUnit.DAYS.between(c.start, today).toInt().coerceAtLeast(0)
    return ContractState(total, elapsed)
}

enum class Stage {
    START, TOWARD_EQUATOR, EQUATOR, PAST_EQUATOR, SOON, REPLACEMENT, PACK, AT_100, OVER, DISASTER
}

fun stageOf(s: ContractState): Stage {
    val p = s.percent
    return when {
        p > 110.0 -> Stage.DISASTER
        s.elapsed > s.total -> Stage.OVER
        s.elapsed == s.total -> Stage.AT_100
        p >= 95.0 -> Stage.PACK
        p >= 90.0 -> Stage.REPLACEMENT
        p >= 75.0 -> Stage.SOON
        abs(s.elapsed - s.total / 2.0) <= 0.5 -> Stage.EQUATOR
        p > 50.0 -> Stage.PAST_EQUATOR
        p >= 25.0 -> Stage.TOWARD_EQUATOR
        else -> Stage.START
    }
}
