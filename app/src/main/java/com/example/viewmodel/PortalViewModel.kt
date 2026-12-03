package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudSchoolConfigDto
import com.example.data.FirestoreSyncRepository
import com.example.data.PasswordHasher
import com.example.data.SavedPortalRecordDto
import com.example.data.SchoolConfigStore
import com.example.data.SchoolRepoAcademicSnapshot
import com.example.data.SchoolRepository
import com.example.data.SchoolWhiteLabelSnapshot
import com.example.model.*
import com.example.ui.theme.*
import com.example.util.QrCodeHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AcademicSubTab(val labelBn: String, val labelEn: String) {
    ROUTINE("পরীক্ষার রুটিন", "Exam Routine"),
    SYLLABUS("সিলেবাস", "Syllabus"),
    RESULT("ফলাফল", "Results"),
    ATTENDANCE("উপস্থিতি ও QR", "Attendance & QR"),
    CALENDAR("ক্যালেন্ডার", "Calendar")
}

data class PortalUiState(
    val language: Language = Language.BN,
    val isDarkTheme: Boolean = false,
    val isAppUnlocked: Boolean = false,
    val isControlMode: Boolean = false,
    val portalMode: PortalMode = PortalMode.STUDENT,
    val selectedTab: BottomTab = BottomTab.HOME,
    val selectedAcademicSubTab: AcademicSubTab = AcademicSubTab.ROUTINE,
    val activeModal: ActiveModal = ActiveModal.NONE,
    val currentUser: UserAccount? = null,
    val googleUserEmail: String? = null,
    val cloudSavedRecords: List<SavedPortalRecordDto> = emptyList(),
    val cloudErrorMessage: String? = null,
    val authErrorMessage: String? = null,
    val schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
    val heroInfo: HeroBannerInfo = HeroBannerInfo(),
    val stats: SchoolStats = SchoolStats(),
    val studentProfile: StudentProfileInfo = StudentProfileInfo(),
    val principalInfo: PrincipalInfo = PrincipalInfo(),
    val contactInfo: ContactInfo = ContactInfo(),
    val notifications: List<NotificationEntry> = defaultNotifications(),
    val notices: List<NoticeItem> = defaultNotices(),
    val teachers: List<TeacherItem> = emptyList(),
    val studentsDirectory: List<StudentDirectoryItem> = emptyList(),
    val bloodDonors: List<BloodDonorItem> = defaultBloodDonors(),
    val bloodRequests: List<BloodRequestItem> = emptyList(),
    val examRoutines: List<ExamRoutineItem> = emptyList(),
    val syllabi: List<SyllabusItem> = emptyList(),
    val studentResults: List<StudentResultItem> = emptyList(),
    val admitCards: List<AdmitCardItem> = emptyList(),
    val securityRequests: List<SecurityRequest> = emptyList(),
    val managedAccounts: List<UserAccount> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val academicEvents: List<AcademicEventItem> = defaultAcademicEvents(),
    val feeRecords: List<FeeRecordItem> = emptyList(),
    val libraryBooks: List<LibraryBookItem> = defaultLibraryBooks(),
    val clubs: List<ClubItem> = defaultClubs(),
    val searchQuery: String = "",
    val selectedClassFilter: String = "Class 10",
    val selectedSyllabusSubjectFilter: String = "ALL",
    val selectedResultClassFilter: String = "ALL",
    val selectedAdmitClassFilter: String = "ALL",
    val admitCardSearchQuery: String = "",
    val selectedStudentDirClassFilter: String = "ALL",
    val studentSearchQuery: String = "",
    val selectedNoticeFilter: String = "ALL",
    val selectedTeacherDept: String = "ALL",
    val selectedBloodGroupFilter: String = "ALL",
    val bloodDonorAreaQuery: String = "",
    val lastResultLookup: ResultLookupOutcome? = null,
    val portalCategory: PortalCategory = PortalCategory.RESULT,
    val portalSubCategory: String? = "1st Term",
    val portalClass: String = "Class 9",
    val portalGroup: String? = "Science",
    val portalRollInput: String = "",
    val portalSearchError: String? = null,
    val portalPreview: PortalPreviewRecord? = null,
    val feePortalClass: String = "Class 9",
    val feePortalGroup: String? = "Science",
    val feeRollOrNameInput: String = "",
    val feeSelectedIds: Set<String> = setOf("fee_monthly"),
    val selectedPaymentMethod: MobilePaymentMethod = MobilePaymentMethod.BKASH,
    val feePaymentReceipts: List<FeePaymentReceipt> = emptyList(),
    val latestFeeReceipt: FeePaymentReceipt? = null,
    val feePaymentError: String? = null,
    val admissionTrackingRecords: List<AdmissionTrackingRecord> = defaultAdmissionTrackingRecords(),
    val qrAttendanceDateIso: String = defaultTodayDateIso(),
    val qrAttendanceClassFilter: String = "ALL",
    val attendanceScanRecords: List<AttendanceScanRecord> = emptyList(),
    val lastQrScanBanner: QrScanResultBanner? = null,
    val smsGatewayConfig: SmsGatewayConfig = SmsGatewayConfig(),
    val smsDispatchLogs: List<SmsDispatchLog> = emptyList(),
    val isDispatchingSms: Boolean = false,
    val lastSubmittedMessage: String? = null
) {
    val unreadCount: Int get() = notifications.count { it.isUnread }
    val isBangla: Boolean get() = language == Language.BN
    val isLoggedIn: Boolean get() = currentUser != null
    val isMasterAdmin: Boolean get() = currentUser?.role == UserRole.MASTER_ADMIN
    val isDirector: Boolean get() = currentUser?.role == UserRole.DIRECTOR
    val isTeacher: Boolean get() = currentUser?.role == UserRole.TEACHER
    val isStudent: Boolean get() = currentUser?.role == UserRole.STUDENT
    val isStaffOrAdmin: Boolean
        get() = currentUser?.role in listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER)

    val canEditWebsiteAndFinancials: Boolean
        get() = currentUser?.role in listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR)

    val canManageTeachers: Boolean
        get() = currentUser?.role in listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR)

    val canManageStudents: Boolean
        get() = currentUser?.role in listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER)

    val canManageRoutine: Boolean
        get() = when (currentUser?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR -> true
            UserRole.TEACHER -> currentUser.teacherPermissions.canManageRoutine
            else -> false
        }

    val canManageSyllabus: Boolean
        get() = when (currentUser?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR -> true
            UserRole.TEACHER -> currentUser.teacherPermissions.canManageSyllabus
            else -> false
        }

    val canManageResult: Boolean
        get() = when (currentUser?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR -> true
            UserRole.TEACHER -> currentUser.teacherPermissions.canManageResult
            else -> false
        }

    val canManageAdmitCard: Boolean
        get() = when (currentUser?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR -> true
            UserRole.TEACHER -> currentUser.teacherPermissions.canManageAdmitCard
            else -> false
        }

    val pendingSecurityRequestCount: Int
        get() = securityRequests.count { it.status == SecurityRequestStatus.PENDING }
}

