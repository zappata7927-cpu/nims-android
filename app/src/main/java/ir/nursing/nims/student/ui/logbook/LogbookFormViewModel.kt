package ir.nursing.nims.student.ui.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.core.util.DateUtils
import ir.nursing.nims.student.domain.model.Attendance
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.model.ClinicalThinking
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.SelfAssessment
import ir.nursing.nims.student.domain.model.Skill
import ir.nursing.nims.student.domain.model.SkillRecord
import ir.nursing.nims.student.domain.repository.LogbookRepository
import ir.nursing.nims.student.domain.repository.ProfileRepository
import ir.nursing.nims.student.domain.repository.SessionRepository
import ir.nursing.nims.student.domain.repository.SkillRepository
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * فرم ۶ مرحله‌ای ثبت/ویرایش گزارش بالینی.
 *
 * - ذخیره خودکار: debounce دو ثانیه پس از هر تغییر + تکرار هر ۳۰ ثانیه اگر تغییر ذخیره‌نشده وجود دارد.
 * - وضعیت‌های قابل ویرایش: draft و revision_required؛ سایر وضعیت‌ها فقط-خواندنی نمایش داده می‌شوند.
 * - [loadedLogbook] نسخه مرجع رکورد است و فیلدهای هویتی (شناسه بخش/مربی، version، baseVersion)
 *   را حفظ می‌کند؛ فیلدهای متنی/عددی فرم هنگام ذخیره روی آن اعمال می‌شوند.
 */
