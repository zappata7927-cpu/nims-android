package ir.nursing.nims.student.ui.home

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nursing.nims.student.R
import ir.nursing.nims.student.core.util.Formatters
import ir.nursing.nims.student.domain.model.StudentProfile
import ir.nursing.nims.student.domain.model.StudentStats
import ir.nursing.nims.student.domain.model.SyncState
import ir.nursing.nims.student.ui.components.ErrorBanner
import ir.nursing.nims.student.ui.components.NimsCard
import ir.nursing.nims.student.ui.components.NimsTopBar
import ir.nursing.nims.student.ui.components.OfflineBanner
import ir.nursing.nims.student.ui.components.ProgressStat
import ir.nursing.nims.student.ui.components.rememberErrorMessage
import ir.nursing.nims.student.ui.theme.NimsSuccessLight
import ir.nursing.nims.student.ui.theme.NimsWarningLight

/**
 * صفحه اصلی: هدر پروفایل، کارت‌های آماری، نوار پیشرفت دوره و
 * شش کارت مسیریابی (جلسات، ثبت لاگ‌بوک، مهارت‌ها، پیام‌ها، عملکرد، برنامه کارآموزی).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSessions: () -> Unit,
    onOpenLogbooks: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val unreadMessages by viewModel.unreadMessages.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            NimsTopBar(
                title = stringResource(R.string.app_name),
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !refreshing) {
                        if (refreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OfflineBanner(visible = !isOnline)
            error?.let {
                ErrorBanner(message = rememberErrorMessage(it), onRetry = viewModel::refresh)
            }
            HomeHeaderCard(profile = profile)
            profile?.stats?.let { stats ->
                HomeStatsSection(stats = stats)
            }
            HomeNavigationCards(
                unreadMessages = unreadMessages,
                onOpenSessions = onOpenSessions,
                onOpenLogbooks = onOpenLogbooks,
                onOpenSkills = onOpenSkills,
                onOpenMessages = onOpenMessages,
                onOpenPerformance = onOpenPerformance,
                onOpenSchedule = onOpenSchedule,
            )
            HomeSyncFooter(syncState = syncState)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HomeHeaderCard(profile: StudentProfile?) {
    NimsCard(contentPadding = PaddingValues(16.dp)) {
        val current = profile
        if (current == null) {
            Text(
                text = stringResource(R.string.label_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = current.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.home_header_role),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HomeInfoRow(stringResource(R.string.home_label_student_number), Formatters.toPersianDigits(current.studentNumber))
                HomeInfoRow(stringResource(R.string.home_label_term), Formatters.toPersianDigits(current.term))
                HomeInfoRow(
                    stringResource(R.string.home_label_group),
                    current.groups.joinToString("، ") { it.name }.ifBlank { stringResource(R.string.label_none) },
                )
                HomeInfoRow(
                    stringResource(R.string.home_label_department),
                    current.currentDepartment.ifBlank { stringResource(R.string.label_none) },
                )
                HomeInfoRow(
                    stringResource(R.string.home_label_professor),
                    current.professorName.ifBlank { stringResource(R.string.label_none) },
                )
            }
        }
    }
}

@Composable
private fun HomeInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeStatsSection(stats: StudentStats) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                title = stringResource(R.string.home_stat_sessions_planned),
                value = stats.sessionsPlanned,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                title = stringResource(R.string.home_stat_sessions_done),
                value = stats.sessionsDone,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                title = stringResource(R.string.home_stat_logbooks_total),
                value = stats.logbooksTotal,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                title = stringResource(R.string.home_stat_logbooks_approved),
                value = stats.logbooksApproved,
                valueColor = NimsSuccessLight,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                title = stringResource(R.string.home_stat_logbooks_revision),
                value = stats.logbooksRevisionRequired,
                valueColor = NimsWarningLight,
                modifier = Modifier.weight(1f),
            )
        }
        NimsCard(contentPadding = PaddingValues(14.dp)) {
            ProgressStat(
                label = stringResource(R.string.home_progress_label, Formatters.formatPercent(stats.progressPercent)),
                value = Formatters.formatPercent(stats.progressPercent),
                fraction = stats.progressPercent / 100f,
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: Int,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.primary,
) {
    NimsCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(
            text = Formatters.toPersianDigits(value),
            style = MaterialTheme.typography.headlineSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HomeNavigationCards(
    unreadMessages: Int,
    onOpenSessions: () -> Unit,
    onOpenLogbooks: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenSchedule: () -> Unit,
) {
    val unreadBadge = if (unreadMessages > 0) {
        stringResource(R.string.home_unread_messages, Formatters.toPersianDigits(unreadMessages))
    } else {
        null
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NavCard(
                titleRes = R.string.home_card_sessions,
                subtitleRes = R.string.home_card_sessions_sub,
                icon = Icons.Outlined.Event,
                onClick = onOpenSessions,
                modifier = Modifier.weight(1f),
            )
            NavCard(
                titleRes = R.string.home_card_logbook,
                subtitleRes = R.string.home_card_logbook_sub,
                icon = Icons.Outlined.MenuBook,
                onClick = onOpenLogbooks,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NavCard(
                titleRes = R.string.home_card_skills,
                subtitleRes = R.string.home_card_skills_sub,
                icon = Icons.Outlined.MedicalServices,
                onClick = onOpenSkills,
                modifier = Modifier.weight(1f),
            )
            NavCard(
                titleRes = R.string.home_card_messages,
                subtitleRes = R.string.home_card_messages_sub,
                icon = Icons.Outlined.Email,
                onClick = onOpenMessages,
                badge = unreadBadge,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NavCard(
                titleRes = R.string.home_card_performance,
                subtitleRes = R.string.home_card_performance_sub,
                icon = Icons.Outlined.Insights,
                onClick = onOpenPerformance,
                modifier = Modifier.weight(1f),
            )
            NavCard(
                titleRes = R.string.home_card_schedule,
                subtitleRes = R.string.home_card_schedule_sub,
                icon = Icons.Outlined.CalendarMonth,
                onClick = onOpenSchedule,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NavCard(
    titleRes: Int,
    subtitleRes: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    NimsCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            badge?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun HomeSyncFooter(syncState: SyncState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = if (syncState.hasNeverSynced) {
                stringResource(R.string.settings_last_sync_never)
            } else {
                stringResource(R.string.home_last_sync, Formatters.formatJalaliDateTime(syncState.lastSyncAt))
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (syncState.pendingCount > 0) {
            Text(
                text = stringResource(R.string.home_pending_sync_count, Formatters.toPersianDigits(syncState.pendingCount)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}
