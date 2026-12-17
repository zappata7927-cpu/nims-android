package ir.nursing.nims.student.ui.skills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.Skill
import ir.nursing.nims.student.domain.repository.LogbookRepository
import ir.nursing.nims.student.domain.repository.SkillRepository
import ir.nursing.nims.student.ui.logbook.persianErrorMessage
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * بانک مهارت‌های بالینی: گروه‌بندی بر اساس ۱۱ دسته، جستجو، جزئیات مهارت و
 * خلاصه ثبت‌های من (تعداد هر مهارت از لاگ‌بوک‌های خودم).
 */
@HiltViewModel
class SkillsViewModel @Inject constructor(
    private val skillRepository: SkillRepository,
    private val logbookRepository: LogbookRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val error: String? = null,
        val skills: List<Skill> = emptyList(),
        val categories: List<String> = emptyList(),
        val selectedCategory: String? = null, // null = همه
        val query: String = "",
        val filtered: List<Skill> = emptyList(),
        val selectedSkill: Skill? = null,
        // خلاصه ثبت‌های من
        val myCountsBySkillId: Map<String, Int> = emptyMap(),
        val myCountsByCustomName: Map<String, Int> = emptyMap(),
        val myTotalCount: Int = 0,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            skillRepository.skills
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() }
                                ?: "خواندن بانک مهارت از حافظه دستگاه ناموفق بود",
                        )
                    }
                }
                .collect { skills ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = null,
                            skills = skills,
                            categories = skills.map { s -> s.category }.distinct().sorted(),
                        )
                    }
                    recomputeFilter()
                }
        }
        viewModelScope.launch {
            skillRepository.categories
                .catch { emit(emptyList()) }
                .collect { categories ->
                    if (categories.isNotEmpty()) {
                        _uiState.update { current ->
                            if (current.categories.isEmpty()) {
                                current.copy(categories = categories)
                            } else {
                                current
                            }
                        }
                    }
                }
        }
        refresh(showLoading = true)
        computeMyRecords()
    }

    fun setQuery(query: String) {
        _uiState.update { it.copy(query = query) }
        recomputeFilter()
    }

    fun setCategory(category: String?) {
        _uiState.update { it.copy(selectedCategory = category) }
        recomputeFilter()
    }

    private fun recomputeFilter() {
        val state = _uiState.value
        val q = state.query.trim()
        val filtered = state.skills.filter { skill ->
            val matchesCategory = state.selectedCategory == null || skill.category == state.selectedCategory
            val matchesQuery = q.isBlank() ||
                skill.name.contains(q) ||
                skill.category.contains(q) ||
                (skill.description ?: "").contains(q)
            matchesCategory && matchesQuery
        }
        _uiState.update { it.copy(filtered = filtered) }
    }

    fun openSkill(skill: Skill) {
        _uiState.update { it.copy(selectedSkill = skill) }
    }

    fun closeSkill() {
        _uiState.update { it.copy(selectedSkill = null) }
    }

    fun refresh(showLoading: Boolean = false) {
        if (_uiState.value.refreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true, loading = it.loading && showLoading) }
            when (val result = skillRepository.refreshFromServer()) {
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

    /** تعداد انجام هر مهارت از رکوردهای لاگ‌بوک‌های من (با بارگیری کامل هر گزارش) */
    private fun computeMyRecords() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val logbooks = logbookRepository.observeLogbooks(null).first()
                val bySkillId = mutableMapOf<String, Int>()
                val byCustomName = mutableMapOf<String, Int>()
                var total = 0
                logbooks.forEach { logbook ->
                    val full = logbookRepository.observeLogbook(logbook.id).first() ?: return@forEach
                    full.skillRecords.forEach { record ->
                        total += record.count
                        record.skillId?.let { id ->
                            bySkillId[id] = (bySkillId[id] ?: 0) + record.count
                        }
                        record.customName?.takeIf { it.isNotBlank() }?.let { name ->
                            byCustomName[name] = (byCustomName[name] ?: 0) + record.count
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        myCountsBySkillId = bySkillId,
                        myCountsByCustomName = byCustomName,
                        myTotalCount = total,
                    )
                }
            }
        }
    }
}
