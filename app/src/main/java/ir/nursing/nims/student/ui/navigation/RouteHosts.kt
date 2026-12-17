package ir.nursing.nims.student.ui.navigation

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nursing.nims.student.R
import ir.nursing.nims.student.BuildConfig
import ir.nursing.nims.student.core.util.Formatters
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.Message
import ir.nursing.nims.student.domain.model.MessageType
import ir.nursing.nims.student.domain.model.ProfessorEvaluation
import ir.nursing.nims.student.domain.model.Skill
import ir.nursing.nims.student.domain.model.SkillRecord
import ir.nursing.nims.student.domain.model.StatusHistoryEntry
import ir.nursing.nims.student.domain.model.ParticipationLevels
import ir.nursing.nims.student.ui.components.ConfirmDialog
import ir.nursing.nims.student.ui.components.EmptyState
import ir.nursing.nims.student.ui.components.ErrorBanner
import ir.nursing.nims.student.ui.components.LoadingButton
import ir.nursing.nims.student.ui.components.NimsCard
import ir.nursing.nims.student.ui.components.NimsTopBar
import ir.nursing.nims.student.ui.components.OfflineBanner
import ir.nursing.nims.student.ui.components.ProgressStat
import ir.nursing.nims.student.ui.components.SectionHeader
import ir.nursing.nims.student.ui.components.StatusChip
import ir.nursing.nims.student.ui.components.rememberErrorMessage

/*
 * میزبان‌های واقعی مسیرهای واگذارشده به ایجنت موازی:
 * logbooks / logbook_form / logbook_detail / skills / messages / performance / settings
 * و همچنین session_logbook_new.
 * همه میزبان‌ها داده واقعی از Repository های دامنه مصرف می‌کنند (Room cache + سرور).
 * اگر بعداً صفحه‌های اختصاصی (ui.logbook.LogbookFormScreen و …) ساخته شوند،
 * می‌توانند به‌جای این میزبان‌ها در NimsNavGraph جایگزین شوند.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogbooksRouteHost(
    onBack: () -> Unit,
    onOpenLogbook: (String) -> Unit,
    onNewLogbook: (String?) -> Unit,
    viewModel: LogbooksHostViewModel = hiltViewModel(),
) {
    val logbooks by viewModel.logbooks.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            NimsTopBar(
                title = stringResource(R.string.logbooks_title),
                onBack = onBack,
                actions = { RefreshAction(refreshing, viewModel::refresh) },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNewLogbook(null) },
                icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                text = { Text(stringResource(R.string.logbook_fab_new)) },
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
            LogbookFilterRow(selected = filter, onSelect = viewModel::setFilter)
            Text(
                text = stringResource(R.string.logbooks_count, Formatters.toPersianDigits(logbooks.size)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (logbooks.isEmpty() && !refreshing) {
                EmptyState(
                    title = stringResource(R.string.logbooks_empty_title),
                    subtitle = stringResource(R.string.logbooks_empty_subtitle),
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(logbooks, key = { it.id }) { logbook ->
                        LogbookListItem(logbook = logbook, onClick = { onOpenLogbook(logbook.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LogbookFilterRow(selected: LogbookStatus?, onSelect: (LogbookStatus?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.logbook_filter_all)) },
            )
        }
        items(LogbookStatus.entries) { status ->
            FilterChip(
                selected = selected == status,
                onClick = { onSelect(status) },
                label = { Text(stringResource(status.labelRes)) },
            )
        }
    }
}

@Composable
private fun LogbookListItem(logbook: Logbook, onClick: () -> Unit) {
    NimsCard(
        onClick = onClick,
        title = stringResource(
            R.string.logbook_item_session,
            Formatters.toPersianDigits(logbook.sessionNumber),
            Formatters.formatJalaliDate(logbook.date),
        ),
        subtitle = logbook.hospitalName,
        trailing = { StatusChip(logbook.status) },
    ) {
        if (logbook.pendingSync) {
            Text(
                text = stringResource(R.string.logbook_pending_sync),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        logbook.syncError?.let {
            Text(
                text = stringResource(R.string.logbook_sync_error_prefix, it),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** میزبان فرم لاگ‌بوک: حالت «new» = ایجاد گزارش جدید با انتخاب جلسه؛ حالت شناسه = ویرایش سریع */
