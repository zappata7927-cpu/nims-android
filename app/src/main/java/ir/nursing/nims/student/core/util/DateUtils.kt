package ir.nursing.nims.student.core.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * تجزیه رشته‌های ISO-8601 قرارداد API و تولید نمایش شمسی.
 * همه تاریخ‌های سرور ISO-8601 UTC هستند.
 */
object DateUtils {

    val jalaliMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    private val persianWeekdays = mapOf(
        DayOfWeek.SATURDAY to "شنبه",
        DayOfWeek.SUNDAY to "یکشنبه",
        DayOfWeek.MONDAY to "دوشنبه",
        DayOfWeek.TUESDAY to "سه‌شنبه",
        DayOfWeek.WEDNESDAY to "چهارشنبه",
        DayOfWeek.THURSDAY to "پنجشنبه",
        DayOfWeek.FRIDAY to "جمعه"
    )

    /** تجزیه نرم تاریخ/زمان ISO با پشتیبانی از فرمت‌های رایج قرارداد */
    fun parseIso(value: String?): ZonedDateTime? {
        if (value.isNullOrBlank()) return null
        return try {
            OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())
        } catch (e: Exception) {
            try {
                Instant.parse(value).atZone(ZoneId.systemDefault())
            } catch (e2: Exception) {
                try {
                    LocalDateTime.parse(value).atZone(ZoneId.systemDefault())
                } catch (e3: Exception) {
                    try {
                        LocalDate.parse(value).atStartOfDay(ZoneId.systemDefault())
                    } catch (e4: Exception) {
                        null
                    }
                }
            }
        }
    }

    /** تاریخ خالص (مثل 2026-12-10) یا بخش تاریخ از ISO کامل */
    fun parseDate(value: String?): LocalDate? {
        if (value.isNullOrBlank()) return null
        return try {
            LocalDate.parse(value.take(10))
        } catch (e: Exception) {
            parseIso(value)?.toLocalDate()
        }
    }

    fun today(): LocalDate = LocalDate.now()

    fun nowIso(): String = OffsetDateTime.now().toString()

    fun toJalali(date: LocalDate): JalaliCalendar.JalaliDate =
        JalaliCalendar.toJalali(date.year, date.monthValue, date.dayOfMonth)

    /** ۱۴۰۳/۰۷/۱۲ */
    fun jalaliNumeric(date: LocalDate): String {
        val j = toJalali(date)
        return "${j.jy}/${"%02d".format(j.jm)}/${"%02d".format(j.jd)}"
    }

    /** ۱۲ مهر ۱۴۰۳ */
    fun jalaliLong(date: LocalDate): String {
        val j = toJalali(date)
        return "${j.jd} ${jalaliMonths[j.jm - 1]} ${j.jy}"
    }

    /** پنجشنبه ۱۲ مهر ۱۴۰۳ */
    fun jalaliWithWeekday(date: LocalDate): String =
        "${weekdayName(date)}، ${jalaliLong(date)}"

    fun weekdayName(date: LocalDate): String =
        persianWeekdays[date.dayOfWeek] ?: ""

    /** ساعت از ISO کامل به وقت محلی: ۱۴:۳۲ */
    fun timeOf(iso: String?): String {
        val zdt = parseIso(iso)
        val time = zdt?.toLocalTime() ?: return ""
        return "%02d:%02d".format(time.hour, time.minute)
    }
}
