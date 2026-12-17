package ir.nursing.nims.student.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** شکل‌های استاندارد اپ: کارت‌های گرد و نرم برای چیدمان فارسی */
val NimsShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * تم اصلی اپ «کارآموزیار».
 * رنگ محور مارک باقی می‌ماند (dynamic color به‌صورت پیش‌فرض غیرفعال است
 * تا رنگ تیل پزشکی در همه دستگاه‌ها حفظ شود) و فونت وزیرمتن با fallback امن اعمال می‌شود.
 */
@Composable
fun NimsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) NimsDarkColors else NimsLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = nimsTypography(vazirmatnFontFamily()),
        shapes = NimsShapes,
        content = content,
    )
}