@Composable
fun LogbookFormRouteHost(
    onDone: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: LogbookFormHostViewModel = hiltViewModel(),
) {
    val createdId by viewModel.createdId.collectAsStateWithLifecycle()
    if (viewModel.isCreatingNew) {
        LogbookNewSessionPicker(viewModel = viewModel, onBack = onBack)
    } else {
        LogbookQuickEditor(
            viewModel = viewModel,
            onBack = onBack,
            onOpenDetail = { onDone(viewModel.logbookId) },
        )
    }
    LaunchedEffect(createdId) {
        createdId?.let(onDone)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogbookNewSessionPicker(
    viewModel: LogbookFormHostViewModel,
    onBack: () -> Unit,
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val loggedSessionIds by viewModel.loggedSessionIds.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val creating by viewModel.creating.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { NimsTopBar(title = stringResource(R.string.form_new_title), onBack = onBack) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                OfflineBanner(visible = !isOnline)
                error?.let {
                    ErrorBanner(message = rememberErrorMessage(it), modifier = Modifier.padding(horizontal = 16.dp))
                }
                Text(
                    text = stringResource(R.string.form_pick_session_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                if (sessions.isEmpty()) {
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
                            val alreadyLogged = session.id in loggedSessionIds
                            SessionPickerItem(
                                session = session,
                                alreadyLogged = alreadyLogged,
                                enabled = !creating,
                                onClick = { viewModel.createForSession(session.id) },
                            )
                        }
                    }
                }
            }
            if (creating) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.label_loading), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionPickerItem(
    session: ClinicalSession,
    alreadyLogged: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    NimsCard(
        onClick = if (alreadyLogged || !enabled) null else onClick,
        title = stringResource(R.string.session_number, Formatters.toPersianDigits(session.sessionNumber)),
        subtitle = Formatters.formatJalaliDateWithWeekday(session.date),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            InfoLine(icon = Icons.Outlined.LocalHospital, text = session.hospitalName)
            InfoLine(icon = Icons.Outlined.Person, text = "${stringResource(R.string.label_supervisor)}: ${session.supervisorName}")
            if (alreadyLogged) {
                Text(
                    text = stringResource(R.string.session_logbook_exists_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

/** ویرایش سریع پیش‌نویس: فیلدهای کلیدی + ذخیره + ارسال نهایی با دیالوگ تأیید */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogbookQuickEditor(
    viewModel: LogbookFormHostViewModel,
    onBack: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val activities by viewModel.activitiesSummary.collectAsStateWithLifecycle()
    val learnings by viewModel.learnings.collectAsStateWithLifecycle()
    val newSkills by viewModel.newSkills.collectAsStateWithLifecycle()
    val problems by viewModel.observedProblems.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    val submitting by viewModel.submitting.collectAsStateWithLifecycle()
    val submitDone by viewModel.submitDone.collectAsStateWithLifecycle()
    val savedAt by viewModel.savedAt.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showConfirm by remember { mutableStateOf(false) }
    val savedMessage = stringResource(R.string.form_saved_at, Formatters.formatTimeOfDay(savedAt ?: 0L))

    LaunchedEffect(savedAt) {
        if (savedAt != null) snackbarHostState.showSnackbar(savedMessage)
    }
    LaunchedEffect(submitDone) {
        if (submitDone) onOpenDetail()
    }

    val current = draft
    val currentError = error
    val incomplete = remember(current, activities, learnings, newSkills) {
        buildList {
            if (activities.isBlank()) add(R.string.incomplete_activities)
            if (learnings.isBlank()) add(R.string.incomplete_learnings)
            if ((current?.skillRecords?.isEmpty() ?: true) && newSkills.isBlank()) add(R.string.incomplete_skills)
            if (current?.clinicalThinking?.situation?.isBlank() != false) add(R.string.incomplete_think_situation)
            if (current?.clinicalThinking?.mainProblem?.isBlank() != false) add(R.string.incomplete_think_problem)
            if (current?.clinicalThinking?.nursingDiagnoses?.isBlank() != false) add(R.string.incomplete_think_diagnoses)
            if (current?.clinicalThinking?.interventions?.isBlank() != false) add(R.string.incomplete_think_interventions)
        }
    }

    Scaffold(
        topBar = { NimsTopBar(title = stringResource(R.string.form_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                current == null && currentError == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                current == null && currentError != null -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ErrorBanner(
                            message = rememberErrorMessage(currentError),
                            onRetry = viewModel::loadDraft,
                        )
                    }
                }
                current?.status?.isEditable != true -> {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        StatusChip(status = current?.status ?: LogbookStatus.DRAFT, withDescription = true)
                        Text(
                            text = stringResource(
                                if (current?.status?.isApproved == true) R.string.form_locked_approved else R.string.form_locked_other,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onOpenDetail, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.logbook_detail_title))
                        }
                    }
                }
                else -> {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OfflineBanner(visible = !isOnline)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusChip(current?.status ?: LogbookStatus.DRAFT)
                            Spacer(Modifier.size(12.dp))
                            Text(
                                text = stringResource(R.string.session_number, Formatters.toPersianDigits(current?.sessionNumber ?: 0)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SectionHeader(stringResource(R.string.form_step_2))
                        OutlinedTextField(
                            value = activities,
                            onValueChange = { viewModel.activitiesSummary.value = it },
                            label = { Text(stringResource(R.string.field_activities_summary)) },
                            placeholder = { Text(stringResource(R.string.hint_activities_summary)) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = learnings,
                            onValueChange = { viewModel.learnings.value = it },
                            label = { Text(stringResource(R.string.field_learnings)) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newSkills,
                            onValueChange = { viewModel.newSkills.value = it },
                            label = { Text(stringResource(R.string.field_new_skills)) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = problems,
                            onValueChange = { viewModel.observedProblems.value = it },
                            label = { Text(stringResource(R.string.field_observed_problems)) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = viewModel::saveDraft,
                                enabled = !saving && !submitting,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.form_action_save_draft))
                            }
                            LoadingButton(
                                text = stringResource(R.string.form_action_submit),
                                isLoading = submitting,
                                onClick = { showConfirm = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        currentError?.let {
                            ErrorBanner(message = rememberErrorMessage(it))
                        }
                    }
                }
            }
        }
    }

    if (showConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.submit_confirm_title),
            text = if (incomplete.isEmpty()) {
                stringResource(R.string.submit_confirm_text)
            } else {
                stringResource(R.string.submit_confirm_with_incomplete)
            },
            confirmText = stringResource(R.string.form_action_submit),
            onConfirm = {
                showConfirm = false
                viewModel.submit()
            },
            onDismiss = { showConfirm = false },
            extraContent = {
                if (incomplete.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        incomplete.forEach { res ->
                            Text(
                                text = "• " + stringResource(res),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogbookDetailRouteHost(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: LogbookDetailHostViewModel = hiltViewModel(),
) {
    val logbook by viewModel.logbook.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            NimsTopBar(
                title = stringResource(R.string.logbook_detail_title),
                onBack = onBack,
                actions = {
                    val current = logbook
                    if (current != null && current.status.isEditable) {
                        IconButton(onClick = { onEdit(current.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.detail_edit_button))
                        }
                    }
                },
            )
        },
    ) { padding ->
        val current = logbook
        if (current == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LogbookDetailContent(logbook = current, session = session, modifier = Modifier.padding(padding))
        }
    }
}

@Composable
private fun LogbookDetailContent(
    logbook: Logbook,
    session: ClinicalSession?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(status = logbook.status, withDescription = true)
                if (logbook.pendingSync) {
                    Text(
                        text = stringResource(R.string.logbook_pending_sync),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                logbook.syncError?.let {
                    Text(
                        text = stringResource(R.string.logbook_sync_error_prefix, it),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.detail_section_session))
            Spacer(Modifier.height(8.dp))
            NimsCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow(stringResource(R.string.label_session_number), Formatters.toPersianDigits(logbook.sessionNumber))
                    DetailRow(stringResource(R.string.label_date), Formatters.formatJalaliDateWithWeekday(logbook.date))
                    DetailRow(stringResource(R.string.label_hospital), logbook.hospitalName)
                    DetailRow(stringResource(R.string.label_department), session?.departmentName ?: "—")
                    DetailRow(stringResource(R.string.label_supervisor), session?.supervisorName ?: "—")
                    DetailRow(
                        stringResource(R.string.label_time),
                        stringResource(
                            R.string.session_time_range,
                            Formatters.formatSimpleTime(logbook.startTime),
                            Formatters.formatSimpleTime(logbook.endTime),
                        ),
                    )
                    DetailRow(
                        stringResource(R.string.attendance_title),
                        stringResource(R.string.session_logbook_attendance, stringResource(logbook.attendance.labelRes)),
                    )
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.detail_section_skills))
            Spacer(Modifier.height(8.dp))
            if (logbook.skillRecords.isEmpty()) {
                Text(
                    text = stringResource(R.string.skill_empty_in_form),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    logbook.skillRecords.forEach { SkillRecordCard(it) }
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.detail_section_report))
            Spacer(Modifier.height(8.dp))
            NimsCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailFieldRow(stringResource(R.string.field_activities_summary), logbook.activitiesSummary)
                    DetailFieldRow(stringResource(R.string.field_learnings), logbook.learnings)
                    DetailFieldRow(stringResource(R.string.field_new_skills), logbook.newSkills)
                    DetailFieldRow(stringResource(R.string.field_observed_problems), logbook.observedProblems)
                    DetailFieldRow(stringResource(R.string.field_educational_challenges), logbook.educationalChallenges)
                    DetailFieldRow(stringResource(R.string.field_clinical_situation), logbook.clinicalSituation)
                    DetailFieldRow(stringResource(R.string.field_study_needs), logbook.studyNeeds)
                    DetailFieldRow(stringResource(R.string.field_next_session_plan), logbook.nextSessionPlan)
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.detail_section_thinking))
            Spacer(Modifier.height(8.dp))
            NimsCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailFieldRow(stringResource(R.string.think_situation), logbook.clinicalThinking.situation)
                    DetailFieldRow(stringResource(R.string.think_main_problem), logbook.clinicalThinking.mainProblem)
                    DetailFieldRow(stringResource(R.string.think_data_gathering), logbook.clinicalThinking.dataGathering)
                    DetailFieldRow(stringResource(R.string.think_priorities), logbook.clinicalThinking.priorities)
                    DetailFieldRow(stringResource(R.string.think_nursing_diagnoses), logbook.clinicalThinking.nursingDiagnoses)
                    DetailFieldRow(stringResource(R.string.think_care_goals), logbook.clinicalThinking.careGoals)
                    DetailFieldRow(stringResource(R.string.think_interventions), logbook.clinicalThinking.interventions)
                    DetailFieldRow(stringResource(R.string.think_evaluation), logbook.clinicalThinking.evaluation)
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.detail_section_self_assessment))
            Spacer(Modifier.height(8.dp))
            NimsCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelfAssessmentRow(stringResource(R.string.self_theoretical_knowledge), logbook.selfAssessment.theoreticalKnowledge)
                    SelfAssessmentRow(stringResource(R.string.self_practical_skill), logbook.selfAssessment.practicalSkill)
                    SelfAssessmentRow(stringResource(R.string.self_critical_thinking), logbook.selfAssessment.criticalThinking)
                    SelfAssessmentRow(stringResource(R.string.self_patient_communication), logbook.selfAssessment.patientCommunication)
                    SelfAssessmentRow(stringResource(R.string.self_professional_ethics), logbook.selfAssessment.professionalEthics)
                    SelfAssessmentRow(stringResource(R.string.self_patient_safety), logbook.selfAssessment.patientSafety)
                    SelfAssessmentRow(stringResource(R.string.self_time_management), logbook.selfAssessment.timeManagement)
                    SelfAssessmentRow(stringResource(R.string.self_clinical_confidence), logbook.selfAssessment.clinicalConfidence)
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.detail_history_title))
            Spacer(Modifier.height(8.dp))
            if (logbook.history.isEmpty()) {
                Text(
                    text = stringResource(R.string.detail_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    logbook.history.forEach { HistoryCard(it) }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

@Composable
private fun DetailFieldRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value.ifBlank { stringResource(R.string.label_none) },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SelfAssessmentRow(label: String, value: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = Formatters.formatScore(value, 5),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SkillRecordCard(record: SkillRecord) {
    NimsCard(
        title = record.displayName.ifBlank { stringResource(R.string.label_none) },
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.skill_count_value, Formatters.toPersianDigits(record.count)),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(ParticipationLevels.labelRes(record.participationLevel)),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.skill_mastery_value, Formatters.toPersianDigits(record.mastery)),
                style = MaterialTheme.typography.bodySmall,
            )
            if (record.needsRetraining) {
                Text(
                    text = stringResource(R.string.skill_field_needs_retraining),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            record.notes.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(entry: StatusHistoryEntry) {
    NimsCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(entry.status.labelRes),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = Formatters.formatJalaliDateTime(entry.at),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.detail_reviewer, entry.byName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entry.comment?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = stringResource(R.string.detail_comment, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RefreshAction(refreshing: Boolean, onRefresh: () -> Unit) {
    IconButton(onClick = onRefresh, enabled = !refreshing) {
        if (refreshing) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.action_refresh),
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

/** میزبان بانک مهارت‌ها: جستجو + فیلتر دسته + کارت‌های بازشدنی */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsRouteHost(
    onBack: () -> Unit,
    viewModel: SkillsHostViewModel = hiltViewModel(),
) {
    val skills by viewModel.filteredSkills.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            NimsTopBar(
                title = stringResource(R.string.skills_title),
                onBack = onBack,
                actions = { RefreshAction(refreshing, viewModel::refresh) },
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
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                label = { Text(stringResource(R.string.skills_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { viewModel.setCategory(null) },
                        label = { Text(stringResource(R.string.skills_category_all)) },
                    )
                }
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { viewModel.setCategory(category) },
                        label = { Text(category) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.skills_count, Formatters.toPersianDigits(skills.size)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (skills.isEmpty() && !refreshing) {
                EmptyState(
                    title = stringResource(R.string.skills_empty_title),
                    subtitle = stringResource(R.string.skills_empty_subtitle),
                    icon = Icons.Outlined.MedicalServices,
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(skills, key = { it.id }) { skill ->
                        SkillBankCard(skill)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillBankCard(skill: Skill) {
    var expanded by remember { mutableStateOf(false) }
    NimsCard(
        onClick = { expanded = !expanded },
        title = skill.name,
        subtitle = skill.category,
    ) {
        Text(
            text = stringResource(R.string.skill_label_importance, Formatters.toPersianDigits(skill.importance)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.skill_label_expected_count, Formatters.toPersianDigits(skill.expectedCount)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AnimatedVisibility(visible = expanded) {
            Column(
                Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                skill.description?.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.skill_label_description, it) }
                skill.prerequisites?.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.skill_label_prerequisites, it) }
                skill.evaluationCriteria?.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.skill_label_criteria, it) }
                skill.resource?.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.skill_label_resource, it) }
            }
        }
    }
}

@Composable
private fun LabeledText(labelRes: Int, value: String) {
    Column {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** میزبان پیام‌ها: صندوق ورودی + علامت‌گذاری خوانده‌شده هنگام باز کردن */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesRouteHost(
    onBack: () -> Unit,
    viewModel: MessagesHostViewModel = hiltViewModel(),
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val unread by viewModel.unreadCount.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val openMessage by viewModel.openMessage.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            NimsTopBar(
                title = stringResource(R.string.messages_title),
                onBack = onBack,
                actions = { RefreshAction(refreshing, viewModel::refresh) },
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
            if (unread > 0) {
                Text(
                    text = stringResource(R.string.home_unread_messages, Formatters.toPersianDigits(unread)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            if (messages.isEmpty() && !refreshing) {
                EmptyState(
                    title = stringResource(R.string.messages_empty_title),
                    subtitle = stringResource(R.string.messages_empty_subtitle),
                    icon = Icons.Outlined.Email,
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(messages, key = { it.id }) { message ->
                        MessageItem(message = message, onClick = { viewModel.showMessage(message) })
                    }
                }
            }
        }
    }

    openMessage?.let { message ->
        MessageDialog(message = message, onDismiss = viewModel::closeMessage)
    }
}

@Composable
private fun MessageItem(message: Message, onClick: () -> Unit) {
    NimsCard(
        onClick = onClick,
        title = message.title?.takeIf { it.isNotBlank() } ?: stringResource(message.type.labelRes),
        subtitle = message.senderName?.let { stringResource(R.string.message_sender, it) },
    ) {
        Text(
            text = message.body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 6.dp),
        ) {
            TypePill(message.type)
            Text(
                text = Formatters.formatJalaliDateTime(message.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!message.isRead) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun TypePill(type: MessageType) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = stringResource(type.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun MessageDialog(message: Message, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(message.title?.takeIf { it.isNotBlank() } ?: stringResource(message.type.labelRes))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                message.senderName?.let {
                    Text(
                        text = stringResource(R.string.message_sender, it),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = Formatters.formatJalaliDateTime(message.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

/** میزبان گزارش عملکرد: ارزیابی خودکار + نمرات استاد (فقط-خواندنی) با fallback کش آفلاین */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerformanceRouteHost(
    onBack: () -> Unit,
    viewModel: PerformanceHostViewModel = hiltViewModel(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val professorEvaluations by viewModel.professorEvaluations.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val fromCache by viewModel.fromCache.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            NimsTopBar(
                title = stringResource(R.string.performance_title),
                onBack = onBack,
                actions = { RefreshAction(loading, viewModel::refresh) },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OfflineBanner(visible = !isOnline)
            error?.let {
                ErrorBanner(message = rememberErrorMessage(it), onRetry = viewModel::refresh)
            }
            if (fromCache) {
                Text(
                    text = stringResource(R.string.performance_cached_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            val current = report
            when {
                loading && current == null -> {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                }
                current == null -> {
                    EmptyState(
                        title = stringResource(R.string.performance_empty_title),
                        subtitle = stringResource(R.string.performance_empty_subtitle),
                        icon = Icons.Outlined.Insights,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                }
                else -> {
                    NimsCard(title = stringResource(R.string.performance_total_score)) {
                        Text(
                            text = Formatters.toPersianDigits(current.totalScore),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        ProgressStat(
                            label = stringResource(R.string.performance_score_from_100, Formatters.toPersianDigits(current.totalScore)),
                            value = Formatters.formatPercent(current.totalScore),
                            fraction = current.totalScore / 100f,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(
                            text = stringResource(R.string.performance_auto_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    SectionHeader(stringResource(R.string.performance_auto_section))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        current.indicators.forEach { indicator ->
                            ProgressStat(
                                label = indicator.title,
                                value = Formatters.toPersianDigits(indicator.score),
                                fraction = indicator.score / 100f,
                            )
                            Text(
                                text = stringResource(R.string.performance_weight, Formatters.formatWeight(indicator.weight)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    NimsCard(title = stringResource(R.string.performance_summary_title)) {
                        Text(
                            text = current.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            SectionHeader(stringResource(R.string.performance_professor_section))
            if (professorEvaluations.isEmpty()) {
                Text(
                    text = stringResource(R.string.performance_professor_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    professorEvaluations.forEach { ProfessorCard(it) }
                }
            }
        }
    }
}

@Composable
private fun ProfessorCard(evaluation: ProfessorEvaluation) {
    NimsCard(title = stringResource(evaluation.type.labelRes)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            evaluation.scores.forEach { (key, score) ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = professorScoreLabel(key),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = Formatters.toPersianDigits(score),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            evaluation.strengths.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.eval_strengths, it) }
            evaluation.weaknesses.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.eval_weaknesses, it) }
            evaluation.improvementPlan.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.eval_improvement_plan, it) }
            evaluation.comment.takeIf { it.isNotBlank() }?.let { LabeledText(R.string.eval_comment, it) }
        }
    }
}

@Composable
private fun professorScoreLabel(key: String): String = when (key) {
    "knowledge" -> stringResource(R.string.eval_knowledge)
    "clinical_skill" -> stringResource(R.string.eval_clinical_skill)
    "critical_thinking" -> stringResource(R.string.eval_critical_thinking)
    "ethics" -> stringResource(R.string.eval_ethics)
    "communication" -> stringResource(R.string.eval_communication)
    else -> key
}

/** میزبان تنظیمات: همگام‌سازی + تلگرام + درباره + خروج */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRouteHost(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: SettingsHostViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val telegram by viewModel.telegram.collectAsStateWithLifecycle()
    val otp by viewModel.otp.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val loggedOut by viewModel.loggedOut.collectAsStateWithLifecycle()

    var showLogoutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(loggedOut) {
        if (loggedOut) onLoggedOut()
    }

    Scaffold(
        topBar = { NimsTopBar(title = stringResource(R.string.settings_title), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OfflineBanner(visible = !isOnline)
            error?.let { ErrorBanner(message = rememberErrorMessage(it)) }
            SectionHeader(stringResource(R.string.settings_section_account))
            NimsCard {
                val currentProfile = profile
                if (currentProfile == null) {
                    Text(
                        text = stringResource(R.string.label_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = currentProfile.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${stringResource(R.string.home_label_student_number)}: ${Formatters.toPersianDigits(currentProfile.studentNumber)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                enabled = !busy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.settings_logout))
            }
            SectionHeader(stringResource(R.string.settings_section_sync))
            NimsCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (syncState.hasNeverSynced) {
                            stringResource(R.string.settings_last_sync_never)
                        } else {
                            stringResource(R.string.settings_last_sync, Formatters.formatJalaliDateTime(syncState.lastSyncAt))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    when (syncState.lastResult) {
                        "success" -> Text(
                            text = stringResource(R.string.settings_sync_result_success),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        "error" -> Text(
                            text = stringResource(R.string.settings_sync_result_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_pending_count, Formatters.toPersianDigits(syncState.pendingCount)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.settings_blocked_count, Formatters.toPersianDigits(syncState.blockedCount)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    LoadingButton(
                        text = stringResource(R.string.settings_action_sync_now),
                        isLoading = syncing,
                        onClick = viewModel::syncNow,
                        enabled = isOnline,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = viewModel::retryBlocked,
                        enabled = !syncing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.settings_action_retry_failed))
                    }
                }
                Text(
                    text = stringResource(R.string.settings_auto_sync_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            SectionHeader(stringResource(R.string.settings_section_telegram))
            NimsCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val currentTelegram = telegram
                    Text(
                        text = if (currentTelegram?.linked == true) {
                            stringResource(R.string.telegram_linked, currentTelegram.username ?: stringResource(R.string.label_none))
                        } else {
                            stringResource(R.string.telegram_not_linked)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (currentTelegram?.linked == true) {
                        OutlinedButton(
                            onClick = viewModel::unlinkTelegram,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.telegram_action_unlink))
                        }
                    } else {
                        LoadingButton(
                            text = stringResource(R.string.telegram_action_link),
                            isLoading = busy,
                            onClick = viewModel::requestOtp,
                            enabled = isOnline,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            SectionHeader(stringResource(R.string.settings_section_about))
            NimsCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.app_full_name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.app_version, Formatters.toPersianDigits(BuildConfig.VERSION_NAME)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.logout_confirm_title),
            text = stringResource(R.string.logout_confirm_text),
            confirmText = stringResource(R.string.settings_logout),
            onConfirm = {
                showLogoutConfirm = false
                viewModel.logout()
            },
            onDismiss = { showLogoutConfirm = false },
            danger = true,
        )
    }

    otp?.let { otpValue ->
        AlertDialog(
            onDismissRequest = viewModel::consumeOtp,
            title = { Text(stringResource(R.string.telegram_otp_title)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.telegram_otp_instructions),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = Formatters.toPersianDigits(otpValue.code),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.telegram_otp_expires, Formatters.toPersianDigits(otpValue.expiresIn)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::consumeOtp) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }
}

/** میزبان ساخت لاگ‌بوک از جلسه: createDraftFromSession و سپس باز کردن فرم */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionLogbookNewRouteHost(
    onCreated: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: SessionLogbookNewViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val creating by viewModel.creating.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val createdId by viewModel.createdId.collectAsStateWithLifecycle()

    LaunchedEffect(createdId) {
        createdId?.let(onCreated)
    }

    Scaffold(
        topBar = { NimsTopBar(title = stringResource(R.string.form_new_title), onBack = onBack) },
    ) { padding ->
        Box(
            Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                val current = session
                current?.let {
                    Text(
                        text = stringResource(R.string.session_number, Formatters.toPersianDigits(it.sessionNumber)),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = Formatters.formatJalaliDateWithWeekday(it.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (creating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.session_logbook_new_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                error?.let {
                    ErrorBanner(message = rememberErrorMessage(it), onRetry = viewModel::create)
                    OutlinedButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
                    }
                }
            }
        }
    }
}
