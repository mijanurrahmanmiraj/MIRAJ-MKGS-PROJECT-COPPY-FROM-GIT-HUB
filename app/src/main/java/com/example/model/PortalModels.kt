package com.example.model

import android.net.Uri
import androidx.compose.ui.graphics.Color

val ALL_SCHOOL_CLASSES: List<String> = listOf(
    "Play", "KG",
    "Class 1", "Class 2", "Class 3", "Class 4", "Class 5",
    "Class 6", "Class 7", "Class 8", "Class 9", "Class 10"
)

val PRIMARY_KINDERGARTEN_CLASSES: List<String> = listOf(
    "Play", "KG",
    "Class 1", "Class 2", "Class 3", "Class 4", "Class 5"
)

val ADMISSION_ELIGIBLE_CLASSES: List<String> = listOf(
    "Play", "KG",
    "Class 1", "Class 2", "Class 3", "Class 4", "Class 5",
    "Class 6", "Class 7", "Class 8", "Class 9"
)

val BLOOD_GROUPS: List<String> = listOf(
    "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
)

val ALL_SCHOOL_SECTIONS: List<String> = listOf(
    "Section A", "Section B", "Science", "Humanities", "Business Studies", "General"
)

enum class Language {
    BN, EN
}

enum class PortalMode(val labelBn: String, val labelEn: String) {
    STUDENT("শিক্ষার্থী", "Student"),
    TEACHER("শিক্ষক", "Teacher"),
    ADMIN("প্রশাসন", "Admin"),
    GUARDIAN("অভিভাবক", "Guardian")
}

enum class BottomTab(val labelBn: String, val labelEn: String) {
    HOME("হোম", "Home"),
    ACADEMIC("একাডেমিক", "Academic"),
    TEACHERS("শিক্ষক", "Teachers"),
    STUDENTS("শিক্ষার্থী", "Students"),
    ADMISSION_FEES("ভর্তি ও ফি", "Admission"),
    NOTICE("নোটিশ", "Notice")
}

enum class ServiceAction {
    ONLINE_ADMISSION,
    RESULT_SEARCH,
    ACADEMIC_CALENDAR,
    EXAM_ROUTINE,
    SYLLABUS,
    ADMIT_CARD,
    E_LIBRARY,
    FEES_PAYMENT,
    CLUBS,
    BLOOD_DONOR,
    EMERGENCY_HELPDESK
}

enum class ActiveModal {
    NONE,
    LOGIN,
    ACCOUNT_PANEL,
    SECURITY_REQUESTS,
    USER_MANAGEMENT,
    AUDIT_LOG,
    SEARCH,
    NOTIFICATIONS,
    CONTROL_PANEL,
    EDIT_HERO,
    EDIT_STATS,
    EDIT_PRINCIPAL,
    EDIT_CONTACT,
    ADMISSION_FORM,
    NOTICE_BOARD,
    STUDENT_PROFILE,
    BLOOD_CARD,
    BLOOD_DONORS,
    RESULT_SEARCH,
    ACADEMIC_CALENDAR,
    EXAM_ROUTINE,
    SYLLABUS,
    ADMIT_CARD,
    E_LIBRARY,
    FEES_PAYMENT,
    CLUBS,
    EMERGENCY_HELPDESK,
    FULL_PRINCIPAL_MESSAGE,
    INQUIRY_FORM,
    QR_ATTENDANCE,
    SCHOOL_SETUP
}

