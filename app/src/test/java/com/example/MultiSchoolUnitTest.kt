package com.example

import com.example.data.InMemoryFileBackend
import com.example.data.MultiSchoolFileStore
import com.example.data.PasswordHasher
import com.example.data.SchoolRepository
import com.example.model.ALL_SCHOOL_CLASSES
import com.example.model.AdminCredentialVerifier
import com.example.model.AdminPanelTier
import com.example.model.AdmissionTrackingRecord
import com.example.model.AdmitCardItem
import com.example.model.AppBuildTargetKind
import com.example.model.AppRole
import com.example.model.AttendanceScanRecord
import com.example.model.DEFAULT_SCHOOL_FEE_CATALOG
import com.example.model.ExamRoutineItem
import com.example.model.FeePaymentReceipt
import com.example.model.FeeRecordItem
import com.example.model.MobilePaymentMethod
import com.example.model.PRIMARY_KINDERGARTEN_CLASSES
import com.example.model.QrAttendanceStatus
import com.example.model.SchoolAcademicBundle
import com.example.model.SchoolAttendanceRecord
import com.example.model.SchoolNoticeRecord
import com.example.model.SchoolRecord
import com.example.model.SchoolStudentRecord
import com.example.model.SchoolTeacherRecord
import com.example.model.StudentDirectoryItem
import com.example.model.StudentResultItem
import com.example.model.SubjectMark
import com.example.model.SyllabusItem
import com.example.model.UserRole
import com.example.util.SchoolDataExporter
import com.example.util.SchoolVisualResources
import com.example.util.SimSmsHelper
import com.example.viewmodel.MultiSchoolViewModel
import com.example.viewmodel.PortalViewModel
import org.junit.Assert.*
import org.junit.Test

class MultiSchoolUnitTest {

    @Test
    fun `app roles parse wire values strictly and safely`() {
        assertEquals(AppRole.MASTER_ADMIN, AppRole.fromWire("master_admin"))
        assertEquals(AppRole.PORICHALOK, AppRole.fromWire("porichalok"))
        assertEquals(AppRole.TEACHER_ADMIN, AppRole.fromWire("teacher_admin"))
        assertEquals(AppRole.USER, AppRole.fromWire("user"))
        assertEquals(AppRole.USER, AppRole.fromWire("unknown_role"))
    }

    @Test
    fun `sim sms helper normalizes guardian phone numbers and formats attendance alert`() {
        assertEquals("+8801711223344", SimSmsHelper.normalizePhoneNumber("+880 1711-223344"))
        assertEquals("01811223344", SimSmsHelper.normalizePhoneNumber("01811-223344"))

        val msg = SimSmsHelper.buildAttendanceSmsMessage(
            schoolName = "Alpha High School",
            studentName = "Rafi Ahmed",
            roll = "101",
            className = "Class 10",
            status = "Present",
            date = "2026-11-30",
            time = "09:15 AM"
        )
        assertTrue(msg.contains("Alpha High School"))
        assertTrue(msg.contains("Rafi Ahmed"))
        assertTrue(msg.contains("101"))
        assertTrue(msg.contains("Present"))
        assertTrue(msg.contains("2026-11-30"))
        assertTrue(msg.contains("09:15 AM"))
    }

    @Test
    fun `per-school exporter strictly isolates single school json and csv datasets`() {
        val alphaSchool = SchoolRecord(
            schoolId = "sch_alpha",
            schoolName = "Alpha High School",
            schoolCode = "101001",
            address = "Dhaka"
        )
        val teachers = listOf(
            SchoolTeacherRecord(id = "t1", schoolId = "sch_alpha", name = "Alpha Teacher", emailOrPhone = "a@alpha.edu"),
            SchoolTeacherRecord(id = "t2", schoolId = "sch_beta", name = "Beta Intruder", emailOrPhone = "b@beta.edu")
        )
        val students = listOf(
            SchoolStudentRecord(id = "s1", schoolId = "sch_alpha", name = "Rafi Ahmed", roll = "101", className = "Class 10", section = "A", idCardCode = "ALPHA-101", parentPhone = "01711000111"),
            SchoolStudentRecord(id = "s2", schoolId = "sch_beta", name = "Beta Student", roll = "999", className = "Class 9", section = "B", idCardCode = "BETA-999", parentPhone = "01811000222")
        )
        val attendance = listOf(
            SchoolAttendanceRecord(id = "a1", schoolId = "sch_alpha", studentId = "s1", studentName = "Rafi Ahmed", roll = "101", className = "Class 10", date = "2026-11-30", time = "09:00 AM", status = "Present", smsSent = true),
            SchoolAttendanceRecord(id = "a2", schoolId = "sch_beta", studentId = "s2", studentName = "Beta Student", roll = "999", className = "Class 9", date = "2026-11-30", time = "09:05 AM", status = "Present", smsSent = false)
        )

        val json = SchoolDataExporter.buildSchoolJson(alphaSchool, teachers, students, attendance)
        assertTrue(json.contains("Alpha High School"))
        assertTrue(json.contains("Rafi Ahmed"))
        assertFalse(json.contains("Beta Intruder"))
        assertFalse(json.contains("Beta Student"))
        assertFalse(json.contains("sch_beta"))

        val csv = SchoolDataExporter.buildSchoolCsv(alphaSchool, students, attendance)
        assertTrue(csv.contains("Alpha High School"))
        assertTrue(csv.contains("Rafi Ahmed"))
        assertFalse(csv.contains("Beta Student"))
        assertFalse(csv.contains("BETA-999"))
    }

    @Test
    fun `app master password unlocks and rejects wrong passcodes`() {
        assertTrue(PasswordHasher.verifyAppMasterPassword("2537620122"))
        assertTrue(PasswordHasher.verifyAppMasterPassword(" 2537620122 "))
        assertFalse(PasswordHasher.verifyAppMasterPassword(""))
        assertFalse(PasswordHasher.verifyAppMasterPassword("1234567890"))
        assertFalse(PasswordHasher.verifyAppMasterPassword("253762012"))
    }

