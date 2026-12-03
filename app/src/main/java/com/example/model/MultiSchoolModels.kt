package com.example.model

enum class AppRole(val wireValue: String, val labelEn: String, val labelBn: String) {
    MASTER_ADMIN("master_admin", "Master Admin", "মাস্টার অ্যাডমিন"),
    PORICHALOK("porichalok", "Porichalok", "পরিচালক"),
    TEACHER_ADMIN("teacher_admin", "Teacher Admin", "শিক্ষক অ্যাডমিন"),
    USER("user", "Student / Parent", "শিক্ষার্থী / অভিভাবক");

    companion object {
        fun fromWire(value: String?): AppRole {
            return entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) } ?: USER
        }
    }
}

data class MultiSchoolUser(
    val userId: String = "",
    val name: String = "",
    val emailOrPhone: String = "",
    val emailLower: String = "",
    val role: AppRole = AppRole.USER,
    val schoolId: String = "",
    val schoolName: String = "",
    val assignmentId: String = "",
    val createdBy: String = "",
    val isActive: Boolean = true
)

data class RoleAssignmentItem(
    val id: String = "",
    val name: String = "",
    val emailLower: String = "",
    val emailOrPhone: String = "",
    val role: AppRole = AppRole.USER,
    val schoolId: String = "",
    val schoolName: String = "",
    val teacherDocId: String = "",
    val claimedUid: String = "",
    val createdBy: String = "",
    val isActive: Boolean = true
)

data class SchoolRecord(
    val schoolId: String = "",
    val schoolName: String = "",
    val schoolCode: String = "",
    val address: String = "",
    val directorUid: String = "",
    val directorUserId: String = "",
    val directorName: String = "",
    val directorEmail: String = "",
    val directorPhone: String = "",
    val dataFileName: String = "",
    val isActive: Boolean = true,
    val createdBy: String = "",
    val createdAtMillis: Long = 0L,
    val supportedClasses: List<String> = emptyList(),
    val logoUri: String = "",
    val bannerUri: String = ""
) {
    val resolvedClasses: List<String>
        get() = supportedClasses.filter { it in ALL_SCHOOL_CLASSES }.ifEmpty { ALL_SCHOOL_CLASSES }
}

data class SchoolTeacherRecord(
    val id: String = "",
    val schoolId: String = "",
    val userId: String = "",
    val assignmentId: String = "",
    val name: String = "",
    val emailOrPhone: String = "",
    val subject: String = "",
    val phone: String = "",
    val qualification: String = "",
    val panelNumber: Int = 0,
    val hasLoginCredential: Boolean = false,
    val isActive: Boolean = true,
    val createdBy: String = ""
)

data class SchoolStudentRecord(
    val id: String = "",
    val schoolId: String = "",
    val name: String = "",
    val roll: String = "",
    val className: String = "",
    val section: String = "",
    val idCardCode: String = "",
    val parentPhone: String = "",
    val guardianName: String = "",
    val bloodGroup: String = "O+",
    val isActive: Boolean = true
)

data class SchoolAttendanceRecord(
    val id: String = "",
    val schoolId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val roll: String = "",
    val className: String = "",
    val idCardCode: String = "",
    val parentPhone: String = "",
    val date: String = "",
    val time: String = "",
    val status: String = "Present",
    val scannedBy: String = "",
    val scannedByName: String = "",
    val smsSent: Boolean = false,
    val smsStatusNote: String = ""
)

data class SchoolNoticeRecord(
    val id: String = "",
    val schoolId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "General",
    val dateLabel: String = "",
    val urgent: Boolean = false,
    val published: Boolean = true
)

data class SchoolFileSummary(
    val schoolId: String,
    val schoolName: String,
    val schoolCode: String,
    val fileName: String,
    val sizeBytes: Long,
    val teacherCount: Int,
    val studentCount: Int,
    val attendanceCount: Int,
    val noticeCount: Int,
    val directorUserId: String,
    val isActive: Boolean
)

