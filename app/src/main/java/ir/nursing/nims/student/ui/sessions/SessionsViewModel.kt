package ir.nursing.nims.student.ui.sessions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.core.util.ConnectivityObserver
import ir.nursing.nims.student.core.util.onError
import ir.nursing.nims.student.core.util.onSuccess
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.repository.LogbookRepository
import ir.nursing.nims.student.domain.repository.SessionRepository
import ir.nursing.nims.student.ui.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** فهرست جلسات بالینی از کش Room + تازه‌سازی از سرور */
@HiltViewModel
class SessionsViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    val sessions: StateFlow<List<ClinicalSession>> = sessionRepository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = connectivityObserver.isCurrentlyOnline(),
        )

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
            sessionRepository.refreshFromServer()
                .onSuccess { _error.value = null }
                .onError { _error.value = it }
            _refreshing.value = false
        }
    }
}

/** جزئیات جلسه + تشخیص وجود لاگ‌بوک ثبت‌شده برای همان جلسه */
@HiltViewModel
class SessionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    sessionRepository: SessionRepository,
    logbookRepository: LogbookRepository,
) : ViewModel() {

    val sessionId: String =
        savedStateHandle.get<String>(Screen.SessionDetail.ARG_SESSION_ID).orEmpty()

    val session: StateFlow<ClinicalSession?> = sessionRepository.observeSession(sessionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** شناسه لاگ‌بوک این جلسه اگر از قبل ثبت شده باشد */
    val logbookId: StateFlow<String?> = logbookRepository.observeLogbooks(null)
        .map { list -> list.firstOrNull { it.sessionId == sessionId }?.id }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