enum class UserRole(
    val labelBn: String,
    val labelEn: String,
    val tierLabelBn: String,
    val tierLabelEn: String
) {
    MASTER_ADMIN(
        labelBn = "মাস্টার অ্যাডমিন",
        labelEn = "Master Admin",
        tierLabelBn = "Master Admin (Super Control)",
        tierLabelEn = "Master Admin (Super Control)"
    ),
    DIRECTOR(
        labelBn = "পরিচালক / প্রধান শিক্ষক",
        labelEn = "Director / Head Teacher",
        tierLabelBn = "Admin Panel 1 • পরিচালক / প্রধান শিক্ষক",
        tierLabelEn = "Admin Panel 1 • Director / Head Teacher"
    ),
    TEACHER(
        labelBn = "শিক্ষক",
        labelEn = "Teacher",
        tierLabelBn = "Admin Panel 2 • শিক্ষক পোর্টাল",
        tierLabelEn = "Admin Panel 2 • Teacher Portal"
    ),
    STUDENT(
        labelBn = "শিক্ষার্থী",
        labelEn = "Student",
        tierLabelBn = "শিক্ষার্থী পোর্টাল (Read-Only)",
        tierLabelEn = "Student Portal (Read-Only)"
    )
}

data class TeacherPermissions(
    val canManageRoutine: Boolean = true,
    val canManageSyllabus: Boolean = true,
    val canManageResult: Boolean = true,
    val canManageAdmitCard: Boolean = true
)

data class UserAccount(
    val uid: String,
    val userId: String,
    val displayNameBn: String,
    val displayNameEn: String,
    val role: UserRole,
    val saltHex: String,
    val passwordHashHex: String,
    val isLocked: Boolean = false,
    val studentId: String? = null,
    val className: String? = null,
    val section: String? = null,
    val roll: String? = null,
    val email: String = "",
    val phone: String = "",
    val teacherPermissions: TeacherPermissions = TeacherPermissions()
)

enum class SecurityRequestType(val labelBn: String, val labelEn: String) {
    PASSWORD_RESET("পাসওয়ার্ড রিসেট", "Password Reset"),
    USER_ID_CHANGE("ইউজার আইডি পরিবর্তন", "User ID Change")
}

enum class SecurityRequestStatus(val labelBn: String, val labelEn: String) {
    PENDING("অপেক্ষমাণ (Pending)", "Pending"),
    APPROVED("অনুমোদিত (Approved)", "Approved"),
    REJECTED("প্রত্যাখ্যাত (Rejected)", "Rejected")
}

data class SecurityRequest(
    val id: String,
    val requesterUid: String,
    val requesterUserId: String,
    val requesterNameBn: String,
    val requesterNameEn: String,
    val requesterRole: UserRole,
    val requestType: SecurityRequestType,
    val requestedNewUserId: String? = null,
    val requestedNewSaltHex: String? = null,
    val requestedNewPasswordHashHex: String? = null,
    val reason: String,
    val createdAt: String,
    val status: SecurityRequestStatus = SecurityRequestStatus.PENDING,
    val reviewedBy: String? = null
)

data class AuditLogEntry(
    val id: String,
    val actorUserId: String,
    val actorRole: String,
    val action: String,
    val target: String,
    val timestamp: String
)

data class HeroBannerInfo(
    val statusBadgeBn: String = "স্বীকৃতিপ্রাপ্ত শিক্ষা প্রতিষ্ঠান (১ম-১০ম শ্রেণি) • ১০০% পাশের হার",
    val statusBadgeEn: String = "Accredited Institution (Class 1–10) • 100% Pass Rate",
    val titleBn: String = "স্বাগতম মোগলবাসা কিন্ডারগার্টেন গার্ডেন স্কুল",
    val titleEn: String = "Welcome to Mogolbasa Kindergarten & Garden School",
    val taglineBn: String = "আধুনিক, নৈতিক ও সৃজনশীল শিক্ষার আলোকিত ক্যাম্পাস — প্রতিটি শিক্ষার্থীর মেধা বিকাশে প্রতিশ্রুতিবদ্ধ",
    val taglineEn: String = "A luminous campus of modern, moral & creative education — committed to nurturing every learner",
    val customBannerUri: Uri? = null
)

data class SchoolStats(
    val students: String = "1,500+",
    val teachers: String = "50+",
    val passRate: String = "100%",
    val campusAreaBn: String = "50 শতক",
    val campusAreaEn: String = "50 Decimals"
)

