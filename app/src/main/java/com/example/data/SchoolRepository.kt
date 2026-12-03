package com.example.data

import com.example.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SchoolRepoAcademicSnapshot(
    val examRoutines: List<ExamRoutineItem> = emptyList(),
    val syllabi: List<SyllabusItem> = emptyList(),
    val results: List<StudentResultItem> = emptyList(),
    val admitCards: List<AdmitCardItem> = emptyList(),
    val students: List<StudentDirectoryItem> = emptyList(),
    val teachers: List<TeacherItem> = emptyList(),
    val fees: List<FeeRecordItem> = emptyList()
)

class SchoolRepository {

    private val accounts = mutableListOf<UserAccount>()
    private val securityRequests = mutableListOf<SecurityRequest>()
    private val auditLogs = mutableListOf<AuditLogEntry>()
    private val examRoutines = mutableListOf<ExamRoutineItem>()
    private val syllabi = mutableListOf<SyllabusItem>()
    private val results = mutableListOf<StudentResultItem>()
    private val admitCards = mutableListOf<AdmitCardItem>()
    private val students = mutableListOf<StudentDirectoryItem>()
    private val teachers = mutableListOf<TeacherItem>()
    private val fees = mutableListOf<FeeRecordItem>()

    init {
        seedAccounts()
        seedStudentsAndTeachers()
        seedExamRoutines()
        seedSyllabi()
        seedResults()
        seedAdmitCards()
        seedFees()
        logAction("SYSTEM", "SYSTEM", "SYSTEM_INIT", "Seeded hashed RBAC accounts & academic records")
    }

    fun exportAcademicSnapshot(): SchoolRepoAcademicSnapshot = SchoolRepoAcademicSnapshot(
        examRoutines = examRoutines.toList(),
        syllabi = syllabi.toList(),
        results = results.toList(),
        admitCards = admitCards.toList(),
        students = students.toList(),
        teachers = teachers.toList(),
        fees = fees.toList()
    )

    fun applyAcademicSnapshot(snapshot: SchoolRepoAcademicSnapshot) {
        examRoutines.clear()
        examRoutines += snapshot.examRoutines
        syllabi.clear()
        syllabi += snapshot.syllabi
        results.clear()
        results += snapshot.results
        admitCards.clear()
        admitCards += snapshot.admitCards
        students.clear()
        students += snapshot.students
        teachers.clear()
        teachers += snapshot.teachers
        fees.clear()
        fees += snapshot.fees
    }

    fun applyExternalMultiSchoolSession(user: MultiSchoolUser, effectiveRole: AppRole = user.role): UserAccount {
        val mappedRole = when (effectiveRole) {
            AppRole.MASTER_ADMIN -> UserRole.MASTER_ADMIN
            AppRole.PORICHALOK -> UserRole.DIRECTOR
            AppRole.TEACHER_ADMIN -> UserRole.TEACHER
            AppRole.USER -> UserRole.STUDENT
        }
        val syntheticUid = "ms_${user.schoolId}_${user.userId}_${mappedRole.name}"
        val account = UserAccount(
            uid = syntheticUid,
            userId = user.userId,
            displayNameBn = user.name.ifBlank { user.userId },
            displayNameEn = user.name.ifBlank { user.userId },
            role = mappedRole,
            saltHex = "00",
            passwordHashHex = "00",
            isLocked = !user.isActive,
            email = if (user.emailOrPhone.contains("@")) user.emailOrPhone else "",
            phone = user.emailOrPhone,
            teacherPermissions = TeacherPermissions(
                canManageRoutine = true,
                canManageSyllabus = true,
                canManageResult = true,
                canManageAdmitCard = true
            )
        )
        val idx = accounts.indexOfFirst { it.uid == syntheticUid }
        if (idx >= 0) {
            accounts[idx] = account
        } else {
            accounts.add(account)
        }
        return account
    }

    private fun seedAccounts() {
        // Precomputed PBKDF2-HMAC-SHA256 (10,000 iterations) salted hashes. Zero plaintext passwords in source code.
        accounts += listOf(
            UserAccount(
                uid = "uid_master",
                userId = "MASTER-ADMIN",
                displayNameBn = "মিজানুর রহমান (মাস্টার অ্যাডমিন)",
                displayNameEn = "Mijanur Rahman (Master Admin)",
                role = UserRole.MASTER_ADMIN,
                saltHex = "faf4e6bba9e3939f5173e3ef7e5c86d4",
                passwordHashHex = "06dc2f5696889a5bb2b5c1851fec7534e1ac08d7f9e8de75ae1050f837441bbe",
                email = "mijanurrahmanmiraj2006@gmail.com",
                phone = "+880 1711-002233"
            ),
            UserAccount(
                uid = "uid_director",
                userId = "porichalok2000",
                displayNameBn = "মো: আলম মিয়া (পরিচালক / প্রধান শিক্ষক)",
                displayNameEn = "Md. Alam Mia (Director / Head Teacher)",
                role = UserRole.DIRECTOR,
                saltHex = "d92015f741686a4f39711ce0f8211b96",
                passwordHashHex = "55190203f5f49bda3e57bb185031572cb1cce4538425ddbe1801f097b14a4c1a",
                phone = "+880 1711-112233"
            ),
            UserAccount(
                uid = "uid_teacher",
                userId = "teacher2000",
                displayNameBn = "মো: রফিকুল ইসলাম (সিনিয়র শিক্ষক)",
                displayNameEn = "Md. Rafiqul Islam (Senior Teacher)",
                role = UserRole.TEACHER,
                saltHex = "e2818c7d0214cef9acedd350184f5118",
                passwordHashHex = "9c1e7c7072be801f24f833b56736ba311cc4330eef667b5af5024a86c3656112",
                phone = "+880 1713-556677",
                teacherPermissions = TeacherPermissions(
                    canManageRoutine = true,
                    canManageSyllabus = true,
                    canManageResult = true,
                    canManageAdmitCard = true
                )
            ),
            UserAccount(
                uid = "uid_student_104",
                userId = "student104",
                displayNameBn = "তাহমিদুর রহমান",
                displayNameEn = "Tahmidur Rahman",
                role = UserRole.STUDENT,
                saltHex = "b3bef40705c1da1a16a4e9d0152bf68e",
                passwordHashHex = "4556f0aae823782944e81b0e540978daa64a7633e6a461f441936a1fde1ac70f",
                studentId = "MKGS-2026-104",
                className = "Class 10",
                section = "Section A",
                roll = "104",
                email = "tahmidur104@gmail.com",
                phone = "+880 1712-448890"
            ),
            UserAccount(
                uid = "uid_student_101",
                userId = "student101",
                displayNameBn = "নুসরাত জাহান মিম",
                displayNameEn = "Nusrat Jahan Mim",
                role = UserRole.STUDENT,
                saltHex = "e8de0024a595a9ebeb26023a4f0c8417",
                passwordHashHex = "780888ea4675674cdb2d427b4451258b176844c8dc08636d769f685385b39595",
                studentId = "MKGS-2026-101",
                className = "Class 10",
                section = "Section A",
                roll = "101",
                email = "nusrat101@gmail.com",
                phone = "+880 1711-889900"
            ),
            UserAccount(
                uid = "uid_student_205",
                userId = "student205",
                displayNameBn = "সাদমান সাকিব",
                displayNameEn = "Sadman Sakib",
                role = UserRole.STUDENT,
                saltHex = "a0231455d9b24922acc331f12bb20e28",
                passwordHashHex = "13a6c282c8f01bfed3ae195c9fcd9045daed0441e9baae2f1844d5dd9fef1037",
                studentId = "MKGS-2026-205",
                className = "Class 9",
                section = "Section A",
                roll = "205",
                email = "sadman205@gmail.com",
                phone = "+880 1811-223344"
            )
        )
    }

