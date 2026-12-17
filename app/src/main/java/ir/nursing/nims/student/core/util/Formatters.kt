package ir.nursing.nims.student.core.util

import java.time.Instant
import java.time.ZoneId

/**
 * قالب‌بندی نمایشی: ارقام فارسی، تاریخ شمسی، امتیاز و درصد.
 */
object Formatters {

    private val persianDigits = mapOf(
        '0' to '۰', '1' to '۱', '2' to '۲', '3' to '۳', '4' to '۴',
        '5' to '۵', '6' to '۶', '7' to '۷', '8' to '۸', '9' to '۹'
    )

    fun toPersianDigits(value: String): String = buildString {
        value.forEach { append(persianDigits[it] ?: it) }
    }

    fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

    fun toPersianDigits(value: Long): String = toPersianDigits(value.toString())

    /** ۱۴۰۳/۰۷/۱۲ */
    fun formatJalaliDate(iso: String?): String =
        DateUtils.parseDate(iso)?.let { DateUtils.jalaliNumeric(it) } ?: toPersianDigits(iso ?: "")

    /** ۱۲ مهر ۱۴۰۳ */
    fun formatJalaliDateLong(iso: String?): String =
        DateUtils.parseDate(iso)?.let { DateUtils.jalaliLong(it) } ?: toPersianDigits(iso ?: "")

    /** پنجشنبه ۱۲ مهر ۱۴۰۳ */
    fun formatJalaliDateWithWeekday(iso: String?): String =
        DateUtils.parseDate(iso)?.let { DateUtils.jalaliWithWeekday(it) } ?: toPersianDigits(iso ?: "")

    /** تاریخ + ساعت از ISO کامل */
    fun formatJalaliDateTime(iso: String?): String {
        val date = DateUtils.parseDate(iso)?.let { DateUtils.jalaliLong(it) } ?: return ""
        val time = DateUtils.timeOf(iso)
        return if (time.isBlank()) toPersianDigits(date) else toPersianDigits("$date — $time")
    }

    /** ۱۴:۳۲ برای «ذخیره شد در …» */
    fun formatTimeOfDay(epochMillis: Long): String {
        val time = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalTime()
        return toPersianDigits("%02d:%02d".format(time.hour, time.minute))
    }

    /** ساعت‌های ساده رکورد مثل 08:00 */
    fun formatSimpleTime(value: String?): String = toPersianDigits(value ?: "")

    /** ۰۸:۰۰ تا ۱۲:۰۰ */
    fun formatTimeRange(start: String?, end: String?): String =
        "${formatSimpleTime(start)} تا ${formatSimpleTime(end)}"

    /** ۱۸ از ۲۰ */
    fun formatScore(score: Int, max: Int): String = toPersianDigits("$score از $max")

    /** ٪۷۵ */
    fun formatPercent(percent: Int): String = "٪${toPersianDigits(percent)}"

    fun formatWeight(weight: Float): String = "٪${toPersianDigits((weight * 100).toInt())}"
}
