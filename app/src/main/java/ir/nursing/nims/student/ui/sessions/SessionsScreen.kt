package ir.nursing.nims.student.ui.sessions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nursing.nims.student.R
import ir.nursing.nims.student.core.util.Formatters
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.ui.components.EmptyState
import ir.nursing.nims.student.ui.components.ErrorBanner
import ir.nursing.nims.student.ui.components.NimsCard
import ir.nursing.nims.student.ui.components.NimsTopBar
import ir.nursing.nims.student.ui.components.OfflineBanner
import ir.nursing.nims.student.ui.components.rememberErrorMessage

/**
 * فهرست جلسات کارآموزی: تاریخ شمسی، شماره جلسه، بیمارستان، بخش، ساعت و موضوع.
 * انتخاب جلسه → جزئیات جلسه.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    viewModel: SessionsViewModel = hiltViewModel(),
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            NimsTopBar(
                title = stringResource(R.string.sessions_title),
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = viewModel::refresh,
                        enabled = !refreshing,
                    ) {
                        if (refreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OfflineBanner(visible = !isOnline)
            error?.let {
                ErrorBanner(
                    message = rememberErrorMessage(it),
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            if (sessions.isEmpty() && !refreshing) {
                EmptyState(
                    title = stringResource(R.string.sessions_empty_title),
                    subtitle = stringResource(R.string.sessions_empty_subtitle),
                    icon = Icons.Outlined.Event,
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(sessions, key = { it.id }) { session ->
                        SessionItem(session = session, onClick = { onOpenSession(session.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionItem(session: ClinicalSession, onClick: () -> Unit) {
    NimsCard(
        onClick = onClick,
        title = stringResource(R.string.session_number, Formatters.toPersianDigits(session.sessionNumber)),
        subtitle = Formatters.formatJalaliDateWithWeekday(session.date),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            session.topic?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            InfoLine(icon = Icons.Outlined.LocalHospital, text = session.hospitalName)
            InfoLine(icon = Icons.Outlined.HomeWork, text = session.departmentName)
            InfoLine(
                icon = Icons.Outlined.Schedule,
                text = stringResource(
                    R.string.session_time_range,
                    Formatters.formatSimpleTime(session.startTime),
                    Formatters.formatSimpleTime(session.endTime),
                ),
            )
            InfoLine(
                icon = Icons.Outlined.Person,
                text = "${stringResource(R.string.label_supervisor)}: ${session.supervisorName}",
            )
        }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