    private fun seedStudentsAndTeachers() {
        students += listOf(
            StudentDirectoryItem("s1", "MKGS-2026-104", "তাহমিদুর রহমান", "Tahmidur Rahman", "Class 10", "১০ম শ্রেণি", "Class 10", "Section A", "104", "A+", "5.00", "মো: আশরাফুর রহমান", "Md. Ashrafur Rahman", "+880 1712-448890"),
            StudentDirectoryItem("s2", "MKGS-2026-101", "নুসরাত জাহান মিম", "Nusrat Jahan Mim", "Class 10", "১০ম শ্রেণি", "Class 10", "Section A", "101", "O+", "5.00", "মো: হাবিবুর রহমান", "Md. Habibur Rahman", "+880 1711-889900"),
            StudentDirectoryItem("s3", "MKGS-2026-205", "সাদমান সাকিব", "Sadman Sakib", "Class 9", "৯ম শ্রেণি", "Class 9", "Section A", "205", "B+", "4.92", "মো: কামরুল ইসলাম", "Md. Kamrul Islam", "+880 1811-223344"),
            StudentDirectoryItem("s4", "MKGS-2026-302", "আরিফা তাসনিম", "Arifa Tasnim", "Class 8", "৮ম শ্রেণি", "Class 8", "Section B", "302", "AB+", "4.95", "মো: আনোয়ার হোসেন", "Md. Anwar Hossain", "+880 1912-556677"),
            StudentDirectoryItem("s5", "MKGS-2026-408", "রাইয়ান করিম", "Raiyan Karim", "Class 5", "৫ম শ্রেণি", "Class 5", "Section A", "408", "O-", "4.88", "মো: রেজাউল করিম", "Md. Rezaul Karim", "+880 1611-778899")
        )
        teachers += listOf(
            TeacherItem("t1", "মো: আলম মিয়া", "Md. Alam Mia", "বাংলা ও প্রশাসন", "Bangla & Admin", "M.A, B.Ed", "প্রশাসন", "Admin", "+880 1711-112233"),
            TeacherItem("t2", "ফারহানা আক্তার", "Farhana Akter", "ইংরেজি সাহিত্য", "English Literature", "M.A in English", "ভাষা", "Language", "+880 1712-334455"),
            TeacherItem("t3", "মো: রফিকুল ইসলাম", "Md. Rafiqul Islam", "উচ্চতর গণিত", "Higher Mathematics", "M.Sc in Math", "বিজ্ঞান", "Science", "+880 1713-556677"),
            TeacherItem("t4", "সাবরিনা সুলতানা", "Sabrina Sultana", "পদার্থ ও রসায়ন", "Physics & Chemistry", "M.Sc in Physics", "বিজ্ঞান", "Science", "+880 1714-778899"),
            TeacherItem("t5", "তানভীর আহমেদ", "Tanvir Ahmed", "তথ্য ও যোগাযোগ প্রযুক্তি", "ICT & Coding", "B.Sc in CSE", "প্রযুক্তি", "Tech", "+880 1715-990011"),
            TeacherItem("t6", "নাজমুন নাহার", "Najmun Nahar", "প্রাথমিক ও কিন্ডারগার্টেন", "Primary & Kindergarten", "B.Ed, M.S.S", "প্রাথমিক", "Primary", "+880 1716-223344")
        )
    }

