package ir.nursing.nims.student.ui.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.repository.LogbookRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * فهرست گزارش‌های بالینی (لاگ‌بوک) دانشجو — از کش Room با به‌روزرسانی از سرور.
 * فیلتر وضعیت‌ها سمت کلاینت اعمال می‌شود تا تغییر فیلتر بی‌درنگ باشد.
 */
@HiltViewModel
class LogbookListViewModel @Inject constructor(
    private val logbookRepository: LogbookRepository,
) : ViewModel() {

    enum class Filter(val title: String) {
        ALL("همه"),
        DRAFT("پیش‌نویس"),
        SUBMITTED("ارسال‌شده"),
        UNDER_REVIEW("در حال بررسی"),
        REVISION("نیاز به اصلاح"),
        APPROVED("تأییدشده"),
        REJECTED("ردشده"),
    }

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val filter: Filter = Filter.ALL,
        val items: List<Logbook> = emptyList(),
        val counts: Map<Filter, Int> = emptyMap(),
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val allLogbooks = MutableStateFlow<List<Logbook>>(emptyList())

    init {
        viewModelScope.launch {
            logbookRepository.observeLogbooks(null)
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() }
                                ?: "خواندن گزارش‌های ذخیره‌شده ناموفق بود",
                        )
                    }
                }
                .collect { list ->
                    allLogbooks.value = list
                    recompute()
                }
        }
        refresh(showLoading = true)
    }

    fun setFilter(filter: Filter) {
        _uiState.update { it.copy(filter = filter) }
        recompute()
    }

    private fun recompute() {
        val list = allLogbooks.value
        val filter = _uiState.value.filter
        val filtered = when (filter) {
            Filter.ALL -> list
            Filter.DRAFT -> list.filter { it.status == LogbookStatus.DRAFT }
            Filter.SUBMITTED -> list.filter { it.status == LogbookStatus.SUBMITTED }
            Filter.UNDER_REVIEW -> list.filter { it.status == LogbookStatus.UNDER_REVIEW }
            Filter.REVISION -> list.filter { it.status == LogbookStatus.REVISION_REQUIRED }
            Filter.APPROVED -> list.filter { it.status == LogbookStatus.APPROVED }
            Filter.REJECTED -> list.filter { it.status == LogbookStatus.REJECTED }
        }
        val counts = Filter.entries.associateWith { f ->
            when (f) {
                Filter.ALL -> list.size
                Filter.DRAFT -> list.count { it.status == LogbookStatus.DRAFT }
                Filter.SUBMITTED -> list.count { it.status == LogbookStatus.SUBMITTED }
                Filter.UNDER_REVIEW -> list.count { it.status == LogbookStatus.UNDER_REVIEW }
                Filter.REVISION -> list.count { it.status == LogbookStatus.REVISION_REQUIRED }
                Filter.APPROVED -> list.count { it.status == LogbookStatus.APPROVED }
                Filter.REJECTED -> list.count { it.status == LogbookStatus.REJECTED }
            }
        }
        _uiState.update { it.copy(items = filtered, counts = counts, loading = false) }
    }

    fun refresh(showLoading: Boolean = false) {
        if (_uiState.value.refreshing) return
        viewModelScope.launch {
            _uiState.update {
                if (showLoading) it.copy(loading = true, refreshing = false)
                else it.copy(refreshing = true, loading = false)
            }
            when (val result = logbookRepository.refreshFromServer()) {
                is AppResult.Success ->
                    _uiState.update { it.copy(refreshing = false, loading = false, error = null) }
                is AppResult.Error ->
                    _uiState.update {
                        it.copy(
                            refreshing = false,
                            loading = false,
                            error = persianErrorMessage(result.error),
                        )
                    }
            }
        }
    }

    /** پاک‌کردن خطای نمایش‌داده‌شده */
    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }
}
