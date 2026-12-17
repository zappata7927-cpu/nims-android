package ir.nursing.nims.student.ui.navigation

/**
 * قرارداد مسیرهای ناوبری اپ — نام مسیرها دقیقاً مطابق توافق همه ایجنت‌هاست.
 */
sealed class Screen(val route: String) {

    /** صفحه ورود: شماره دانشجویی + رمز عبور */
    data object Login : Screen("login")

    /** صفحه اصلی: هدر پروفایل + آمار + شش کارت مسیریابی */
    data object Home : Screen("home")

    /** فهرست جلسات بالینی */
    data object Sessions : Screen("sessions")

    /** جزئیات یک جلسه */
    data object SessionDetail : Screen("sessions_detail/{sessionId}") {
        const val ARG_SESSION_ID = "sessionId"
        fun create(sessionId: String): String = "sessions_detail/$sessionId"
    }

    /** فهرست لاگ‌بوک‌ها */
    data object Logbooks : Screen("logbooks")

    /**
     * فرم لاگ‌بوک؛ [NEW] برای ایجاد گزارش جدید از روی انتخاب جلسه.
     * پیش‌نویس از [SessionLogbookNew] یا انتخاب جلسه ساخته می‌شود.
     */
    data object LogbookForm : Screen("logbook_form/{logbookId}") {
        const val ARG_LOGBOOK_ID = "logbookId"
        const val NEW = "new"
        fun create(logbookId: String): String = "logbook_form/$logbookId"
    }

    /** جزئیات یک لاگ‌بوک (خواندنی + تاریخچه وضعیت) */
    data object LogbookDetail : Screen("logbook_detail/{logbookId}") {
        const val ARG_LOGBOOK_ID = "logbookId"
        fun create(logbookId: String): String = "logbook_detail/$logbookId"
    }

    /** بانک مهارت‌های بالینی */
    data object Skills : Screen("skills")

    /** پیام‌های استاد و اطلاعیه‌ها */
    data object Messages : Screen("messages")

    /** گزارش عملکرد: ارزیابی خودکار + نمرات استاد */
    data object Performance : Screen("performance")

    /** تنظیمات: همگام‌سازی، تلگرام، خروج */
    data object Settings : Screen("settings")

    /** ساخت پیش‌نویس لاگ‌بوک برای جلسه داده‌شده و سپس باز کردن فرم */
    data object SessionLogbookNew : Screen("session_logbook_new/{sessionId}") {
        const val ARG_SESSION_ID = "sessionId"
        fun create(sessionId: String): String = "session_logbook_new/$sessionId"
    }
}
