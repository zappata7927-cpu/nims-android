package ir.nursing.nims.student.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.core.util.ConnectivityObserver
import ir.nursing.nims.student.core.util.onError
import ir.nursing.nims.student.core.util.onSuccess
import ir.nursing.nims.student.domain.model.StudentProfile
import ir.nursing.nims.student.domain.model.SyncState
import ir.nursing.nims.student.domain.repository.MessageRepository
import ir.nursing.nims.student.domain.repository.ProfileRepository
import ir.nursing.nims.student.domain.repository.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * داده‌های صفحه اصلی از GET /students/me با کش Room (ProfileRepository.profile)
 * + وضعیت همگام‌سازی + تعداد پیام خوانده‌نشده.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val syncRepository: SyncRepository,
    messageRepository: MessageRepository,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    val profile: StateFlow<StudentProfile?> = profileRepository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = connectivityObserver.isCurrentlyOnline(),
        )

    val syncState: StateFlow<SyncState> = syncRepository.syncState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncState())

    val unreadMessages: StateFlow<Int> = messageRepository.unreadCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    init {
        refresh()
    }

    /** تازه‌سازی پروفایل از سرور؛ در حالت آفلاین کش Room حفظ می‌شود */
    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            profileRepository.refresh()
                .onSuccess { _error.value = null }
                .onError { _error.value = it }
            _refreshing.value = false
        }
    }
}
