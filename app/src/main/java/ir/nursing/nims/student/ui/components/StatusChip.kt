package ir.nursing.nims.student.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.ui.theme.NimsOnSuccessContainerDark
import ir.nursing.nims.student.ui.theme.NimsOnSuccessContainerLight
import ir.nursing.nims.student.ui.theme.NimsOnWarningContainerDark
import ir.nursing.nims.student.ui.theme.NimsOnWarningContainerLight
import ir.nursing.nims.student.ui.theme.NimsSuccessContainerDark
import ir.nursing.nims.student.ui.theme.NimsSuccessContainerLight
import ir.nursing.nims.student.ui.theme.NimsWarningContainerDark
import ir.nursing.nims.student.ui.theme.NimsWarningContainerLight

/**
 * جفت رنگ (پس‌زمینه، محتوا) چایپ برای هر وضعیت لاگ‌بوک.
 * پیش‌نویس → سطح خنثی، ارسال‌شده → ثانویه، در حال بررسی → سوم،
 * نیازمند اصلاح → کهربایی، تأییدشده → سبز موفقیت، ردشده → قرمز خطا.
 */
@Composable
fun statusChipColors(status: LogbookStatus): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    val scheme = MaterialTheme.colorScheme
    return when (status) {
        LogbookStatus.DRAFT -> scheme.surfaceVariant to scheme.onSurfaceVariant
        LogbookStatus.SUBMITTED -> scheme.secondaryContainer to scheme.onSecondaryContainer
        LogbookStatus.UNDER_REVIEW -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        LogbookStatus.REVISION_REQUIRED ->
            if (dark) NimsWarningContainerDark to NimsOnWarningContainerDark
            else NimsWarningContainerLight to NimsOnWarningContainerLight
        LogbookStatus.APPROVED ->
            if (dark) NimsSuccessContainerDark to NimsOnSuccessContainerDark
            else NimsSuccessContainerLight to NimsOnSuccessContainerLight
        LogbookStatus.REJECTED -> scheme.errorContainer to scheme.onErrorContainer
    }
}

/**
 * چایپ وضعیت لاگ‌بوک: برچسب فارسی از [LogbookStatus.labelRes] + رنگ معنایی.
 * با [withDescription] توضیح وضعیت (descRes) هم نمایش داده می‌شود.
 */
@Composable
fun StatusChip(
    status: LogbookStatus,
    modifier: Modifier = Modifier,
    withDescription: Boolean = false,
) {
    val (container, contentColor) = statusChipColors(status)
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(container)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(contentColor),
                )
                Text(
                    text = stringResource(status.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                )
            }
        }
        if (withDescription) {
            Text(
                text = stringResource(status.descRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
