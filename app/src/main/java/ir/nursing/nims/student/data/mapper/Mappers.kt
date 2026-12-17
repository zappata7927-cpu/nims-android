package ir.nursing.nims.student.data.mapper

import ir.nursing.nims.student.core.offline.ConflictBackupEntity
import ir.nursing.nims.student.data.local.entities.LogbookEntity
import ir.nursing.nims.student.data.local.entities.MessageEntity
import ir.nursing.nims.student.data.local.entities.SessionEntity
import ir.nursing.nims.student.data.local.entities.SkillEntity
import ir.nursing.nims.student.data.local.entities.SkillRecordEntity
import ir.nursing.nims.student.data.local.entities.StatusHistoryEntity
import ir.nursing.nims.student.data.local.entities.UserEntity
import ir.nursing.nims.student.data.remote.dto.ClinicalThinkingDto
import ir.nursing.nims.student.data.remote.dto.LogbookDto
import ir.nursing.nims.student.data.remote.dto.MessageDto
import ir.nursing.nims.student.data.remote.dto.SelfAssessmentDto
import ir.nursing.nims.student.data.remote.dto.SessionDto
import ir.nursing.nims.student.data.remote.dto.SkillDto
import ir.nursing.nims.student.data.remote.dto.SkillRecordDto
import ir.nursing.nims.student.data.remote.dto.StatusHistoryEntryDto
import ir.nursing.nims.student.data.remote.dto.StudentMeDto
import ir.nursing.nims.student.domain.model.Attendance
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.model.ClinicalThinking
import ir.nursing.nims.student.domain.model.ConflictNotice
import ir.nursing.nims.student.domain.model.GroupInfo
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.Message
import ir.nursing.nims.student.domain.model.MessageType
import ir.nursing.nims.student.domain.model.SelfAssessment
import ir.nursing.nims.student.domain.model.Skill
import ir.nursing.nims.student.domain.model.SkillRecord
import ir.nursing.nims.student.domain.model.StatusHistoryEntry
import ir.nursing.nims.student.domain.model.StudentProfile
import ir.nursing.nims.student.domain.model.StudentStats

// ---------------------------------------------------------------------------
// پروفایل دانشجو
// ---------------------------------------------------------------------------

fun StudentMeDto.toEntity(now: Long): UserEntity = UserEntity(
    id = "me",
    userId = user_id,
    studentNumber = student_number,
    fullName = full_name,
    term = term,
    groupIdsCsv = group_ids.joinToString(","),
    groupNamesCsv = groups.joinToString("\n") { "${it.id}\u0001${it.name}" },
    professorName = professor_name,
    currentDepartment = current_department,
    sessionsPlanned = stats?.sessions_planned ?: 0,
    sessionsDone = stats?.sessions_done ?: 0,
    logbooksTotal = stats?.logbooks_total ?: 0,
    logbooksApproved = stats?.logbooks_approved ?: 0,
    logbooksRevisionRequired = stats?.logbooks_revision_required ?: 0,
    progressPercent = stats?.progress_percent ?: 0,
    cachedAt = now,
)

fun UserEntity.toDomain(): StudentProfile = StudentProfile(
    userId = userId,
    studentNumber = studentNumber,
    fullName = fullName,
    term = term,
    groupIds = groupIdsCsv.split(",").filter { it.isNotBlank() },
    groups = groupNamesCsv.split("\n").filter { it.isNotBlank() }.map { row ->
        val parts = row.split("\u0001")
        GroupInfo(id = parts.getOrNull(0) ?: "", name = parts.getOrNull(1) ?: "")
    },
    professorName = professorName,
    currentDepartment = currentDepartment,
    stats = StudentStats(
        sessionsPlanned = sessionsPlanned,
        sessionsDone = sessionsDone,
        logbooksTotal = logbooksTotal,
        logbooksApproved = logbooksApproved,
        logbooksRevisionRequired = logbooksRevisionRequired,
        progressPercent = progressPercent,
    ),
)

// ---------------------------------------------------------------------------
// جلسات
// ---------------------------------------------------------------------------

fun SessionDto.toEntity(): SessionEntity = SessionEntity(
    id = id,
    groupId = group_id,
    sessionNumber = session_number,
    date = date,
    startTime = start_time,
    endTime = end_time,
    hospitalName = hospital_name,
    departmentName = department_name,
    departmentId = department_id,
    supervisorName = supervisor_name,
    supervisorUserId = supervisor_user_id,
    topic = topic,
)

