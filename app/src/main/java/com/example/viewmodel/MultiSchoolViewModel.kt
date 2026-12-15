package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MultiSchoolFileStore
import com.example.data.MultiSchoolRepository
import com.example.model.AdminCredentialVerifier
import com.example.model.AdminPanelTier
import com.example.model.AppBuildTarget
import com.example.model.AppBuildTargetKind
import com.example.model.AppRole
import com.example.model.AttendanceScanOutcome
import com.example.model.MultiSchoolUser
import com.example.model.RoleAssignmentItem
import com.example.model.SchoolAcademicBundle
import com.example.model.SchoolAttendanceRecord
import com.example.model.SchoolFileSummary
import com.example.model.SchoolNoticeRecord
import com.example.model.SchoolRecord
import com.example.model.SchoolStudentRecord
import com.example.model.SchoolTeacherRecord
import com.example.model.SchoolWorkspaceData
import com.example.util.QrCodeHelper
import com.example.util.SchoolDataExporter
import com.example.util.SimSmsHelper
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MultiSchoolUiState(
    val isResolvingUser: Boolean = false,
    val isBangla: Boolean = false,
    val isDarkTheme: Boolean = false,
    val registeredSchoolCount: Int = 1,
    val currentUser: MultiSchoolUser? = null,
    val schools: List<SchoolRecord> = emptyList(),
    val publicSchools: List<SchoolRecord> = emptyList(),
    val schoolFileSummaries: List<SchoolFileSummary> = emptyList(),
    val apkTargets: List<AppBuildTarget> = emptyList(),
    val lockedShortcutSchoolId: String? = null,
    val selectedSchoolId: String = "",
    val activeSchool: SchoolRecord? = null,
    val activeWorkspace: SchoolWorkspaceData? = null,
    val workspaceVersion: Long = 0L,
    val teachers: List<SchoolTeacherRecord> = emptyList(),
    val students: List<SchoolStudentRecord> = emptyList(),
    val attendanceRecords: List<SchoolAttendanceRecord> = emptyList(),
    val notices: List<SchoolNoticeRecord> = emptyList(),
    val roleAssignments: List<RoleAssignmentItem> = emptyList(),
    val lastScanOutcome: AttendanceScanOutcome? = null,
    val isProcessingAction: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val panelOverrideRole: AppRole? = null,
    val activePanelTier: AdminPanelTier? = null,
    val verifiedPanelUserId: String? = null,
    val panelAuthError: String? = null
) {
    val firebaseRole: AppRole get() = currentUser?.role ?: AppRole.USER
    val role: AppRole get() = panelOverrideRole ?: firebaseRole
    val isMasterAdmin: Boolean get() = role == AppRole.MASTER_ADMIN
    val isPorichalok: Boolean get() = role == AppRole.PORICHALOK
    val isTeacherAdmin: Boolean get() = role == AppRole.TEACHER_ADMIN
    val isGeneralUser: Boolean get() = role == AppRole.USER
    val isActiveAccount: Boolean get() = currentUser?.isActive ?: true
    val canUserSelectSchool: Boolean
        get() = currentUser == null || role == AppRole.USER || role == AppRole.MASTER_ADMIN
}