@HiltViewModel
class LogbookFormViewModel @Inject constructor(
    private val logbookRepository: LogbookRepository,
    private val sessionRepository: SessionRepository,
    private val skillRepository: SkillRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val initialized: Boolean = false,
        val logbookId: String? = null,
        val status: LogbookStatus = LogbookStatus.DRAFT,
        val readOnly: Boolean = false,
        val revisionComment: String? = null,
        val pendingSync: Boolean = false,

        // مرحله ۱ — مشخصات جلسه
        val sessionId: String = "",
        val groupId: String = "",
        val date: String? = null,
        val sessionNumber: Int = 0,
        val hospitalName: String = "",
        val departmentName: String = "",
        val supervisorName: String = "",
        val startTime: String = "",
        val endTime: String = "",
        val attendance: Attendance = Attendance.PRESENT,

        // مرحله ۲ — فعالیت‌های بالینی (رکوردهای مهارت)
        val skillRecords: List<SkillRecord> = emptyList(),

        // مرحله ۳ — گزارش علمی
        val activitiesSummary: String = "",
        val learnings: String = "",
        val newSkills: String = "",
        val observedProblems: String = "",
        val educationalChallenges: String = "",
        val clinicalSituation: String = "",
        val studyNeeds: String = "",
        val nextSessionPlan: String = "",

        // مرحله ۴ — تفکر بالینی
        val thinking: ClinicalThinking = ClinicalThinking(),

        // مرحله ۵ — خودارزیابی
        val selfAssessment: SelfAssessment = SelfAssessment(),

        // وضعیت ذخیره و ارسال
        val dirty: Boolean = false,
        val saving: Boolean = false,
        val lastSavedAt: Long? = null,
        val saveError: String? = null,
        val submitting: Boolean = false,
        val submitError: String? = null,
        val submittedDone: Boolean = false,

        // داده‌های کمکی انتخابگرها (جلسات و بانک مهارت)
        val sessions: List<ClinicalSession> = emptyList(),
        val skills: List<Skill> = emptyList(),
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var started = false
    private var loadedLogbook: Logbook? = null
    private var debounceJob: Job? = null
    private var saveJob: Job? = null
    private var tickerJob: Job? = null

    /**
     * شروع فرم:
     * - logbookId معتبر → بارگیری رکورد موجود برای ویرایش
     * - sessionId → ساخت/یافتن پیش‌نویس همان جلسه (createDraftFromSession)
     * - هیچ‌کدام → پیش‌نویس خالی جدید با UUID کلاینت
     */
    fun start(sessionIdArg: String?, logbookIdArg: String?) {
        if (started) return
        started = true
        viewModelScope.launch {
            // جریان انتخابگرها از کش Room (به‌محض ورود داده به‌روز می‌شود)
            launch {
                sessionRepository.sessions
                    .catch { emit(emptyList()) }
                    .collect { list ->
                        list.forEach { sessionCache[it.id] = it }
                        _uiState.update { it.copy(sessions = list) }
                    }
            }
            launch {
                skillRepository.skills
                    .catch { emit(emptyList()) }
                    .collect { list -> _uiState.update { it.copy(skills = list) } }
            }
            // به‌روزرسانی پس‌زمینه بانک مهارت و جلسات
            launch { skillRepository.refreshFromServer() }
            launch { sessionRepository.refreshFromServer() }

            val existingId = logbookIdArg?.takeUnless { it == "new" || it.isBlank() }
            var logbook: Logbook? = null
            var loadError: String? = null

            if (existingId != null) {
                logbook = logbookRepository.getLogbook(existingId)
                if (logbook == null) {
                    loadError = "گزارش مورد نظر یافت نشد؛ ممکن است هنوز همگام‌سازی نشده باشد"
                }
            } else if (!sessionIdArg.isNullOrBlank()) {
                when (val result = logbookRepository.createDraftFromSession(sessionIdArg)) {
                    is AppResult.Success -> {
                        logbook = logbookRepository.getLogbook(result.data)
                        if (logbook == null) loadError = "ایجاد پیش‌نویس گزارش ناموفق بود"
                    }
                    is AppResult.Error -> loadError = persianErrorMessage(result.error)
                }
            } else {
                val profile = profileRepository.currentProfile()
                val draft = blankLogbook(groupId = profile?.groups?.firstOrNull()?.id ?: "")
                when (val saved = logbookRepository.saveDraft(draft)) {
                    is AppResult.Success -> logbook = draft
                    is AppResult.Error -> loadError = persianErrorMessage(saved.error)
                }
            }

            if (logbook == null) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        initialized = true,
                        readOnly = true,
                        saveError = loadError,
                    )
                }
                return@launch
            }

            loadedLogbook = logbook
            var state = fromLogbook(logbook)

            // تکمیل نمایش مشخصات از جلسه (بیمارستان/بخش/مربی/ساعت‌ها)
            val linkedSessionId = logbook.sessionId.ifBlank { sessionIdArg.orEmpty() }
            if (linkedSessionId.isNotBlank()) {
                sessionRepository.getSession(linkedSessionId)?.let { session ->
                    sessionCache[session.id] = session
                    state = overlaySession(state, session)
                }
            }

            // دلیل «نیاز به اصلاح» از آخرین رکورد تاریخچه با توضیح
            val revisionComment = logbook.history
                .lastOrNull { it.status == LogbookStatus.REVISION_REQUIRED && !it.comment.isNullOrBlank() }
                ?.comment

            _uiState.update { current ->
                state.copy(
                    sessions = current.sessions,
                    skills = current.skills,
                    saveError = loadError,
                    revisionComment = revisionComment,
                )
            }

            startTicker()
        }
    }

    /** اعمال تغییر آزاد روی فرم + زمان‌بندی ذخیره خودکار */
    fun update(transform: (UiState) -> UiState) {
        val current = _uiState.value
        if (current.readOnly || !current.initialized || !current.status.isEditable) return
        _uiState.update { transform(it).copy(dirty = true) }
        scheduleDebouncedSave()
    }

    // ------------------------------------------------------------------
    // انتخاب جلسه (مرحله ۱)
    // ------------------------------------------------------------------

    fun selectSession(session: ClinicalSession) {
        val current = _uiState.value
        if (current.readOnly || !current.initialized || !current.status.isEditable) return

        // حفظ شناسه‌های هویتی در نسخه مرجع
        loadedLogbook = (loadedLogbook ?: blankLogbook(groupId = session.groupId)).copy(
            sessionId = session.id,
            groupId = session.groupId,
            departmentId = session.departmentId,
            supervisorUserId = session.supervisorUserId,
        )

        _uiState.update {
            overlaySession(
                it.copy(
                    sessionId = session.id,
                    groupId = session.groupId,
                    dirty = true,
                ),
                session,
            )
        }
        scheduleDebouncedSave()
    }

    /** تکمیل خودکار فیلدهای خالی از مشخصات جلسه */
    private fun overlaySession(state: UiState, session: ClinicalSession): UiState = state.copy(
        groupId = state.groupId.ifBlank { session.groupId },
        date = state.date ?: session.date,
        sessionNumber = if (state.sessionNumber == 0) session.sessionNumber else state.sessionNumber,
        hospitalName = state.hospitalName.ifBlank { session.hospitalName },
        departmentName = state.departmentName.ifBlank { session.departmentName },
        supervisorName = state.supervisorName.ifBlank { session.supervisorName },
        startTime = state.startTime.ifBlank { session.startTime },
        endTime = state.endTime.ifBlank { session.endTime },
    )

    // ------------------------------------------------------------------
    // رکوردهای مهارت (مرحله ۲)
    // ------------------------------------------------------------------

    fun addSkill(skill: Skill) {
        val record = SkillRecord(
            localId = UUID.randomUUID().toString(),
            skillId = skill.id,
            customName = null,
            count = 1,
            participationLevel = 1,
            mastery = 1,
            needsRetraining = false,
            notes = "",
            skillName = skill.name,
        )
        update { it.copy(skillRecords = it.skillRecords + record) }
    }

    fun addCustomSkill(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val record = SkillRecord(
            localId = UUID.randomUUID().toString(),
            skillId = null,
            customName = trimmed,
            count = 1,
            participationLevel = 1,
            mastery = 1,
            needsRetraining = false,
            notes = "",
        )
        update { it.copy(skillRecords = it.skillRecords + record) }
    }

    fun removeSkillRecord(localId: String) {
        update { it.copy(skillRecords = it.skillRecords.filterNot { r -> r.localId == localId }) }
    }

    fun updateSkillRecord(localId: String, transform: (SkillRecord) -> SkillRecord) {
        update { state ->
            state.copy(
                skillRecords = state.skillRecords.map { record ->
                    if (record.localId == localId) transform(record) else record
                }
            )
        }
    }

    // ------------------------------------------------------------------
    // ذخیره خودکار و ارسال
    // ------------------------------------------------------------------

    private fun scheduleDebouncedSave() {
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MS)
            launchSave()
        }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(AUTOSAVE_INTERVAL_MS)
                if (_uiState.value.dirty) launchSave()
            }
        }
    }

    private fun launchSave() {
        if (saveJob?.isActive == true) return
        saveJob = viewModelScope.launch { performSave() }
    }

    /** ذخیره فوری (دکمه «ذخیره پیش‌نویس») */
    fun saveNow() {
        debounceJob?.cancel()
        viewModelScope.launch { performSave() }
    }

    private suspend fun performSave(): Boolean {
        val state = _uiState.value
        if (state.readOnly || !state.status.isEditable) return false
        val logbook = buildLogbook(state)
        if (logbook == null) {
            _uiState.update { it.copy(saveError = "شناسه گزارش معتبر نیست") }
            return false
        }
        _uiState.update { it.copy(saving = true, saveError = null) }
        return when (val result = logbookRepository.saveDraft(logbook)) {
            is AppResult.Success -> {
                _uiState.update {
                    it.copy(
                        saving = false,
                        dirty = false,
                        lastSavedAt = System.currentTimeMillis(),
                        saveError = null,
                        pendingSync = true,
                    )
                }
                true
            }
            is AppResult.Error -> {
                _uiState.update {
                    it.copy(saving = false, saveError = persianErrorMessage(result.error))
                }
                false
            }
        }
    }

    /** ارسال نهایی: ابتدا ذخیره کامل، سپس submit سرور */
    fun submit() {
        viewModelScope.launch {
            _uiState.update { it.copy(submitting = true, submitError = null) }
            val logbookId = _uiState.value.logbookId
            if (logbookId == null) {
                _uiState.update { it.copy(submitting = false, submitError = "شناسه گزارش معتبر نیست") }
                return@launch
            }
            val saved = performSave()
            if (!saved) {
                _uiState.update {
                    it.copy(
                        submitting = false,
                        submitError = it.saveError ?: "ذخیره تغییرات ناموفق بود؛ دوباره تلاش کنید",
                    )
                }
                return@launch
            }
            when (val result = logbookRepository.submit(logbookId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        submitting = false,
                        submittedDone = true,
                        status = LogbookStatus.SUBMITTED,
                        submitError = null,
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(submitting = false, submitError = persianErrorMessage(result.error))
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // نگاشت مدل‌ها
    // ------------------------------------------------------------------

    private fun blankLogbook(groupId: String): Logbook = Logbook(
        id = UUID.randomUUID().toString(),
        sessionId = "",
        groupId = groupId,
        date = null,
        sessionNumber = 0,
        hospitalName = "",
        departmentId = null,
        supervisorUserId = null,
        startTime = "",
        endTime = "",
        attendance = Attendance.PRESENT,
        activitiesSummary = "",
        learnings = "",
        newSkills = "",
        observedProblems = "",
        educationalChallenges = "",
        clinicalSituation = "",
        studyNeeds = "",
        nextSessionPlan = "",
        clinicalThinking = ClinicalThinking(),
        selfAssessment = SelfAssessment(),
        skillRecords = emptyList(),
        status = LogbookStatus.DRAFT,
        version = 0,
        baseVersion = 0,
        clientUpdatedAt = DateUtils.nowIso(),
        serverUpdatedAt = null,
        pendingSync = false,
        syncError = null,
        history = emptyList(),
    )

    private fun fromLogbook(logbook: Logbook): UiState {
        val session = logbook.sessionId.takeIf { it.isNotBlank() }
            ?.let { sessionCache[it] }
        return UiState(
            loading = false,
            initialized = true,
            logbookId = logbook.id,
            status = logbook.status,
            readOnly = !logbook.status.isEditable,
            pendingSync = logbook.pendingSync,
            sessionId = logbook.sessionId,
            groupId = logbook.groupId,
            date = logbook.date,
            sessionNumber = logbook.sessionNumber,
            hospitalName = logbook.hospitalName,
            departmentName = session?.departmentName.orEmpty(),
            supervisorName = session?.supervisorName.orEmpty(),
            startTime = logbook.startTime,
            endTime = logbook.endTime,
            attendance = logbook.attendance,
            skillRecords = logbook.skillRecords,
            activitiesSummary = logbook.activitiesSummary,
            learnings = logbook.learnings,
            newSkills = logbook.newSkills,
            observedProblems = logbook.observedProblems,
            educationalChallenges = logbook.educationalChallenges,
            clinicalSituation = logbook.clinicalSituation,
            studyNeeds = logbook.studyNeeds,
            nextSessionPlan = logbook.nextSessionPlan,
            thinking = logbook.clinicalThinking,
            selfAssessment = logbook.selfAssessment,
        )
    }

    /** کش سبک جلسات برای تکمیل نام بخش/مربی در fromLogbook */
    private val sessionCache = mutableMapOf<String, ClinicalSession>()

    private fun buildLogbook(state: UiState): Logbook? {
        val base = loadedLogbook ?: return null
        return base.copy(
            sessionId = state.sessionId,
            groupId = state.groupId.ifBlank { base.groupId },
            date = state.date,
            sessionNumber = state.sessionNumber,
            hospitalName = state.hospitalName.trim(),
            startTime = normalizeTime(state.startTime),
            endTime = normalizeTime(state.endTime),
            attendance = state.attendance,
            skillRecords = state.skillRecords,
            activitiesSummary = state.activitiesSummary.trim(),
            learnings = state.learnings.trim(),
            newSkills = state.newSkills.trim(),
            observedProblems = state.observedProblems.trim(),
            educationalChallenges = state.educationalChallenges.trim(),
            clinicalSituation = state.clinicalSituation.trim(),
            studyNeeds = state.studyNeeds.trim(),
            nextSessionPlan = state.nextSessionPlan.trim(),
            clinicalThinking = state.thinking,
            selfAssessment = state.selfAssessment,
            status = state.status,
            clientUpdatedAt = DateUtils.nowIso(),
            pendingSync = true,
        )
    }

    /** نرمال‌سازی ارقام فارسی/عربی زمان به لاتین برای ذخیره */
    private fun normalizeTime(input: String): String = buildString {
        input.trim().forEach { ch ->
            when (ch) {
                in '۰'..'۹' -> append('0' + (ch - '۰'))
                in '٠'..'٩' -> append('0' + (ch - '٠'))
                else -> append(ch)
            }
        }
    }

    companion object {
        private const val SAVE_DEBOUNCE_MS = 2_000L
        private const val AUTOSAVE_INTERVAL_MS = 30_000L
    }
}
