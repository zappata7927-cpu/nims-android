package ir.nursing.nims.student.ui.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.model.ConflictNotice
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.repository.LogbookRepository
import ir.nursing.nims.student.domain.repository.SessionRepository
import ir.nursing.nims.student.domain.repository.SkillRepository
import ir.nursing.nims.student.domain.repository.SyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * نمایش کامل گزارش بالینی: همه بخش‌ها، تاریخچه وضعیت‌ها، بازخورد استاد،
 * نشانگر در-صف-ارسال و بنر تعارض نسخه (server_wins_with_backup).
 */
@HiltViewModel
class LogbookDetailViewModel @Inject constructor(
    private val logbookRepository: LogbookRepository,
    private val sessionRepository: SessionRepository,
    private val skillRepository: SkillRepository,
    private val syncRepository: SyncRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val logbook: Logbook? = null,
        val session: ClinicalSession? = null,
        val conflict: ConflictNotice? = null,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var started = false

    fun load(logbookId: String) {
        if (started) return
        started = true

        viewModelScope.launch {
            logbookRepository.observeLogbook(logbookId)
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() }
                                ?: "خواندن گزارش از حافظه دستگاه ناموفق بود",
                        )
                    }
                }
                .collect { logbook ->
                    if (logbook == null) {
                        _uiState.update {
                            it.copy(
                                loading = false,
                                error = "گزارش یافت نشد؛ ممکن است هنوز همگام‌سازی نشده باشد",
                            )
                        }
                    } else {
                        val session = sessionRepository.getSession(logbook.sessionId)
                        val resolved = resolveSkillNames(logbook)
                        _uiState.update {
                            it.copy(loading = false, error = null, logbook = resolved, session = session)
                        }
                    }
                }
        }

        viewModelScope.launch {
            syncRepository.unacknowledgedConflicts
                .catch { emit(emptyList()) }
                .collect { conflicts ->
                    val mine = conflicts.firstOrNull { it.entity == "logbook" && it.entityId == logbookId }
                    _uiState.update { it.copy(conflict = mine) }
                }
        }

        refreshFromServer()
    }

    /** به‌روزرسانی از سرور (تاریخچه وضعیت‌ها و بازخورد استاد تازه می‌شود) */
    fun refreshFromServer() {
        if (_uiState.value.refreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true) }
            when (val result = logbookRepository.refreshFromServer()) {
                is AppResult.Error -> {
                    // خطای شبکه در صفحه جزئیات غیرمسدودکننده است؛ کش نمایش داده می‌شود
                    _uiState.update { it.copy(refreshing = false) }
                }
                else -> _uiState.update { it.copy(refreshing = false) }
            }
        }
    }

    /** بستن بنر تعارض (بایگانی دیده‌شده علامت‌گذاری می‌شود) */
    fun acknowledgeConflict() {
        val id = _uiState.value.conflict?.id ?: return
        viewModelScope.launch {
            syncRepository.acknowledgeConflict(id)
            _uiState.update { it.copy(conflict = null) }
        }
    }

    /** حل نام مهارت‌های بانک برای نمایش */
    private suspend fun resolveSkillNames(logbook: Logbook): Logbook {
        val needsResolve = logbook.skillRecords.any { record ->
            record.skillId != null && record.skillName.isNullOrBlank()
        }
        if (!needsResolve) return logbook
        val resolved = logbook.skillRecords.map { record ->
            if (record.skillId != null && record.skillName.isNullOrBlank()) {
                val name = skillRepository.getSkill(record.skillId)?.name
                    ?: record.customName.orEmpty()
                record.copy(skillName = name)
            } else {
                record
            }
        }
        return logbook.copy(skillRecords = resolved)
    }
}