data class StudentProfileInfo(
    val nameBn: String = "তাহমিদুর রহমান",
    val nameEn: String = "Tahmidur Rahman",
    val classBn: String = "১০ম শ্রেণি (মাধ্যমিক শাখা)",
    val classEn: String = "Class 10 (Secondary Wing)",
    val className: String = "Class 10",
    val roll: String = "104",
    val sectionBn: String = "ক শাখা (বিজ্ঞান)",
    val sectionEn: String = "Section A (Science)",
    val studentId: String = "MKGS-2026-104",
    val session: String = "2026",
    val email: String = "",
    val bloodGroup: String = "A+",
    val guardianNameBn: String = "মো: আশরাফুর রহমান",
    val guardianNameEn: String = "Md. Ashrafur Rahman",
    val emergencyPhone: String = "+880 1712-448890",
    val attendancePercent: String = "96%",
    val gpa: String = "5.00",
    val photoUri: String? = null,
    val isBloodDonorConsented: Boolean = false
)

data class PrincipalInfo(
    val nameBn: String = "মো: আলম মিয়া",
    val nameEn: String = "Md. Alam Mia",
    val designationBn: String = "অধ্যক্ষ ও পরিচালক • এম.এ, বি.এড (প্রথম শ্রেণি)",
    val designationEn: String = "Principal & Director • M.A, B.Ed (First Class)",
    val quoteBn: String = "“শিক্ষা শুধু পাঠ্যবই মুখস্থ করা নয়, বরং চরিত্র গঠন, মানবিক মূল্যবোধ ও প্রযুক্তিনির্ভর দক্ষতা অর্জনের মাধ্যমে আগামীর যোগ্য নাগরিক হয়ে ওঠা।”",
    val quoteEn: String = "“Education is not merely memorizing textbooks; it is building character, humane values, and future-ready skills to shape responsible citizens.”",
    val fullMessageBn: String = "প্রিয় শিক্ষার্থী, সম্মানিত অভিভাবক ও শুভানুধ্যায়ী,\n\nমোগলবাসা কিন্ডারগার্টেন গার্ডেন স্কুলে আপনাদের সকলকে জানাই আন্তরিক শুভেচ্ছা ও অভিনন্দন। প্রতিষ্ঠালগ্ন থেকেই আমাদের বিদ্যালয় ১ম থেকে ১০ম শ্রেণি পর্যন্ত গুণগত, আনন্দময় ও নৈতিক শিক্ষা নিশ্চিত করে আসছে। অভিজ্ঞ শিক্ষকবৃন্দের নিবিড় তত্ত্বাবধান, স্মার্ট ক্লাসরুম, বিজ্ঞান ও কম্পিউটার ল্যাব এবং সহশিক্ষা কার্যক্রমের সমন্বয়ে আমরা প্রতি বছর শতভাগ পাশের হার ধরে রেখেছি।\n\nডিজিটাল এই পোর্টালের মাধ্যমে শিক্ষার্থী ও অভিভাবকগণ ঘরে বসেই ভর্তি আবেদন, পরীক্ষার রুটিন, ফলাফল, ফি বিবরণী ও জরুরি নোটিশ সহজে জানতে পারবেন। আসুন, সকলে মিলে একটি আলোকিত প্রজন্ম গড়ে তুলি।",
    val fullMessageEn: String = "Dear Students, Respected Guardians, and Well-Wishers,\n\nWarmest greetings from Mogolbasa Kindergarten & Garden School. Since our founding, our institution has been dedicated to delivering joyful, high-quality, and value-driven education from Class 1 through Class 10. With close mentorship from dedicated teachers, modern labs, and vibrant co-curricular programs, we proudly uphold a 100% board pass rate.\n\nThrough this digital campus portal, students and parents can seamlessly access online admissions, exam routines, live results, fee statements, and official notices from anywhere. Together, let us inspire the next generation of bright minds.",
    val customPhotoUri: Uri? = null
)

const val APP_VERSION = "v2.6.0 (Build 2026.11)"

