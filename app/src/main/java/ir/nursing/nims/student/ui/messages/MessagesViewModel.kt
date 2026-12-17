package ir.nursing.nims.student.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.Message
import ir.nursing.nims.student.domain.model.MessageType
import ir.nursing.nims.student.domain.repository.MessageRepository
import ir.nursing.nims.student.ui.logbook.persianErrorMessage
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * صندوق پیام‌های استاد و اطلاعیه‌ها — خواندن پیام با POST /messages/{id}/read ثبت می‌شود.
 */
@HiltViewModel
class MessagesViewModel @Inject constructor(
    private val messageRepository: MessageRepository,
) : ViewModel() {

    /** فیلترهای صندوق */
    enum class InboxFilter(val title: String, val type: MessageType?) {
        ALL("همه", null),
        PERSONAL("شخصی", MessageType.PERSONAL),
        REMINDER("یادآوری", MessageType.REMINDER),
        REVISION("درخواست اصلاح", MessageType.REVISION_REQUEST),
        APPROVAL("تأیید", MessageType.APPROVAL),
        ANNOUNCEMENT("اطلاعیه", MessageType.ANNOUNCEMENT),
        SYSTEM("سیستمی", MessageType.NOTIFICATION),
    }

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val items: List<Message> = emptyList(),
        val filtered: List<Message> = emptyList(),
        val filter: InboxFilter = InboxFilter.ALL,
        val unreadCount: Int = 0,
        val openMessage: Message? = null,
        val markReadError: String? = null,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            messageRepository.inbox
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() }
                                ?: "خواندن پیام‌های ذخیره‌شده ناموفق بود",
                        )
                    }
                }
                .collect { messages ->
                    _uiState.update { it.copy(loading = false, error = null, items = messages) }
                    recomputeFilter()
                }
        }
        viewModelScope.launch {
            messageRepository.unreadCount
                .catch { emit(0) }
                .collect { count -> _uiState.update { it.copy(unreadCount = count) } }
        }
        refresh(showLoading = true)
    }

    fun setFilter(filter: InboxFilter) {
        _uiState.update { it.copy(filter = filter) }
        recomputeFilter()
    }

    private fun recomputeFilter() {
        val state = _uiState.value
        val filtered = when (val type = state.filter.type) {
            null -> state.items
            else -> state.items.filter { it.type == type }
        }
        _uiState.update { it.copy(filtered = filtered) }
    }

    fun refresh(showLoading: Boolean = false) {
        if (_uiState.value.refreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true, loading = it.loading && showLoading) }
            when (val result = messageRepository.refreshFromServer()) {
                is AppResult.Success -> _uiState.update { it.copy(refreshing = false, error = null) }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        refreshing = false,
                        loading = false,
                        error = persianErrorMessage(result.error),
                    )
                }
            }
        }
    }

    /** باز کردن پیام + ثبت خواندن روی سرور */
    fun openMessage(message: Message) {
        _uiState.update { it.copy(openMessage = message, markReadError = null) }
        if (!message.isRead) {
            viewModelScope.launch {
                when (val result = messageRepository.markRead(message.id)) {
                    is AppResult.Error -> _uiState.update {
                        it.copy(markReadError = persianErrorMessage(result.error))
                    }
                    else -> _uiState.update { it.copy(markReadError = null) }
                }
            }
        }
    }

    fun closeMessage() {
        _uiState.update { it.copy(openMessage = null) }
    }
}
