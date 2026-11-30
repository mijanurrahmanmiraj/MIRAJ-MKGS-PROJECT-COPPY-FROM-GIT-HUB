package com.example

import com.example.data.PasswordHasher
import com.example.data.SchoolRepository
import com.example.model.*
import com.example.viewmodel.PortalViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PortalRbacUnitTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `master admin credentials mirajcse24-25 and 56832006 grant full authority and all panel access`() {
        assertTrue(PasswordHasher.verifyMasterAdminId("mirajcse24-25"))
        assertFalse(PasswordHasher.verifyMasterAdminId("wrong-id"))

        val vm = PortalViewModel()
        // Old password must fail
        assertTrue(vm.login("mirajcse24-25", "miraj2006").isFailure)

        // All 3 admin panel cards accept Master Admin
        listOf(UserRole.MASTER_ADMIN, UserRole.DIRECTOR, UserRole.TEACHER).forEach { panel ->
            vm.openModal(ActiveModal.CONTROL_PANEL)
            val res = vm.loginForAdminPanel(panel, "mirajcse24-25", "56832006")
            assertTrue("Master Admin must unlock $panel panel", res.isSuccess)
            assertTrue(vm.uiState.value.isMasterAdmin)
            assertEquals(ActiveModal.CONTROL_PANEL, vm.uiState.value.activeModal)
            vm.logout()
        }

        // Full authority checks
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.uiState.value.isMasterAdmin)
        assertTrue(vm.uiState.value.canEditWebsiteAndFinancials)
        assertTrue(vm.uiState.value.canManageTeachers)
        assertTrue(vm.uiState.value.canManageStudents)
        assertTrue(vm.uiState.value.canManageRoutine)
        assertTrue(vm.uiState.value.canManageSyllabus)
        assertTrue(vm.uiState.value.canManageResult)
        assertTrue(vm.uiState.value.canManageAdmitCard)
        assertTrue(vm.selectPortalMode(PortalMode.ADMIN).isSuccess)
        assertTrue(vm.updateStats("1,700+", "60+", "100%", "60 শতক").isSuccess)
        assertTrue(vm.payFee("f2").isSuccess)
        assertTrue(vm.addNotice("জরুরি বিজ্ঞপ্তি", "বিস্তারিত", "প্রশাসন", true).isSuccess)
    }

    @Test
    fun `director panel 1 manages institution teachers financials website and requests master approval for credentials`() {
        val vm = PortalViewModel()
        // Director blocked on Master Admin & Teacher panel cards
        assertTrue(vm.loginForAdminPanel(UserRole.MASTER_ADMIN, "porichalok2000", "56832006").exceptionOrNull() is SecurityException)
        assertTrue(vm.loginForAdminPanel(UserRole.TEACHER, "porichalok2000", "56832006").exceptionOrNull() is SecurityException)

        // Director succeeds on Panel 1
        assertTrue(vm.loginForAdminPanel(UserRole.DIRECTOR, "porichalok2000", "56832006").isSuccess)
        assertTrue(vm.uiState.value.isDirector)
        assertTrue(vm.uiState.value.canEditWebsiteAndFinancials)
        assertTrue(vm.uiState.value.canManageTeachers)
        assertTrue(vm.uiState.value.canManageRoutine)

        // Institution, teacher, website, financial fee confirmation allowed
        assertTrue(vm.updateHeroInfo("ভর্তি চলছে", "Open", "মোগলবাসা স্কুল", "Mogolbasa School", "ট্যাগলাইন", "Tagline").isSuccess)
        assertTrue(vm.upsertTeacher(TeacherItem("", "শিক্ষক", "Teacher", "গণিত", "Math", "M.Sc", "বিজ্ঞান", "Science", "01700001122")).isSuccess)
        vm.updateFeeRollOrNameInput("104 - Tahmidur")
        vm.selectPaymentMethod(MobilePaymentMethod.BKASH)
        assertTrue(vm.confirmMobileFeePayment("BKASH12345").isSuccess)

        // Direct credential change blocked; must go through Master Admin approval
        assertTrue(vm.changeOwnPassword("56832006", "BypassPass#1").exceptionOrNull() is SecurityException)
        val req = vm.submitSecurityChangeRequest("porichalok2000", SecurityRequestType.PASSWORD_RESET, null, "DirNew#2026", "Rotation")
        assertTrue(req.isSuccess)
        val reqId = req.getOrThrow().id
        assertTrue(vm.approveSecurityRequest(reqId).exceptionOrNull() is SecurityException)

        vm.logout()
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        assertTrue(vm.approveSecurityRequest(reqId).isSuccess)
        vm.logout()
        assertTrue(vm.login("porichalok2000", "DirNew#2026").isSuccess)
    }

    @Test
    fun `teacher panel 2 manages academics attendance and notices while blocked from financials teachers and direct credential edits`() {
        val vm = PortalViewModel()
        assertTrue(vm.loginForAdminPanel(UserRole.DIRECTOR, "teacher2000", "56832006").exceptionOrNull() is SecurityException)
        assertTrue(vm.loginForAdminPanel(UserRole.MASTER_ADMIN, "teacher2000", "56832006").exceptionOrNull() is SecurityException)
        assertTrue(vm.loginForAdminPanel(UserRole.TEACHER, "teacher2000", "56832006").isSuccess)

        assertTrue(vm.uiState.value.isTeacher)
        assertFalse(vm.uiState.value.canEditWebsiteAndFinancials)
        assertFalse(vm.uiState.value.canManageTeachers)
        assertTrue(vm.uiState.value.canManageRoutine)
        assertTrue(vm.uiState.value.canManageSyllabus)
        assertTrue(vm.uiState.value.canManageResult)
        assertTrue(vm.uiState.value.canManageAdmitCard)

        // Allowed: academic routine, syllabus, notices, marks/result, QR attendance
        assertTrue(vm.addNotice("Class Test", "Math test tomorrow", "Academic", false).isSuccess)
        val firstStudent = vm.uiState.value.studentsDirectory.first()
        val qr = "${firstStudent.studentId}|${firstStudent.className}||${firstStudent.roll}|${firstStudent.emergencyPhone}"
        assertTrue(vm.recordQrAttendanceScan(qr).isSuccess)
        assertTrue(vm.recordQrAttendanceScan(qr).getOrThrow().isDuplicateToday)

        // Blocked: teachers, website, financials/fees, direct password change
        assertTrue(vm.upsertTeacher(TeacherItem("", "A", "A", "B", "B", "C", "D", "D", "01711111111")).exceptionOrNull() is SecurityException)
        assertTrue(vm.updateStats("1", "1", "1%", "1").exceptionOrNull() is SecurityException)
        vm.updateFeeRollOrNameInput("104")
        assertTrue(vm.confirmMobileFeePayment("TRX123456").exceptionOrNull() is SecurityException)
        assertTrue(vm.payFee("f2").exceptionOrNull() is SecurityException)
        assertTrue(vm.changeOwnPassword("56832006", "TeacherNew#1").exceptionOrNull() is SecurityException)
    }

    @Test
    fun `students and non-admin guests are strictly read-only and isolated to own academic documents`() {
        val vm = PortalViewModel()

        // Guest cannot switch to ADMIN/TEACHER portal mode or perform any mutation
        assertTrue(vm.selectPortalMode(PortalMode.ADMIN).exceptionOrNull() is SecurityException)
        assertTrue(vm.selectPortalMode(PortalMode.TEACHER).exceptionOrNull() is SecurityException)
        assertEquals(PortalMode.STUDENT, vm.uiState.value.portalMode)
        assertTrue(vm.updateStats("1", "1", "1", "1").exceptionOrNull() is SecurityException)
        assertTrue(vm.addNotice("Test", "Test", "Admin", false).exceptionOrNull() is SecurityException)
        assertTrue(vm.payFee("f2").exceptionOrNull() is SecurityException)
        vm.updateFeeRollOrNameInput("104")
        assertTrue(vm.confirmMobileFeePayment("TRX999888").exceptionOrNull() is SecurityException)
        assertTrue(vm.recordQrAttendanceScan("MKGS-2026-104").exceptionOrNull() is SecurityException)
        assertTrue(vm.upsertStudent(vm.uiState.value.studentsDirectory.firstOrNull() ?: StudentDirectoryItem("s1", "MKGS-2026-104", "A", "A", "Class 10", "১০ম", "Class 10", "A", "104", "A+", "5.0", "G", "G", "017")).exceptionOrNull() is SecurityException)

        // Fast student login -> strictly STUDENT role and read-only
        assertTrue(vm.fastLoginStudent().isSuccess)
        assertTrue(vm.uiState.value.isStudent)
        assertFalse(vm.uiState.value.isStaffOrAdmin)
        assertEquals(listOf("MKGS-2026-104"), vm.uiState.value.studentResults.map { it.studentId })
        assertEquals(listOf("MKGS-2026-104"), vm.uiState.value.admitCards.map { it.studentId })

        // Cannot switch portal mode or call any mutation API
        assertTrue(vm.selectPortalMode(PortalMode.ADMIN).exceptionOrNull() is SecurityException)
        assertTrue(vm.selectPortalMode(PortalMode.TEACHER).exceptionOrNull() is SecurityException)
        assertTrue(vm.deleteExamRoutine("er1").exceptionOrNull() is SecurityException)
        assertTrue(vm.toggleSyllabusPublish("sy6").exceptionOrNull() is SecurityException)
        assertTrue(vm.toggleResultPublish("res_104").exceptionOrNull() is SecurityException)
        assertTrue(vm.deleteAdmitCard("ac_104").exceptionOrNull() is SecurityException)
        assertTrue(vm.confirmMobileFeePayment("TRX999888").exceptionOrNull() is SecurityException)
        assertTrue(vm.submitAdmissionApplication("Student", "Class 9", "Science", "Parent", "01700000000").exceptionOrNull() is SecurityException)
        assertTrue(vm.postBloodRequest("P", "A+", "1", "Area", "017", "Urgent").exceptionOrNull() is SecurityException)

        // Cross-student queries blocked at Repository & PortalViewModel levels
        val repo: SchoolRepository = vm.repository
        val uid = vm.uiState.value.currentUser!!.uid
        assertTrue(repo.getResultForStudent(uid, "MKGS-2026-104").isSuccess)
        assertTrue(repo.getResultForStudent(uid, "MKGS-2026-101").exceptionOrNull() is SecurityException)
        assertTrue(repo.getAdmitCardForStudent(uid, "MKGS-2026-104").isSuccess)
        assertTrue(repo.getAdmitCardForStudent(uid, "MKGS-2026-101").exceptionOrNull() is SecurityException)

        // Student Academic Portal strictly restricts Result, Admit Card, Attendance to own Class & Roll
        vm.logout()
        assertTrue(vm.loginWithPhoneFast("01811223344").isSuccess) // student205: Class 9, Roll 205
        vm.selectPortalCategory(PortalCategory.RESULT)
        vm.selectPortalClass("Class 9")
        vm.updatePortalRollInput("101")
        assertTrue(vm.searchAcademicPortal().exceptionOrNull() is SecurityException)

        vm.selectPortalCategory(PortalCategory.ADMIT_CARD)
        vm.selectPortalClass("Class 8")
        vm.updatePortalRollInput("205")
        assertTrue(vm.searchAcademicPortal().exceptionOrNull() is SecurityException)

        vm.selectPortalCategory(PortalCategory.ATTENDANCE)
        vm.selectPortalClass("Class 9")
        vm.updatePortalRollInput("205")
        assertTrue(vm.searchAcademicPortal().isSuccess)
    }

    @Test
    fun `only master admin can reconfigure app for any future school and white-label propagates everywhere`() {
        val vm = PortalViewModel()

        // Guest blocked
        assertTrue(
            vm.updateSchoolConfig(
                schoolShortNameBn = "আইডিয়াল স্কুল",
                schoolShortNameEn = "Ideal School",
                schoolFullNameBn = "ঢাকা আইডিয়াল হাই স্কুল",
                schoolFullNameEn = "Dhaka Ideal High School",
                schoolCodePrefix = "DIHS",
                locationShortBn = "ঢাকা",
                locationShortEn = "Dhaka",
                eiinNumber = "108200",
                establishedYear = "1995",
                heroTaglineBn = "মানসম্মত শিক্ষা",
                heroTaglineEn = "Quality Education",
                principalNameBn = "ড. কামরুল হাসান",
                principalNameEn = "Dr. Kamrul Hasan",
                principalDesignationBn = "প্রধান শিক্ষক",
                principalDesignationEn = "Head Teacher",
                addressBn = "মিরপুর-১০, ঢাকা",
                addressEn = "Mirpur-10, Dhaka",
                officePhone = "+880 1700-112233",
                hotline = "+880 1800-445566",
                email = "info@dhakaideal.edu.bd",
                hoursBn = "রবি-বৃহস্পতি ৮:০০ - ৪:০০",
                hoursEn = "Sun-Thu 8:00 AM - 4:00 PM",
                bkashNumber = "01711-998877",
                nagadNumber = "01811-998877",
                rocketNumber = "01911-998877",
                syncTemplatesAndBanner = true
            ).exceptionOrNull() is SecurityException
        )

        // Director blocked from SCHOOL_SETUP modal and updateSchoolConfig
        assertTrue(vm.login("porichalok2000", "56832006").isSuccess)
        vm.openModal(ActiveModal.SCHOOL_SETUP)
        assertNotEquals(ActiveModal.SCHOOL_SETUP, vm.uiState.value.activeModal)
        assertTrue(
            vm.updateSchoolConfig(
                schoolShortNameBn = "X",
                schoolShortNameEn = "X",
                schoolFullNameBn = "X",
                schoolFullNameEn = "X",
                schoolCodePrefix = "X",
                locationShortBn = "D",
                locationShortEn = "D",
                eiinNumber = "1",
                establishedYear = "2000",
                heroTaglineBn = "T",
                heroTaglineEn = "T",
                principalNameBn = "P",
                principalNameEn = "P",
                principalDesignationBn = "H",
                principalDesignationEn = "H",
                addressBn = "A",
                addressEn = "A",
                officePhone = "017",
                hotline = "018",
                email = "a@b.c",
                hoursBn = "8",
                hoursEn = "8",
                bkashNumber = "017",
                nagadNumber = "018",
                rocketNumber = "019"
            ).exceptionOrNull() is SecurityException
        )
        vm.logout()

        // Teacher & Student blocked
        assertTrue(vm.login("teacher2000", "56832006").isSuccess)
        vm.openModal(ActiveModal.SCHOOL_SETUP)
        assertNotEquals(ActiveModal.SCHOOL_SETUP, vm.uiState.value.activeModal)
        vm.logout()

        assertTrue(vm.fastLoginStudent().isSuccess)
        vm.openModal(ActiveModal.SCHOOL_SETUP)
        assertNotEquals(ActiveModal.SCHOOL_SETUP, vm.uiState.value.activeModal)
        vm.logout()

        // Master Admin succeeds and rebrands entire platform
        assertTrue(vm.login("mirajcse24-25", "56832006").isSuccess)
        vm.openModal(ActiveModal.SCHOOL_SETUP)
        assertEquals(ActiveModal.SCHOOL_SETUP, vm.uiState.value.activeModal)

        val res = vm.updateSchoolConfig(
            schoolShortNameBn = "আইডিয়াল স্কুল",
            schoolShortNameEn = "Ideal School",
            schoolFullNameBn = "ঢাকা আইডিয়াল হাই স্কুল",
            schoolFullNameEn = "Dhaka Ideal High School",
            schoolCodePrefix = "dihs",
            locationShortBn = "ঢাকা",
            locationShortEn = "Dhaka",
            eiinNumber = "108200",
            establishedYear = "1995",
            heroTaglineBn = "মানসম্মত আধুনিক শিক্ষা",
            heroTaglineEn = "Modern Quality Education",
            principalNameBn = "ড. কামরুল হাসান",
            principalNameEn = "Dr. Kamrul Hasan",
            principalDesignationBn = "প্রধান শিক্ষক",
            principalDesignationEn = "Head Teacher",
            addressBn = "মিরপুর-১০, ঢাকা - ১২১৬",
            addressEn = "Mirpur-10, Dhaka - 1216",
            officePhone = "+880 1700-112233",
            hotline = "+880 1800-445566",
            email = "info@dhakaideal.edu.bd",
            hoursBn = "রবি-বৃহস্পতি ৮:০০ - ৪:০০",
            hoursEn = "Sun-Thu 8:00 AM - 4:00 PM",
            bkashNumber = "01711-998877",
            nagadNumber = "01811-998877",
            rocketNumber = "01911-998877",
            syncTemplatesAndBanner = true
        )
        assertTrue("Master Admin school setup must succeed", res.isSuccess)

        val state = vm.uiState.value
        assertEquals("DIHS", state.schoolConfig.safeCodePrefix)
        assertEquals("Dhaka Ideal High School", state.schoolConfig.schoolFullNameEn)
        assertEquals("01711-998877", state.schoolConfig.merchantNumberFor(MobilePaymentMethod.BKASH))
        assertEquals("01811-998877", state.schoolConfig.merchantNumberFor(MobilePaymentMethod.NAGAD))
        assertEquals("01911-998877", state.schoolConfig.merchantNumberFor(MobilePaymentMethod.ROCKET))
        assertEquals("Dr. Kamrul Hasan", state.principalInfo.nameEn)
        assertTrue(state.heroInfo.titleEn.contains("Dhaka Ideal High School"))
        assertTrue(state.principalInfo.fullMessageEn.contains("Dhaka Ideal High School"))
        assertEquals("DIHS-SCHOOL", state.smsGatewayConfig.senderId)
        assertFalse(state.smsGatewayConfig.templateAbsentEn.contains("Mogolbasa"))
        assertFalse(state.smsGatewayConfig.templateAbsentBn.contains("মোগলবাসা"))
        assertEquals("Mirpur-10, Dhaka - 1216", state.contactInfo.addressEn)

        // Fee receipts use new school code prefix
        vm.updateFeeRollOrNameInput("104")
        vm.selectPaymentMethod(MobilePaymentMethod.BKASH)
        val receipt = vm.confirmMobileFeePayment("BK99887766").getOrThrow()
        assertTrue(receipt.receiptNo.startsWith("DIHS-RCP-"))

        // Academic portal previews use new school name (never hardcoded old name)
        vm.selectPortalCategory(PortalCategory.RESULT)
        vm.selectPortalClass("Class 10")
        vm.updatePortalRollInput("104")
        val preview = vm.searchAcademicPortal().getOrThrow()
        assertTrue(preview.footerNoteEn.contains("Dhaka Ideal High School") || preview.subtitleEn.contains("Dhaka Ideal High School"))
        assertFalse(preview.footerNoteEn.contains("Mogolbasa"))
        assertFalse(preview.subtitleEn.contains("Mogolbasa"))

        // White-label folder & student ID prefix update
        assertEquals("IdealSchool", state.schoolConfig.downloadFolderName)
        assertTrue(state.studentProfile.studentId.startsWith("DIHS-"))

        // Audit log records change
        assertTrue(vm.uiState.value.auditLogs.any { it.action == "SCHOOL_CONFIG_UPDATE" })
    }
}