class PortalViewModel(
    val repository: SchoolRepository = SchoolRepository(),
    private val cloudSync: FirestoreSyncRepository? = null,
    val currentGoogleUid: String? = null,
    val currentGoogleEmail: String? = null,
    private val configStore: SchoolConfigStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(PortalUiState(googleUserEmail = currentGoogleEmail))
    val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()

    val essentialServices: List<ServiceCardModel> = listOf(
        ServiceCardModel(
            action = ServiceAction.ONLINE_ADMISSION,
            titleBn = "অনলাইন ভর্তি",
            titleEn = "Online Admission",
            subtitleBn = "নতুন শ্রেণিতে আবেদন ফরম",
            subtitleEn = "New class admission form",
            badgeText = "Open",
            badgeColor = EmeraldGreen,
            iconBgColor = BurntOrangeLight,
            iconTintColor = BurntOrange
        ),
        ServiceCardModel(
            action = ServiceAction.RESULT_SEARCH,
            titleBn = "ফলাফল অনুসন্ধান",
            titleEn = "Result Search",
            subtitleBn = "রোল ও শ্রেণি দিয়ে মার্কশিট",
            subtitleEn = "Personal & class marksheet",
            badgeText = "Live",
            badgeColor = IndigoAccent,
            iconBgColor = SoftIndigoTint,
            iconTintColor = IndigoAccent
        ),
        ServiceCardModel(
            action = ServiceAction.EXAM_ROUTINE,
            titleBn = "পরীক্ষার রুটিন",
            titleEn = "Exam Routine",
            subtitleBn = "শ্রেণিভিত্তিক রুটিন ও PDF",
            subtitleEn = "Class-wise Routine & PDF",
            badgeText = "Updated",
            badgeColor = AmberAccent,
            iconBgColor = SoftAmberTint,
            iconTintColor = AmberAccent
        ),
        ServiceCardModel(
            action = ServiceAction.SYLLABUS,
            titleBn = "পাঠ্যসূচি ও সিলেবাস",
            titleEn = "Syllabus Portal",
            subtitleBn = "বিষয়ভিত্তিক ও All Subjects",
            subtitleEn = "Subject-wise & All Subjects",
            badgeText = "PDF",
            badgeColor = TealAccent,
            iconBgColor = SoftTealTint,
            iconTintColor = TealAccent
        ),
        ServiceCardModel(
            action = ServiceAction.ADMIT_CARD,
            titleBn = "প্রবেশপত্র (Admit Card)",
            titleEn = "Admit Card",
            subtitleBn = "রুটিনসহ অফিশিয়াল প্রবেশপত্র",
            subtitleEn = "With integrated exam routine",
            badgeText = "Print",
            badgeColor = DeepNavy,
            iconBgColor = SoftBlueTint,
            iconTintColor = DeepNavy
        ),
        ServiceCardModel(
            action = ServiceAction.ACADEMIC_CALENDAR,
            titleBn = "একাডেমিক ক্যালেন্ডার",
            titleEn = "Academic Calendar",
            subtitleBn = "ছুটি ও পরীক্ষার বার্ষিক সূচি",
            subtitleEn = "Holidays & annual schedule",
            badgeText = null,
            badgeColor = TealAccent,
            iconBgColor = SoftTealTint,
            iconTintColor = TealAccent
        ),
        ServiceCardModel(
            action = ServiceAction.E_LIBRARY,
            titleBn = "ই-লাইব্রেরি পোর্টাল",
            titleEn = "E-Library Portal",
            subtitleBn = "ডিজিটাল পাঠ্যবই ও নোটস",
            subtitleEn = "Digital textbooks & notes",
            badgeText = null,
            badgeColor = PurpleAccent,
            iconBgColor = SoftPurpleTint,
            iconTintColor = PurpleAccent
        ),
        ServiceCardModel(
            action = ServiceAction.FEES_PAYMENT,
            titleBn = "ফি ও বেতন বিবরণী",
            titleEn = "Fees & Payment",
            subtitleBn = "মাসিক বেতন ও রশিদ যাচাই",
            subtitleEn = "Monthly tuition & receipts",
            badgeText = null,
            badgeColor = EmeraldGreen,
            iconBgColor = EmeraldTint,
            iconTintColor = EmeraldGreen
        ),
        ServiceCardModel(
            action = ServiceAction.CLUBS,
            titleBn = "ক্লাব ও সহশিক্ষা",
            titleEn = "Clubs & Co-curricular",
            subtitleBn = "বিজ্ঞান, বিতর্ক ও স্কাউট",
            subtitleEn = "Science, debate & scouts",
            badgeText = "12 Active",
            badgeColor = TealAccent,
            iconBgColor = SoftBlueTint,
            iconTintColor = DeepNavy
        ),
        ServiceCardModel(
            action = ServiceAction.BLOOD_DONOR,
            titleBn = "রক্তদাতা খুঁজুন",
            titleEn = "Find Blood Donor",
            subtitleBn = "জরুরি ক্যাম্পাস ব্লাড ব্যাংক",
            subtitleEn = "Emergency campus blood bank",
            badgeText = "24/7",
            badgeColor = RoseAccent,
            iconBgColor = SoftRoseTint,
            iconTintColor = RoseAccent
        ),
        ServiceCardModel(
            action = ServiceAction.EMERGENCY_HELPDESK,
            titleBn = "জরুরি হেল্পডেস্ক",
            titleEn = "Emergency Helpdesk",
            subtitleBn = "তাৎক্ষণিক ক্যাম্পাস সহায়তা",
            subtitleEn = "Instant campus assistance",
            badgeText = "24/7",
            badgeColor = BurntOrange,
            iconBgColor = BurntOrangeLight,
            iconTintColor = BurntOrange
        )
    )

    private var activeGoogleUid: String? = currentGoogleUid
    private var cloudSyncJob: Job? = null
    private var boundSchoolId: String? = null
    private var onPersistIsolatedSchool: ((String, SchoolAcademicBundle) -> Unit)? = null

    init {
        configStore?.loadSnapshot()?.let { snap ->
            _uiState.update {
                it.copy(
                    schoolConfig = snap.schoolConfig,
                    heroInfo = snap.heroInfo,
                    stats = snap.stats,
                    principalInfo = snap.principalInfo,
                    contactInfo = snap.contactInfo,
                    smsGatewayConfig = snap.smsGatewayConfig
                )
            }
        }
        refreshFromRepository()
        activeGoogleUid?.takeIf { it.isNotBlank() }?.let { startCloudSyncIfAuthenticated(it) }
    }

    fun updateGoogleSession(uid: String?, email: String?, displayName: String?) {
        _uiState.update { it.copy(googleUserEmail = email) }
        val cleanUid = uid?.takeIf { it.isNotBlank() }
        if (cleanUid == activeGoogleUid) return
        activeGoogleUid = cleanUid
        cloudSyncJob?.cancel()
        cloudSyncJob = null
        if (cleanUid != null) {
            startCloudSyncIfAuthenticated(cleanUid)
        } else {
            _uiState.update { it.copy(cloudSavedRecords = emptyList(), cloudErrorMessage = null) }
        }
    }

    private fun startCloudSyncIfAuthenticated(uid: String) {
        val sync = cloudSync ?: return
        cloudSyncJob?.cancel()
        cloudSyncJob = viewModelScope.launch {
            launch {
                sync.ensureUserProfile(
                    portalMode = _uiState.value.portalMode,
                    language = _uiState.value.language
                )
            }

            launch {
                sync.observeSavedRecords(uid)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w("PortalVM", "Saved records sync error", root)
                        _uiState.update { it.copy(cloudErrorMessage = root.message) }
                    }
                    .collect { records ->
                        _uiState.update { it.copy(cloudSavedRecords = records, cloudErrorMessage = null) }
                    }
            }

            launch {
                sync.observeExamRoutines()
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w("PortalVM", "Cloud exam routines sync error", error)
                    }
                    .collect { cloudItems ->
                        if (cloudItems.isNotEmpty()) {
                            _uiState.update { state ->
                                val existingIds = state.examRoutines.map { it.id }.toSet()
                                val extra = cloudItems.filter { it.id !in existingIds }
                                if (extra.isEmpty()) state else state.copy(examRoutines = extra + state.examRoutines)
                            }
                        }
                    }
            }

            launch {
                sync.observeSyllabi()
                    .catch { if (it is CancellationException) throw it }
                    .collect { cloudItems ->
                        if (cloudItems.isNotEmpty()) {
                            _uiState.update { state ->
                                val existingIds = state.syllabi.map { it.id }.toSet()
                                val extra = cloudItems.filter { it.id !in existingIds }
                                if (extra.isEmpty()) state else state.copy(syllabi = extra + state.syllabi)
                            }
                        }
                    }
            }

            launch {
                sync.observeNotices()
                    .catch { if (it is CancellationException) throw it }
                    .collect { cloudItems ->
                        if (cloudItems.isNotEmpty()) {
                            _uiState.update { state ->
                                val existingIds = state.notices.map { it.id }.toSet()
                                val extra = cloudItems.filter { it.id !in existingIds }
                                if (extra.isEmpty()) state else state.copy(notices = extra + state.notices)
                            }
                        }
                    }
            }

            launch {
                sync.observeTeachers()
                    .catch { if (it is CancellationException) throw it }
                    .collect { cloudItems ->
                        if (cloudItems.isNotEmpty()) {
                            _uiState.update { state ->
                                val existingIds = state.teachers.map { it.id }.toSet()
                                val extra = cloudItems.filter { it.id !in existingIds }
                                if (extra.isEmpty()) state else state.copy(teachers = extra + state.teachers)
                            }
                        }
                    }
            }

            launch {
                sync.observeBloodDonors()
                    .catch { if (it is CancellationException) throw it }
                    .collect { cloudItems ->
                        if (cloudItems.isNotEmpty()) {
                            _uiState.update { state ->
                                val existingIds = state.bloodDonors.map { it.id }.toSet()
                                val extra = cloudItems.filter { it.id !in existingIds }
                                if (extra.isEmpty()) state else state.copy(bloodDonors = extra + state.bloodDonors)
                            }
                        }
                    }
            }

            launch {
                sync.observeBloodRequests()
                    .catch { if (it is CancellationException) throw it }
                    .collect { cloudItems ->
                        _uiState.update { it.copy(bloodRequests = cloudItems) }
                    }
            }

            launch {
                sync.observeSchoolConfig()
                    .catch { if (it is CancellationException) throw it }
                    .collect { remoteCfg ->
                        if (remoteCfg != null) {
                            applyRemoteSchoolConfig(remoteCfg)
                        }
                    }
            }
        }
    }

    private fun persistWhiteLabelSnapshot() {
        if (boundSchoolId != null) return
        val store = configStore ?: return
        val s = _uiState.value
        runCatching {
            store.saveSnapshot(
                SchoolWhiteLabelSnapshot(
                    schoolConfig = s.schoolConfig,
                    heroInfo = s.heroInfo,
                    stats = s.stats,
                    principalInfo = s.principalInfo,
                    contactInfo = s.contactInfo,
                    smsGatewayConfig = s.smsGatewayConfig
                )
            )
        }
    }

    private fun syncSchoolConfigToCloud() {
        val sync = cloudSync ?: return
        if (activeGoogleUid.isNullOrBlank()) return
        val s = _uiState.value
        viewModelScope.launch {
            sync.upsertSchoolConfig(
                schoolConfig = s.schoolConfig,
                heroInfo = s.heroInfo,
                principalInfo = s.principalInfo,
                contactInfo = s.contactInfo,
                smsSenderId = s.smsGatewayConfig.senderId
            )
        }
    }

    private fun applyRemoteSchoolConfig(remote: CloudSchoolConfigDto) {
        _uiState.update { state ->
            val nextShortBn = remote.schoolShortNameBn.ifBlank { state.schoolConfig.schoolShortNameBn }
            val nextShortEn = remote.schoolShortNameEn.ifBlank { state.schoolConfig.schoolShortNameEn }
            val nextConfig = state.schoolConfig.copy(
                schoolShortNameBn = nextShortBn,
                schoolShortNameEn = nextShortEn,
                schoolFullNameBn = remote.schoolFullNameBn.ifBlank { state.schoolConfig.schoolFullNameBn },
                schoolFullNameEn = remote.schoolFullNameEn.ifBlank { state.schoolConfig.schoolFullNameEn },
                schoolCodePrefix = remote.schoolCodePrefix.ifBlank { state.schoolConfig.schoolCodePrefix },
                locationShortBn = remote.locationShortBn.ifBlank { state.schoolConfig.locationShortBn },
                locationShortEn = remote.locationShortEn.ifBlank { state.schoolConfig.locationShortEn },
                eiinNumber = remote.eiinNumber.ifBlank { state.schoolConfig.eiinNumber },
                establishedYear = remote.establishedYear.ifBlank { state.schoolConfig.establishedYear },
                bkashNumber = remote.bkashNumber.ifBlank { state.schoolConfig.bkashNumber },
                nagadNumber = remote.nagadNumber.ifBlank { state.schoolConfig.nagadNumber },
                rocketNumber = remote.rocketNumber.ifBlank { state.schoolConfig.rocketNumber }
            )
            val nextHero = state.heroInfo.copy(
                statusBadgeBn = remote.heroBadgeBn.ifBlank { state.heroInfo.statusBadgeBn },
                statusBadgeEn = remote.heroBadgeEn.ifBlank { state.heroInfo.statusBadgeEn },
                titleBn = remote.heroTitleBn.ifBlank { state.heroInfo.titleBn },
                titleEn = remote.heroTitleEn.ifBlank { state.heroInfo.titleEn },
                taglineBn = remote.heroTaglineBn.ifBlank { state.heroInfo.taglineBn },
                taglineEn = remote.heroTaglineEn.ifBlank { state.heroInfo.taglineEn }
            )
            val nextPrincipal = state.principalInfo.copy(
                nameBn = remote.principalNameBn.ifBlank { state.principalInfo.nameBn },
                nameEn = remote.principalNameEn.ifBlank { state.principalInfo.nameEn },
                designationBn = remote.principalDesignationBn.ifBlank { state.principalInfo.designationBn },
                designationEn = remote.principalDesignationEn.ifBlank { state.principalInfo.designationEn },
                quoteBn = remote.principalQuoteBn.ifBlank { state.principalInfo.quoteBn },
                quoteEn = remote.principalQuoteEn.ifBlank { state.principalInfo.quoteEn }
            )
            val nextContact = state.contactInfo.copy(
                addressBn = remote.addressBn.ifBlank { state.contactInfo.addressBn },
                addressEn = remote.addressEn.ifBlank { state.contactInfo.addressEn },
                officePhone = remote.officePhone.ifBlank { state.contactInfo.officePhone },
                hotline = remote.hotline.ifBlank { state.contactInfo.hotline },
                emergencyHelpline = remote.emergencyHelpline.ifBlank { state.contactInfo.emergencyHelpline },
                email = remote.email.ifBlank { state.contactInfo.email },
                hoursBn = remote.hoursBn.ifBlank { state.contactInfo.hoursBn },
                hoursEn = remote.hoursEn.ifBlank { state.contactInfo.hoursEn }
            )
            val nextSms = state.smsGatewayConfig.copy(
                senderId = remote.smsSenderId.ifBlank { "${nextConfig.safeCodePrefix}-SCHOOL" },
                templateAbsentBn = "প্রিয় অভিভাবক, আজ {date} তারিখে {name} ({class}, রোল {roll}) স্কুলে অনুপস্থিত রয়েছে। — $nextShortBn",
                templateAbsentEn = "Dear Parent, {name} ({class}, Roll {roll}) is ABSENT today ({date}). Please contact $nextShortEn if needed.",
                templatePresentBn = "প্রিয় অভিভাবক, {name} ({class}, রোল {roll}) আজ {date} তারিখে {time}-এ নিরাপদে স্কুলে উপস্থিত হয়েছে। — $nextShortBn",
                templatePresentEn = "Dear Parent, {name} ({class}, Roll {roll}) arrived safely at $nextShortEn at {time} on {date}."
            )
            state.copy(
                schoolConfig = nextConfig,
                heroInfo = nextHero,
                principalInfo = nextPrincipal,
                contactInfo = nextContact,
                smsGatewayConfig = nextSms
            )
        }
        persistWhiteLabelSnapshot()
    }

    fun refreshFromRepository() {
        val currentUid = _uiState.value.currentUser?.uid
        val refreshedUser = currentUid?.let { repository.getAccountByUid(it) }
        val classFilter = refreshedUser?.takeIf { it.role == UserRole.STUDENT }?.className
            ?: _uiState.value.selectedClassFilter

        val rawProfile = repository.getStudentProfileForSession(currentUid) ?: StudentProfileInfo()
        val activePrefix = _uiState.value.schoolConfig.safeCodePrefix
        val adjustedProfile = if (rawProfile.studentId.startsWith("MKGS-") && activePrefix != "MKGS") {
            rawProfile.copy(studentId = "$activePrefix-${rawProfile.studentId.removePrefix("MKGS-")}")
        } else {
            rawProfile
        }

        _uiState.update { state ->
            state.copy(
                currentUser = refreshedUser,
                teachers = repository.getTeachers(),
                studentsDirectory = repository.getVisibleStudents(currentUid),
                studentProfile = adjustedProfile,
                examRoutines = repository.getVisibleRoutines(currentUid),
                syllabi = repository.getVisibleSyllabi(currentUid),
                studentResults = repository.getVisibleResults(currentUid),
                admitCards = repository.getVisibleAdmitCards(currentUid),
                feeRecords = repository.getFees(),
                selectedClassFilter = classFilter,
                securityRequests = if (currentUid != null) repository.getSecurityRequests(currentUid).getOrDefault(emptyList()) else emptyList(),
                managedAccounts = if (refreshedUser?.role == UserRole.MASTER_ADMIN) repository.getAllAccountsForAdmin(currentUid).getOrDefault(emptyList()) else emptyList(),
                auditLogs = if (refreshedUser?.role == UserRole.MASTER_ADMIN) repository.getAuditLogs(currentUid).getOrDefault(emptyList()) else emptyList()
            )
        }
    }

    fun bindToIsolatedSchool(
        workspace: SchoolWorkspaceData,
        sessionUser: MultiSchoolUser?,
        effectiveRole: AppRole,
        isBangla: Boolean,
        isDarkTheme: Boolean,
        onPersist: (String, SchoolAcademicBundle) -> Unit
    ) {
        val prevSchoolId = boundSchoolId
        boundSchoolId = workspace.school.schoolId
        onPersistIsolatedSchool = onPersist

        val bundle = workspace.academicBundle
        val school = workspace.school

        val mappedTeachersFromWorkspace = workspace.teachers.map { wt ->
            TeacherItem(
                id = wt.id,
                nameBn = wt.name,
                nameEn = wt.name,
                subjectBn = wt.subject.ifBlank { "বিষয় শিক্ষক" },
                subjectEn = wt.subject.ifBlank { "Subject Teacher" },
                qualification = wt.qualification.ifBlank { "B.Sc / M.A" },
                departmentBn = wt.subject.ifBlank { "সাধারণ" },
                departmentEn = wt.subject.ifBlank { "General" },
                phone = wt.phone
            )
        }
        val wsTeacherIds = mappedTeachersFromWorkspace.map { it.id }.toSet()
        val mergedTeachers = mappedTeachersFromWorkspace +
            bundle.portalTeachers.filter { it.id !in wsTeacherIds }

        val defaultFallbackClass = school.resolvedClasses.lastOrNull() ?: "Class 5"
        val mappedStudentsFromWorkspace = workspace.students.map { wsStu ->
            val clsLabel = wsStu.className.ifBlank { defaultFallbackClass }
            val secLabel = wsStu.section.ifBlank { "Section A" }
            StudentDirectoryItem(
                id = wsStu.id,
                studentId = wsStu.idCardCode.ifBlank { wsStu.id },
                nameBn = wsStu.name,
                nameEn = wsStu.name,
                className = clsLabel,
                classBn = clsLabel,
                classEn = clsLabel,
                section = secLabel,
                roll = wsStu.roll,
                bloodGroup = wsStu.bloodGroup.ifBlank { "O+" },
                gpa = "Pending",
                guardianNameBn = wsStu.guardianName.ifBlank { wsStu.name },
                guardianNameEn = wsStu.guardianName.ifBlank { wsStu.name },
                emergencyPhone = wsStu.parentPhone,
                status = if (wsStu.isActive) "Active" else "Inactive",
                groupName = if (clsLabel.equals("Class 9", ignoreCase = true) && "Class 9" in school.resolvedClasses) secLabel else null
            )
        }
        val existingStudentKeys = bundle.portalStudents
            .flatMap { listOf(it.id, it.studentId) }
            .filter { it.isNotBlank() }
            .toSet()
        val mergedStudents = bundle.portalStudents +
            mappedStudentsFromWorkspace.filter { it.id !in existingStudentKeys && it.studentId !in existingStudentKeys }

        repository.applyAcademicSnapshot(
            SchoolRepoAcademicSnapshot(
                examRoutines = bundle.examRoutines,
                syllabi = bundle.syllabi,
                results = bundle.results,
                admitCards = bundle.admitCards,
                students = mergedStudents,
                teachers = mergedTeachers,
                fees = bundle.fees
            )
        )

        val mappedAccount = sessionUser?.let {
            repository.applyExternalMultiSchoolSession(it, effectiveRole)
        }

        val resolvedSupportedClasses = bundle.schoolConfig?.supportedClasses
            ?.filter { it in ALL_SCHOOL_CLASSES }
            ?.takeIf { it.isNotEmpty() }
            ?: school.resolvedClasses

        val baseConfig = (bundle.schoolConfig ?: SchoolProfileConfig(
            schoolShortNameBn = school.schoolName.take(36),
            schoolShortNameEn = school.schoolName.take(36),
            schoolFullNameBn = school.schoolName,
            schoolFullNameEn = school.schoolName,
            schoolCodePrefix = school.schoolName.split(Regex("\\s+"))
                .mapNotNull { it.firstOrNull()?.takeIf { c -> c.isLetterOrDigit() } }
                .joinToString("")
                .uppercase()
                .ifBlank { "SCH" }
                .take(8),
            locationShortBn = school.address.take(40),
            locationShortEn = school.address.take(40),
            eiinNumber = school.schoolCode
        ))
        val effectiveLogoUri = baseConfig.customLogoUri?.takeIf { it.isNotBlank() }
            ?: school.logoUri.takeIf { it.isNotBlank() }
            ?: com.example.util.SchoolVisualResources.defaultLogoUriForSchool(school.schoolId)
        val resolvedConfig = baseConfig.copy(
            customLogoUri = effectiveLogoUri,
            supportedClasses = resolvedSupportedClasses
        )

        val currentState = _uiState.value
        val effectiveBannerRaw = bundle.heroBannerUri.takeIf { it.isNotBlank() }
            ?: school.bannerUri.takeIf { it.isNotBlank() }
            ?: com.example.util.SchoolVisualResources.defaultBannerUriForSchool(school.schoolId)
        val heroBannerParsed = runCatching { Uri.parse(effectiveBannerRaw) }.getOrNull()
        val principalPhotoParsed = bundle.principalPhotoUri.takeIf { it.isNotBlank() }
            ?.let { raw -> runCatching { Uri.parse(raw) }.getOrNull() }

        val resolvedHero = HeroBannerInfo(
            statusBadgeBn = bundle.heroBadgeBn.ifBlank { "${school.schoolName} • EIIN: ${school.schoolCode}" },
            statusBadgeEn = bundle.heroBadgeEn.ifBlank { "${school.schoolName} • EIIN: ${school.schoolCode}" },
            titleBn = bundle.heroTitleBn.ifBlank { "স্বাগতম ${school.schoolName}" },
            titleEn = bundle.heroTitleEn.ifBlank { "Welcome to ${school.schoolName}" },
            taglineBn = bundle.heroTaglineBn.ifBlank { currentState.heroInfo.taglineBn },
            taglineEn = bundle.heroTaglineEn.ifBlank { currentState.heroInfo.taglineEn },
            customBannerUri = heroBannerParsed
        )
        val resolvedStats = SchoolStats(
            students = bundle.statStudents.ifBlank { "${mergedStudents.size}+" },
            teachers = bundle.statTeachers.ifBlank { "${mergedTeachers.size}+" },
            passRate = bundle.statPassRate.ifBlank { "100%" },
            campusAreaBn = bundle.statCampusAreaBn.ifBlank { "ক্যাম্পাস" },
            campusAreaEn = bundle.statCampusAreaEn.ifBlank { "Main Campus" }
        )
        val resolvedPrincipal = PrincipalInfo(
            nameBn = bundle.principalNameBn.ifBlank { school.directorName.ifBlank { "School Porichalok" } },
            nameEn = bundle.principalNameEn.ifBlank { school.directorName.ifBlank { "School Porichalok" } },
            designationBn = bundle.principalDesignationBn.ifBlank { "পরিচালক ও প্রধান শিক্ষক" },
            designationEn = bundle.principalDesignationEn.ifBlank { "Porichalok & Head Teacher" },
            quoteBn = bundle.principalQuoteBn.ifBlank { currentState.principalInfo.quoteBn },
            quoteEn = bundle.principalQuoteEn.ifBlank { currentState.principalInfo.quoteEn },
            fullMessageBn = bundle.principalFullMsgBn.ifBlank { currentState.principalInfo.fullMessageBn },
            fullMessageEn = bundle.principalFullMsgEn.ifBlank { currentState.principalInfo.fullMessageEn },
            customPhotoUri = principalPhotoParsed
        )
        val resolvedContact = ContactInfo(
            addressBn = bundle.contactAddressBn.ifBlank { school.address },
            addressEn = bundle.contactAddressEn.ifBlank { school.address },
            officePhone = bundle.contactOfficePhone.ifBlank { school.directorPhone },
            hotline = bundle.contactHotline.ifBlank { "16245" },
            emergencyHelpline = bundle.contactEmergencyHelpline.ifBlank { school.directorPhone },
            email = bundle.contactEmail.ifBlank { "info@${resolvedConfig.safeCodePrefix.lowercase()}.edu.bd" },
            hoursBn = bundle.contactHoursBn.ifBlank { currentState.contactInfo.hoursBn },
            hoursEn = bundle.contactHoursEn.ifBlank { currentState.contactInfo.hoursEn }
        )
        val resolvedSms = SmsGatewayConfig(
            webhookUrl = bundle.smsWebhookUrl,
            apiKey = bundle.smsApiKey,
            senderId = bundle.smsSenderId.ifBlank { "${resolvedConfig.safeCodePrefix}-SCHOOL" },
            templateAbsentBn = "প্রিয় অভিভাবক, আজ {date} তারিখে {name} ({class}, রোল {roll}) স্কুলে অনুপস্থিত রয়েছে। — ${resolvedConfig.schoolShortNameBn}",
            templateAbsentEn = "Dear Parent, {name} ({class}, Roll {roll}) is ABSENT today ({date}). Please contact ${resolvedConfig.schoolShortNameEn} if needed.",
            templatePresentBn = "প্রিয় অভিভাবক, {name} ({class}, রোল {roll}) আজ {date} তারিখে {time}-এ নিরাপদে স্কুলে উপস্থিত হয়েছে। — ${resolvedConfig.schoolShortNameBn}",
            templatePresentEn = "Dear Parent, {name} ({class}, Roll {roll}) arrived safely at ${resolvedConfig.schoolShortNameEn} at {time} on {date}."
        )

        val scanKeys = bundle.attendanceScans.map { "${it.dateIso}|${it.studentId.uppercase()}" }.toSet()
        val mappedWsScans = workspace.attendanceRecords.mapNotNull { rec ->
            val sid = rec.idCardCode.ifBlank { rec.studentId }
            if ("${rec.date}|${sid.uppercase()}" in scanKeys) return@mapNotNull null
            AttendanceScanRecord(
                id = rec.id,
                dateIso = rec.date,
                studentId = sid,
                studentNameBn = rec.studentName,
                studentNameEn = rec.studentName,
                className = rec.className,
                roll = rec.roll,
                guardianPhone = rec.parentPhone,
                status = if (rec.status.equals("Absent", ignoreCase = true)) QrAttendanceStatus.ABSENT else QrAttendanceStatus.PRESENT,
                timestampLabel = rec.time,
                scanMethod = "ID Scanner"
            )
        }
        val mergedScans = bundle.attendanceScans + mappedWsScans

        val noticeIds = bundle.portalNotices.map { it.id }.toSet()
        val mappedWsNotices = workspace.notices
            .filter { it.id !in noticeIds }
            .map { wn ->
                NoticeItem(
                    id = wn.id,
                    titleBn = wn.title,
                    titleEn = wn.title,
                    bodyBn = wn.body,
                    bodyEn = wn.body,
                    dateBn = wn.dateLabel.ifBlank { "আজ" },
                    dateEn = wn.dateLabel.ifBlank { "Today" },
                    categoryBn = wn.category,
                    categoryEn = wn.category,
                    isUrgent = wn.urgent
                )
            }
        val mergedNotices = bundle.portalNotices + mappedWsNotices

        val portalModeForRole = when (effectiveRole) {
            AppRole.MASTER_ADMIN, AppRole.PORICHALOK -> PortalMode.ADMIN
            AppRole.TEACHER_ADMIN -> PortalMode.TEACHER
            AppRole.USER -> PortalMode.STUDENT
        }
        val isSwitchingSchool = prevSchoolId != school.schoolId

        val allowedClasses = resolvedConfig.effectiveClasses
        val allowedAdmissionClasses = resolvedConfig.effectiveAdmissionClasses
        val defaultTabClass = if ("Class 10" in allowedClasses) "Class 10" else (allowedClasses.lastOrNull() ?: "Class 5")
        val defaultPortalClass = if ("Class 9" in allowedAdmissionClasses) "Class 9" else (allowedAdmissionClasses.lastOrNull() ?: "Class 5")

        _uiState.update { state ->
            val nextClassFilter = if (isSwitchingSchool || state.selectedClassFilter !in allowedClasses) {
                defaultTabClass
            } else state.selectedClassFilter
            val nextResultFilter = if (isSwitchingSchool || (state.selectedResultClassFilter != "ALL" && state.selectedResultClassFilter !in allowedClasses)) {
                "ALL"
            } else state.selectedResultClassFilter
            val nextAdmitFilter = if (isSwitchingSchool || (state.selectedAdmitClassFilter != "ALL" && state.selectedAdmitClassFilter !in allowedClasses)) {
                "ALL"
            } else state.selectedAdmitClassFilter
            val nextStudentDirFilter = if (isSwitchingSchool || (state.selectedStudentDirClassFilter != "ALL" && state.selectedStudentDirClassFilter !in allowedClasses)) {
                "ALL"
            } else state.selectedStudentDirClassFilter
            val nextQrClassFilter = if (isSwitchingSchool || (state.qrAttendanceClassFilter != "ALL" && state.qrAttendanceClassFilter !in allowedClasses)) {
                "ALL"
            } else state.qrAttendanceClassFilter
            val nextPortalClass = if (isSwitchingSchool || state.portalClass !in allowedAdmissionClasses) {
                defaultPortalClass
            } else state.portalClass
            val nextPortalGroup = if (nextPortalClass == "Class 9") {
                state.portalGroup ?: PORTAL_CLASS9_GROUPS.first()
            } else null
            val nextFeePortalClass = if (isSwitchingSchool || state.feePortalClass !in allowedAdmissionClasses) {
                defaultPortalClass
            } else state.feePortalClass
            val nextFeePortalGroup = if (nextFeePortalClass == "Class 9") {
                state.feePortalGroup ?: PORTAL_CLASS9_GROUPS.first()
            } else null

            state.copy(
                language = if (isBangla) Language.BN else Language.EN,
                isDarkTheme = isDarkTheme,
                isAppUnlocked = true,
                isControlMode = effectiveRole != AppRole.USER,
                portalMode = portalModeForRole,
                currentUser = mappedAccount,
                schoolConfig = resolvedConfig,
                heroInfo = resolvedHero,
                stats = resolvedStats,
                principalInfo = resolvedPrincipal,
                contactInfo = resolvedContact,
                smsGatewayConfig = resolvedSms,
                selectedClassFilter = nextClassFilter,
                selectedResultClassFilter = nextResultFilter,
                selectedAdmitClassFilter = nextAdmitFilter,
                selectedStudentDirClassFilter = nextStudentDirFilter,
                qrAttendanceClassFilter = nextQrClassFilter,
                portalClass = nextPortalClass,
                portalGroup = nextPortalGroup,
                feePortalClass = nextFeePortalClass,
                feePortalGroup = nextFeePortalGroup,
                admissionTrackingRecords = bundle.admissions,
                feePaymentReceipts = bundle.feeReceipts,
                latestFeeReceipt = if (isSwitchingSchool) bundle.feeReceipts.firstOrNull() else (state.latestFeeReceipt ?: bundle.feeReceipts.firstOrNull()),
                attendanceScanRecords = mergedScans,
                academicEvents = bundle.academicEvents.ifEmpty { defaultAcademicEvents() },
                notices = mergedNotices,
                portalPreview = if (isSwitchingSchool) null else state.portalPreview,
                portalSearchError = if (isSwitchingSchool) null else state.portalSearchError,
                lastResultLookup = if (isSwitchingSchool) null else state.lastResultLookup
            )
        }
        refreshFromRepository()
    }

    fun syncExternalPreferences(isBangla: Boolean, isDarkTheme: Boolean) {
        val targetLang = if (isBangla) Language.BN else Language.EN
        _uiState.update {
            if (it.language == targetLang && it.isDarkTheme == isDarkTheme) it
            else it.copy(language = targetLang, isDarkTheme = isDarkTheme)
        }
    }

    private fun exportAcademicBundleFromCurrentState(): SchoolAcademicBundle {
        val snap = repository.exportAcademicSnapshot()
        val s = _uiState.value
        return SchoolAcademicBundle(
            examRoutines = snap.examRoutines,
            syllabi = snap.syllabi,
            results = snap.results,
            admitCards = snap.admitCards,
            admissions = s.admissionTrackingRecords,
            fees = snap.fees,
            feeReceipts = s.feePaymentReceipts,
            attendanceScans = s.attendanceScanRecords,
            academicEvents = s.academicEvents,
            portalTeachers = snap.teachers,
            portalStudents = snap.students,
            portalNotices = s.notices,
            schoolConfig = s.schoolConfig,
            heroBadgeBn = s.heroInfo.statusBadgeBn,
            heroBadgeEn = s.heroInfo.statusBadgeEn,
            heroTitleBn = s.heroInfo.titleBn,
            heroTitleEn = s.heroInfo.titleEn,
            heroTaglineBn = s.heroInfo.taglineBn,
            heroTaglineEn = s.heroInfo.taglineEn,
            heroBannerUri = s.heroInfo.customBannerUri?.toString().orEmpty(),
            principalNameBn = s.principalInfo.nameBn,
            principalNameEn = s.principalInfo.nameEn,
            principalDesignationBn = s.principalInfo.designationBn,
            principalDesignationEn = s.principalInfo.designationEn,
            principalQuoteBn = s.principalInfo.quoteBn,
            principalQuoteEn = s.principalInfo.quoteEn,
            principalFullMsgBn = s.principalInfo.fullMessageBn,
            principalFullMsgEn = s.principalInfo.fullMessageEn,
            principalPhotoUri = s.principalInfo.customPhotoUri?.toString().orEmpty(),
            contactAddressBn = s.contactInfo.addressBn,
            contactAddressEn = s.contactInfo.addressEn,
            contactOfficePhone = s.contactInfo.officePhone,
            contactHotline = s.contactInfo.hotline,
            contactEmergencyHelpline = s.contactInfo.emergencyHelpline,
            contactEmail = s.contactInfo.email,
            contactHoursBn = s.contactInfo.hoursBn,
            contactHoursEn = s.contactInfo.hoursEn,
            statStudents = s.stats.students,
            statTeachers = s.stats.teachers,
            statPassRate = s.stats.passRate,
            statCampusAreaBn = s.stats.campusAreaBn,
            statCampusAreaEn = s.stats.campusAreaEn,
            smsSenderId = s.smsGatewayConfig.senderId,
            smsWebhookUrl = s.smsGatewayConfig.webhookUrl,
            smsApiKey = s.smsGatewayConfig.apiKey
        )
    }

    private fun notifyIsolatedPersist() {
        val sid = boundSchoolId ?: return
        val cb = onPersistIsolatedSchool ?: return
        cb(sid, exportAcademicBundleFromCurrentState())
    }

    // ==================== APP MASTER LOCK & AUTH/RBAC ACTIONS ====================

    fun unlockApp(passwordInput: String): Result<Unit> {
        val clean = passwordInput.trim()
        if (clean.isEmpty()) {
            val msg = if (_uiState.value.isBangla) {
                "অ্যাপ আনলক করতে ১০ সংখ্যার পাসওয়ার্ড দিন"
            } else {
                "Enter the 10-digit App Master Password to unlock"
            }
            _uiState.update { it.copy(authErrorMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        return if (PasswordHasher.verifyAppMasterPassword(clean)) {
            _uiState.update { it.copy(isAppUnlocked = true, authErrorMessage = null) }
            Result.success(Unit)
        } else {
            val msg = if (_uiState.value.isBangla) {
                "ভুল অ্যাপ পাসওয়ার্ড। অনুগ্রহ করে সঠিক ১০ সংখ্যার পাসওয়ার্ড দিন।"
            } else {
                "Incorrect App Master Password. Please try again."
            }
            _uiState.update { it.copy(authErrorMessage = msg) }
            Result.failure(SecurityException(msg))
        }
    }

    fun lockApp() {
        _uiState.update {
            it.copy(
                isAppUnlocked = false,
                isControlMode = false,
                activeModal = ActiveModal.NONE,
                authErrorMessage = null
            )
        }
    }

    private fun applyAuthenticatedAccount(account: UserAccount, closeModal: Boolean = true) {
        val mode = when (account.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR -> PortalMode.ADMIN
            UserRole.TEACHER -> PortalMode.TEACHER
            UserRole.STUDENT -> PortalMode.STUDENT
        }
        _uiState.update {
            it.copy(
                currentUser = account,
                isControlMode = account.role != UserRole.STUDENT,
                portalMode = mode,
                authErrorMessage = null,
                activeModal = if (closeModal) ActiveModal.NONE else it.activeModal,
                selectedClassFilter = account.className ?: it.selectedClassFilter
            )
        }
        refreshFromRepository()
    }

    fun login(userId: String, password: String): Result<UserAccount> {
        val res = repository.authenticate(userId, password)
        res.onSuccess { account ->
            applyAuthenticatedAccount(account)
        }.onFailure { err ->
            _uiState.update { it.copy(authErrorMessage = err.message) }
        }
        return res
    }

    fun loginForAdminPanel(
        expectedRole: UserRole,
        userId: String,
        password: String
    ): Result<UserAccount> {
        val cleanId = userId.trim()
        if (cleanId.isEmpty() || password.isEmpty()) {
            val msg = if (_uiState.value.isBangla) {
                "অনুগ্রহ করে ইউজার আইডি ও পাসওয়ার্ড দিন।"
            } else {
                "Please enter both User ID and Password."
            }
            _uiState.update { it.copy(authErrorMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        val res = repository.authenticate(cleanId, password)
        val account = res.getOrElse { err ->
            val msg = if (_uiState.value.isBangla) {
                "অবৈধ ইউজার আইডি বা পাসওয়ার্ড।"
            } else {
                err.message ?: "Invalid User ID or Password."
            }
            _uiState.update { it.copy(authErrorMessage = msg) }
            return Result.failure(err)
        }
        val panelAuthorized = account.role != UserRole.STUDENT &&
            (account.role == UserRole.MASTER_ADMIN || account.role == expectedRole)
        if (!panelAuthorized) {
            val msg = if (_uiState.value.isBangla) {
                "নির্বাচিত প্যানেলের জন্য আপনার ইউজার আইডি বা পাসওয়ার্ড সঠিক নয়।"
            } else {
                "Credentials do not match the selected admin panel."
            }
            _uiState.update { it.copy(authErrorMessage = msg) }
            return Result.failure(SecurityException(msg))
        }
        applyAuthenticatedAccount(account, closeModal = false)
        return Result.success(account)
    }

    fun loginWithPhoneFast(phone: String, guestName: String = ""): Result<UserAccount> {
        val res = repository.authenticateByPhoneFast(phone, guestName)
        res.onSuccess { account ->
            applyAuthenticatedAccount(account)
        }.onFailure { err ->
            _uiState.update { it.copy(authErrorMessage = err.message) }
        }
        return res
    }

    fun fastLoginStudent(): Result<UserAccount> {
        val res = repository.fastLoginStudent()
        res.onSuccess { account ->
            applyAuthenticatedAccount(account)
        }.onFailure { err ->
            _uiState.update { it.copy(authErrorMessage = err.message) }
        }
        return res
    }

    fun completeGoogleSignInLogin(email: String?, displayName: String?): Result<UserAccount> {
        val safeEmail = email?.trim().orEmpty()
        if (safeEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Google account email not found"))
        }
        _uiState.update { it.copy(googleUserEmail = safeEmail) }
        val res = repository.loginOrLinkWithGoogleEmail(safeEmail, displayName)
        res.onSuccess { account ->
            applyAuthenticatedAccount(account)
        }.onFailure { err ->
            _uiState.update { it.copy(authErrorMessage = err.message) }
        }
        return res
    }

    fun logout() {
        _uiState.update {
            it.copy(
                currentUser = null,
                isControlMode = false,
                portalMode = PortalMode.STUDENT,
                authErrorMessage = null,
                lastResultLookup = null,
                portalPreview = null,
                portalSearchError = null,
                activeModal = ActiveModal.NONE
            )
        }
        refreshFromRepository()
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authErrorMessage = null) }
    }

    fun changeOwnPassword(currentPassword: String, newPassword: String): Result<Unit> {
        val uid = _uiState.value.currentUser?.uid
            ?: return Result.failure(SecurityException("Sign in required"))
        val res = repository.changeOwnPassword(uid, currentPassword, newPassword)
        if (res.isSuccess) refreshFromRepository()
        return res
    }

    fun submitSecurityChangeRequest(
        userId: String,
        requestType: SecurityRequestType,
        requestedNewUserId: String?,
        requestedNewPassword: String?,
        reason: String
    ): Result<SecurityRequest> {
        val res = repository.requestSecurityChange(
            userId = userId,
            requestType = requestType,
            requestedNewUserId = requestedNewUserId,
            requestedNewPassword = requestedNewPassword,
            reason = reason
        )
        if (res.isSuccess) refreshFromRepository()
        return res
    }

    fun approveSecurityRequest(requestId: String): Result<SecurityRequest> {
        val uid = _uiState.value.currentUser?.uid
            ?: return Result.failure(SecurityException("Master Admin sign-in required"))
        val res = repository.approveSecurityRequest(uid, requestId)
        if (res.isSuccess) refreshFromRepository()
        return res
    }

    fun rejectSecurityRequest(requestId: String): Result<SecurityRequest> {
        val uid = _uiState.value.currentUser?.uid
            ?: return Result.failure(SecurityException("Master Admin sign-in required"))
        val res = repository.rejectSecurityRequest(uid, requestId)
        if (res.isSuccess) refreshFromRepository()
        return res
    }

    fun resetUserPasswordByMaster(targetUid: String, newPassword: String): Result<UserAccount> {
        val uid = _uiState.value.currentUser?.uid
            ?: return Result.failure(SecurityException("Master Admin sign-in required"))
        val res = repository.resetUserPasswordByMaster(uid, targetUid, newPassword)
        if (res.isSuccess) refreshFromRepository()
        return res
    }

    fun toggleAccountLock(targetUid: String, lock: Boolean): Result<UserAccount> {
        val uid = _uiState.value.currentUser?.uid
            ?: return Result.failure(SecurityException("Master Admin sign-in required"))
        val res = repository.lockUnlockAccount(uid, targetUid, lock)
        if (res.isSuccess) refreshFromRepository()
        return res
    }

    fun updateTeacherPermissions(targetUid: String, perms: TeacherPermissions): Result<UserAccount> {
        val uid = _uiState.value.currentUser?.uid
            ?: return Result.failure(SecurityException("Master Admin sign-in required"))
        val res = repository.updateTeacherPermissions(uid, targetUid, perms)
        if (res.isSuccess) refreshFromRepository()
        return res
    }

    // ==================== ROUTINE, SYLLABUS, RESULT, ADMIT CARD ====================

    fun upsertExamRoutine(item: ExamRoutineItem): Result<ExamRoutineItem> {
        val allowed = _uiState.value.schoolConfig.effectiveClasses
        if (item.className !in allowed) {
            return Result.failure(IllegalArgumentException("Class ${item.className} is not offered in this school (${_uiState.value.schoolConfig.classRangeLabelEn})."))
        }
        val res = repository.upsertRoutine(_uiState.value.currentUser?.uid, item)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertExamRoutine(saved) }
            }
        }
        return res
    }

    fun deleteExamRoutine(routineId: String): Result<Unit> {
        val res = repository.deleteRoutine(_uiState.value.currentUser?.uid, routineId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.deleteExamRoutine(routineId) }
            }
        }
        return res
    }

    fun toggleRoutinePublish(routineId: String): Result<ExamRoutineItem> {
        val res = repository.toggleRoutinePublish(_uiState.value.currentUser?.uid, routineId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertExamRoutine(saved) }
            }
        }
        return res
    }

    fun upsertSyllabus(item: SyllabusItem): Result<SyllabusItem> {
        val allowed = _uiState.value.schoolConfig.effectiveClasses
        if (item.className !in allowed) {
            return Result.failure(IllegalArgumentException("Class ${item.className} is not offered in this school (${_uiState.value.schoolConfig.classRangeLabelEn})."))
        }
        val res = repository.upsertSyllabus(_uiState.value.currentUser?.uid, item)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertSyllabus(saved) }
            }
        }
        return res
    }

    fun deleteSyllabus(syllabusId: String): Result<Unit> {
        val res = repository.deleteSyllabus(_uiState.value.currentUser?.uid, syllabusId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.deleteSyllabus(syllabusId) }
            }
        }
        return res
    }

    fun toggleSyllabusPublish(syllabusId: String): Result<SyllabusItem> {
        val res = repository.toggleSyllabusPublish(_uiState.value.currentUser?.uid, syllabusId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertSyllabus(saved) }
            }
        }
        return res
    }

    fun upsertResult(item: StudentResultItem): Result<StudentResultItem> {
        val allowed = _uiState.value.schoolConfig.effectiveClasses
        if (item.className !in allowed) {
            return Result.failure(IllegalArgumentException("Class ${item.className} is not offered in this school (${_uiState.value.schoolConfig.classRangeLabelEn})."))
        }
        val res = repository.upsertResult(_uiState.value.currentUser?.uid, item)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertResult(saved) }
            }
        }
        return res
    }

    fun deleteResult(resultId: String): Result<Unit> {
        val res = repository.deleteResult(_uiState.value.currentUser?.uid, resultId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.deleteResult(resultId) }
            }
        }
        return res
    }

    fun toggleResultPublish(resultId: String): Result<StudentResultItem> {
        val res = repository.toggleResultPublish(_uiState.value.currentUser?.uid, resultId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertResult(saved) }
            }
        }
        return res
    }

    fun upsertAdmitCard(item: AdmitCardItem): Result<AdmitCardItem> {
        val allowed = _uiState.value.schoolConfig.effectiveClasses
        if (item.className !in allowed) {
            return Result.failure(IllegalArgumentException("Class ${item.className} is not offered in this school (${_uiState.value.schoolConfig.classRangeLabelEn})."))
        }
        val res = repository.upsertAdmitCard(_uiState.value.currentUser?.uid, item)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertAdmitCard(saved) }
            }
        }
        return res
    }

    fun deleteAdmitCard(cardId: String): Result<Unit> {
        val res = repository.deleteAdmitCard(_uiState.value.currentUser?.uid, cardId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.deleteAdmitCard(cardId) }
            }
        }
        return res
    }

    fun toggleAdmitCardPublish(cardId: String): Result<AdmitCardItem> {
        val res = repository.toggleAdmitCardPublish(_uiState.value.currentUser?.uid, cardId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertAdmitCard(saved) }
            }
        }
        return res
    }

    // ==================== STUDENT & TEACHER CRUD + SELF-REGISTRATION ====================

    fun upsertStudent(item: StudentDirectoryItem): Result<StudentDirectoryItem> {
        val allowed = _uiState.value.schoolConfig.effectiveClasses
        if (item.className !in allowed) {
            return Result.failure(IllegalArgumentException("Class ${item.className} is not offered in this school (${_uiState.value.schoolConfig.classRangeLabelEn})."))
        }
        val res = repository.upsertStudent(_uiState.value.currentUser?.uid, item)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertStudent(saved) }
            }
        }
        return res
    }

    fun deleteStudent(studentDocId: String): Result<Unit> {
        val res = repository.deleteStudent(_uiState.value.currentUser?.uid, studentDocId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.deleteStudent(studentDocId) }
            }
        }
        return res
    }

    fun upsertTeacher(item: TeacherItem): Result<TeacherItem> {
        val res = repository.upsertTeacher(_uiState.value.currentUser?.uid, item)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            val saved = res.getOrNull()
            if (saved != null && cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertTeacher(saved) }
            }
        }
        return res
    }

    fun deleteTeacher(teacherId: String): Result<Unit> {
        val res = repository.deleteTeacher(_uiState.value.currentUser?.uid, teacherId)
        if (res.isSuccess) {
            refreshFromRepository()
            notifyIsolatedPersist()
            if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.deleteTeacher(teacherId) }
            }
        }
        return res
    }

    fun registerStudentAccount(
        fullName: String,
        studentId: String,
        className: String,
        section: String,
        session: String,
        roll: String,
        userIdInput: String,
        bloodGroup: String,
        guardianName: String,
        guardianPhone: String,
        passwordInput: String
    ): Result<UserAccount> {
        val allowed = _uiState.value.schoolConfig.effectiveClasses
        if (className !in allowed) {
            val msg = "Class $className is not offered in this school (${_uiState.value.schoolConfig.classRangeLabelEn})."
            _uiState.update { it.copy(authErrorMessage = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        val res = repository.registerStudentAccount(
            actorUid = _uiState.value.currentUser?.uid,
            fullName = fullName,
            studentId = studentId,
            className = className,
            section = section,
            session = session,
            roll = roll,
            userIdInput = userIdInput,
            bloodGroup = bloodGroup,
            guardianName = guardianName,
            guardianPhone = guardianPhone,
            passwordInput = passwordInput
        )
        return res.map { (account, dirItem) ->
            refreshFromRepository()
            notifyIsolatedPersist()
            if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
                viewModelScope.launch { cloudSync.upsertStudent(dirItem) }
            }
            account
        }.onFailure { err ->
            _uiState.update { it.copy(authErrorMessage = err.message) }
        }
    }

    // ==================== EXISTING UI CONTROLS & FILTERS ====================

    fun toggleLanguage() {
        _uiState.update { state ->
            state.copy(language = if (state.language == Language.BN) Language.EN else Language.BN)
        }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun toggleControlMode() {
        if (!_uiState.value.isStaffOrAdmin) {
            openModal(ActiveModal.LOGIN)
            return
        }
        _uiState.update { it.copy(isControlMode = !it.isControlMode) }
    }

    fun selectPortalMode(mode: PortalMode): Result<Unit> {
        val state = _uiState.value
        if ((mode == PortalMode.ADMIN || mode == PortalMode.TEACHER) && !state.isStaffOrAdmin) {
            val msg = if (state.isBangla) {
                "অ্যাডমিন বা শিক্ষক পোর্টাল মোড ব্যবহারের জন্য অনুমোদিত লগইন প্রয়োজন।"
            } else {
                "Authorized Admin or Teacher login is required for this portal mode."
            }
            return Result.failure(SecurityException(msg))
        }
        _uiState.update { it.copy(portalMode = mode) }
        return Result.success(Unit)
    }

    fun selectBottomTab(tab: BottomTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectAcademicSubTab(subTab: AcademicSubTab) {
        _uiState.update { it.copy(selectedAcademicSubTab = subTab) }
    }

    fun updateClassFilter(className: String) {
        val user = _uiState.value.currentUser
        if (user?.role == UserRole.STUDENT && user.className != null) {
            _uiState.update { it.copy(selectedClassFilter = user.className) }
        } else {
            _uiState.update { it.copy(selectedClassFilter = className, selectedSyllabusSubjectFilter = "ALL") }
        }
    }

    fun updateSyllabusSubjectFilter(subject: String) {
        _uiState.update { it.copy(selectedSyllabusSubjectFilter = subject) }
    }

    fun updateResultClassFilter(className: String) {
        _uiState.update { it.copy(selectedResultClassFilter = className) }
    }

    fun updateAdmitCardFilter(className: String) {
        _uiState.update { it.copy(selectedAdmitClassFilter = className) }
    }

    fun updateAdmitCardSearch(query: String) {
        _uiState.update { it.copy(admitCardSearchQuery = query) }
    }

    fun updateStudentDirFilter(className: String) {
        _uiState.update { it.copy(selectedStudentDirClassFilter = className) }
    }

    fun updateStudentDirSearch(query: String) {
        _uiState.update { it.copy(studentSearchQuery = query) }
    }

    fun updateBloodDonorAreaQuery(query: String) {
        _uiState.update { it.copy(bloodDonorAreaQuery = query) }
    }

    fun openModal(modal: ActiveModal) {
        val masterAdminOnly = setOf(
            ActiveModal.SECURITY_REQUESTS,
            ActiveModal.USER_MANAGEMENT,
            ActiveModal.AUDIT_LOG,
            ActiveModal.SCHOOL_SETUP
        )
        if (modal in masterAdminOnly && !_uiState.value.isMasterAdmin) {
            _uiState.update { it.copy(activeModal = ActiveModal.LOGIN, authErrorMessage = null) }
            return
        }
        val directorOrMasterOnly = setOf(
            ActiveModal.EDIT_HERO,
            ActiveModal.EDIT_STATS,
            ActiveModal.EDIT_PRINCIPAL,
            ActiveModal.EDIT_CONTACT
        )
        if (modal in directorOrMasterOnly && !_uiState.value.canEditWebsiteAndFinancials) {
            _uiState.update { it.copy(activeModal = ActiveModal.LOGIN, authErrorMessage = null) }
            return
        }
        if (modal == ActiveModal.ADMIT_CARD && !_uiState.value.isLoggedIn) {
            _uiState.update { it.copy(activeModal = ActiveModal.LOGIN, authErrorMessage = null) }
            return
        }
        if (modal == ActiveModal.QR_ATTENDANCE && !_uiState.value.isStaffOrAdmin) {
            _uiState.update { it.copy(activeModal = ActiveModal.LOGIN, authErrorMessage = null) }
            return
        }
        _uiState.update { it.copy(activeModal = modal, authErrorMessage = null) }
    }

    fun closeModal() {
        _uiState.update { it.copy(activeModal = ActiveModal.NONE, authErrorMessage = null) }
    }

    fun openService(action: ServiceAction) {
        when (action) {
            ServiceAction.EXAM_ROUTINE -> {
                _uiState.update {
                    it.copy(selectedTab = BottomTab.ACADEMIC, selectedAcademicSubTab = AcademicSubTab.ROUTINE, activeModal = ActiveModal.NONE)
                }
            }
            ServiceAction.SYLLABUS -> {
                _uiState.update {
                    it.copy(selectedTab = BottomTab.ACADEMIC, selectedAcademicSubTab = AcademicSubTab.SYLLABUS, activeModal = ActiveModal.NONE)
                }
            }
            ServiceAction.RESULT_SEARCH -> {
                _uiState.update {
                    it.copy(selectedTab = BottomTab.ACADEMIC, selectedAcademicSubTab = AcademicSubTab.RESULT, activeModal = ActiveModal.NONE)
                }
            }
            ServiceAction.ADMIT_CARD -> {
                if (!_uiState.value.isLoggedIn) {
                    openModal(ActiveModal.LOGIN)
                } else {
                    openModal(ActiveModal.ADMIT_CARD)
                }
            }
            ServiceAction.ONLINE_ADMISSION -> openModal(ActiveModal.ADMISSION_FORM)
            ServiceAction.ACADEMIC_CALENDAR -> openModal(ActiveModal.ACADEMIC_CALENDAR)
            ServiceAction.E_LIBRARY -> openModal(ActiveModal.E_LIBRARY)
            ServiceAction.FEES_PAYMENT -> openModal(ActiveModal.FEES_PAYMENT)
            ServiceAction.CLUBS -> openModal(ActiveModal.CLUBS)
            ServiceAction.BLOOD_DONOR -> openModal(ActiveModal.BLOOD_DONORS)
            ServiceAction.EMERGENCY_HELPDESK -> openModal(ActiveModal.EMERGENCY_HELPDESK)
        }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(isUnread = false) })
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateNoticeFilter(category: String) {
        _uiState.update { it.copy(selectedNoticeFilter = category) }
    }

    fun updateTeacherDept(dept: String) {
        _uiState.update { it.copy(selectedTeacherDept = dept) }
    }

    fun updateBloodGroupFilter(group: String) {
        _uiState.update { it.copy(selectedBloodGroupFilter = group) }
    }

    fun updateHeroInfo(
        statusBadgeBn: String,
        statusBadgeEn: String,
        titleBn: String,
        titleEn: String,
        taglineBn: String,
        taglineEn: String
    ): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can edit Hero banner"))
        }
        _uiState.update { state ->
            state.copy(
                heroInfo = state.heroInfo.copy(
                    statusBadgeBn = statusBadgeBn.ifBlank { state.heroInfo.statusBadgeBn },
                    statusBadgeEn = statusBadgeEn.ifBlank { state.heroInfo.statusBadgeEn },
                    titleBn = titleBn.ifBlank { state.heroInfo.titleBn },
                    titleEn = titleEn.ifBlank { state.heroInfo.titleEn },
                    taglineBn = taglineBn.ifBlank { state.heroInfo.taglineBn },
                    taglineEn = taglineEn.ifBlank { state.heroInfo.taglineEn }
                ),
                activeModal = ActiveModal.NONE
            )
        }
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        if (_uiState.value.isMasterAdmin) syncSchoolConfigToCloud()
        return Result.success(Unit)
    }

    fun updateStats(students: String, teachers: String, passRate: String, campusAreaBn: String): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can edit campus statistics"))
        }
        _uiState.update { state ->
            state.copy(
                stats = state.stats.copy(
                    students = students.ifBlank { state.stats.students },
                    teachers = teachers.ifBlank { state.stats.teachers },
                    passRate = passRate.ifBlank { state.stats.passRate },
                    campusAreaBn = campusAreaBn.ifBlank { state.stats.campusAreaBn },
                    campusAreaEn = campusAreaBn.ifBlank { state.stats.campusAreaEn }
                ),
                activeModal = ActiveModal.NONE
            )
        }
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        return Result.success(Unit)
    }

    fun updatePrincipalInfo(nameBn: String, designationBn: String, quoteBn: String): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can edit Principal info"))
        }
        _uiState.update { state ->
            state.copy(
                principalInfo = state.principalInfo.copy(
                    nameBn = nameBn.ifBlank { state.principalInfo.nameBn },
                    designationBn = designationBn.ifBlank { state.principalInfo.designationBn },
                    quoteBn = quoteBn.ifBlank { state.principalInfo.quoteBn }
                ),
                activeModal = ActiveModal.NONE
            )
        }
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        if (_uiState.value.isMasterAdmin) syncSchoolConfigToCloud()
        return Result.success(Unit)
    }

    fun updatePrincipalPhoto(uri: Uri?): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can update Principal photo"))
        }
        _uiState.update { state ->
            state.copy(principalInfo = state.principalInfo.copy(customPhotoUri = uri))
        }
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        return Result.success(Unit)
    }

    fun updateCampusBannerPhoto(uri: Uri?): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can update campus banner"))
        }
        val fallbackUri = boundSchoolId?.let { sid ->
            runCatching {
                Uri.parse(com.example.util.SchoolVisualResources.defaultBannerUriForSchool(sid))
            }.getOrNull()
        }
        _uiState.update { state ->
            state.copy(heroInfo = state.heroInfo.copy(customBannerUri = uri ?: fallbackUri))
        }
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        return Result.success(Unit)
    }

    fun updateContactInfo(
        addressBn: String,
        officePhone: String,
        hotline: String,
        emergencyHelpline: String,
        email: String,
        hoursBn: String
    ): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can edit Contact info"))
        }
        _uiState.update { state ->
            state.copy(
                contactInfo = state.contactInfo.copy(
                    addressBn = addressBn.ifBlank { state.contactInfo.addressBn },
                    officePhone = officePhone.ifBlank { state.contactInfo.officePhone },
                    hotline = hotline.ifBlank { state.contactInfo.hotline },
                    emergencyHelpline = emergencyHelpline.ifBlank { state.contactInfo.emergencyHelpline },
                    email = email.ifBlank { state.contactInfo.email },
                    hoursBn = hoursBn.ifBlank { state.contactInfo.hoursBn }
                ),
                activeModal = ActiveModal.NONE
            )
        }
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        if (_uiState.value.isMasterAdmin) syncSchoolConfigToCloud()
        return Result.success(Unit)
    }

    fun updateSchoolLogoPhoto(uri: Uri?): Result<Unit> {
        val state = _uiState.value
        val actorUid = state.currentUser?.uid
        if (!state.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can update the school logo"))
        }
        val fallbackUri = boundSchoolId?.let { sid ->
            com.example.util.SchoolVisualResources.defaultLogoUriForSchool(sid)
        }
        _uiState.update { current ->
            current.copy(
                schoolConfig = current.schoolConfig.copy(customLogoUri = uri?.toString() ?: fallbackUri)
            )
        }
        repository.recordMasterAudit(actorUid, "SCHOOL_LOGO_UPDATE", uri?.toString() ?: "Reset to Default Emblem")
        refreshFromRepository()
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        return Result.success(Unit)
    }

    fun updateSchoolConfig(
        schoolShortNameBn: String,
        schoolShortNameEn: String,
        schoolFullNameBn: String,
        schoolFullNameEn: String,
        schoolCodePrefix: String,
        locationShortBn: String = _uiState.value.schoolConfig.locationShortBn,
        locationShortEn: String = _uiState.value.schoolConfig.locationShortEn,
        eiinNumber: String = _uiState.value.schoolConfig.eiinNumber,
        establishedYear: String = _uiState.value.schoolConfig.establishedYear,
        bkashNumber: String = _uiState.value.schoolConfig.bkashNumber,
        nagadNumber: String = _uiState.value.schoolConfig.nagadNumber,
        rocketNumber: String = _uiState.value.schoolConfig.rocketNumber,
        principalNameBn: String = _uiState.value.principalInfo.nameBn,
        principalNameEn: String = _uiState.value.principalInfo.nameEn,
        principalDesignationBn: String = _uiState.value.principalInfo.designationBn,
        principalDesignationEn: String = _uiState.value.principalInfo.designationEn,
        addressBn: String = _uiState.value.contactInfo.addressBn,
        addressEn: String = _uiState.value.contactInfo.addressEn,
        officePhone: String = _uiState.value.contactInfo.officePhone,
        hotline: String = _uiState.value.contactInfo.hotline,
        emergencyHelpline: String = _uiState.value.contactInfo.emergencyHelpline,
        email: String = _uiState.value.contactInfo.email,
        hoursBn: String = _uiState.value.contactInfo.hoursBn,
        hoursEn: String = _uiState.value.contactInfo.hoursEn,
        heroTaglineBn: String = _uiState.value.heroInfo.taglineBn,
        heroTaglineEn: String = _uiState.value.heroInfo.taglineEn,
        syncTemplatesAndBanner: Boolean = true
    ): Result<Unit> {
        val state = _uiState.value
        val actorUid = state.currentUser?.uid
        if (!state.isMasterAdmin) {
            return Result.failure(
                SecurityException("Only Master Admin can configure school identity and white-label settings.")
            )
        }
        val cleanFullBn = schoolFullNameBn.trim()
        val cleanFullEn = schoolFullNameEn.trim()
        val cleanShortBn = schoolShortNameBn.trim()
        val cleanShortEn = schoolShortNameEn.trim()
        if (cleanFullBn.isEmpty() && cleanFullEn.isEmpty() && cleanShortBn.isEmpty() && cleanShortEn.isEmpty()) {
            val msg = if (state.isBangla) "অনুগ্রহ করে স্কুলের নাম লিখুন।" else "School name cannot be blank."
            return Result.failure(IllegalArgumentException(msg))
        }

        val resolvedFullEn = cleanFullEn.ifBlank { cleanShortEn.ifBlank { cleanFullBn } }
        val resolvedFullBn = cleanFullBn.ifBlank { cleanShortBn.ifBlank { resolvedFullEn } }
        val resolvedShortEn = cleanShortEn.ifBlank { resolvedFullEn.take(36) }
        val resolvedShortBn = cleanShortBn.ifBlank { resolvedFullBn.take(36) }

        val rawPrefix = schoolCodePrefix.trim().uppercase().filter { it.isLetterOrDigit() }
        val derivedPrefix = rawPrefix.ifBlank {
            resolvedFullEn.split(Regex("\\s+"))
                .mapNotNull { part -> part.firstOrNull()?.takeIf { ch -> ch.isLetterOrDigit() } }
                .joinToString("")
                .uppercase()
                .ifBlank { "SCH" }
        }.take(10)

        val oldPrefix = state.schoolConfig.safeCodePrefix
        val nextConfig = state.schoolConfig.copy(
            schoolShortNameBn = resolvedShortBn.take(80),
            schoolShortNameEn = resolvedShortEn.take(80),
            schoolFullNameBn = resolvedFullBn.take(160),
            schoolFullNameEn = resolvedFullEn.take(160),
            schoolCodePrefix = derivedPrefix,
            locationShortBn = locationShortBn.trim().ifBlank { state.schoolConfig.locationShortBn }.take(80),
            locationShortEn = locationShortEn.trim().ifBlank { state.schoolConfig.locationShortEn }.take(80),
            eiinNumber = eiinNumber.trim().take(40),
            establishedYear = establishedYear.trim().take(20),
            bkashNumber = bkashNumber.trim().ifBlank { state.schoolConfig.bkashNumber }.take(30),
            nagadNumber = nagadNumber.trim().ifBlank { state.schoolConfig.nagadNumber }.take(30),
            rocketNumber = rocketNumber.trim().ifBlank { state.schoolConfig.rocketNumber }.take(30)
        )

        val nextPrincipalNameBn = principalNameBn.trim().ifBlank { state.principalInfo.nameBn }
        val nextPrincipalNameEn = principalNameEn.trim().ifBlank { state.principalInfo.nameEn }
        val nextPrincipalDesBn = principalDesignationBn.trim().ifBlank { state.principalInfo.designationBn }
        val nextPrincipalDesEn = principalDesignationEn.trim().ifBlank { state.principalInfo.designationEn }

        val nextPrincipal = if (syncTemplatesAndBanner) {
            state.principalInfo.copy(
                nameBn = nextPrincipalNameBn,
                nameEn = nextPrincipalNameEn,
                designationBn = nextPrincipalDesBn,
                designationEn = nextPrincipalDesEn,
                fullMessageBn = "প্রিয় শিক্ষার্থী, সম্মানিত অভিভাবক ও শুভানুধ্যায়ী,\n\n$resolvedFullBn-এ আপনাদের সকলকে জানাই আন্তরিক শুভেচ্ছা ও অভিনন্দন। গুণগত, আনন্দময় ও নৈতিক শিক্ষা নিশ্চিত করতে অভিজ্ঞ শিক্ষকমণ্ডলী ও ডিজিটাল পোর্টালের সমন্বয়ে আমরা প্রতিশ্রুতিবদ্ধ।\n\nএই স্মার্ট পোর্টালের মাধ্যমে ভর্তি আবেদন, পরীক্ষার রুটিন, ফলাফল, ফি বিবরণী ও জরুরি নোটিশ সহজেই জানা যাবে।",
                fullMessageEn = "Dear Students, Respected Guardians, and Well-Wishers,\n\nWarmest greetings from $resolvedFullEn. We are dedicated to delivering high-quality, value-driven education supported by experienced faculty and modern digital learning.\n\nThrough this smart campus portal, students and parents can seamlessly access online admissions, exam routines, results, fee statements, and official notices."
            )
        } else {
            state.principalInfo.copy(
                nameBn = nextPrincipalNameBn,
                nameEn = nextPrincipalNameEn,
                designationBn = nextPrincipalDesBn,
                designationEn = nextPrincipalDesEn
            )
        }

        val nextContact = state.contactInfo.copy(
            addressBn = addressBn.trim().ifBlank { state.contactInfo.addressBn },
            addressEn = addressEn.trim().ifBlank { state.contactInfo.addressEn },
            officePhone = officePhone.trim().ifBlank { state.contactInfo.officePhone },
            hotline = hotline.trim().ifBlank { state.contactInfo.hotline },
            emergencyHelpline = emergencyHelpline.trim().ifBlank { state.contactInfo.emergencyHelpline },
            email = email.trim().ifBlank { state.contactInfo.email },
            hoursBn = hoursBn.trim().ifBlank { state.contactInfo.hoursBn },
            hoursEn = hoursEn.trim().ifBlank { state.contactInfo.hoursEn }
        )

        val nextHero = if (syncTemplatesAndBanner) {
            state.heroInfo.copy(
                titleBn = "স্বাগতম $resolvedFullBn",
                titleEn = "Welcome to $resolvedFullEn",
                taglineBn = heroTaglineBn.trim().ifBlank { state.heroInfo.taglineBn },
                taglineEn = heroTaglineEn.trim().ifBlank { state.heroInfo.taglineEn }
            )
        } else {
            state.heroInfo.copy(
                taglineBn = heroTaglineBn.trim().ifBlank { state.heroInfo.taglineBn },
                taglineEn = heroTaglineEn.trim().ifBlank { state.heroInfo.taglineEn }
            )
        }

        val nextSms = if (syncTemplatesAndBanner) {
            state.smsGatewayConfig.copy(
                senderId = "${derivedPrefix}-SCHOOL",
                templateAbsentBn = "প্রিয় অভিভাবক, আজ {date} তারিখে {name} ({class}, রোল {roll}) স্কুলে অনুপস্থিত রয়েছে। — $resolvedShortBn",
                templateAbsentEn = "Dear Parent, {name} ({class}, Roll {roll}) is ABSENT today ({date}). Please contact $resolvedShortEn if needed.",
                templatePresentBn = "প্রিয় অভিভাবক, {name} ({class}, রোল {roll}) আজ {date} তারিখে {time}-এ নিরাপদে স্কুলে উপস্থিত হয়েছে। — $resolvedShortBn",
                templatePresentEn = "Dear Parent, {name} ({class}, Roll {roll}) arrived safely at $resolvedShortEn at {time} on {date}."
            )
        } else {
            state.smsGatewayConfig
        }

        val updatedStudentId = if (state.studentProfile.studentId.startsWith("$oldPrefix-")) {
            "$derivedPrefix-${state.studentProfile.studentId.removePrefix("$oldPrefix-")}"
        } else {
            state.studentProfile.studentId
        }

        _uiState.update { current ->
            current.copy(
                schoolConfig = nextConfig,
                heroInfo = nextHero,
                principalInfo = nextPrincipal,
                contactInfo = nextContact,
                smsGatewayConfig = nextSms,
                studentProfile = current.studentProfile.copy(studentId = updatedStudentId),
                activeModal = ActiveModal.NONE
            )
        }

        repository.recordMasterAudit(actorUid, "SCHOOL_CONFIG_UPDATE", "$resolvedFullEn ($derivedPrefix)")
        refreshFromRepository()
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        syncSchoolConfigToCloud()
        return Result.success(Unit)
    }

    fun lookupResult(rollInput: String, classInput: String) {
        val currentUser = _uiState.value.currentUser
        val trimmedRoll = rollInput.trim()
        val visibleResults = repository.getVisibleResults(currentUser?.uid)
        val matched = visibleResults.find {
            it.roll == trimmedRoll && (classInput.isBlank() || it.className.equals(classInput, ignoreCase = true))
        }
        val outcome = if (matched != null) {
            ResultLookupOutcome(
                found = true,
                studentNameBn = matched.studentNameBn,
                studentNameEn = matched.studentNameEn,
                classLabel = "${matched.className} (${matched.section})",
                roll = matched.roll,
                gpa = matched.gpa,
                grade = matched.grade,
                statusBn = matched.remarksBn,
                statusEn = matched.remarksEn
            )
        } else {
            ResultLookupOutcome(found = false)
        }
        _uiState.update { it.copy(lastResultLookup = outcome) }
    }

    fun selectPortalCategory(category: PortalCategory) {
        _uiState.update { state ->
            val subs = category.subCategories()
            state.copy(
                portalCategory = category,
                portalSubCategory = subs.firstOrNull(),
                portalSearchError = null,
                portalPreview = null
            )
        }
    }

    fun selectPortalSubCategory(subCategory: String) {
        _uiState.update { state ->
            val valid = state.portalCategory.subCategories()
            val chosen = if (subCategory in valid) subCategory else valid.firstOrNull()
            state.copy(
                portalSubCategory = chosen,
                portalSearchError = null
            )
        }
    }

    fun selectPortalClass(className: String) {
        _uiState.update { state ->
            val allowed = state.schoolConfig.effectiveAdmissionClasses
            val validClass = if (className in allowed) className else (allowed.firstOrNull() ?: "Play")
            state.copy(
                portalClass = validClass,
                portalGroup = if (validClass == "Class 9") (state.portalGroup ?: PORTAL_CLASS9_GROUPS.first()) else null,
                portalSearchError = null,
                portalPreview = null
            )
        }
    }

    fun selectPortalGroup(group: String) {
        _uiState.update { state ->
            if (state.portalClass != "Class 9") {
                state.copy(portalGroup = null)
            } else {
                val chosen = if (group in PORTAL_CLASS9_GROUPS) group else PORTAL_CLASS9_GROUPS.first()
                state.copy(portalGroup = chosen, portalSearchError = null)
            }
        }
    }

    fun updatePortalRollInput(roll: String) {
        _uiState.update { it.copy(portalRollInput = roll.take(24), portalSearchError = null) }
    }

    fun searchAcademicPortal(): Result<PortalPreviewRecord> {
        val state = _uiState.value
        val roll = state.portalRollInput.trim()
        if (roll.isEmpty()) {
            val msg = if (state.isBangla) {
                "অনুগ্রহ করে রোল নম্বর লিখুন।"
            } else {
                "Please enter a Roll Number."
            }
            _uiState.update { it.copy(portalSearchError = msg, portalPreview = null) }
            return Result.failure(IllegalArgumentException(msg))
        }
        if (!roll.all { it.isLetterOrDigit() || it == '-' }) {
            val msg = if (state.isBangla) {
                "সঠিক রোল নম্বর দিন (সংখ্যা বা অক্ষর)।"
            } else {
                "Enter a valid Roll Number (digits or letters only)."
            }
            _uiState.update { it.copy(portalSearchError = msg, portalPreview = null) }
            return Result.failure(IllegalArgumentException(msg))
        }

        val category = state.portalCategory
        val allowedSubs = category.subCategories()
        val subCat = if (allowedSubs.isNotEmpty()) {
            state.portalSubCategory?.takeIf { it in allowedSubs } ?: allowedSubs.first()
        } else null

        val allowedPortalClasses = state.schoolConfig.effectiveAdmissionClasses
        val cls = if (state.portalClass in allowedPortalClasses) state.portalClass else (allowedPortalClasses.lastOrNull() ?: "Class 5")
        val group = if (cls == "Class 9") {
            state.portalGroup?.takeIf { it in PORTAL_CLASS9_GROUPS } ?: PORTAL_CLASS9_GROUPS.first()
        } else null

        val user = state.currentUser
        if (user?.role == UserRole.STUDENT &&
            category in listOf(PortalCategory.RESULT, PortalCategory.ADMIT_CARD, PortalCategory.ATTENDANCE)
        ) {
            val rollMismatch = !user.roll.isNullOrBlank() && !user.roll.equals(roll, ignoreCase = true)
            val classMismatch = !user.className.isNullOrBlank() && !user.className.equals(cls, ignoreCase = true)
            if (rollMismatch || classMismatch) {
                val msg = if (state.isBangla) {
                    "শিক্ষার্থীরা শুধুমাত্র নিজ শ্রেণি (${user.className ?: "-"}) ও রোল (${user.roll ?: "-"}) অনুযায়ী তথ্য দেখতে পারবেন।"
                } else {
                    "Access restricted: Students can only view documents for their own Class (${user.className ?: "-"}) and Roll (${user.roll ?: "-"})."
                }
                _uiState.update { it.copy(portalSearchError = msg, portalPreview = null) }
                return Result.failure(SecurityException(msg))
            }
        }

        val preview = buildPortalPreviewRecord(
            state = state,
            category = category,
            subCategory = subCat,
            className = cls,
            groupName = group,
            roll = roll
        )
        _uiState.update { it.copy(portalPreview = preview, portalSearchError = null) }
        return Result.success(preview)
    }

    private fun buildPortalPreviewRecord(
        state: PortalUiState,
        category: PortalCategory,
        subCategory: String?,
        className: String,
        groupName: String?,
        roll: String
    ): PortalPreviewRecord {
        val dirStudent = state.studentsDirectory.find {
            it.roll.equals(roll, ignoreCase = true) && it.className.equals(className, ignoreCase = true)
        }
        val studentNameBn = dirStudent?.nameBn ?: "শিক্ষার্থী (রোল $roll)"
        val studentNameEn = dirStudent?.nameEn ?: "Student (Roll $roll)"
        val studentId = dirStudent?.studentId
            ?: "${state.schoolConfig.safeCodePrefix}-2026-${className.filter { it.isDigit() }.ifBlank { "KG" }}-$roll"
        val classGroupLabel = if (groupName != null) "$className • $groupName" else className
        val seed = (roll.hashCode() and 0x7FFF) + className.length * 7

        return when (category) {
            PortalCategory.ADMISSION -> {
                PortalPreviewRecord(
                    category = category,
                    subCategory = null,
                    className = className,
                    groupName = groupName,
                    rollNumber = roll,
                    studentNameBn = studentNameBn,
                    studentNameEn = studentNameEn,
                    studentId = studentId,
                    titleEn = "Admission Status & Eligibility",
                    titleBn = "ভর্তি আবেদন ও যোগ্যতা বিবরণী",
                    subtitleEn = "$classGroupLabel • Roll/Serial: $roll • Session 2026",
                    subtitleBn = "$classGroupLabel • রোল/সিরিয়াল: $roll • শিক্ষাবর্ষ ২০২৬",
                    statusBadgeEn = "Eligible • Seat Open",
                    statusBadgeBn = "যোগ্য • আসন খালি আছে",
                    metrics = listOf(
                        PortalPreviewMetric("Applicant Roll", "আবেদন রোল", roll),
                        PortalPreviewMetric("Form Fee", "ফরম ফি", "৳ 200"),
                        PortalPreviewMetric("Available Seats", "আসন সংখ্যা", "${32 + (seed % 9)} / 45")
                    ),
                    tableHeadersEn = listOf("Requirement / Step", "Status", "Remarks"),
                    tableHeadersBn = listOf("ধাপ / কাগজপত্র", "অবস্থা", "মন্তব্য"),
                    tableRows = listOf(
                        listOf("Birth Registration Copy", "Required", "Original + 1 Photocopy"),
                        listOf("Passport Size Photos", "Required", "2 Copies (Recent)"),
                        listOf("Guardian NID Copy", "Required", "Father or Mother"),
                        listOf("Previous Academic Record", if (className in listOf("Play", "KG", "Class 1")) "Optional" else "Required", "TC / Progress Report"),
                        listOf("Admission Assessment", "Verified", "Oral & Written Evaluation")
                    ),
                    footerNoteEn = "Submit documents at the school office between 9:00 AM and 2:00 PM.",
                    footerNoteBn = "সকাল ৯টা থেকে দুপুর ২টার মধ্যে স্কুল অফিসে কাগজপত্র জমা দিন।"
                )
            }

            PortalCategory.ADMIT_CARD -> {
                val matchedCard = state.admitCards.find {
                    it.roll.equals(roll, ignoreCase = true) && it.className.equals(className, ignoreCase = true)
                }
                val center = matchedCard?.examCenterEn ?: "${state.schoolConfig.schoolFullNameEn} (Main Campus)"
                val examDates = matchedCard?.examDateRange ?: "01 Dec 2026 – 10 Dec 2026"
                val seatRoom = "Building A, Room ${101 + (seed % 6)}, Seat ${(roll.toIntOrNull() ?: 12)}"
                PortalPreviewRecord(
                    category = category,
                    subCategory = null,
                    className = className,
                    groupName = groupName,
                    rollNumber = roll,
                    studentNameBn = matchedCard?.studentNameBn ?: studentNameBn,
                    studentNameEn = matchedCard?.studentNameEn ?: studentNameEn,
                    studentId = matchedCard?.studentId ?: studentId,
                    titleEn = "Official Examination Admit Card",
                    titleBn = "অফিশিয়াল পরীক্ষার প্রবেশপত্র",
                    subtitleEn = "$classGroupLabel • Roll: $roll • Annual Examination 2026",
                    subtitleBn = "$classGroupLabel • রোল: $roll • বার্ষিক পরীক্ষা ২০২৬",
                    statusBadgeEn = "Approved & Valid",
                    statusBadgeBn = "অনুমোদিত ও বৈধ",
                    metrics = listOf(
                        PortalPreviewMetric("Roll No", "রোল নম্বর", roll),
                        PortalPreviewMetric("Student ID", "শিক্ষার্থী আইডি", matchedCard?.studentId ?: studentId),
                        PortalPreviewMetric("Session", "শিক্ষাবর্ষ", "2026")
                    ),
                    tableHeadersEn = listOf("Field", "Details", "Note"),
                    tableHeadersBn = listOf("বিবরণ", "তথ্য", "নির্দেশনা"),
                    tableRows = listOf(
                        listOf("Examinee Name", matchedCard?.studentNameEn ?: studentNameEn, matchedCard?.studentNameBn ?: studentNameBn),
                        listOf("Class & Group", classGroupLabel, matchedCard?.section ?: "Section A"),
                        listOf("Exam Dates", examDates, "10:00 AM Reporting"),
                        listOf("Exam Center", center, seatRoom),
                        listOf("Hall Rule", "Admit Card + School ID", "Electronic devices prohibited")
                    ),
                    footerNoteEn = "Arrive at the examination hall 15 minutes before the scheduled start time.",
                    footerNoteBn = "পরীক্ষা শুরুর অন্তত ১৫ মিনিট পূর্বে পরীক্ষার হলে উপস্থিত থাকুন।"
                )
            }

            PortalCategory.EXAM_ROUTINE -> {
                val examTitle = subCategory ?: "1st Term"
                val classRoutines = state.examRoutines.filter { it.className.equals(className, ignoreCase = true) }
                val rows = if (classRoutines.isNotEmpty() && groupName == null) {
                    classRoutines.map { listOf(it.dateEn, it.subjectEn, it.timeEn, it.roomEn) }
                } else {
                    groupSubjectsFor(className, groupName).mapIndexed { idx, subj ->
                        val dayNum = 5 + idx * 2
                        val dayStr = String.format("%02d Dec 2026", dayNum)
                        listOf(dayStr, subj, "10:00 AM - 12:30 PM", "Room ${201 + idx}")
                    }
                }
                PortalPreviewRecord(
                    category = category,
                    subCategory = examTitle,
                    className = className,
                    groupName = groupName,
                    rollNumber = roll,
                    studentNameBn = studentNameBn,
                    studentNameEn = studentNameEn,
                    studentId = studentId,
                    titleEn = "$examTitle Exam Routine",
                    titleBn = "$examTitle পরীক্ষার রুটিন",
                    subtitleEn = "$classGroupLabel • Roll: $roll • $examTitle Schedule",
                    subtitleBn = "$classGroupLabel • রোল: $roll • $examTitle সময়সূচি",
                    statusBadgeEn = "$examTitle • Published",
                    statusBadgeBn = "$examTitle • প্রকাশিত",
                    metrics = listOf(
                        PortalPreviewMetric("Exam Type", "পরীক্ষার ধরন", examTitle),
                        PortalPreviewMetric("Total Papers", "মোট বিষয়", rows.size.toString()),
                        PortalPreviewMetric("Start Time", "শুরুর সময়", "10:00 AM")
                    ),
                    tableHeadersEn = listOf("Date", "Subject", "Time", "Room"),
                    tableHeadersBn = listOf("তারিখ", "বিষয়", "সময়", "কক্ষ"),
                    tableRows = rows,
                    footerNoteEn = "Bring Admit Card, pen, and geometry box. Non-programmable calculator only.",
                    footerNoteBn = "প্রবেশপত্র, কলম ও জ্যামিতি বক্স সাথে আনতে হবে।"
                )
            }

            PortalCategory.SYLLABUS -> {
                val realSyllabi = state.syllabi.filter { it.className.equals(className, ignoreCase = true) }
                val rows = if (realSyllabi.isNotEmpty() && groupName == null) {
                    realSyllabi.map { listOf(it.subjectEn, it.term, it.chaptersEn) }
                } else {
                    groupSubjectsFor(className, groupName).mapIndexed { idx, subj ->
                        listOf(subj, "2026 Full Plan", "Chapters 1–${4 + (idx % 4)} • Core Exercises & Practical")
                    }
                }
                PortalPreviewRecord(
                    category = category,
                    subCategory = null,
                    className = className,
                    groupName = groupName,
                    rollNumber = roll,
                    studentNameBn = studentNameBn,
                    studentNameEn = studentNameEn,
                    studentId = studentId,
                    titleEn = "Academic Syllabus Outline",
                    titleBn = "পাঠ্যসূচি ও সিলেবাস",
                    subtitleEn = "$classGroupLabel • Roll: $roll • Academic Year 2026",
                    subtitleBn = "$classGroupLabel • রোল: $roll • শিক্ষাবর্ষ ২০২৬",
                    statusBadgeEn = "Updated 2026",
                    statusBadgeBn = "হালনাগাদ ২০২৬",
                    metrics = listOf(
                        PortalPreviewMetric("Class", "শ্রেণি", className),
                        PortalPreviewMetric("Group", "বিভাগ", groupName ?: "General"),
                        PortalPreviewMetric("Subjects", "বিষয়সমূহ", rows.size.toString())
                    ),
                    tableHeadersEn = listOf("Subject", "Term", "Chapters & Scope"),
                    tableHeadersBn = listOf("বিষয়", "টার্ম", "অধ্যায় ও বিবরণ"),
                    tableRows = rows,
                    footerNoteEn = "Follow textbook board exercises alongside teacher class notes.",
                    footerNoteBn = "পাঠ্যবইয়ের অনুশীলনীর পাশাপাশি শ্রেণি নোট অনুসরণ করুন।"
                )
            }

            PortalCategory.ATTENDANCE -> {
                val totalDays = 180
                val absentDays = 3 + (seed % 8)
                val leaveDays = 1 + (seed % 3)
                val presentDays = totalDays - absentDays - leaveDays
                val pct = String.format("%.1f%%", (presentDays * 100.0) / totalDays)
                val standingEn = if (presentDays >= 165) "Regular • Good Standing" else "Needs Improvement"
                val standingBn = if (presentDays >= 165) "নিয়মিত • সন্তোষজনক" else "উপস্থিতি বাড়ানো প্রয়োজন"
                val monthlyRows = listOf(
                    listOf("July 2026", "24", "${22 + (seed % 2)}", "${2 - (seed % 2)}", "${91 + (seed % 6)}%"),
                    listOf("August 2026", "23", "22", "1", "95.7%"),
                    listOf("September 2026", "25", "${23 + (seed % 2)}", "${2 - (seed % 2)}", "${92 + (seed % 5)}%"),
                    listOf("October 2026", "24", "23", "1", "95.8%"),
                    listOf("November 2026", "22", "21", "1", "95.5%")
                )
                PortalPreviewRecord(
                    category = category,
                    subCategory = null,
                    className = className,
                    groupName = groupName,
                    rollNumber = roll,
                    studentNameBn = studentNameBn,
                    studentNameEn = studentNameEn,
                    studentId = studentId,
                    titleEn = "Attendance Summary & Record",
                    titleBn = "উপস্থিতি সারাংশ ও রেকর্ড",
                    subtitleEn = "$classGroupLabel • Roll: $roll • Term 2026",
                    subtitleBn = "$classGroupLabel • রোল: $roll • শিক্ষাবর্ষ ২০২৬",
                    statusBadgeEn = standingEn,
                    statusBadgeBn = standingBn,
                    metrics = listOf(
                        PortalPreviewMetric("Total Days", "মোট কার্যদিবস", "$totalDays"),
                        PortalPreviewMetric("Present", "উপস্থিত", "$presentDays"),
                        PortalPreviewMetric("Absent / Leave", "অনুপস্থিত/ছুটি", "$absentDays / $leaveDays"),
                        PortalPreviewMetric("Attendance Rate", "উপস্থিতির হার", pct)
                    ),
                    tableHeadersEn = listOf("Month", "Working", "Present", "Absent", "Rate"),
                    tableHeadersBn = listOf("মাস", "কার্যদিবস", "উপস্থিত", "অনুপস্থিত", "হার"),
                    tableRows = monthlyRows,
                    footerNoteEn = "Minimum 75% attendance is required to sit for the Final Examination.",
                    footerNoteBn = "বার্ষিক পরীক্ষায় অংশগ্রহণের জন্য ন্যূনতম ৭৫% উপস্থিতি বাধ্যতামূলক।"
                )
            }

            PortalCategory.RESULT -> {
                val examTerm = subCategory ?: "1st Term"
                val matchedResult = state.studentResults.find {
                    it.roll.equals(roll, ignoreCase = true) && it.className.equals(className, ignoreCase = true)
                }
                if (matchedResult != null && groupName == null) {
                    val rows = matchedResult.subjectMarks.map {
                        listOf(it.subjectEn, "${it.obtainedMarks}/${it.fullMarks}", it.grade, String.format("%.2f", it.gpa))
                    }
                    PortalPreviewRecord(
                        category = category,
                        subCategory = examTerm,
                        className = className,
                        groupName = groupName,
                        rollNumber = roll,
                        studentNameBn = matchedResult.studentNameBn,
                        studentNameEn = matchedResult.studentNameEn,
                        studentId = matchedResult.studentId,
                        titleEn = "$examTerm Academic Result",
                        titleBn = "$examTerm একাডেমিক ফলাফল",
                        subtitleEn = "$classGroupLabel • Roll: $roll • ${matchedResult.examName}",
                        subtitleBn = "$classGroupLabel • রোল: $roll • ${matchedResult.examName}",
                        statusBadgeEn = "Passed • GPA ${matchedResult.gpa} (${matchedResult.grade})",
                        statusBadgeBn = "উত্তীর্ণ • জিপিএ ${matchedResult.gpa} (${matchedResult.grade})",
                        metrics = listOf(
                            PortalPreviewMetric("Total Marks", "মোট নম্বর", "${matchedResult.totalMarks}/${matchedResult.totalFullMarks}"),
                            PortalPreviewMetric("GPA", "জিপিএ", matchedResult.gpa),
                            PortalPreviewMetric("Grade / Pos", "গ্রেড / স্থান", "${matchedResult.grade} (${matchedResult.position})")
                        ),
                        tableHeadersEn = listOf("Subject", "Marks", "Grade", "GPA"),
                        tableHeadersBn = listOf("বিষয়", "নম্বর", "গ্রেড", "জিপিএ"),
                        tableRows = rows,
                        footerNoteEn = matchedResult.remarksEn,
                        footerNoteBn = matchedResult.remarksBn
                    )
                } else {
                    val subjects = groupSubjectsFor(className, groupName)
                    val rows = subjects.mapIndexed { idx, subj ->
                        val mark = 74 + ((seed + idx * 5) % 23)
                        val (grade, gp) = when {
                            mark >= 80 -> "A+" to "5.00"
                            mark >= 70 -> "A" to "4.00"
                            mark >= 60 -> "A-" to "3.50"
                            else -> "B" to "3.00"
                        }
                        listOf(subj, "$mark / 100", grade, gp)
                    }
                    val totalGot = subjects.indices.sumOf { idx -> 74 + ((seed + idx * 5) % 23) }
                    val totalMax = subjects.size * 100
                    val avgGpa = String.format("%.2f", rows.map { it[3].toDouble() }.average())
                    val overallGrade = if (avgGpa.toDouble() >= 4.90) "A+" else if (avgGpa.toDouble() >= 4.0) "A" else "A-"
                    PortalPreviewRecord(
                        category = category,
                        subCategory = examTerm,
                        className = className,
                        groupName = groupName,
                        rollNumber = roll,
                        studentNameBn = studentNameBn,
                        studentNameEn = studentNameEn,
                        studentId = studentId,
                        titleEn = "$examTerm Result Marksheet",
                        titleBn = "$examTerm ফলাফল ও নম্বরপত্র",
                        subtitleEn = "$classGroupLabel • Roll: $roll • $examTerm Examination",
                        subtitleBn = "$classGroupLabel • রোল: $roll • $examTerm পরীক্ষা",
                        statusBadgeEn = "Passed • GPA $avgGpa ($overallGrade)",
                        statusBadgeBn = "উত্তীর্ণ • জিপিএ $avgGpa ($overallGrade)",
                        metrics = listOf(
                            PortalPreviewMetric("Total Marks", "মোট নম্বর", "$totalGot / $totalMax"),
                            PortalPreviewMetric("GPA", "জিপিএ", avgGpa),
                            PortalPreviewMetric("Grade", "গ্রেড", overallGrade)
                        ),
                        tableHeadersEn = listOf("Subject", "Marks", "Grade", "GPA"),
                        tableHeadersBn = listOf("বিষয়", "নম্বর", "গ্রেড", "জিপিএ"),
                        tableRows = rows,
                        footerNoteEn = "Published by Examination Control Board, ${state.schoolConfig.schoolFullNameEn}.",
                        footerNoteBn = "পরীক্ষা নিয়ন্ত্রণ বোর্ড, ${state.schoolConfig.schoolFullNameBn} কর্তৃক প্রকাশিত।"
                    )
                }
            }

            PortalCategory.BLOOD_DONATE -> {
                val bloodGroup = dirStudent?.bloodGroup ?: BLOOD_GROUPS[seed % BLOOD_GROUPS.size]
                val donorRows = state.bloodDonors.take(4).map {
                    listOf(it.nameEn, it.bloodGroup, it.areaEn, if (it.available) "Available" else "Busy")
                }
                PortalPreviewRecord(
                    category = category,
                    subCategory = null,
                    className = className,
                    groupName = groupName,
                    rollNumber = roll,
                    studentNameBn = studentNameBn,
                    studentNameEn = studentNameEn,
                    studentId = studentId,
                    titleEn = "Campus Blood Donation Record",
                    titleBn = "ক্যাম্পাস রক্তদান ও ডোনার তথ্য",
                    subtitleEn = "$classGroupLabel • Roll: $roll • Medical Blood Bank",
                    subtitleBn = "$classGroupLabel • রোল: $roll • মেডিক্যাল ব্লাড ব্যাংক",
                    statusBadgeEn = "Blood Group: $bloodGroup",
                    statusBadgeBn = "রক্তের গ্রুপ: $bloodGroup",
                    metrics = listOf(
                        PortalPreviewMetric("Blood Group", "রক্তের গ্রুপ", bloodGroup),
                        PortalPreviewMetric("Active Donors", "সক্রিয় ডোনার", "${state.bloodDonors.count { it.available }}"),
                        PortalPreviewMetric("Helpline", "হেল্পলাইন", state.contactInfo.officePhone)
                    ),
                    tableHeadersEn = listOf("Donor Name", "Group", "Area", "Status"),
                    tableHeadersBn = listOf("রক্তদাতার নাম", "গ্রুপ", "এলাকা", "অবস্থা"),
                    tableRows = donorRows,
                    footerNoteEn = "Guardian consent and medical screening are mandatory for campus blood donation.",
                    footerNoteBn = "অভিভাবকের সম্মতি ও স্বাস্থ্য পরীক্ষা ব্যতীত রক্তদান অনুমোদিত নয়।"
                )
            }
        }
    }

    private fun groupSubjectsFor(className: String, groupName: String?): List<String> = when {
        className == "Class 9" && groupName == "Science" ->
            listOf("Bangla", "English", "General Math", "Physics", "Chemistry", "Biology", "Higher Math")
        className == "Class 9" && groupName == "Humanities" ->
            listOf("Bangla", "English", "General Math", "History & Civilization", "Civics", "Geography", "Economics")
        className == "Class 9" && groupName == "Commerce" ->
            listOf("Bangla", "English", "General Math", "Accounting", "Finance & Banking", "Business Ent.", "General Science")
        className in listOf("Play", "KG") ->
            listOf("Bangla Rhymes & Letters", "English Phonics", "Basic Numbers", "Drawing & Craft")
        className in listOf("Class 1", "Class 2", "Class 3", "Class 4", "Class 5") ->
            listOf("Bangla", "English", "Mathematics", "Elementary Science", "Religion & Ethics")
        else ->
            listOf("Bangla", "English", "Mathematics", "General Science", "Bangladesh & Global Studies", "ICT")
    }

    fun payFee(feeId: String): Result<Unit> {
        val res = repository.payFee(_uiState.value.currentUser?.uid, feeId)
        return res.map { updated ->
            _uiState.update { it.copy(feeRecords = updated) }
            notifyIsolatedPersist()
        }
    }

    fun selectFeePortalClass(className: String) {
        _uiState.update { state ->
            val allowed = state.schoolConfig.effectiveAdmissionClasses
            val validClass = if (className in allowed) className else (allowed.firstOrNull() ?: "Play")
            state.copy(
                feePortalClass = validClass,
                feePortalGroup = if (validClass == "Class 9") (state.feePortalGroup ?: PORTAL_CLASS9_GROUPS.first()) else null,
                feePaymentError = null
            )
        }
    }

    fun selectFeePortalGroup(group: String) {
        _uiState.update { state ->
            if (state.feePortalClass != "Class 9") {
                state.copy(feePortalGroup = null)
            } else {
                val chosen = if (group in PORTAL_CLASS9_GROUPS) group else PORTAL_CLASS9_GROUPS.first()
                state.copy(feePortalGroup = chosen, feePaymentError = null)
            }
        }
    }

    fun updateFeeRollOrNameInput(value: String) {
        _uiState.update { it.copy(feeRollOrNameInput = value.take(60), feePaymentError = null) }
    }

    fun toggleFeeCatalogItem(feeId: String) {
        _uiState.update { state ->
            val next = state.feeSelectedIds.toMutableSet()
            if (feeId in next) next.remove(feeId) else next.add(feeId)
            state.copy(feeSelectedIds = next, feePaymentError = null)
        }
    }

    fun selectPaymentMethod(method: MobilePaymentMethod) {
        _uiState.update { it.copy(selectedPaymentMethod = method, feePaymentError = null) }
    }

    fun clearFeePaymentError() {
        _uiState.update { it.copy(feePaymentError = null) }
    }

    fun calculateSelectedFeesTotal(selectedIds: Set<String> = _uiState.value.feeSelectedIds): Int {
        return DEFAULT_SCHOOL_FEE_CATALOG
            .filter { it.id in selectedIds }
            .sumOf { it.amountBdt }
    }

    fun confirmMobileFeePayment(trxIdInput: String): Result<FeePaymentReceipt> {
        val state = _uiState.value
        if (!state.canEditWebsiteAndFinancials) {
            val msg = if (state.isBangla) {
                "শুধুমাত্র মাস্টার অ্যাডমিন বা পরিচালক ফি পেমেন্ট নিশ্চিত ও রসিদ অনুমোদন করতে পারবেন।"
            } else {
                "Only Master Admin or Director can confirm fee payments and issue receipts."
            }
            _uiState.update { it.copy(feePaymentError = msg) }
            return Result.failure(SecurityException(msg))
        }
        val studentInput = state.feeRollOrNameInput.trim()
        if (studentInput.isEmpty()) {
            val msg = if (state.isBangla) {
                "অনুগ্রহ করে শিক্ষার্থীর রোল নম্বর বা নাম লিখুন।"
            } else {
                "Please enter Roll Number or Student Name."
            }
            _uiState.update { it.copy(feePaymentError = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        val selectedFees = DEFAULT_SCHOOL_FEE_CATALOG.filter { it.id in state.feeSelectedIds }
        if (selectedFees.isEmpty()) {
            val msg = if (state.isBangla) {
                "অনুগ্রহ করে অন্তত একটি ফি আইটেম নির্বাচন করুন।"
            } else {
                "Please select at least one fee item."
            }
            _uiState.update { it.copy(feePaymentError = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }
        val cleanTrx = trxIdInput.trim().uppercase()
        if (cleanTrx.length < 6 || !cleanTrx.all { it.isLetterOrDigit() || it == '-' }) {
            val msg = if (state.isBangla) {
                "সঠিক Transaction ID (TrxID) লিখুন (কমপক্ষে ৬ অক্ষর)।"
            } else {
                "Enter a valid Transaction ID (TrxID, minimum 6 characters)."
            }
            _uiState.update { it.copy(feePaymentError = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }

        val total = selectedFees.sumOf { it.amountBdt }
        val receiptNo = "${state.schoolConfig.safeCodePrefix}-RCP-${(100000..999999).random()}"
        val timestamp = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.ENGLISH)
            .format(java.util.Date())
        val receipt = FeePaymentReceipt(
            receiptNo = receiptNo,
            studentNameOrRoll = studentInput,
            className = state.feePortalClass,
            groupName = if (state.feePortalClass == "Class 9") state.feePortalGroup else null,
            selectedFees = selectedFees,
            totalAmountBdt = total,
            paymentMethod = state.selectedPaymentMethod,
            transactionId = cleanTrx,
            paidAt = timestamp
        )
        _uiState.update {
            it.copy(
                feePaymentReceipts = listOf(receipt) + it.feePaymentReceipts,
                latestFeeReceipt = receipt,
                feePaymentError = null
            )
        }
        notifyIsolatedPersist()
        val uid = activeGoogleUid?.takeIf { it.isNotBlank() }
        val sync = cloudSync
        if (uid != null && sync != null) {
            viewModelScope.launch {
                sync.addSavedRecord(
                    userId = uid,
                    title = "Fee Receipt $receiptNo (৳$total)",
                    category = "NOTE",
                    details = "${receipt.paymentMethod.labelEn} TrxID: $cleanTrx • ${receipt.className} • $studentInput",
                    className = receipt.className
                )
            }
        }
        return Result.success(receipt)
    }

    fun toggleClubMembership(clubId: String): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can update club membership"))
        }
        _uiState.update { state ->
            state.copy(
                clubs = state.clubs.map { club ->
                    if (club.id == clubId) {
                        val nextJoined = !club.joined
                        club.copy(
                            joined = nextJoined,
                            membersCount = if (nextJoined) club.membersCount + 1 else (club.membersCount - 1).coerceAtLeast(0)
                        )
                    } else club
                }
            )
        }
        return Result.success(Unit)
    }

    fun toggleBloodDonorConsent(consented: Boolean): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can modify blood donor registry"))
        }
        _uiState.update { state ->
            state.copy(studentProfile = state.studentProfile.copy(isBloodDonorConsented = consented))
        }
        val profile = _uiState.value.studentProfile
        val defaultArea = _uiState.value.schoolConfig.locationShortBn.ifBlank { "মেইন ক্যাম্পাস" }
        if (consented && profile.emergencyPhone.isNotBlank()) {
            registerBloodDonor(
                name = profile.nameBn,
                bloodGroup = profile.bloodGroup,
                phone = profile.emergencyPhone,
                area = defaultArea
            )
        }
        return Result.success(Unit)
    }

    fun registerBloodDonor(name: String, bloodGroup: String, phone: String, area: String): Result<Unit> {
        val state = _uiState.value
        if (!state.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can add blood donors"))
        }
        if (name.isBlank() || phone.isBlank()) {
            return Result.failure(IllegalArgumentException("Name and phone are required"))
        }
        val locBn = state.schoolConfig.locationShortBn.ifBlank { "মেইন" }
        val locEn = state.schoolConfig.locationShortEn.ifBlank { "Main" }
        val newDonor = BloodDonorItem(
            id = "donor_${System.currentTimeMillis()}",
            nameBn = name.trim(),
            nameEn = name.trim(),
            bloodGroup = bloodGroup.takeIf { it in BLOOD_GROUPS } ?: "A+",
            roleBn = "নিবন্ধিত স্বেচ্ছাসেবী",
            roleEn = "Registered Volunteer",
            areaBn = area.ifBlank { "$locBn ক্যাম্পাস" },
            areaEn = area.ifBlank { "$locEn Campus" },
            phone = phone.trim(),
            available = true,
            consented = true,
            verified = false
        )
        _uiState.update { current ->
            current.copy(bloodDonors = listOf(newDonor) + current.bloodDonors)
        }
        if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
            viewModelScope.launch { cloudSync.upsertBloodDonor(newDonor) }
        }
        return Result.success(Unit)
    }

    fun postBloodRequest(
        patientName: String,
        bloodGroup: String,
        unitsNeeded: String,
        hospitalOrArea: String,
        contactPhone: String,
        urgency: String
    ): Result<Unit> {
        val state = _uiState.value
        if (!state.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can post blood requests"))
        }
        if (patientName.isBlank() || contactPhone.isBlank()) {
            return Result.failure(IllegalArgumentException("Patient name and phone are required"))
        }
        val locEn = state.schoolConfig.locationShortEn.ifBlank { "Main Campus" }
        val req = BloodRequestItem(
            id = "breq_${System.currentTimeMillis()}",
            patientName = patientName.trim(),
            bloodGroup = bloodGroup.takeIf { it in BLOOD_GROUPS } ?: "A+",
            unitsNeeded = unitsNeeded.ifBlank { "1 Bag" },
            area = hospitalOrArea.ifBlank { "$locEn / Campus" },
            contactPhone = contactPhone.trim(),
            urgency = urgency.ifBlank { "Urgent" },
            createdAt = "Just now",
            status = "OPEN"
        )
        _uiState.update { state ->
            state.copy(bloodRequests = listOf(req) + state.bloodRequests)
        }
        if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
            viewModelScope.launch { cloudSync.addBloodRequest(req) }
        }
        return Result.success(Unit)
    }

    fun submitAdmissionApplication(
        studentName: String,
        applyingClass: String,
        groupName: String?,
        guardianName: String,
        phone: String
    ): Result<String> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can record admission applications"))
        }
        val allowedAdmission = _uiState.value.schoolConfig.effectiveAdmissionClasses
        if (applyingClass !in allowedAdmission) {
            return Result.failure(IllegalArgumentException("Admission for $applyingClass is not available in this school."))
        }
        val ref = "ADM-2026-${(1000..9999).random()}"
        val timestamp = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH)
            .format(java.util.Date())
        val trackRecord = AdmissionTrackingRecord(
            trackingId = ref,
            studentName = studentName.trim(),
            applyingClass = applyingClass,
            groupName = if (applyingClass == "Class 9") groupName else null,
            guardianName = guardianName.trim(),
            phone = phone.trim(),
            submittedAt = timestamp,
            statusEn = "Submitted • Pending Verification",
            statusBn = "জমা হয়েছে • যাচাইাধীন"
        )
        _uiState.update {
            it.copy(admissionTrackingRecords = listOf(trackRecord) + it.admissionTrackingRecords)
        }
        notifyIsolatedPersist()
        val uid = activeGoogleUid?.takeIf { it.isNotBlank() }
        val sync = cloudSync
        if (uid != null && sync != null) {
            viewModelScope.launch {
                val clsLabel = if (applyingClass == "Class 9" && !groupName.isNullOrBlank()) {
                    "$applyingClass ($groupName)"
                } else applyingClass
                sync.addSavedRecord(
                    userId = uid,
                    title = "Admission $ref: ${studentName.trim()}",
                    category = "ADMISSION",
                    details = "Class: $clsLabel • Guardian: ${guardianName.trim()} • Phone: ${phone.trim()}",
                    className = applyingClass
                )
            }
        }
        return Result.success(ref)
    }

    fun addNotice(titleBn: String, bodyBn: String, categoryBn: String, isUrgent: Boolean): Result<Unit> {
        if (!_uiState.value.isStaffOrAdmin) {
            return Result.failure(SecurityException("Staff or Admin access required to publish notices"))
        }
        if (titleBn.isBlank()) {
            return Result.failure(IllegalArgumentException("Notice title is required"))
        }
        val newNotice = NoticeItem(
            id = "notice_${System.currentTimeMillis()}",
            titleBn = titleBn.trim(),
            titleEn = titleBn.trim(),
            bodyBn = bodyBn.ifBlank { titleBn.trim() },
            bodyEn = bodyBn.ifBlank { titleBn.trim() },
            dateBn = "আজ",
            dateEn = "Today",
            categoryBn = categoryBn,
            categoryEn = categoryBn,
            isUrgent = isUrgent
        )
        _uiState.update { state ->
            state.copy(
                notices = listOf(newNotice) + state.notices,
                notifications = listOf(
                    NotificationEntry(
                        id = "notif_${System.currentTimeMillis()}",
                        titleBn = "নতুন নোটিশ: ${titleBn.trim()}",
                        titleEn = "New Notice: ${titleBn.trim()}",
                        timeBn = "এইমাত্র",
                        timeEn = "Just now",
                        isUnread = true
                    )
                ) + state.notifications
            )
        }
        notifyIsolatedPersist()
        if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
            viewModelScope.launch { cloudSync.upsertNotice(newNotice) }
        }
        return Result.success(Unit)
    }

    fun deleteNotice(noticeId: String): Result<Unit> {
        if (!_uiState.value.isStaffOrAdmin) {
            return Result.failure(SecurityException("Staff or Admin access required to delete notices"))
        }
        _uiState.update { state ->
            state.copy(notices = state.notices.filterNot { it.id == noticeId })
        }
        notifyIsolatedPersist()
        if (cloudSync != null && !activeGoogleUid.isNullOrBlank()) {
            viewModelScope.launch { cloudSync.deleteNotice(noticeId) }
        }
        return Result.success(Unit)
    }

    fun submitInquiry(senderName: String, message: String): Result<Unit> {
        if (!_uiState.value.canEditWebsiteAndFinancials) {
            return Result.failure(SecurityException("Only Master Admin or Director can submit portal inquiries"))
        }
        _uiState.update {
            it.copy(
                lastSubmittedMessage = senderName,
                activeModal = ActiveModal.NONE
            )
        }
        val uid = activeGoogleUid?.takeIf { it.isNotBlank() }
        val sync = cloudSync
        if (uid != null && sync != null && senderName.isNotBlank() && message.isNotBlank()) {
            viewModelScope.launch {
                sync.addSavedRecord(
                    userId = uid,
                    title = "Inquiry: ${senderName.trim()}",
                    category = "FEEDBACK",
                    details = message.trim()
                )
            }
        }
        return Result.success(Unit)
    }

    // ==================== Smart QR ID Card & Auto-Attendance + Auto Parent SMS ====================

    private val smsHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun setQrAttendanceDate(dateIso: String) {
        val clean = dateIso.trim().take(20)
        if (clean.isNotEmpty()) {
            _uiState.update { it.copy(qrAttendanceDateIso = clean, lastQrScanBanner = null) }
        }
    }

    fun setQrAttendanceClassFilter(className: String) {
        _uiState.update { it.copy(qrAttendanceClassFilter = className) }
    }

    fun clearLastQrScanBanner() {
        _uiState.update { it.copy(lastQrScanBanner = null) }
    }

    fun getFilteredDirectoryStudents(state: PortalUiState = _uiState.value): List<StudentDirectoryItem> {
        return if (state.qrAttendanceClassFilter == "ALL") {
            state.studentsDirectory
        } else {
            state.studentsDirectory.filter {
                it.className.equals(state.qrAttendanceClassFilter, ignoreCase = true)
            }
        }
    }

    fun getPresentRecordsForDate(state: PortalUiState = _uiState.value): List<AttendanceScanRecord> {
        return state.attendanceScanRecords.filter {
            it.dateIso == state.qrAttendanceDateIso && it.status == QrAttendanceStatus.PRESENT
        }
    }

    fun getScanRecordForStudentToday(studentId: String, state: PortalUiState = _uiState.value): AttendanceScanRecord? {
        return getPresentRecordsForDate(state).firstOrNull {
            it.studentId.equals(studentId, ignoreCase = true)
        }
    }

    fun getPresentStudentsForFilter(state: PortalUiState = _uiState.value): List<StudentDirectoryItem> {
        val presentIds = getPresentRecordsForDate(state).map { it.studentId.uppercase() }.toSet()
        return getFilteredDirectoryStudents(state).filter { it.studentId.uppercase() in presentIds }
    }

    fun getAbsentStudentsForFilter(state: PortalUiState = _uiState.value): List<StudentDirectoryItem> {
        val presentIds = getPresentRecordsForDate(state).map { it.studentId.uppercase() }.toSet()
        return getFilteredDirectoryStudents(state).filter { it.studentId.uppercase() !in presentIds }
    }

    fun recordQrAttendanceScan(
        rawQrPayload: String,
        method: String = "QR Camera"
    ): Result<QrScanResultBanner> {
        val state = _uiState.value
        if (!state.isStaffOrAdmin) {
            return Result.failure(SecurityException("Only Master Admin, Director, or Teacher can scan QR attendance"))
        }
        val parsed = QrCodeHelper.decodeStudentQrPayload(rawQrPayload)
            ?: return Result.failure(
                IllegalArgumentException(
                    if (state.isBangla) "অবৈধ QR কোড ডেটা" else "Invalid QR code payload"
                )
            )

        val matchedStudent = state.studentsDirectory.firstOrNull { stu ->
            (parsed.studentId.isNotBlank() && stu.studentId.equals(parsed.studentId, ignoreCase = true)) ||
                (parsed.roll.isNotBlank() && parsed.className.isNotBlank() &&
                    stu.roll.equals(parsed.roll, ignoreCase = true) &&
                    stu.className.equals(parsed.className, ignoreCase = true))
        } ?: return Result.failure(
            IllegalArgumentException(
                if (state.isBangla) "শিক্ষার্থী তালিকাভুক্ত নয় (${parsed.studentId.ifBlank { parsed.roll }})"
                else "Student not found in directory (${parsed.studentId.ifBlank { parsed.roll }})"
            )
        )

        val existingRecord = getScanRecordForStudentToday(matchedStudent.studentId, state)
        if (existingRecord != null) {
            val duplicateBanner = QrScanResultBanner(
                studentId = matchedStudent.studentId,
                studentNameBn = matchedStudent.nameBn,
                studentNameEn = matchedStudent.nameEn,
                className = matchedStudent.className,
                groupName = matchedStudent.resolvedGroupName(),
                roll = matchedStudent.roll,
                guardianPhone = matchedStudent.emergencyPhone,
                timestampLabel = existingRecord.timestampLabel,
                isDuplicateToday = true
            )
            _uiState.update { it.copy(lastQrScanBanner = duplicateBanner) }
            return Result.success(duplicateBanner)
        }

        val nowTime = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        val newRecord = AttendanceScanRecord(
            id = "att_${matchedStudent.studentId}_${System.currentTimeMillis()}",
            dateIso = state.qrAttendanceDateIso,
            studentId = matchedStudent.studentId,
            studentNameBn = matchedStudent.nameBn,
            studentNameEn = matchedStudent.nameEn,
            className = matchedStudent.className,
            groupName = matchedStudent.resolvedGroupName(),
            roll = matchedStudent.roll,
            guardianPhone = matchedStudent.emergencyPhone,
            status = QrAttendanceStatus.PRESENT,
            timestampLabel = nowTime,
            scanMethod = method
        )
        val banner = QrScanResultBanner(
            studentId = matchedStudent.studentId,
            studentNameBn = matchedStudent.nameBn,
            studentNameEn = matchedStudent.nameEn,
            className = matchedStudent.className,
            groupName = matchedStudent.resolvedGroupName(),
            roll = matchedStudent.roll,
            guardianPhone = matchedStudent.emergencyPhone,
            timestampLabel = nowTime,
            isDuplicateToday = false
        )

        _uiState.update { current ->
            current.copy(
                attendanceScanRecords = listOf(newRecord) + current.attendanceScanRecords,
                lastQrScanBanner = banner
            )
        }
        notifyIsolatedPersist()
        return Result.success(banner)
    }

    fun markStudentManualAttendance(studentId: String, present: Boolean): Result<Unit> {
        val state = _uiState.value
        if (!state.isStaffOrAdmin) {
            return Result.failure(SecurityException("Only Master Admin, Director, or Teacher can update attendance"))
        }
        val student = state.studentsDirectory.firstOrNull { it.studentId.equals(studentId, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("Student not found"))

        if (present) {
            return recordQrAttendanceScan(student.studentId, method = "Manual Toggle").map { }
        } else {
            _uiState.update { current ->
                current.copy(
                    attendanceScanRecords = current.attendanceScanRecords.filterNot {
                        it.dateIso == current.qrAttendanceDateIso &&
                            it.studentId.equals(student.studentId, ignoreCase = true)
                    }
                )
            }
            notifyIsolatedPersist()
            return Result.success(Unit)
        }
    }

    fun updateSmsGatewayConfig(config: SmsGatewayConfig): Result<Unit> {
        val state = _uiState.value
        if (!state.isStaffOrAdmin) {
            return Result.failure(SecurityException("Only Master Admin, Director, or Teacher can configure SMS gateway"))
        }
        val cleanUrl = config.webhookUrl.trim()
        if (cleanUrl.isNotEmpty() &&
            !(cleanUrl.startsWith("https://", ignoreCase = true) || cleanUrl.startsWith("http://", ignoreCase = true))
        ) {
            return Result.failure(
                IllegalArgumentException(
                    if (state.isBangla) "ওয়েবহুক URL অবশ্যই http:// বা https:// দিয়ে শুরু হতে হবে"
                    else "Webhook URL must start with https:// or http://"
                )
            )
        }
        _uiState.update { it.copy(smsGatewayConfig = config.copy(webhookUrl = cleanUrl)) }
        persistWhiteLabelSnapshot()
        notifyIsolatedPersist()
        if (_uiState.value.isMasterAdmin) syncSchoolConfigToCloud()
        return Result.success(Unit)
    }

    fun buildFormattedParentSms(
        student: StudentDirectoryItem,
        targetType: QrAttendanceStatus,
        useBangla: Boolean,
        timestampLabel: String? = null
    ): String {
        val state = _uiState.value
        val cfg = state.smsGatewayConfig
        val template = when (targetType) {
            QrAttendanceStatus.ABSENT -> if (useBangla) cfg.templateAbsentBn else cfg.templateAbsentEn
            QrAttendanceStatus.PRESENT -> if (useBangla) cfg.templatePresentBn else cfg.templatePresentEn
        }
        val group = student.resolvedGroupName()
        val classDisplay = if (!group.isNullOrBlank()) "${student.className} ($group)" else student.className
        val studentName = if (useBangla) student.nameBn else student.nameEn
        val timeText = timestampLabel
            ?: getScanRecordForStudentToday(student.studentId, state)?.timestampLabel
            ?: SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())

        return template
            .replace("{name}", studentName)
            .replace("{class}", classDisplay)
            .replace("{roll}", student.roll)
            .replace("{date}", state.qrAttendanceDateIso)
            .replace("{time}", timeText)
    }

    fun buildDefaultSmsAppPayload(
        targetType: QrAttendanceStatus,
        useBangla: Boolean,
        singleStudentId: String? = null
    ): Result<Pair<String, String>> {
        val state = _uiState.value
        if (!state.isStaffOrAdmin) {
            return Result.failure(SecurityException("Only authorized staff can send parent SMS"))
        }
        val targets = resolveSmsTargetStudents(state, targetType, singleStudentId)
        if (targets.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    if (state.isBangla) "কোনো প্রাপক শিক্ষার্থী পাওয়া যায়নি" else "No target students found"
                )
            )
        }
        val phones = targets.map { it.emergencyPhone.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(";")
        if (phones.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    if (state.isBangla) "অভিভাবকের ফোন নম্বর সংরক্ষিত নেই" else "No guardian phone numbers found"
                )
            )
        }
        val message = if (targets.size == 1) {
            buildFormattedParentSms(targets.first(), targetType, useBangla)
        } else {
            val dateStr = state.qrAttendanceDateIso
            val shortBn = state.schoolConfig.schoolShortNameBn
            val shortEn = state.schoolConfig.schoolShortNameEn
            when (targetType) {
                QrAttendanceStatus.ABSENT -> if (useBangla) {
                    "প্রিয় অভিভাবক, আজ $dateStr তারিখে আপনার সন্তান $shortBn-এ অনুপস্থিত রয়েছে। প্রয়োজনে শ্রেণি শিক্ষকের সাথে যোগাযোগ করুন।"
                } else {
                    "Dear Parent, your child is marked ABSENT at $shortEn today ($dateStr). Please contact the class teacher if needed."
                }
                QrAttendanceStatus.PRESENT -> if (useBangla) {
                    "প্রিয় অভিভাবক, আজ $dateStr তারিখে আপনার সন্তান নিরাপদে $shortBn-এ উপস্থিত হয়েছে।"
                } else {
                    "Dear Parent, your child arrived safely at $shortEn today ($dateStr)."
                }
            }
        }
        return Result.success(phones to message)
    }

    fun dispatchBulkParentSms(
        targetType: QrAttendanceStatus,
        useBangla: Boolean,
        singleStudentId: String? = null
    ): Result<List<SmsDispatchLog>> {
        val state = _uiState.value
        if (!state.isStaffOrAdmin) {
            return Result.failure(SecurityException("Only Master Admin, Director, or Teacher can dispatch parent SMS"))
        }
        val targets = resolveSmsTargetStudents(state, targetType, singleStudentId)
        if (targets.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    if (state.isBangla) "পাঠানোর জন্য কোনো শিক্ষার্থী নেই" else "No students in target list"
                )
            )
        }

        val config = state.smsGatewayConfig
        val webhook = config.webhookUrl.trim()
        val nowLabel = SimpleDateFormat("hh:mm:ss a", Locale.ENGLISH).format(Date())

        if (webhook.isEmpty()) {
            val pendingLogs = targets.mapIndexed { idx, stu ->
                val msg = buildFormattedParentSms(stu, targetType, useBangla)
                SmsDispatchLog(
                    id = "sms_${System.currentTimeMillis()}_$idx",
                    studentId = stu.studentId,
                    studentName = if (useBangla) stu.nameBn else stu.nameEn,
                    recipientPhone = stu.emergencyPhone,
                    messagePreview = msg,
                    targetType = targetType,
                    status = if (stu.emergencyPhone.isBlank()) SmsDeliveryStatus.FAILED else SmsDeliveryStatus.PENDING,
                    channel = "SMS App Queue (No Webhook)",
                    timestamp = nowLabel,
                    errorNote = if (stu.emergencyPhone.isBlank()) "Missing guardian phone" else null
                )
            }
            _uiState.update { it.copy(smsDispatchLogs = pendingLogs + it.smsDispatchLogs) }
            return Result.success(pendingLogs)
        }

        _uiState.update { it.copy(isDispatchingSms = true) }
        viewModelScope.launch {
            val dispatched = withContext(Dispatchers.IO) {
                targets.mapIndexed { idx, stu ->
                    val phone = stu.emergencyPhone.trim()
                    val msg = buildFormattedParentSms(stu, targetType, useBangla)
                    if (phone.isEmpty()) {
                        SmsDispatchLog(
                            id = "sms_${System.currentTimeMillis()}_$idx",
                            studentId = stu.studentId,
                            studentName = if (useBangla) stu.nameBn else stu.nameEn,
                            recipientPhone = "-",
                            messagePreview = msg,
                            targetType = targetType,
                            status = SmsDeliveryStatus.FAILED,
                            channel = "Webhook Gateway",
                            timestamp = nowLabel,
                            errorNote = "Missing guardian phone"
                        )
                    } else {
                        sendWebhookSmsRequest(
                            webhookUrl = webhook,
                            apiKey = config.apiKey,
                            senderId = config.senderId,
                            student = stu,
                            message = msg,
                            targetType = targetType,
                            timestampLabel = nowLabel,
                            useBangla = useBangla,
                            index = idx
                        )
                    }
                }
            }
            _uiState.update {
                it.copy(
                    smsDispatchLogs = dispatched + it.smsDispatchLogs,
                    isDispatchingSms = false
                )
            }
        }
        return Result.success(emptyList())
    }

    private fun resolveSmsTargetStudents(
        state: PortalUiState,
        targetType: QrAttendanceStatus,
        singleStudentId: String?
    ): List<StudentDirectoryItem> {
        if (!singleStudentId.isNullOrBlank()) {
            return state.studentsDirectory.filter { it.studentId.equals(singleStudentId, ignoreCase = true) }
        }
        return when (targetType) {
            QrAttendanceStatus.PRESENT -> getPresentStudentsForFilter(state)
            QrAttendanceStatus.ABSENT -> getAbsentStudentsForFilter(state)
        }
    }

    private fun sendWebhookSmsRequest(
        webhookUrl: String,
        apiKey: String,
        senderId: String,
        student: StudentDirectoryItem,
        message: String,
        targetType: QrAttendanceStatus,
        timestampLabel: String,
        useBangla: Boolean,
        index: Int
    ): SmsDispatchLog {
        return try {
            val payload = JSONObject().apply {
                put("to", student.emergencyPhone.trim())
                put("message", message)
                put("senderId", senderId.ifBlank { "${_uiState.value.schoolConfig.safeCodePrefix}-SCHOOL" })
                put("studentId", student.studentId)
                put("status", targetType.labelEn)
            }.toString()

            val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val reqBuilder = Request.Builder()
                .url(webhookUrl)
                .post(body)
            if (apiKey.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
                reqBuilder.header("X-API-Key", apiKey.trim())
            }
            smsHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    SmsDispatchLog(
                        id = "sms_${System.currentTimeMillis()}_$index",
                        studentId = student.studentId,
                        studentName = if (useBangla) student.nameBn else student.nameEn,
                        recipientPhone = student.emergencyPhone,
                        messagePreview = message,
                        targetType = targetType,
                        status = SmsDeliveryStatus.SENT,
                        channel = "Webhook HTTP ${resp.code}",
                        timestamp = timestampLabel
                    )
                } else {
                    SmsDispatchLog(
                        id = "sms_${System.currentTimeMillis()}_$index",
                        studentId = student.studentId,
                        studentName = if (useBangla) student.nameBn else student.nameEn,
                        recipientPhone = student.emergencyPhone,
                        messagePreview = message,
                        targetType = targetType,
                        status = SmsDeliveryStatus.FAILED,
                        channel = "Webhook HTTP ${resp.code}",
                        timestamp = timestampLabel,
                        errorNote = "HTTP ${resp.code}"
                    )
                }
            }
        } catch (e: Exception) {
            SmsDispatchLog(
                id = "sms_${System.currentTimeMillis()}_$index",
                studentId = student.studentId,
                studentName = if (useBangla) student.nameBn else student.nameEn,
                recipientPhone = student.emergencyPhone,
                messagePreview = message,
                targetType = targetType,
                status = SmsDeliveryStatus.FAILED,
                channel = "Webhook Gateway",
                timestamp = timestampLabel,
                errorNote = e.message?.take(60) ?: "Network error"
            )
        }
    }
}

