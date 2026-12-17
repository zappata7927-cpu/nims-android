@file:OptIn(ExperimentalMaterial3Api::class)

package ir.nursing.nims.student.ui.logbook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nursing.nims.student.core.util.Formatters
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.StatusHistoryEntry

/**
 * نمای کامل گزارش بالینی (فقط-خواندنی): مشخصات، مهارت‌ها، گزارش علمی، تفکر بالینی،
 * خودارزیابی، تاریخچه وضعیت‌ها، بازخورد استاد، وضعیت همگام‌سازی و بنر تعارض.
 */
@Composable
fun LogbookDetailScreen(
    logbookId: String,
    onEdit: (String) -> Unit,
    viewModel: LogbookDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val logbook = state.logbook

    LaunchedEffect(logbookId) {
        viewModel.load(logbookId)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = "جزئیات گزارش بالینی") },
                    actions = {
                        if (state.refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .size(22.dp),
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            IconButton(onClick = { viewModel.refreshFromServer() }) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "به‌روزرسانی",
                                )
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            when {
                state.loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "در حال بارگذاری گزارش…")
                    }
                }

                logbook == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = state.error ?: "گزارش یافت نشد",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { viewModel.refreshFromServer() }) {
                            Text(text = "به‌روزرسانی از سرور")
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // بنر تعارض نسخه
                        if (state.conflict != null) {
                            item(key = "conflict") {
                                ConflictBanner(
                                    reason = state.conflict?.reason,
                                    onAcknowledge = { viewModel.acknowledgeConflict() },
                                )
                            }
                        }

                        item(key = "header") {
                            HeaderCard(logbook = logbook, sessionSupervisor = state.session?.supervisorName)
                        }

                        item(key = "skills") {
                            SkillsSection(logbook = logbook)
                        }

                        item(key = "report") {
                            TextSection(
                                title = "گزارش علمی",
                                entries = listOf(
                                    "شرح فعالیت‌های انجام‌شده" to logbook.activitiesSummary,
                                    "مهم‌ترین آموخته‌های علمی" to logbook.learnings,
                                    "مهارت‌های جدید" to logbook.newSkills,
                                    "مشکلات بالینی مشاهده‌شده" to logbook.observedProblems,
                                    "چالش‌های آموزشی" to logbook.educationalChallenges,
                                    "تحلیل موقعیت بالینی" to logbook.clinicalSituation,
                                    "نیازهای مطالعه بیشتر" to logbook.studyNeeds,
                                    "برنامه یادگیری جلسه آینده" to logbook.nextSessionPlan,
                                ),
                            )
                        }

                        item(key = "thinking") {
                            TextSection(
                                title = "تفکر بالینی",
                                entries = listOf(
                                    "۱. شرح موقعیت" to logbook.clinicalThinking.situation,
                                    "۲. مشکل اصلی بیمار" to logbook.clinicalThinking.mainProblem,
                                    "۳. گردآوری داده‌ها" to logbook.clinicalThinking.dataGathering,
                                    "۴. اولویت‌بندی" to logbook.clinicalThinking.priorities,
                                    "۵. تشخیص‌های پرستاری" to logbook.clinicalThinking.nursingDiagnoses,
                                    "۶. اهداف مراقبتی" to logbook.clinicalThinking.careGoals,
                                    "۷. مداخلات پرستاری" to logbook.clinicalThinking.interventions,
                                    "۸. ارزشیابی" to logbook.clinicalThinking.evaluation,
                                ),
                            )
                        }

                        item(key = "self") {
                            SelfAssessmentSection(logbook = logbook)
                        }

                        item(key = "history") {
                            HistorySection(history = logbook.history)
                        }

                        item(key = "actions") {
                            if (logbook.status.isEditable) {
                                Button(
                                    onClick = { onEdit(logbook.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "ویرایش گزارش")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConflictBanner(
    reason: String?,
    onAcknowledge: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "تعارض نسخه — نسخه سرور حفظ شد؛ نسخه شما بایگانی است",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            if (!reason.isNullOrBlank()) {
                Text(
                    text = "دلیل: $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            TextButton(onClick = onAcknowledge) {
                Text(text = "متوجه شدم", color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

@Composable
private fun HeaderCard(
    logbook: Logbook,
    sessionSupervisor: String?,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (logbook.sessionNumber > 0) {
                        "جلسه ${Formatters.toPersianDigits(logbook.sessionNumber)}"
                    } else {
                        "جلسه بدون شماره"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                LogbookStatusChip(status = logbook.status)
            }

            InfoRow(label = "تاریخ", value = Formatters.formatJalaliDateWithWeekday(logbook.date))
            InfoRow(label = "بیمارستان", value = logbook.hospitalName)
            InfoRow(label = "مربی", value = sessionSupervisor ?: "—")
            InfoRow(
                label = "ساعت برگزاری",
                value = Formatters.formatTimeRange(logbook.startTime, logbook.endTime),
            )
            InfoRow(label = "وضعیت حضور", value = stringResource(logbook.attendance.labelRes))

            if (logbook.pendingSync) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "تغییرات محلی در صف ارسال است و پس از اتصال به اینترنت همگام می‌شود",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            if (!logbook.syncError.isNullOrBlank()) {
                Text(
                    text = "خطای آخرین همگام‌سازی: ${logbook.syncError}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (logbook.status == LogbookStatus.REVISION_REQUIRED) {
                val comment = logbook.history
                    .lastOrNull { it.status == LogbookStatus.REVISION_REQUIRED && !it.comment.isNullOrBlank() }
                    ?.comment
                if (!comment.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "نیاز به اصلاح:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = comment,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            if (logbook.status.isApproved) {
                Text(
                    text = "این گزارش تأییدشده است و فقط-خواندنی می‌باشد.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SkillsSection(logbook: Logbook) {
    DetailSection(title = "فعالیت‌های بالینی (${Formatters.toPersianDigits(logbook.skillRecords.size)} مورد)") {
        if (logbook.skillRecords.isEmpty()) {
            Text(
                text = "برای این جلسه مهارتی ثبت نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            logbook.skillRecords.forEach { record ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = record.displayName.ifBlank { "مهارت بدون نام" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "تعداد: ${Formatters.toPersianDigits(record.count)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = participationLabel(record.participationLevel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "تسلط ${Formatters.toPersianDigits(record.mastery)} از ۵",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        LinearProgressIndicator(
                            progress = { record.mastery / 5f },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp),
                        )
                    }
                    if (record.needsRetraining) {
                        Text(
                            text = "نیاز به آموزش مجدد دارد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (record.notes.isNotBlank()) {
                        Text(
                            text = "توضیح: ${record.notes}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelfAssessmentSection(logbook: Logbook) {
    DetailSection(title = "خودارزیابی") {
        val values = selfAssessmentValues(logbook.selfAssessment)
        selfAssessmentLabels.forEachIndexed { index, label ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                LinearProgressIndicator(
                    progress = { values[index] / 5f },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Formatters.toPersianDigits(values[index]),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun TextSection(
    title: String,
    entries: List<Pair<String, String>>,
) {
    DetailSection(title = title) {
        entries.forEach { (label, value) ->
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = value.ifBlank { "—" },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (value.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun HistorySection(history: List<StatusHistoryEntry>) {
    DetailSection(title = "تاریخچه وضعیت‌ها") {
        if (history.isEmpty()) {
            Text(
                text = "هنوز تغییر وضعیتی ثبت نشده است؛ پس از ارسال گزارش، سیر بررسی اینجا نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            history.forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(12.dp)
                            .background(logbookStatusColor(entry.status), CircleShape),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(entry.status.labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = logbookStatusColor(entry.status),
                            )
                            Text(
                                text = Formatters.formatJalaliDateTime(entry.at),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (entry.byName.isNotBlank()) {
                            Text(
                                text = "بررسی‌کننده: ${entry.byName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!entry.comment.isNullOrBlank()) {
                            Text(
                                text = "توضیح: ${entry.comment}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (index < history.lastIndex) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .padding(start = 5.dp)
                                    .width(2.dp)
                                    .height(14.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}
