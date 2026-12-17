package ir.nursing.nims.student.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * خانواده فونت «وزیرمتن» با تشخیص امن منابع در زمان اجرا.
 *
 * فایل‌های `vazirmatn_regular.ttf`، `vazirmatn_medium.ttf` و `vazirmatn_bold.ttf`
 * باید در `app/src/main/res/font/` قرار بگیرند (راهنمای دانلود در README اندروید).
 * از آنجا که کامپایل نباید به وجود این فایل‌ها وابسته باشد، شناسه منابع با
 * `resources.getIdentifier` در زمان اجرا جستجو می‌شود و اگر منبع موجود نباشد،
 * `FontFamily.Default` به‌عنوان جایگزین استفاده می‌شود.
 *
 * پس از افزودن فایل‌ها، برای ارجاع مستقیم (کارایی بیشتر) می‌توان این تابع را به شکل
 * زیر بازنویسی کرد:
 * ```
 * FontFamily(
 *     Font(R.font.vazirmatn_regular, FontWeight.Normal),
 *     Font(R.font.vazirmatn_medium, FontWeight.Medium),
 *     Font(R.font.vazirmatn_bold, FontWeight.Bold),
 * )
 * ```
 */
@Composable
fun vazirmatnFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val resources = context.resources
            val packageName = context.packageName
            val regularId = resources.getIdentifier("vazirmatn_regular", "font", packageName)
            val mediumId = resources.getIdentifier("vazirmatn_medium", "font", packageName)
            val boldId = resources.getIdentifier("vazirmatn_bold", "font", packageName)
            if (regularId != 0 && mediumId != 0 && boldId != 0) {
                FontFamily(
                    Font(resId = regularId, weight = FontWeight.Normal),
                    Font(resId = mediumId, weight = FontWeight.Medium),
                    Font(resId = boldId, weight = FontWeight.Bold),
                )
            } else {
                FontFamily.Default
            }
        }.getOrDefault(FontFamily.Default)
    }
}

private fun TextStyle.withFamily(fontFamily: FontFamily): TextStyle = copy(fontFamily = fontFamily)

/** تایپوگرافی استاندارد اپ با اعمال خانواده فونت روی همه سبک‌ها */
fun nimsTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.withFamily(fontFamily),
        displayMedium = base.displayMedium.withFamily(fontFamily),
        displaySmall = base.displaySmall.withFamily(fontFamily),
        headlineLarge = base.headlineLarge.withFamily(fontFamily),
        headlineMedium = base.headlineMedium.withFamily(fontFamily),
        headlineSmall = base.headlineSmall.withFamily(fontFamily),
        titleLarge = base.titleLarge.withFamily(fontFamily),
        titleMedium = base.titleMedium.withFamily(fontFamily),
        titleSmall = base.titleSmall.withFamily(fontFamily),
        bodyLarge = base.bodyLarge.withFamily(fontFamily),
        bodyMedium = base.bodyMedium.withFamily(fontFamily),
        bodySmall = base.bodySmall.withFamily(fontFamily),
        labelLarge = base.labelLarge.withFamily(fontFamily),
        labelMedium = base.labelMedium.withFamily(fontFamily),
        labelSmall = base.labelSmall.withFamily(fontFamily),
    )
}
