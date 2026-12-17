package ir.nursing.nims.student.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * رنگ‌های تم اپ «کارآموزیار».
 * primary تیل پزشکی آرام #00695C، خطا #C62828، پس‌زمینه روشن #FAFAFA، موفق #2E7D32.
 * هر دو حالت روشن و تیره مطابق سند طراحی تعریف شده است.
 */

// ---------- رنگ‌های پایه برند ----------
val NimsBrandPrimary = Color(0xFF00695C)
val NimsBrandError = Color(0xFFC62828)
val NimsBrandSuccess = Color(0xFF2E7D32)
val NimsBrandSurfaceLight = Color(0xFFFAFAFA)

// ---------- طرح رنگی روشن ----------
val NimsLightColors = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB2DFDB),
    onPrimaryContainer = Color(0xFF00201C),
    inversePrimary = Color(0xFF53D6BC),
    secondary = Color(0xFF4A6360),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E3),
    onSecondaryContainer = Color(0xFF05201D),
    tertiary = Color(0xFF456179),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCE1F2),
    onTertiaryContainer = Color(0xFF001E30),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF191C1B),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF191C1B),
    surfaceVariant = Color(0xFFDBE5E1),
    onSurfaceVariant = Color(0xFF3F4946),
    surfaceTint = Color(0xFF00695C),
    inverseSurface = Color(0xFF2E3130),
    inverseOnSurface = Color(0xFFEFF1F0),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF6F7976),
    outlineVariant = Color(0xFFBEC9C5),
    scrim = Color(0xFF000000),
)

// ---------- طرح رنگی تیره ----------
val NimsDarkColors = darkColorScheme(
    primary = Color(0xFF53D6BC),
    onPrimary = Color(0xFF003730),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF74F8E0),
    inversePrimary = Color(0xFF00695C),
    secondary = Color(0xFFB1CCC7),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF334B47),
    onSecondaryContainer = Color(0xFFCCE8E3),
    tertiary = Color(0xFFB3CBE3),
    onTertiary = Color(0xFF143349),
    tertiaryContainer = Color(0xFF2D4960),
    onTertiaryContainer = Color(0xFFD0E4F5),
    background = Color(0xFF111413),
    onBackground = Color(0xFFE1E3E1),
    surface = Color(0xFF111413),
    onSurface = Color(0xFFE1E3E1),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C5),
    surfaceTint = Color(0xFF53D6BC),
    inverseSurface = Color(0xFFE1E3E1),
    inverseOnSurface = Color(0xFF2E3130),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF89938F),
    outlineVariant = Color(0xFF3F4946),
    scrim = Color(0xFF000000),
)

// ---------- رنگ‌های معنایی: موفق / هشدار / اطلاع ----------
val NimsSuccessLight = Color(0xFF2E7D32)
val NimsSuccessContainerLight = Color(0xFFDCEDC8)
val NimsOnSuccessContainerLight = Color(0xFF1B5E20)
val NimsSuccessDark = Color(0xFFA5D6A7)
val NimsSuccessContainerDark = Color(0xFF1B4B1F)
val NimsOnSuccessContainerDark = Color(0xFFC8E6C9)

val NimsWarningLight = Color(0xFF9A6700)
val NimsWarningContainerLight = Color(0xFFFFECB3)
val NimsOnWarningContainerLight = Color(0xFF5B4300)
val NimsWarningDark = Color(0xFFFFD54F)
val NimsWarningContainerDark = Color(0xFF5C4300)
val NimsOnWarningContainerDark = Color(0xFFFFDF9E)

val NimsInfoLight = Color(0xFF1565C0)
val NimsInfoContainerLight = Color(0xFFDBEAFE)
val NimsOnInfoContainerLight = Color(0xFF0D47A1)
val NimsInfoDark = Color(0xFF9ECAFF)
val NimsInfoContainerDark = Color(0xFF1E4A73)
val NimsOnInfoContainerDark = Color(0xFFD6E7FF)