    @Test
    fun `three tier admin panel credentials validate master director and teacher strictly`() {
        val repo = SchoolRepository()

        // Master Admin unlocks all 3 tiers
        AdminPanelTier.entries.forEach { tier ->
            val res = AdminCredentialVerifier.verifyPanelCredentials(repo, tier, "mirajcse24-25", "56832006")
            assertTrue("Master Admin should unlock $tier", res.isSuccess)
            assertEquals(UserRole.MASTER_ADMIN, res.getOrThrow().role)
        }

        // Panel 1 (Director / Porichalok)
        val p1Ok = AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.PANEL_1_DIRECTOR, "porichalok2000", "56832006")
        assertTrue(p1Ok.isSuccess)
        assertEquals(UserRole.DIRECTOR, p1Ok.getOrThrow().role)
        assertTrue(AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.MASTER_ADMIN, "porichalok2000", "56832006").isFailure)
        assertTrue(AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.PANEL_2_TEACHER, "porichalok2000", "56832006").isFailure)

        // Panel 2 (Teacher Portal)
        val p2Ok = AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.PANEL_2_TEACHER, "teacher2000", "56832006")
        assertTrue(p2Ok.isSuccess)
        assertEquals(UserRole.TEACHER, p2Ok.getOrThrow().role)
        assertTrue(AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.MASTER_ADMIN, "teacher2000", "56832006").isFailure)
        assertTrue(AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.PANEL_1_DIRECTOR, "teacher2000", "56832006").isFailure)

        // Wrong passwords fail
        assertTrue(AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.MASTER_ADMIN, "mirajcse24-25", "wrong").isFailure)
        assertTrue(AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.PANEL_1_DIRECTOR, "porichalok2000", "wrong").isFailure)
        assertTrue(AdminCredentialVerifier.verifyPanelCredentials(repo, AdminPanelTier.PANEL_2_TEACHER, "teacher2000", "wrong").isFailure)

        // Firebase role ceiling prevents privilege escalation
        assertTrue(AdminCredentialVerifier.canFirebaseRoleAssume(AppRole.MASTER_ADMIN, AppRole.PORICHALOK))
        assertTrue(AdminCredentialVerifier.canFirebaseRoleAssume(AppRole.MASTER_ADMIN, AppRole.TEACHER_ADMIN))
        assertTrue(AdminCredentialVerifier.canFirebaseRoleAssume(AppRole.PORICHALOK, AppRole.TEACHER_ADMIN))
        assertFalse(AdminCredentialVerifier.canFirebaseRoleAssume(AppRole.PORICHALOK, AppRole.MASTER_ADMIN))
        assertFalse(AdminCredentialVerifier.canFirebaseRoleAssume(AppRole.TEACHER_ADMIN, AppRole.PORICHALOK))
        assertFalse(AdminCredentialVerifier.canFirebaseRoleAssume(AppRole.USER, AppRole.TEACHER_ADMIN))
    }

    @Test
    fun `file store isolates multiple schools with dedicated files porichalok and 20 teacher panels`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)

        // Master Admin authenticates and creates 2 separate schools with their own Porichaloks
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()
        assertEquals(AppRole.MASTER_ADMIN, master.role)

        val schoolAlpha = store.createSchool(
            session = master,
            schoolName = "Alpha Model School",
            schoolCode = "202001",
            address = "Dhaka",
            directorName = "Alpha Porichalok",
            directorUserId = "alpha_dir",
            directorPassword = "passAlpha",
            directorPhone = "01711111111"
        ).getOrThrow()

        val schoolBeta = store.createSchool(
            session = master,
            schoolName = "Beta Public Academy",
            schoolCode = "303002",
            address = "Chattogram",
            directorName = "Beta Porichalok",
            directorUserId = "beta_dir",
            directorPassword = "passBeta",
            directorPhone = "01822222222"
        ).getOrThrow()

        // Verify separate files exist per school
        assertTrue(backend.exists("schools_index.json"))
        assertTrue(backend.exists(schoolAlpha.dataFileName))
        assertTrue(backend.exists(schoolBeta.dataFileName))
        assertNotEquals(schoolAlpha.dataFileName, schoolBeta.dataFileName)

        // Master Admin sees all 5 schools (mkghs + progoti + medha_bikash + Alpha + Beta)
        assertEquals(5, store.listVisibleSchools(master).size)
        assertEquals(5, store.listSchoolFileSummaries(master).size)

        // Alpha Porichalok signs in and creates 20 Teacher Panels inside Alpha ONLY
        val alphaPorichalok = store.authenticate("alpha_dir", "passAlpha", AdminPanelTier.PANEL_1_DIRECTOR).getOrThrow()
        assertEquals(AppRole.PORICHALOK, alphaPorichalok.role)
        assertEquals(schoolAlpha.schoolId, alphaPorichalok.schoolId)

        // Porichalok sees ONLY their own school
        assertEquals(listOf(schoolAlpha.schoolId), store.listVisibleSchools(alphaPorichalok).map { it.schoolId })
        assertEquals(1, store.listSchoolFileSummaries(alphaPorichalok).size)

        // Create 20 Teacher Panels under Alpha Porichalok
        for (i in 1..20) {
            val saved = store.upsertSchoolTeacher(
                session = alphaPorichalok,
                schoolId = schoolAlpha.schoolId,
                existingTeacherId = null,
                name = "Alpha Teacher $i",
                teacherUserId = "alpha_t$i",
                teacherPassword = "tpwd$i",
                subject = "Subject $i",
                phone = "017000000$i",
                qualification = "B.Sc"
            ).getOrThrow()
            assertEquals(i, saved.panelNumber)
        }
        val alphaWs = store.loadSchoolWorkspace(alphaPorichalok, schoolAlpha.schoolId).getOrThrow()
        assertEquals(20, alphaWs.teachers.size)

        // Teacher #20 logs in and is strictly locked to Alpha school
        val teacher20 = store.authenticate("alpha_t20", "tpwd20", AdminPanelTier.PANEL_2_TEACHER).getOrThrow()
        assertEquals(AppRole.TEACHER_ADMIN, teacher20.role)
        assertEquals(schoolAlpha.schoolId, teacher20.schoolId)
        assertEquals(listOf(schoolAlpha.schoolId), store.listVisibleSchools(teacher20).map { it.schoolId })

        // Cross-school access attempts by Alpha Porichalok or Alpha Teacher against Beta school MUST fail
        val crossReadPorichalok = store.loadSchoolWorkspace(alphaPorichalok, schoolBeta.schoolId)
        assertTrue(crossReadPorichalok.isFailure)
        assertTrue(crossReadPorichalok.exceptionOrNull() is SecurityException)

        val crossReadTeacher = store.loadSchoolWorkspace(teacher20, schoolBeta.schoolId)
        assertTrue(crossReadTeacher.isFailure)
        assertTrue(crossReadTeacher.exceptionOrNull() is SecurityException)

        val crossFileRead = store.readRawSchoolFile(alphaPorichalok, schoolBeta.schoolId)
        assertTrue(crossFileRead.isFailure)
        assertTrue(crossFileRead.exceptionOrNull() is SecurityException)

        val crossTeacherWrite = store.upsertSchoolTeacher(
            session = alphaPorichalok,
            schoolId = schoolBeta.schoolId,
            existingTeacherId = null,
            name = "Intruder",
            teacherUserId = "intruder1",
            teacherPassword = "pass1234",
            subject = "None",
            phone = "",
            qualification = ""
        )
        assertTrue(crossTeacherWrite.isFailure)
        assertTrue(crossTeacherWrite.exceptionOrNull() is SecurityException)

        // Beta file must remain completely clean with 0 teachers from Alpha
        val betaRaw = store.readRawSchoolFile(master, schoolBeta.schoolId).getOrThrow()
        assertFalse(betaRaw.contains("Alpha Teacher"))
        assertFalse(betaRaw.contains("alpha_t1"))

        // Teacher cannot create schools or assign Porichalok
        assertTrue(store.createSchool(teacher20, "Unauthorized", "999", "Nowhere").isFailure)
        assertTrue(store.assignPorichalok(teacher20, schoolAlpha.schoolId, "Hacked", "hack_dir", "1234").isFailure)
    }

    @Test
    fun `isolated per-school academic bundles keep admission admit card result routine and fees separated across school files`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        val alpha = store.createSchool(
            session = master,
            schoolName = "Alpha Science School",
            schoolCode = "441122",
            address = "Sylhet",
            directorName = "Alpha Head",
            directorUserId = "alpha_head",
            directorPassword = "alphaPass1",
            directorPhone = "01711100001"
        ).getOrThrow()

        val beta = store.createSchool(
            session = master,
            schoolName = "Beta Crescent School",
            schoolCode = "552233",
            address = "Rajshahi",
            directorName = "Beta Head",
            directorUserId = "beta_head",
            directorPassword = "betaPass1",
            directorPhone = "01822200002"
        ).getOrThrow()

        val alphaInitial = store.loadSchoolWorkspace(master, alpha.schoolId).getOrThrow()
        val betaInitial = store.loadSchoolWorkspace(master, beta.schoolId).getOrThrow()

        // Newly created schools must start with clean empty academic lists (no leakage from seeded school)
        assertTrue(alphaInitial.academicBundle.examRoutines.isEmpty())
        assertTrue(alphaInitial.academicBundle.syllabi.isEmpty())
        assertTrue(alphaInitial.academicBundle.results.isEmpty())
        assertTrue(alphaInitial.academicBundle.admitCards.isEmpty())
        assertTrue(alphaInitial.academicBundle.admissions.isEmpty())
        assertTrue(betaInitial.academicBundle.examRoutines.isEmpty())

        val alphaPorichalok = store.authenticate("alpha_head", "alphaPass1", AdminPanelTier.PANEL_1_DIRECTOR).getOrThrow()
        val betaPorichalok = store.authenticate("beta_head", "betaPass1", AdminPanelTier.PANEL_1_DIRECTOR).getOrThrow()

        val alphaBundle = alphaInitial.academicBundle.copy(
            examRoutines = listOf(
                ExamRoutineItem(
                    id = "rt_alpha_1",
                    examName = "Alpha Half Yearly",
                    className = "Class 9",
                    section = "Science",
                    subjectBn = "পদার্থবিজ্ঞান",
                    subjectEn = "Physics",
                    dateBn = "১০ মে",
                    dateEn = "10 May 2026",
                    dayBn = "রবিবার",
                    dayEn = "Sunday",
                    startTime = "10:00 AM",
                    endTime = "01:00 PM",
                    roomBn = "কক্ষ ১০২",
                    roomEn = "Room 102"
                )
            ),
            syllabi = listOf(
                SyllabusItem(
                    id = "syl_alpha_1",
                    className = "Class 9",
                    subjectBn = "পদার্থবিজ্ঞান",
                    subjectEn = "Physics",
                    term = "Half Yearly",
                    chaptersBn = "অধ্যায় ১-৪",
                    chaptersEn = "Chapters 1-4",
                    notesBn = "ল্যাব খাতা",
                    notesEn = "Lab notebook"
                )
            ),
            results = listOf(
                StudentResultItem(
                    id = "res_alpha_1",
                    studentId = "ALPHA-901",
                    studentNameBn = "তানহা তাবাসসুম",
                    studentNameEn = "Tanha Tabassum",
                    roll = "901",
                    className = "Class 9",
                    section = "Science",
                    examName = "Half Yearly",
                    subjectMarks = listOf(
                        SubjectMark("পদার্থবিজ্ঞান", "Physics", 100, 33, 92, "A+", 5.0)
                    ),
                    totalMarks = 92,
                    totalFullMarks = 100,
                    gpa = "5.00",
                    grade = "A+",
                    position = "1st",
                    remarksBn = "অসাধারণ",
                    remarksEn = "Outstanding"
                )
            ),
            admitCards = listOf(
                AdmitCardItem(
                    id = "adm_card_alpha_1",
                    studentId = "ALPHA-901",
                    studentNameBn = "তানহা তাবাসসুম",
                    studentNameEn = "Tanha Tabassum",
                    className = "Class 9",
                    section = "Science",
                    roll = "901",
                    examName = "Half Yearly 2026",
                    examSession = "2026",
                    examDateRange = "10 May - 22 May",
                    examCenterBn = "আলফা মেইন হল",
                    examCenterEn = "Alpha Main Hall",
                    instructionsBn = "প্রবেশপত্র সাথে আনুন",
                    instructionsEn = "Bring Admit Card"
                )
            ),
            admissions = listOf(
                AdmissionTrackingRecord(
                    trackingId = "ALPHA-ADM-01",
                    studentName = "Nabil Hasan",
                    applyingClass = "Class 6",
                    guardianName = "Kamal Hasan",
                    phone = "01712345678",
                    submittedAt = "01 Dec 2026"
                )
            ),
            fees = listOf(
                FeeRecordItem(
                    id = "fee_alpha_1",
                    titleBn = "মে বেতন",
                    titleEn = "May Tuition",
                    amount = "1200 BDT",
                    dueDateBn = "১৫ মে",
                    dueDateEn = "15 May 2026",
                    isPaid = false
                )
            ),
            feeReceipts = listOf(
                FeePaymentReceipt(
                    receiptNo = "ALP-RCPT-101",
                    studentNameOrRoll = "901",
                    className = "Class 9",
                    groupName = "Science",
                    selectedFees = listOf(DEFAULT_SCHOOL_FEE_CATALOG.first()),
                    totalAmountBdt = 800,
                    paymentMethod = MobilePaymentMethod.BKASH,
                    transactionId = "TRXALPHA99",
                    paidAt = "01 Dec 2026"
                )
            ),
            attendanceScans = listOf(
                AttendanceScanRecord(
                    id = "scan_alpha_1",
                    dateIso = "2026-12-01",
                    studentId = "ALPHA-901",
                    studentNameBn = "তানহা তাবাসসুম",
                    studentNameEn = "Tanha Tabassum",
                    className = "Class 9",
                    roll = "901",
                    guardianPhone = "01712345678",
                    status = QrAttendanceStatus.PRESENT,
                    timestampLabel = "09:00 AM"
                )
            )
        )

        store.saveSchoolAcademicBundle(alphaPorichalok, alpha.schoolId, alphaBundle).getOrThrow()

        // Cross-school academic bundle save MUST fail with SecurityException
        val crossSave = store.saveSchoolAcademicBundle(alphaPorichalok, beta.schoolId, alphaBundle)
        assertTrue(crossSave.isFailure)
        assertTrue(crossSave.exceptionOrNull() is SecurityException)

        // Verify Alpha workspace & PortalViewModel reflect Alpha's saved bundle
        val alphaReloaded = store.loadSchoolWorkspace(alphaPorichalok, alpha.schoolId).getOrThrow()
        assertEquals(1, alphaReloaded.academicBundle.examRoutines.size)
        assertEquals("Physics", alphaReloaded.academicBundle.examRoutines.first().subjectEn)
        assertEquals("ALPHA-ADM-01", alphaReloaded.academicBundle.admissions.first().trackingId)
        assertEquals("ALP-RCPT-101", alphaReloaded.academicBundle.feeReceipts.first().receiptNo)

        // Beta workspace & raw file must contain ZERO Alpha records
        val betaReloaded = store.loadSchoolWorkspace(betaPorichalok, beta.schoolId).getOrThrow()
        assertTrue(betaReloaded.academicBundle.examRoutines.isEmpty())
        assertTrue(betaReloaded.academicBundle.admitCards.isEmpty())
        assertTrue(betaReloaded.academicBundle.results.isEmpty())
        assertTrue(betaReloaded.academicBundle.admissions.isEmpty())
        val betaRaw = store.readRawSchoolFile(master, beta.schoolId).getOrThrow()
        assertFalse(betaRaw.contains("ALPHA-ADM-01"))
        assertFalse(betaRaw.contains("Tanha Tabassum"))
        assertFalse(betaRaw.contains("ALP-RCPT-101"))

        // Verify PortalViewModel binds Alpha vs Beta cleanly and routes edits only to active school
        val portalVm = PortalViewModel()
        var persistedSchoolId: String? = null
        portalVm.bindToIsolatedSchool(
            workspace = alphaReloaded,
            sessionUser = alphaPorichalok,
            effectiveRole = AppRole.PORICHALOK,
            isBangla = false,
            isDarkTheme = false,
            onPersist = { sid, updatedBundle ->
                persistedSchoolId = sid
                store.saveSchoolAcademicBundle(alphaPorichalok, sid, updatedBundle).getOrThrow()
            }
        )
        assertEquals(1, portalVm.uiState.value.examRoutines.size)
        assertEquals(1, portalVm.uiState.value.admitCards.size)
        assertEquals(1, portalVm.uiState.value.studentResults.size)
        assertEquals(1, portalVm.uiState.value.admissionTrackingRecords.size)

        val newAdmId = portalVm.submitAdmissionApplication(
            studentName = "Sadia Afrin",
            applyingClass = "Class 7",
            groupName = null,
            guardianName = "Rafiq Afrin",
            phone = "01799887766"
        ).getOrThrow()
        assertEquals(alpha.schoolId, persistedSchoolId)
        val alphaAfterAdm = store.loadSchoolWorkspace(alphaPorichalok, alpha.schoolId).getOrThrow()
        assertEquals(2, alphaAfterAdm.academicBundle.admissions.size)
        assertTrue(alphaAfterAdm.academicBundle.admissions.any { it.trackingId == newAdmId })

        // Switch PortalViewModel binding to Beta -> Alpha's admissions/results must NOT leak
        portalVm.bindToIsolatedSchool(
            workspace = betaReloaded,
            sessionUser = betaPorichalok,
            effectiveRole = AppRole.PORICHALOK,
            isBangla = false,
            isDarkTheme = false,
            onPersist = { sid, updatedBundle ->
                store.saveSchoolAcademicBundle(betaPorichalok, sid, updatedBundle).getOrThrow()
            }
        )
        assertTrue(portalVm.uiState.value.examRoutines.isEmpty())
        assertTrue(portalVm.uiState.value.admitCards.isEmpty())
        assertTrue(portalVm.uiState.value.studentResults.isEmpty())
        assertTrue(portalVm.uiState.value.admissionTrackingRecords.isEmpty())
        assertEquals("Beta Crescent School", portalVm.uiState.value.schoolConfig.schoolFullNameEn)
    }

    @Test
    fun `public user school selector lists active schools sanitizes private fields and blocks staff cross-school switching`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        val alpha = store.createSchool(
            session = master,
            schoolName = "Alpha Heritage School",
            schoolCode = "701001",
            address = "Khulna",
            directorName = "Alpha Principal",
            directorUserId = "alpha_head",
            directorPassword = "alphaPass1",
            directorPhone = "01711000011"
        ).getOrThrow()

        val beta = store.createSchool(
            session = master,
            schoolName = "Beta Paused Academy",
            schoolCode = "802002",
            address = "Barishal",
            directorName = "Beta Principal",
            directorUserId = "beta_head",
            directorPassword = "betaPass1",
            directorPhone = "01822000022"
        ).getOrThrow()
        store.setSchoolActive(master, beta.schoolId, false).getOrThrow()

        val alphaPorichalok = store.authenticate("alpha_head", "alphaPass1", AdminPanelTier.PANEL_1_DIRECTOR).getOrThrow()
        store.upsertSchoolTeacher(
            session = alphaPorichalok,
            schoolId = alpha.schoolId,
            existingTeacherId = null,
            name = "Farhana Yasmin",
            teacherUserId = "alpha_secret_t1",
            teacherPassword = "teacherPass1",
            subject = "English",
            phone = "01755667788",
            qualification = "M.A."
        ).getOrThrow()
        store.upsertSchoolStudent(
            session = alphaPorichalok,
            schoolId = alpha.schoolId,
            student = SchoolStudentRecord(
                schoolId = alpha.schoolId,
                name = "Private Student",
                roll = "11",
                className = "Class 8",
                section = "A",
                idCardCode = "ALPHA-11",
                parentPhone = "01911223344",
                guardianName = "Guardian Name",
                bloodGroup = "O+"
            )
        ).getOrThrow()

        val currentAlphaWs = store.loadSchoolWorkspace(alphaPorichalok, alpha.schoolId).getOrThrow()
        val secretBundle = currentAlphaWs.academicBundle.copy(
            portalStudents = listOf(
                StudentDirectoryItem(
                    id = "s_dir_11",
                    studentId = "STU-11",
                    nameBn = "নাদিয়া",
                    nameEn = "Nadia Islam",
                    className = "Class 8",
                    classBn = "অষ্টম শ্রেণি",
                    classEn = "Class 8",
                    section = "A",
                    roll = "11",
                    bloodGroup = "O+",
                    gpa = "5.00",
                    guardianNameBn = "অভিভাবক",
                    guardianNameEn = "Guardian Name",
                    emergencyPhone = "01911223344"
                )
            ),
            examRoutines = listOf(
                ExamRoutineItem(
                    id = "rt_pub_1",
                    examName = "Annual Exam",
                    className = "Class 8",
                    section = "A",
                    subjectBn = "ইংরেজি",
                    subjectEn = "English",
                    dateBn = "১২ ডিসেম্বর",
                    dateEn = "12 Dec 2026",
                    dayBn = "শনিবার",
                    dayEn = "Saturday",
                    startTime = "10:00 AM",
                    endTime = "01:00 PM",
                    roomBn = "কক্ষ ১০১",
                    roomEn = "Room 101"
                )
            ),
            smsWebhookUrl = "https://sms.example.com/hook",
            smsApiKey = "SECRET_SMS_TOKEN_123"
        )
        store.saveSchoolAcademicBundle(alphaPorichalok, alpha.schoolId, secretBundle).getOrThrow()
        store.upsertSchoolNotice(
            alphaPorichalok,
            alpha.schoolId,
            SchoolNoticeRecord(
                schoolId = alpha.schoolId,
                title = "Public Holiday Notice",
                body = "School opens Sunday.",
                category = "General",
                dateLabel = "2026-12-02",
                urgent = false,
                published = true
            )
        ).getOrThrow()
        store.upsertSchoolNotice(
            alphaPorichalok,
            alpha.schoolId,
            SchoolNoticeRecord(
                schoolId = alpha.schoolId,
                title = "Internal Staff Draft",
                body = "Unpublished draft.",
                category = "Admin",
                dateLabel = "2026-12-02",
                urgent = false,
                published = false
            )
        ).getOrThrow()

        // Active school list includes default & Alpha, excludes paused Beta
        val activePublicSchools = store.listActivePublicSchools()
        assertTrue(activePublicSchools.any { it.schoolId == alpha.schoolId })
        assertTrue(activePublicSchools.any { it.schoolId == "sch_mkghs" })
        assertFalse(activePublicSchools.any { it.schoolId == beta.schoolId })

        // Paused school cannot be opened via public loader
        val pausedLoad = store.loadPublicSchoolWorkspace(beta.schoolId)
        assertTrue(pausedLoad.isFailure)
        assertTrue(pausedLoad.exceptionOrNull() is SecurityException)

        // Public workspace loader masks staff login IDs, guardian phones, raw attendance, drafts & SMS secrets
        val publicAlphaWs = store.loadPublicSchoolWorkspace(alpha.schoolId).getOrThrow()
        assertEquals(1, publicAlphaWs.teachers.size)
        assertEquals("Farhana Yasmin", publicAlphaWs.teachers.first().name)
        assertEquals("", publicAlphaWs.teachers.first().userId)
        assertTrue(publicAlphaWs.students.isEmpty())
        assertTrue(publicAlphaWs.attendanceRecords.isEmpty())
        assertTrue(publicAlphaWs.notices.any { it.title == "Public Holiday Notice" })
        assertFalse(publicAlphaWs.notices.any { it.title == "Internal Staff Draft" })
        assertTrue(publicAlphaWs.notices.all { it.published })
        assertEquals("", publicAlphaWs.academicBundle.smsWebhookUrl)
        assertEquals("", publicAlphaWs.academicBundle.smsApiKey)
        assertTrue(publicAlphaWs.academicBundle.attendanceScans.isEmpty())
        assertEquals("", publicAlphaWs.academicBundle.portalStudents.first().emergencyPhone)
        assertEquals(1, publicAlphaWs.academicBundle.examRoutines.size)

        // MultiSchoolViewModel initializes with active public schools & lets users pick and switch schools
        val vm = MultiSchoolViewModel(store)
        assertTrue(vm.uiState.value.canUserSelectSchool)
        assertTrue(vm.uiState.value.publicSchools.any { it.schoolId == alpha.schoolId })
        assertNotNull(vm.uiState.value.activeWorkspace)

        val selectAlpha = vm.selectSchoolAsPublicUser(alpha.schoolId, enterUserDashboard = true)
        assertTrue(selectAlpha.isSuccess)
        assertEquals(alpha.schoolId, vm.uiState.value.selectedSchoolId)
        assertEquals(AppRole.USER, vm.uiState.value.role)
        assertTrue(vm.uiState.value.canUserSelectSchool)

        val switchToDefault = vm.selectSchoolAsPublicUser("sch_mkghs", enterUserDashboard = true)
        assertTrue(switchToDefault.isSuccess)
        assertEquals("sch_mkghs", vm.uiState.value.selectedSchoolId)
        assertEquals(AppRole.USER, vm.uiState.value.role)

        // Signing in as Alpha Porichalok locks the session and blocks public school switching
        vm.signOutRoleSession()
        val authRes = vm.authenticateAdminPanel(AdminPanelTier.PANEL_1_DIRECTOR, "alpha_head", "alphaPass1")
        assertTrue(authRes.isSuccess)
        assertFalse(vm.uiState.value.canUserSelectSchool)
        assertEquals(alpha.schoolId, vm.uiState.value.selectedSchoolId)

        val blockedSwitch = vm.selectSchoolAsPublicUser("sch_mkghs")
        assertTrue(blockedSwitch.isFailure)
        assertTrue(blockedSwitch.exceptionOrNull() is SecurityException)
        assertEquals(alpha.schoolId, vm.uiState.value.selectedSchoolId)
    }

    @Test
    fun `progoti model school resides in separate file with play to class 5 features while mogolbasa file remains unchanged`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        // 1. Both separate school files exist cleanly
        assertTrue(backend.exists("schools/school_sch_mkghs.json"))
        assertTrue(backend.exists("schools/school_sch_progoti.json"))

        // Snapshot Mogolbasa raw file before anything touches Progoti
        val mkghsRawBefore = backend.readText("schools/school_sch_mkghs.json")

        // 2. Public selector lists both Mogolbasa KG School and Progoti Model School
        val publicSchools = store.listActivePublicSchools()
        val mkghsPublic = publicSchools.first { it.schoolId == "sch_mkghs" }
        val progotiPublic = publicSchools.first { it.schoolId == "sch_progoti" }
        assertEquals(ALL_SCHOOL_CLASSES, mkghsPublic.resolvedClasses)
        assertEquals(PRIMARY_KINDERGARTEN_CLASSES, progotiPublic.resolvedClasses)
        assertEquals("schools/school_sch_progoti.json", progotiPublic.dataFileName)

        // 3. Progoti full workspace includes all portal features restricted strictly to Play, KG, Class 1..5
        val progotiWs = store.loadSchoolWorkspace(master, "sch_progoti").getOrThrow()
        assertTrue(progotiWs.teachers.isNotEmpty())
        assertTrue(progotiWs.students.isNotEmpty())
        assertTrue(progotiWs.notices.isNotEmpty())
        assertTrue(progotiWs.academicBundle.examRoutines.isNotEmpty())
        assertTrue(progotiWs.academicBundle.syllabi.isNotEmpty())
        assertTrue(progotiWs.academicBundle.results.isNotEmpty())
        assertTrue(progotiWs.academicBundle.admitCards.isNotEmpty())
        assertTrue(progotiWs.academicBundle.admissions.isNotEmpty())
        assertTrue(progotiWs.academicBundle.fees.isNotEmpty())

        assertTrue(progotiWs.students.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(progotiWs.academicBundle.examRoutines.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(progotiWs.academicBundle.syllabi.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(progotiWs.academicBundle.results.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(progotiWs.academicBundle.admitCards.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(progotiWs.academicBundle.admissions.all { it.applyingClass in PRIMARY_KINDERGARTEN_CLASSES })

        // Verify none of Class 6..Class 10 appear anywhere in Progoti's academic records
        listOf("Class 6", "Class 7", "Class 8", "Class 9", "Class 10").forEach { upperCls ->
            assertFalse(progotiWs.students.any { it.className == upperCls })
            assertFalse(progotiWs.academicBundle.results.any { it.className == upperCls })
        }

        // 4. Reject Class 6..10 writes in Progoti at both FileStore & PortalViewModel levels
        val rejectedStoreStudent = store.upsertSchoolStudent(
            session = master,
            schoolId = "sch_progoti",
            student = SchoolStudentRecord(
                schoolId = "sch_progoti",
                name = "Upper Class Intruder",
                roll = "99",
                className = "Class 6",
                section = "A",
                idCardCode = "PMS-99",
                parentPhone = "01700009999"
            )
        )
        assertTrue(rejectedStoreStudent.isFailure)

        val vm = MultiSchoolViewModel(store)
        val portalVm = PortalViewModel()

        // Bind to Progoti as Master Admin
        portalVm.bindToIsolatedSchool(
            workspace = progotiWs,
            sessionUser = master,
            effectiveRole = AppRole.MASTER_ADMIN,
            isBangla = false,
            isDarkTheme = false,
            onPersist = { sid, bundle ->
                store.saveSchoolAcademicBundle(master, sid, bundle).getOrThrow()
            }
        )
        assertEquals(PRIMARY_KINDERGARTEN_CLASSES, portalVm.uiState.value.schoolConfig.effectiveClasses)
        assertEquals(PRIMARY_KINDERGARTEN_CLASSES, portalVm.uiState.value.schoolConfig.effectiveAdmissionClasses)
        assertFalse(portalVm.uiState.value.schoolConfig.hasClass9Groups)
        assertEquals("Class 5", portalVm.uiState.value.portalClass)
        assertEquals("Class 5", portalVm.uiState.value.feePortalClass)
        assertNull(portalVm.uiState.value.portalGroup)

        // Upper-class CRUD & admission blocked on Progoti
        assertTrue(
            portalVm.upsertExamRoutine(
                ExamRoutineItem(
                    id = "",
                    examName = "Invalid Routine",
                    className = "Class 8",
                    section = "A",
                    subjectBn = "গণিত",
                    subjectEn = "Math",
                    dateBn = "১২ মে",
                    dateEn = "12 May",
                    dayBn = "সোমবার",
                    dayEn = "Monday",
                    startTime = "10:00 AM",
                    endTime = "12:00 PM",
                    roomBn = "১০১",
                    roomEn = "101"
                )
            ).isFailure
        )
        assertTrue(
            portalVm.submitAdmissionApplication(
                studentName = "Invalid Class Student",
                applyingClass = "Class 9",
                groupName = "Science",
                guardianName = "Guardian",
                phone = "01711112222"
            ).isFailure
        )

        // Class 5 admission succeeds in Progoti without altering Mogolbasa file
        val validAdm = portalVm.submitAdmissionApplication(
            studentName = "Nadia Akter",
            applyingClass = "Class 5",
            groupName = null,
            guardianName = "Kamal Mia",
            phone = "01711223344"
        )
        assertTrue(validAdm.isSuccess)
        assertEquals(mkghsRawBefore, backend.readText("schools/school_sch_mkghs.json"))

        // Switching to Mogolbasa KG School restores full Play..Class 10 features unchanged
        vm.selectSchoolAsPublicUser("sch_mkghs", enterUserDashboard = true).getOrThrow()
        val mkghsWs = vm.uiState.value.activeWorkspace!!
        portalVm.bindToIsolatedSchool(
            workspace = mkghsWs,
            sessionUser = null,
            effectiveRole = AppRole.USER,
            isBangla = false,
            isDarkTheme = false,
            onPersist = { _, _ -> }
        )
        assertEquals(ALL_SCHOOL_CLASSES, portalVm.uiState.value.schoolConfig.effectiveClasses)
        assertTrue(portalVm.uiState.value.schoolConfig.hasClass9Groups)
        assertEquals("Class 9", portalVm.uiState.value.portalClass)
    }

    @Test
    fun `upgrading existing mogolbasa installation seeds progoti model school without altering mogolbasa file`() {
        val backend = InMemoryFileBackend()
        // Simulate pre-existing install (creates both, then strip progoti & flag to simulate an older install)
        MultiSchoolFileStore(backend)
        val mkghsOriginalBytes = backend.readText("schools/school_sch_mkghs.json")!!
        val rawIndex = backend.readText("schools_index.json").orEmpty()
        val indexWithoutProgoti = rawIndex.replace(Regex(",\\s*\\{[^\\n]*sch_progoti[^\\n]*\\}"), "")
        backend.writeText("schools_index.json", indexWithoutProgoti)
        backend.delete("schools/school_sch_progoti.json")
        backend.delete("migrations/progoti_model_school_seeded.flag")

        // Re-opening store triggers migration
        val upgradedStore = MultiSchoolFileStore(backend)

        // Mogolbasa file stays byte-for-byte unchanged, while Progoti file is created & listed
        assertEquals(mkghsOriginalBytes, backend.readText("schools/school_sch_mkghs.json"))
        assertTrue(backend.exists("schools/school_sch_progoti.json"))
        assertTrue(upgradedStore.listActivePublicSchools().any { it.schoolId == "sch_progoti" })
        assertTrue(upgradedStore.listActivePublicSchools().any { it.schoolId == "sch_mkghs" })
    }

    @Test
    fun `initial setup maintains 4 isolated files and 4 separate apk targets for miraj hub mogolbasa progoti and medha bikash`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)

        // All 4 core files must exist cleanly
        assertTrue(backend.exists(MultiSchoolFileStore.HUB_FILE_PATH))
        assertTrue(backend.exists("schools/school_sch_mkghs.json"))
        assertTrue(backend.exists("schools/school_sch_progoti.json"))
        assertTrue(backend.exists("schools/school_sch_medha_bikash.json"))

        val mkghsRawSnapshot = backend.readText("schools/school_sch_mkghs.json")!!
        val progotiRawSnapshot = backend.readText("schools/school_sch_progoti.json")!!
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        // Master Admin sees 4 targets (1 hub + 3 schools)
        val targets = store.listAppBuildTargets(master)
        assertEquals(4, targets.size)

        val hubTarget = targets.first { it.kind == AppBuildTargetKind.PLATFORM_HUB }
        val mkghsTarget = targets.first { it.schoolId == "sch_mkghs" }
        val progotiTarget = targets.first { it.schoolId == "sch_progoti" }
        val medhaTarget = targets.first { it.schoolId == "sch_medha_bikash" }

        assertEquals("Miraj Multiple Apps", hubTarget.displayName)
        assertEquals("miraj_multiple_apps.json", hubTarget.dataFileName)
        assertEquals("miraj_multiple_apps_hub.apk", hubTarget.apkFileName)
        assertEquals("com.aistudio.mogolbasaportal.krmqvx", hubTarget.applicationId)

        assertEquals("schools/school_sch_mkghs.json", mkghsTarget.dataFileName)
        assertEquals("mogoal_basha_kg_school.apk", mkghsTarget.apkFileName)
        assertEquals("com.aistudio.mogolbasaportal.krmqvx.sch_mkghs", mkghsTarget.applicationId)

        assertEquals("schools/school_sch_progoti.json", progotiTarget.dataFileName)
        assertEquals("progoti_model_school.apk", progotiTarget.apkFileName)
        assertEquals("com.aistudio.mogolbasaportal.krmqvx.sch_progoti", progotiTarget.applicationId)
        assertEquals("Play – Class 5", progotiTarget.supportedClassesLabel)

        assertEquals("schools/school_sch_medha_bikash.json", medhaTarget.dataFileName)
        assertEquals("medha_bikash_model_school.apk", medhaTarget.apkFileName)
        assertEquals("com.aistudio.mogolbasaportal.krmqvx.sch_medha_bikash", medhaTarget.applicationId)
        assertEquals("Play – Class 5", medhaTarget.supportedClassesLabel)
        assertEquals("483463", medhaTarget.schoolCode)

        val hubJson = store.readRawHubFile(master).getOrThrow()
        assertTrue(hubJson.contains("\"totalFilesCount\": 4"))
        assertTrue(hubJson.contains("\"totalApkTargetsCount\": 4"))
        assertTrue(hubJson.contains("miraj_multiple_apps_hub.apk"))
        assertTrue(hubJson.contains("mogoal_basha_kg_school.apk"))
        assertTrue(hubJson.contains("progoti_model_school.apk"))
        assertTrue(hubJson.contains("medha_bikash_model_school.apk"))

        // Existing Mogolbasa and Progoti files must remain untouched
        assertEquals(mkghsRawSnapshot, backend.readText("schools/school_sch_mkghs.json"))
        assertEquals(progotiRawSnapshot, backend.readText("schools/school_sch_progoti.json"))
    }

    @Test
    fun `medha bikash model school has dedicated file with notice details and play to class 5 features while existing schools stay unchanged`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        val mkghsBefore = backend.readText("schools/school_sch_mkghs.json")!!
        val progotiBefore = backend.readText("schools/school_sch_progoti.json")!!

        val medhaWs = store.loadSchoolWorkspace(master, "sch_medha_bikash").getOrThrow()
        assertEquals("483463", medhaWs.school.schoolCode)
        assertEquals("01727-815188", medhaWs.school.directorPhone)
        assertEquals(PRIMARY_KINDERGARTEN_CLASSES, medhaWs.school.resolvedClasses)
        assertEquals("schools/school_sch_medha_bikash.json", medhaWs.school.dataFileName)

        val rawMedha = store.readRawSchoolFile(master, "sch_medha_bikash").getOrThrow()
        assertTrue(rawMedha.contains("মেধা বিকাশ মডেল স্কুল"))
        assertTrue(rawMedha.contains("সত্য ন্যায় শিক্ষা"))
        assertTrue(rawMedha.contains("00707021523"))
        assertTrue(rawMedha.contains("483463"))
        assertTrue(rawMedha.contains("2023"))
        assertTrue(rawMedha.contains("01727-815188"))
        assertTrue(rawMedha.contains("bkabd.com"))
        assertTrue(rawMedha.contains("১৫/১২/২০২৬"))
        assertTrue(rawMedha.contains("স্পোকেন ইংলিশ শিক্ষা"))
        assertTrue(rawMedha.contains("আরবি শিক্ষা"))
        assertTrue(rawMedha.contains("বিশাল খেলার মাঠ"))

        // Strictly Play..Class 5 inside Medha Bikash
        assertTrue(medhaWs.students.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(medhaWs.academicBundle.examRoutines.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(medhaWs.academicBundle.syllabi.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(medhaWs.academicBundle.admitCards.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })
        assertTrue(medhaWs.academicBundle.results.all { it.className in PRIMARY_KINDERGARTEN_CLASSES })

        // Verify upgrade migration adds sch_medha_bikash without touching mkghs or progoti
        val rawIndex = backend.readText("schools_index.json").orEmpty()
        val indexWithoutMedha = rawIndex.replace(Regex(",\\s*\\{[^\\n]*sch_medha_bikash[^\\n]*\\}"), "")
        backend.writeText("schools_index.json", indexWithoutMedha)
        backend.delete("schools/school_sch_medha_bikash.json")
        backend.delete("migrations/medha_bikash_model_school_seeded.flag")

        val upgradedStore = MultiSchoolFileStore(backend)
        assertEquals(mkghsBefore, backend.readText("schools/school_sch_mkghs.json"))
        assertEquals(progotiBefore, backend.readText("schools/school_sch_progoti.json"))
        assertTrue(backend.exists("schools/school_sch_medha_bikash.json"))
        assertTrue(upgradedStore.listActivePublicSchools().any { it.schoolId == "sch_medha_bikash" })
    }

    @Test
    fun `adding and deleting schools dynamically scales files and apk targets 1-for-1 and enforces staff isolation`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val vm = MultiSchoolViewModel(store)

        vm.authenticateAdminPanel(AdminPanelTier.MASTER_ADMIN, "mirajcse24-25", "56832006").getOrThrow()
        assertEquals(4, vm.uiState.value.apkTargets.size)

        // Add school #4 -> total becomes 5 files & 5 APK targets
        vm.createSchool(
            schoolName = "Alpha Ideal School",
            schoolCode = "606001",
            address = "Rangpur",
            directorName = "Alpha Head",
            directorUserId = "alpha_head_id",
            directorPassword = "passAlpha1",
            directorPhone = "01710000001",
            supportedClasses = PRIMARY_KINDERGARTEN_CLASSES
        )
        assertEquals(5, vm.uiState.value.apkTargets.size)
        val alphaTarget = vm.uiState.value.apkTargets.first { it.displayName == "Alpha Ideal School" }
        assertEquals("alpha_ideal_school.apk", alphaTarget.apkFileName)
        assertEquals("Play – Class 5", alphaTarget.supportedClassesLabel)
        assertTrue(backend.exists(alphaTarget.dataFileName))

        // Add school #5 -> total becomes 6 files & 6 APK targets
        vm.createSchool(
            schoolName = "Beacon Academy",
            schoolCode = "707002",
            address = "Kurigram",
            directorName = "Beacon Head",
            directorUserId = "beacon_head_id",
            directorPassword = "passBeacon1"
        )
        assertEquals(6, vm.uiState.value.apkTargets.size)
        val beaconTarget = vm.uiState.value.apkTargets.first { it.displayName == "Beacon Academy" }
        assertEquals("beacon_academy.apk", beaconTarget.apkFileName)

        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()
        val hubJson6 = store.readRawHubFile(master).getOrThrow()
        assertTrue(hubJson6.contains("\"totalFilesCount\": 6"))
        assertTrue(hubJson6.contains("\"totalApkTargetsCount\": 6"))
        assertTrue(hubJson6.contains("alpha_ideal_school.apk"))
        assertTrue(hubJson6.contains("beacon_academy.apk"))

        // Export standalone APK build config for Alpha Ideal School & Progoti
        val (alphaGradleName, alphaGradleContent) = vm.buildTargetGradleConfigExport(alphaTarget)!!
        assertEquals("alpha_ideal_school_standalone_build.gradle.kts", alphaGradleName)
        assertTrue(alphaGradleContent.contains("applicationId = \"${alphaTarget.applicationId}\""))
        assertTrue(alphaGradleContent.contains(alphaTarget.dataFileName))
        assertTrue(alphaGradleContent.contains("LOCKED_SCHOOL_ID"))

        val (hubExportName, hubExportJson) = vm.buildTargetFileExport(
            vm.uiState.value.apkTargets.first { it.kind == AppBuildTargetKind.PLATFORM_HUB }
        )!!
        assertEquals("miraj_multiple_apps.json", hubExportName)
        assertTrue(hubExportJson.contains("Miraj Multiple Apps"))

        // Porichalok only sees their own 1 school target and cannot read the hub file
        val alphaDir = store.authenticate("alpha_head_id", "passAlpha1", AdminPanelTier.PANEL_1_DIRECTOR).getOrThrow()
        assertEquals(1, store.listAppBuildTargets(alphaDir).size)
        assertEquals(alphaTarget.schoolId, store.listAppBuildTargets(alphaDir).first().schoolId)
        assertTrue(store.readRawHubFile(alphaDir).isFailure)

        // Deleting Beacon Academy drops back to 5 files & 5 targets and cleans backend file
        val beaconRecord = vm.uiState.value.schools.first { it.schoolId == beaconTarget.schoolId }
        vm.deleteSchool(beaconRecord)
        assertEquals(5, vm.uiState.value.apkTargets.size)
        assertFalse(backend.exists(beaconTarget.dataFileName))

        // Shortcut launch locks to launched school for public/user mode
        vm.signOutRoleSession()
        vm.applyLaunchedSchoolIntent("sch_medha_bikash", singleSchoolLock = true)
        assertEquals("sch_medha_bikash", vm.uiState.value.selectedSchoolId)
        assertEquals("sch_medha_bikash", vm.uiState.value.lockedShortcutSchoolId)
    }

    @Test
    fun `every seeded school has its own dedicated campus banner and school logo mapped to distinct drawables`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        val schools = store.listActivePublicSchools().associateBy { it.schoolId }
        val mkghs = schools.getValue("sch_mkghs")
        val progoti = schools.getValue("sch_progoti")
        val medha = schools.getValue("sch_medha_bikash")

        // Distinct bundled URIs across all 3 seeded schools
        assertEquals(SchoolVisualResources.URI_MOGOLBASA_LOGO, mkghs.logoUri)
        assertEquals(SchoolVisualResources.URI_MOGOLBASA_BANNER, mkghs.bannerUri)
        assertEquals(SchoolVisualResources.URI_PROGOTI_LOGO, progoti.logoUri)
        assertEquals(SchoolVisualResources.URI_PROGOTI_BANNER, progoti.bannerUri)
        assertEquals(SchoolVisualResources.URI_MEDHA_BIKASH_LOGO, medha.logoUri)
        assertEquals(SchoolVisualResources.URI_MEDHA_BIKASH_BANNER, medha.bannerUri)

        assertEquals(3, setOf(mkghs.logoUri, progoti.logoUri, medha.logoUri).size)
        assertEquals(3, setOf(mkghs.bannerUri, progoti.bannerUri, medha.bannerUri).size)

        // Distinct Android drawable resource IDs mapped to the exact official logos & banners
        assertEquals(R.drawable.img_mogolbasa_official_logo, SchoolVisualResources.resolveDrawableResId(mkghs.logoUri))
        assertEquals(R.drawable.img_progoti_official_logo, SchoolVisualResources.resolveDrawableResId(progoti.logoUri))
        assertEquals(R.drawable.img_medha_bikash_official_logo, SchoolVisualResources.resolveDrawableResId(medha.logoUri))
        assertEquals(R.drawable.img_mogolbasa_official_banner, SchoolVisualResources.resolveDrawableResId(mkghs.bannerUri))
        assertEquals(R.drawable.img_progoti_official_banner, SchoolVisualResources.resolveDrawableResId(progoti.bannerUri))
        assertEquals(R.drawable.img_medha_bikash_official_banner, SchoolVisualResources.resolveDrawableResId(medha.bannerUri))
        assertEquals(R.drawable.img_mogolbasa_official_logo, SchoolVisualResources.defaultLogoResForSchool("sch_mkghs"))
        assertEquals(R.drawable.img_progoti_official_logo, SchoolVisualResources.defaultLogoResForSchool("sch_progoti"))
        assertEquals(R.drawable.img_medha_bikash_official_logo, SchoolVisualResources.defaultLogoResForSchool("sch_medha_bikash"))
        assertEquals(R.drawable.img_mogolbasa_official_banner, SchoolVisualResources.defaultBannerResForSchool("sch_mkghs"))
        assertEquals(R.drawable.img_progoti_official_banner, SchoolVisualResources.defaultBannerResForSchool("sch_progoti"))
        assertEquals(R.drawable.img_medha_bikash_official_banner, SchoolVisualResources.defaultBannerResForSchool("sch_medha_bikash"))
        val logoResIds = listOf(mkghs.logoUri, progoti.logoUri, medha.logoUri)
            .mapNotNull { SchoolVisualResources.resolveDrawableResId(it) }
        val bannerResIds = listOf(mkghs.bannerUri, progoti.bannerUri, medha.bannerUri)
            .mapNotNull { SchoolVisualResources.resolveDrawableResId(it) }
        assertEquals(3, logoResIds.distinct().size)
        assertEquals(3, bannerResIds.distinct().size)

        // AppBuildTarget APK entries carry each school's own logo & banner and hub's Miraj logo
        assertEquals(R.drawable.img_miraj_hub_logo, SchoolVisualResources.resolveDrawableResId(SchoolVisualResources.URI_MIRAJ_HUB_LOGO))
        val targets = store.listAppBuildTargets(master).associateBy { it.schoolId }
        assertEquals(SchoolVisualResources.URI_MIRAJ_HUB_LOGO, targets.getValue("").logoUri)
        assertEquals(mkghs.logoUri, targets.getValue("sch_mkghs").logoUri)
        assertEquals(progoti.logoUri, targets.getValue("sch_progoti").logoUri)
        assertEquals(medha.logoUri, targets.getValue("sch_medha_bikash").logoUri)
        assertEquals(progoti.bannerUri, targets.getValue("sch_progoti").bannerUri)
        assertEquals(medha.bannerUri, targets.getValue("sch_medha_bikash").bannerUri)

        // Isolated academic bundles match their school's banner and logo while MKGHS credentials stay preserved
        val mkghsWs = store.loadSchoolWorkspace(master, "sch_mkghs").getOrThrow()
        val progotiWs = store.loadSchoolWorkspace(master, "sch_progoti").getOrThrow()
        val medhaWs = store.loadSchoolWorkspace(master, "sch_medha_bikash").getOrThrow()
        assertEquals(SchoolVisualResources.URI_PROGOTI_BANNER, progotiWs.academicBundle.heroBannerUri)
        assertEquals(SchoolVisualResources.URI_PROGOTI_LOGO, progotiWs.academicBundle.schoolConfig?.customLogoUri)
        assertEquals(SchoolVisualResources.URI_MEDHA_BIKASH_BANNER, medhaWs.academicBundle.heroBannerUri)
        assertEquals(SchoolVisualResources.URI_MEDHA_BIKASH_LOGO, medhaWs.academicBundle.schoolConfig?.customLogoUri)
        assertEquals("porichalok2000", mkghsWs.school.directorUserId)
    }

    @Test
    fun `creating and updating a school persists custom banner and logo across records bundles and apk targets`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val vm = MultiSchoolViewModel(store)

        vm.authenticateAdminPanel(AdminPanelTier.MASTER_ADMIN, "mirajcse24-25", "56832006").getOrThrow()
        val mkghsSnapshotBefore = backend.readText("schools/school_sch_mkghs.json")

        val customLogo = "content://media/picker/custom_sunrise_logo.png"
        val customBanner = "content://media/picker/custom_sunrise_banner.jpg"
        vm.createSchool(
            schoolName = "Sunrise Ideal School",
            schoolCode = "812345",
            address = "Kurigram",
            directorName = "Sunrise Head",
            directorUserId = "sunrise_dir",
            directorPassword = "passSunrise1",
            directorPhone = "01711112222",
            supportedClasses = PRIMARY_KINDERGARTEN_CLASSES,
            logoUri = customLogo,
            bannerUri = customBanner
        )

        val created = vm.uiState.value.schools.first { it.schoolName == "Sunrise Ideal School" }
        assertEquals(customLogo, created.logoUri)
        assertEquals(customBanner, created.bannerUri)

        val createdTarget = vm.uiState.value.apkTargets.first { it.schoolId == created.schoolId }
        assertEquals(customLogo, createdTarget.logoUri)
        assertEquals(customBanner, createdTarget.bannerUri)

        val (_, gradleExport) = vm.buildTargetGradleConfigExport(createdTarget)!!
        assertTrue(gradleExport.contains("SCHOOL_LOGO_ASSET"))
        assertTrue(gradleExport.contains(customLogo))
        assertTrue(gradleExport.contains("SCHOOL_BANNER_ASSET"))
        assertTrue(gradleExport.contains(customBanner))

        // Updating banner/logo via bundle save syncs back to SchoolRecord & AppBuildTarget
        val updatedBanner = SchoolVisualResources.URI_PROGOTI_BANNER
        val updatedLogo = SchoolVisualResources.URI_MEDHA_BIKASH_LOGO
        val activeBundle = vm.uiState.value.activeWorkspace!!.academicBundle
        val updatedConfig = activeBundle.schoolConfig?.copy(customLogoUri = updatedLogo)
        vm.persistActiveSchoolAcademicBundle(
            created.schoolId,
            activeBundle.copy(
                heroBannerUri = updatedBanner,
                schoolConfig = updatedConfig
            )
        )

        val refreshedSchool = vm.uiState.value.schools.first { it.schoolId == created.schoolId }
        val refreshedTarget = vm.uiState.value.apkTargets.first { it.schoolId == created.schoolId }
        assertEquals(updatedLogo, refreshedSchool.logoUri)
        assertEquals(updatedBanner, refreshedSchool.bannerUri)
        assertEquals(updatedLogo, refreshedTarget.logoUri)
        assertEquals(updatedBanner, refreshedTarget.bannerUri)

        // Porichalok of Sunrise Ideal School can update their own school's banner/logo,
        // but cannot touch MKGHS's bundle (cross-school isolation enforced)
        val dirSession = store.authenticate("sunrise_dir", "passSunrise1", AdminPanelTier.PANEL_1_DIRECTOR).getOrThrow()
        val dirBundle = store.loadSchoolWorkspace(dirSession, created.schoolId).getOrThrow().academicBundle
        val dirUpdated = store.saveSchoolAcademicBundle(
            dirSession,
            created.schoolId,
            dirBundle.copy(
                heroBannerUri = "content://media/picker/dir_banner.jpg",
                schoolConfig = dirBundle.schoolConfig?.copy(customLogoUri = "content://media/picker/dir_logo.png")
            )
        )
        assertTrue(dirUpdated.isSuccess)
        assertEquals("content://media/picker/dir_banner.jpg", dirUpdated.getOrThrow().school.bannerUri)
        assertEquals("content://media/picker/dir_logo.png", dirUpdated.getOrThrow().school.logoUri)

        assertTrue(store.saveSchoolAcademicBundle(dirSession, "sch_mkghs", dirBundle).isFailure)

        // MKGHS remains untouched
        assertEquals(mkghsSnapshotBefore, backend.readText("schools/school_sch_mkghs.json"))
    }

    @Test
    fun `mogoal basha kg school is always present active and listed prominently even after partial index upgrade`() {
        val backend = InMemoryFileBackend()
        val store = MultiSchoolFileStore(backend)
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        // Both public user list and master admin list include Mogoal Basha K.G School first
        val publicIds = store.listActivePublicSchools().map { it.schoolId }
        val masterIds = store.listVisibleSchools(master).map { it.schoolId }
        assertEquals(listOf("sch_mkghs", "sch_progoti", "sch_medha_bikash"), publicIds)
        assertEquals(listOf("sch_mkghs", "sch_progoti", "sch_medha_bikash"), masterIds)
        val mkghs = store.listActivePublicSchools().first()
        assertTrue(mkghs.schoolName.contains("Mogoal Basha K.G School"))
        assertTrue(mkghs.schoolName.contains("মোগলবাসা কিন্ডার গার্টেন স্কুল"))

        // Simulate a legacy/damaged index where sch_mkghs was missing and verification flag absent
        val rawIndex = backend.readText("schools_index.json").orEmpty()
        val damagedIndex = rawIndex.replace(Regex("\\{[^\\n]*sch_mkghs[^\\n]*\\},?\\s*"), "")
        backend.writeText("schools_index.json", damagedIndex)
        backend.delete("migrations/mogolbasa_kg_verified_v2.flag")

        val recoveredStore = MultiSchoolFileStore(backend)
        val recoveredPublic = recoveredStore.listActivePublicSchools()
        assertTrue(recoveredPublic.any { it.schoolId == "sch_mkghs" && it.isActive })
        assertEquals("sch_mkghs", recoveredPublic.first().schoolId)
        assertTrue(recoveredStore.authenticate("porichalok2000", "56832006", AdminPanelTier.PANEL_1_DIRECTOR).isSuccess)
    }

    @Test
    fun `firestore payload codec round trips complex school json and bangla text into native maps and lists`() {
        val memory = InMemoryFileBackend()
        val store = MultiSchoolFileStore(memory)
        val master = store.authenticate("mirajcse24-25", "56832006", AdminPanelTier.MASTER_ADMIN).getOrThrow()

        // Verify path -> docId mapping produces Firestore-safe IDs
        val (idxDocId, idxType) = com.example.data.FirestorePayloadCodec.pathToDocIdAndType("schools_index.json")
        assertEquals("schools_index", idxDocId)
        assertEquals("schools_index", idxType)

        val (hubDocId, hubType) = com.example.data.FirestorePayloadCodec.pathToDocIdAndType(MultiSchoolFileStore.HUB_FILE_PATH)
        assertEquals("hub_manifest", hubDocId)
        assertEquals("hub_manifest", hubType)

        val (medhaDocId, medhaType) = com.example.data.FirestorePayloadCodec.pathToDocIdAndType("schools/school_sch_medha_bikash.json")
        assertEquals("school_sch_medha_bikash", medhaDocId)
        assertEquals("school_workspace", medhaType)
        assertTrue(Regex("^[a-zA-Z0-9_\\-]+$").matches(medhaDocId))

        // Encode all InMemoryFileBackend files through FirestorePayloadCodec and decode into a clean backend
        val roundTrippedBackend = InMemoryFileBackend()
        memory.allPaths().forEach { path ->
            val raw = memory.readText(path)!!
            val (_, docType) = com.example.data.FirestorePayloadCodec.pathToDocIdAndType(path)
            val payloadMap = com.example.data.FirestorePayloadCodec.encodeToFirestorePayload(docType, raw)
            assertFalse("Firestore payload map must not contain raw JSON blobs", payloadMap.containsKey("rawJson"))
            val decoded = com.example.data.FirestorePayloadCodec.decodeFromFirestorePayload(docType, payloadMap)
            roundTrippedBackend.writeText(path, decoded)
        }

        val restoredStore = MultiSchoolFileStore(roundTrippedBackend, autoInitialize = false)
        val restoredSchools = restoredStore.listActivePublicSchools()
        assertEquals(3, restoredSchools.size)
        val restoredMedha = restoredStore.loadSchoolWorkspace(master, "sch_medha_bikash").getOrThrow()
        assertTrue(restoredMedha.school.schoolName.contains("মেধা বিকাশ মডেল স্কুল"))
        assertEquals("483463", restoredMedha.school.schoolCode)
        assertTrue(restoredMedha.academicBundle.results.isNotEmpty())
        assertTrue(restoredStore.authenticate("porichalok2000", "56832006", AdminPanelTier.PANEL_1_DIRECTOR).isSuccess)
    }
}

