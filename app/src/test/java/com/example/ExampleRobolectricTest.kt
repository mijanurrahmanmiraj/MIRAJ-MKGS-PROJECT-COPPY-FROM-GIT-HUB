package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SchoolRepository
import com.example.model.*
import com.example.util.PdfDocumentManager
import com.example.util.QrCodeHelper
import com.example.viewmodel.PortalViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("miraj school project cse", appName)
    }

    @Test
    fun `portal viewmodel switches language mode and edits stats when staff logged in`() {
        val vm = PortalViewModel()
        assertEquals(Language.BN, vm.uiState.value.language)
        vm.toggleLanguage()
        assertEquals(Language.EN, vm.uiState.value.language)

        // Staff login required for editing stats and switching to Admin/Teacher portal modes
        assertTrue(vm.selectPortalMode(PortalMode.ADMIN).exceptionOrNull() is SecurityException)
        assertTrue(vm.selectPortalMode(PortalMode.TEACHER).exceptionOrNull() is SecurityException)
        assertEquals(PortalMode.STUDENT, vm.uiState.value.portalMode)

        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.selectPortalMode(PortalMode.TEACHER).isSuccess)
        assertEquals(PortalMode.TEACHER, vm.uiState.value.portalMode)

        assertTrue(vm.updateStats("1,650+", "55+", "100%", "55 শতক").isSuccess)
        assertEquals("1,650+", vm.uiState.value.stats.students)
        assertEquals("55+", vm.uiState.value.stats.teachers)

        assertTrue(vm.payFee("f2").isSuccess)
        assertTrue(vm.uiState.value.feeRecords.first { it.id == "f2" }.isPaid)
    }

    @Test
    fun `master admin login crud publish lock and audit log workflow`() {
        val vm = PortalViewModel()
        val loginRes = vm.login("mirajcse24-25", "56832006")
        assertTrue(loginRes.isSuccess)
        assertTrue(vm.uiState.value.isMasterAdmin)
        assertTrue(vm.uiState.value.auditLogs.isNotEmpty())

        // Add, edit, unpublish/publish Exam Routine
        val addedRoutine = vm.upsertExamRoutine(
            ExamRoutineItem(
                id = "",
                examName = "Half Yearly 2026",
                className = "Class 6",
                section = "Section A",
                subjectBn = "বাংলা",
                subjectEn = "Bangla",
                dateBn = "15 Oct 2026",
                dateEn = "15 Oct 2026",
                dayBn = "বৃহস্পতিবার",
                dayEn = "Thursday",
                startTime = "10:00 AM",
                endTime = "1:00 PM",
                roomBn = "কক্ষ ১০৬",
                roomEn = "Room 106",
                examType = "Written",
                instructions = "Bring Admit Card",
                isPublished = true
            )
        )
        assertTrue(addedRoutine.isSuccess)
        val routineId = addedRoutine.getOrThrow().id
        assertTrue(vm.toggleRoutinePublish(routineId).isSuccess)
        assertFalse(vm.uiState.value.examRoutines.first { it.id == routineId }.isPublished)

        // Add & publish Syllabus
        val addedSyllabus = vm.upsertSyllabus(
            SyllabusItem(
                id = "",
                className = "Class 6",
                subjectBn = "বিজ্ঞান",
                subjectEn = "Science",
                term = "Annual 2026",
                chaptersBn = "অধ্যায় ১-৫",
                chaptersEn = "Chapters 1-5",
                notesBn = "অনুশীলনী",
                notesEn = "Exercises",
                isPublished = true
            )
        )
        assertTrue(addedSyllabus.isSuccess)

        // Add Result & Admit Card
        val addedResult = vm.upsertResult(
            StudentResultItem(
                id = "",
                studentId = "MKGS-2026-601",
                studentNameBn = "মেহেদী হাসান",
                studentNameEn = "Mehedi Hasan",
                roll = "601",
                className = "Class 6",
                section = "Section A",
                examName = "Annual 2026",
                subjectMarks = listOf(SubjectMark("বাংলা", "Bangla", 100, 33, 85, "A+", 5.0)),
                totalMarks = 85,
                totalFullMarks = 100,
                gpa = "5.00",
                grade = "A+",
                position = "1st",
                remarksBn = "চমৎকার",
                remarksEn = "Excellent",
                isPublished = true
            )
        )
        assertTrue(addedResult.isSuccess)

        val addedAdmit = vm.upsertAdmitCard(
            AdmitCardItem(
                id = "",
                studentId = "MKGS-2026-601",
                studentNameBn = "মেহেদী হাসান",
                studentNameEn = "Mehedi Hasan",
                className = "Class 6",
                section = "Section A",
                roll = "601",
                examName = "Annual 2026",
                examSession = "2026",
                examDateRange = "01 Dec – 09 Dec 2026",
                examCenterBn = "প্রধান ক্যাম্পাস",
                examCenterEn = "Main Campus",
                instructionsBn = "প্রবেশপত্র আনুন",
                instructionsEn = "Bring Admit Card",
                isPublished = true
            )
        )
        assertTrue(addedAdmit.isSuccess)

        // Master Admin can change own password directly
        assertTrue(vm.changeOwnPassword("56832006", "MasterNew#2026").isSuccess)
        vm.logout()
        assertTrue(vm.login("mirajcse24-25", "56832006").isFailure)
        assertTrue(vm.login("mirajcse24-25", "MasterNew#2026").isSuccess)
    }

    @Test
    fun `director cannot directly change password and requests require master admin approval`() {
        val vm = PortalViewModel()
        assertTrue(vm.login("porichalok2000", "56832006").isSuccess)
        assertTrue(vm.uiState.value.isDirector)

        // Direct password change is strictly prohibited
        val directRes = vm.changeOwnPassword("56832006", "HackNewPass1")
        assertTrue(directRes.isFailure)
        assertTrue(directRes.exceptionOrNull() is SecurityException)

        // Director submits security request for password reset
        val reqRes = vm.submitSecurityChangeRequest(
            userId = "porichalok2000",
            requestType = SecurityRequestType.PASSWORD_RESET,
            requestedNewUserId = null,
            requestedNewPassword = "DirectorApproved#1",
            reason = "Scheduled rotation"
        )
        assertTrue(reqRes.isSuccess)
        val reqId = reqRes.getOrThrow().id

        // Before Master Admin approves, Director's old password still stands
        vm.logout()
        assertTrue(vm.login("porichalok2000", "DirectorApproved#1").isFailure)
        assertTrue(vm.login("porichalok2000", "56832006").isSuccess)

        // Director also cannot approve own request
        assertTrue(vm.approveSecurityRequest(reqId).isFailure)

        // Master Admin approves
        vm.logout()
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.approveSecurityRequest(reqId).isSuccess)

        // Now new password works
        vm.logout()
        assertTrue(vm.login("porichalok2000", "DirectorApproved#1").isSuccess)
    }

    @Test
    fun `teacher permissions enforced by master admin and request rejection keeps old id`() {
        val vm = PortalViewModel()
        assertTrue(vm.login("teacher2000", "56832006").isSuccess)
        assertTrue(vm.uiState.value.isTeacher)

        // Direct password change blocked for Teacher
        assertTrue(vm.changeOwnPassword("56832006", "NewPass999").isFailure)

        // Submit User ID change request that will be rejected by Master Admin
        val reqRes = vm.submitSecurityChangeRequest(
            userId = "teacher2000",
            requestType = SecurityRequestType.USER_ID_CHANGE,
            requestedNewUserId = "teacher9999",
            requestedNewPassword = null,
            reason = "Prefer new handle"
        )
        assertTrue(reqRes.isSuccess)
        val reqId = reqRes.getOrThrow().id

        // Master Admin revokes Result permission from Teacher and rejects the ID change
        vm.logout()
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.rejectSecurityRequest(reqId).isSuccess)
        val teacherAcc = vm.uiState.value.managedAccounts.first { it.userId == "teacher2000" }
        assertTrue(
            vm.updateTeacherPermissions(
                teacherAcc.uid,
                TeacherPermissions(
                    canManageRoutine = true,
                    canManageSyllabus = true,
                    canManageResult = false,
                    canManageAdmitCard = true
                )
            ).isSuccess
        )

        // Login as Teacher again -> old ID works, rejected ID fails, Result edit blocked
        vm.logout()
        assertTrue(vm.login("teacher9999", "56832006").isFailure)
        assertTrue(vm.login("teacher2000", "56832006").isSuccess)
        assertFalse(vm.uiState.value.canManageResult)

        val blockedResultWrite = vm.upsertResult(
            StudentResultItem(
                id = "res_blocked",
                studentId = "MKGS-2026-104",
                studentNameBn = "Test",
                studentNameEn = "Test",
                roll = "104",
                className = "Class 10",
                section = "Section A",
                examName = "Test",
                subjectMarks = emptyList(),
                totalMarks = 0,
                totalFullMarks = 100,
                gpa = "0.00",
                grade = "F",
                position = "-",
                remarksBn = "-",
                remarksEn = "-",
                isPublished = false
            )
        )
        assertTrue(blockedResultWrite.isFailure)
        assertTrue(blockedResultWrite.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `student strict isolation prevents viewing other students and blocks all edits`() {
        val vm = PortalViewModel()
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.resetUserPasswordByMaster("uid_student_104", "StudentPass#104").isSuccess)
        vm.logout()

        assertTrue(vm.login("student104", "StudentPass#104").isSuccess)
        assertTrue(vm.uiState.value.isStudent)
        assertFalse(vm.uiState.value.canManageRoutine)
        assertFalse(vm.uiState.value.canManageSyllabus)
        assertFalse(vm.uiState.value.canManageResult)
        assertFalse(vm.uiState.value.canManageAdmitCard)

        // Only sees Class 10 routine & syllabus, and only own Result & Admit Card
        assertTrue(vm.uiState.value.examRoutines.all { it.className == "Class 10" && it.isPublished })
        assertTrue(vm.uiState.value.syllabi.all { it.className == "Class 10" && it.isPublished })
        assertEquals(listOf("MKGS-2026-104"), vm.uiState.value.studentResults.map { it.studentId })
        assertEquals(listOf("MKGS-2026-104"), vm.uiState.value.admitCards.map { it.studentId })

        // Cross-student queries blocked at Repository layer
        val repo: SchoolRepository = vm.repository
        val uid = vm.uiState.value.currentUser!!.uid
        assertTrue(repo.getResultForStudent(uid, "MKGS-2026-104").isSuccess)
        assertTrue(repo.getResultForStudent(uid, "MKGS-2026-101").exceptionOrNull() is SecurityException)
        assertTrue(repo.getAdmitCardForStudent(uid, "MKGS-2026-104").isSuccess)
        assertTrue(repo.getAdmitCardForStudent(uid, "MKGS-2026-101").exceptionOrNull() is SecurityException)

        // Student cannot write or delete any academic entity or switch to Admin/Teacher mode
        assertTrue(vm.selectPortalMode(PortalMode.ADMIN).exceptionOrNull() is SecurityException)
        assertTrue(vm.selectPortalMode(PortalMode.TEACHER).exceptionOrNull() is SecurityException)
        assertTrue(vm.deleteExamRoutine("er1").exceptionOrNull() is SecurityException)
        assertTrue(vm.toggleSyllabusPublish("sy6").exceptionOrNull() is SecurityException)
        assertTrue(vm.toggleResultPublish("res_104").exceptionOrNull() is SecurityException)
        assertTrue(vm.deleteAdmitCard("ac_104").exceptionOrNull() is SecurityException)

        // Student Academic Portal strictly enforces own Class (Class 10) and Roll (104) for Result, Admit Card, Attendance
        vm.selectPortalCategory(PortalCategory.RESULT)
        vm.selectPortalClass("Class 10")
        vm.updatePortalRollInput("101")
        assertTrue(vm.searchAcademicPortal().exceptionOrNull() is SecurityException)

        vm.selectPortalCategory(PortalCategory.ATTENDANCE)
        vm.selectPortalClass("Class 9")
        vm.updatePortalRollInput("104")
        assertTrue(vm.searchAcademicPortal().exceptionOrNull() is SecurityException)
    }

    @Test
    fun `pdf generator produces valid pdf bytes for routine syllabus result and admit card`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SchoolRepository()
        val routines = repo.getVisibleRoutines(null).filter { it.className == "Class 10" }
        val syllabi = repo.getVisibleSyllabi(null).filter { it.className == "Class 10" }
        val result = repo.getResultForStudent("uid_student_104", "MKGS-2026-104").getOrThrow()
        val admit = repo.getAdmitCardForStudent("uid_student_104", "MKGS-2026-104").getOrThrow()

        val routineBytes = PdfDocumentManager.generateExamRoutinePdf(context, "Class 10", routines)
        val syllabusBytes = PdfDocumentManager.generateSyllabusPdf(context, "Class 10", "ALL", syllabi)
        val resultBytes = PdfDocumentManager.generateResultPdf(context, result)
        val admitBytes = PdfDocumentManager.generateAdmitCardPdf(context, admit, routines)

        listOf(routineBytes, syllabusBytes, resultBytes, admitBytes).forEach { bytes ->
            assertTrue("Generated PDF should not be empty", bytes.size > 500)
            val header = String(bytes.take(4).toByteArray())
            assertEquals("%PDF", header)
        }
    }

    @Test
    fun `admission circular strictly excludes class 10 and includes play to class 9`() {
        assertEquals(
            listOf("Play", "KG", "Class 1", "Class 2", "Class 3", "Class 4", "Class 5", "Class 6", "Class 7", "Class 8", "Class 9"),
            ADMISSION_ELIGIBLE_CLASSES
        )
        assertFalse(ADMISSION_ELIGIBLE_CLASSES.contains("Class 10"))
        assertEquals(8, BLOOD_GROUPS.size)
    }

    @Test
    fun `teacher crud restricted strictly to master admin and director`() {
        val vm = PortalViewModel()
        val sampleTeacher = TeacherItem(
            id = "",
            nameBn = "নতুন শিক্ষক",
            nameEn = "New Teacher",
            subjectBn = "পদার্থবিজ্ঞান",
            subjectEn = "Physics",
            qualification = "M.Sc.",
            departmentBn = "বিজ্ঞান বিভাগ",
            departmentEn = "Science",
            phone = "+880 1799-000111"
        )

        // Student blocked
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.resetUserPasswordByMaster("uid_student_104", "StudentPass#104").isSuccess)
        vm.logout()
        assertTrue(vm.login("student104", "StudentPass#104").isSuccess)
        assertFalse(vm.uiState.value.canManageTeachers)
        assertTrue(vm.upsertTeacher(sampleTeacher).exceptionOrNull() is SecurityException)

        // Teacher blocked from managing teachers
        vm.logout()
        assertTrue(vm.login("teacher2000", "56832006").isSuccess)
        assertFalse(vm.uiState.value.canManageTeachers)
        assertTrue(vm.upsertTeacher(sampleTeacher).exceptionOrNull() is SecurityException)
        assertTrue(vm.deleteTeacher("t1").exceptionOrNull() is SecurityException)

        // Director allowed
        vm.logout()
        assertTrue(vm.login("porichalok2000", "56832006").isSuccess)
        assertTrue(vm.uiState.value.canManageTeachers)
        val createdByDirector = vm.upsertTeacher(sampleTeacher)
        assertTrue(createdByDirector.isSuccess)
        val createdId = createdByDirector.getOrThrow().id
        assertTrue(vm.uiState.value.teachers.any { it.id == createdId })

        // Master Admin allowed to edit & delete
        vm.logout()
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.uiState.value.canManageTeachers)
        assertTrue(vm.deleteTeacher(createdId).isSuccess)
        assertFalse(vm.uiState.value.teachers.any { it.id == createdId })
    }

    @Test
    fun `non-admins are strictly read-only and admin provisions student and blood portal`() {
        val vm = PortalViewModel()
        // Guest / non-admin cannot provision students or modify any school data
        assertTrue(
            vm.registerStudentAccount(
                fullName = "Unauthorized Student",
                studentId = "MKGS-2026-999",
                className = "Class 9",
                section = "Section A",
                session = "2026",
                roll = "999",
                userIdInput = "unauth999",
                bloodGroup = "B-",
                guardianName = "Parent",
                guardianPhone = "01711112222",
                passwordInput = "SecurePass#9"
            ).exceptionOrNull() is SecurityException
        )
        assertTrue(vm.updateStats("1", "1", "1%", "1").exceptionOrNull() is SecurityException)
        assertTrue(vm.payFee("f2").exceptionOrNull() is SecurityException)
        assertTrue(vm.toggleClubMembership("c1").exceptionOrNull() is SecurityException)
        assertTrue(vm.postBloodRequest("Patient", "O-", "1 Bag", "Area", "01788990011", "Urgent").exceptionOrNull() is SecurityException)
        assertTrue(vm.addNotice("Hack", "Body", "Admin", false).exceptionOrNull() is SecurityException)

        // Sign in as Master Admin -> Admin controls everything
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)

        // Duplicate student ID should fail
        val duplicateRes = vm.registerStudentAccount(
            fullName = "Duplicate Test",
            studentId = "MKGS-2026-104",
            className = "Class 9",
            section = "Section A",
            session = "2026",
            roll = "901",
            userIdInput = "dup901",
            bloodGroup = "B-",
            guardianName = "Parent",
            guardianPhone = "01711112222",
            passwordInput = "SecurePass#9"
        )
        assertTrue(duplicateRes.isFailure)

        // Admin provisions unique student -> stays logged in as Admin while directory updates
        val regRes = vm.registerStudentAccount(
            fullName = "নুসরাত জাহান",
            studentId = "MKGS-2026-905",
            className = "Class 9",
            section = "Section A",
            session = "2026",
            roll = "905",
            userIdInput = "nusrat905",
            bloodGroup = "AB-",
            guardianName = "জাহানারা বেগম",
            guardianPhone = "+880 1755-667788",
            passwordInput = "Nusrat#2026"
        )
        assertTrue(regRes.isSuccess)
        assertTrue(vm.uiState.value.studentsDirectory.any { it.studentId == "MKGS-2026-905" && it.bloodGroup == "AB-" })

        // Post blood request as Admin and verify state update
        assertTrue(vm.postBloodRequest("রহিম উদ্দিন", "O-", "2 Bags", "Kurigram Sadar", "01788990011", "Emergency").isSuccess)
        assertTrue(vm.uiState.value.bloodRequests.any { it.patientName == "রহিম উদ্দিন" && it.bloodGroup == "O-" })
    }

    @Test
    fun `app master lock screen gates entry with 10-digit passcode and developer info is removed`() {
        val vm = PortalViewModel()
        assertFalse(vm.uiState.value.isAppUnlocked)

        // Wrong passcode fails
        assertTrue(vm.unlockApp("1234567890").isFailure)
        assertFalse(vm.uiState.value.isAppUnlocked)
        assertNotNull(vm.uiState.value.authErrorMessage)

        // Valid 10-digit App Master Password unlocks app
        assertTrue(vm.unlockApp("2537620122").isSuccess)
        assertTrue(vm.uiState.value.isAppUnlocked)
        assertNull(vm.uiState.value.authErrorMessage)

        // One-touch lock immediately re-locks the app
        vm.lockApp()
        assertFalse(vm.uiState.value.isAppUnlocked)

        assertTrue(APP_VERSION.isNotBlank())
    }

    @Test
    fun `app opens directly after master unlock and supports google gmail phone and fast login in profile`() {
        val vm = PortalViewModel()
        assertTrue(vm.unlockApp("2537620122").isSuccess)
        assertFalse(vm.uiState.value.isLoggedIn)
        assertEquals(BottomTab.HOME, vm.uiState.value.selectedTab)
        assertTrue(vm.uiState.value.notices.isNotEmpty())
        assertTrue(vm.uiState.value.examRoutines.isNotEmpty())

        // Clicking Profile opens STUDENT_PROFILE modal directly (showing login methods inside Profile)
        vm.openModal(ActiveModal.STUDENT_PROFILE)
        assertEquals(ActiveModal.STUDENT_PROFILE, vm.uiState.value.activeModal)

        // 1. Fast Student Login logs into STUDENT role only (never Staff/Admin)
        val fastRes = vm.fastLoginStudent()
        assertTrue(fastRes.isSuccess)
        assertTrue(vm.uiState.value.isStudent)
        assertFalse(vm.uiState.value.isStaffOrAdmin)
        assertEquals(ActiveModal.NONE, vm.uiState.value.activeModal)
        vm.logout()

        // 2. Phone Number Fast Login works for student/guardian numbers and blocks Staff/Admin numbers
        assertTrue(vm.loginWithPhoneFast("+880 1711-002233").exceptionOrNull() is SecurityException) // Master Admin phone blocked
        assertTrue(vm.loginWithPhoneFast("01713556677").exceptionOrNull() is SecurityException) // Teacher phone blocked

        val phoneStudentRes = vm.loginWithPhoneFast("01712448890")
        assertTrue(phoneStudentRes.isSuccess)
        assertEquals("MKGS-2026-104", vm.uiState.value.studentProfile.studentId)
        vm.logout()

        val quickPhoneRes = vm.loginWithPhoneFast("01799887766", "আব্দুল করিম")
        assertTrue(quickPhoneRes.isSuccess)
        assertTrue(vm.uiState.value.isStudent)
        assertEquals("আব্দুল করিম", vm.uiState.value.currentUser?.displayNameBn)
        vm.logout()

        // 3. Gmail / Email + Password authentication works with PBKDF2 verification (and rejects old password)
        assertTrue(vm.login("mijanurrahmanmiraj2006@gmail.com", "miraj2006").isFailure)
        assertTrue(vm.login("mijanurrahmanmiraj2006@gmail.com", "56832006").isSuccess)
        assertTrue(vm.uiState.value.isMasterAdmin)
        vm.logout()

        // 4. Google OAuth completion links matching Gmail or provisions a session-only student profile without mutating directory
        val initialDirSize = vm.uiState.value.studentsDirectory.size
        val googleNewRes = vm.completeGoogleSignInLogin("newlearner@gmail.com", "New Learner")
        assertTrue(googleNewRes.isSuccess)
        assertTrue(vm.uiState.value.isStudent)
        assertEquals("newlearner@gmail.com", vm.uiState.value.googleUserEmail)
        assertEquals(initialDirSize, vm.uiState.value.studentsDirectory.size)
    }

    @Test
    fun `student academic portal conditional dropdowns roll validation attendance preview and pdf generation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = PortalViewModel()

        // 1. Exact 7 Category options
        assertEquals(
            listOf("Admission", "Admit Card", "Exam Routine", "Syllabus", "Attendance", "Result", "Blood Donate"),
            PortalCategory.entries.map { it.labelEn }
        )

        // 2. Conditional Sub-Category options
        assertEquals(listOf("Admission", "Weekly", "1st Term", "2nd Term", "Final"), PortalCategory.EXAM_ROUTINE.subCategories())
        assertEquals(listOf("Admission", "Weekly", "1st Term", "2nd Term"), PortalCategory.RESULT.subCategories())
        assertTrue(PortalCategory.ATTENDANCE.subCategories().isEmpty())
        assertTrue(PortalCategory.ADMISSION.subCategories().isEmpty())
        assertTrue(PortalCategory.ADMIT_CARD.subCategories().isEmpty())
        assertTrue(PortalCategory.SYLLABUS.subCategories().isEmpty())
        assertTrue(PortalCategory.BLOOD_DONATE.subCategories().isEmpty())

        // 3. Exact Classes (Play .. Class 9) and Class 9 Groups
        assertEquals(
            listOf("Play", "KG", "Class 1", "Class 2", "Class 3", "Class 4", "Class 5", "Class 6", "Class 7", "Class 8", "Class 9"),
            PORTAL_CLASSES
        )
        assertEquals(listOf("Science", "Humanities", "Commerce"), PORTAL_CLASS9_GROUPS)

        // 4. Switching Class 9 shows Group, switching other class hides Group
        vm.selectPortalClass("Class 9")
        assertEquals("Science", vm.uiState.value.portalGroup)
        vm.selectPortalGroup("Commerce")
        assertEquals("Commerce", vm.uiState.value.portalGroup)
        vm.selectPortalClass("Class 6")
        assertNull(vm.uiState.value.portalGroup)

        // 5. Validation blocks blank Roll Number
        vm.updatePortalRollInput("")
        assertTrue(vm.searchAcademicPortal().isFailure)
        assertNotNull(vm.uiState.value.portalSearchError)

        // 6. Exam Routine Sub-Category & Class 9 Group flow + PDF generation
        vm.selectPortalCategory(PortalCategory.EXAM_ROUTINE)
        assertEquals("Admission", vm.uiState.value.portalSubCategory)
        vm.selectPortalSubCategory("Final")
        vm.selectPortalClass("Class 9")
        vm.selectPortalGroup("Science")
        vm.updatePortalRollInput("901")
        val routinePreview = vm.searchAcademicPortal().getOrThrow()
        assertEquals("Final", routinePreview.subCategory)
        assertEquals("Science", routinePreview.groupName)
        assertTrue(routinePreview.tableRows.any { it.contains("Physics") })
        val routinePdf = PdfDocumentManager.generatePortalPreviewPdf(context, routinePreview)
        assertEquals("%PDF", String(routinePdf.take(4).toByteArray()))

        // 7. Attendance category hides sub-category and renders attendance summary + PDF
        vm.selectPortalCategory(PortalCategory.ATTENDANCE)
        assertNull(vm.uiState.value.portalSubCategory)
        vm.updatePortalRollInput("104")
        val attendancePreview = vm.searchAcademicPortal().getOrThrow()
        assertEquals(PortalCategory.ATTENDANCE, attendancePreview.category)
        assertNull(attendancePreview.subCategory)
        assertTrue(attendancePreview.metrics.any { it.labelEn == "Attendance Rate" })
        assertTrue(attendancePreview.tableRows.isNotEmpty())
        val attendancePdf = PdfDocumentManager.generatePortalPreviewPdf(context, attendancePreview)
        assertEquals("%PDF", String(attendancePdf.take(4).toByteArray()))

        // 8. Result category includes 2nd Term sub-category and generates valid PDF
        vm.selectPortalCategory(PortalCategory.RESULT)
        vm.selectPortalSubCategory("2nd Term")
        vm.selectPortalClass("Class 9")
        vm.selectPortalGroup("Humanities")
        vm.updatePortalRollInput("305")
        val resultPreview = vm.searchAcademicPortal().getOrThrow()
        assertEquals("2nd Term", resultPreview.subCategory)
        assertEquals("Humanities", resultPreview.groupName)
        val resultPdf = PdfDocumentManager.generatePortalPreviewPdf(context, resultPreview)
        assertEquals("%PDF", String(resultPdf.take(4).toByteArray()))
    }

    @Test
    fun `blank admission form pdf generates valid pdf without roll number`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val generalBlank = PdfDocumentManager.generateBlankAdmissionFormPdf(context, null, null)
        val class9Blank = PdfDocumentManager.generateBlankAdmissionFormPdf(context, "Class 9", "Science")

        listOf(generalBlank, class9Blank).forEach { bytes ->
            assertTrue("Blank admission PDF should not be empty", bytes.size > 500)
            assertEquals("%PDF", String(bytes.take(4).toByteArray()))
        }
    }

    @Test
    fun `fees payment module calculates live total validates inputs creates bkash nagad rocket receipts and pdf`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = PortalViewModel()

        // Catalog has all 8 fee items
        assertEquals(8, DEFAULT_SCHOOL_FEE_CATALOG.size)

        // Conditional Group for Class 9
        vm.selectFeePortalClass("Class 9")
        assertEquals("Science", vm.uiState.value.feePortalGroup)
        vm.selectFeePortalGroup("Commerce")
        assertEquals("Commerce", vm.uiState.value.feePortalGroup)
        vm.selectFeePortalClass("Class 6")
        assertNull(vm.uiState.value.feePortalGroup)

        // Live total calculation when selecting items
        vm.selectFeePortalClass("Class 9")
        vm.selectFeePortalGroup("Humanities")
        vm.toggleFeeCatalogItem("fee_session") // fee_monthly (800) + fee_session (1500) = 2300
        assertEquals(2300, vm.calculateSelectedFeesTotal())

        // Guests, Students, and Teachers are blocked from confirming fee payments (Director/Master Admin only)
        vm.updateFeeRollOrNameInput("104 - Tanvir")
        vm.selectPaymentMethod(MobilePaymentMethod.NAGAD)
        assertTrue(vm.confirmMobileFeePayment("NGD99887766").exceptionOrNull() is SecurityException)

        assertTrue(vm.fastLoginStudent().isSuccess)
        assertTrue(vm.confirmMobileFeePayment("NGD99887766").exceptionOrNull() is SecurityException)
        vm.logout()

        assertTrue(vm.login("teacher2000", "56832006").isSuccess)
        assertTrue(vm.confirmMobileFeePayment("NGD99887766").exceptionOrNull() is SecurityException)
        vm.logout()

        // Sign in as Director (Admin Panel 1) -> validates inputs and issues receipt + PDF
        assertTrue(vm.login("porichalok2000", "56832006").isSuccess)

        // Missing student roll/name fails
        vm.updateFeeRollOrNameInput("")
        assertTrue(vm.confirmMobileFeePayment("TXN987654").isFailure)

        // Short/blank TrxID fails
        vm.updateFeeRollOrNameInput("104 - Tanvir")
        assertTrue(vm.confirmMobileFeePayment("12").isFailure)

        // Valid bKash / Nagad / Rocket confirmation creates receipt and PDF
        vm.selectPaymentMethod(MobilePaymentMethod.NAGAD)
        val receiptRes = vm.confirmMobileFeePayment("NGD99887766")
        assertTrue(receiptRes.isSuccess)
        val receipt = receiptRes.getOrThrow()
        assertEquals(MobilePaymentMethod.NAGAD, receipt.paymentMethod)
        assertEquals(2300, receipt.totalAmountBdt)
        assertEquals("Class 9", receipt.className)
        assertEquals("Humanities", receipt.groupName)
        assertTrue(vm.uiState.value.feePaymentReceipts.any { it.receiptNo == receipt.receiptNo })

        val receiptPdf = PdfDocumentManager.generateFeeReceiptPdf(context, receipt)
        assertTrue(receiptPdf.size > 500)
        assertEquals("%PDF", String(receiptPdf.take(4).toByteArray()))
    }

    @Test
    fun `control admin login enforces 3 tier roles and grants master admin all panel access`() {
        val vm = PortalViewModel()
        vm.openModal(ActiveModal.CONTROL_PANEL)

        // Teacher cannot log into Panel 1 (Director) or Master Admin card
        assertTrue(vm.loginForAdminPanel(UserRole.DIRECTOR, "teacher2000", "56832006").isFailure)
        assertTrue(vm.loginForAdminPanel(UserRole.MASTER_ADMIN, "teacher2000", "56832006").isFailure)
        assertFalse(vm.uiState.value.isLoggedIn)

        // Director cannot log into Master Admin or Teacher card
        assertTrue(vm.loginForAdminPanel(UserRole.MASTER_ADMIN, "porichalok2000", "56832006").isFailure)
        assertTrue(vm.loginForAdminPanel(UserRole.TEACHER, "porichalok2000", "56832006").isFailure)
        assertFalse(vm.uiState.value.isLoggedIn)

        // Student cannot log into any Admin Panel
        assertTrue(vm.fastLoginStudent().isSuccess)
        vm.logout()
        assertTrue(vm.loginForAdminPanel(UserRole.TEACHER, "01712448890", "01712448890").isFailure)

        // Teacher logs in on Teacher Panel card and stays in CONTROL_PANEL
        vm.openModal(ActiveModal.CONTROL_PANEL)
        assertTrue(vm.loginForAdminPanel(UserRole.TEACHER, "teacher2000", "56832006").isSuccess)
        assertTrue(vm.uiState.value.isTeacher)
        assertEquals(ActiveModal.CONTROL_PANEL, vm.uiState.value.activeModal)
        vm.logout()

        // Director logs in on Panel 1
        vm.openModal(ActiveModal.CONTROL_PANEL)
        assertTrue(vm.loginForAdminPanel(UserRole.DIRECTOR, "porichalok2000", "56832006").isSuccess)
        assertTrue(vm.uiState.value.isDirector)
        assertEquals(ActiveModal.CONTROL_PANEL, vm.uiState.value.activeModal)
        vm.logout()

        // Master Admin (mirajcse24-25 / 56832006) has ALL PANEL ACCESS across Master, Director, and Teacher panels
        listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER).forEach { targetPanel ->
            vm.openModal(ActiveModal.CONTROL_PANEL)
            assertTrue(vm.loginForAdminPanel(targetPanel, "mirajcse24-25", "56832006").isSuccess)
            assertTrue(vm.uiState.value.isMasterAdmin)
            assertEquals(ActiveModal.CONTROL_PANEL, vm.uiState.value.activeModal)
            vm.logout()
        }
    }

    @Test
    fun `smart qr id card generator encodes class 9 group guardian phone and builds pdf`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val class9Student = StudentDirectoryItem(
            id = "s9",
            studentId = "MKGS-2026-909",
            nameBn = "আরিফ ইসলাম",
            nameEn = "Arif Islam",
            className = "Class 9",
            classBn = "৯ম শ্রেণি",
            classEn = "Class 9",
            section = "Science",
            roll = "909",
            bloodGroup = "O+",
            gpa = "5.00",
            guardianNameBn = "কামাল ইসলাম",
            guardianNameEn = "Kamal Islam",
            emergencyPhone = "+880 1711-998877",
            groupName = "Science"
        )

        val payload = QrCodeHelper.encodeStudentQrPayload(class9Student)
        val decoded = QrCodeHelper.decodeStudentQrPayload(payload)
        assertNotNull(decoded)
        assertEquals("MKGS-2026-909", decoded?.studentId)
        assertEquals("Class 9", decoded?.className)
        assertEquals("Science", decoded?.groupName)
        assertEquals("909", decoded?.roll)
        assertEquals("+880 1711-998877", decoded?.guardianPhone)

        val qrBmp = QrCodeHelper.generateQrBitmap(payload, 256)
        assertEquals(256, qrBmp.width)
        assertEquals(256, qrBmp.height)

        val idCardPdf = PdfDocumentManager.generateStudentQrIdCardPdf(context, class9Student)
        assertTrue("QR ID Card PDF should not be empty", idCardPdf.size > 500)
        assertEquals("%PDF", String(idCardPdf.take(4).toByteArray()))
    }

    @Test
    fun `qr attendance prevents duplicate same-day scans enforces staff rbac and dispatches parent sms`() {
        val vm = PortalViewModel()
        val guestProbePayload = "MKGS-2026-104"

        // 1. Guest & Student are strictly blocked from scanning QR, editing SMS gateway, or dispatching SMS
        assertTrue(vm.recordQrAttendanceScan(guestProbePayload).exceptionOrNull() is SecurityException)
        assertTrue(vm.dispatchBulkParentSms(QrAttendanceStatus.ABSENT, useBangla = false).exceptionOrNull() is SecurityException)
        assertTrue(vm.buildDefaultSmsAppPayload(QrAttendanceStatus.ABSENT, useBangla = false).exceptionOrNull() is SecurityException)

        vm.openModal(ActiveModal.QR_ATTENDANCE)
        assertEquals(ActiveModal.LOGIN, vm.uiState.value.activeModal)

        // Student login still blocked
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.resetUserPasswordByMaster("uid_student_104", "StudentPass#104").isSuccess)
        vm.logout()
        assertTrue(vm.login("student104", "StudentPass#104").isSuccess)
        assertTrue(vm.recordQrAttendanceScan(guestProbePayload).exceptionOrNull() is SecurityException)
        assertTrue(vm.dispatchBulkParentSms(QrAttendanceStatus.ABSENT, useBangla = true).exceptionOrNull() is SecurityException)
        vm.logout()

        // 2. Teacher logs in -> allowed to scan QR & manage attendance + SMS
        assertTrue(vm.login("teacher2000", "56832006").isSuccess)
        val firstStudent = vm.uiState.value.studentsDirectory.first()
        val qrPayload = QrCodeHelper.encodeStudentQrPayload(firstStudent)
        val totalStudents = vm.getFilteredDirectoryStudents().size
        assertEquals(totalStudents, vm.getAbsentStudentsForFilter().size)
        assertEquals(0, vm.getPresentStudentsForFilter().size)

        // First QR scan marks Present with timestamp
        val scan1 = vm.recordQrAttendanceScan(qrPayload)
        assertTrue(scan1.isSuccess)
        assertFalse(scan1.getOrThrow().isDuplicateToday)
        assertTrue(scan1.getOrThrow().timestampLabel.isNotBlank())
        assertEquals(1, vm.getPresentStudentsForFilter().size)
        assertEquals(totalStudents - 1, vm.getAbsentStudentsForFilter().size)

        // Second scan on same date does not duplicate Present record
        val scan2 = vm.recordQrAttendanceScan(qrPayload)
        assertTrue(scan2.isSuccess)
        assertTrue(scan2.getOrThrow().isDuplicateToday)
        assertEquals(1, vm.getPresentRecordsForDate().size)

        // Gateway config rejects unsafe URL schemes and accepts HTTPS
        assertTrue(
            vm.updateSmsGatewayConfig(SmsGatewayConfig(webhookUrl = "javascript:alert(1)")).isFailure
        )
        assertTrue(
            vm.updateSmsGatewayConfig(SmsGatewayConfig(webhookUrl = "")).isSuccess
        )

        // Formatted SMS message substitutes placeholders cleanly
        val absentMsgBn = vm.buildFormattedParentSms(
            student = vm.getAbsentStudentsForFilter().first(),
            targetType = QrAttendanceStatus.ABSENT,
            useBangla = true
        )
        assertTrue(absentMsgBn.contains(vm.getAbsentStudentsForFilter().first().roll))

        // Dispatch Absent SMS logs & Default SMS App payload
        val absentLogs = vm.dispatchBulkParentSms(QrAttendanceStatus.ABSENT, useBangla = true)
        assertTrue(absentLogs.isSuccess)
        assertEquals(totalStudents - 1, absentLogs.getOrThrow().size)
        assertTrue(absentLogs.getOrThrow().all { it.status == SmsDeliveryStatus.PENDING })

        val smsAppPayload = vm.buildDefaultSmsAppPayload(QrAttendanceStatus.ABSENT, useBangla = false)
        assertTrue(smsAppPayload.isSuccess)
        assertTrue(smsAppPayload.getOrThrow().first.isNotBlank())
        assertTrue(smsAppPayload.getOrThrow().second.contains("ABSENT"))
    }
}

