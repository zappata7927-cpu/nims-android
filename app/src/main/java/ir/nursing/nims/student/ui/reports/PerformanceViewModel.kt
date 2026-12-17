package ir.nursing.nims.student.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.core.util.getOrNull
import ir.nursing.nims.student.domain.model.PerformanceReport
import ir.nursing.nims.student.domain.model.ProfessorEvaluation
import ir.nursing.nims.student.domain.repository.PerformanceRepository
import ir.nursing.nims.student.domain.repository.ProfileRepository
import ir.nursing.nims.student.ui.logbook.persianErrorMessage
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * گزارش عملکرد: ارزیابی خودکار سیستم (پیشنهاد آموزشی — نه نمره نهایی)
 * و نمرات استاد (میان‌ترم/پایان‌ترم) فقط-خواندنی.
 */
@HiltViewModel
class PerformanceViewModel @Inject constructor(
    private val performanceRepository: PerformanceRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val report: PerformanceReport? = null,
        val evaluations: List<ProfessorEvaluation> = emptyList(),
        /** داده از کش محلی است و دریافت از سرور ناموفق بوده */
        val fromCache: Boolean = false,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var started = false

    fun load() {
        if (started) return
        started = true
        fetchFromServer(showLoading = true)
    }

    fun refresh() {
        fetchFromServer(showLoading = false)
    }

    private fun fetchFromServer(showLoading: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                if (showLoading) {
                    it.copy(loading = true, error = null)
                } else {
                    it.copy(refreshing = true, error = null)
                }
            }

            var profile = profileRepository.currentProfile()
            if (profile == null) {
                profileRepository.refresh()
                profile = profileRepository.currentProfile()
            }
            val studentId = profile?.userId
            if (studentId.isNullOrBlank()) {
                // تلاش برای نمایش نسخه کش‌شده حتی بدون پروفایل
                val cachedReport = performanceRepository.getCachedAutoEvaluation()
                val cachedEvals = performanceRepository.getCachedProfessorEvaluations().orEmpty()
                _uiState.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        report = cachedReport,
                        evaluations = cachedEvals,
                        fromCache = cachedReport != null,
                        error = if (cachedReport == null) {
                            "پروفایل بارگیری نشد؛ پس از ورود و همگام‌سازی دوباره تلاش کنید"
                        } else {
                            null
                        },
                    )
                }
                return@launch
            }

            val autoResult = performanceRepository.getAutoEvaluation(studentId)
            val evalsResult = performanceRepository.getProfessorEvaluations(studentId)

            val report: PerformanceReport? =
                autoResult.getOrNull() ?: performanceRepository.getCachedAutoEvaluation()
            val fromCache = report != null && autoResult is AppResult.Error
            val evaluations: List<ProfessorEvaluation> =
                evalsResult.getOrNull()
                    ?: performanceRepository.getCachedProfessorEvaluations().orEmpty()

            val errorMessage = when {
                autoResult is AppResult.Error && report == null -> persianErrorMessage(autoResult.error)
                evalsResult is AppResult.Error && evaluations.isEmpty() -> persianErrorMessage(evalsResult.error)
                else -> null
            }

            _uiState.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    report = report,
                    evaluations = evaluations,
                    fromCache = fromCache,
                    error = if (report == null && evaluations.isEmpty()) {
                        errorMessage ?: "گزارشی برای نمایش وجود ندارد"
                    } else {
                        null
                    },
                )
            }
        }
    }
}
