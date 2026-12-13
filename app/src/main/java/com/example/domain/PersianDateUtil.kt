package com.example.domain

import java.util.Calendar
import java.util.GregorianCalendar

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<JalaliDate> {

    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toShortString(): String =
        "%04d/%02d/%02d".format(year, month, day)

    fun toPersianShortString(): String =
        PersianDateUtil.toPersianDigits(toShortString())

    fun toLongPersianString(): String {
        val monthName = MONTH_NAMES.getOrElse(month - 1) { "" }
        return "${PersianDateUtil.toPersianDigits(day.toString())} $monthName ${PersianDateUtil.toPersianDigits(year.toString())}"
    }

    fun monthName(): String = MONTH_NAMES.getOrElse(month - 1) { "" }

    companion object {
        val MONTH_NAMES = listOf(
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند",
        )

        val WEEKDAY_NAMES = listOf(
            "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
        )

        val WEEKDAY_SHORT_NAMES = listOf(
            "ش", "ی", "د", "س", "چ", "پ", "ج"
        )
    }
}

data class GregorianDate(
    val year: Int,
    val month: Int,
    val day: Int,
)

object PersianDateUtil {

    private val LEAP_MOD_33_REMAINDERS = setOf(1, 5, 9, 13, 17, 22, 26, 30)

    private val FIXED_IRAN_HOLIDAYS: Map<Pair<Int, Int>, String> = mapOf(
        (1 to 1) to "عید نوروز",
        (1 to 2) to "عید نوروز",
        (1 to 3) to "عید نوروز",
        (1 to 4) to "عید نوروز",
        (1 to 12) to "روز جمهوری اسلامی",
        (1 to 13) to "روز طبیعت",
        (3 to 14) to "رحلت امام خمینی",
        (3 to 15) to "قیام ۱۵ خرداد",
        (11 to 22) to "پیروزی انقلاب اسلامی",
        (12 to 29) to "ملی شدن صنعت نفت",
    )

    fun toPersianDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> append(('۰'.code + (ch.code - '0'.code)).toChar())
                in '٠'..'٩' -> append(('۰'.code + (ch.code - '٠'.code)).toChar())
                else -> append(ch)
            }
        }
    }

    fun toLatinDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> append(ch)
            }
        }
    }

    fun isJalaliLeapYear(jy: Int): Boolean {
        val mod = ((jy % 33) + 33) % 33
        return mod in LEAP_MOD_33_REMAINDERS
    }

    fun daysInJalaliMonth(jy: Int, jm: Int): Int = when (jm) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isJalaliLeapYear(jy)) 30 else 29
        else -> 30
    }

    fun holidayTitleOrNull(jm: Int, jd: Int): String? =
        FIXED_IRAN_HOLIDAYS[jm to jd]

    /**
     * Returns 0 = Saturday (شنبه) through 6 = Friday (جمعه).
     */
    fun jalaliDayOfWeek(jy: Int, jm: Int, jd: Int): Int {
        val g = jalaliToGregorian(jy, jm, jd)
        val cal = GregorianCalendar(g.year, g.month - 1, g.day)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun isFridayOrHoliday(jy: Int, jm: Int, jd: Int): Boolean =
        jalaliDayOfWeek(jy, jm, jd) == 6 || FIXED_IRAN_HOLIDAYS.containsKey(jm to jd)

    fun todayJalali(calendar: Calendar = Calendar.getInstance()): JalaliDate =
        gregorianToJalali(
            gy = calendar.get(Calendar.YEAR),
            gm = calendar.get(Calendar.MONTH) + 1,
            gd = calendar.get(Calendar.DAY_OF_MONTH),
        )

    fun todayShortString(calendar: Calendar = Calendar.getInstance()): String =
        todayJalali(calendar).toShortString()

    fun todayLongString(calendar: Calendar = Calendar.getInstance()): String {
        val jalali = todayJalali(calendar)
        val weekday = when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "شنبه"
            Calendar.SUNDAY -> "یکشنبه"
            Calendar.MONDAY -> "دوشنبه"
            Calendar.TUESDAY -> "سه‌شنبه"
            Calendar.WEDNESDAY -> "چهارشنبه"
            Calendar.THURSDAY -> "پنجشنبه"
            Calendar.FRIDAY -> "جمعه"
            else -> ""
        }
        return "$weekday ${jalali.toLongPersianString()}"
    }

    fun parseJalaliDate(raw: String): JalaliDate? {
        val clean = toLatinDigits(raw).trim().replace('-', '/')
        val parts = clean.split('/')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1300..1500 || m !in 1..12) return null
        val maxDay = daysInJalaliMonth(y, m)
        if (d !in 1..maxDay) return null
        return JalaliDate(y, m, d)
    }

    fun toEpochDay(date: JalaliDate): Long {
        val g = jalaliToGregorian(date.year, date.month, date.day)
        return gregorianToEpochDay(g.year, g.month, g.day)
    }

    fun daysBetween(from: JalaliDate, to: JalaliDate): Long =
        toEpochDay(to) - toEpochDay(from)

    fun addDays(date: JalaliDate, deltaDays: Int): JalaliDate {
        val g = jalaliToGregorian(date.year, date.month, date.day)
        val cal = GregorianCalendar(g.year, g.month - 1, g.day)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun relativeDayLabel(target: JalaliDate, today: JalaliDate = todayJalali()): String {
        val diff = daysBetween(today, target)
        return when {
            diff == 0L -> "امروز"
            diff == 1L -> "فردا"
            diff == 2L -> "پس‌فردا"
            diff == -1L -> "دیروز"
            diff > 0L -> "${toPersianDigits(diff.toString())} روز مانده"
            else -> "${toPersianDigits((-diff).toString())} روز گذشته"
        }
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(year = jy, month = jm, day = jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): GregorianDate {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days--
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isGregLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isGregLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return GregorianDate(year = gy, month = gm, day = gd)
    }

    private fun gregorianToEpochDay(year: Int, month: Int, day: Int): Long {
        var y = year.toLong()
        val m = month.toLong()
        var adjust = (14L - m) / 12L
        y += 4800L - adjust
        val mm = m + 12L * adjust - 3L
        val jdn = day + (153L * mm + 2L) / 5L + 365L * y + y / 4L - y / 100L + y / 400L - 32045L
        return jdn - 2440588L
    }
}