fun SessionEntity.toDomain(): ClinicalSession = ClinicalSession(
    id = id,
    groupId = groupId,
    sessionNumber = sessionNumber,
    date = date,
    startTime = startTime,
    endTime = endTime,
    hospitalName = hospitalName,
    departmentName = departmentName,
    departmentId = departmentId,
    supervisorName = supervisorName,
    supervisorUserId = supervisorUserId,
    topic = topic,
)

// ---------------------------------------------------------------------------
// مهارت‌ها
// ---------------------------------------------------------------------------

fun SkillDto.toEntity(): SkillEntity = SkillEntity(
    id = id,
    name = name,
    category = category,
    description = description,
    prerequisites = prerequisites,
    importance = importance,
    expectedCount = expected_count,
    evaluationCriteria = evaluation_criteria,
    resource = resource,
    isActive = is_active,
)

fun SkillEntity.toDomain(): Skill = Skill(
    id = id,
    name = name,
    category = category,
    description = description,
    prerequisites = prerequisites,
    importance = importance,
    expectedCount = expectedCount,
    evaluationCriteria = evaluationCriteria,
    resource = resource,
    isActive = isActive,
)

// ---------------------------------------------------------------------------
// پیام‌ها
// ---------------------------------------------------------------------------

fun MessageDto.toEntity(existingIsRead: Boolean?): MessageEntity = MessageEntity(
    id = id,
    senderId = sender_id,
    senderName = sender_name,
    title = title,
    body = body,
    type = type,
    attachmentUrl = attachment_url,
    // وضعیت خوانده‌شدن محلی حفظ می‌شود تا با همگام‌سازی ناپدید نشود
    isRead = (existingIsRead ?: false) || is_read,
    createdAt = created_at,
)

fun MessageEntity.toDomain(): Message = Message(
    id = id,
    senderId = senderId,
    senderName = senderName,
    title = title,
    body = body,
    type = MessageType.fromWire(type),
    attachmentUrl = attachmentUrl,
    isRead = isRead,
    createdAt = createdAt,
)

// ---------------------------------------------------------------------------
// لاگ‌بوک: DTO ↔ Entity ↔ Domain
// ---------------------------------------------------------------------------

fun ClinicalThinkingDto.toDomain(): ClinicalThinking = ClinicalThinking(
    situation = situation,
    mainProblem = main_problem,
    dataGathering = data_gathering,
    priorities = priorities,
    nursingDiagnoses = nursing_diagnoses,
    careGoals = care_goals,
    interventions = interventions,
    evaluation = evaluation,
)

fun ClinicalThinking.toDto(): ClinicalThinkingDto = ClinicalThinkingDto(
    situation = situation,
    main_problem = mainProblem,
    data_gathering = dataGathering,
    priorities = priorities,
    nursing_diagnoses = nursingDiagnoses,
    care_goals = careGoals,
    interventions = interventions,
    evaluation = evaluation,
)

fun SelfAssessmentDto.toDomain(): SelfAssessment = SelfAssessment(
    theoreticalKnowledge = theoretical_knowledge,
    practicalSkill = practical_skill,
    criticalThinking = critical_thinking,
    patientCommunication = patient_communication,
    professionalEthics = professional_ethics,
    patientSafety = patient_safety,
    timeManagement = time_management,
    clinicalConfidence = clinical_confidence,
)

fun SelfAssessment.toDto(): SelfAssessmentDto = SelfAssessmentDto(
    theoretical_knowledge = theoreticalKnowledge,
    practical_skill = practicalSkill,
    critical_thinking = criticalThinking,
    patient_communication = patientCommunication,
    professional_ethics = professionalEthics,
    patient_safety = patientSafety,
    time_management = timeManagement,
    clinical_confidence = clinicalConfidence,
)

fun SkillRecordDto.toEntity(logbookId: String, sortOrder: Int): SkillRecordEntity = SkillRecordEntity(
    localId = local_id,
    logbookId = logbookId,
    skillId = skill_id,
    customName = custom_name,
    count = count,
    participationLevel = participation_level,
    mastery = mastery,
    needsRetraining = needs_retraining,
    notes = notes,
    sortOrder = sortOrder,
)

fun SkillRecordEntity.toDto(): SkillRecordDto = SkillRecordDto(
    local_id = localId,
    skill_id = skillId,
    custom_name = customName,
    count = count,
    participation_level = participationLevel,
    mastery = mastery,
    needs_retraining = needsRetraining,
    notes = notes,
)

fun SkillRecordEntity.toDomain(skillName: String? = null): SkillRecord = SkillRecord(
    localId = localId,
    skillId = skillId,
    customName = customName,
    count = count,
    participationLevel = participationLevel,
    mastery = mastery,
    needsRetraining = needsRetraining,
    notes = notes,
    skillName = skillName,
)