    private fun seedExamRoutines() {
        examRoutines += listOf(
            ExamRoutineItem("er1", "Annual Examination 2026", "Class 10", "Section A", "বাংলা ১ম পত্র", "Bangla 1st Paper", "01 Dec 2026", "01 Dec 2026", "মঙ্গলবার", "Tuesday", "10:00 AM", "1:00 PM", "ভবন-ক, কক্ষ ১০১", "Room 101", "Written", "Bring Admit Card & Geometry Box.", true),
            ExamRoutineItem("er2", "Annual Examination 2026", "Class 10", "Section A", "ইংরেজি ১ম পত্র", "English 1st Paper", "03 Dec 2026", "03 Dec 2026", "বৃহস্পতিবার", "Thursday", "10:00 AM", "1:00 PM", "ভবন-ক, কক্ষ ১০১", "Room 101", "Written", "Blue/Black ballpoint pen only.", true),
            ExamRoutineItem("er3", "Annual Examination 2026", "Class 10", "Section A", "সাধারণ গণিত", "General Mathematics", "06 Dec 2026", "06 Dec 2026", "রবিবার", "Sunday", "10:00 AM", "1:00 PM", "ভবন-খ, কক্ষ ২০৩", "Room 203", "Written", "Non-programmable calculator allowed.", true),
            ExamRoutineItem("er4", "Annual Examination 2026", "Class 10", "Section A", "বিজ্ঞান ও তথ্যপ্রযুক্তি", "Science & ICT", "09 Dec 2026", "09 Dec 2026", "বুধবার", "Wednesday", "10:00 AM", "12:30 PM", "বিজ্ঞান ল্যাব হল", "Science Lab Hall", "Written + Practical", "Arrive 15 mins early.", true),
            ExamRoutineItem("er5", "Annual Examination 2026", "Class 9", "Section A", "বাংলা ১ম ও ২য় পত্র", "Bangla 1st & 2nd", "02 Dec 2026", "02 Dec 2026", "বুধবার", "Wednesday", "10:00 AM", "1:00 PM", "ভবন-ক, কক্ষ ১০৪", "Room 104", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("er6", "Annual Examination 2026", "Class 9", "Section A", "উচ্চতর গণিত", "Higher Mathematics", "05 Dec 2026", "05 Dec 2026", "শনিবার", "Saturday", "10:00 AM", "1:00 PM", "ভবন-খ, কক্ষ ২০৪", "Room 204", "Written", "Graph paper provided in hall.", true),
            ExamRoutineItem("er7", "Annual Examination 2026", "Class 5", "Section A", "প্রাথমিক গণিত", "Primary Mathematics", "01 Dec 2026", "01 Dec 2026", "মঙ্গলবার", "Tuesday", "9:30 AM", "12:00 PM", "প্রাথমিক ভবন-১০২", "Primary Block 102", "Written", "Carry school ID.", true),
            ExamRoutineItem("er8", "Annual Evaluation 2026", "Play", "Section A", "ছড়া, বর্ণ ও অঙ্কন", "Rhymes, Alphabet & Drawing", "02 Dec 2026", "02 Dec 2026", "বুধবার", "Wednesday", "9:30 AM", "11:00 AM", "কিডস জোন-১", "Kids Zone 1", "Oral & Activity", "Bring color pencils.", true),
            ExamRoutineItem("er9", "Annual Evaluation 2026", "KG", "Section A", "বাংলা, ইংরেজি ও সংখ্যা", "Bangla, English & Numbers", "03 Dec 2026", "03 Dec 2026", "বৃহস্পতিবার", "Thursday", "9:30 AM", "11:30 AM", "কিডস জোন-২", "Kids Zone 2", "Oral & Written", "Parents wait in reception.", true),
            ExamRoutineItem("er10", "Annual Examination 2026", "Class 1", "Section A", "আমার বাংলা বই", "Bangla", "01 Dec 2026", "01 Dec 2026", "মঙ্গলবার", "Tuesday", "10:00 AM", "12:00 PM", "কক্ষ-১১১", "Room 111", "Written", "Clean handwriting.", true),
            ExamRoutineItem("er11", "Annual Examination 2026", "Class 8", "Section B", "বিজ্ঞান ও গণিত", "Science & Math", "04 Dec 2026", "04 Dec 2026", "শুক্রবার", "Friday", "10:00 AM", "1:00 PM", "কক্ষ-২০১", "Room 201", "Written", "Bring Admit Card.", true)
        )
    }

    private fun seedSyllabi() {
        syllabi += listOf(
            SyllabusItem("sy1", "Class 1", "বাংলা", "Bangla", "Annual 2026", "অধ্যায় ১–৮: স্বরবর্ণ, ব্যঞ্জনবর্ণ, যুক্তবর্ণ ও ছড়া", "Chapters 1–8: Vowels, Consonants, Rhymes", "বানান অনুশীলন ও হাতের লেখা", "Spelling practice & handwriting", true),
            SyllabusItem("sy2", "Class 1", "ইংরেজি", "English", "Annual 2026", "Units 1–10: Alphabet, Simple Words, Greetings & Rhymes", "Units 1–10: Alphabet, Simple Words, Greetings & Rhymes", "মৌখিক পড়া ও শব্দার্থ", "Oral reading & vocabulary", true),
            SyllabusItem("sy3", "Class 1", "গণিত", "Mathematics", "Annual 2026", "১–১০০ সংখ্যা গণনা, যোগ, বিয়োগ ও আকার", "Numbers 1–100, Addition, Subtraction & Shapes", "নামতা ১–৫", "Multiplication tables 1–5", true),
            SyllabusItem("sy4", "Class 1", "বিজ্ঞান", "Science", "Annual 2026", "আমাদের পরিবেশ, উদ্ভিদ, প্রাণী ও পরিচ্ছন্নতা", "Our Environment, Plants, Animals & Hygiene", "সচিত্র প্রকল্প", "Illustrated chart activity", true),
            SyllabusItem("sy5", "Class 1", "ধর্ম ও নৈতিক শিক্ষা", "Religion", "Annual 2026", "নৈতিক গল্প, সত্যবাদিতা, শ্রদ্ধাবোধ ও প্রাথমিক দোয়া", "Moral stories, truthfulness, respect & basic prayers", "দৈনন্দিন শিষ্টাচার", "Daily etiquette", true),

            SyllabusItem("sy6", "Class 10", "বাংলা", "Bangla", "Annual 2026", "গদ্য (অধ্যায় ১–১০), পদ্য (১–১০), ব্যাকরণ ও নির্মিতি", "Prose (Ch 1–10), Poetry (1–10), Grammar & Essay", "সৃজনশীল ও বহুনির্বাচনি", "Creative & MCQ format", true),
            SyllabusItem("sy7", "Class 10", "ইংরেজি", "English", "Annual 2026", "English For Today Units 1–12, Grammar (Narration, Voice, Connectors), Paragraph & Email", "English For Today Units 1–12, Grammar, Paragraph & Email", "মডেল টেস্ট প্রশ্নপত্র", "Board standard model papers", true),
            SyllabusItem("sy8", "Class 10", "গণিত", "Mathematics", "Annual 2026", "বীজগণিত (অধ্যায় ২–৪), জ্যামিতি (বৃত্ত ও সম্পাদ্য), ত্রিকোণমিতি (৯–১০) ও পরিসংখ্যান", "Algebra (Ch 2–4), Geometry (Circles), Trigonometry (9–10) & Statistics", "জ্যামিতি ও পরিমিতি অনুশীলন", "Geometry & mensuration drills", true),
            SyllabusItem("sy9", "Class 10", "বিজ্ঞান", "Science", "Annual 2026", "পদার্থের অবস্থা, রাসায়নিক বন্ধন, জীবকোষ ও জিনতত্ত্ব", "States of Matter, Chemical Bonds, Cell Biology & Genetics", "ল্যাব ব্যবহারিক নোটবুক", "Lab practical notebook", true),
            SyllabusItem("sy10", "Class 10", "ধর্ম ও নৈতিক শিক্ষা", "Religion", "Annual 2026", "অধ্যায় ১–৫: আকাইদ, ইবাদত, আখলাক ও জীবনাদর্শ", "Chapters 1–5: Beliefs, Worship, Ethics & Biographies", "সৃজনশীল অনুশীলন", "Structured Q&A", true),

            SyllabusItem("sy11", "Play", "বাংলা ও ছড়া", "Bangla & Rhymes", "Annual 2026", "ছবি দেখে স্বরবর্ণ চেনা, ৪টি ছড়া ও রঙ করা", "Picture alphabet recognition, 4 rhymes & coloring", "মৌখিক মূল্যায়ন", "Oral & playful assessment", true),
            SyllabusItem("sy12", "KG", "ইংরেজি ও গণিত", "English & Math", "Annual 2026", "A–Z Phonics, 1–50 Counting, Simple Addition", "A–Z Phonics, 1–50 Counting, Simple Addition", "শ্রেণি কার্যক্রম", "Activity workbook", true),
            SyllabusItem("sy13", "Class 9", "বিজ্ঞান", "Science", "Annual 2026", "বল ও গতি, কাজ-ক্ষমতা-শক্তি, পর্যায় সারণি", "Force & Motion, Work-Power-Energy, Periodic Table", "সৃজনশীল ও ব্যবহারিক", "Creative & Practical", true)
        )
    }

    private fun seedResults() {
        results += listOf(
            StudentResultItem(
                id = "res_104",
                studentId = "MKGS-2026-104",
                studentNameBn = "তাহমিদুর রহমান",
                studentNameEn = "Tahmidur Rahman",
                roll = "104",
                className = "Class 10",
                section = "Section A",
                examName = "Annual Examination 2026",
                subjectMarks = listOf(
                    SubjectMark("বাংলা", "Bangla", 100, 33, 88, "A+", 5.0),
                    SubjectMark("ইংরেজি", "English", 100, 33, 86, "A+", 5.0),
                    SubjectMark("গণিত", "Mathematics", 100, 33, 95, "A+", 5.0),
                    SubjectMark("বিজ্ঞান", "Science", 100, 33, 91, "A+", 5.0),
                    SubjectMark("ধর্ম ও নৈতিক শিক্ষা", "Religion", 100, 33, 92, "A+", 5.0)
                ),
                totalMarks = 452,
                totalFullMarks = 500,
                gpa = "5.00",
                grade = "A+",
                position = "2nd",
                remarksBn = "অসাধারণ কৃতিত্ব! মেধা তালিকায় উত্তীর্ণ।",
                remarksEn = "Outstanding performance! Passed with Merit.",
                isPublished = true
            ),
            StudentResultItem(
                id = "res_101",
                studentId = "MKGS-2026-101",
                studentNameBn = "নুসরাত জাহান মিম",
                studentNameEn = "Nusrat Jahan Mim",
                roll = "101",
                className = "Class 10",
                section = "Section A",
                examName = "Annual Examination 2026",
                subjectMarks = listOf(
                    SubjectMark("বাংলা", "Bangla", 100, 33, 92, "A+", 5.0),
                    SubjectMark("ইংরেজি", "English", 100, 33, 90, "A+", 5.0),
                    SubjectMark("গণিত", "Mathematics", 100, 33, 94, "A+", 5.0),
                    SubjectMark("বিজ্ঞান", "Science", 100, 33, 93, "A+", 5.0),
                    SubjectMark("ধর্ম ও নৈতিক শিক্ষা", "Religion", 100, 33, 91, "A+", 5.0)
                ),
                totalMarks = 460,
                totalFullMarks = 500,
                gpa = "5.00",
                grade = "A+",
                position = "1st",
                remarksBn = "প্রথম স্থান অধিকারী। অভিনন্দন!",
                remarksEn = "Secured 1st Position in Class 10. Congratulations!",
                isPublished = true
            ),
            StudentResultItem(
                id = "res_205",
                studentId = "MKGS-2026-205",
                studentNameBn = "সাদমান সাকিব",
                studentNameEn = "Sadman Sakib",
                roll = "205",
                className = "Class 9",
                section = "Section A",
                examName = "Annual Examination 2026",
                subjectMarks = listOf(
                    SubjectMark("বাংলা", "Bangla", 100, 33, 81, "A+", 5.0),
                    SubjectMark("ইংরেজি", "English", 100, 33, 78, "A", 4.0),
                    SubjectMark("গণিত", "Mathematics", 100, 33, 89, "A+", 5.0),
                    SubjectMark("বিজ্ঞান", "Science", 100, 33, 84, "A+", 5.0)
                ),
                totalMarks = 332,
                totalFullMarks = 400,
                gpa = "4.75",
                grade = "A",
                position = "3rd",
                remarksBn = "ভালো ফলাফল। আরও মনোযোগী হলে জিপিএ ৫.০০ সম্ভব।",
                remarksEn = "Very good result. Keep striving for GPA 5.00.",
                isPublished = true
            )
        )
    }

    private fun seedAdmitCards() {
        admitCards += listOf(
            AdmitCardItem(
                id = "ac_104",
                studentId = "MKGS-2026-104",
                studentNameBn = "তাহমিদুর রহমান",
                studentNameEn = "Tahmidur Rahman",
                className = "Class 10",
                section = "Section A",
                roll = "104",
                examName = "Annual Examination 2026",
                examSession = "2026",
                examDateRange = "01 Dec 2026 – 09 Dec 2026",
                examCenterBn = "মোগলবাসা কিন্ডারগার্টেন গার্ডেন স্কুল (প্রধান ক্যাম্পাস)",
                examCenterEn = "Mogolbasa Kindergarten & Garden School (Main Campus)",
                instructionsBn = "১. পরীক্ষার অন্তত ১৫ মিনিট পূর্বে কেন্দ্রে উপস্থিত হতে হবে।\n২. প্রবেশপত্র ও স্কুল আইডি কার্ড সাথে রাখা বাধ্যতামূলক।\n৩. মোবাইল বা কোনো ইলেকট্রনিক ডিভাইস আনা নিষিদ্ধ।",
                instructionsEn = "1. Report at exam hall at least 15 minutes before start.\n2. Admit Card and School ID are mandatory.\n3. Mobile phones or smart devices are strictly prohibited.",
                isPublished = true
            ),
            AdmitCardItem(
                id = "ac_101",
                studentId = "MKGS-2026-101",
                studentNameBn = "নুসরাত জাহান মিম",
                studentNameEn = "Nusrat Jahan Mim",
                className = "Class 10",
                section = "Section A",
                roll = "101",
                examName = "Annual Examination 2026",
                examSession = "2026",
                examDateRange = "01 Dec 2026 – 09 Dec 2026",
                examCenterBn = "মোগলবাসা কিন্ডারগার্টেন গার্ডেন স্কুল (প্রধান ক্যাম্পাস)",
                examCenterEn = "Mogolbasa Kindergarten & Garden School (Main Campus)",
                instructionsBn = "১. পরীক্ষার অন্তত ১৫ মিনিট পূর্বে কেন্দ্রে উপস্থিত হতে হবে।\n২. প্রবেশপত্র ও স্কুল আইডি কার্ড সাথে রাখা বাধ্যতামূলক।",
                instructionsEn = "1. Report 15 minutes before exam.\n2. Admit Card & School ID mandatory.",
                isPublished = true
            ),
            AdmitCardItem(
                id = "ac_205",
                studentId = "MKGS-2026-205",
                studentNameBn = "সাদমান সাকিব",
                studentNameEn = "Sadman Sakib",
                className = "Class 9",
                section = "Section A",
                roll = "205",
                examName = "Annual Examination 2026",
                examSession = "2026",
                examDateRange = "02 Dec 2026 – 05 Dec 2026",
                examCenterBn = "মোগলবাসা কিন্ডারগার্টেন গার্ডেন স্কুল (ভবন-ক)",
                examCenterEn = "Mogolbasa Kindergarten & Garden School (Building A)",
                instructionsBn = "১. প্রবেশপত্র সাথে আনুন।\n২. নির্ধারিত আসনে বসুন।",
                instructionsEn = "1. Bring Admit Card.\n2. Take assigned seat.",
                isPublished = true
            )
        )
    }

    private fun seedFees() {
        fees += listOf(
            FeeRecordItem("f1", "নভেম্বর ২০২৬ মাসিক বেতন", "November 2026 Tuition Fee", "৳ ১,২০০", "১০ নভেম্বর", "10 Nov", true),
            FeeRecordItem("f2", "বার্ষিক পরীক্ষা ফি ২০২৬", "Annual Exam Fee 2026", "৳ ৬৫০", "৩০ নভেম্বর", "30 Nov", false),
            FeeRecordItem("f3", "বিজ্ঞান ও কম্পিউটার ল্যাব ফি", "Science & Computer Lab Fee", "৳ ৪০০", "০৫ ডিসেম্বর", "05 Dec", false)
        )
    }

    // ==================== AUTHENTICATION & SECURITY ====================

    private fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("880") && digits.length >= 13 -> "0" + digits.drop(3)
            digits.startsWith("1") && digits.length == 10 -> "0$digits"
            else -> digits
        }
    }

    fun authenticate(userIdInput: String, passwordInput: String): Result<UserAccount> {
        val cleanId = userIdInput.trim()
        val normalizedPhone = normalizePhone(cleanId)
        val account = (if (PasswordHasher.verifyMasterAdminId(cleanId)) {
            accounts.find { it.uid == "uid_master" }
        } else null)
            ?: accounts.find { it.uid != "uid_master" && it.userId.equals(cleanId, ignoreCase = false) }
            ?: accounts.find { cleanId.contains("@") && it.email.equals(cleanId, ignoreCase = true) }
            ?: accounts.find { normalizedPhone.length >= 10 && normalizePhone(it.phone) == normalizedPhone }
            ?: run {
                logAction("GUEST", "GUEST", "LOGIN_FAILED", "Invalid User ID / Gmail / Phone")
                return Result.failure(SecurityException("Invalid User ID, Gmail, Phone or Password"))
            }

        if (account.isLocked) {
            logAction(account.userId, account.role.name, "LOGIN_BLOCKED_LOCKED", account.uid)
            return Result.failure(SecurityException("Account is locked. Contact Master Admin."))
        }

        if (!PasswordHasher.verifyPassword(passwordInput, account.saltHex, account.passwordHashHex)) {
            logAction(account.userId, account.role.name, "LOGIN_FAILED", "Wrong password")
            return Result.failure(SecurityException("Invalid User ID, Gmail, Phone or Password"))
        }

        logAction(account.userId, account.role.name, "LOGIN_SUCCESS", account.userId)
        return Result.success(account)
    }

    fun authenticateByPhoneFast(phoneInput: String, guestNameInput: String = ""): Result<UserAccount> {
        val norm = normalizePhone(phoneInput)
        if (norm.length < 10) {
            return Result.failure(IllegalArgumentException("সঠিক মোবাইল নম্বর দিন (যেমন: 017xxxxxxxx) / Enter a valid phone number"))
        }

        val existingAccount = accounts.find { normalizePhone(it.phone) == norm }
        if (existingAccount != null) {
            if (existingAccount.role != UserRole.STUDENT) {
                logAction(existingAccount.userId, existingAccount.role.name, "STAFF_PHONE_FAST_BLOCKED", norm)
                return Result.failure(
                    SecurityException("Staff/Admin accounts require ID & Password sign-in for security")
                )
            }
            if (existingAccount.isLocked) {
                return Result.failure(SecurityException("Account is locked. Contact Master Admin."))
            }
            logAction(existingAccount.userId, existingAccount.role.name, "LOGIN_PHONE_FAST", norm)
            return Result.success(existingAccount)
        }

        val dirMatch = students.find { normalizePhone(it.emergencyPhone) == norm }
        if (dirMatch != null) {
            val uid = "uid_phone_${System.currentTimeMillis()}"
            val salt = PasswordHasher.generateSaltHex()
            val hash = PasswordHasher.hashPassword(norm, salt)
            val linked = UserAccount(
                uid = uid,
                userId = dirMatch.userId.ifBlank { norm },
                displayNameBn = dirMatch.nameBn,
                displayNameEn = dirMatch.nameEn,
                role = UserRole.STUDENT,
                saltHex = salt,
                passwordHashHex = hash,
                studentId = dirMatch.studentId,
                className = dirMatch.className,
                section = dirMatch.section,
                roll = dirMatch.roll,
                phone = phoneInput.trim()
            )
            accounts.add(linked)
            logAction(linked.userId, linked.role.name, "LOGIN_PHONE_DIRECTORY_LINKED", norm)
            return Result.success(linked)
        }

        val cleanName = guestNameInput.trim().ifBlank { "অভিভাবক / শিক্ষার্থী ($norm)" }
        val sid = "MKGS-2026-P${norm.takeLast(4)}"
        val uid = "uid_phone_${System.currentTimeMillis()}"
        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword(norm, salt)
        val newAccount = UserAccount(
            uid = uid,
            userId = norm,
            displayNameBn = cleanName,
            displayNameEn = guestNameInput.trim().ifBlank { "Student / Guardian ($norm)" },
            role = UserRole.STUDENT,
            saltHex = salt,
            passwordHashHex = hash,
            studentId = sid,
            className = "Class 10",
            section = "Section A",
            roll = norm.takeLast(3),
            phone = phoneInput.trim()
        )
        accounts.add(newAccount)
        logAction(norm, "STUDENT", "LOGIN_PHONE_SESSION", sid)
        return Result.success(newAccount)
    }

    fun fastLoginStudent(preferredUid: String = "uid_student_104"): Result<UserAccount> {
        val studentAccount = accounts.find { it.uid == preferredUid && it.role == UserRole.STUDENT && !it.isLocked }
            ?: accounts.firstOrNull { it.role == UserRole.STUDENT && !it.isLocked }
            ?: return Result.failure(IllegalStateException("No active student account available for fast login"))
        logAction(studentAccount.userId, studentAccount.role.name, "LOGIN_FAST_STUDENT", studentAccount.userId)
        return Result.success(studentAccount)
    }

    fun loginOrLinkWithGoogleEmail(emailInput: String, displayNameInput: String?): Result<UserAccount> {
        val cleanEmail = emailInput.trim()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Google email unavailable"))
        }
        val existing = accounts.find { it.email.equals(cleanEmail, ignoreCase = true) }
        if (existing != null) {
            if (existing.isLocked) {
                return Result.failure(SecurityException("Account is locked. Contact Master Admin."))
            }
            logAction(existing.userId, existing.role.name, "LOGIN_GOOGLE_LINKED", cleanEmail)
            return Result.success(existing)
        }

        val cleanName = displayNameInput?.trim().orEmpty().ifBlank { cleanEmail.substringBefore("@") }
        val sid = "MKGS-2026-G${(100..999).random()}"
        val uid = "uid_google_${System.currentTimeMillis()}"
        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword("google_${uid}", salt)
        val created = UserAccount(
            uid = uid,
            userId = cleanEmail,
            displayNameBn = cleanName,
            displayNameEn = cleanName,
            role = UserRole.STUDENT,
            saltHex = salt,
            passwordHashHex = hash,
            studentId = sid,
            className = "Class 10",
            section = "Section A",
            roll = sid.takeLast(3),
            email = cleanEmail
        )
        accounts.add(created)
        logAction(cleanEmail, "STUDENT", "LOGIN_GOOGLE_SESSION", sid)
        return Result.success(created)
    }

    fun getAccountByUid(uid: String): UserAccount? = accounts.find { it.uid == uid }

    fun getAllAccountsForAdmin(actorUid: String): Result<List<UserAccount>> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Only Master Admin can view all user accounts"))
        }
        return Result.success(accounts.toList())
    }

    /**
     * Direct password change is strictly restricted: ONLY Master Admin can change own password directly.
     * Director, Teacher, and Student must go through Master Admin approval.
     */
    fun changeOwnPassword(actorUid: String, currentPassword: String, newPassword: String): Result<Unit> {
        val actorIdx = accounts.indexOfFirst { it.uid == actorUid }
        if (actorIdx < 0) return Result.failure(SecurityException("Authentication required"))
        val actor = accounts[actorIdx]

        if (actor.role != UserRole.MASTER_ADMIN) {
            logAction(actor.userId, actor.role.name, "DIRECT_PASSWORD_CHANGE_DENIED", actor.userId)
            return Result.failure(
                SecurityException("Direct password change is prohibited for ${actor.role.name}. Request Master Admin approval.")
            )
        }

        if (!PasswordHasher.verifyPassword(currentPassword, actor.saltHex, actor.passwordHashHex)) {
            return Result.failure(SecurityException("Current password is incorrect"))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }

        val newSalt = PasswordHasher.generateSaltHex()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        accounts[actorIdx] = actor.copy(saltHex = newSalt, passwordHashHex = newHash)
        logAction(actor.userId, actor.role.name, "PASSWORD_CHANGED_DIRECT", actor.userId)
        return Result.success(Unit)
    }

    fun requestSecurityChange(
        userId: String,
        requestType: SecurityRequestType,
        requestedNewUserId: String?,
        requestedNewPassword: String?,
        reason: String
    ): Result<SecurityRequest> {
        val cleanTargetId = userId.trim()
        val target = (if (PasswordHasher.verifyMasterAdminId(cleanTargetId)) {
            accounts.find { it.uid == "uid_master" }
        } else null)
            ?: accounts.find { it.userId == cleanTargetId }
            ?: return Result.failure(IllegalArgumentException("User ID not found"))

        if (target.role == UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Master Admin manages credentials directly in Account Panel"))
        }

        if (requestType == SecurityRequestType.USER_ID_CHANGE && requestedNewUserId.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("New User ID is required"))
        }
        if (requestType == SecurityRequestType.USER_ID_CHANGE &&
            accounts.any { it.userId == requestedNewUserId?.trim() && it.uid != target.uid }
        ) {
            return Result.failure(IllegalArgumentException("Requested User ID is already taken"))
        }
        if (requestType == SecurityRequestType.PASSWORD_RESET &&
            (requestedNewPassword.isNullOrBlank() || requestedNewPassword.length < 6)
        ) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters"))
        }

        val newSalt = if (requestType == SecurityRequestType.PASSWORD_RESET) PasswordHasher.generateSaltHex() else null
        val newHash = if (requestType == SecurityRequestType.PASSWORD_RESET && requestedNewPassword != null && newSalt != null) {
            PasswordHasher.hashPassword(requestedNewPassword, newSalt)
        } else null

        val req = SecurityRequest(
            id = "sreq_${System.currentTimeMillis()}_${securityRequests.size + 1}",
            requesterUid = target.uid,
            requesterUserId = target.userId,
            requesterNameBn = target.displayNameBn,
            requesterNameEn = target.displayNameEn,
            requesterRole = target.role,
            requestType = requestType,
            requestedNewUserId = requestedNewUserId?.trim(),
            requestedNewSaltHex = newSalt,
            requestedNewPasswordHashHex = newHash,
            reason = reason.ifBlank { "Requested via Portal" },
            createdAt = nowTimestamp(),
            status = SecurityRequestStatus.PENDING
        )
        securityRequests.add(0, req)
        logAction(target.userId, target.role.name, "SECURITY_REQUEST_CREATED_${requestType.name}", req.id)
        return Result.success(req)
    }

    fun getSecurityRequests(actorUid: String): Result<List<SecurityRequest>> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        return if (actor.role == UserRole.MASTER_ADMIN) {
            Result.success(securityRequests.toList())
        } else {
            Result.success(securityRequests.filter { it.requesterUid == actor.uid })
        }
    }

    fun approveSecurityRequest(actorUid: String, requestId: String): Result<SecurityRequest> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            logAction(actor.userId, actor.role.name, "APPROVE_REQUEST_DENIED", requestId)
            return Result.failure(SecurityException("Only Master Admin can approve security requests"))
        }

        val reqIdx = securityRequests.indexOfFirst { it.id == requestId }
        if (reqIdx < 0) return Result.failure(IllegalArgumentException("Request not found"))
        val req = securityRequests[reqIdx]
        if (req.status != SecurityRequestStatus.PENDING) {
            return Result.failure(IllegalStateException("Request already processed"))
        }

        val userIdx = accounts.indexOfFirst { it.uid == req.requesterUid }
        if (userIdx < 0) return Result.failure(IllegalStateException("User no longer exists"))
        val targetUser = accounts[userIdx]

        val updatedUser = when (req.requestType) {
            SecurityRequestType.PASSWORD_RESET -> {
                val salt = req.requestedNewSaltHex ?: return Result.failure(IllegalStateException("Missing password salt"))
                val hash = req.requestedNewPasswordHashHex ?: return Result.failure(IllegalStateException("Missing password hash"))
                targetUser.copy(saltHex = salt, passwordHashHex = hash)
            }
            SecurityRequestType.USER_ID_CHANGE -> {
                val newId = req.requestedNewUserId ?: return Result.failure(IllegalStateException("Missing new User ID"))
                if (accounts.any { it.userId == newId && it.uid != targetUser.uid }) {
                    return Result.failure(IllegalStateException("User ID already taken"))
                }
                targetUser.copy(userId = newId)
            }
        }
        accounts[userIdx] = updatedUser

        val updatedReq = req.copy(status = SecurityRequestStatus.APPROVED, reviewedBy = actor.userId)
        securityRequests[reqIdx] = updatedReq
        logAction(actor.userId, actor.role.name, "SECURITY_REQUEST_APPROVED", "${req.requesterUserId} (${req.requestType.name})")
        return Result.success(updatedReq)
    }

    fun rejectSecurityRequest(actorUid: String, requestId: String): Result<SecurityRequest> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Only Master Admin can reject security requests"))
        }

        val reqIdx = securityRequests.indexOfFirst { it.id == requestId }
        if (reqIdx < 0) return Result.failure(IllegalArgumentException("Request not found"))
        val req = securityRequests[reqIdx]
        val updatedReq = req.copy(status = SecurityRequestStatus.REJECTED, reviewedBy = actor.userId)
        securityRequests[reqIdx] = updatedReq
        logAction(actor.userId, actor.role.name, "SECURITY_REQUEST_REJECTED", "${req.requesterUserId} (${req.requestType.name})")
        return Result.success(updatedReq)
    }

    fun resetUserPasswordByMaster(actorUid: String, targetUid: String, newPassword: String): Result<UserAccount> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Only Master Admin can reset user passwords"))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }
        val idx = accounts.indexOfFirst { it.uid == targetUid }
        if (idx < 0) return Result.failure(IllegalArgumentException("Target user not found"))

        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        val updated = accounts[idx].copy(saltHex = salt, passwordHashHex = hash)
        accounts[idx] = updated
        logAction(actor.userId, actor.role.name, "MASTER_RESET_PASSWORD", updated.userId)
        return Result.success(updated)
    }

    fun lockUnlockAccount(actorUid: String, targetUid: String, lock: Boolean): Result<UserAccount> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Only Master Admin can lock/unlock accounts"))
        }
        val idx = accounts.indexOfFirst { it.uid == targetUid }
        if (idx < 0) return Result.failure(IllegalArgumentException("Target user not found"))
        if (accounts[idx].role == UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Cannot lock Master Admin account"))
        }

        val updated = accounts[idx].copy(isLocked = lock)
        accounts[idx] = updated
        logAction(actor.userId, actor.role.name, if (lock) "ACCOUNT_LOCKED" else "ACCOUNT_UNLOCKED", updated.userId)
        return Result.success(updated)
    }

    fun updateTeacherPermissions(actorUid: String, targetUid: String, perms: TeacherPermissions): Result<UserAccount> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Only Master Admin can modify teacher permissions"))
        }
        val idx = accounts.indexOfFirst { it.uid == targetUid }
        if (idx < 0) return Result.failure(IllegalArgumentException("Target user not found"))

        val updated = accounts[idx].copy(teacherPermissions = perms)
        accounts[idx] = updated
        logAction(actor.userId, actor.role.name, "TEACHER_PERMISSIONS_UPDATED", updated.userId)
        return Result.success(updated)
    }

    fun getAuditLogs(actorUid: String): Result<List<AuditLogEntry>> {
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Only Master Admin can inspect audit logs"))
        }
        return Result.success(auditLogs.toList())
    }

    fun recordMasterAudit(actorUid: String?, action: String, target: String): Result<Unit> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
            ?: return Result.failure(SecurityException("Authentication required"))
        if (actor.role != UserRole.MASTER_ADMIN) {
            return Result.failure(SecurityException("Only Master Admin can log institutional configuration changes"))
        }
        logAction(actor.userId, actor.role.name, action, target)
        return Result.success(Unit)
    }

    // ==================== AUTHORIZATION HELPERS ====================

    private enum class ModuleArea { ROUTINE, SYLLABUS, RESULT, ADMIT_CARD }

    private fun requireAcademicWriteAccess(actorUid: String?, area: ModuleArea): Result<UserAccount> {
        if (actorUid == null) return Result.failure(SecurityException("Sign in required"))
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("User session invalid"))
        if (actor.isLocked) return Result.failure(SecurityException("Account is locked"))

        return when (actor.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR -> Result.success(actor)
            UserRole.TEACHER -> {
                val allowed = when (area) {
                    ModuleArea.ROUTINE -> actor.teacherPermissions.canManageRoutine
                    ModuleArea.SYLLABUS -> actor.teacherPermissions.canManageSyllabus
                    ModuleArea.RESULT -> actor.teacherPermissions.canManageResult
                    ModuleArea.ADMIT_CARD -> actor.teacherPermissions.canManageAdmitCard
                }
                if (allowed) Result.success(actor)
                else Result.failure(SecurityException("Master Admin has not granted ${area.name} permission to this teacher"))
            }
            UserRole.STUDENT -> {
                logAction(actor.userId, actor.role.name, "UNAUTHORIZED_WRITE_BLOCKED_${area.name}", actor.userId)
                Result.failure(SecurityException("Students cannot add, edit, delete, or publish academic records"))
            }
        }
    }

    // ==================== EXAM ROUTINE (RBAC + STUDENT ISOLATION) ====================

    fun getVisibleRoutines(actorUid: String?): List<ExamRoutineItem> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
        return when (actor?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER -> examRoutines.toList()
            UserRole.STUDENT -> examRoutines.filter { it.isPublished && it.className == actor.className }
            null -> examRoutines.filter { it.isPublished }
        }
    }

    fun upsertRoutine(actorUid: String?, item: ExamRoutineItem): Result<ExamRoutineItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.ROUTINE).getOrElse { return Result.failure(it) }
        val idx = examRoutines.indexOfFirst { it.id == item.id }
        val saved = if (idx >= 0) {
            examRoutines[idx] = item
            logAction(actor.userId, actor.role.name, "ROUTINE_UPDATED", "${item.className} - ${item.subjectEn}")
            item
        } else {
            val newItem = item.copy(id = item.id.ifBlank { "er_${System.currentTimeMillis()}" })
            examRoutines.add(0, newItem)
            logAction(actor.userId, actor.role.name, "ROUTINE_ADDED", "${newItem.className} - ${newItem.subjectEn}")
            newItem
        }
        return Result.success(saved)
    }

    fun deleteRoutine(actorUid: String?, routineId: String): Result<Unit> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.ROUTINE).getOrElse { return Result.failure(it) }
        val removed = examRoutines.removeAll { it.id == routineId }
        if (removed) logAction(actor.userId, actor.role.name, "ROUTINE_DELETED", routineId)
        return Result.success(Unit)
    }

    fun toggleRoutinePublish(actorUid: String?, routineId: String): Result<ExamRoutineItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.ROUTINE).getOrElse { return Result.failure(it) }
        val idx = examRoutines.indexOfFirst { it.id == routineId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Routine not found"))
        val updated = examRoutines[idx].copy(isPublished = !examRoutines[idx].isPublished)
        examRoutines[idx] = updated
        logAction(actor.userId, actor.role.name, if (updated.isPublished) "ROUTINE_PUBLISHED" else "ROUTINE_UNPUBLISHED", updated.id)
        return Result.success(updated)
    }

    // ==================== SYLLABUS (RBAC + STUDENT ISOLATION) ====================

    fun getVisibleSyllabi(actorUid: String?): List<SyllabusItem> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
        return when (actor?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER -> syllabi.toList()
            UserRole.STUDENT -> syllabi.filter { it.isPublished && it.className == actor.className }
            null -> syllabi.filter { it.isPublished }
        }
    }

    fun upsertSyllabus(actorUid: String?, item: SyllabusItem): Result<SyllabusItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.SYLLABUS).getOrElse { return Result.failure(it) }
        val idx = syllabi.indexOfFirst { it.id == item.id }
        val saved = if (idx >= 0) {
            syllabi[idx] = item
            logAction(actor.userId, actor.role.name, "SYLLABUS_UPDATED", "${item.className} - ${item.subjectEn}")
            item
        } else {
            val newItem = item.copy(id = item.id.ifBlank { "sy_${System.currentTimeMillis()}" })
            syllabi.add(0, newItem)
            logAction(actor.userId, actor.role.name, "SYLLABUS_ADDED", "${newItem.className} - ${newItem.subjectEn}")
            newItem
        }
        return Result.success(saved)
    }

    fun deleteSyllabus(actorUid: String?, syllabusId: String): Result<Unit> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.SYLLABUS).getOrElse { return Result.failure(it) }
        val removed = syllabi.removeAll { it.id == syllabusId }
        if (removed) logAction(actor.userId, actor.role.name, "SYLLABUS_DELETED", syllabusId)
        return Result.success(Unit)
    }

    fun toggleSyllabusPublish(actorUid: String?, syllabusId: String): Result<SyllabusItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.SYLLABUS).getOrElse { return Result.failure(it) }
        val idx = syllabi.indexOfFirst { it.id == syllabusId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Syllabus not found"))
        val updated = syllabi[idx].copy(isPublished = !syllabi[idx].isPublished)
        syllabi[idx] = updated
        logAction(actor.userId, actor.role.name, if (updated.isPublished) "SYLLABUS_PUBLISHED" else "SYLLABUS_UNPUBLISHED", updated.id)
        return Result.success(updated)
    }

    // ==================== RESULTS (RBAC + STRICT STUDENT ISOLATION) ====================

    fun getVisibleResults(actorUid: String?): List<StudentResultItem> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
        return when (actor?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER -> results.toList()
            UserRole.STUDENT -> results.filter { it.isPublished && it.studentId == actor.studentId }
            null -> emptyList()
        }
    }

    fun getResultForStudent(actorUid: String?, targetStudentId: String): Result<StudentResultItem> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
            ?: return Result.failure(SecurityException("Login required to view results"))
        if (actor.role == UserRole.STUDENT && actor.studentId != targetStudentId) {
            logAction(actor.userId, actor.role.name, "CROSS_STUDENT_RESULT_BLOCKED", targetStudentId)
            return Result.failure(SecurityException("Access denied: Students can only view their own result"))
        }
        val match = results.find {
            it.studentId == targetStudentId && (actor.role != UserRole.STUDENT || it.isPublished)
        } ?: return Result.failure(NoSuchElementException("Result not found"))
        return Result.success(match)
    }

    fun upsertResult(actorUid: String?, item: StudentResultItem): Result<StudentResultItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.RESULT).getOrElse { return Result.failure(it) }
        val idx = results.indexOfFirst { it.id == item.id }
        val saved = if (idx >= 0) {
            results[idx] = item
            logAction(actor.userId, actor.role.name, "RESULT_UPDATED", "${item.studentId} (${item.examName})")
            item
        } else {
            val newItem = item.copy(id = item.id.ifBlank { "res_${System.currentTimeMillis()}" })
            results.add(0, newItem)
            logAction(actor.userId, actor.role.name, "RESULT_ADDED", "${newItem.studentId} (${newItem.examName})")
            newItem
        }
        return Result.success(saved)
    }

    fun deleteResult(actorUid: String?, resultId: String): Result<Unit> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.RESULT).getOrElse { return Result.failure(it) }
        val removed = results.removeAll { it.id == resultId }
        if (removed) logAction(actor.userId, actor.role.name, "RESULT_DELETED", resultId)
        return Result.success(Unit)
    }

    fun toggleResultPublish(actorUid: String?, resultId: String): Result<StudentResultItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.RESULT).getOrElse { return Result.failure(it) }
        val idx = results.indexOfFirst { it.id == resultId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Result not found"))
        val updated = results[idx].copy(isPublished = !results[idx].isPublished)
        results[idx] = updated
        logAction(actor.userId, actor.role.name, if (updated.isPublished) "RESULT_PUBLISHED" else "RESULT_UNPUBLISHED", updated.id)
        return Result.success(updated)
    }

    // ==================== ADMIT CARDS (RBAC + STRICT STUDENT ISOLATION) ====================

    fun getVisibleAdmitCards(actorUid: String?): List<AdmitCardItem> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
        return when (actor?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER -> admitCards.toList()
            UserRole.STUDENT -> admitCards.filter { it.isPublished && it.studentId == actor.studentId }
            null -> emptyList()
        }
    }

    fun getAdmitCardForStudent(actorUid: String?, targetStudentId: String): Result<AdmitCardItem> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
            ?: return Result.failure(SecurityException("Login required to view Admit Card"))
        if (actor.role == UserRole.STUDENT && actor.studentId != targetStudentId) {
            logAction(actor.userId, actor.role.name, "CROSS_STUDENT_ADMIT_CARD_BLOCKED", targetStudentId)
            return Result.failure(SecurityException("Access denied: Students can only view their own Admit Card"))
        }
        val match = admitCards.find {
            it.studentId == targetStudentId && (actor.role != UserRole.STUDENT || it.isPublished)
        } ?: return Result.failure(NoSuchElementException("Admit card not found"))
        return Result.success(match)
    }

    fun upsertAdmitCard(actorUid: String?, item: AdmitCardItem): Result<AdmitCardItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.ADMIT_CARD).getOrElse { return Result.failure(it) }
        val idx = admitCards.indexOfFirst { it.id == item.id }
        val saved = if (idx >= 0) {
            admitCards[idx] = item
            logAction(actor.userId, actor.role.name, "ADMIT_CARD_UPDATED", item.studentId)
            item
        } else {
            val newItem = item.copy(id = item.id.ifBlank { "ac_${System.currentTimeMillis()}" })
            admitCards.add(0, newItem)
            logAction(actor.userId, actor.role.name, "ADMIT_CARD_ADDED", newItem.studentId)
            newItem
        }
        return Result.success(saved)
    }

    fun deleteAdmitCard(actorUid: String?, cardId: String): Result<Unit> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.ADMIT_CARD).getOrElse { return Result.failure(it) }
        val removed = admitCards.removeAll { it.id == cardId }
        if (removed) logAction(actor.userId, actor.role.name, "ADMIT_CARD_DELETED", cardId)
        return Result.success(Unit)
    }

    fun toggleAdmitCardPublish(actorUid: String?, cardId: String): Result<AdmitCardItem> {
        val actor = requireAcademicWriteAccess(actorUid, ModuleArea.ADMIT_CARD).getOrElse { return Result.failure(it) }
        val idx = admitCards.indexOfFirst { it.id == cardId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Admit Card not found"))
        val updated = admitCards[idx].copy(isPublished = !admitCards[idx].isPublished)
        admitCards[idx] = updated
        logAction(actor.userId, actor.role.name, if (updated.isPublished) "ADMIT_CARD_PUBLISHED" else "ADMIT_CARD_UNPUBLISHED", updated.id)
        return Result.success(updated)
    }

    // ==================== STUDENTS, TEACHERS, REGISTRATION & FEES ====================

    fun getVisibleStudents(actorUid: String?): List<StudentDirectoryItem> {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } }
        return when (actor?.role) {
            UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER -> students.toList()
            UserRole.STUDENT -> students.filter { it.studentId == actor.studentId }
            null -> emptyList()
        }
    }

    private fun requireStudentManageAccess(actorUid: String?): Result<UserAccount> {
        if (actorUid == null) return Result.failure(SecurityException("Sign in required"))
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("User session invalid"))
        if (actor.isLocked) return Result.failure(SecurityException("Account is locked"))
        if (actor.role !in listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER)) {
            logAction(actor.userId, actor.role.name, "UNAUTHORIZED_STUDENT_WRITE_BLOCKED", actor.userId)
            return Result.failure(SecurityException("Students cannot add, edit, or delete student records"))
        }
        return Result.success(actor)
    }

    private fun requireTeacherManageAccess(actorUid: String?): Result<UserAccount> {
        if (actorUid == null) return Result.failure(SecurityException("Sign in required"))
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("User session invalid"))
        if (actor.isLocked) return Result.failure(SecurityException("Account is locked"))
        if (actor.role !in listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR)) {
            logAction(actor.userId, actor.role.name, "UNAUTHORIZED_TEACHER_WRITE_BLOCKED", actor.userId)
            return Result.failure(SecurityException("Only Master Admin or Director can add, edit, or delete teachers"))
        }
        return Result.success(actor)
    }

    fun upsertStudent(actorUid: String?, item: StudentDirectoryItem): Result<StudentDirectoryItem> {
        val actor = requireStudentManageAccess(actorUid).getOrElse { return Result.failure(it) }
        val cleanSid = item.studentId.trim()
        if (cleanSid.isBlank()) return Result.failure(IllegalArgumentException("Student ID is required"))
        if (item.nameEn.isBlank() && item.nameBn.isBlank()) {
            return Result.failure(IllegalArgumentException("Student name is required"))
        }
        if (item.className !in ALL_SCHOOL_CLASSES) {
            return Result.failure(IllegalArgumentException("Valid class (Play–Class 10) is required"))
        }

        val existingIdx = students.indexOfFirst { it.id == item.id && item.id.isNotBlank() }
        val duplicateSid = students.any { it.studentId.equals(cleanSid, ignoreCase = true) && it.id != item.id }
        if (duplicateSid) {
            return Result.failure(IllegalArgumentException("Student ID $cleanSid already exists"))
        }

        val normalized = item.copy(
            id = if (existingIdx >= 0) item.id else item.id.ifBlank { "stu_${System.currentTimeMillis()}" },
            studentId = cleanSid,
            nameBn = item.nameBn.ifBlank { item.nameEn }.trim(),
            nameEn = item.nameEn.ifBlank { item.nameBn }.trim(),
            classBn = item.classBn.ifBlank { item.className },
            classEn = item.classEn.ifBlank { item.className },
            bloodGroup = item.bloodGroup.takeIf { it in BLOOD_GROUPS } ?: "A+"
        )

        if (existingIdx >= 0) {
            students[existingIdx] = normalized
            logAction(actor.userId, actor.role.name, "STUDENT_UPDATED", normalized.studentId)
        } else {
            students.add(0, normalized)
            logAction(actor.userId, actor.role.name, "STUDENT_ADDED", normalized.studentId)
        }
        return Result.success(normalized)
    }

    fun deleteStudent(actorUid: String?, studentDocId: String): Result<Unit> {
        val actor = requireStudentManageAccess(actorUid).getOrElse { return Result.failure(it) }
        val removed = students.removeAll { it.id == studentDocId }
        if (removed) logAction(actor.userId, actor.role.name, "STUDENT_DELETED", studentDocId)
        return Result.success(Unit)
    }

    fun upsertTeacher(actorUid: String?, item: TeacherItem): Result<TeacherItem> {
        val actor = requireTeacherManageAccess(actorUid).getOrElse { return Result.failure(it) }
        if (item.nameEn.isBlank() && item.nameBn.isBlank()) {
            return Result.failure(IllegalArgumentException("Teacher name is required"))
        }
        val existingIdx = teachers.indexOfFirst { it.id == item.id && item.id.isNotBlank() }
        val normalized = item.copy(
            id = if (existingIdx >= 0) item.id else item.id.ifBlank { "t_${System.currentTimeMillis()}" },
            nameBn = item.nameBn.ifBlank { item.nameEn }.trim(),
            nameEn = item.nameEn.ifBlank { item.nameBn }.trim(),
            subjectBn = item.subjectBn.ifBlank { item.subjectEn }.trim(),
            subjectEn = item.subjectEn.ifBlank { item.subjectBn }.trim(),
            departmentBn = item.departmentBn.ifBlank { "প্রশাসন" },
            departmentEn = item.departmentEn.ifBlank { item.departmentBn }
        )
        if (existingIdx >= 0) {
            teachers[existingIdx] = normalized
            logAction(actor.userId, actor.role.name, "TEACHER_UPDATED", normalized.nameEn)
        } else {
            teachers.add(0, normalized)
            logAction(actor.userId, actor.role.name, "TEACHER_ADDED", normalized.nameEn)
        }
        return Result.success(normalized)
    }

    fun deleteTeacher(actorUid: String?, teacherId: String): Result<Unit> {
        val actor = requireTeacherManageAccess(actorUid).getOrElse { return Result.failure(it) }
        val removed = teachers.removeAll { it.id == teacherId }
        if (removed) logAction(actor.userId, actor.role.name, "TEACHER_DELETED", teacherId)
        return Result.success(Unit)
    }

    private fun requireFinancialWriteAccess(actorUid: String?): Result<UserAccount> {
        if (actorUid == null) return Result.failure(SecurityException("Admin sign in required"))
        val actor = accounts.find { it.uid == actorUid }
            ?: return Result.failure(SecurityException("User session invalid"))
        if (actor.isLocked) return Result.failure(SecurityException("Account is locked"))
        if (actor.role !in listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR)) {
            logAction(actor.userId, actor.role.name, "UNAUTHORIZED_FINANCIAL_WRITE_BLOCKED", actor.userId)
            return Result.failure(SecurityException("Only Master Admin or Director can modify fees or financial records"))
        }
        return Result.success(actor)
    }

    fun registerStudentAccount(
        actorUid: String?,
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
    ): Result<Pair<UserAccount, StudentDirectoryItem>> {
        val actor = requireStudentManageAccess(actorUid).getOrElse { return Result.failure(it) }
        val cleanName = fullName.trim()
        val cleanSid = studentId.trim()
        val cleanUserId = userIdInput.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Full name is required"))
        if (cleanSid.isBlank()) return Result.failure(IllegalArgumentException("Student ID is required"))
        if (cleanUserId.isBlank()) return Result.failure(IllegalArgumentException("Email / User ID is required"))
        if (className !in ALL_SCHOOL_CLASSES) return Result.failure(IllegalArgumentException("Invalid class selected"))
        if (passwordInput.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))

        if (accounts.any { it.userId.equals(cleanUserId, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("User ID $cleanUserId is already registered"))
        }
        if (accounts.any { it.studentId.equals(cleanSid, ignoreCase = true) } ||
            students.any { it.studentId.equals(cleanSid, ignoreCase = true) }
        ) {
            return Result.failure(IllegalArgumentException("Student ID $cleanSid is already registered"))
        }

        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword(passwordInput, salt)
        val uid = "uid_stu_${System.currentTimeMillis()}"
        val account = UserAccount(
            uid = uid,
            userId = cleanUserId,
            displayNameBn = cleanName,
            displayNameEn = cleanName,
            role = UserRole.STUDENT,
            saltHex = salt,
            passwordHashHex = hash,
            studentId = cleanSid,
            className = className,
            section = section.ifBlank { "Section A" },
            roll = roll.ifBlank { "01" },
            email = if (cleanUserId.contains("@")) cleanUserId else "",
            phone = guardianPhone.trim()
        )
        accounts.add(account)

        val dirItem = StudentDirectoryItem(
            id = "stu_${System.currentTimeMillis()}",
            studentId = cleanSid,
            nameBn = cleanName,
            nameEn = cleanName,
            className = className,
            classBn = className,
            classEn = className,
            section = section.ifBlank { "Section A" },
            roll = roll.ifBlank { "01" },
            bloodGroup = bloodGroup.takeIf { it in BLOOD_GROUPS } ?: "A+",
            gpa = "Pending",
            guardianNameBn = guardianName.ifBlank { cleanName },
            guardianNameEn = guardianName.ifBlank { cleanName },
            emergencyPhone = guardianPhone.trim(),
            academicYear = session.ifBlank { "2026" },
            userId = cleanUserId
        )
        students.add(0, dirItem)
        logAction(actor.userId, actor.role.name, "STUDENT_PROVISIONED_BY_ADMIN", cleanSid)
        return Result.success(account to dirItem)
    }

    fun getStudentProfileForSession(actorUid: String?): StudentProfileInfo? {
        val actor = actorUid?.let { uid -> accounts.find { it.uid == uid } } ?: return null
        val matched = if (actor.studentId != null) students.find { it.studentId == actor.studentId } else students.firstOrNull()
        if (matched != null) {
            return StudentProfileInfo(
                nameBn = matched.nameBn,
                nameEn = matched.nameEn,
                classBn = matched.classBn,
                classEn = matched.classEn,
                className = matched.className,
                roll = matched.roll,
                sectionBn = matched.section,
                sectionEn = matched.section,
                studentId = matched.studentId,
                session = matched.academicYear,
                email = actor.email.ifBlank { matched.userId.ifBlank { "${matched.studentId.lowercase()}@mkgs.edu.bd" } },
                bloodGroup = matched.bloodGroup,
                guardianNameBn = matched.guardianNameBn,
                guardianNameEn = matched.guardianNameEn,
                emergencyPhone = matched.emergencyPhone.ifBlank { actor.phone },
                attendancePercent = "96%",
                gpa = matched.gpa,
                photoUri = matched.photoUri,
                isBloodDonorConsented = true
            )
        }
        return if (actor.role == UserRole.STUDENT) {
            StudentProfileInfo(
                nameBn = actor.displayNameBn,
                nameEn = actor.displayNameEn,
                classBn = actor.className ?: "Class 10",
                classEn = actor.className ?: "Class 10",
                className = actor.className ?: "Class 10",
                roll = actor.roll ?: "01",
                sectionBn = actor.section ?: "Section A",
                sectionEn = actor.section ?: "Section A",
                studentId = actor.studentId ?: actor.userId,
                session = "2026",
                email = actor.email.ifBlank { actor.userId },
                bloodGroup = "A+",
                guardianNameBn = actor.displayNameBn,
                guardianNameEn = actor.displayNameEn,
                emergencyPhone = actor.phone,
                attendancePercent = "96%",
                gpa = "Pending",
                photoUri = null,
                isBloodDonorConsented = false
            )
        } else null
    }

    fun getTeachers(): List<TeacherItem> = teachers.toList()

    fun getFees(): List<FeeRecordItem> = fees.toList()

    fun payFee(actorUid: String?, feeId: String): Result<List<FeeRecordItem>> {
        val actor = requireFinancialWriteAccess(actorUid).getOrElse { return Result.failure(it) }
        val idx = fees.indexOfFirst { it.id == feeId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Fee record not found"))
        fees[idx] = fees[idx].copy(isPaid = true)
        logAction(actor.userId, actor.role.name, "FEE_PAID", fees[idx].titleEn)
        return Result.success(fees.toList())
    }

    private fun logAction(actorUserId: String, actorRole: String, action: String, target: String) {
        auditLogs.add(
            0,
            AuditLogEntry(
                id = "log_${System.currentTimeMillis()}_${auditLogs.size + 1}",
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = action,
                target = target,
                timestamp = nowTimestamp()
            )
        )
    }

    private fun nowTimestamp(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return sdf.format(Date())
    }

    companion object {
        fun calculateGradeAndGpa(obtained: Int, fullMarks: Int, passMarks: Int): Pair<String, Double> {
            if (obtained < passMarks || fullMarks <= 0) return "F" to 0.0
            val pct = (obtained * 100.0) / fullMarks
            return when {
                pct >= 80.0 -> "A+" to 5.0
                pct >= 70.0 -> "A" to 4.0
                pct >= 60.0 -> "A-" to 3.5
                pct >= 50.0 -> "B" to 3.0
                pct >= 40.0 -> "C" to 2.0
                pct >= 33.0 -> "D" to 1.0
                else -> "F" to 0.0
            }
        }
    }
}