enum class AppBuildTargetKind(val wireValue: String) {
    PLATFORM_HUB("platform_hub"),
    SCHOOL_STANDALONE("school_standalone");

    companion object {
        fun fromWire(value: String?): AppBuildTargetKind {
            return entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) }
                ?: SCHOOL_STANDALONE
        }
    }
}

data class AppBuildTarget(
    val targetId: String,
    val kind: AppBuildTargetKind,
    val displayName: String,
    val schoolId: String = "",
    val schoolCode: String = "",
    val dataFileName: String,
    val apkFileName: String,
    val applicationId: String,
    val supportedClassesLabel: String = "",
    val sizeBytes: Long = 0L,
    val isActive: Boolean = true,
    val teacherCount: Int = 0,
    val studentCount: Int = 0,
    val attendanceCount: Int = 0,
    val noticeCount: Int = 0,
    val directorUserId: String = "",
    val logoUri: String = "",
    val bannerUri: String = ""
)

data class SchoolAcademicBundle(
    val examRoutines: List<ExamRoutineItem> = emptyList(),
    val syllabi: List<SyllabusItem> = emptyList(),
    val results: List<StudentResultItem> = emptyList(),
    val admitCards: List<AdmitCardItem> = emptyList(),
    val admissions: List<AdmissionTrackingRecord> = emptyList(),
    val fees: List<FeeRecordItem> = emptyList(),
    val feeReceipts: List<FeePaymentReceipt> = emptyList(),
    val attendanceScans: List<AttendanceScanRecord> = emptyList(),
    val academicEvents: List<AcademicEventItem> = emptyList(),
    val portalTeachers: List<TeacherItem> = emptyList(),
    val portalStudents: List<StudentDirectoryItem> = emptyList(),
    val portalNotices: List<NoticeItem> = emptyList(),
    val schoolConfig: SchoolProfileConfig? = null,
    val heroBadgeBn: String = "",
    val heroBadgeEn: String = "",
    val heroTitleBn: String = "",
    val heroTitleEn: String = "",
    val heroTaglineBn: String = "",
    val heroTaglineEn: String = "",
    val heroBannerUri: String = "",
    val principalNameBn: String = "",
    val principalNameEn: String = "",
    val principalDesignationBn: String = "",
    val principalDesignationEn: String = "",
    val principalQuoteBn: String = "",
    val principalQuoteEn: String = "",
    val principalFullMsgBn: String = "",
    val principalFullMsgEn: String = "",
    val principalPhotoUri: String = "",
    val contactAddressBn: String = "",
    val contactAddressEn: String = "",
    val contactOfficePhone: String = "",
    val contactHotline: String = "",
    val contactEmergencyHelpline: String = "",
    val contactEmail: String = "",
    val contactHoursBn: String = "",
    val contactHoursEn: String = "",
    val statStudents: String = "",
    val statTeachers: String = "",
    val statPassRate: String = "",
    val statCampusAreaBn: String = "",
    val statCampusAreaEn: String = "",
    val smsSenderId: String = "",
    val smsWebhookUrl: String = "",
    val smsApiKey: String = ""
)

data class SchoolWorkspaceData(
    val school: SchoolRecord,
    val teachers: List<SchoolTeacherRecord> = emptyList(),
    val students: List<SchoolStudentRecord> = emptyList(),
    val attendanceRecords: List<SchoolAttendanceRecord> = emptyList(),
    val notices: List<SchoolNoticeRecord> = emptyList(),
    val academicBundle: SchoolAcademicBundle = SchoolAcademicBundle()
)

data class LocalCredentialRecord(
    val userId: String,
    val saltHex: String,
    val passwordHashHex: String,
    val displayName: String,
    val role: AppRole,
    val schoolId: String,
    val schoolName: String,
    val phoneOrEmail: String = "",
    val isActive: Boolean = true,
    val isMasterBuiltin: Boolean = false
)