data class ContactInfo(
    val addressBn: String = "মোগলবাসা বাজার রোড, সদর, কুড়িগ্রাম - ৫৬০০",
    val addressEn: String = "Mogolbasa Bazar Road, Sadar, Kurigram - 5600",
    val officePhone: String = "+880 1711-002233",
    val hotline: String = "16245",
    val emergencyHelpline: String = "+880 1819-998877",
    val email: String = "info@mogolbasaschool.edu.bd",
    val hoursBn: String = "শনিবার – বৃহস্পতিবার; সকাল ৯:০০ – বিকাল ৪:০০",
    val hoursEn: String = "Saturday – Thursday; 9:00 AM – 4:00 PM"
)

data class SchoolProfileConfig(
    val schoolShortNameBn: String = "মোগলবাসা স্কুল",
    val schoolShortNameEn: String = "Mogolbasa School",
    val schoolFullNameBn: String = "মোগলবাসা কিন্ডারগার্টেন গার্ডেন স্কুল",
    val schoolFullNameEn: String = "Mogolbasa Kindergarten & Garden School",
    val schoolCodePrefix: String = "MKGS",
    val locationShortBn: String = "কুড়িগ্রাম",
    val locationShortEn: String = "Kurigram",
    val eiinNumber: String = "123456",
    val establishedYear: String = "2008",
    val bkashNumber: String = MobilePaymentMethod.BKASH.merchantNumber,
    val nagadNumber: String = MobilePaymentMethod.NAGAD.merchantNumber,
    val rocketNumber: String = MobilePaymentMethod.ROCKET.merchantNumber,
    val customLogoUri: String? = null,
    val supportedClasses: List<String> = ALL_SCHOOL_CLASSES
) {
    val effectiveClasses: List<String>
        get() = supportedClasses.filter { it in ALL_SCHOOL_CLASSES }.ifEmpty { ALL_SCHOOL_CLASSES }

    val effectiveAdmissionClasses: List<String>
        get() = effectiveClasses.filter { it in ADMISSION_ELIGIBLE_CLASSES }.ifEmpty { effectiveClasses }

    val hasClass9Groups: Boolean
        get() = "Class 9" in effectiveClasses

    val classRangeLabelBn: String
        get() = when {
            effectiveClasses == PRIMARY_KINDERGARTEN_CLASSES -> "Play – ৫ম শ্রেণি"
            "Class 10" in effectiveClasses -> "Play – ১০ম শ্রেণি"
            else -> "${effectiveClasses.first()} – ${effectiveClasses.last()}"
        }

    val classRangeLabelEn: String
        get() = when {
            effectiveClasses == PRIMARY_KINDERGARTEN_CLASSES -> "Play – Class 5"
            "Class 10" in effectiveClasses -> "Play – Class 10"
            else -> "${effectiveClasses.first()} – ${effectiveClasses.last()}"
        }

    val safeCodePrefix: String
        get() = schoolCodePrefix
            .uppercase()
            .filter { it.isLetterOrDigit() }
            .ifBlank { "SCH" }
            .take(10)

    val downloadFolderName: String
        get() = schoolShortNameEn
            .replace(Regex("[^A-Za-z0-9]"), "")
            .ifBlank { "SchoolPortal" }

    fun merchantNumberFor(method: MobilePaymentMethod): String = when (method) {
        MobilePaymentMethod.BKASH -> bkashNumber.ifBlank { method.merchantNumber }
        MobilePaymentMethod.NAGAD -> nagadNumber.ifBlank { method.merchantNumber }
        MobilePaymentMethod.ROCKET -> rocketNumber.ifBlank { method.merchantNumber }
    }
}

data class ServiceCardModel(
    val action: ServiceAction,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val badgeText: String?,
    val badgeColor: Color,
    val iconBgColor: Color,
    val iconTintColor: Color
)

data class NoticeItem(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val bodyBn: String,
    val bodyEn: String,
    val dateBn: String,
    val dateEn: String,
    val categoryBn: String,
    val categoryEn: String,
    val isUrgent: Boolean = false
)

data class NotificationEntry(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val timeBn: String,
    val timeEn: String,
    val isUnread: Boolean = true
)

