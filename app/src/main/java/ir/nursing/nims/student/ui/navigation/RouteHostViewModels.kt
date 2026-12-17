package ir.nursing.nims.student.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.ApiErrorCode
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.core.util.ConnectivityObserver
import ir.nursing.nims.student.core.util.onError
import ir.nursing.nims.student.core.util.onSuccess
import ir.nursing.nims.student.core.util.DateUtils
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.Message
import ir.nursing.nims.student.domain.model.ProfessorEvaluation
import ir.nursing.nims.student.domain.model.PerformanceReport
import ir.nursing.nims.student.domain.model.Skill
import ir.nursing.nims.student.domain.model.StudentProfile
import ir.nursing.nims.student.domain.model.SyncState
import ir.nursing.nims.student.domain.model.TelegramLinkStatus
import ir.nursing.nims.student.domain.model.TelegramOtp
import ir.nursing.nims.student.domain.repository.AuthRepository
import ir.nursing.nims.student.domain.repository.LogbookRepository
import ir.nursing.nims.student.domain.repository.MessageRepository
import ir.nursing.nims.student.domain.repository.PerformanceRepository
import ir.nursing.nims.student.domain.repository.ProfileRepository
import ir.nursing.nims.student.domain.repository.SessionRepository
import ir.nursing.nims.student.domain.repository.SkillRepository
import ir.nursing.nims.student.domain.repository.SyncRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/*
 * ViewModel های سبک میزبان‌های مسیر (RouteHosts.kt).
 * این میزبان‌ها پیاده‌سازی واقعی و کامپایل‌پذیر مسیرهای logbooks / logbook_form /
 * logbook_detail / skills / messages / performance / settings هستند؛ ایجنت موازی
 * می‌تواند بعداً صفحه‌های اختصاصی خودش را جایگزین کند.
 */

/** تعیین مقصد شروع گراف ناوبری بر اساس وضعیت ورود کاربر */
@HiltViewModel
class NimsNavGraphViewModel @Inject constructor(
    authRepository: AuthRepository,
) : ViewModel() {
    val isLoggedIn: StateFlow<Boolean?> = authRepository.isLoggedIn
        .map { loggedIn -> loggedIn as Boolean? }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

@HiltViewModel
class LogbooksHostViewModel @Inject constructor(
    private val logbookRepository: LogbookRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    private val allLogbooks: StateFlow<List<Logbook>> = logbookRepository.observeLogbooks(null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _filter = MutableStateFlow<LogbookStatus?>(null)
    val filter: StateFlow<LogbookStatus?> = _filter.asStateFlow()

    val logbooks: StateFlow<List<Logbook>> = combine(allLogbooks, _filter) { list, selected ->
        if (selected == null) list else list.filter { it.status == selected }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), connectivityObserver.isCurrentlyOnline())

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            logbookRepository.refreshFromServer()
                .onSuccess { _error.value = null }
                .onError { _error.value = it }
            _refreshing.value = false
        }
    }

    fun setFilter(status: LogbookStatus?) {
        _filter.value = status
    }
}