private fun defaultTodayDateIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())

private fun defaultNotifications() = listOf(
    NotificationEntry("n1", "২০২৬ শিক্ষাবর্ষের বার্ষিক পরীক্ষার রুটিন ও প্রবেশপত্র প্রকাশিত হয়েছে", "Annual Exam 2026 routine & admit cards published", "১০ মিনিট আগে", "10 mins ago", true),
    NotificationEntry("n2", "নতুন ভর্তি আবেদন (Play – ৯ম শ্রেণি) চলমান রয়েছে", "New Admission applications (Play – Class 9) are open", "১ ঘণ্টা আগে", "1 hour ago", true),
    NotificationEntry("n3", "বার্ষিক ফলাফল ২০২৬ পোর্টালে লাইভ হয়েছে", "Annual Exam Results 2026 are live on portal", "গতকাল", "Yesterday", true)
)

private fun defaultNotices() = listOf(
    NoticeItem("not1", "বার্ষিক পরীক্ষা ২০২৬-এর চূড়ান্ত সময়সূচি ও প্রবেশপত্র প্রকাশ", "Final Schedule & Admit Cards for Annual Exam 2026", "আগামী ১ ডিসেম্বর থেকে Play–১০ম শ্রেণির বার্ষিক পরীক্ষা শুরু হবে। সকল শিক্ষার্থীকে প্রবেশপত্র ও আইডি কার্ড ডাউনলোড/প্রিন্ট করে সঙ্গে আনার নির্দেশ দেওয়া হলো।", "Annual exams for Play–Class 10 begin December 1. Students must download/print their Admit Card.", "২৭ নভেম্বর, ২০২৬", "27 Nov, 2026", "পরীক্ষা", "Exam", true),
    NoticeItem("not2", "নতুন শিক্ষাবর্ষে ভর্তি আবেদন সংক্রান্ত জরুরি বিজ্ঞপ্তি", "Urgent Admission Notice for Upcoming Academic Year", "প্লে/নার্সারি থেকে ৯ম শ্রেণি পর্যন্ত অনলাইন ও অফলাইন ভর্তি ফরম বিতরণ শুরু হয়েছে।", "Online and campus admission forms from Play to Class 9 are now open.", "২৪ নভেম্বর, ২০২৬", "24 Nov, 2026", "ভর্তি", "Admission", false),
    NoticeItem("not3", "বিজ্ঞান ও প্রযুক্তি ক্লাবের আন্তঃশ্রেণি কুইজ প্রতিযোগিতা", "Inter-Class Science & Tech Club Quiz Competition", "আগ্রহী শিক্ষার্থীদের আগামী বুধবারের মধ্যে শ্রেণি শিক্ষকের নিকট নাম নিবন্ধন করতে অনুরোধ করা যাচ্ছে।", "Interested students are requested to register with their class teacher by Wednesday.", "২০ নভেম্বর, ২০২৬", "20 Nov, 2026", "সহশিক্ষা", "Events", false),
    NoticeItem("not4", "শীতকালীন পোশাক ও সময়সূচি পরিবর্তন প্রসঙ্গে", "Winter Uniform & School Timing Guidelines", "আগামী সপ্তাহ থেকে প্রাত্যহিক সমাবেশ সকাল ৯:০০ টায় অনুষ্ঠিত হবে এবং শীতকালীন নেভি-ব্লু সোয়েটার বাধ্যতামূলক।", "Morning assembly begins at 9:00 AM starting next week; navy-blue school sweaters are mandatory.", "১৫ নভেম্বর, ২০২৬", "15 Nov, 2026", "প্রশাসন", "Admin", false)
)