fun SkillRecord.toEntity(logbookId: String, sortOrder: Int): SkillRecordEntity = SkillRecordEntity(
    localId = localId,
    logbookId = logbookId,
    skillId = skillId,
    customName = customName,
    count = count,
    participationLevel = participationLevel,
    mastery = mastery,
    needsRetraining = needsRetraining,
    notes = notes,
    sortOrder = sortOrder,
)

/** رکورد کامل از سرور → کش محلی (وضعیت سرور معتبر است؛ رکورد محلی pendingSync نیست) */
fun LogbookDto.toEntity(): LogbookEntity = LogbookEntity(
    id = id,
    sessionId = session_id,
    groupId = group_id,
    date = date.ifBlank { null },
    sessionNumber = session_number,
    hospitalName = hospital_name,
    departmentId = department_id,
    supervisorUserId = supervisor_user_id,
    startTime = start_time,
    endTime = end_time,
    attendance = attendance,
    activitiesSummary = activities_summary,
    learnings = learnings,
    newSkills = new_skills,
    observedProblems = observed_problems,
    educationalChallenges = educational_challenges,
    clinicalSituation = clinical_situation,
    studyNeeds = study_needs,
    nextSessionPlan = next_session_plan,
    thinkSituation = clinical_thinking.situation,
    thinkMainProblem = clinical_thinking.main_problem,
    thinkDataGathering = clinical_thinking.data_gathering,
    thinkPriorities = clinical_thinking.priorities,
    thinkNursingDiagnoses = clinical_thinking.nursing_diagnoses,
    thinkCareGoals = clinical_thinking.care_goals,
    thinkInterventions = clinical_thinking.interventions,
    thinkEvaluation = clinical_thinking.evaluation,
    selfTheoreticalKnowledge = self_assessment.theoretical_knowledge,
    selfPracticalSkill = self_assessment.practical_skill,
    selfCriticalThinking = self_assessment.critical_thinking,
    selfPatientCommunication = self_assessment.patient_communication,
    selfProfessionalEthics = self_assessment.professional_ethics,
    selfPatientSafety = self_assessment.patient_safety,
    selfTimeManagement = self_assessment.time_management,
    selfClinicalConfidence = self_assessment.clinical_confidence,
    status = status,
    version = version,
    baseVersion = version,
    clientUpdatedAt = client_updated_at.ifBlank { server_updated_at ?: "" },
    serverUpdatedAt = server_updated_at,
    pendingSync = false,
    syncError = null,
)

/** Entity → DTO برای payload ارسال (push) */
fun LogbookEntity.toDto(records: List<SkillRecordEntity>): LogbookDto = LogbookDto(
    id = id,
    session_id = sessionId,
    group_id = groupId,
    date = date ?: "",
    session_number = sessionNumber,
    hospital_name = hospitalName,
    department_id = departmentId,
    supervisor_user_id = supervisorUserId,
    start_time = startTime,
    end_time = endTime,
    attendance = attendance,
    activities_summary = activitiesSummary,
    learnings = learnings,
    new_skills = newSkills,
    observed_problems = observedProblems,
    educational_challenges = educationalChallenges,
    clinical_situation = clinicalSituation,
    study_needs = studyNeeds,
    next_session_plan = nextSessionPlan,
    clinical_thinking = ClinicalThinkingDto(
        situation = thinkSituation,
        main_problem = thinkMainProblem,
        data_gathering = thinkDataGathering,
        priorities = thinkPriorities,
        nursing_diagnoses = thinkNursingDiagnoses,
        care_goals = thinkCareGoals,
        interventions = thinkInterventions,
        evaluation = thinkEvaluation,
    ),
    self_assessment = SelfAssessmentDto(
        theoretical_knowledge = selfTheoreticalKnowledge,
        practical_skill = selfPracticalSkill,
        critical_thinking = selfCriticalThinking,
        patient_communication = selfPatientCommunication,
        professional_ethics = selfProfessionalEthics,
        patient_safety = selfPatientSafety,
        time_management = selfTimeManagement,
        clinical_confidence = selfClinicalConfidence,
    ),
    skill_records = records.map { it.toDto() },
    client_updated_at = clientUpdatedAt,
    base_version = baseVersion,
    status = status,
    version = version,
    server_updated_at = serverUpdatedAt,
)