data class TeacherItem(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val subjectBn: String,
    val subjectEn: String,
    val qualification: String,
    val departmentBn: String,
    val departmentEn: String,
    val phone: String
)

data class BloodDonorItem(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val bloodGroup: String,
    val roleBn: String,
    val roleEn: String,
    val areaBn: String,
    val areaEn: String,
    val phone: String,
    val available: Boolean = true,
    val consented: Boolean = true,
    val verified: Boolean = true
)

data class BloodRequestItem(
    val id: String,
    val patientName: String,
    val bloodGroup: String,
    val unitsNeeded: String,
    val area: String,
    val contactPhone: String,
    val urgency: String = "Urgent",
    val createdAt: String = "Today",
    val status: String = "OPEN"
)

data class ExamRoutineItem(
    val id: String,
    val examName: String,
    val className: String,
    val section: String,
    val subjectBn: String,
    val subjectEn: String,
    val dateBn: String,
    val dateEn: String,
    val dayBn: String,
    val dayEn: String,
    val startTime: String,
    val endTime: String,
    val roomBn: String,
    val roomEn: String,
    val examType: String = "Written",
    val instructions: String = "Bring Admit Card and school ID 15 minutes before exam.",
    val isPublished: Boolean = true
) {
    val timeBn: String get() = "$startTime – $endTime"
    val timeEn: String get() = "$startTime – $endTime"
}

data class SyllabusItem(
    val id: String,
    val className: String,
    val subjectBn: String,
    val subjectEn: String,
    val term: String,
    val chaptersBn: String,
    val chaptersEn: String,
    val notesBn: String,
    val notesEn: String,
    val isPublished: Boolean = true
)

data class SubjectMark(
    val subjectBn: String,
    val subjectEn: String,
    val fullMarks: Int,
    val passMarks: Int,
    val obtainedMarks: Int,
    val grade: String,
    val gpa: Double
)

data class StudentResultItem(
    val id: String,
    val studentId: String,
    val studentNameBn: String,
    val studentNameEn: String,
    val roll: String,
    val className: String,
    val section: String,
    val examName: String,
    val subjectMarks: List<SubjectMark>,
    val totalMarks: Int,
    val totalFullMarks: Int,
    val gpa: String,
    val grade: String,
    val position: String,
    val remarksBn: String,
    val remarksEn: String,
    val isPublished: Boolean = true
)

data class AdmitCardItem(
    val id: String,
    val studentId: String,
    val studentNameBn: String,
    val studentNameEn: String,
    val className: String,
    val section: String,
    val roll: String,
    val examName: String,
    val examSession: String,
    val examDateRange: String,
    val examCenterBn: String,
    val examCenterEn: String,
    val instructionsBn: String,
    val instructionsEn: String,
    val isPublished: Boolean = true
)

data class AcademicEventItem(
    val titleBn: String,
    val titleEn: String,
    val dateBn: String,
    val dateEn: String,
    val typeBn: String,
    val typeEn: String
)

data class FeeRecordItem(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val amount: String,
    val dueDateBn: String,
    val dueDateEn: String,
    val isPaid: Boolean
)

data class LibraryBookItem(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val authorBn: String,
    val authorEn: String,
    val categoryBn: String,
    val categoryEn: String,
    val isAvailable: Boolean = true
)

data class ClubItem(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val scheduleBn: String,
    val scheduleEn: String,
    val membersCount: Int,
    val joined: Boolean = false
)