/** ViewModel فرم لاگ‌بوک: حالت «ایجاد جدید» (انتخاب جلسه) + ویرایش سریع پیش‌نویس */
@HiltViewModel
class LogbookFormHostViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val logbookRepository: LogbookRepository,
    private val sessionRepository: SessionRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    val logbookId: String =
        savedStateHandle.get<String>(Screen.LogbookForm.ARG_LOGBOOK_ID) ?: Screen.LogbookForm.NEW
    val isCreatingNew: Boolean = logbookId == Screen.LogbookForm.NEW

    val sessions: StateFlow<List<ClinicalSession>> = sessionRepository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val loggedSessionIds: StateFlow<Set<String>> = logbookRepository.observeLogbooks(null)
        .map { list -> list.map { it.sessionId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), connectivityObserver.isCurrentlyOnline())

    private val _draft = MutableStateFlow<Logbook?>(null)
    val draft: StateFlow<Logbook?> = _draft.asStateFlow()

    val activitiesSummary = MutableStateFlow("")
    val learnings = MutableStateFlow("")
    val newSkills = MutableStateFlow("")
    val observedProblems = MutableStateFlow("")

    private val _creating = MutableStateFlow(false)
    val creating: StateFlow<Boolean> = _creating.asStateFlow()

    private val _createdId = MutableStateFlow<String?>(null)
    val createdId: StateFlow<String?> = _createdId.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _savedAt = MutableStateFlow<Long?>(null)
    val savedAt: StateFlow<Long?> = _savedAt.asStateFlow()

    private val _submitting = MutableStateFlow(false)
    val submitting: StateFlow<Boolean> = _submitting.asStateFlow()

    private val _submitDone = MutableStateFlow(false)
    val submitDone: StateFlow<Boolean> = _submitDone.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    init {
        if (!isCreatingNew) loadDraft()
    }

    /** بارگذاری پیش‌نویس موجود از کش محلی/سرور */
    fun loadDraft() {
        viewModelScope.launch {
            val loaded = logbookRepository.getLogbook(logbookId)
            _draft.value = loaded
            if (loaded == null) {
                _error.value = AppError(ApiErrorCode.NOT_FOUND)
            } else {
                activitiesSummary.value = loaded.activitiesSummary
                learnings.value = loaded.learnings
                newSkills.value = loaded.newSkills
                observedProblems.value = loaded.observedProblems
            }
        }
    }

    /** ساخت پیش‌نویس برای جلسه انتخاب‌شده؛ اگر از قبل موجود باشد همان شناسه برمی‌گردد */
    fun createForSession(sessionId: String) {
        if (_creating.value) return
        viewModelScope.launch {
            _creating.value = true
            _error.value = null
            logbookRepository.createDraftFromSession(sessionId)
                .onSuccess { _createdId.value = it }
                .onError { _error.value = it }
            _creating.value = false
        }
    }

    /** ذخیره فیلدها در پیش‌نویس + ثبت در Outbox */
    private suspend fun persistDraft(): Boolean {
        val current = _draft.value ?: return false
        val updated = current.copy(
            activitiesSummary = activitiesSummary.value.trim(),
            learnings = learnings.value.trim(),
            newSkills = newSkills.value.trim(),
            observedProblems = observedProblems.value.trim(),
            clientUpdatedAt = DateUtils.nowIso(),
        )
        _draft.value = updated
        var ok = false
        logbookRepository.saveDraft(updated)
            .onSuccess { ok = true }
            .onError { _error.value = it }
        return ok
    }

    fun saveDraft() {
        if (_saving.value) return
        viewModelScope.launch {
            _saving.value = true
            if (persistDraft()) _savedAt.value = System.currentTimeMillis()
            _saving.value = false
        }
    }

    /** ذخیره نهایی پیش‌نویس و سپس ارسال (POST /logbooks/{id}/submit در صف Outbox) */
    fun submit() {
        if (_submitting.value) return
        viewModelScope.launch {
            _submitting.value = true
            persistDraft()
            logbookRepository.submit(logbookId)
                .onSuccess { _submitDone.value = true }
                .onError { _error.value = it }
            _submitting.value = false
        }
    }

    fun consumeError() {
        _error.value = null
    }

    fun consumeSavedAt() {
        _savedAt.value = null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LogbookDetailHostViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    logbookRepository: LogbookRepository,
    sessionRepository: SessionRepository,
) : ViewModel() {

    val logbookId: String =
        savedStateHandle.get<String>(Screen.LogbookDetail.ARG_LOGBOOK_ID).orEmpty()

    val logbook: StateFlow<Logbook?> = logbookRepository.observeLogbook(logbookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** جلسه مرتبط برای نمایش مربی/بخش */
    val session: StateFlow<ClinicalSession?> = logbook
        .flatMapLatest { lb ->
            if (lb == null) flowOf(null) else sessionRepository.observeSession(lb.sessionId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@HiltViewModel
class SkillsHostViewModel @Inject constructor(
    private val skillRepository: SkillRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    private val allSkills: StateFlow<List<Skill>> =
        skillRepository.skills
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<String>> = skillRepository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    val filteredSkills: StateFlow<List<Skill>> =
        combine(allSkills, _query, _selectedCategory) { list, q, category ->
            list.filter { skill ->
                (category == null || skill.category == category) &&
                    (q.isBlank() ||
                        skill.name.contains(q, ignoreCase = true) ||
                        (skill.description?.contains(q, ignoreCase = true) == true))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), connectivityObserver.isCurrentlyOnline())

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            skillRepository.refreshFromServer()
                .onSuccess { _error.value = null }
                .onError { _error.value = it }
            _refreshing.value = false
        }
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setCategory(category: String?) {
        _selectedCategory.value = category
    }
}

@HiltViewModel
class MessagesHostViewModel @Inject constructor(
    private val messageRepository: MessageRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    val messages: StateFlow<List<Message>> = messageRepository.inbox
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadCount: StateFlow<Int> = messageRepository.unreadCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), connectivityObserver.isCurrentlyOnline())

    private val _openMessage = MutableStateFlow<Message?>(null)
    val openMessage: StateFlow<Message?> = _openMessage.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            messageRepository.refreshFromServer()
                .onSuccess { _error.value = null }
                .onError { _error.value = it }
            _refreshing.value = false
        }
    }

    /** باز کردن پیام + ثبت «خوانده‌شده» روی سرور (POST /messages/{id}/read) */
    fun showMessage(message: Message) {
        _openMessage.value = message
        if (!message.isRead) {
            viewModelScope.launch {
                messageRepository.markRead(message.id)
            }
        }
    }

    fun closeMessage() {
        _openMessage.value = null
    }
}