private fun defaultBloodDonors() = listOf(
    BloodDonorItem("b1", "তাহমিদুর রহমান", "Tahmidur Rahman", "A+", "শিক্ষার্থী (১০ম শ্রেণি)", "Student (Class 10)", "মেইন ক্যাম্পাস", "Main Campus", "+880 1712-448890", true),
    BloodDonorItem("b2", "তানভীর আহমেদ", "Tanvir Ahmed", "O+", "সহকারী শিক্ষক (আইসিটি)", "Asst. Teacher (ICT)", "ক্যাম্পাস কোয়ার্টার", "Campus Quarter", "+880 1715-990011", true),
    BloodDonorItem("b3", "মো: রফিকুল ইসলাম", "Md. Rafiqul Islam", "B+", "সিনিয়র শিক্ষক (গণিত)", "Senior Teacher (Math)", "বাজার রোড", "Bazar Road", "+880 1713-556677", true),
    BloodDonorItem("b4", "মাহমুদুল হাসান", "Mahmudul Hasan", "AB+", "প্রাক্তন শিক্ষার্থী", "Alumni Member", "কলেজ মোড়", "College More", "+880 1819-456789", true),
    BloodDonorItem("b5", "সুমাইয়া খানম", "Sumaiya Khanam", "O-", "অভিভাবক প্রতিনিধি", "Guardian Representative", "সদর রোড", "Sadar Road", "+880 1911-332211", true)
)