data class StudentDirectoryItem(
    val id: String,
    val studentId: String,
    val nameBn: String,
    val nameEn: String,
    val className: String,
    val classBn: String,
    val classEn: String,
    val section: String,
    val roll: String,
    val bloodGroup: String,
    val gpa: String,
    val guardianNameBn: String,
    val guardianNameEn: String,
    val emergencyPhone: String,
    val dateOfBirth: String = "",
    val gender: String = "Male",
    val fatherName: String = "",
    val motherName: String = "",
    val address: String = "",
    val admissionDate: String = "2026-01-01",
    val academicYear: String = "2026",
    val photoUri: String? = null,
    val status: String = "Active",
    val userId: String = "",
    val groupName: String? = null
) {
    fun resolvedGroupName(): String? {
        if (!className.equals("Class 9", ignoreCase = true)) return null
        val explicit = groupName?.trim()?.takeIf { it.isNotEmpty() }
        if (explicit != null) return explicit
        return when {
            section.equals("Science", ignoreCase = true) -> "Science"
            section.equals("Humanities", ignoreCase = true) -> "Humanities"
            section.equals("Commerce", ignoreCase = true) -> "Commerce"
            section.equals("Business Studies", ignoreCase = true) -> "Commerce"
            else -> "Science"
        }
    }
}

data class ResultLookupOutcome(
    val found: Boolean,
    val studentNameBn: String = "",
    val studentNameEn: String = "",
    val classLabel: String = "",
    val roll: String = "",
    val gpa: String = "",
    val grade: String = "",
    val statusBn: String = "",
    val statusEn: String = ""
)

enum class PortalCategory(
    val labelEn: String,
    val labelBn: String
) {
    ADMISSION("Admission", "ভর্তি"),
    ADMIT_CARD("Admit Card", "প্রবেশপত্র"),
    EXAM_ROUTINE("Exam Routine", "পরীক্ষার রুটিন"),
    SYLLABUS("Syllabus", "সিলেবাস"),
    ATTENDANCE("Attendance", "উপস্থিতি"),
    RESULT("Result", "ফলাফল"),
    BLOOD_DONATE("Blood Donate", "রক্তদান");

    fun subCategories(): List<String> = when (this) {
        EXAM_ROUTINE -> EXAM_ROUTINE_SUBCATEGORIES
        RESULT -> RESULT_SUBCATEGORIES
        else -> emptyList()
    }
}

val EXAM_ROUTINE_SUBCATEGORIES: List<String> = listOf(
    "Admission", "Weekly", "1st Term", "2nd Term", "Final"
)

val RESULT_SUBCATEGORIES: List<String> = listOf(
    "Admission", "Weekly", "1st Term", "2nd Term"
)

val PORTAL_CLASSES: List<String> = listOf(
    "Play", "KG",
    "Class 1", "Class 2", "Class 3", "Class 4", "Class 5",
    "Class 6", "Class 7", "Class 8", "Class 9"
)

val PORTAL_CLASS9_GROUPS: List<String> = listOf(
    "Science", "Humanities", "Commerce"
)

data class PortalPreviewMetric(
    val labelEn: String,
    val labelBn: String,
    val value: String
)

data class PortalPreviewRecord(
    val category: PortalCategory,
    val subCategory: String? = null,
    val className: String,
    val groupName: String? = null,
    val rollNumber: String,
    val studentNameBn: String,
    val studentNameEn: String,
    val studentId: String,
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String,
    val statusBadgeEn: String,
    val statusBadgeBn: String,
    val metrics: List<PortalPreviewMetric>,
    val tableHeadersEn: List<String>,
    val tableHeadersBn: List<String>,
    val tableRows: List<List<String>>,
    val footerNoteEn: String,
    val footerNoteBn: String
)

enum class MobilePaymentMethod(
    val labelEn: String,
    val labelBn: String,
    val merchantNumber: String,
    val ussdCode: String,
    val brandColorHex: Long
) {
    BKASH("bKash", "বিকাশ", "01711-002233", "*247#", 0xFFE2136E),
    NAGAD("Nagad", "নগদ", "01712-004455", "*167#", 0xFFF6921E),
    ROCKET("Rocket", "রকেট", "01713-0066778", "*322#", 0xFF8C3494)
}

data class SchoolFeeCatalogItem(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val amountBdt: Int,
    val defaultSelected: Boolean = false
)