fun LogbookEntity.toDomain(
    records: List<SkillRecordEntity>,
    history: List<StatusHistoryEntity>,
): Logbook = Logbook(
    id = id,
    sessionId = sessionId,
    groupId = groupId,
    date = date,
    sessionNumber = sessionNumber,
    hospitalName = hospitalName,
    departmentId = departmentId,
    supervisorUserId = supervisorUserId,
    startTime = startTime,
    endTime = endTime,
    attendance = Attendance.fromWire(attendance),
    activitiesSummary = activitiesSummary,
    learnings = learnings,
    newSkills = newSkills,
    observedProblems = observedProblems,
    educationalChallenges = educationalChallenges,
    clinicalSituation = clinicalSituation,
    studyNeeds = studyNeeds,
    nextSessionPlan = nextSessionPlan,
    clinicalThinking = ClinicalThinking(
        situation = thinkSituation,
        mainProblem = thinkMainProblem,
        dataGathering = thinkDataGathering,
        priorities = thinkPriorities,
        nursingDiagnoses = thinkNursingDiagnoses,
        careGoals = thinkCareGoals,
        interventions = thinkInterventions,
        evaluation = thinkEvaluation,
    ),
    selfAssessment = SelfAssessment(
        theoreticalKnowledge = selfTheoreticalKnowledge,
        practicalSkill = selfPracticalSkill,
        criticalThinking = selfCriticalThinking,
        patientCommunication = selfPatientCommunication,
        professionalEthics = selfProfessionalEthics,
        patientSafety = selfPatientSafety,
        timeManagement = selfTimeManagement,
        clinicalConfidence = selfClinicalConfidence,
    ),
    skillRecords = records.map { it.toDomain() },
    status = LogbookStatus.fromWire(status),
    version = version,
    baseVersion = baseVersion,
    clientUpdatedAt = clientUpdatedAt,
    serverUpdatedAt = serverUpdatedAt,
    pendingSync = pendingSync,
    syncError = syncError,
    history = history.map { it.toDomain() },
)

/** نسخه سبک برای فهرست‌ها (بدون رکورد مهارت و تاریخچه) */
fun LogbookEntity.toDomainLight(): Logbook = toDomain(records = emptyList(), history = emptyList())

/** مدل فرم → Entity هنگام ذخیره پیش‌نویس (وضعیت/نسخه دست‌نخورده می‌ماند) */
fun Logbook.toEntity(pendingSync: Boolean, clientUpdatedAt: String): LogbookEntity = LogbookEntity(
    id = id,
    sessionId = sessionId,
    groupId = groupId,
    date = date,
    sessionNumber = sessionNumber,
    hospitalName = hospitalName,
    departmentId = departmentId,
    supervisorUserId = supervisorUserId,
    startTime = startTime,
    endTime = endTime,
    attendance = attendance.wire,
    activitiesSummary = activitiesSummary,
    learnings = learnings,
    newSkills = newSkills,
    observedProblems = observedProblems,
    educationalChallenges = educationalChallenges,
    clinicalSituation = clinicalSituation,
    studyNeeds = studyNeeds,
    nextSessionPlan = nextSessionPlan,
    thinkSituation = clinicalThinking.situation,
    thinkMainProblem = clinicalThinking.mainProblem,
    thinkDataGathering = clinicalThinking.dataGathering,
    thinkPriorities = clinicalThinking.priorities,
    thinkNursingDiagnoses = clinicalThinking.nursingDiagnoses,
    thinkCareGoals = clinicalThinking.careGoals,
    thinkInterventions = clinicalThinking.interventions,
    thinkEvaluation = clinicalThinking.evaluation,
    selfTheoreticalKnowledge = selfAssessment.theoreticalKnowledge,
    selfPracticalSkill = selfAssessment.practicalSkill,
    selfCriticalThinking = selfAssessment.criticalThinking,
    selfPatientCommunication = selfAssessment.patientCommunication,
    selfProfessionalEthics = selfAssessment.professionalEthics,
    selfPatientSafety = selfAssessment.patientSafety,
    selfTimeManagement = selfAssessment.timeManagement,
    selfClinicalConfidence = selfAssessment.clinicalConfidence,
    status = status.wire,
    version = version,
    baseVersion = baseVersion,
    clientUpdatedAt = clientUpdatedAt,
    serverUpdatedAt = serverUpdatedAt,
    pendingSync = pendingSync,
    syncError = null,
)

fun StatusHistoryEntryDto.toEntity(logbookId: String): StatusHistoryEntity = StatusHistoryEntity(
    logbookId = logbookId,
    status = status,
    at = at,
    byName = by_name,
    comment = comment,
)

fun StatusHistoryEntity.toDomain(): StatusHistoryEntry = StatusHistoryEntry(
    status = LogbookStatus.fromWire(status),
    at = at,
    byName = byName,
    comment = comment,
)

fun ConflictBackupEntity.toDomain(): ConflictNotice = ConflictNotice(
    id = id,
    entityId = entityId,
    entity = entity,
    reason = reason,
    conflictAt = conflictAt,
)