private fun defaultAcademicEvents() = listOf(
    AcademicEventItem("বার্ষিক পরীক্ষা শুরু", "Annual Exam Begins", "০১ ডিসেম্বর", "01 December", "পরীক্ষা", "Exam"),
    AcademicEventItem("বিজয় দিবস উদযাপন ও সাংস্কৃতিক অনুষ্ঠান", "Victory Day Celebration & Cultural Fest", "১৬ ডিসেম্বর", "16 December", "জাতীয় দিবস", "National Day"),
    AcademicEventItem("বার্ষিক ফলাফল প্রকাশ ও পুরস্কার বিতরণ", "Annual Result & Prize Giving", "২৮ ডিসেম্বর", "28 December", "ফলাফল", "Result"),
    AcademicEventItem("নতুন শিক্ষাবর্ষ ও বই উৎসব", "New Academic Year & Book Festival", "০১ জানুয়ারি", "01 January", "উৎসব", "Festival")
)

private fun defaultLibraryBooks() = listOf(
    LibraryBookItem("l1", "মাধ্যমিক গণিত সহায়ক ও সৃজনশীল", "Secondary Math & Creative Guide", "ড. কায়সার আহমেদ", "Dr. Kaysar Ahmed", "গণিত", "Mathematics", true),
    LibraryBookItem("l2", "বাংলা ব্যাকরণ ও নির্মিতি (৯ম-১০ম)", "Bangla Grammar & Composition", "মুনীর চৌধুরী ও মোফাজ্জল", "Munier Chowdhury", "বাংলা", "Bangla", true),
    LibraryBookItem("l3", "বিজ্ঞান ও রোবটিক্সের হাতেখড়ি", "Introduction to Science & Robotics", "তানভীর আহমেদ", "Tanvir Ahmed", "প্রযুক্তি", "Tech", true),
    LibraryBookItem("l4", "ইংরেজি গ্রামার ও রাইটিং মাস্টার", "English Grammar & Writing Master", "রেমন্ড মারফি", "Raymond Murphy", "ইংরেজি", "English", false)
)

