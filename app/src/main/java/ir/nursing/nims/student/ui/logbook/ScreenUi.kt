package ir.nursing.nims.student.ui.logbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.nursing.nims.student.core.util.ApiErrorCode
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.SelfAssessment

/**
 * ابزارهای مشترک نمایشی صفحات متعلق به این ماژول‌ها (logbook/skills/messages/reports/settings).
 */

/** رنگ هر وضعیت لاگ‌بوک */
fun logbookStatusColor(status: LogbookStatus): Color = when (status) {
    LogbookStatus.DRAFT -> Color(0xFF757575)
    LogbookStatus.SUBMITTED -> Color(0xFF1565C0)
    LogbookStatus.UNDER_REVIEW -> Color(0xFF6A1B9A)
    LogbookStatus.REVISION_REQUIRED -> Color(0xFFEF6C00)
    LogbookStatus.APPROVED -> Color(0xFF2E7D32)
    LogbookStatus.REJECTED -> Color(0xFFC62828)
}

/** چیپ وضعیت لاگ‌بوک با برچسب فارسی از منبع وضعیت */
@Composable
fun LogbookStatusChip(status: LogbookStatus, modifier: Modifier = Modifier) {
    val color = logbookStatusColor(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        contentColor = color,
    ) {
        Text(
            text = stringResource(status.labelRes),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** پیام فارسی خطا؛ اولویت با پیام فارسی سرور (detail) */
fun persianErrorMessage(error: AppError): String =
    error.serverMessage?.takeIf { it.isNotBlank() } ?: when (error.code) {
        ApiErrorCode.INVALID_CREDENTIALS -> "شماره دانشجویی یا رمز عبور نادرست است"
        ApiErrorCode.FORBIDDEN -> "دسترسی به این بخش مجاز نیست"
        ApiErrorCode.NOT_FOUND -> "مورد مورد نظر یافت نشد"
        ApiErrorCode.VALIDATION_ERROR -> "اطلاعات ارسالی کامل یا معتبر نیست"
        ApiErrorCode.CONFLICT_VERSION -> "تعارض نسخه؛ نسخه سرور تازه‌تر است"
        ApiErrorCode.LOCKED_APPROVED -> "گزارش تأییدشده قابل ویرایش نیست"
        ApiErrorCode.DUPLICATE -> "این مورد قبلاً ثبت شده است"
        ApiErrorCode.IDEMPOTENT_REPLAY -> "این درخواست قبلاً پردازش شده است"
        ApiErrorCode.NETWORK -> "اتصال به سرور برقرار نشد؛ اتصال اینترنت را بررسی کنید"
        ApiErrorCode.SESSION_EXPIRED -> "نشست شما منقضی شده است؛ دوباره وارد شوید"
        ApiErrorCode.UNKNOWN -> "خطای نامشخص؛ بعداً دوباره تلاش کنید"
    }

/** برچسب فارسی سطح مشارکت (قرارداد: ۱ مشاهده تا ۴ مستقل) */
fun participationLabel(level: Int): String = when (level) {
    1 -> "۱ — مشاهده کردم"
    2 -> "۲ — با راهنمایی انجام دادم"
    3 -> "۳ — با نظارت مستقیم انجام دادم"
    else -> "۴ — مستقل در محدوده صلاحیت و با نظارت بالینی انجام دادم"
}

/** برچسب‌های فارسی ۸ شاخص خودارزیابی (ترتیب مطابق قرارداد) */
val selfAssessmentLabels: List<String> = listOf(
    "دانش نظری",
    "مهارت عملی",
    "تفکر انتقادی",
    "ارتباط با بیمار",
    "رعایت اخلاق حرفه‌ای",
    "ایمنی بیمار",
    "مدیریت زمان",
    "اعتمادبه‌نفس بالینی",
)

/** مقادیر ۸ شاخص خودارزیابی به ترتیب قرارداد */
fun selfAssessmentValues(sa: SelfAssessment): List<Int> = listOf(
    sa.theoreticalKnowledge,
    sa.practicalSkill,
    sa.criticalThinking,
    sa.patientCommunication,
    sa.professionalEthics,
    sa.patientSafety,
    sa.timeManagement,
    sa.clinicalConfidence,
)

/** ردیف «عنوان: مقدار» برای نمایش مشخصات */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** حالت خالی ساده */
@Composable
fun EmptyMessage(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