data class AttendanceScanOutcome(
    val student: SchoolStudentRecord,
    val attendanceRecord: SchoolAttendanceRecord,
    val isDuplicateToday: Boolean,
    val smsAttempted: Boolean,
    val smsSent: Boolean,
    val smsStatusNote: String
)

enum class AdminPanelTier(
    val legacyRole: UserRole,
    val appRole: AppRole,
    val badge: String,
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String
) {
    MASTER_ADMIN(
        legacyRole = UserRole.MASTER_ADMIN,
        appRole = AppRole.MASTER_ADMIN,
        badge = "MASTER",
        titleEn = "Master Admin",
        titleBn = "মাস্টার অ্যাডমিন",
        subtitleEn = "All Schools & App Control",
        subtitleBn = "সকল স্কুল ও অ্যাপ নিয়ন্ত্রণ"
    ),
    PANEL_1_DIRECTOR(
        legacyRole = UserRole.DIRECTOR,
        appRole = AppRole.PORICHALOK,
        badge = "PANEL 1",
        titleEn = "Porichalok Panel",
        titleBn = "পরিচালক প্যানেল",
        subtitleEn = "School Director & 1–20+ Teachers",
        subtitleBn = "স্কুল পরিচালক ও ১–২০+ শিক্ষক"
    ),
    PANEL_2_TEACHER(
        legacyRole = UserRole.TEACHER,
        appRole = AppRole.TEACHER_ADMIN,
        badge = "PANEL 2",
        titleEn = "Teacher Panel",
        titleBn = "শিক্ষক প্যানেল",
        subtitleEn = "ID Scanner, Attendance & SMS",
        subtitleBn = "আইডি স্ক্যান, হাজিরা ও SIM SMS"
    )
}

object AdminCredentialVerifier {
    fun verifyPanelCredentials(
        repository: com.example.data.SchoolRepository,
        tier: AdminPanelTier,
        userIdInput: String,
        passwordInput: String,
        isBangla: Boolean = false
    ): Result<UserAccount> {
        val cleanId = userIdInput.trim()
        if (cleanId.isEmpty() || passwordInput.isEmpty()) {
            val msg = if (isBangla) {
                "অনুগ্রহ করে ইউজার আইডি ও পাসওয়ার্ড দিন।"
            } else {
                "Please enter both User ID and Password."
            }
            return Result.failure(IllegalArgumentException(msg))
        }

        val account = repository.authenticate(cleanId, passwordInput).getOrElse {
            val msg = if (isBangla) {
                "ভুল ইউজার আইডি বা পাসওয়ার্ড।"
            } else {
                "Invalid User ID or Password."
            }
            return Result.failure(SecurityException(msg))
        }

        val authorized = account.role != UserRole.STUDENT &&
            (account.role == UserRole.MASTER_ADMIN || account.role == tier.legacyRole)

        if (!authorized) {
            val msg = if (isBangla) {
                "নির্বাচিত প্যানেলের জন্য এই ইউজার আইডি অনুমোদিত নয়।"
            } else {
                "These credentials do not have access to ${tier.titleEn}."
            }
            return Result.failure(SecurityException(msg))
        }

        return Result.success(account)
    }

    fun canFirebaseRoleAssume(firebaseRole: AppRole, targetRole: AppRole): Boolean {
        return when (firebaseRole) {
            AppRole.MASTER_ADMIN -> true
            AppRole.PORICHALOK -> targetRole == AppRole.PORICHALOK || targetRole == AppRole.TEACHER_ADMIN || targetRole == AppRole.USER
            AppRole.TEACHER_ADMIN -> targetRole == AppRole.TEACHER_ADMIN || targetRole == AppRole.USER
            AppRole.USER -> targetRole == AppRole.USER
        }
    }
}