val DEFAULT_SCHOOL_FEE_CATALOG: List<SchoolFeeCatalogItem> = listOf(
    SchoolFeeCatalogItem("fee_monthly", "Monthly Fee", "মাসিক বেতন", 800, defaultSelected = true),
    SchoolFeeCatalogItem("fee_session", "Session Fee", "সেশন ফি", 1500),
    SchoolFeeCatalogItem("fee_admission", "Admission Fee", "ভর্তি ফি", 2000),
    SchoolFeeCatalogItem("fee_exam", "Exam Fee", "পরীক্ষার ফি", 500),
    SchoolFeeCatalogItem("fee_lab_library", "Lab / Library Fee", "ল্যাব ও লাইব্রেরি ফি", 400),
    SchoolFeeCatalogItem("fee_transport", "Transport / Bus Fee", "যাতায়াত/বাস ফি", 1200),
    SchoolFeeCatalogItem("fee_sports_cultural", "Sports & Cultural Fee", "ক্রীড়া ও সাংস্কৃতিক ফি", 300),
    SchoolFeeCatalogItem("fee_development", "Development / Miscellaneous Fee", "উন্নয়ন ও বিবিধ ফি", 350)
)

data class FeePaymentReceipt(
    val receiptNo: String,
    val studentNameOrRoll: String,
    val className: String,
    val groupName: String? = null,
    val selectedFees: List<SchoolFeeCatalogItem>,
    val totalAmountBdt: Int,
    val paymentMethod: MobilePaymentMethod,
    val transactionId: String,
    val paidAt: String
)

data class AdmissionTrackingRecord(
    val trackingId: String,
    val studentName: String,
    val applyingClass: String,
    val groupName: String? = null,
    val guardianName: String,
    val phone: String,
    val submittedAt: String,
    val statusEn: String = "Under Review",
    val statusBn: String = "পর্যালোচনাধীন"
)

enum class QrAttendanceStatus(val labelBn: String, val labelEn: String) {
    PRESENT("উপস্থিত", "Present"),
    ABSENT("অনুপস্থিত", "Absent")
}

data class AttendanceScanRecord(
    val id: String,
    val dateIso: String,
    val studentId: String,
    val studentNameBn: String,
    val studentNameEn: String,
    val className: String,
    val groupName: String? = null,
    val roll: String,
    val guardianPhone: String,
    val status: QrAttendanceStatus,
    val timestampLabel: String,
    val scanMethod: String = "QR Camera"
)

data class QrScanResultBanner(
    val studentId: String,
    val studentNameBn: String,
    val studentNameEn: String,
    val className: String,
    val groupName: String? = null,
    val roll: String,
    val guardianPhone: String,
    val timestampLabel: String,
    val isDuplicateToday: Boolean
)

enum class SmsDeliveryStatus(val labelBn: String, val labelEn: String) {
    SENT("পাঠানো হয়েছে", "Sent"),
    PENDING("অপেক্ষমাণ (SMS App)", "Pending"),
    FAILED("ব্যর্থ", "Failed")
}

data class SmsGatewayConfig(
    val webhookUrl: String = "",
    val apiKey: String = "",
    val senderId: String = "MKGS-SCHOOL",
    val templateAbsentBn: String = "প্রিয় অভিভাবক, আজ {date} তারিখে {name} ({class}, রোল {roll}) স্কুলে অনুপস্থিত রয়েছে। — মোগলবাসা স্কুল",
    val templateAbsentEn: String = "Dear Parent, {name} ({class}, Roll {roll}) is ABSENT today ({date}). Please contact Mogolbasa School if needed.",
    val templatePresentBn: String = "প্রিয় অভিভাবক, {name} ({class}, রোল {roll}) আজ {date} তারিখে {time}-এ নিরাপদে স্কুলে উপস্থিত হয়েছে। — মোগলবাসা স্কুল",
    val templatePresentEn: String = "Dear Parent, {name} ({class}, Roll {roll}) arrived safely at Mogolbasa School at {time} on {date}."
)

data class SmsDispatchLog(
    val id: String,
    val studentId: String,
    val studentName: String,
    val recipientPhone: String,
    val messagePreview: String,
    val targetType: QrAttendanceStatus,
    val status: SmsDeliveryStatus,
    val channel: String,
    val timestamp: String,
    val errorNote: String? = null
)


