package com.kukovat.app

import java.time.LocalDate

val MONTHS_NOM = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)
val MONTHS_GEN = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)
val DOW = listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")
val DURATIONS = listOf("1 месяц", "2 месяца", "3 месяца", "4 месяца", "5 месяцев", "6 месяцев")
val UNITS = listOf("дней", "часов", "вахт", "кружек чая", "серий сериала")

fun convertUnits(days: Int, u: Int): Int = when (u) {
    0 -> days
    1 -> days * 24
    2 -> days * 6
    3 -> days * 5
    else -> days * 32
}

val QUOTES = listOf(
    "Море любит терпеливых. И тех, кто не смотрит на календарь каждые пять минут.",
    "Старпом сказал: «Ещё чуть-чуть». Это было три недели назад.",
    "Чай остывает, контракт — нет.",
    "Дома тебя ждут. Кот, правда, уже не узнает.",
    "Горизонт не приближается, если на него смотреть.",
    "Вахта — это когда время идёт, а ты нет.",
    "Интернет на судне как сменщик: все ждут, никто не приходит.",
    "Не считай дни. Считай булочки в столовой.",
    "Каждый закат на борту — минус один в счётчике.",
    "Главное правило: кок всегда прав.",
    "Отпуск не за горами. Он за горизонтом.",
    "Сегодня отличный день, чтобы ничего не сломать на палубе."
)

val SHAKES = listOf(
    "Земля! … Не, показалось.",
    "Шторм? Нет, это ты трясёшь телефон.",
    "Не тряси, у меня морская болезнь.",
    "Тряси не тряси — контракт сам не закончится."
)

fun quoteOfDay(today: LocalDate): String = QUOTES[today.dayOfYear % QUOTES.size]

fun stageText(s: Stage): String = when (s) {
    Stage.START -> "Ты только сел, че сюда смотришь?"
    Stage.TOWARD_EQUATOR -> "Приближаемся к экватору. Иди работай, тебе тут ещё куковать и куковать"
    Stage.EQUATOR -> "Экватор, иди отпразднуй чаем с булочкой"
    Stage.PAST_EQUATOR -> "Экватор пройден, но ты сиди и не выпендривайся"
    Stage.SOON -> "Скоро домой, но особо не надейся"
    Stage.REPLACEMENT -> "Сменщика уже нашли?"
    Stage.PACK -> "Собирай чемодан"
    Stage.AT_100, Stage.OVER, Stage.DISASTER -> "Сидим на чемоданах"
}

fun headline(s: Stage): String = when (s) {
    Stage.OVER -> "Перекуковал"
    Stage.DISASTER -> "Чуваааак, это пиздец"
    else -> "Куковать ещё"
}

fun displayDays(st: ContractState): Int = if (st.isOver) st.overdue else st.remaining

fun mood(s: Stage): String = when (s) {
    Stage.START -> "Штиль ☀️"
    Stage.TOWARD_EQUATOR -> "Лёгкая зыбь 🌤"
    Stage.EQUATOR, Stage.PAST_EQUATOR -> "Свежий ветер 🌥"
    Stage.SOON -> "Волнение 🌧"
    Stage.REPLACEMENT, Stage.PACK -> "Шторм ⛈"
    Stage.AT_100, Stage.OVER -> "Девятый вал 🌊"
    Stage.DISASTER -> "Апокалипсис 💀"
}

fun formatDate(d: LocalDate): String =
    "${d.dayOfMonth} ${MONTHS_GEN[d.monthValue - 1]} ${d.year}, ${DOW[d.dayOfWeek.value - 1]}"

data class Ach(val emoji: String, val title: String, val desc: String, val done: Boolean)

fun achievements(maxElapsed: Int, maxPct: Double, hist: Int, survived: Boolean): List<Ach> = listOf(
    Ach("⚓", "Первый день", "Прожить хотя бы день на борту", maxElapsed >= 1),
    Ach("📅", "Неделя без берега", "7 дней контракта", maxElapsed >= 7),
    Ach("🌐", "Первый экватор", "Дойти до 50%", maxPct >= 50.0),
    Ach("💯", "Сто дней без берега", "100 дней на борту", maxElapsed >= 100),
    Ach("🧳", "Собирал чемодан", "Дойти до 95%", maxPct >= 95.0),
    Ach("🐟", "Перекуковал", "Остаться дольше контракта", maxPct > 100.0),
    Ach("🎮", "Ты выжил", "Пройти игру после 110%", survived),
    Ach("🧭", "Ветеран", "Закрыть 3 контракта", hist >= 3)
)
