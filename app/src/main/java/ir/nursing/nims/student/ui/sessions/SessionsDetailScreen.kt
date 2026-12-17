package ir.nursing.nims.student.ui.sessions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nursing.nims.student.R
import ir.nursing.nims.student.core.util.Formatters
import ir.nursing.nims.student.ui.components.NimsCard
import ir.nursing.nims.student.ui.components.NimsTopBar

/**
 * جزئیات جلسه: مشخصات کامل + «ثبت گزارش این جلسه» (ساخت پیش‌نویس لاگ‌بوک)
 * یا «مشاهده لاگ‌بوک این جلسه» اگر از قبل ثبت شده باشد.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsDetailScreen(
    onBack: () -> Unit,
    onCreateLogbook: (String) -> Unit,
    onOpenLogbook: (String) -> Unit,
    viewModel: SessionDetailViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val logbookId by viewModel.logbookId.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { NimsTopBar(title = stringResource(R.string.session_detail_title), onBack = onBack) },
    ) { padding ->
        val current = session
        if (current == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                NimsCard(
                    title = stringResource(R.string.session_number, Formatters.toPersianDigits(current.sessionNumber)),
                    subtitle = Formatters.formatJalaliDateWithWeekday(current.date),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        current.topic?.takeIf { it.isNotBlank() }?.let {
                            DetailRow(stringResource(R.string.label_topic), it)
                        }
                        DetailRow(stringResource(R.string.label_hospital), current.hospitalName)
                        DetailRow(stringResource(R.string.label_department), current.departmentName)
                        DetailRow(stringResource(R.string.label_supervisor), current.supervisorName)
                        DetailRow(
                            stringResource(R.string.label_time),
                            stringResource(
                                R.string.session_time_range,
                                Formatters.formatSimpleTime(current.startTime),
                                Formatters.formatSimpleTime(current.endTime),
                            ),
                        )
                    }
                }
                if (logbookId != null) {
                    NimsCard {
                        Text(
                            text = stringResource(R.string.session_logbook_exists_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { logbookId?.let(onOpenLogbook) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.width(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.session_action_view_logbook))
                        }
                    }
                } else {
                    Button(
                        onClick = { onCreateLogbook(viewModel.sessionId) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.width(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.session_action_create_logbook))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