@HiltViewModel
class PerformanceHostViewModel @Inject constructor(
    private val performanceRepository: PerformanceRepository,
    private val profileRepository: ProfileRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    private val _report = MutableStateFlow<PerformanceReport?>(null)
    val report: StateFlow<PerformanceReport?> = _report.asStateFlow()

    private val _professorEvaluations = MutableStateFlow<List<ProfessorEvaluation>>(emptyList())
    val professorEvaluations: StateFlow<List<ProfessorEvaluation>> = _professorEvaluations.asStateFlow()

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), connectivityObserver.isCurrentlyOnline())

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _fromCache = MutableStateFlow(false)
    val fromCache: StateFlow<Boolean> = _fromCache.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    init {
        refresh()
    }

    /** دریافت ارزیابی خودکار + نمرات استاد؛ در خطا از کش محلی استفاده می‌شود */
    fun refresh() {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            val studentId = profileRepository.currentProfile()?.userId
            if (studentId.isNullOrBlank()) {
                _error.value = AppError(ApiErrorCode.NOT_FOUND)
            } else {
                performanceRepository.getAutoEvaluation(studentId)
                    .onSuccess {
                        _report.value = it
                        _fromCache.value = false
                    }
                    .onError { err ->
                        _error.value = err
                        val cached = performanceRepository.getCachedAutoEvaluation()
                        if (cached != null) {
                            _report.value = cached
                            _fromCache.value = true
                        }
                    }
                performanceRepository.getProfessorEvaluations(studentId)
                    .onSuccess { _professorEvaluations.value = it }
                    .onError {
                        performanceRepository.getCachedProfessorEvaluations()?.let { cached ->
                            _professorEvaluations.value = cached
                        }
                    }
            }
            _loading.value = false
        }
    }
}

@HiltViewModel
class SettingsHostViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val syncRepository: SyncRepository,
    private val authRepository: AuthRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    val profile: StateFlow<StudentProfile?> = profileRepository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val syncState: StateFlow<SyncState> = syncRepository.syncState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncState())

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), connectivityObserver.isCurrentlyOnline())

    private val _telegram = MutableStateFlow<TelegramLinkStatus?>(null)
    val telegram: StateFlow<TelegramLinkStatus?> = _telegram.asStateFlow()

    private val _otp = MutableStateFlow<TelegramOtp?>(null)
    val otp: StateFlow<TelegramOtp?> = _otp.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    private val _loggedOut = MutableStateFlow(false)
    val loggedOut: StateFlow<Boolean> = _loggedOut.asStateFlow()

    init {
        refreshTelegram()
    }

    fun refreshTelegram() {
        viewModelScope.launch {
            profileRepository.telegramStatus()
                .onSuccess { _telegram.value = it }
        }
    }

    /** دریافت کد OTP اتصال تلگرام (POST /telegram/link) */
    fun requestOtp() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            profileRepository.requestTelegramOtp()
                .onSuccess { _otp.value = it }
                .onError { _error.value = it }
            _busy.value = false
        }
    }

    fun unlinkTelegram() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            profileRepository.telegramUnlink()
                .onSuccess {
                    _telegram.value = TelegramLinkStatus(linked = false, username = null)
                }
                .onError { _error.value = it }
            _busy.value = false
        }
    }

    /** اجرای همگام‌سازی دستی (push + pull) */
    fun syncNow() {
        if (_syncing.value) return
        viewModelScope.launch {
            _syncing.value = true
            syncRepository.syncNow()
                .onSuccess { _error.value = null }
                .onError { _error.value = it }
            _syncing.value = false
        }
    }

    fun retryBlocked() {
        viewModelScope.launch {
            syncRepository.retryBlocked()
        }
    }

    /** خروج: ابطال نشست سرور + پاک‌سازی کامل داده محلی */
    fun logout() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            authRepository.logout()
            _busy.value = false
            _loggedOut.value = true
        }
    }

    fun consumeOtp() {
        _otp.value = null
    }
}

/** ساخت پیش‌نویس لاگ‌بوک برای جلسه داده‌شده (مسیر session_logbook_new) */
@HiltViewModel
class SessionLogbookNewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val logbookRepository: LogbookRepository,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    val sessionId: String =
        savedStateHandle.get<String>(Screen.SessionLogbookNew.ARG_SESSION_ID).orEmpty()

    val session: StateFlow<ClinicalSession?> = sessionRepository.observeSession(sessionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _creating = MutableStateFlow(false)
    val creating: StateFlow<Boolean> = _creating.asStateFlow()

    private val _createdId = MutableStateFlow<String?>(null)
    val createdId: StateFlow<String?> = _createdId.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    init {
        create()
    }

    fun create() {
        if (_creating.value || _createdId.value != null) return
        viewModelScope.launch {
            _creating.value = true
            _error.value = null
            logbookRepository.createDraftFromSession(sessionId)
                .onSuccess { _createdId.value = it }
                .onError { _error.value = it }
            _creating.value = false
        }
    }
}
