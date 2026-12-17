@file:OptIn(ExperimentalMaterial3Api::class)

package ir.nursing.nims.student.ui.logbook

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nursing.nims.student.core.util.Formatters
import ir.nursing.nims.student.domain.model.Attendance
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.SelfAssessment
import ir.nursing.nims.student.domain.model.Skill
import ir.nursing.nims.student.domain.model.SkillRecord

/**
 * فرم ۶ مرحله‌ای گزارش بالینی:
 * ۱) مشخصات جلسه  ۲) فعالیت‌های بالینی  ۳) گزارش علمی  ۴) تفکر بالینی  ۵) خودارزیابی  ۶) ارسال
 */
@Composable
fun LogbookFormScreen(
    sessionId: String?,
    logbookId: String?,
    onDone: () -> Unit,
    viewModel: LogbookFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var showSessionPicker by rememberSaveable { mutableStateOf(false) }
    var showSkillPicker by rememberSaveable { mutableStateOf(false) }
    var showCustomSkillDialog by rememberSaveable { mutableStateOf(false) }
    var showSubmitConfirm by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.start(sessionIdArg = sessionId, logbookIdArg = logbookId)
    }

    LaunchedEffect(state.submittedDone) {
        if (state.submittedDone) onDone()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when {
                                state.logbookId != null && state.status == LogbookStatus.DRAFT -> "ثبت گزارش بالینی"
                                state.status == LogbookStatus.REVISION_REQUIRED -> "اصلاح گزارش بالینی"
                                state.readOnly -> "مشاهده گزارش بالینی"
                                else -> "ثبت گزارش بالینی"
                            }
                        )
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // نوار وضعیت
                StatusAndSaveRow(state = state)

                // بنر دلیل نیاز به اصلاح
                if (state.status == LogbookStatus.REVISION_REQUIRED && !state.revisionComment.isNullOrBlank()) {
                    RevisionBanner(comment = state.revisionComment.orEmpty())
                }

                // بنر قفل فقط-خواندنی
                if (state.readOnly) {
                    LockBanner(status = state.status)
                }

                if (state.loading) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "در حال آماده‌سازی فرم…")
                    }
                } else {
                    StepperRow(currentStep = currentStep, onStepClick = { currentStep = it })

                    when (currentStep) {
                        0 -> StepSession(state = state, onPickSession = { showSessionPicker = true }, onUpdate = viewModel::update)
                        1 -> StepSkills(
                            state = state,
                            onAddSkill = { showSkillPicker = true },
                            onAddCustom = { showCustomSkillDialog = true },
                            onUpdateRecord = viewModel::updateSkillRecord,
                            onRemoveRecord = viewModel::removeSkillRecord,
                        )
                        2 -> StepScienceReport(state = state, onUpdate = viewModel::update)
                        3 -> StepClinicalThinking(state = state, onUpdate = viewModel::update)
                        4 -> StepSelfAssessment(state = state, onUpdate = viewModel::update)
                        else -> StepSubmit(
                            state = state,
                            onSaveDraft = { viewModel.saveNow() },
                            onSubmit = { showSubmitConfirm = true },
                        )
                    }

                    // ناوبری مرحله‌ها
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { if (currentStep > 0) currentStep -= 1 },
                            enabled = currentStep > 0,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = "مرحله قبلی")
                        }
                        Button(
                            onClick = { if (currentStep < 5) currentStep += 1 },
                            enabled = currentStep < 5,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = "مرحله بعدی")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // ---------------- دیالوگ‌ها ----------------

        if (showSessionPicker) {
            SessionPickerDialog(
                sessions = state.sessions,
                selectedSessionId = state.sessionId,
                onDismiss = { showSessionPicker = false },
                onSelected = { session ->
                    viewModel.selectSession(session)
                    showSessionPicker = false
                },
            )
        }

        if (showSkillPicker) {
            SkillPickerDialog(
                skills = state.skills,
                onDismiss = { showSkillPicker = false },
                onPick = { skill ->
                    viewModel.addSkill(skill)
                    showSkillPicker = false
                },
                onCustom = {
                    showSkillPicker = false
                    showCustomSkillDialog = true
                },
            )
        }

        if (showCustomSkillDialog) {
            CustomSkillDialog(
                onDismiss = { showCustomSkillDialog = false },
                onConfirm = { name ->
                    viewModel.addCustomSkill(name)
                    showCustomSkillDialog = false
                },
            )
        }

        if (showSubmitConfirm) {
            val missing = missingImportantFields(state)
            AlertDialog(
                onDismissRequest = { showSubmitConfirm = false },
                title = { Text(text = "ارسال نهایی گزارش") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "پس از ارسال، گزارش برای بررسی به استاد ارسال می‌شود و امکان ویرایش وجود ندارد. مطمئن هستید؟",
                        )
                        if (missing.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "موارد ناقص (${Formatters.toPersianDigits(missing.size)}):",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    missing.forEach { item ->
                                        Text(
                                            text = "• $item",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "می‌توانید با نقص ارسال کنید یا ابتدا موارد را تکمیل نمایید.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSubmitConfirm = false
                            viewModel.submit()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Text(text = "ارسال نهایی")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSubmitConfirm = false }) {
                        Text(text = "انصراف")
                    }
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// نوار وضعیت و ذخیره
// ---------------------------------------------------------------------------

@Composable
private fun StatusAndSaveRow(state: LogbookFormViewModel.UiState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogbookStatusChip(status = state.status)
            if (state.pendingSync && !state.readOnly) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "در صف ارسال",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }

        when {
            state.saving -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "در حال ذخیره…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.lastSavedAt != null && !state.readOnly -> {
                Text(
                    text = "ذخیره شد در ${Formatters.formatTimeOfDay(state.lastSavedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (!state.saveError.isNullOrBlank()) {
            Text(
                text = state.saveError.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (!state.submitError.isNullOrBlank()) {
            Text(
                text = state.submitError.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun RevisionBanner(comment: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "استاد برای این گزارش «نیاز به اصلاح» ثبت کرده است:",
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

@Composable
private fun LockBanner(status: LogbookStatus) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (status.isApproved) {
                    "این گزارش تأییدشده است و فقط-خواندنی می‌باشد؛ امکان ویرایش وجود ندارد."
                } else {
                    "این گزارش در وضعیت فعلی قابل ویرایش نیست."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// نوار مراحل
// ---------------------------------------------------------------------------

private val stepTitles = listOf(
    "مشخصات جلسه",
    "فعالیت‌های بالینی",
    "گزارش علمی",
    "تفکر بالینی",
    "خودارزیابی",
    "ارسال",
)

@Composable
private fun StepperRow(currentStep: Int, onStepClick: (Int) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(stepTitles.size) { index ->
            val persianNumber = Formatters.toPersianDigits(index + 1)
            FilterChip(
                selected = currentStep == index,
                onClick = { onStepClick(index) },
                label = {
                    Text(text = "$persianNumber. ${stepTitles[index]}")
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// مرحله ۱ — مشخصات جلسه
// ---------------------------------------------------------------------------

@Composable
private fun StepSession(
    state: LogbookFormViewModel.UiState,
    onPickSession: () -> Unit,
    onUpdate: ((LogbookFormViewModel.UiState) -> LogbookFormViewModel.UiState) -> Unit,
) {
    SectionCard(title = "مشخصات جلسه") {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !state.readOnly, onClick = onPickSession),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (state.sessionId.isBlank()) {
                        Text(
                            text = "انتخاب جلسه از برنامه کارآموزی",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "برای تکمیل خودکار بیمارستان، بخش و مربی، جلسه را انتخاب کنید",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = buildString {
                                if (state.sessionNumber > 0) append("جلسه ${Formatters.toPersianDigits(state.sessionNumber)}")
                                append(" — ")
                                append(Formatters.formatJalaliDateLong(state.date))
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = state.hospitalName.ifBlank { "بیمارستان ثبت نشده" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(onClick = onPickSession, enabled = !state.readOnly) {
                    Text(text = if (state.sessionId.isBlank()) "انتخاب" else "تغییر")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(text = "وضعیت حضور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Attendance.entries.forEach { option ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = !state.readOnly) {
                        onUpdate { it.copy(attendance = option) }
                    },
                ) {
                    RadioButton(
                        selected = state.attendance == option,
                        onClick = { onUpdate { it.copy(attendance = option) } },
                        enabled = !state.readOnly,
                    )
                    Text(text = stringResource(option.labelRes), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.hospitalName,
            onValueChange = { value -> onUpdate { it.copy(hospitalName = value) } },
            label = { Text(text = "بیمارستان") },
            enabled = !state.readOnly,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        InfoRow(label = "بخش (از جلسه)", value = state.departmentName)
        InfoRow(label = "مربی (از جلسه)", value = state.supervisorName)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = state.startTime,
                onValueChange = { value -> onUpdate { it.copy(startTime = value) } },
                label = { Text(text = "ساعت شروع") },
                placeholder = { Text(text = "۰۸:۰۰") },
                enabled = !state.readOnly,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = state.endTime,
                onValueChange = { value -> onUpdate { it.copy(endTime = value) } },
                label = { Text(text = "ساعت پایان") },
                placeholder = { Text(text = "۱۲:۰۰") },
                enabled = !state.readOnly,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SessionPickerDialog(
    sessions: List<ClinicalSession>,
    selectedSessionId: String,
    onDismiss: () -> Unit,
    onSelected: (ClinicalSession) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = sessions.filter { session ->
        val q = query.trim()
        if (q.isBlank()) {
            true
        } else {
            session.hospitalName.contains(q) ||
                session.departmentName.contains(q) ||
                (session.topic ?: "").contains(q) ||
                Formatters.toPersianDigits(session.sessionNumber).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "انتخاب جلسه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(text = "جستجو (بیمارستان، بخش، موضوع، شماره)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = "جلسه‌ای یافت نشد. برنامه جلسات پس از همگام‌سازی نمایش داده می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.id }) { session ->
                        val selected = session.id == selectedSessionId
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                            onClick = { onSelected(session) },
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "جلسه ${Formatters.toPersianDigits(session.sessionNumber)} — ${Formatters.formatJalaliDateWithWeekday(session.date)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${session.hospitalName} • ${session.departmentName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!session.topic.isNullOrBlank()) {
                                    Text(
                                        text = "موضوع: ${session.topic}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "بستن") }
        },
    )
}

// ---------------------------------------------------------------------------
// مرحله ۲ — فعالیت‌های بالینی
// ---------------------------------------------------------------------------

@Composable
private fun StepSkills(
    state: LogbookFormViewModel.UiState,
    onAddSkill: () -> Unit,
    onAddCustom: () -> Unit,
    onUpdateRecord: (String, (SkillRecord) -> SkillRecord) -> Unit,
    onRemoveRecord: (String) -> Unit,
) {
    SectionCard(title = "فعالیت‌های بالینی انجام‌شده") {
        if (state.skillRecords.isEmpty()) {
            Text(
                text = "هنوز مهارتی برای این جلسه ثبت نشده است. از بانک مهارت‌ها اضافه کنید یا مهارت سفارشی ثبت کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.skillRecords.forEach { record ->
            SkillRecordEditorCard(
                record = record,
                readOnly = state.readOnly,
                onChange = { onUpdateRecord(record.localId, it) },
                onRemove = { onRemoveRecord(record.localId) },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(onClick = onAddSkill, enabled = !state.readOnly, modifier = Modifier.weight(1f)) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "افزودن از بانک مهارت")
            }
            OutlinedButton(onClick = onAddCustom, enabled = !state.readOnly, modifier = Modifier.weight(1f)) {
                Text(text = "مهارت سفارشی")
            }
        }
    }
}

@Composable
private fun SkillRecordEditorCard(
    record: SkillRecord,
    readOnly: Boolean,
    onChange: ((SkillRecord) -> SkillRecord) -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = record.displayName.ifBlank { "مهارت بدون نام" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRemove, enabled = !readOnly) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "حذف مهارت",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            // تعداد
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = "تعداد", style = MaterialTheme.typography.bodyMedium)
                IconButton(
                    onClick = { onChange { it.copy(count = (it.count - 1).coerceAtLeast(0)) } },
                    enabled = !readOnly && record.count > 0,
                ) {
                    Icon(imageVector = Icons.Filled.Remove, contentDescription = "کاهش تعداد")
                }
                Text(
                    text = Formatters.toPersianDigits(record.count),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(36.dp),
                    textAlign = TextAlign.Center,
                )
                IconButton(
                    onClick = { onChange { it.copy(count = it.count + 1) } },
                    enabled = !readOnly,
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = "افزایش تعداد")
                }
            }

            // سطح مشارکت
            Text(
                text = "سطح مشارکت",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            listOf(1, 2, 3, 4).forEach { level ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = !readOnly) {
                        onChange { it.copy(participationLevel = level) }
                    },
                ) {
                    RadioButton(
                        selected = record.participationLevel == level,
                        onClick = { onChange { it.copy(participationLevel = level) } },
                        enabled = !readOnly,
                    )
                    Text(
                        text = participationLabel(level),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            // تسلط
            Text(
                text = "سطح تسلط: ${Formatters.toPersianDigits(record.mastery)} از ۵",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            Slider(
                value = record.mastery.toFloat(),
                onValueChange = { value ->
                    onChange { it.copy(mastery = value.toInt().coerceIn(1, 5)) }
                },
                valueRange = 1f..5f,
                steps = 3,
                enabled = !readOnly,
            )

            // نیاز به آموزش مجدد
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "نیاز به آموزش مجدد دارد",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = record.needsRetraining,
                    onCheckedChange = { checked -> onChange { it.copy(needsRetraining = checked) } },
                    enabled = !readOnly,
                )
            }

            // توضیح
            OutlinedTextField(
                value = record.notes,
                onValueChange = { value -> onChange { it.copy(notes = value) } },
                label = { Text(text = "توضیح تکمیلی") },
                enabled = !readOnly,
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SkillPickerDialog(
    skills: List<Skill>,
    onDismiss: () -> Unit,
    onPick: (Skill) -> Unit,
    onCustom: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val categories = remember(skills) { skills.map { it.category }.distinct().sorted() }

    val filtered = skills.filter { skill ->
        val matchesCategory = selectedCategory == null || skill.category == selectedCategory
        val q = query.trim()
        val matchesQuery = q.isBlank() || skill.name.contains(q) || skill.category.contains(q)
        matchesCategory && matchesQuery
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "افزودن مهارت از بانک مهارت‌ها") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(text = "جستجوی مهارت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(text = "همه") },
                        )
                    }
                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(text = category) },
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = "مهارتی یافت نشد؛ بانک مهارت پس از همگام‌سازی کامل می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.id }) { skill ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            onClick = { onPick(skill) },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = skill.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${skill.category} • اهمیت ${Formatters.toPersianDigits(skill.importance)} • مورد انتظار: ${Formatters.toPersianDigits(skill.expectedCount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCustom) { Text(text = "مهارت سفارشی…") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "بستن") }
        },
    )
}

@Composable
private fun CustomSkillDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "مهارت سفارشی") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(text = "نام مهارت") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = name.trim().isNotBlank(),
            ) {
                Text(text = "افزودن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "انصراف") }
        },
    )
}

// ---------------------------------------------------------------------------
// مرحله ۳ — گزارش علمی
// ---------------------------------------------------------------------------

@Composable
private fun StepScienceReport(
    state: LogbookFormViewModel.UiState,
    onUpdate: ((LogbookFormViewModel.UiState) -> LogbookFormViewModel.UiState) -> Unit,
) {
    SectionCard(title = "گزارش علمی") {
        val fields = listOf(
            "شرح فعالیت‌های انجام‌شده در جلسه" to state.activitiesSummary,
            "مهم‌ترین آموخته‌های علمی" to state.learnings,
            "مهارت‌های جدیدی که یاد گرفتم" to state.newSkills,
            "مشکلات بالینی مشاهده‌شده" to state.observedProblems,
            "چالش‌های آموزشی" to state.educationalChallenges,
            "تحلیل یک موقعیت بالینی" to state.clinicalSituation,
            "نیازهای مطالعه بیشتر" to state.studyNeeds,
            "برنامه یادگیری جلسه آینده" to state.nextSessionPlan,
        )
        fields.forEachIndexed { index, (label, value) ->
            LabeledMultilineField(
                label = label,
                value = value,
                enabled = !state.readOnly,
                onChange = { newValue ->
                    onUpdate { current ->
                        when (index) {
                            0 -> current.copy(activitiesSummary = newValue)
                            1 -> current.copy(learnings = newValue)
                            2 -> current.copy(newSkills = newValue)
                            3 -> current.copy(observedProblems = newValue)
                            4 -> current.copy(educationalChallenges = newValue)
                            5 -> current.copy(clinicalSituation = newValue)
                            6 -> current.copy(studyNeeds = newValue)
                            else -> current.copy(nextSessionPlan = newValue)
                        }
                    }
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// مرحله ۴ — تفکر بالینی
// ---------------------------------------------------------------------------

@Composable
private fun StepClinicalThinking(
    state: LogbookFormViewModel.UiState,
    onUpdate: ((LogbookFormViewModel.UiState) -> LogbookFormViewModel.UiState) -> Unit,
) {
    SectionCard(title = "تفکر بالینی") {
        val thinking = state.thinking
        val fields = listOf(
            "۱. شرح موقعیت: موقعیت بالینی رویارو شده را شرح دهید" to thinking.situation,
            "۲. مشکل اصلی بیمار: مهم‌ترین مشکل بالینی بیمار چه بود؟" to thinking.mainProblem,
            "۳. گردآوری داده‌ها: داده‌ها را چگونه جمع‌آوری کردید (معاینه، مصاحبه، اسناد)؟" to thinking.dataGathering,
            "۴. اولویت‌بندی: کدام مشکل‌ها را در اولویت قرار دادید و چرا؟" to thinking.priorities,
            "۵. تشخیص‌های پرستاری: تشخیص‌های پرستاری مرتبط را بنویسید" to thinking.nursingDiagnoses,
            "۶. اهداف مراقبتی: اهداف مراقبت برای بیمار چه بود؟" to thinking.careGoals,
            "۷. مداخلات پرستاری: مداخلات انجام‌شده را شرح دهید" to thinking.interventions,
            "۸. ارزشیابی: نتیجه و پیامد مراقبت را ارزیابی کنید" to thinking.evaluation,
        )
        fields.forEachIndexed { index, (label, value) ->
            LabeledMultilineField(
                label = label,
                value = value,
                enabled = !state.readOnly,
                onChange = { newValue ->
                    onUpdate { current ->
                        current.copy(
                            thinking = when (index) {
                                0 -> current.thinking.copy(situation = newValue)
                                1 -> current.thinking.copy(mainProblem = newValue)
                                2 -> current.thinking.copy(dataGathering = newValue)
                                3 -> current.thinking.copy(priorities = newValue)
                                4 -> current.thinking.copy(nursingDiagnoses = newValue)
                                5 -> current.thinking.copy(careGoals = newValue)
                                6 -> current.thinking.copy(interventions = newValue)
                                else -> current.thinking.copy(evaluation = newValue)
                            }
                        )
                    }
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// مرحله ۵ — خودارزیابی
// ---------------------------------------------------------------------------

@Composable
private fun StepSelfAssessment(
    state: LogbookFormViewModel.UiState,
    onUpdate: ((LogbookFormViewModel.UiState) -> LogbookFormViewModel.UiState) -> Unit,
) {
    SectionCard(title = "خودارزیابی") {
        Text(
            text = "به هر شاخص، امتیاز ۱ (خیلی ضعیف) تا ۵ (عالی) بدهید:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val values = selfAssessmentValues(state.selfAssessment)
        selfAssessmentLabels.forEachIndexed { index, label ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "$label: ${Formatters.toPersianDigits(values[index])}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = values[index].toFloat(),
                    onValueChange = { value ->
                        onUpdate { current ->
                            current.copy(
                                selfAssessment = updateSelfAssessment(
                                    current.selfAssessment,
                                    index,
                                    value.toInt().coerceIn(1, 5),
                                )
                            )
                        }
                    },
                    valueRange = 1f..5f,
                    steps = 3,
                    enabled = !state.readOnly,
                )
            }
        }
    }
}

private fun updateSelfAssessment(sa: SelfAssessment, index: Int, value: Int): SelfAssessment =
    when (index) {
        0 -> sa.copy(theoreticalKnowledge = value)
        1 -> sa.copy(practicalSkill = value)
        2 -> sa.copy(criticalThinking = value)
        3 -> sa.copy(patientCommunication = value)
        4 -> sa.copy(professionalEthics = value)
        5 -> sa.copy(patientSafety = value)
        6 -> sa.copy(timeManagement = value)
        else -> sa.copy(clinicalConfidence = value)
    }

// ---------------------------------------------------------------------------
// مرحله ۶ — ارسال
// ---------------------------------------------------------------------------

@Composable
private fun StepSubmit(
    state: LogbookFormViewModel.UiState,
    onSaveDraft: () -> Unit,
    onSubmit: () -> Unit,
) {
    SectionCard(title = "بررسی و ارسال") {
        val missing = missingImportantFields(state)

        Row(verticalAlignment = Alignment.CenterVertically) {
            LogbookStatusChip(status = state.status)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(state.status.descRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (state.readOnly) {
            Text(
                text = "این گزارش قابل ارسال مجدد نیست؛ وضعیت فعلی: ${stringResource(state.status.labelRes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        } else if (missing.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "همه موارد مهم تکمیل شده است و آماده ارسال است.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "موارد ناقص (${Formatters.toPersianDigits(missing.size)}):",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            missing.forEach { item ->
                Text(
                    text = "• $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        if (state.pendingSync) {
            Text(
                text = "تغییرات ذخیره‌شده پس از اتصال به اینترنت به سرور ارسال می‌شود.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onSaveDraft,
                enabled = !state.readOnly && !state.saving,
                modifier = Modifier.weight(1f),
            ) {
                if (state.saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(text = "ذخیره پیش‌نویس")
            }
            Button(
                onClick = onSubmit,
                enabled = !state.readOnly && !state.submitting && !state.saving,
                modifier = Modifier.weight(1f),
            ) {
                if (state.submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(text = "ارسال نهایی")
            }
        }

        if (!state.submitError.isNullOrBlank()) {
            Text(
                text = state.submitError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// بلوک‌های کمکی
// ---------------------------------------------------------------------------

/** فهرست موارد مهم خالی برای چک‌لیست ارسال */
private fun missingImportantFields(state: LogbookFormViewModel.UiState): List<String> = buildList {
    if (state.sessionId.isBlank()) add("انتخاب جلسه")
    val isPresent = state.attendance == Attendance.PRESENT
    if (isPresent && state.activitiesSummary.isBlank()) add("گزارش علمی: شرح فعالیت‌های انجام‌شده")
    if (state.learnings.isBlank()) add("گزارش علمی: مهم‌ترین آموخته‌های علمی")
    if (isPresent && state.skillRecords.isEmpty()) add("ثبت حداقل یک فعالیت/مهارت بالینی")
    if (state.thinking.situation.isBlank()) add("تفکر بالینی: شرح موقعیت")
    if (state.thinking.mainProblem.isBlank()) add("تفکر بالینی: مشکل اصلی بیمار")
    if (state.thinking.nursingDiagnoses.isBlank()) add("تفکر بالینی: تشخیص‌های پرستاری")
    if (state.thinking.interventions.isBlank()) add("تفکر بالینی: مداخلات پرستاری")
}

@Composable
private fun SectionCard(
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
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

@Composable
private fun LabeledMultilineField(
    label: String,
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(text = label) },
        enabled = enabled,
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth(),
    )
}