private fun defaultClubs() = listOf(
    ClubItem("c1", "বিজ্ঞান ও রোবটিক্স ক্লাব", "Science & Robotics Club", "প্রতি মঙ্গল ও বৃহস্পতিবার • দুপুর ২:৩০", "Tue & Thu • 2:30 PM", 64, true),
    ClubItem("c2", "বিতর্ক ও সাহিত্য সংসদ", "Debate & Literary Society", "প্রতি বুধবার • দুপুর ২:০০", "Wed • 2:00 PM", 48, false),
    ClubItem("c3", "স্কাউট ও গার্লস গাইড দল", "Scout & Girls Guide Troop", "প্রতি শনিবার • সকাল ৮:৩০", "Sat • 8:30 AM", 82, false),
    ClubItem("c4", "বাগান ও পরিবেশ ক্লাব", "Garden & Eco Club", "প্রতি সোমবার • বিকাল ৩:০০", "Mon • 3:00 PM", 53, true)
)

private fun defaultAdmissionTrackingRecords() = listOf(
    AdmissionTrackingRecord(
        trackingId = "ADM-2026-4102",
        studentName = "আয়েশা সিদ্দিকা / Ayesha Siddika",
        applyingClass = "Class 6",
        guardianName = "মো: শহিদুল ইসলাম",
        phone = "+880 1711-224466",
        submittedAt = "22 Nov 2026",
        statusEn = "Approved • Admission Test Scheduled",
        statusBn = "অনুমোদিত • ভর্তি পরীক্ষার তারিখ নির্ধারিত"
    ),
    AdmissionTrackingRecord(
        trackingId = "ADM-2026-4118",
        studentName = "তানভীর হাসান / Tanvir Hasan",
        applyingClass = "Class 9",
        groupName = "Science",
        guardianName = "মো: কামরুজ্জামান",
        phone = "+880 1812-335577",
        submittedAt = "25 Nov 2026",
        statusEn = "Under Review",
        statusBn = "পর্যালোচনাধীন"
    )
)