class MultiSchoolViewModel(
    private val fileStore: MultiSchoolFileStore,
    private val repository: MultiSchoolRepository? = null,
    private val firebaseUser: FirebaseUser? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MultiSchoolUiState(
            isResolvingUser = fileStore.isCloudBacked,
            registeredSchoolCount = if (fileStore.isCloudBacked) 0 else fileStore.getSchoolCount(),
            publicSchools = if (fileStore.isCloudBacked) emptyList() else fileStore.listActivePublicSchools(),
            apkTargets = if (fileStore.isCloudBacked) emptyList() else fileStore.listAppBuildTargets(null)
        )
    )
    val uiState: StateFlow<MultiSchoolUiState> = _uiState.asStateFlow()

    init {
        if (fileStore.isCloudBacked) {
            observeCloudUpdates()
            hydrateCloudWorkspace()
        } else {
            loadDefaultPublicSchoolWorkspace()
        }
    }

    fun ensureCloudSessionActive() {
        if (fileStore.isCloudBacked && !fileStore.isCloudSyncAttached() && !_uiState.value.isResolvingUser) {
            hydrateCloudWorkspace()
        }
    }

    fun pauseCloudSync() {
        fileStore.pauseCloudSync()
    }

    fun retryCloudHydration() {
        if (fileStore.isCloudBacked) {
            hydrateCloudWorkspace()
        } else {
            loadDefaultPublicSchoolWorkspace(preferredSchoolId = _uiState.value.selectedSchoolId)
        }
    }

    private fun hydrateCloudWorkspace() {
        viewModelScope.launch {
            _uiState.update { it.copy(isResolvingUser = true, errorMessage = null) }
            val hydrateResult = fileStore.hydrateFromCloud()
            val user = firebaseUser
            if (user != null && repository != null) {
                runCatching { repository.ensureUserAndResolveRole(user) }
            }
            hydrateResult.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isResolvingUser = false,
                        errorMessage = err.localizedMessage ?: "Failed to load data from Firebase."
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isResolvingUser = false) }
            val session = _uiState.value.currentUser
            if (session != null && session.role != AppRole.USER) {
                reloadSessionWorkspace(session, preferredSchoolId = _uiState.value.selectedSchoolId)
            } else {
                loadDefaultPublicSchoolWorkspace(preferredSchoolId = _uiState.value.selectedSchoolId)
            }
        }
    }

    private fun observeCloudUpdates() {
        viewModelScope.launch {
            fileStore.cloudSyncRevision.collect {
                val state = _uiState.value
                val session = state.currentUser
                if (session != null && session.role != AppRole.USER) {
                    reloadSessionWorkspace(session, preferredSchoolId = state.selectedSchoolId)
                } else {
                    loadDefaultPublicSchoolWorkspace(preferredSchoolId = state.selectedSchoolId)
                }
            }
        }
        viewModelScope.launch {
            fileStore.cloudSyncError.collect { syncErr ->
                if (!syncErr.isNullOrBlank()) {
                    _uiState.update { it.copy(errorMessage = syncErr) }
                }
            }
        }
    }

    fun toggleLanguage() {
        _uiState.update { it.copy(isBangla = !it.isBangla) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun clearMessages() {
        fileStore.clearCloudSyncError()
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    fun clearPanelAuthError() {
        _uiState.update { it.copy(panelAuthError = null) }
    }

    fun refreshUserRole() {
        val session = _uiState.value.currentUser ?: run {
            _uiState.update { it.copy(registeredSchoolCount = fileStore.getSchoolCount()) }
            return
        }
        reloadSessionWorkspace(session, preferredSchoolId = _uiState.value.selectedSchoolId)
    }

    fun authenticateAdminPanel(
        tier: AdminPanelTier,
        userIdInput: String,
        passwordInput: String
    ): Result<MultiSchoolUser> {
        val state = _uiState.value
        val result = fileStore.authenticate(
            userIdInput = userIdInput,
            passwordInput = passwordInput,
            requestedTier = tier,
            isBangla = state.isBangla
        )
        return result.fold(
            onSuccess = { authenticatedUser ->
                val isMasterSwitchingPanelPreview = authenticatedUser.role == AppRole.MASTER_ADMIN &&
                    tier.appRole != AppRole.MASTER_ADMIN
                val nextOverride = if (isMasterSwitchingPanelPreview) tier.appRole else null
                _uiState.update {
                    it.copy(
                        currentUser = authenticatedUser,
                        panelOverrideRole = nextOverride,
                        activePanelTier = tier,
                        verifiedPanelUserId = authenticatedUser.userId,
                        panelAuthError = null,
                        lastScanOutcome = null,
                        statusMessage = if (state.isBangla) {
                            "লগইন সফল: ${tier.titleBn} (${authenticatedUser.userId})"
                        } else {
                            "Signed in: ${tier.titleEn} (${authenticatedUser.userId})"
                        }
                    )
                }
                reloadSessionWorkspace(
                    session = authenticatedUser,
                    preferredSchoolId = if (authenticatedUser.role == AppRole.MASTER_ADMIN) {
                        state.selectedSchoolId
                    } else {
                        authenticatedUser.schoolId
                    }
                )
                Result.success(authenticatedUser)
            },
            onFailure = { err ->
                _uiState.update { it.copy(panelAuthError = err.message) }
                Result.failure(err)
            }
        )
    }

    fun resetPanelOverride() {
        val state = _uiState.value
        val user = state.currentUser ?: return
        _uiState.update {
            it.copy(
                panelOverrideRole = null,
                activePanelTier = AdminPanelTier.entries.firstOrNull { t -> t.appRole == user.role },
                panelAuthError = null,
                statusMessage = if (state.isBangla) {
                    "মূল রোলে ফিরে এসেছে: ${user.role.labelBn}"
                } else {
                    "Returned to primary role: ${user.role.labelEn}"
                }
            )
        }
        reloadSessionWorkspace(user, preferredSchoolId = state.selectedSchoolId)
    }

    fun signOutRoleSession() {
        val publicList = fileStore.listActivePublicSchools()
        val prevSelected = _uiState.value.selectedSchoolId
        val lockedId = _uiState.value.lockedShortcutSchoolId
        _uiState.update {
            MultiSchoolUiState(
                isBangla = it.isBangla,
                isDarkTheme = it.isDarkTheme,
                registeredSchoolCount = fileStore.getSchoolCount(),
                publicSchools = publicList,
                apkTargets = fileStore.listAppBuildTargets(null),
                lockedShortcutSchoolId = lockedId,
                workspaceVersion = it.workspaceVersion + 1L
            )
        }
        val targetId = lockedId?.takeIf { id -> publicList.any { it.schoolId == id } }
            ?: publicList.firstOrNull { it.schoolId == prevSelected }?.schoolId
            ?: publicList.firstOrNull()?.schoolId
        if (!targetId.isNullOrBlank()) {
            selectSchoolAsPublicUser(targetId, enterUserDashboard = false)
        }
    }

    fun applyLaunchedSchoolIntent(schoolId: String, singleSchoolLock: Boolean) {
        val cleanId = schoolId.trim()
        if (cleanId.isBlank()) {
            _uiState.update { it.copy(lockedShortcutSchoolId = null) }
            return
        }
        val state = _uiState.value
        if (state.currentUser != null && (state.role == AppRole.PORICHALOK || state.role == AppRole.TEACHER_ADMIN)) {
            if (state.currentUser.schoolId == cleanId) {
                _uiState.update { it.copy(lockedShortcutSchoolId = if (singleSchoolLock) cleanId else null) }
            }
            return
        }
        if (state.isMasterAdmin && state.currentUser != null) {
            _uiState.update { it.copy(lockedShortcutSchoolId = null) }
            selectSchoolAsMasterAdmin(cleanId)
            return
        }
        _uiState.update { it.copy(lockedShortcutSchoolId = if (singleSchoolLock) cleanId else null) }
        selectSchoolAsPublicUser(cleanId, enterUserDashboard = true)
    }

    private fun loadDefaultPublicSchoolWorkspace(preferredSchoolId: String = "") {
        val publicList = fileStore.listActivePublicSchools()
        val targets = fileStore.listAppBuildTargets(null)
        val targetId = publicList.firstOrNull { it.schoolId == preferredSchoolId }?.schoolId
            ?: publicList.firstOrNull()?.schoolId
        if (targetId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    registeredSchoolCount = fileStore.getSchoolCount(),
                    publicSchools = publicList,
                    apkTargets = targets
                )
            }
            return
        }
        fileStore.loadPublicSchoolWorkspace(targetId).onSuccess { ws ->
            _uiState.update {
                it.copy(
                    registeredSchoolCount = fileStore.getSchoolCount(),
                    publicSchools = publicList,
                    schools = publicList,
                    apkTargets = targets,
                    selectedSchoolId = ws.school.schoolId,
                    activeSchool = ws.school,
                    activeWorkspace = ws,
                    workspaceVersion = it.workspaceVersion + 1L,
                    teachers = ws.teachers.sortedBy { t -> t.panelNumber },
                    students = emptyList(),
                    attendanceRecords = emptyList(),
                    notices = ws.notices
                )
            }
        }
    }

    fun selectSchoolAsPublicUser(
        schoolId: String,
        enterUserDashboard: Boolean = false
    ): Result<SchoolRecord> {
        val state = _uiState.value
        val existingUser = state.currentUser
        if (existingUser != null && (state.role == AppRole.PORICHALOK || state.role == AppRole.TEACHER_ADMIN)) {
            val msg = if (state.isBangla) {
                "অ্যাক্সেস অস্বীকৃত: শিক্ষক ও পরিচালক শুধু নিজের নির্ধারিত স্কুলেই সীমাবদ্ধ।"
            } else {
                "Access Denied: Porichalok & Teacher accounts are strictly locked to their assigned school."
            }
            _uiState.update { it.copy(errorMessage = msg) }
            return Result.failure(SecurityException(msg))
        }

        val publicList = fileStore.listActivePublicSchools()
        return fileStore.loadPublicSchoolWorkspace(schoolId).fold(
            onSuccess = { ws ->
                val keepAsUserSession = enterUserDashboard || existingUser?.role == AppRole.USER
                val nextUser = if (keepAsUserSession) {
                    MultiSchoolUser(
                        userId = "user_${ws.school.schoolId}",
                        name = if (state.isBangla) "শিক্ষার্থী ও অভিভাবক" else "Student & Guardian",
                        emailOrPhone = "EIIN: ${ws.school.schoolCode}",
                        role = AppRole.USER,
                        schoolId = ws.school.schoolId,
                        schoolName = ws.school.schoolName,
                        createdBy = "SCHOOL_SELECTOR",
                        isActive = true
                    )
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        registeredSchoolCount = fileStore.getSchoolCount(),
                        publicSchools = publicList,
                        schools = publicList,
                        apkTargets = fileStore.listAppBuildTargets(nextUser),
                        currentUser = nextUser,
                        panelOverrideRole = null,
                        activePanelTier = null,
                        verifiedPanelUserId = null,
                        panelAuthError = null,
                        selectedSchoolId = ws.school.schoolId,
                        activeSchool = ws.school,
                        activeWorkspace = ws,
                        workspaceVersion = it.workspaceVersion + 1L,
                        teachers = ws.teachers.sortedBy { t -> t.panelNumber },
                        students = emptyList(),
                        attendanceRecords = emptyList(),
                        notices = ws.notices,
                        lastScanOutcome = null,
                        statusMessage = if (keepAsUserSession) {
                            if (state.isBangla) {
                                "নির্বাচিত স্কুল: ${ws.school.schoolName}"
                            } else {
                                "Selected school: ${ws.school.schoolName}"
                            }
                        } else {
                            null
                        }
                    )
                }
                Result.success(ws.school)
            },
            onFailure = { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
                Result.failure(err)
            }
        )
    }

    private fun reloadSessionWorkspace(
        session: MultiSchoolUser,
        preferredSchoolId: String = ""
    ) {
        val visibleSchools = fileStore.listVisibleSchools(session)
        val publicList = fileStore.listActivePublicSchools()
        val summaries = fileStore.listSchoolFileSummaries(session)
        val targets = fileStore.listAppBuildTargets(session)
        val targetSchoolId = when (session.role) {
            AppRole.MASTER_ADMIN -> when {
                preferredSchoolId.isNotBlank() && visibleSchools.any { it.schoolId == preferredSchoolId } -> preferredSchoolId
                visibleSchools.isNotEmpty() -> visibleSchools.first().schoolId
                else -> ""
            }
            else -> session.schoolId
        }

        if (targetSchoolId.isBlank() || targetSchoolId == "ALL") {
            _uiState.update {
                it.copy(
                    registeredSchoolCount = fileStore.getSchoolCount(),
                    schools = visibleSchools,
                    publicSchools = publicList,
                    schoolFileSummaries = summaries,
                    apkTargets = targets,
                    selectedSchoolId = "",
                    activeSchool = null,
                    activeWorkspace = null,
                    workspaceVersion = it.workspaceVersion + 1L,
                    teachers = emptyList(),
                    students = emptyList(),
                    attendanceRecords = emptyList(),
                    notices = emptyList()
                )
            }
            return
        }

        fileStore.loadSchoolWorkspace(session, targetSchoolId)
            .onSuccess { ws ->
                val effectiveRole = _uiState.value.role
                val filteredNotices = if (effectiveRole == AppRole.USER) {
                    ws.notices.filter { it.published }
                } else {
                    ws.notices
                }
                _uiState.update {
                    it.copy(
                        registeredSchoolCount = fileStore.getSchoolCount(),
                        schools = visibleSchools,
                        publicSchools = publicList,
                        schoolFileSummaries = summaries,
                        apkTargets = targets,
                        selectedSchoolId = ws.school.schoolId,
                        activeSchool = ws.school,
                        activeWorkspace = ws,
                        workspaceVersion = it.workspaceVersion + 1L,
                        teachers = ws.teachers.sortedBy { t -> t.panelNumber },
                        students = ws.students.sortedBy { s -> s.roll },
                        attendanceRecords = ws.attendanceRecords,
                        notices = filteredNotices
                    )
                }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(
                        registeredSchoolCount = fileStore.getSchoolCount(),
                        schools = visibleSchools,
                        publicSchools = publicList,
                        schoolFileSummaries = summaries,
                        apkTargets = targets,
                        errorMessage = err.localizedMessage
                    )
                }
            }
    }

    fun persistActiveSchoolAcademicBundle(schoolId: String, bundle: SchoolAcademicBundle) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        if (state.role == AppRole.USER) return
        if (schoolId.isBlank() || schoolId != state.selectedSchoolId) return
        fileStore.saveSchoolAcademicBundle(session, schoolId, bundle)
            .onSuccess { updatedWs ->
                val visible = fileStore.listVisibleSchools(session)
                val publicList = fileStore.listActivePublicSchools()
                _uiState.update {
                    if (it.selectedSchoolId == updatedWs.school.schoolId) {
                        it.copy(
                            schools = visible,
                            publicSchools = publicList,
                            activeSchool = updatedWs.school,
                            activeWorkspace = updatedWs,
                            apkTargets = fileStore.listAppBuildTargets(session)
                        )
                    } else {
                        it
                    }
                }
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    fun selectSchoolAsMasterAdmin(schoolId: String) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        if (state.role != AppRole.MASTER_ADMIN) {
            _uiState.update {
                it.copy(errorMessage = "Access Denied: Only Master Admin can switch between schools.")
            }
            return
        }
        _uiState.update { it.copy(selectedSchoolId = schoolId, lastScanOutcome = null) }
        reloadSessionWorkspace(session, preferredSchoolId = schoolId)
    }

    // ---- Master Admin Controls ----

    fun createSchool(
        schoolName: String,
        schoolCode: String,
        address: String,
        directorName: String = "",
        directorUserId: String = "",
        directorPassword: String = "",
        directorPhone: String = "",
        supportedClasses: List<String> = emptyList(),
        logoUri: String = "",
        bannerUri: String = ""
    ) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        if (session.role != AppRole.MASTER_ADMIN) {
            _uiState.update { it.copy(errorMessage = "Only Master Admin can add new schools.") }
            return
        }
        fileStore.createSchool(
            session = session,
            schoolName = schoolName,
            schoolCode = schoolCode,
            address = address,
            directorName = directorName,
            directorUserId = directorUserId,
            directorPassword = directorPassword,
            directorPhone = directorPhone,
            supportedClasses = supportedClasses,
            logoUri = logoUri,
            bannerUri = bannerUri
        ).onSuccess { created ->
            _uiState.update {
                it.copy(
                    statusMessage = if (state.isBangla) {
                        "নতুন স্কুল ও আলাদা ফাইল + APK টার্গেট তৈরি হয়েছে: ${created.schoolName}"
                    } else {
                        "Created school, isolated file & APK target: ${created.schoolName}"
                    }
                )
            }
            reloadSessionWorkspace(session, preferredSchoolId = created.schoolId)
        }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage) }
        }
    }

    fun toggleSchoolActive(school: SchoolRecord) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        if (state.role != AppRole.MASTER_ADMIN) return
        fileStore.setSchoolActive(session, school.schoolId, !school.isActive)
            .onSuccess { updated ->
                _uiState.update {
                    it.copy(statusMessage = "${updated.schoolName}: ${if (updated.isActive) "Active" else "Paused"}")
                }
                reloadSessionWorkspace(session, preferredSchoolId = updated.schoolId)
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    fun deleteSchool(school: SchoolRecord) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        if (state.role != AppRole.MASTER_ADMIN) return
        fileStore.deleteSchool(session, school.schoolId)
            .onSuccess {
                _uiState.update {
                    it.copy(statusMessage = "Deleted school & isolated file: ${school.schoolName}")
                }
                reloadSessionWorkspace(session, preferredSchoolId = "")
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    fun assignPorichalokToActiveSchool(
        name: String,
        userId: String,
        password: String,
        phone: String
    ) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        fileStore.assignPorichalok(
            session = session,
            schoolId = school.schoolId,
            name = name,
            userId = userId,
            password = password,
            phone = phone
        ).onSuccess { updated ->
            _uiState.update {
                it.copy(
                    statusMessage = if (state.isBangla) {
                        "${updated.schoolName}-এ পরিচালক (${updated.directorUserId}) যুক্ত হয়েছে"
                    } else {
                        "Assigned Porichalok '${updated.directorUserId}' to ${updated.schoolName}"
                    }
                )
            }
            reloadSessionWorkspace(session, preferredSchoolId = updated.schoolId)
        }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage) }
        }
    }

    // ---- Porichalok & Master Admin: 1–20+ Teacher Panels per School ----

    fun saveSchoolTeacher(
        existingTeacher: SchoolTeacherRecord?,
        name: String,
        teacherUserId: String,
        teacherPassword: String,
        subject: String,
        phone: String,
        qualification: String
    ) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        if (!(state.isMasterAdmin || state.isPorichalok)) {
            _uiState.update { it.copy(errorMessage = "Only Porichalok or Master Admin can manage Teacher Panels.") }
            return
        }
        fileStore.upsertSchoolTeacher(
            session = session,
            schoolId = school.schoolId,
            existingTeacherId = existingTeacher?.id,
            name = name,
            teacherUserId = teacherUserId,
            teacherPassword = teacherPassword,
            subject = subject,
            phone = phone,
            qualification = qualification,
            isActive = existingTeacher?.isActive ?: true
        ).onSuccess { saved ->
            _uiState.update {
                it.copy(
                    statusMessage = if (state.isBangla) {
                        "শিক্ষক প্যানেল সংরক্ষিত: ${saved.name} (${saved.userId})"
                    } else {
                        "Saved Teacher Panel #${saved.panelNumber}: ${saved.name} (${saved.userId})"
                    }
                )
            }
            reloadSessionWorkspace(session, preferredSchoolId = school.schoolId)
        }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage) }
        }
    }

    fun toggleTeacherActive(teacher: SchoolTeacherRecord) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        if (!(state.isMasterAdmin || state.isPorichalok)) return
        fileStore.toggleTeacherActive(session, school.schoolId, teacher.id, !teacher.isActive)
            .onSuccess { updated ->
                _uiState.update {
                    it.copy(statusMessage = "${updated.name} (${updated.userId}) is now ${if (updated.isActive) "Active" else "Paused"}")
                }
                reloadSessionWorkspace(session, preferredSchoolId = school.schoolId)
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    fun deleteSchoolTeacher(teacher: SchoolTeacherRecord) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        if (!(state.isMasterAdmin || state.isPorichalok)) return
        fileStore.deleteTeacher(session, school.schoolId, teacher.id)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "Removed teacher panel ${teacher.name}") }
                reloadSessionWorkspace(session, preferredSchoolId = school.schoolId)
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    // ---- Staff: Student Directory Management ----

    fun saveStudent(
        existingStudent: SchoolStudentRecord?,
        name: String,
        roll: String,
        className: String,
        section: String,
        idCardCode: String,
        parentPhone: String,
        guardianName: String,
        bloodGroup: String
    ) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        if (!(state.isMasterAdmin || state.isPorichalok || state.isTeacherAdmin)) return

        val record = SchoolStudentRecord(
            id = existingStudent?.id.orEmpty(),
            schoolId = school.schoolId,
            name = name,
            roll = roll,
            className = className,
            section = section,
            idCardCode = idCardCode,
            parentPhone = parentPhone,
            guardianName = guardianName,
            bloodGroup = bloodGroup,
            isActive = existingStudent?.isActive ?: true
        )
        fileStore.upsertSchoolStudent(session, school.schoolId, record)
            .onSuccess { saved ->
                _uiState.update { it.copy(statusMessage = "Saved student ${saved.name} (${saved.idCardCode})") }
                reloadSessionWorkspace(session, preferredSchoolId = school.schoolId)
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    fun deleteStudent(student: SchoolStudentRecord) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        if (!(state.isMasterAdmin || state.isPorichalok)) return
        fileStore.deleteSchoolStudent(session, school.schoolId, student.id)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "Deleted student ${student.name}") }
                reloadSessionWorkspace(session, preferredSchoolId = school.schoolId)
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    // ---- Camera ID Card Scan + Automatic SIM SMS ----

    fun processScannedIdCard(
        context: Context,
        rawCode: String,
        attendanceStatus: String = "Present"
    ) {
        val state = _uiState.value
        val school = state.activeSchool
        val actor = state.currentUser
        if (school == null || actor == null) {
            _uiState.update { it.copy(errorMessage = "Sign into a school role panel first.") }
            return
        }
        if (!(state.isMasterAdmin || state.isPorichalok || state.isTeacherAdmin)) {
            _uiState.update { it.copy(errorMessage = "Only Teacher Panel, Porichalok, or Master Admin can mark attendance.") }
            return
        }

        val parsed = QrCodeHelper.decodeStudentQrPayload(rawCode)
        val probe = (parsed?.studentId ?: rawCode).trim()
        if (probe.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Empty ID card code scanned.") }
            return
        }

        val matchedStudent = state.students.firstOrNull { st ->
            st.isActive && (
                st.idCardCode.equals(probe, ignoreCase = true) ||
                    st.id.equals(probe, ignoreCase = true) ||
                    st.roll.equals(probe, ignoreCase = true) ||
                    (parsed != null && parsed.roll.isNotBlank() &&
                        st.roll.equals(parsed.roll, ignoreCase = true) &&
                        (parsed.className.isBlank() || st.className.equals(parsed.className, ignoreCase = true)))
                )
        }

        if (matchedStudent == null) {
            _uiState.update {
                it.copy(errorMessage = "No active student found in ${school.schoolName} for ID: $probe")
            }
            return
        }

        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val currentTime = SimpleDateFormat("hh:mm a", Locale.US).format(Date())

        val existingToday = state.attendanceRecords.firstOrNull {
            it.date == todayDate && it.studentId == matchedStudent.id
        }
        if (existingToday != null) {
            _uiState.update {
                it.copy(
                    lastScanOutcome = AttendanceScanOutcome(
                        student = matchedStudent,
                        attendanceRecord = existingToday,
                        isDuplicateToday = true,
                        smsAttempted = false,
                        smsSent = existingToday.smsSent,
                        smsStatusNote = "Already scanned today (${existingToday.time})"
                    ),
                    statusMessage = "${matchedStudent.name} already marked ${existingToday.status} today"
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingAction = true, errorMessage = null) }
            fileStore.createAttendanceRecord(
                session = actor,
                schoolId = school.schoolId,
                student = matchedStudent,
                date = todayDate,
                time = currentTime,
                status = attendanceStatus
            ).onSuccess { createdRecord ->
                val smsResult = SimSmsHelper.sendAttendanceSms(
                    context = context,
                    rawPhone = matchedStudent.parentPhone,
                    schoolName = school.schoolName,
                    studentName = matchedStudent.name,
                    roll = matchedStudent.roll,
                    className = matchedStudent.className,
                    status = createdRecord.status,
                    date = createdRecord.date,
                    time = createdRecord.time
                )
                fileStore.updateAttendanceSmsStatus(
                    session = actor,
                    schoolId = school.schoolId,
                    recordId = createdRecord.id,
                    smsSent = smsResult.smsSent,
                    statusNote = smsResult.statusNote
                )
                val updatedRecord = createdRecord.copy(
                    smsSent = smsResult.smsSent,
                    smsStatusNote = smsResult.statusNote
                )
                _uiState.update {
                    it.copy(
                        isProcessingAction = false,
                        lastScanOutcome = AttendanceScanOutcome(
                            student = matchedStudent,
                            attendanceRecord = updatedRecord,
                            isDuplicateToday = false,
                            smsAttempted = true,
                            smsSent = smsResult.smsSent,
                            smsStatusNote = smsResult.statusNote
                        ),
                        statusMessage = if (smsResult.smsSent) {
                            "${matchedStudent.name} marked ${createdRecord.status} & SIM SMS sent"
                        } else {
                            "${matchedStudent.name} marked ${createdRecord.status} (${smsResult.statusNote})"
                        }
                    )
                }
                reloadSessionWorkspace(actor, preferredSchoolId = school.schoolId)
            }.onFailure { err ->
                _uiState.update { it.copy(isProcessingAction = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    fun retrySimSmsForAttendance(context: Context, record: SchoolAttendanceRecord) {
        val state = _uiState.value
        val actor = state.currentUser ?: return
        val school = state.activeSchool ?: return
        viewModelScope.launch {
            val smsResult = SimSmsHelper.sendAttendanceSms(
                context = context,
                rawPhone = record.parentPhone,
                schoolName = school.schoolName,
                studentName = record.studentName,
                roll = record.roll,
                className = record.className,
                status = record.status,
                date = record.date,
                time = record.time
            )
            fileStore.updateAttendanceSmsStatus(
                session = actor,
                schoolId = school.schoolId,
                recordId = record.id,
                smsSent = smsResult.smsSent,
                statusNote = smsResult.statusNote
            )
            _uiState.update { it.copy(statusMessage = smsResult.statusNote) }
            reloadSessionWorkspace(actor, preferredSchoolId = school.schoolId)
        }
    }

    // ---- Notices ----

    fun saveNotice(title: String, body: String, category: String, urgent: Boolean, published: Boolean = true) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        if (!(state.isMasterAdmin || state.isPorichalok || state.isTeacherAdmin)) return
        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fileStore.upsertSchoolNotice(
            session = session,
            schoolId = school.schoolId,
            notice = SchoolNoticeRecord(
                schoolId = school.schoolId,
                title = title,
                body = body,
                category = category,
                dateLabel = todayDate,
                urgent = urgent,
                published = published
            )
        ).onSuccess {
            _uiState.update { it.copy(statusMessage = "Notice published to ${school.schoolName}") }
            reloadSessionWorkspace(session, preferredSchoolId = school.schoolId)
        }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage) }
        }
    }

    fun deleteNotice(notice: SchoolNoticeRecord) {
        val state = _uiState.value
        val session = state.currentUser ?: return
        val school = state.activeSchool ?: return
        if (!(state.isMasterAdmin || state.isPorichalok)) return
        fileStore.deleteSchoolNotice(session, school.schoolId, notice.id)
            .onSuccess {
                _uiState.update { it.copy(statusMessage = "Notice deleted") }
                reloadSessionWorkspace(session, preferredSchoolId = school.schoolId)
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage) }
            }
    }

    // ---- Isolated Per-School Export ----

    fun buildSelectedSchoolJsonExport(): Pair<String, String>? {
        val state = _uiState.value
        val school = state.activeSchool ?: return null
        val json = SchoolDataExporter.buildSchoolJson(
            school = school,
            teachers = state.teachers,
            students = state.students,
            attendance = state.attendanceRecords
        )
        val fileName = "${SchoolDataExporter.safeFileStem(school.schoolName)}_data.json"
        return fileName to json
    }

    fun buildSelectedSchoolCsvExport(): Pair<String, String>? {
        val state = _uiState.value
        val school = state.activeSchool ?: return null
        val csv = SchoolDataExporter.buildSchoolCsv(
            school = school,
            students = state.students,
            attendance = state.attendanceRecords
        )
        val fileName = "${SchoolDataExporter.safeFileStem(school.schoolName)}_data.csv"
        return fileName to csv
    }

    fun buildTargetFileExport(target: AppBuildTarget): Pair<String, String>? {
        val state = _uiState.value
        val session = state.currentUser ?: return null
        return when (target.kind) {
            AppBuildTargetKind.PLATFORM_HUB -> {
                val rawHub = fileStore.readRawHubFile(session).getOrElse { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage) }
                    return null
                }
                MultiSchoolFileStore.HUB_FILE_PATH to rawHub
            }
            AppBuildTargetKind.SCHOOL_STANDALONE -> {
                val rawSchool = fileStore.readRawSchoolFile(session, target.schoolId).getOrElse { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage) }
                    return null
                }
                val fileName = "${SchoolDataExporter.safeFileStem(target.displayName)}_${target.schoolId}.json"
                fileName to rawSchool
            }
        }
    }

    fun buildTargetGradleConfigExport(target: AppBuildTarget): Pair<String, String>? {
        val state = _uiState.value
        val session = state.currentUser
        if (target.kind == AppBuildTargetKind.PLATFORM_HUB) {
            if (session == null || state.role != AppRole.MASTER_ADMIN) return null
            return SchoolDataExporter.buildStandaloneApkBuildConfig(target, school = null, workspace = null)
        }
        val school = state.schools.firstOrNull { it.schoolId == target.schoolId }
            ?: state.publicSchools.firstOrNull { it.schoolId == target.schoolId }
            ?: state.activeSchool?.takeIf { it.schoolId == target.schoolId }
        val ws = if (session != null && (state.role == AppRole.MASTER_ADMIN || state.role == AppRole.PORICHALOK || state.role == AppRole.TEACHER_ADMIN)) {
            fileStore.loadSchoolWorkspace(session, target.schoolId).getOrNull()
        } else {
            fileStore.loadPublicSchoolWorkspace(target.schoolId).getOrNull()
        }
        return SchoolDataExporter.buildStandaloneApkBuildConfig(target, school, ws)
    }

    override fun onCleared() {
        super.onCleared()
        fileStore.close()
    }
}
