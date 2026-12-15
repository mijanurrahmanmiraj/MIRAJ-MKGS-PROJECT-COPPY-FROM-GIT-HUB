package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ALL_SCHOOL_CLASSES
import com.example.model.AcademicEventItem
import com.example.model.AdminPanelTier
import com.example.model.AdmissionTrackingRecord
import com.example.model.AdmitCardItem
import com.example.model.AppBuildTarget
import com.example.model.AppBuildTargetKind
import com.example.model.AppRole
import com.example.model.AttendanceScanRecord
import com.example.model.ExamRoutineItem
import com.example.model.FeePaymentReceipt
import com.example.model.FeeRecordItem
import com.example.model.LocalCredentialRecord
import com.example.model.MobilePaymentMethod
import com.example.model.MultiSchoolUser
import com.example.model.NoticeItem
import com.example.model.PRIMARY_KINDERGARTEN_CLASSES
import com.example.model.QrAttendanceStatus
import com.example.model.SchoolAcademicBundle
import com.example.model.SchoolAttendanceRecord
import com.example.model.SchoolFeeCatalogItem
import com.example.model.SchoolFileSummary
import com.example.util.SchoolVisualResources
import com.example.model.SchoolNoticeRecord
import com.example.model.SchoolProfileConfig
import com.example.model.SchoolRecord
import com.example.model.SchoolStudentRecord
import com.example.model.SchoolTeacherRecord
import com.example.model.SchoolWorkspaceData
import com.example.model.StudentDirectoryItem
import com.example.model.StudentResultItem
import com.example.model.SubjectMark
import com.example.model.SyllabusItem
import com.example.model.TeacherItem
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import java.util.UUID

interface FileStorageBackend {
    fun readText(relativePath: String): String?
    fun writeText(relativePath: String, content: String)
    fun delete(relativePath: String): Boolean
    fun exists(relativePath: String): Boolean
    fun fileSize(relativePath: String): Long
}

class InMemoryFileBackend : FileStorageBackend {
    private val files = linkedMapOf<String, String>()

    override fun readText(relativePath: String): String? = files[relativePath.trimStart('/')]

    override fun writeText(relativePath: String, content: String) {
        files[relativePath.trimStart('/')] = content
    }

    override fun delete(relativePath: String): Boolean = files.remove(relativePath.trimStart('/')) != null

    override fun exists(relativePath: String): Boolean = files.containsKey(relativePath.trimStart('/'))

    override fun fileSize(relativePath: String): Long =
        files[relativePath.trimStart('/')]?.toByteArray(Charsets.UTF_8)?.size?.toLong() ?: 0L

    fun allPaths(): Set<String> = files.keys.toSet()
}

private data class SchoolsIndexDocument(
    val schools: List<SchoolRecord>,
    val credentials: List<LocalCredentialRecord>
)

/**
 * Isolated per-school Firebase cloud storage engine.
 * - Platform directory & hashed credential index: `schools_index`
 * - Separate isolated data document per school: `school_<schoolId>`
 * Persists directly to Cloud Firestore (`users/{uid}/workspace_docs`) with real-time snapshot sync.
 */
class MultiSchoolFileStore(
    private val backend: FileStorageBackend,
    autoInitialize: Boolean = backend !is FirestoreFileBackend
) {
    constructor(db: FirebaseFirestore, userId: String) : this(
        backend = FirestoreFileBackend(db = db, userId = userId),
        autoInitialize = false
    )

    constructor(context: Context, userId: String) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        userId = userId
    )

    private val lock = Any()

    val isCloudBacked: Boolean get() = backend is FirestoreFileBackend

    val cloudSyncRevision: Flow<Long>
        get() = (backend as? FirestoreFileBackend)?.cloudRevision ?: emptyFlow()

    val cloudSyncError: StateFlow<String?>
        get() = (backend as? FirestoreFileBackend)?.syncError ?: MutableStateFlow(null)

    init {
        if (autoInitialize) {
            synchronized(lock) {
                ensureInitialized()
            }
        }
    }

    suspend fun hydrateFromCloud(): Result<Unit> {
        val firestoreBackend = backend as? FirestoreFileBackend ?: return Result.success(Unit)
        return firestoreBackend.hydrate {
            synchronized(lock) {
                ensureInitialized()
            }
        }
    }

    fun isCloudSyncAttached(): Boolean =
        (backend as? FirestoreFileBackend)?.isSyncAttached() == true

    fun pauseCloudSync() {
        (backend as? FirestoreFileBackend)?.pauseSync()
    }

    fun clearCloudSyncError() {
        (backend as? FirestoreFileBackend)?.clearSyncError()
    }

    fun close() {
        (backend as? FirestoreFileBackend)?.close()
    }

    private fun schoolFilePath(schoolId: String): String = "schools/school_${schoolId}.json"

    private fun cleanDocId(raw: String, prefix: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(96)
        return if (cleaned.isNotBlank()) cleaned else "${prefix}_${UUID.randomUUID().toString().take(10)}"
    }

    private fun ensureInitialized() {
        if (!backend.exists(INDEX_PATH)) {
            seedDefaultMkghsInstallation()
        }
        ensureMogolbasaKgSchoolSeeded()
        ensureProgotiModelSchoolSeeded()
        ensureMedhaBikashModelSchoolSeeded()
        ensurePerSchoolVisualBrandingSynced()
        syncHubFileInternal()
    }

    private fun seedDefaultMkghsInstallation() {

        val now = System.currentTimeMillis()
        val defaultSchoolId = MKGHS_SCHOOL_ID
        val defaultSchoolFile = schoolFilePath(defaultSchoolId)
        val defaultSchool = SchoolRecord(
            schoolId = defaultSchoolId,
            schoolName = MKGHS_DISPLAY_NAME,
            schoolCode = "122456",
            address = "Kurigram Sadar, Kurigram",
            directorUid = "dir_porichalok2000",
            directorUserId = "porichalok2000",
            directorName = "Md. Alam Mia",
            directorPhone = "+880 1711-112233",
            dataFileName = defaultSchoolFile,
            isActive = true,
            createdBy = "MASTER_ADMIN",
            createdAtMillis = now,
            logoUri = SchoolVisualResources.URI_MOGOLBASA_LOGO,
            bannerUri = SchoolVisualResources.URI_MOGOLBASA_BANNER
        )

        val defaultTeachers = listOf(
            SchoolTeacherRecord(
                id = "tch_mkghs_1",
                schoolId = defaultSchoolId,
                userId = "teacher2000",
                name = "Md. Rafiqul Islam",
                emailOrPhone = "+880 1713-556677",
                subject = "Higher Mathematics",
                phone = "+880 1713-556677",
                qualification = "M.Sc in Math",
                panelNumber = 1,
                hasLoginCredential = true,
                isActive = true,
                createdBy = "porichalok2000"
            )
        )

        val defaultStudents = listOf(
            SchoolStudentRecord(
                id = "stu_mkghs_104",
                schoolId = defaultSchoolId,
                name = "Tahmidur Rahman",
                roll = "104",
                className = "Class 10",
                section = "A",
                idCardCode = "MKGS-2026-104",
                parentPhone = "01712448890",
                guardianName = "Md. Ashrafur Rahman",
                bloodGroup = "A+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_mkghs_101",
                schoolId = defaultSchoolId,
                name = "Nusrat Jahan Mim",
                roll = "101",
                className = "Class 10",
                section = "A",
                idCardCode = "MKGS-2026-101",
                parentPhone = "01711889900",
                guardianName = "Md. Habibur Rahman",
                bloodGroup = "O+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_mkghs_205",
                schoolId = defaultSchoolId,
                name = "Sadman Sakib",
                roll = "205",
                className = "Class 9",
                section = "A",
                idCardCode = "MKGS-2026-205",
                parentPhone = "01811223344",
                guardianName = "Md. Kamrul Islam",
                bloodGroup = "B+",
                isActive = true
            )
        )

        val defaultNotices = listOf(
            SchoolNoticeRecord(
                id = "nt_mkghs_welcome",
                schoolId = defaultSchoolId,
                title = "Isolated School Workspace Ready",
                body = "All teachers, students, attendance records, and SIM SMS logs for this school are stored in its own dedicated file.",
                category = "General",
                dateLabel = "2026-12-01",
                urgent = false,
                published = true
            )
        )

        val seededCredentials = listOf(
            // Precomputed PBKDF2-HMAC-SHA256 salted hashes; zero plaintext passwords in source code.
            LocalCredentialRecord(
                userId = "MASTER-ADMIN",
                saltHex = "faf4e6bba9e3939f5173e3ef7e5c86d4",
                passwordHashHex = "06dc2f5696889a5bb2b5c1851fec7534e1ac08d7f9e8de75ae1050f837441bbe",
                displayName = "Mijanur Rahman (Master Admin)",
                role = AppRole.MASTER_ADMIN,
                schoolId = "ALL",
                schoolName = "All Schools (Platform)",
                phoneOrEmail = "+880 1711-002233",
                isActive = true,
                isMasterBuiltin = true
            ),
            LocalCredentialRecord(
                userId = "porichalok2000",
                saltHex = "d92015f741686a4f39711ce0f8211b96",
                passwordHashHex = "55190203f5f49bda3e57bb185031572cb1cce4538425ddbe1801f097b14a4c1a",
                displayName = "Md. Alam Mia (Porichalok)",
                role = AppRole.PORICHALOK,
                schoolId = defaultSchoolId,
                schoolName = defaultSchool.schoolName,
                phoneOrEmail = "+880 1711-112233",
                isActive = true
            ),
            LocalCredentialRecord(
                userId = "teacher2000",
                saltHex = "e2818c7d0214cef9acedd350184f5118",
                passwordHashHex = "9c1e7c7072be801f24f833b56736ba311cc4330eef667b5af5024a86c3656112",
                displayName = "Md. Rafiqul Islam",
                role = AppRole.TEACHER_ADMIN,
                schoolId = defaultSchoolId,
                schoolName = defaultSchool.schoolName,
                phoneOrEmail = "+880 1713-556677",
                isActive = true
            )
        )

        writeSchoolWorkspaceInternal(
            SchoolWorkspaceData(
                school = defaultSchool,
                teachers = defaultTeachers,
                students = defaultStudents,
                attendanceRecords = emptyList(),
                notices = defaultNotices,
                academicBundle = buildSeededMkghsBundle(defaultSchool)
            )
        )
        writeIndexInternal(SchoolsIndexDocument(listOf(defaultSchool), seededCredentials))
        backend.writeText(MOGOLBASA_VERIFIED_FLAG, "verified")
    }

    private fun ensureMogolbasaKgSchoolSeeded() {
        val raw = backend.readText(INDEX_PATH) ?: return
        val root = SimpleJson.parseObject(raw)
        val existingSchools = (root["schools"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            parseSchoolRecord(obj)
        }
        val existingCreds = (root["credentials"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            LocalCredentialRecord(
                userId = obj.str("userId"),
                saltHex = obj.str("saltHex"),
                passwordHashHex = obj.str("passwordHashHex"),
                displayName = obj.str("displayName"),
                role = AppRole.fromWire(obj.str("role")),
                schoolId = obj.str("schoolId"),
                schoolName = obj.str("schoolName"),
                phoneOrEmail = obj.str("phoneOrEmail"),
                isActive = obj.bool("isActive", true),
                isMasterBuiltin = obj.bool("isMasterBuiltin", false)
            )
        }

        val existingMkghs = existingSchools.firstOrNull { it.schoolId == MKGHS_SCHOOL_ID }
        val mkghsFileExists = backend.exists(schoolFilePath(MKGHS_SCHOOL_ID))
        if (backend.exists(MOGOLBASA_VERIFIED_FLAG) && existingMkghs != null && existingMkghs.isActive && mkghsFileExists) {
            return
        }

        val now = System.currentTimeMillis()
        val baseSchool = existingMkghs ?: SchoolRecord(
            schoolId = MKGHS_SCHOOL_ID,
            schoolName = MKGHS_DISPLAY_NAME,
            schoolCode = "122456",
            address = "Kurigram Sadar, Kurigram",
            directorUid = "dir_porichalok2000",
            directorUserId = "porichalok2000",
            directorName = "Md. Alam Mia",
            directorPhone = "+880 1711-112233",
            dataFileName = schoolFilePath(MKGHS_SCHOOL_ID),
            isActive = true,
            createdBy = "MASTER_ADMIN",
            createdAtMillis = now,
            logoUri = SchoolVisualResources.URI_MOGOLBASA_LOGO,
            bannerUri = SchoolVisualResources.URI_MOGOLBASA_BANNER
        )
        val upgradedName = if (
            baseSchool.schoolName.isBlank() ||
            baseSchool.schoolName.equals("Mogolbasa Kindergarten & High School", ignoreCase = true)
        ) {
            MKGHS_DISPLAY_NAME
        } else {
            baseSchool.schoolName
        }
        val ensuredSchool = baseSchool.copy(
            schoolName = upgradedName,
            isActive = true,
            logoUri = baseSchool.logoUri.ifBlank { SchoolVisualResources.URI_MOGOLBASA_LOGO },
            bannerUri = baseSchool.bannerUri.ifBlank { SchoolVisualResources.URI_MOGOLBASA_BANNER }
        )

        var workspaceWritten = false
        if (!mkghsFileExists) {
            val defaultTeachers = listOf(
                SchoolTeacherRecord(
                    id = "tch_mkghs_1",
                    schoolId = MKGHS_SCHOOL_ID,
                    userId = "teacher2000",
                    name = "Md. Rafiqul Islam",
                    emailOrPhone = "+880 1713-556677",
                    subject = "Higher Mathematics",
                    phone = "+880 1713-556677",
                    qualification = "M.Sc in Math",
                    panelNumber = 1,
                    hasLoginCredential = true,
                    isActive = true,
                    createdBy = "porichalok2000"
                )
            )
            val defaultStudents = listOf(
                SchoolStudentRecord(
                    id = "stu_mkghs_104",
                    schoolId = MKGHS_SCHOOL_ID,
                    name = "Tahmidur Rahman",
                    roll = "104",
                    className = "Class 10",
                    section = "A",
                    idCardCode = "MKGS-2026-104",
                    parentPhone = "01712448890",
                    guardianName = "Md. Ashrafur Rahman",
                    bloodGroup = "A+",
                    isActive = true
                ),
                SchoolStudentRecord(
                    id = "stu_mkghs_101",
                    schoolId = MKGHS_SCHOOL_ID,
                    name = "Nusrat Jahan Mim",
                    roll = "101",
                    className = "Class 10",
                    section = "A",
                    idCardCode = "MKGS-2026-101",
                    parentPhone = "01711889900",
                    guardianName = "Md. Habibur Rahman",
                    bloodGroup = "O+",
                    isActive = true
                ),
                SchoolStudentRecord(
                    id = "stu_mkghs_205",
                    schoolId = MKGHS_SCHOOL_ID,
                    name = "Sadman Sakib",
                    roll = "205",
                    className = "Class 9",
                    section = "A",
                    idCardCode = "MKGS-2026-205",
                    parentPhone = "01811223344",
                    guardianName = "Md. Kamrul Islam",
                    bloodGroup = "B+",
                    isActive = true
                )
            )
            val defaultNotices = listOf(
                SchoolNoticeRecord(
                    id = "nt_mkghs_welcome",
                    schoolId = MKGHS_SCHOOL_ID,
                    title = "Isolated School Workspace Ready",
                    body = "All teachers, students, attendance records, and SIM SMS logs for this school are stored in its own dedicated file.",
                    category = "General",
                    dateLabel = "2026-12-01",
                    urgent = false,
                    published = true
                )
            )
            writeSchoolWorkspaceInternal(
                SchoolWorkspaceData(
                    school = ensuredSchool,
                    teachers = defaultTeachers,
                    students = defaultStudents,
                    attendanceRecords = emptyList(),
                    notices = defaultNotices,
                    academicBundle = buildSeededMkghsBundle(ensuredSchool)
                )
            )
            workspaceWritten = true
        }

        val updatedSchools = if (existingMkghs == null) {
            listOf(ensuredSchool) + existingSchools
        } else {
            existingSchools.map { if (it.schoolId == MKGHS_SCHOOL_ID) ensuredSchool else it }
        }

        val updatedCreds = existingCreds.toMutableList()
        if (updatedCreds.none { !it.isMasterBuiltin && it.userId == "porichalok2000" }) {
            updatedCreds += LocalCredentialRecord(
                userId = "porichalok2000",
                saltHex = "d92015f741686a4f39711ce0f8211b96",
                passwordHashHex = "55190203f5f49bda3e57bb185031572cb1cce4538425ddbe1801f097b14a4c1a",
                displayName = "Md. Alam Mia (Porichalok)",
                role = AppRole.PORICHALOK,
                schoolId = MKGHS_SCHOOL_ID,
                schoolName = ensuredSchool.schoolName,
                phoneOrEmail = "+880 1711-112233",
                isActive = true
            )
        }
        if (updatedCreds.none { !it.isMasterBuiltin && it.userId == "teacher2000" }) {
            updatedCreds += LocalCredentialRecord(
                userId = "teacher2000",
                saltHex = "e2818c7d0214cef9acedd350184f5118",
                passwordHashHex = "9c1e7c7072be801f24f833b56736ba311cc4330eef667b5af5024a86c3656112",
                displayName = "Md. Rafiqul Islam",
                role = AppRole.TEACHER_ADMIN,
                schoolId = MKGHS_SCHOOL_ID,
                schoolName = ensuredSchool.schoolName,
                phoneOrEmail = "+880 1713-556677",
                isActive = true
            )
        }

        if (workspaceWritten || updatedSchools != existingSchools || updatedCreds.size != existingCreds.size) {
            writeIndexInternal(SchoolsIndexDocument(updatedSchools, updatedCreds))
        }
        backend.writeText(MOGOLBASA_VERIFIED_FLAG, "verified")
    }

    private fun ensureProgotiModelSchoolSeeded() {
        if (backend.exists(PROGOTI_SEED_FLAG)) return

        val raw = backend.readText(INDEX_PATH) ?: return
        val root = SimpleJson.parseObject(raw)
        val existingSchools = (root["schools"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            parseSchoolRecord(obj)
        }
        val existingCreds = (root["credentials"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            LocalCredentialRecord(
                userId = obj.str("userId"),
                saltHex = obj.str("saltHex"),
                passwordHashHex = obj.str("passwordHashHex"),
                displayName = obj.str("displayName"),
                role = AppRole.fromWire(obj.str("role")),
                schoolId = obj.str("schoolId"),
                schoolName = obj.str("schoolName"),
                phoneOrEmail = obj.str("phoneOrEmail"),
                isActive = obj.bool("isActive", true),
                isMasterBuiltin = obj.bool("isMasterBuiltin", false)
            )
        }

        if (existingSchools.any { it.schoolId == PROGOTI_SCHOOL_ID } || backend.exists(schoolFilePath(PROGOTI_SCHOOL_ID))) {
            backend.writeText(PROGOTI_SEED_FLAG, "seeded")
            return
        }

        val now = System.currentTimeMillis()
        val progotiFile = schoolFilePath(PROGOTI_SCHOOL_ID)
        val progotiSchool = SchoolRecord(
            schoolId = PROGOTI_SCHOOL_ID,
            schoolName = "Progoti Model School",
            schoolCode = "134502",
            address = "Kurigram Sadar, Kurigram",
            directorUid = "dir_progoti",
            directorUserId = "",
            directorName = "Md. Rezaul Karim",
            directorPhone = "+880 1714-556688",
            dataFileName = progotiFile,
            isActive = true,
            createdBy = "MASTER_ADMIN",
            createdAtMillis = now,
            supportedClasses = PRIMARY_KINDERGARTEN_CLASSES,
            logoUri = SchoolVisualResources.URI_PROGOTI_LOGO,
            bannerUri = SchoolVisualResources.URI_PROGOTI_BANNER
        )

        val progotiTeachers = listOf(
            SchoolTeacherRecord(
                id = "tch_pms_1",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Farhana Yasmin",
                emailOrPhone = "+880 1715-223344",
                subject = "Play & KG Early Learning",
                phone = "+880 1715-223344",
                qualification = "B.A (Hons), ECE Cert",
                panelNumber = 1,
                hasLoginCredential = false,
                isActive = true,
                createdBy = "MASTER_ADMIN"
            ),
            SchoolTeacherRecord(
                id = "tch_pms_2",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Kamrul Hasan",
                emailOrPhone = "+880 1716-334455",
                subject = "Primary Math & Bangla (Class 1–5)",
                phone = "+880 1716-334455",
                qualification = "B.Sc, C-in-Ed",
                panelNumber = 2,
                hasLoginCredential = false,
                isActive = true,
                createdBy = "MASTER_ADMIN"
            ),
            SchoolTeacherRecord(
                id = "tch_pms_3",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Sabina Yasmin",
                emailOrPhone = "+880 1817-445566",
                subject = "English & Science (Class 1–5)",
                phone = "+880 1817-445566",
                qualification = "M.A in English",
                panelNumber = 3,
                hasLoginCredential = false,
                isActive = true,
                createdBy = "MASTER_ADMIN"
            )
        )

        val progotiStudents = listOf(
            SchoolStudentRecord(
                id = "stu_pms_play_01",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Ayan Hossain",
                roll = "101",
                className = "Play",
                section = "Section A",
                idCardCode = "PMS-2026-PL-101",
                parentPhone = "01715112201",
                guardianName = "Md. Tariqul Hossain",
                bloodGroup = "O+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_pms_kg_02",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Tasnim Tabassum",
                roll = "102",
                className = "KG",
                section = "Section A",
                idCardCode = "PMS-2026-KG-102",
                parentPhone = "01715112202",
                guardianName = "Md. Habibur Rahman",
                bloodGroup = "A+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_pms_c1_03",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Ariful Islam",
                roll = "103",
                className = "Class 1",
                section = "Section A",
                idCardCode = "PMS-2026-C1-103",
                parentPhone = "01715112203",
                guardianName = "Md. Shafiqul Islam",
                bloodGroup = "B+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_pms_c3_04",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Maliha Chowdhury",
                roll = "301",
                className = "Class 3",
                section = "Section A",
                idCardCode = "PMS-2026-C3-301",
                parentPhone = "01815112204",
                guardianName = "Selim Chowdhury",
                bloodGroup = "AB+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_pms_c5_05",
                schoolId = PROGOTI_SCHOOL_ID,
                name = "Nafis Ahmed",
                roll = "501",
                className = "Class 5",
                section = "Section A",
                idCardCode = "PMS-2026-C5-501",
                parentPhone = "01915112205",
                guardianName = "Kamal Ahmed",
                bloodGroup = "O+",
                isActive = true
            )
        )

        val progotiNotices = listOf(
            SchoolNoticeRecord(
                id = "nt_pms_welcome",
                schoolId = PROGOTI_SCHOOL_ID,
                title = "প্রগতি মডেল স্কুল — Play, KG ও ১ম–৫ম শ্রেণির পোর্টাল চালু",
                body = "প্রগতি মডেল স্কুলের সকল শিক্ষার্থী ও অভিভাবক Play, KG এবং Class 1–5 এর ভর্তি, প্রবেশপত্র, রুটিন, সিলেবাস, ফলাফল ও উপস্থিতি এই আলাদা পোর্টালে দেখতে পারবেন।",
                category = "General",
                dateLabel = "2026-12-02",
                urgent = false,
                published = true
            )
        )

        writeSchoolWorkspaceInternal(
            SchoolWorkspaceData(
                school = progotiSchool,
                teachers = progotiTeachers,
                students = progotiStudents,
                attendanceRecords = emptyList(),
                notices = progotiNotices,
                academicBundle = buildSeededProgotiBundle(progotiSchool, progotiTeachers, progotiStudents)
            )
        )
        writeIndexInternal(SchoolsIndexDocument(existingSchools + progotiSchool, existingCreds))
        backend.writeText(PROGOTI_SEED_FLAG, "seeded")
    }

    private fun ensureMedhaBikashModelSchoolSeeded() {
        if (backend.exists(MEDHA_BIKASH_SEED_FLAG)) return

        val raw = backend.readText(INDEX_PATH) ?: return
        val root = SimpleJson.parseObject(raw)
        val existingSchools = (root["schools"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            parseSchoolRecord(obj)
        }
        val existingCreds = (root["credentials"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            LocalCredentialRecord(
                userId = obj.str("userId"),
                saltHex = obj.str("saltHex"),
                passwordHashHex = obj.str("passwordHashHex"),
                displayName = obj.str("displayName"),
                role = AppRole.fromWire(obj.str("role")),
                schoolId = obj.str("schoolId"),
                schoolName = obj.str("schoolName"),
                phoneOrEmail = obj.str("phoneOrEmail"),
                isActive = obj.bool("isActive", true),
                isMasterBuiltin = obj.bool("isMasterBuiltin", false)
            )
        }

        if (existingSchools.any { it.schoolId == MEDHA_BIKASH_SCHOOL_ID } ||
            backend.exists(schoolFilePath(MEDHA_BIKASH_SCHOOL_ID))
        ) {
            backend.writeText(MEDHA_BIKASH_SEED_FLAG, "seeded")
            return
        }

        val now = System.currentTimeMillis()
        val medhaFile = schoolFilePath(MEDHA_BIKASH_SCHOOL_ID)
        val medhaSchool = SchoolRecord(
            schoolId = MEDHA_BIKASH_SCHOOL_ID,
            schoolName = "মেধা বিকাশ মডেল স্কুল (Medha Bikash Model School)",
            schoolCode = "483463",
            address = "মোগলবাসা বাজার টাওয়ার সংলগ্ন, কুড়িগ্রাম সদর (Mogolbasha, Kurigram, Rangpur, Bangladesh)",
            directorUid = "dir_medha_bikash",
            directorUserId = "",
            directorName = "প্রধান শিক্ষক ও পরিচালক (মেধা বিকাশ মডেল স্কুল)",
            directorPhone = "01727-815188",
            dataFileName = medhaFile,
            isActive = true,
            createdBy = "MASTER_ADMIN",
            createdAtMillis = now,
            supportedClasses = PRIMARY_KINDERGARTEN_CLASSES,
            logoUri = SchoolVisualResources.URI_MEDHA_BIKASH_LOGO,
            bannerUri = SchoolVisualResources.URI_MEDHA_BIKASH_BANNER
        )

        val medhaTeachers = listOf(
            SchoolTeacherRecord(
                id = "tch_mbms_1",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "মাওলানা মো: আব্দুল করিম",
                emailOrPhone = "01727-815188",
                subject = "আরবি শিক্ষা ও নৈতিকতা",
                phone = "01727-815188",
                qualification = "কামিল (এম.এ)",
                panelNumber = 1,
                hasLoginCredential = false,
                isActive = true,
                createdBy = "MASTER_ADMIN"
            ),
            SchoolTeacherRecord(
                id = "tch_mbms_2",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "নুসরাত জাহান",
                emailOrPhone = "01727-815188",
                subject = "Spoken English & Play–KG",
                phone = "01727-815188",
                qualification = "M.A in English",
                panelNumber = 2,
                hasLoginCredential = false,
                isActive = true,
                createdBy = "MASTER_ADMIN"
            ),
            SchoolTeacherRecord(
                id = "tch_mbms_3",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "মো: মাহমুদুল হাসান",
                emailOrPhone = "01727-815188",
                subject = "বাংলা, গণিত ও বিজ্ঞান (১ম–৫ম শ্রেণি)",
                phone = "01727-815188",
                qualification = "B.Sc (Hons), B.Ed",
                panelNumber = 3,
                hasLoginCredential = false,
                isActive = true,
                createdBy = "MASTER_ADMIN"
            )
        )

        val medhaStudents = listOf(
            SchoolStudentRecord(
                id = "stu_mbms_play_01",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "আরিয়ান ইসলাম",
                roll = "101",
                className = "Play",
                section = "Section A",
                idCardCode = "MBMS-2027-PL-101",
                parentPhone = "01727815101",
                guardianName = "মো: জাহিদুল ইসলাম",
                bloodGroup = "O+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_mbms_kg_02",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "মাইশা খাতুন",
                roll = "102",
                className = "KG",
                section = "Section A",
                idCardCode = "MBMS-2027-KG-102",
                parentPhone = "01727815102",
                guardianName = "মো: আনোয়ার হোসেন",
                bloodGroup = "A+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_mbms_c1_03",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "তানভীর আহমেদ",
                roll = "103",
                className = "Class 1",
                section = "Section A",
                idCardCode = "MBMS-2027-C1-103",
                parentPhone = "01727815103",
                guardianName = "মো: শহিদুল আহমেদ",
                bloodGroup = "B+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_mbms_c3_04",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "সাফওয়ান রহমান",
                roll = "301",
                className = "Class 3",
                section = "Section A",
                idCardCode = "MBMS-2027-C3-301",
                parentPhone = "01727815104",
                guardianName = "মো: মিজানুর রহমান",
                bloodGroup = "AB+",
                isActive = true
            ),
            SchoolStudentRecord(
                id = "stu_mbms_c5_05",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                name = "সুমাইয়া আক্তার",
                roll = "501",
                className = "Class 5",
                section = "Section A",
                idCardCode = "MBMS-2027-C5-501",
                parentPhone = "01727815105",
                guardianName = "মো: রফিকুল ইসলাম",
                bloodGroup = "O+",
                isActive = true
            )
        )

        val medhaNotices = listOf(
            SchoolNoticeRecord(
                id = "nt_mbms_admission_2027",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                title = "ভর্তি বিজ্ঞপ্তি ২০২৭ শিক্ষাবর্ষ (প্লে – পঞ্চম শ্রেণি) • শেষ তারিখ: ১৫/১২/২০২৬",
                body = "সত্য ন্যায় শিক্ষা — মেধা বিকাশ মডেল স্কুলে ২০২৭ শিক্ষাবর্ষে প্লে থেকে পঞ্চম শ্রেণি পর্যন্ত ভর্তি চলমান। ভর্তির শেষ তারিখ: ১৫/১২/২০২৬। প্রয়োজনীয় কাগজপত্র: শিক্ষার্থীর জন্মনিবন্ধন ফটোকপি, ২ কপি পাসপোর্ট সাইজ ছবি, অভিভাবকের NID ফটোকপি এবং অভিভাবকের মোবাইল নম্বর। যোগাযোগ: 01727-815188 | ওয়েবসাইট: bkabd.com | স্কুল কোড: 483463 | EMIS: 00707021523",
                category = "Admission",
                dateLabel = "2026-12-02",
                urgent = true,
                published = true
            ),
            SchoolNoticeRecord(
                id = "nt_mbms_features",
                schoolId = MEDHA_BIKASH_SCHOOL_ID,
                title = "মেধা বিকাশ মডেল স্কুলের বিশেষ বৈশিষ্ট্যসমূহ (প্রতিষ্ঠাকাল: ২০২৩)",
                body = "১) অভিজ্ঞ শিক্ষকমণ্ডলী ২) স্পোকেন ইংলিশ শিক্ষা ৩) আরবি শিক্ষা ৪) বিশাল খেলার মাঠ ৫) নিরাপদ ও শৃঙ্খলাবদ্ধ পরিবেশ ৬) নিয়মিত পরীক্ষা ও মূল্যায়ন ৭) সাংস্কৃতিক ও সহপাঠ্যক্রমিক কার্যক্রম। ঠিকানা: মোগলবাসা বাজার টাওয়ার সংলগ্ন, কুড়িগ্রাম সদর।",
                category = "General",
                dateLabel = "2026-12-02",
                urgent = false,
                published = true
            )
        )

        writeSchoolWorkspaceInternal(
            SchoolWorkspaceData(
                school = medhaSchool,
                teachers = medhaTeachers,
                students = medhaStudents,
                attendanceRecords = emptyList(),
                notices = medhaNotices,
                academicBundle = buildSeededMedhaBikashBundle(medhaSchool, medhaTeachers, medhaStudents)
            )
        )
        writeIndexInternal(SchoolsIndexDocument(existingSchools + medhaSchool, existingCreds))
        backend.writeText(MEDHA_BIKASH_SEED_FLAG, "seeded")
    }

    private fun ensurePerSchoolVisualBrandingSynced() {
        if (backend.exists(VISUAL_BRANDING_FLAG)) return
        val raw = backend.readText(INDEX_PATH) ?: return
        val root = SimpleJson.parseObject(raw)
        val schools = (root["schools"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            parseSchoolRecord(obj)
        }
        val creds = (root["credentials"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            LocalCredentialRecord(
                userId = obj.str("userId"),
                saltHex = obj.str("saltHex"),
                passwordHashHex = obj.str("passwordHashHex"),
                displayName = obj.str("displayName"),
                role = AppRole.fromWire(obj.str("role")),
                schoolId = obj.str("schoolId"),
                schoolName = obj.str("schoolName"),
                phoneOrEmail = obj.str("phoneOrEmail"),
                isActive = obj.bool("isActive", true),
                isMasterBuiltin = obj.bool("isMasterBuiltin", false)
            )
        }

        var indexDirty = false
        val updatedSchools = schools.map { sch ->
            val defaultLogo = SchoolVisualResources.defaultLogoUriForSchool(sch.schoolId)
            val defaultBanner = SchoolVisualResources.defaultBannerUriForSchool(sch.schoolId)
            val nextLogo = sch.logoUri.ifBlank { defaultLogo }
            val nextBanner = sch.bannerUri.ifBlank { defaultBanner }

            val ws = loadSchoolWorkspaceInternal(sch.schoolId)
            if (ws != null) {
                val bundle = ws.academicBundle
                val existingCfg = bundle.schoolConfig
                val cfgLogoBlank = existingCfg?.customLogoUri.isNullOrBlank()
                val bannerBlank = bundle.heroBannerUri.isBlank()
                if (cfgLogoBlank || bannerBlank || ws.school.logoUri != nextLogo || ws.school.bannerUri != nextBanner) {
                    val updatedCfg = existingCfg?.copy(
                        customLogoUri = existingCfg.customLogoUri?.takeIf { it.isNotBlank() } ?: nextLogo
                    )
                    val updatedBundle = bundle.copy(
                        schoolConfig = updatedCfg,
                        heroBannerUri = bundle.heroBannerUri.ifBlank { nextBanner }
                    )
                    writeSchoolWorkspaceInternal(
                        ws.copy(
                            school = ws.school.copy(logoUri = nextLogo, bannerUri = nextBanner),
                            academicBundle = updatedBundle
                        )
                    )
                }
            }
            if (nextLogo != sch.logoUri || nextBanner != sch.bannerUri) {
                indexDirty = true
                sch.copy(logoUri = nextLogo, bannerUri = nextBanner)
            } else {
                sch
            }
        }
        if (indexDirty) {
            writeIndexInternal(SchoolsIndexDocument(updatedSchools, creds))
        }
        backend.writeText(VISUAL_BRANDING_FLAG, "synced")
    }

    private fun loadIndexInternal(): SchoolsIndexDocument {
        val raw = backend.readText(INDEX_PATH) ?: run {
            ensureInitialized()
            backend.readText(INDEX_PATH)!!
        }
        val root = SimpleJson.parseObject(raw)
        val schools = (root["schools"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            parseSchoolRecord(obj)
        }
        val credentials = (root["credentials"] as? List<*>).orEmpty().mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            LocalCredentialRecord(
                userId = obj.str("userId"),
                saltHex = obj.str("saltHex"),
                passwordHashHex = obj.str("passwordHashHex"),
                displayName = obj.str("displayName"),
                role = AppRole.fromWire(obj.str("role")),
                schoolId = obj.str("schoolId"),
                schoolName = obj.str("schoolName"),
                phoneOrEmail = obj.str("phoneOrEmail"),
                isActive = obj.bool("isActive", true),
                isMasterBuiltin = obj.bool("isMasterBuiltin", false)
            )
        }
        return SchoolsIndexDocument(schools, credentials)
    }

    private fun writeIndexInternal(index: SchoolsIndexDocument) {
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"schools\": [")
        index.schools.forEachIndexed { i, sch ->
            val comma = if (i < index.schools.lastIndex) "," else ""
            sb.appendLine("    ${serializeSchoolObject(sch)}$comma")
        }
        sb.appendLine("  ],")
        sb.appendLine("  \"credentials\": [")
        index.credentials.forEachIndexed { i, c ->
            val comma = if (i < index.credentials.lastIndex) "," else ""
            sb.appendLine(
                "    {\"userId\": ${j(c.userId)}, \"saltHex\": ${j(c.saltHex)}, \"passwordHashHex\": ${j(c.passwordHashHex)}, \"displayName\": ${j(c.displayName)}, \"role\": ${j(c.role.wireValue)}, \"schoolId\": ${j(c.schoolId)}, \"schoolName\": ${j(c.schoolName)}, \"phoneOrEmail\": ${j(c.phoneOrEmail)}, \"isActive\": ${c.isActive}, \"isMasterBuiltin\": ${c.isMasterBuiltin}}$comma"
            )
        }
        sb.appendLine("  ]")
        sb.append("}")
        backend.writeText(INDEX_PATH, sb.toString())
        if (backend.exists(PROGOTI_SEED_FLAG)) {
            syncHubFileInternal(index)
        }
    }

    private fun apkFileNameForSchool(school: SchoolRecord): String {
        return when (school.schoolId) {
            "sch_mkghs" -> "mogoal_basha_kg_school.apk"
            PROGOTI_SCHOOL_ID -> "progoti_model_school.apk"
            MEDHA_BIKASH_SCHOOL_ID -> "medha_bikash_model_school.apk"
            else -> {
                val slug = school.schoolName.trim()
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { school.schoolId.lowercase() }
                if (slug.endsWith("_school") || slug.endsWith("_academy") || slug.endsWith("_college")) {
                    "${slug}.apk"
                } else {
                    "${slug}_school.apk"
                }
            }
        }
    }

    private fun applicationIdForSchool(schoolId: String): String {
        val cleanSuffix = schoolId.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_').ifBlank { "school" }
        return "$HUB_APPLICATION_ID.$cleanSuffix"
    }

    private fun classRangeLabelForSchool(school: SchoolRecord): String {
        val classes = school.resolvedClasses
        return if (classes.size == 1) classes.first() else "${classes.first()} – ${classes.last()}"
    }

    private fun buildHubTarget(schools: List<SchoolRecord>): AppBuildTarget {
        return AppBuildTarget(
            targetId = HUB_TARGET_ID,
            kind = AppBuildTargetKind.PLATFORM_HUB,
            displayName = "Miraj Multiple Apps",
            schoolId = "",
            schoolCode = "HUB",
            dataFileName = HUB_FILE_PATH,
            apkFileName = HUB_APK_FILE_NAME,
            applicationId = HUB_APPLICATION_ID,
            supportedClassesLabel = "Master Hub (${schools.size} Schools)",
            sizeBytes = backend.fileSize(HUB_FILE_PATH),
            isActive = true,
            teacherCount = 0,
            studentCount = 0,
            attendanceCount = 0,
            noticeCount = 0,
            directorUserId = "mirajcse24-25",
            logoUri = SchoolVisualResources.URI_MIRAJ_HUB_LOGO,
            bannerUri = SchoolVisualResources.URI_MOGOLBASA_BANNER
        )
    }

    private fun buildSchoolTarget(sch: SchoolRecord, ws: SchoolWorkspaceData?): AppBuildTarget {
        val path = schoolFilePath(sch.schoolId)
        val resolvedLogo = sch.logoUri.ifBlank {
            ws?.academicBundle?.schoolConfig?.customLogoUri.orEmpty()
        }.ifBlank { SchoolVisualResources.defaultLogoUriForSchool(sch.schoolId) }
        val resolvedBanner = sch.bannerUri.ifBlank {
            ws?.academicBundle?.heroBannerUri.orEmpty()
        }.ifBlank { SchoolVisualResources.defaultBannerUriForSchool(sch.schoolId) }
        return AppBuildTarget(
            targetId = "app_${sch.schoolId}",
            kind = AppBuildTargetKind.SCHOOL_STANDALONE,
            displayName = sch.schoolName,
            schoolId = sch.schoolId,
            schoolCode = sch.schoolCode,
            dataFileName = path,
            apkFileName = apkFileNameForSchool(sch),
            applicationId = applicationIdForSchool(sch.schoolId),
            supportedClassesLabel = classRangeLabelForSchool(sch),
            sizeBytes = backend.fileSize(path),
            isActive = sch.isActive,
            teacherCount = ws?.teachers?.size ?: 0,
            studentCount = ws?.students?.size ?: 0,
            attendanceCount = ws?.attendanceRecords?.size ?: 0,
            noticeCount = ws?.notices?.size ?: 0,
            directorUserId = sch.directorUserId,
            logoUri = resolvedLogo,
            bannerUri = resolvedBanner
        )
    }

    private fun syncHubFileInternal(explicitIndex: SchoolsIndexDocument? = null) {
        val index = explicitIndex ?: run {
            val raw = backend.readText(INDEX_PATH) ?: return
            val root = SimpleJson.parseObject(raw)
            val schools = (root["schools"] as? List<*>).orEmpty().mapNotNull { item ->
                val obj = item as? Map<*, *> ?: return@mapNotNull null
                parseSchoolRecord(obj)
            }
            SchoolsIndexDocument(schools, emptyList())
        }
        val schoolTargets = index.schools.map { sch ->
            buildSchoolTarget(sch, loadSchoolWorkspaceInternal(sch.schoolId))
        }
        val hubTarget = buildHubTarget(index.schools)
        val allTargets = listOf(hubTarget) + schoolTargets

        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"projectName\": \"miraj cse multiple apps project\",")
        sb.appendLine("  \"hubFile\": ${j(HUB_FILE_PATH)},")
        sb.appendLine("  \"hubApkFileName\": ${j(HUB_APK_FILE_NAME)},")
        sb.appendLine("  \"hubApplicationId\": ${j(HUB_APPLICATION_ID)},")
        sb.appendLine("  \"totalFilesCount\": ${allTargets.size},")
        sb.appendLine("  \"totalApkTargetsCount\": ${allTargets.size},")
        sb.appendLine("  \"schoolCount\": ${index.schools.size},")
        sb.appendLine("  \"updatedAtMillis\": ${System.currentTimeMillis()},")
        sb.appendLine("  \"targets\": [")
        allTargets.forEachIndexed { idx, t ->
            val comma = if (idx < allTargets.lastIndex) "," else ""
            sb.appendLine(
                "    {\"targetId\": ${j(t.targetId)}, \"kind\": ${j(t.kind.wireValue)}, \"displayName\": ${j(t.displayName)}, \"schoolId\": ${j(t.schoolId)}, \"schoolCode\": ${j(t.schoolCode)}, \"dataFileName\": ${j(t.dataFileName)}, \"apkFileName\": ${j(t.apkFileName)}, \"applicationId\": ${j(t.applicationId)}, \"supportedClassesLabel\": ${j(t.supportedClassesLabel)}, \"isActive\": ${t.isActive}, \"teacherCount\": ${t.teacherCount}, \"studentCount\": ${t.studentCount}, \"attendanceCount\": ${t.attendanceCount}, \"noticeCount\": ${t.noticeCount}, \"directorUserId\": ${j(t.directorUserId)}}$comma"
            )
        }
        sb.appendLine("  ]")
        sb.append("}")
        backend.writeText(HUB_FILE_PATH, sb.toString())
    }

    private fun loadSchoolWorkspaceInternal(schoolId: String): SchoolWorkspaceData? {
        val path = schoolFilePath(schoolId)
        val raw = backend.readText(path) ?: return null
        val root = SimpleJson.parseObject(raw)
        val schMap = root["school"] as? Map<*, *> ?: return null
        val school = parseSchoolRecord(schMap)

        val teachers = (root["teachers"] as? List<*>).orEmpty().mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolTeacherRecord(
                id = m.str("id"),
                schoolId = m.str("schoolId").ifBlank { schoolId },
                userId = m.str("userId"),
                assignmentId = m.str("assignmentId"),
                name = m.str("name"),
                emailOrPhone = m.str("emailOrPhone"),
                subject = m.str("subject"),
                phone = m.str("phone"),
                qualification = m.str("qualification"),
                panelNumber = m.int("panelNumber", 0),
                hasLoginCredential = m.bool("hasLoginCredential", false),
                isActive = m.bool("isActive", true),
                createdBy = m.str("createdBy")
            )
        }

        val students = (root["students"] as? List<*>).orEmpty().mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolStudentRecord(
                id = m.str("id"),
                schoolId = m.str("schoolId").ifBlank { schoolId },
                name = m.str("name"),
                roll = m.str("roll"),
                className = m.str("className"),
                section = m.str("section"),
                idCardCode = m.str("idCardCode"),
                parentPhone = m.str("parentPhone"),
                guardianName = m.str("guardianName"),
                bloodGroup = m.str("bloodGroup").ifBlank { "O+" },
                isActive = m.bool("isActive", true)
            )
        }

        val attendance = (root["attendance"] as? List<*>).orEmpty().mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolAttendanceRecord(
                id = m.str("id"),
                schoolId = m.str("schoolId").ifBlank { schoolId },
                studentId = m.str("studentId"),
                studentName = m.str("studentName"),
                roll = m.str("roll"),
                className = m.str("className"),
                idCardCode = m.str("idCardCode"),
                parentPhone = m.str("parentPhone"),
                date = m.str("date"),
                time = m.str("time"),
                status = m.str("status").ifBlank { "Present" },
                scannedBy = m.str("scannedBy"),
                scannedByName = m.str("scannedByName"),
                smsSent = m.bool("smsSent", false),
                smsStatusNote = m.str("smsStatusNote")
            )
        }

        val notices = (root["notices"] as? List<*>).orEmpty().mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolNoticeRecord(
                id = m.str("id"),
                schoolId = m.str("schoolId").ifBlank { schoolId },
                title = m.str("title"),
                body = m.str("body"),
                category = m.str("category").ifBlank { "General" },
                dateLabel = m.str("dateLabel"),
                urgent = m.bool("urgent", false),
                published = m.bool("published", true)
            )
        }

        @Suppress("UNCHECKED_CAST")
        val bundleMap = root["academicBundle"] as? Map<String, Any?>
        val academicBundle = if (bundleMap != null) {
            parseAcademicBundle(bundleMap)
        } else {
            buildFreshSchoolBundle(school)
        }

        return SchoolWorkspaceData(
            school = school,
            teachers = teachers,
            students = students,
            attendanceRecords = attendance,
            notices = notices,
            academicBundle = academicBundle
        )
    }

    private fun writeSchoolWorkspaceInternal(data: SchoolWorkspaceData) {
        val sch = data.school.copy(
            dataFileName = data.school.dataFileName.ifBlank { schoolFilePath(data.school.schoolId) }
        )
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"school\": ${serializeSchoolObject(sch)},")
        sb.appendLine("  \"teachers\": [")
        data.teachers.forEachIndexed { i, t ->
            val comma = if (i < data.teachers.lastIndex) "," else ""
            sb.appendLine(
                "    {\"id\": ${j(t.id)}, \"schoolId\": ${j(t.schoolId)}, \"userId\": ${j(t.userId)}, \"assignmentId\": ${j(t.assignmentId)}, \"name\": ${j(t.name)}, \"emailOrPhone\": ${j(t.emailOrPhone)}, \"subject\": ${j(t.subject)}, \"phone\": ${j(t.phone)}, \"qualification\": ${j(t.qualification)}, \"panelNumber\": ${t.panelNumber}, \"hasLoginCredential\": ${t.hasLoginCredential}, \"isActive\": ${t.isActive}, \"createdBy\": ${j(t.createdBy)}}$comma"
            )
        }
        sb.appendLine("  ],")
        sb.appendLine("  \"students\": [")
        data.students.forEachIndexed { i, s ->
            val comma = if (i < data.students.lastIndex) "," else ""
            sb.appendLine(
                "    {\"id\": ${j(s.id)}, \"schoolId\": ${j(s.schoolId)}, \"name\": ${j(s.name)}, \"roll\": ${j(s.roll)}, \"className\": ${j(s.className)}, \"section\": ${j(s.section)}, \"idCardCode\": ${j(s.idCardCode)}, \"parentPhone\": ${j(s.parentPhone)}, \"guardianName\": ${j(s.guardianName)}, \"bloodGroup\": ${j(s.bloodGroup)}, \"isActive\": ${s.isActive}}$comma"
            )
        }
        sb.appendLine("  ],")
        sb.appendLine("  \"attendance\": [")
        data.attendanceRecords.forEachIndexed { i, a ->
            val comma = if (i < data.attendanceRecords.lastIndex) "," else ""
            sb.appendLine(
                "    {\"id\": ${j(a.id)}, \"schoolId\": ${j(a.schoolId)}, \"studentId\": ${j(a.studentId)}, \"studentName\": ${j(a.studentName)}, \"roll\": ${j(a.roll)}, \"className\": ${j(a.className)}, \"idCardCode\": ${j(a.idCardCode)}, \"parentPhone\": ${j(a.parentPhone)}, \"date\": ${j(a.date)}, \"time\": ${j(a.time)}, \"status\": ${j(a.status)}, \"scannedBy\": ${j(a.scannedBy)}, \"scannedByName\": ${j(a.scannedByName)}, \"smsSent\": ${a.smsSent}, \"smsStatusNote\": ${j(a.smsStatusNote)}}$comma"
            )
        }
        sb.appendLine("  ],")
        sb.appendLine("  \"notices\": [")
        data.notices.forEachIndexed { i, n ->
            val comma = if (i < data.notices.lastIndex) "," else ""
            sb.appendLine(
                "    {\"id\": ${j(n.id)}, \"schoolId\": ${j(n.schoolId)}, \"title\": ${j(n.title)}, \"body\": ${j(n.body)}, \"category\": ${j(n.category)}, \"dateLabel\": ${j(n.dateLabel)}, \"urgent\": ${n.urgent}, \"published\": ${n.published}}$comma"
            )
        }
        sb.appendLine("  ],")
        sb.appendLine("  \"academicBundle\": ${serializeAcademicBundle(data.academicBundle)}")
        sb.append("}")
        backend.writeText(schoolFilePath(sch.schoolId), sb.toString())
        if (backend.exists(INDEX_PATH) && backend.exists(PROGOTI_SEED_FLAG)) {
            syncHubFileInternal()
        }
    }

    private fun parseSchoolRecord(m: Map<*, *>): SchoolRecord {
        val schoolId = m.str("schoolId")
        val parsedClasses = (m["supportedClasses"] as? List<*>)
            .orEmpty()
            .mapNotNull { it as? String }
            .filter { it in ALL_SCHOOL_CLASSES }
        return SchoolRecord(
            schoolId = schoolId,
            schoolName = m.str("schoolName"),
            schoolCode = m.str("schoolCode"),
            address = m.str("address"),
            directorUid = m.str("directorUid"),
            directorUserId = m.str("directorUserId"),
            directorName = m.str("directorName"),
            directorEmail = m.str("directorEmail"),
            directorPhone = m.str("directorPhone"),
            dataFileName = m.str("dataFileName").ifBlank { schoolFilePath(schoolId) },
            isActive = m.bool("isActive", true),
            createdBy = m.str("createdBy"),
            createdAtMillis = m.long("createdAtMillis", 0L),
            supportedClasses = parsedClasses,
            logoUri = m.str("logoUri").ifBlank { SchoolVisualResources.defaultLogoUriForSchool(schoolId) },
            bannerUri = m.str("bannerUri").ifBlank { SchoolVisualResources.defaultBannerUriForSchool(schoolId) }
        )
    }

    private fun serializeSchoolObject(s: SchoolRecord): String {
        val classesJson = if (s.supportedClasses.isNotEmpty()) {
            ", \"supportedClasses\": [${s.supportedClasses.joinToString(", ") { j(it) }}]"
        } else {
            ""
        }
        return "{\"schoolId\": ${j(s.schoolId)}, \"schoolName\": ${j(s.schoolName)}, \"schoolCode\": ${j(s.schoolCode)}, \"address\": ${j(s.address)}, \"directorUid\": ${j(s.directorUid)}, \"directorUserId\": ${j(s.directorUserId)}, \"directorName\": ${j(s.directorName)}, \"directorEmail\": ${j(s.directorEmail)}, \"directorPhone\": ${j(s.directorPhone)}, \"dataFileName\": ${j(s.dataFileName.ifBlank { schoolFilePath(s.schoolId) })}, \"isActive\": ${s.isActive}, \"createdBy\": ${j(s.createdBy)}, \"createdAtMillis\": ${s.createdAtMillis}, \"logoUri\": ${j(s.logoUri)}, \"bannerUri\": ${j(s.bannerUri)}$classesJson}"
    }

    // ---- Authentication & Strict Isolation ----

    fun authenticate(
        userIdInput: String,
        passwordInput: String,
        requestedTier: AdminPanelTier? = null,
        isBangla: Boolean = false
    ): Result<MultiSchoolUser> = synchronized(lock) {
        val cleanId = userIdInput.trim()
        if (cleanId.isEmpty() || passwordInput.isEmpty()) {
            val msg = if (isBangla) "ইউজার আইডি এবং পাসওয়ার্ড দিন।" else "Please enter both User ID and Password."
            return Result.failure(IllegalArgumentException(msg))
        }

        val index = loadIndexInternal()
        val cred = if (PasswordHasher.verifyMasterAdminId(cleanId)) {
            index.credentials.firstOrNull { it.isMasterBuiltin }
        } else {
            index.credentials.firstOrNull { !it.isMasterBuiltin && it.userId == cleanId }
        } ?: run {
            val msg = if (isBangla) "ভুল ইউজার আইডি বা পাসওয়ার্ড।" else "Invalid User ID or Password."
            return Result.failure(SecurityException(msg))
        }

        if (!PasswordHasher.verifyPassword(passwordInput, cred.saltHex, cred.passwordHashHex)) {
            val msg = if (isBangla) "ভুল ইউজার আইডি বা পাসওয়ার্ড।" else "Invalid User ID or Password."
            return Result.failure(SecurityException(msg))
        }

        if (!cred.isActive) {
            val msg = if (isBangla) {
                "এই অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে।"
            } else {
                "This account has been deactivated."
            }
            return Result.failure(SecurityException(msg))
        }

        if (requestedTier != null) {
            val tierAllowed = when (cred.role) {
                AppRole.MASTER_ADMIN -> true
                AppRole.PORICHALOK -> requestedTier == AdminPanelTier.PANEL_1_DIRECTOR
                AppRole.TEACHER_ADMIN -> requestedTier == AdminPanelTier.PANEL_2_TEACHER
                AppRole.USER -> false
            }
            if (!tierAllowed) {
                val msg = if (isBangla) {
                    "এই ইউজার আইডি দিয়ে নির্বাচিত প্যানেলে প্রবেশ করা যাবে না।"
                } else {
                    "These credentials do not have access to ${requestedTier.titleEn}."
                }
                return Result.failure(SecurityException(msg))
            }
        }

        var resolvedSchoolName = cred.schoolName
        if (cred.role != AppRole.MASTER_ADMIN) {
            val assignedSchool = index.schools.firstOrNull { it.schoolId == cred.schoolId }
                ?: return Result.failure(
                    SecurityException(
                        if (isBangla) "এই অ্যাকাউন্টের সাথে কোনো স্কুল যুক্ত নেই।" else "Assigned school not found."
                    )
                )
            if (!assignedSchool.isActive) {
                return Result.failure(
                    SecurityException(
                        if (isBangla) {
                            "${assignedSchool.schoolName} বর্তমানে মাস্টার অ্যাডমিন দ্বারা স্থগিত রয়েছে।"
                        } else {
                            "${assignedSchool.schoolName} is currently paused by Master Admin."
                        }
                    )
                )
            }
            resolvedSchoolName = assignedSchool.schoolName
        }

        val sessionUserId = if (cred.isMasterBuiltin) cleanId else cred.userId
        Result.success(
            MultiSchoolUser(
                userId = sessionUserId,
                name = cred.displayName,
                emailOrPhone = cred.phoneOrEmail.ifBlank { sessionUserId },
                role = cred.role,
                schoolId = cred.schoolId,
                schoolName = resolvedSchoolName,
                createdBy = "LOCAL_FILE_STORE",
                isActive = true
            )
        )
    }

    fun getSchoolCount(): Int = synchronized(lock) {
        loadIndexInternal().schools.size
    }

    fun getDefaultSchoolSummaryForPublic(): SchoolRecord? = synchronized(lock) {
        loadIndexInternal().schools.firstOrNull { it.isActive } ?: loadIndexInternal().schools.firstOrNull()
    }

    fun listActivePublicSchools(): List<SchoolRecord> = synchronized(lock) {
        loadIndexInternal().schools.filter { it.isActive }
    }

    fun loadPublicSchoolWorkspace(targetSchoolId: String): Result<SchoolWorkspaceData> = synchronized(lock) {
        runCatching {
            val cleanId = targetSchoolId.trim()
            if (cleanId.isBlank() || cleanId == "ALL") {
                throw IllegalArgumentException("Invalid school identifier.")
            }
            val index = loadIndexInternal()
            val school = index.schools.firstOrNull { it.schoolId == cleanId }
                ?: throw IllegalStateException("School not found.")
            if (!school.isActive) {
                throw SecurityException("${school.schoolName} is currently paused by Master Admin.")
            }
            val ws = loadSchoolWorkspaceInternal(cleanId)
                ?: throw IllegalStateException("School file not found for $cleanId")
            val sanitizedBundle = ws.academicBundle.copy(
                portalStudents = ws.academicBundle.portalStudents.map { it.copy(emergencyPhone = "") },
                attendanceScans = emptyList(),
                smsWebhookUrl = "",
                smsApiKey = ""
            )
            SchoolWorkspaceData(
                school = ws.school,
                teachers = ws.teachers.filter { it.isActive }.map { it.copy(userId = "") },
                students = emptyList(),
                attendanceRecords = emptyList(),
                notices = ws.notices.filter { it.published },
                academicBundle = sanitizedBundle
            )
        }
    }

    fun listVisibleSchools(session: MultiSchoolUser): List<SchoolRecord> = synchronized(lock) {
        val all = loadIndexInternal().schools
        if (session.role == AppRole.MASTER_ADMIN) {
            all
        } else {
            all.filter { it.schoolId == session.schoolId && session.schoolId.isNotBlank() && session.schoolId != "ALL" }
        }
    }

    private fun requireSchoolReadAccess(session: MultiSchoolUser, targetSchoolId: String) {
        if (targetSchoolId.isBlank() || targetSchoolId == "ALL") {
            throw SecurityException("Invalid school identifier.")
        }
        if (session.role == AppRole.MASTER_ADMIN) return
        if (session.schoolId != targetSchoolId) {
            throw SecurityException("Access Denied: Cross-school data access is strictly prohibited.")
        }
    }

    private fun requirePorichalokOrMasterForSchool(session: MultiSchoolUser, targetSchoolId: String) {
        requireSchoolReadAccess(session, targetSchoolId)
        if (session.role != AppRole.MASTER_ADMIN && session.role != AppRole.PORICHALOK) {
            throw SecurityException("Access Denied: Porichalok or Master Admin privilege required.")
        }
    }

    private fun requireStaffForSchool(session: MultiSchoolUser, targetSchoolId: String) {
        requireSchoolReadAccess(session, targetSchoolId)
        if (session.role !in setOf(AppRole.MASTER_ADMIN, AppRole.PORICHALOK, AppRole.TEACHER_ADMIN)) {
            throw SecurityException("Access Denied: Staff authorization required.")
        }
    }

    fun loadSchoolWorkspace(
        session: MultiSchoolUser,
        targetSchoolId: String
    ): Result<SchoolWorkspaceData> = synchronized(lock) {
        runCatching {
            requireSchoolReadAccess(session, targetSchoolId)
            loadSchoolWorkspaceInternal(targetSchoolId)
                ?: throw IllegalStateException("School file not found for $targetSchoolId")
        }
    }

    fun listSchoolFileSummaries(session: MultiSchoolUser): List<SchoolFileSummary> = synchronized(lock) {
        val visible = listVisibleSchools(session)
        visible.map { sch ->
            val path = schoolFilePath(sch.schoolId)
            val ws = loadSchoolWorkspaceInternal(sch.schoolId)
            SchoolFileSummary(
                schoolId = sch.schoolId,
                schoolName = sch.schoolName,
                schoolCode = sch.schoolCode,
                fileName = path,
                sizeBytes = backend.fileSize(path),
                teacherCount = ws?.teachers?.size ?: 0,
                studentCount = ws?.students?.size ?: 0,
                attendanceCount = ws?.attendanceRecords?.size ?: 0,
                noticeCount = ws?.notices?.size ?: 0,
                directorUserId = sch.directorUserId,
                isActive = sch.isActive
            )
        }
    }

    fun readRawSchoolFile(session: MultiSchoolUser, targetSchoolId: String): Result<String> = synchronized(lock) {
        runCatching {
            requirePorichalokOrMasterForSchool(session, targetSchoolId)
            backend.readText(schoolFilePath(targetSchoolId))
                ?: throw IllegalStateException("School data file missing for $targetSchoolId")
        }
    }

    fun readRawHubFile(session: MultiSchoolUser): Result<String> = synchronized(lock) {
        runCatching {
            if (session.role != AppRole.MASTER_ADMIN) {
                throw SecurityException("Only Master Admin can read the Miraj Multiple Apps hub file.")
            }
            syncHubFileInternal()
            backend.readText(HUB_FILE_PATH)
                ?: throw IllegalStateException("Hub manifest file missing: $HUB_FILE_PATH")
        }
    }

    fun listAppBuildTargets(session: MultiSchoolUser?): List<AppBuildTarget> = synchronized(lock) {
        val index = loadIndexInternal()
        return when (session?.role) {
            AppRole.MASTER_ADMIN -> {
                val orderedSchools = index.schools
                val hub = buildHubTarget(orderedSchools)
                listOf(hub) + orderedSchools.map { sch ->
                    buildSchoolTarget(sch, loadSchoolWorkspaceInternal(sch.schoolId))
                }
            }
            AppRole.PORICHALOK, AppRole.TEACHER_ADMIN -> {
                val assigned = index.schools.firstOrNull {
                    it.schoolId == session.schoolId && session.schoolId.isNotBlank() && session.schoolId != "ALL"
                } ?: return emptyList()
                listOf(buildSchoolTarget(assigned, loadSchoolWorkspaceInternal(assigned.schoolId)))
            }
            AppRole.USER, null -> {
                index.schools
                    .filter { it.isActive }
                    .map { sch ->
                        val ws = loadSchoolWorkspaceInternal(sch.schoolId)
                        buildSchoolTarget(sch, ws).copy(
                            studentCount = 0,
                            attendanceCount = 0,
                            directorUserId = ""
                        )
                    }
            }
        }
    }

    // ---- Master Admin Global Controls ----

    fun createSchool(
        session: MultiSchoolUser,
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
    ): Result<SchoolRecord> = synchronized(lock) {
        runCatching {
            if (session.role != AppRole.MASTER_ADMIN) {
                throw SecurityException("Only Master Admin can create new schools.")
            }
            val cleanName = schoolName.trim().take(160)
            val cleanCode = schoolCode.trim().take(40)
            val cleanAddr = address.trim().take(250)
            require(cleanName.isNotEmpty()) { "School name is required." }
            require(cleanCode.isNotEmpty()) { "School code / EIIN is required." }
            require(cleanAddr.isNotEmpty()) { "School address is required." }

            val cleanDirUserId = directorUserId.trim().take(80)
            val cleanDirName = directorName.trim().take(100)
            val cleanDirPhone = directorPhone.trim().take(40)
            val cleanClasses = supportedClasses.filter { it in ALL_SCHOOL_CLASSES }.distinct()
            val index = loadIndexInternal()

            if (cleanDirUserId.isNotEmpty()) {
                require(directorPassword.length >= 4) { "Porichalok password must be at least 4 characters." }
                require(!PasswordHasher.verifyMasterAdminId(cleanDirUserId)) {
                    "This User ID is reserved for Master Admin."
                }
                if (index.credentials.any { !it.isMasterBuiltin && it.userId == cleanDirUserId }) {
                    throw IllegalArgumentException("User ID '$cleanDirUserId' already exists. Choose a unique Porichalok User ID.")
                }
            }

            val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
            val schoolId = cleanDocId("sch_${slug}_${UUID.randomUUID().toString().take(6)}", "sch")
            val filePath = schoolFilePath(schoolId)
            val now = System.currentTimeMillis()

            val resolvedLogoUri = logoUri.trim().ifBlank { SchoolVisualResources.URI_MOGOLBASA_LOGO }
            val resolvedBannerUri = bannerUri.trim().ifBlank { SchoolVisualResources.URI_MOGOLBASA_BANNER }

            val school = SchoolRecord(
                schoolId = schoolId,
                schoolName = cleanName,
                schoolCode = cleanCode,
                address = cleanAddr,
                directorUid = if (cleanDirUserId.isNotEmpty()) "dir_$cleanDirUserId" else "",
                directorUserId = cleanDirUserId,
                directorName = cleanDirName,
                directorPhone = cleanDirPhone,
                dataFileName = filePath,
                isActive = true,
                createdBy = session.userId,
                createdAtMillis = now,
                supportedClasses = cleanClasses,
                logoUri = resolvedLogoUri,
                bannerUri = resolvedBannerUri
            )

            val updatedCreds = index.credentials.toMutableList()
            if (cleanDirUserId.isNotEmpty()) {
                val salt = PasswordHasher.generateSaltHex()
                val hash = PasswordHasher.hashPassword(directorPassword, salt)
                updatedCreds += LocalCredentialRecord(
                    userId = cleanDirUserId,
                    saltHex = salt,
                    passwordHashHex = hash,
                    displayName = cleanDirName.ifBlank { "Porichalok ($cleanName)" },
                    role = AppRole.PORICHALOK,
                    schoolId = schoolId,
                    schoolName = cleanName,
                    phoneOrEmail = cleanDirPhone,
                    isActive = true
                )
            }

            val welcomeNotice = SchoolNoticeRecord(
                id = "nt_${UUID.randomUUID().toString().take(8)}",
                schoolId = schoolId,
                title = "$cleanName Portal Created",
                body = "Dedicated school file ($filePath) initialized under Miraj CSE Multiple Apps Project.",
                category = "General",
                dateLabel = "Today",
                urgent = false,
                published = true
            )

            writeSchoolWorkspaceInternal(
                SchoolWorkspaceData(
                    school = school,
                    teachers = emptyList(),
                    students = emptyList(),
                    attendanceRecords = emptyList(),
                    notices = listOf(welcomeNotice),
                    academicBundle = buildFreshSchoolBundle(school)
                )
            )
            writeIndexInternal(
                SchoolsIndexDocument(
                    schools = listOf(school) + index.schools,
                    credentials = updatedCreds
                )
            )
            school
        }
    }

    fun setSchoolActive(session: MultiSchoolUser, schoolId: String, active: Boolean): Result<SchoolRecord> =
        synchronized(lock) {
            runCatching {
                if (session.role != AppRole.MASTER_ADMIN) {
                    throw SecurityException("Only Master Admin can enable or pause a school.")
                }
                val index = loadIndexInternal()
                val existing = index.schools.firstOrNull { it.schoolId == schoolId }
                    ?: throw IllegalStateException("School not found.")
                val updated = existing.copy(isActive = active)
                val ws = loadSchoolWorkspaceInternal(schoolId) ?: SchoolWorkspaceData(updated)
                writeSchoolWorkspaceInternal(ws.copy(school = updated))
                writeIndexInternal(
                    index.copy(schools = index.schools.map { if (it.schoolId == schoolId) updated else it })
                )
                updated
            }
        }

    fun deleteSchool(session: MultiSchoolUser, schoolId: String): Result<Unit> = synchronized(lock) {
        runCatching {
            if (session.role != AppRole.MASTER_ADMIN) {
                throw SecurityException("Only Master Admin can delete a school.")
            }
            val index = loadIndexInternal()
            val remainingSchools = index.schools.filterNot { it.schoolId == schoolId }
            val remainingCreds = index.credentials.filter { it.isMasterBuiltin || it.schoolId != schoolId }
            writeIndexInternal(SchoolsIndexDocument(remainingSchools, remainingCreds))
            backend.delete(schoolFilePath(schoolId))
            Unit
        }
    }

    fun assignPorichalok(
        session: MultiSchoolUser,
        schoolId: String,
        name: String,
        userId: String,
        password: String,
        phone: String = ""
    ): Result<SchoolRecord> = synchronized(lock) {
        runCatching {
            if (session.role != AppRole.MASTER_ADMIN) {
                throw SecurityException("Only Master Admin can assign a school's Porichalok.")
            }
            val cleanName = name.trim().take(100)
            val cleanUserId = userId.trim().take(80)
            val cleanPhone = phone.trim().take(40)
            require(cleanName.isNotEmpty()) { "Porichalok full name is required." }
            require(cleanUserId.isNotEmpty()) { "Porichalok User ID is required." }
            require(!PasswordHasher.verifyMasterAdminId(cleanUserId)) {
                "This User ID is reserved for Master Admin."
            }

            val index = loadIndexInternal()
            val school = index.schools.firstOrNull { it.schoolId == schoolId }
                ?: throw IllegalStateException("School not found.")

            val conflict = index.credentials.firstOrNull {
                !it.isMasterBuiltin && it.userId == cleanUserId &&
                    !(it.role == AppRole.PORICHALOK && it.schoolId == schoolId)
            }
            if (conflict != null) {
                throw IllegalArgumentException("User ID '$cleanUserId' is already assigned to ${conflict.schoolName}.")
            }

            val existingPorichalokCred = index.credentials.firstOrNull {
                it.role == AppRole.PORICHALOK && it.schoolId == schoolId
            }
            if (existingPorichalokCred == null || existingPorichalokCred.userId != cleanUserId) {
                require(password.length >= 4) { "Password must be at least 4 characters." }
            }

            val newSalt: String
            val newHash: String
            if (password.isNotEmpty()) {
                require(password.length >= 4) { "Password must be at least 4 characters." }
                newSalt = PasswordHasher.generateSaltHex()
                newHash = PasswordHasher.hashPassword(password, newSalt)
            } else {
                newSalt = existingPorichalokCred!!.saltHex
                newHash = existingPorichalokCred.passwordHashHex
            }

            val newCred = LocalCredentialRecord(
                userId = cleanUserId,
                saltHex = newSalt,
                passwordHashHex = newHash,
                displayName = cleanName,
                role = AppRole.PORICHALOK,
                schoolId = schoolId,
                schoolName = school.schoolName,
                phoneOrEmail = cleanPhone,
                isActive = true
            )

            val updatedCreds = index.credentials.filterNot {
                !it.isMasterBuiltin && it.role == AppRole.PORICHALOK && it.schoolId == schoolId
            } + newCred

            val updatedSchool = school.copy(
                directorUid = "dir_$cleanUserId",
                directorUserId = cleanUserId,
                directorName = cleanName,
                directorPhone = cleanPhone
            )
            val ws = loadSchoolWorkspaceInternal(schoolId) ?: SchoolWorkspaceData(updatedSchool)
            writeSchoolWorkspaceInternal(ws.copy(school = updatedSchool))
            writeIndexInternal(
                SchoolsIndexDocument(
                    schools = index.schools.map { if (it.schoolId == schoolId) updatedSchool else it },
                    credentials = updatedCreds
                )
            )
            updatedSchool
        }
    }

    // ---- Porichalok & Master Admin: 1–20+ Teacher Panels per School ----

    fun upsertSchoolTeacher(
        session: MultiSchoolUser,
        schoolId: String,
        existingTeacherId: String?,
        name: String,
        teacherUserId: String,
        teacherPassword: String,
        subject: String,
        phone: String,
        qualification: String,
        isActive: Boolean = true
    ): Result<SchoolTeacherRecord> = synchronized(lock) {
        runCatching {
            requirePorichalokOrMasterForSchool(session, schoolId)
            val cleanName = name.trim().take(100)
            val cleanUserId = teacherUserId.trim().take(80)
            val cleanSubject = subject.trim().take(80)
            val cleanPhone = phone.trim().take(40)
            val cleanQual = qualification.trim().take(80)
            require(cleanName.isNotEmpty()) { "Teacher name is required." }
            require(cleanUserId.isNotEmpty()) { "Teacher login User ID is required." }
            require(!PasswordHasher.verifyMasterAdminId(cleanUserId)) {
                "This User ID is reserved for Master Admin."
            }

            val index = loadIndexInternal()
            val school = index.schools.firstOrNull { it.schoolId == schoolId }
                ?: throw IllegalStateException("School not found.")
            val ws = loadSchoolWorkspaceInternal(schoolId) ?: SchoolWorkspaceData(school)
            val existingTeacher = existingTeacherId?.takeIf { it.isNotBlank() }?.let { tid ->
                ws.teachers.firstOrNull { it.id == tid }
            }

            val existingCredForTeacher = existingTeacher?.userId?.takeIf { it.isNotBlank() }?.let { oldId ->
                index.credentials.firstOrNull {
                    !it.isMasterBuiltin && it.userId == oldId && it.schoolId == schoolId && it.role == AppRole.TEACHER_ADMIN
                }
            }

            val conflict = index.credentials.firstOrNull {
                !it.isMasterBuiltin && it.userId == cleanUserId && it != existingCredForTeacher
            }
            if (conflict != null) {
                throw IllegalArgumentException("User ID '$cleanUserId' is already in use. Choose a unique Teacher User ID.")
            }

            if (existingCredForTeacher == null) {
                require(teacherPassword.length >= 4) { "Teacher password must be at least 4 characters." }
            }

            val saltHex: String
            val hashHex: String
            if (teacherPassword.isNotEmpty()) {
                require(teacherPassword.length >= 4) { "Teacher password must be at least 4 characters." }
                saltHex = PasswordHasher.generateSaltHex()
                hashHex = PasswordHasher.hashPassword(teacherPassword, saltHex)
            } else {
                saltHex = existingCredForTeacher!!.saltHex
                hashHex = existingCredForTeacher.passwordHashHex
            }

            val teacherId = existingTeacher?.id ?: cleanDocId("tch_${UUID.randomUUID().toString().take(10)}", "tch")
            val nextPanelNum = existingTeacher?.panelNumber?.takeIf { it > 0 }
                ?: ((ws.teachers.maxOfOrNull { it.panelNumber } ?: ws.teachers.size) + 1)

            val savedTeacher = SchoolTeacherRecord(
                id = teacherId,
                schoolId = schoolId,
                userId = cleanUserId,
                assignmentId = existingTeacher?.assignmentId.orEmpty(),
                name = cleanName,
                emailOrPhone = cleanPhone.ifBlank { cleanUserId },
                subject = cleanSubject,
                phone = cleanPhone,
                qualification = cleanQual,
                panelNumber = nextPanelNum,
                hasLoginCredential = true,
                isActive = isActive,
                createdBy = existingTeacher?.createdBy?.ifBlank { session.userId } ?: session.userId
            )

            val updatedTeachers = if (existingTeacher == null) {
                ws.teachers + savedTeacher
            } else {
                ws.teachers.map { if (it.id == teacherId) savedTeacher else it }
            }

            val newCred = LocalCredentialRecord(
                userId = cleanUserId,
                saltHex = saltHex,
                passwordHashHex = hashHex,
                displayName = cleanName,
                role = AppRole.TEACHER_ADMIN,
                schoolId = schoolId,
                schoolName = school.schoolName,
                phoneOrEmail = cleanPhone,
                isActive = isActive
            )
            val updatedCreds = index.credentials.filterNot { it == existingCredForTeacher } + newCred

            writeSchoolWorkspaceInternal(ws.copy(teachers = updatedTeachers))
            writeIndexInternal(index.copy(credentials = updatedCreds))
            savedTeacher
        }
    }

    fun toggleTeacherActive(
        session: MultiSchoolUser,
        schoolId: String,
        teacherId: String,
        active: Boolean
    ): Result<SchoolTeacherRecord> = synchronized(lock) {
        runCatching {
            requirePorichalokOrMasterForSchool(session, schoolId)
            val index = loadIndexInternal()
            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            val target = ws.teachers.firstOrNull { it.id == teacherId }
                ?: throw IllegalStateException("Teacher record not found in this school.")
            val updated = target.copy(isActive = active)
            val updatedCreds = index.credentials.map { cred ->
                if (!cred.isMasterBuiltin && cred.schoolId == schoolId &&
                    cred.role == AppRole.TEACHER_ADMIN && cred.userId == target.userId
                ) {
                    cred.copy(isActive = active)
                } else {
                    cred
                }
            }
            writeSchoolWorkspaceInternal(ws.copy(teachers = ws.teachers.map { if (it.id == teacherId) updated else it }))
            writeIndexInternal(index.copy(credentials = updatedCreds))
            updated
        }
    }

    fun deleteTeacher(
        session: MultiSchoolUser,
        schoolId: String,
        teacherId: String
    ): Result<Unit> = synchronized(lock) {
        runCatching {
            requirePorichalokOrMasterForSchool(session, schoolId)
            val index = loadIndexInternal()
            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            val target = ws.teachers.firstOrNull { it.id == teacherId } ?: return@runCatching
            val updatedCreds = index.credentials.filterNot { cred ->
                !cred.isMasterBuiltin && cred.schoolId == schoolId &&
                    cred.role == AppRole.TEACHER_ADMIN && cred.userId == target.userId
            }
            writeSchoolWorkspaceInternal(ws.copy(teachers = ws.teachers.filterNot { it.id == teacherId }))
            writeIndexInternal(index.copy(credentials = updatedCreds))
        }
    }

    // ---- Students, Attendance & Notices (Strictly Scoped per School) ----

    fun upsertSchoolStudent(
        session: MultiSchoolUser,
        schoolId: String,
        student: SchoolStudentRecord
    ): Result<SchoolStudentRecord> = synchronized(lock) {
        runCatching {
            requireStaffForSchool(session, schoolId)
            val cleanName = student.name.trim().take(100)
            val cleanRoll = student.roll.trim().take(30)
            val cleanClass = student.className.trim().take(40)
            val cleanSection = student.section.trim().take(40)
            val cleanCode = student.idCardCode.trim().take(120)
            val cleanPhone = student.parentPhone.trim().take(30)
            require(cleanName.isNotEmpty()) { "Student name is required." }
            require(cleanRoll.isNotEmpty()) { "Roll number is required." }
            require(cleanClass.isNotEmpty()) { "Class is required." }
            require(cleanCode.isNotEmpty()) { "ID card code is required." }
            require(cleanPhone.isNotEmpty()) { "Parent phone number is required." }

            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            val allowedClasses = ws.school.resolvedClasses
            require(cleanClass in allowedClasses) {
                "${ws.school.schoolName} supports only: ${allowedClasses.joinToString(", ")}."
            }
            val studentId = student.id.trim().takeIf { it.isNotBlank() }
                ?: cleanDocId("stu_${cleanRoll}_${UUID.randomUUID().toString().take(8)}", "stu")
            val saved = student.copy(
                id = studentId,
                schoolId = schoolId,
                name = cleanName,
                roll = cleanRoll,
                className = cleanClass,
                section = cleanSection,
                idCardCode = cleanCode,
                parentPhone = cleanPhone,
                guardianName = student.guardianName.trim().take(100),
                bloodGroup = student.bloodGroup.trim().take(10).ifBlank { "O+" }
            )
            val exists = ws.students.any { it.id == studentId }
            val nextList = if (exists) {
                ws.students.map { if (it.id == studentId) saved else it }
            } else {
                ws.students + saved
            }
            writeSchoolWorkspaceInternal(ws.copy(students = nextList))
            saved
        }
    }

    fun deleteSchoolStudent(
        session: MultiSchoolUser,
        schoolId: String,
        studentId: String
    ): Result<Unit> = synchronized(lock) {
        runCatching {
            requirePorichalokOrMasterForSchool(session, schoolId)
            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            writeSchoolWorkspaceInternal(ws.copy(students = ws.students.filterNot { it.id == studentId }))
        }
    }

    fun createAttendanceRecord(
        session: MultiSchoolUser,
        schoolId: String,
        student: SchoolStudentRecord,
        date: String,
        time: String,
        status: String
    ): Result<SchoolAttendanceRecord> = synchronized(lock) {
        runCatching {
            requireStaffForSchool(session, schoolId)
            require(student.schoolId == schoolId) { "Student does not belong to this school." }
            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            val safeDate = date.trim().take(20)
            val recordId = cleanDocId("att_${safeDate}_${student.id}", "att")
            val existing = ws.attendanceRecords.firstOrNull { it.id == recordId }
            if (existing != null) return@runCatching existing

            val safeStatus = if (status in listOf("Present", "Late", "Absent")) status else "Present"
            val created = SchoolAttendanceRecord(
                id = recordId,
                schoolId = schoolId,
                studentId = student.id,
                studentName = student.name,
                roll = student.roll,
                className = student.className,
                idCardCode = student.idCardCode,
                parentPhone = student.parentPhone,
                date = safeDate,
                time = time.trim().take(30),
                status = safeStatus,
                scannedBy = session.userId,
                scannedByName = session.name.ifBlank { session.userId },
                smsSent = false,
                smsStatusNote = "Sending SIM SMS..."
            )
            writeSchoolWorkspaceInternal(ws.copy(attendanceRecords = listOf(created) + ws.attendanceRecords))
            created
        }
    }

    fun updateAttendanceSmsStatus(
        session: MultiSchoolUser,
        schoolId: String,
        recordId: String,
        smsSent: Boolean,
        statusNote: String
    ): Result<Unit> = synchronized(lock) {
        runCatching {
            requireStaffForSchool(session, schoolId)
            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            val updated = ws.attendanceRecords.map { rec ->
                if (rec.id == recordId) {
                    rec.copy(smsSent = smsSent, smsStatusNote = statusNote.trim().take(200))
                } else {
                    rec
                }
            }
            writeSchoolWorkspaceInternal(ws.copy(attendanceRecords = updated))
        }
    }

    fun upsertSchoolNotice(
        session: MultiSchoolUser,
        schoolId: String,
        notice: SchoolNoticeRecord
    ): Result<SchoolNoticeRecord> = synchronized(lock) {
        runCatching {
            requireStaffForSchool(session, schoolId)
            val cleanTitle = notice.title.trim().take(160)
            val cleanBody = notice.body.trim().take(1000)
            require(cleanTitle.isNotEmpty()) { "Notice title is required." }
            require(cleanBody.isNotEmpty()) { "Notice details are required." }

            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            val noticeId = notice.id.trim().takeIf { it.isNotBlank() }
                ?: cleanDocId("nt_${UUID.randomUUID().toString().take(10)}", "nt")
            val saved = notice.copy(
                id = noticeId,
                schoolId = schoolId,
                title = cleanTitle,
                body = cleanBody,
                category = notice.category.trim().take(40).ifBlank { "General" }
            )
            val exists = ws.notices.any { it.id == noticeId }
            val next = if (exists) {
                ws.notices.map { if (it.id == noticeId) saved else it }
            } else {
                listOf(saved) + ws.notices
            }
            writeSchoolWorkspaceInternal(ws.copy(notices = next))
            saved
        }
    }

    fun deleteSchoolNotice(
        session: MultiSchoolUser,
        schoolId: String,
        noticeId: String
    ): Result<Unit> = synchronized(lock) {
        runCatching {
            requirePorichalokOrMasterForSchool(session, schoolId)
            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            writeSchoolWorkspaceInternal(ws.copy(notices = ws.notices.filterNot { it.id == noticeId }))
        }
    }

    fun saveSchoolAcademicBundle(
        session: MultiSchoolUser,
        schoolId: String,
        bundle: SchoolAcademicBundle
    ): Result<SchoolWorkspaceData> = synchronized(lock) {
        runCatching {
            requireStaffForSchool(session, schoolId)
            val ws = loadSchoolWorkspaceInternal(schoolId)
                ?: throw IllegalStateException("School workspace not found.")
            val nextLogo = bundle.schoolConfig?.customLogoUri?.trim().orEmpty()
                .ifBlank { SchoolVisualResources.defaultLogoUriForSchool(schoolId) }
            val nextBanner = bundle.heroBannerUri.trim()
                .ifBlank { SchoolVisualResources.defaultBannerUriForSchool(schoolId) }
            val updatedSchool = if (ws.school.logoUri != nextLogo || ws.school.bannerUri != nextBanner) {
                ws.school.copy(logoUri = nextLogo, bannerUri = nextBanner)
            } else {
                ws.school
            }
            val updated = ws.copy(school = updatedSchool, academicBundle = bundle)
            writeSchoolWorkspaceInternal(updated)
            if (updatedSchool != ws.school) {
                val index = loadIndexInternal()
                writeIndexInternal(
                    index.copy(schools = index.schools.map { if (it.schoolId == schoolId) updatedSchool else it })
                )
            }
            updated
        }
    }

    // ---- Per-School Academic Bundle Initialization & Pure-Kotlin JSON ----

    private fun buildSeededMkghsBundle(school: SchoolRecord): SchoolAcademicBundle {
        val snap = SchoolRepository().exportAcademicSnapshot()
        val cfg = SchoolProfileConfig(
            schoolShortNameBn = "মোগলবাসা স্কুল",
            schoolShortNameEn = "Mogolbasa School",
            schoolFullNameBn = "মোগলবাসা কিন্ডারগার্টেন গার্ডেন স্কুল",
            schoolFullNameEn = school.schoolName,
            schoolCodePrefix = "MKGS",
            locationShortBn = "কুড়িগ্রাম",
            locationShortEn = school.address.ifBlank { "Kurigram" },
            eiinNumber = school.schoolCode,
            establishedYear = "2008",
            customLogoUri = SchoolVisualResources.URI_MOGOLBASA_LOGO
        )
        return SchoolAcademicBundle(
            examRoutines = snap.examRoutines,
            syllabi = snap.syllabi,
            results = snap.results,
            admitCards = snap.admitCards,
            admissions = listOf(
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
            ),
            fees = snap.fees,
            feeReceipts = emptyList(),
            attendanceScans = emptyList(),
            academicEvents = defaultEventsCatalog(),
            portalTeachers = snap.teachers,
            portalStudents = snap.students,
            portalNotices = listOf(
                NoticeItem("not1", "বার্ষিক পরীক্ষা ২০২৬-এর চূড়ান্ত সময়সূচি ও প্রবেশপত্র প্রকাশ", "Final Schedule & Admit Cards for Annual Exam 2026", "আগামী ১ ডিসেম্বর থেকে Play–১০ম শ্রেণির বার্ষিক পরীক্ষা শুরু হবে।", "Annual exams for Play–Class 10 begin December 1.", "২৭ নভেম্বর, ২০২৬", "27 Nov, 2026", "পরীক্ষা", "Exam", true),
                NoticeItem("not2", "নতুন শিক্ষাবর্ষে ভর্তি আবেদন সংক্রান্ত জরুরি বিজ্ঞপ্তি", "Urgent Admission Notice for Upcoming Academic Year", "প্লে/নার্সারি থেকে ৯ম শ্রেণি পর্যন্ত অনলাইন ও অফলাইন ভর্তি ফরম বিতরণ শুরু হয়েছে।", "Online and campus admission forms from Play to Class 9 are now open.", "২৪ নভেম্বর, ২০২৬", "24 Nov, 2026", "ভর্তি", "Admission", false)
            ),
            schoolConfig = cfg,
            heroBadgeBn = "স্বীকৃতিপ্রাপ্ত শিক্ষা প্রতিষ্ঠান (১ম-১০ম শ্রেণি) • ১০০% পাশের হার",
            heroBadgeEn = "Accredited Institution (Class 1–10) • 100% Pass Rate",
            heroTitleBn = "স্বাগতম ${cfg.schoolFullNameBn}",
            heroTitleEn = "Welcome to ${school.schoolName}",
            heroTaglineBn = "আধুনিক, নৈতিক ও সৃজনশীল শিক্ষার আলোকিত ক্যাম্পাস — প্রতিটি শিক্ষার্থীর মেধা বিকাশে প্রতিশ্রুতিবদ্ধ",
            heroTaglineEn = "A luminous campus of modern, moral & creative education — committed to nurturing every learner",
            heroBannerUri = SchoolVisualResources.URI_MOGOLBASA_BANNER,
            principalNameBn = "মো: আলম মিয়া",
            principalNameEn = school.directorName.ifBlank { "Md. Alam Mia" },
            principalDesignationBn = "অধ্যক্ষ ও পরিচালক • এম.এ, বি.এড (প্রথম শ্রেণি)",
            principalDesignationEn = "Principal & Director",
            contactAddressBn = school.address.ifBlank { "মোগলবাসা বাজার রোড, সদর, কুড়িগ্রাম - ৫৬০০" },
            contactAddressEn = school.address.ifBlank { "Kurigram Sadar, Kurigram" },
            contactOfficePhone = school.directorPhone.ifBlank { "+880 1711-002233" },
            statStudents = "1,500+",
            statTeachers = "50+",
            statPassRate = "100%",
            statCampusAreaBn = "50 শতক",
            statCampusAreaEn = "50 Decimals",
            smsSenderId = "${cfg.safeCodePrefix}-SCHOOL"
        )
    }

    private fun buildFreshSchoolBundle(school: SchoolRecord): SchoolAcademicBundle {
        val cleanName = school.schoolName.ifBlank { "School Portal" }
        val derivedPrefix = cleanName.split(Regex("\\s+"))
            .mapNotNull { part -> part.firstOrNull()?.takeIf { it.isLetterOrDigit() } }
            .joinToString("")
            .uppercase()
            .ifBlank { "SCH" }
            .take(8)
        val shortName = cleanName.take(36)
        val directorDisplay = school.directorName.ifBlank { "School Porichalok" }
        val cfg = SchoolProfileConfig(
            schoolShortNameBn = shortName,
            schoolShortNameEn = shortName,
            schoolFullNameBn = cleanName,
            schoolFullNameEn = cleanName,
            schoolCodePrefix = derivedPrefix,
            locationShortBn = school.address.take(40).ifBlank { "ক্যাম্পাস" },
            locationShortEn = school.address.take(40).ifBlank { "Campus" },
            eiinNumber = school.schoolCode,
            establishedYear = "2026",
            customLogoUri = school.logoUri.ifBlank { SchoolVisualResources.defaultLogoUriForSchool(school.schoolId) },
            supportedClasses = school.resolvedClasses
        )
        return SchoolAcademicBundle(
            examRoutines = emptyList(),
            syllabi = emptyList(),
            results = emptyList(),
            admitCards = emptyList(),
            admissions = emptyList(),
            fees = defaultFeeCatalogRecords(),
            feeReceipts = emptyList(),
            attendanceScans = emptyList(),
            academicEvents = defaultEventsCatalog(),
            portalTeachers = emptyList(),
            portalStudents = emptyList(),
            portalNotices = listOf(
                NoticeItem(
                    id = "not_${school.schoolId}_welcome",
                    titleBn = "$cleanName ডিজিটাল পোর্টাল চালু হয়েছে",
                    titleEn = "$cleanName Digital Academic Portal Active",
                    bodyBn = "এই স্কুলের ভর্তি, প্রবেশপত্র, রুটিন, সিলেবাস, ফলাফল ও উপস্থিতি সম্পূর্ণ পৃথকভাবে সংরক্ষিত।",
                    bodyEn = "All admissions, admit cards, routines, syllabi, results, and attendance for $cleanName are stored in its own isolated school file.",
                    dateBn = "আজ",
                    dateEn = "Today",
                    categoryBn = "প্রশাসন",
                    categoryEn = "Admin",
                    isUrgent = false
                )
            ),
            schoolConfig = cfg,
            heroBadgeBn = "$cleanName • EIIN: ${school.schoolCode}",
            heroBadgeEn = "$cleanName • EIIN: ${school.schoolCode}",
            heroTitleBn = "স্বাগতম $cleanName",
            heroTitleEn = "Welcome to $cleanName",
            heroTaglineBn = "আধুনিক ও মানসম্মত শিক্ষার স্বতন্ত্র ডিজিটাল ক্যাম্পাস পোর্টাল",
            heroTaglineEn = "Dedicated digital campus & academic portal for $cleanName",
            heroBannerUri = school.bannerUri.ifBlank { SchoolVisualResources.defaultBannerUriForSchool(school.schoolId) },
            principalNameBn = directorDisplay,
            principalNameEn = directorDisplay,
            principalDesignationBn = "পরিচালক ও প্রধান শিক্ষক",
            principalDesignationEn = "Porichalok & Head Teacher",
            principalQuoteBn = "“প্রতিটি শিক্ষার্থীর মেধা ও নৈতিক বিকাশে আমরা প্রতিশ্রুতিবদ্ধ।”",
            principalQuoteEn = "“Committed to excellence, integrity, and holistic growth for every learner.”",
            principalFullMsgBn = "$cleanName-এর সকল শিক্ষার্থী ও অভিভাবকদের স্বাগতম। এই পোর্টালের মাধ্যমে ভর্তি আবেদন, পরীক্ষার রুটিন, প্রবেশপত্র, ফলাফল এবং ফি সংক্রান্ত সকল সেবা সহজে গ্রহণ করা যাবে।",
            principalFullMsgEn = "Welcome to $cleanName. Students and guardians can access online admissions, exam routines, admit cards, live results, attendance, and fee services exclusively for our school.",
            contactAddressBn = school.address,
            contactAddressEn = school.address,
            contactOfficePhone = school.directorPhone,
            contactHotline = "16245",
            contactEmergencyHelpline = school.directorPhone,
            contactEmail = "info@${derivedPrefix.lowercase()}.edu.bd",
            contactHoursBn = "শনিবার – বৃহস্পতিবার; সকাল ৯:০০ – বিকাল ৪:০০",
            contactHoursEn = "Saturday – Thursday; 9:00 AM – 4:00 PM",
            statStudents = "0+",
            statTeachers = "0+",
            statPassRate = "100%",
            statCampusAreaBn = "ক্যাম্পাস",
            statCampusAreaEn = "Main Campus",
            smsSenderId = "${cfg.safeCodePrefix}-SCHOOL"
        )
    }

    private fun buildSeededProgotiBundle(
        school: SchoolRecord,
        teachers: List<SchoolTeacherRecord>,
        students: List<SchoolStudentRecord>
    ): SchoolAcademicBundle {
        val cfg = SchoolProfileConfig(
            schoolShortNameBn = "প্রগতি মডেল স্কুল",
            schoolShortNameEn = "Progoti Model School",
            schoolFullNameBn = "প্রগতি মডেল স্কুল",
            schoolFullNameEn = school.schoolName,
            schoolCodePrefix = "PMS",
            locationShortBn = "কুড়িগ্রাম",
            locationShortEn = school.address.ifBlank { "Kurigram" },
            eiinNumber = school.schoolCode,
            establishedYear = "2016",
            customLogoUri = SchoolVisualResources.URI_PROGOTI_LOGO,
            supportedClasses = PRIMARY_KINDERGARTEN_CLASSES
        )
        val routines = listOf(
            ExamRoutineItem("pms_er_play", "Annual Examination 2026", "Play", "Section A", "বাংলা ও ছড়া", "Bangla & Rhymes", "০১ ডিসেম্বর, ২০২৬", "01 Dec 2026", "মঙ্গলবার", "Tuesday", "09:30 AM", "11:00 AM", "রংধনু কক্ষ-১", "Rainbow Room 1", "Oral & Picture", "Color pencils required.", true),
            ExamRoutineItem("pms_er_kg", "Annual Examination 2026", "KG", "Section A", "ইংরেজি ও গণিত", "English & Math", "০২ ডিসেম্বর, ২০২৬", "02 Dec 2026", "বুধবার", "Wednesday", "09:30 AM", "11:30 AM", "প্রগতি কক্ষ-২", "Progoti Room 2", "Written & Oral", "Bring Admit Card.", true),
            ExamRoutineItem("pms_er_c1", "Annual Examination 2026", "Class 1", "Section A", "বাংলা", "Bangla", "০৩ ডিসেম্বর, ২০২৬", "03 Dec 2026", "বৃহস্পতিবার", "Thursday", "10:00 AM", "12:00 PM", "ভবন-ক, ১০১", "Room 101", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("pms_er_c2", "Annual Examination 2026", "Class 2", "Section A", "গণিত", "Mathematics", "০৫ ডিসেম্বর, ২০২৬", "05 Dec 2026", "শনিবার", "Saturday", "10:00 AM", "12:00 PM", "ভবন-ক, ১০২", "Room 102", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("pms_er_c3", "Annual Examination 2026", "Class 3", "Section A", "ইংরেজি", "English", "০৬ ডিসেম্বর, ২০২৬", "06 Dec 2026", "রবিবার", "Sunday", "10:00 AM", "12:30 PM", "ভবন-ক, ১০৩", "Room 103", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("pms_er_c4", "Annual Examination 2026", "Class 4", "Section A", "প্রাথমিক বিজ্ঞান", "Elementary Science", "০৭ ডিসেম্বর, ২০২৬", "07 Dec 2026", "সোমবার", "Monday", "10:00 AM", "12:30 PM", "ভবন-ক, ১০৪", "Room 104", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("pms_er_c5", "Annual Examination 2026", "Class 5", "Section A", "গণিত ও বাংলা", "Math & Bangla", "০৮ ডিসেম্বর, ২০২৬", "08 Dec 2026", "মঙ্গলবার", "Tuesday", "10:00 AM", "12:30 PM", "হল রুম-১", "Main Hall 1", "Written", "Arrive 15 mins early.", true)
        )
        val syllabi = listOf(
            SyllabusItem("pms_sy_play", "Play", "বাংলা ও ছড়া", "Bangla & Rhymes", "Annual 2026", "স্বরবর্ণ চেনা, ৪টি ছড়া ও রঙ করা", "Picture alphabet, 4 rhymes & coloring", "মৌখিক মূল্যায়ন", "Oral & playful assessment", true),
            SyllabusItem("pms_sy_kg", "KG", "ইংরেজি ও গণিত", "English & Math", "Annual 2026", "A–Z Phonics, ১–৫০ গণনা ও সহজ যোগ", "A–Z Phonics, 1–50 Counting & Simple Addition", "শ্রেণি অনুশীলন", "Activity workbook", true),
            SyllabusItem("pms_sy_c1", "Class 1", "আমার বাংলা বই", "Bangla", "Annual 2026", "স্বরবর্ণ-ব্যঞ্জনবর্ণ, ছোট গল্প ও হাতের লেখা", "Vowels, consonants, short stories & handwriting", "নিয়মিত অনুশীলন", "Daily writing drill", true),
            SyllabusItem("pms_sy_c2", "Class 2", "প্রাথমিক গণিত", "Mathematics", "Annual 2026", "যোগ, বিয়োগ, ১–১০ নামতা ও স্থানীয় মান", "Addition, subtraction, tables 1–10 & place value", "ওয়ার্কশিট", "Weekly worksheet", true),
            SyllabusItem("pms_sy_c3", "Class 3", "English For Today", "English", "Annual 2026", "Units 1–10, Vocabulary & Simple Sentences", "Units 1–10, Vocabulary & Simple Sentences", "পঠন অভ্যাস", "Reading & spelling test", true),
            SyllabusItem("pms_sy_c4", "Class 4", "প্রাথমিক বিজ্ঞান", "Science", "Annual 2026", "উদ্ভিদ ও প্রাণী, স্বাস্থ্যবিধি ও আমাদের পরিবেশ", "Plants & animals, hygiene & environment", "চিত্র অঙ্কন", "Diagram workbook", true),
            SyllabusItem("pms_sy_c5", "Class 5", "গণিত ও ইংরেজি", "Math & English", "Annual 2026", "ভগ্নাংশ, শতকরা, গড়, Grammar ও Paragraph", "Fractions, percentage, average, Grammar & Paragraph", "মডেল টেস্ট", "Primary completion prep", true)
        )
        val admitCards = listOf(
            AdmitCardItem("pms_ac_play", "PMS-2026-PL-101", "আয়ান হোসেন", "Ayan Hossain", "Play", "Section A", "101", "Annual Examination 2026", "2026", "01 Dec 2026 – 08 Dec 2026", "প্রগতি মডেল স্কুল মূল ক্যাম্পাস", "Progoti Model School Main Campus", "প্রবেশপত্র সাথে আনুন।", "Bring Admit Card and ID 15 mins early.", true),
            AdmitCardItem("pms_ac_kg", "PMS-2026-KG-102", "তাসনিম তাবাসসুম", "Tasnim Tabassum", "KG", "Section A", "102", "Annual Examination 2026", "2026", "01 Dec 2026 – 08 Dec 2026", "প্রগতি মডেল স্কুল মূল ক্যাম্পাস", "Progoti Model School Main Campus", "প্রবেশপত্র সাথে আনুন।", "Bring Admit Card and ID 15 mins early.", true),
            AdmitCardItem("pms_ac_c1", "PMS-2026-C1-103", "আরিফুল ইসলাম", "Ariful Islam", "Class 1", "Section A", "103", "Annual Examination 2026", "2026", "01 Dec 2026 – 08 Dec 2026", "প্রগতি মডেল স্কুল মূল ক্যাম্পাস", "Progoti Model School Main Campus", "প্রবেশপত্র সাথে আনুন।", "Bring Admit Card and ID 15 mins early.", true),
            AdmitCardItem("pms_ac_c3", "PMS-2026-C3-301", "মালিহা চৌধুরী", "Maliha Chowdhury", "Class 3", "Section A", "301", "Annual Examination 2026", "2026", "01 Dec 2026 – 08 Dec 2026", "প্রগতি মডেল স্কুল মূল ক্যাম্পাস", "Progoti Model School Main Campus", "প্রবেশপত্র সাথে আনুন।", "Bring Admit Card and ID 15 mins early.", true),
            AdmitCardItem("pms_ac_c5", "PMS-2026-C5-501", "নাফিস আহমেদ", "Nafis Ahmed", "Class 5", "Section A", "501", "Annual Examination 2026", "2026", "01 Dec 2026 – 08 Dec 2026", "প্রগতি মডেল স্কুল মূল ক্যাম্পাস", "Progoti Model School Main Campus", "প্রবেশপত্র সাথে আনুন।", "Bring Admit Card and ID 15 mins early.", true)
        )
        val results = listOf(
            StudentResultItem(
                id = "pms_res_kg",
                studentId = "PMS-2026-KG-102",
                studentNameBn = "তাসনিম তাবাসসুম",
                studentNameEn = "Tasnim Tabassum",
                roll = "102",
                className = "KG",
                section = "Section A",
                examName = "1st Term",
                subjectMarks = listOf(
                    SubjectMark("বাংলা", "Bangla", 100, 33, 94, "A+", 5.0),
                    SubjectMark("ইংরেজি", "English", 100, 33, 91, "A+", 5.0),
                    SubjectMark("গণিত", "Math", 100, 33, 96, "A+", 5.0)
                ),
                totalMarks = 281,
                totalFullMarks = 300,
                gpa = "5.00",
                grade = "A+",
                position = "1st",
                remarksBn = "চমৎকার অগ্রগতি!",
                remarksEn = "Excellent progress in KG!",
                isPublished = true
            ),
            StudentResultItem(
                id = "pms_res_c5",
                studentId = "PMS-2026-C5-501",
                studentNameBn = "নাফিস আহমেদ",
                studentNameEn = "Nafis Ahmed",
                roll = "501",
                className = "Class 5",
                section = "Section A",
                examName = "1st Term",
                subjectMarks = listOf(
                    SubjectMark("বাংলা", "Bangla", 100, 33, 88, "A+", 5.0),
                    SubjectMark("ইংরেজি", "English", 100, 33, 86, "A+", 5.0),
                    SubjectMark("গণিত", "Mathematics", 100, 33, 95, "A+", 5.0),
                    SubjectMark("বিজ্ঞান", "Science", 100, 33, 90, "A+", 5.0)
                ),
                totalMarks = 359,
                totalFullMarks = 400,
                gpa = "5.00",
                grade = "A+",
                position = "1st",
                remarksBn = "৫ম শ্রেণিতে প্রথম স্থান!",
                remarksEn = "1st Position in Class 5!",
                isPublished = true
            )
        )
        val admissions = listOf(
            AdmissionTrackingRecord(
                trackingId = "PMS-ADM-2026-01",
                studentName = "রাইয়ান করিম / Raiyan Karim",
                applyingClass = "Play",
                guardianName = "আতিকুর করিম",
                phone = "01715009911",
                submittedAt = "28 Nov 2026",
                statusEn = "Approved • Oral Interaction Scheduled",
                statusBn = "অনুমোদিত • মৌখিক সাক্ষাৎ নির্ধারিত"
            ),
            AdmissionTrackingRecord(
                trackingId = "PMS-ADM-2026-02",
                studentName = "জারা ইসলাম / Zara Islam",
                applyingClass = "Class 3",
                guardianName = "মনিরুল ইসলাম",
                phone = "01815009922",
                submittedAt = "30 Nov 2026",
                statusEn = "Under Review",
                statusBn = "পর্যালোচনাধীন"
            )
        )
        val portalTeachers = teachers.map { t ->
            TeacherItem(
                id = t.id,
                nameBn = t.name,
                nameEn = t.name,
                subjectBn = t.subject,
                subjectEn = t.subject,
                qualification = t.qualification,
                departmentBn = "প্রাথমিক",
                departmentEn = "Primary",
                phone = t.phone
            )
        }
        val portalStudents = students.map { s ->
            StudentDirectoryItem(
                id = s.id,
                studentId = s.idCardCode,
                nameBn = s.name,
                nameEn = s.name,
                className = s.className,
                classBn = s.className,
                classEn = s.className,
                section = s.section,
                roll = s.roll,
                bloodGroup = s.bloodGroup,
                gpa = "5.00",
                guardianNameBn = s.guardianName,
                guardianNameEn = s.guardianName,
                emergencyPhone = s.parentPhone,
                status = "Active"
            )
        }
        return SchoolAcademicBundle(
            examRoutines = routines,
            syllabi = syllabi,
            results = results,
            admitCards = admitCards,
            admissions = admissions,
            fees = defaultFeeCatalogRecords(),
            feeReceipts = emptyList(),
            attendanceScans = emptyList(),
            academicEvents = defaultEventsCatalog(),
            portalTeachers = portalTeachers,
            portalStudents = portalStudents,
            portalNotices = listOf(
                NoticeItem(
                    id = "not_pms_1",
                    titleBn = "প্রগতি মডেল স্কুল: Play – ৫ম শ্রেণির বার্ষিক পরীক্ষা ২০২৬",
                    titleEn = "Progoti Model School: Play – Class 5 Annual Exam 2026",
                    bodyBn = "আগামী ১ ডিসেম্বর থেকে Play, KG ও Class 1–5 এর বার্ষিক পরীক্ষা অনুষ্ঠিত হবে। প্রবেশপত্র পোর্টাল থেকে ডাউনলোড করুন।",
                    bodyEn = "Annual exams for Play, KG, and Class 1–5 begin December 1. Download Admit Cards from the portal.",
                    dateBn = "০২ ডিসেম্বর, ২০২৬",
                    dateEn = "02 Dec, 2026",
                    categoryBn = "পরীক্ষা",
                    categoryEn = "Exam",
                    isUrgent = true
                ),
                NoticeItem(
                    id = "not_pms_2",
                    titleBn = "নতুন শিক্ষাবর্ষে ভর্তি চলছে (Play, KG ও ১ম–৫ম শ্রেণি)",
                    titleEn = "Admissions Open for Play, KG & Class 1–5",
                    bodyBn = "প্রগতি মডেল স্কুলে Play, KG এবং ১ম থেকে ৫ম শ্রেণিতে অনলাইন ভর্তি আবেদন চলছে।",
                    bodyEn = "Online admission applications are open for Play, KG, and Class 1 through Class 5.",
                    dateBn = "০১ ডিসেম্বর, ২০২৬",
                    dateEn = "01 Dec, 2026",
                    categoryBn = "ভর্তি",
                    categoryEn = "Admission",
                    isUrgent = false
                )
            ),
            schoolConfig = cfg,
            heroBadgeBn = "স্বীকৃতিপ্রাপ্ত প্রাইমারি ও কেজি প্রতিষ্ঠান (Play – ৫ম শ্রেণি)",
            heroBadgeEn = "Accredited KG & Primary School (Play – Class 5)",
            heroTitleBn = "স্বাগতম প্রগতি মডেল স্কুল",
            heroTitleEn = "Welcome to Progoti Model School",
            heroTaglineBn = "Play, KG ও ১ম–৫ম শ্রেণির আনন্দময়, নৈতিক ও সৃজনশীল শিক্ষার আধুনিক ক্যাম্পাস",
            heroTaglineEn = "Joyful, moral & creative early education campus dedicated exclusively to Play, KG & Class 1–5",
            heroBannerUri = SchoolVisualResources.URI_PROGOTI_BANNER,
            principalNameBn = school.directorName.ifBlank { "মো: রেজাউল করিম" },
            principalNameEn = school.directorName.ifBlank { "Md. Rezaul Karim" },
            principalDesignationBn = "পরিচালক ও প্রধান শিক্ষক • প্রগতি মডেল স্কুল",
            principalDesignationEn = "Porichalok & Head Teacher • Progoti Model School",
            principalQuoteBn = "“শিশুর ভিত্তি মজবুত হলেই আগামীর পথ আলোকিত হয়।”",
            principalQuoteEn = "“A joyful and strong foundation in Play through Class 5 lights every child's future.”",
            principalFullMsgBn = "প্রিয় অভিভাবক ও স্নেহের শিক্ষার্থীবৃন্দ, প্রগতি মডেল স্কুলে স্বাগতম। আমাদের স্কুলে Play, KG থেকে শুরু করে ১ম–৫ম শ্রেণি পর্যন্ত যত্নশীল ও আনন্দময় পাঠদান পরিচালিত হয়। এই পোর্টালের মাধ্যমে ভর্তি, প্রবেশপত্র, রুটিন, সিলেবাস, ফলাফল ও উপস্থিতির সকল সেবা পাবেন।",
            principalFullMsgEn = "Welcome to Progoti Model School. Dedicated exclusively to Play, KG, and Class 1–5, we provide caring foundational learning along with full digital admission, admit cards, routines, syllabi, results, attendance, and fee services.",
            contactAddressBn = "প্রগতি মডেল স্কুল রোড, সদর, কুড়িগ্রাম - ৫৬০০",
            contactAddressEn = school.address.ifBlank { "Kurigram Sadar, Kurigram" },
            contactOfficePhone = school.directorPhone,
            contactHotline = "16245",
            contactEmergencyHelpline = school.directorPhone,
            contactEmail = "info@progotimodelschool.edu.bd",
            contactHoursBn = "শনিবার – বৃহস্পতিবার; সকাল ৮:৩০ – দুপুর ১:৩০",
            contactHoursEn = "Saturday – Thursday; 8:30 AM – 1:30 PM",
            statStudents = "420+",
            statTeachers = "${teachers.size}+",
            statPassRate = "100%",
            statCampusAreaBn = "ক্যাম্পাস",
            statCampusAreaEn = "Main Campus",
            smsSenderId = "PMS-SCHOOL"
        )
    }

    private fun buildSeededMedhaBikashBundle(
        school: SchoolRecord,
        teachers: List<SchoolTeacherRecord>,
        students: List<SchoolStudentRecord>
    ): SchoolAcademicBundle {
        val cfg = SchoolProfileConfig(
            schoolShortNameBn = "মেধা বিকাশ মডেল স্কুল",
            schoolShortNameEn = "Medha Bikash Model School",
            schoolFullNameBn = "মেধা বিকাশ মডেল স্কুল",
            schoolFullNameEn = "Medha Bikash Model School",
            schoolCodePrefix = "MBMS",
            locationShortBn = "মোগলবাসা বাজার, কুড়িগ্রাম সদর",
            locationShortEn = "Mogolbasha, Kurigram, Rangpur",
            eiinNumber = "483463",
            establishedYear = "2023",
            customLogoUri = SchoolVisualResources.URI_MEDHA_BIKASH_LOGO,
            supportedClasses = PRIMARY_KINDERGARTEN_CLASSES
        )
        val routines = listOf(
            ExamRoutineItem("mbms_er_play", "Annual Evaluation 2026", "Play", "Section A", "বাংলা, ছড়া ও আরবি", "Bangla, Rhymes & Arabic", "০১ ডিসেম্বর, ২০২৬", "01 Dec 2026", "মঙ্গলবার", "Tuesday", "09:30 AM", "11:00 AM", "কক্ষ-১", "Room 1", "Oral & Activity", "Bring color pencils.", true),
            ExamRoutineItem("mbms_er_kg", "Annual Evaluation 2026", "KG", "Section A", "Spoken English ও গণিত", "Spoken English & Math", "০২ ডিসেম্বর, ২০২৬", "02 Dec 2026", "বুধবার", "Wednesday", "09:30 AM", "11:30 AM", "কক্ষ-২", "Room 2", "Written & Oral", "Bring Admit Card.", true),
            ExamRoutineItem("mbms_er_c1", "Annual Evaluation 2026", "Class 1", "Section A", "বাংলা ও আরবি", "Bangla & Arabic", "০৩ ডিসেম্বর, ২০২৬", "03 Dec 2026", "বৃহস্পতিবার", "Thursday", "10:00 AM", "12:00 PM", "কক্ষ-৩", "Room 3", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("mbms_er_c2", "Annual Evaluation 2026", "Class 2", "Section A", "গণিত", "Mathematics", "০৫ ডিসেম্বর, ২০২৬", "05 Dec 2026", "শনিবার", "Saturday", "10:00 AM", "12:00 PM", "কক্ষ-৪", "Room 4", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("mbms_er_c3", "Annual Evaluation 2026", "Class 3", "Section A", "Spoken & General English", "Spoken & General English", "০৬ ডিসেম্বর, ২০২৬", "06 Dec 2026", "রবিবার", "Sunday", "10:00 AM", "12:30 PM", "কক্ষ-৫", "Room 5", "Written & Oral", "Bring Admit Card.", true),
            ExamRoutineItem("mbms_er_c4", "Annual Evaluation 2026", "Class 4", "Section A", "প্রাথমিক বিজ্ঞান ও আরবি", "Science & Arabic", "০৭ ডিসেম্বর, ২০২৬", "07 Dec 2026", "সোমবার", "Monday", "10:00 AM", "12:30 PM", "কক্ষ-৬", "Room 6", "Written", "Bring Admit Card.", true),
            ExamRoutineItem("mbms_er_c5", "Annual Evaluation 2026", "Class 5", "Section A", "গণিত ও ইংরেজি", "Math & English", "০৮ ডিসেম্বর, ২০২৬", "08 Dec 2026", "মঙ্গলবার", "Tuesday", "10:00 AM", "12:30 PM", "মূল হল কক্ষ", "Main Hall", "Written", "Arrive 15 mins early.", true)
        )
        val syllabi = listOf(
            SyllabusItem("mbms_sy_play", "Play", "বাংলা, ছড়া ও আরবি হরফ", "Bangla, Rhymes & Arabic Letters", "Annual 2026", "স্বরবর্ণ, সহজ আরবি হরফ ও ছড়া", "Alphabet, basic Arabic letters & rhymes", "মৌখিক অনুশীলন", "Oral & visual practice", true),
            SyllabusItem("mbms_sy_kg", "KG", "Spoken English ও গণিত", "Spoken English & Math", "Annual 2026", "Phonics, Everyday Spoken Words ও ১–১০০ গণনা", "Phonics, Everyday Spoken Words & Counting 1–100", "অ্যাক্টিভিটি শীট", "Activity sheet", true),
            SyllabusItem("mbms_sy_c1", "Class 1", "বাংলা ও আরবি শিক্ষা", "Bangla & Arabic Studies", "Annual 2026", "আমার বাংলা বই, আরবি হরকত ও নৈতিক শিক্ষা", "Bangla reader, Arabic harakat & moral lessons", "নিয়মিত মূল্যায়ন", "Regular evaluation", true),
            SyllabusItem("mbms_sy_c2", "Class 2", "গণিত ও স্পোকেন ইংলিশ", "Math & Spoken English", "Annual 2026", "যোগ, বিয়োগ, নামতা ও ইংরেজি কথোপকথন", "Addition, subtraction, tables & Spoken English dialogue", "সাপ্তাহিক পরীক্ষা", "Weekly assessment", true),
            SyllabusItem("mbms_sy_c3", "Class 3", "ইংরেজি, আরবি ও বিজ্ঞান", "English, Arabic & Science", "Annual 2026", "Grammar, Spoken Drills, আরবি পাঠ ও পরিবেশ পরিচিতি", "Grammar, Spoken Drills, Arabic & Science", "শ্রেণি মূল্যায়ন", "Class assessment", true),
            SyllabusItem("mbms_sy_c4", "Class 4", "গণিত ও প্রাথমিক বিজ্ঞান", "Math & Science", "Annual 2026", "গুণ, ভাগ, ভগ্নাংশ, স্বাস্থ্য ও পরিবেশ", "Multiplication, division, fractions & science", "মডেল টেস্ট", "Weekly model test", true),
            SyllabusItem("mbms_sy_c5", "Class 5", "বাংলা, গণিত, ইংরেজি ও আরবি", "Bangla, Math, English & Arabic", "Annual 2026", "পূর্ণাঙ্গ ৫ম শ্রেণির বোর্ড প্রস্তুতি ও স্পোকেন ইংলিশ", "Complete Class 5 completion syllabus & Spoken English", "সাপ্তাহিক মূল্যায়ন", "Regular weekly exams", true)
        )
        val admitCards = listOf(
            AdmitCardItem("mbms_ac_play", "MBMS-2027-PL-101", "আরিয়ান ইসলাম", "Aryan Islam", "Play", "Section A", "101", "Annual Evaluation 2026", "2026–2027", "01 Dec 2026 – 08 Dec 2026", "মেধা বিকাশ মডেল স্কুল (মোগলবাসা বাজার টাওয়ার সংলগ্ন)", "Medha Bikash Model School Campus", "পরীক্ষার ১৫ মিনিট আগে প্রবেশপত্রসহ উপস্থিত হন।", "Bring Admit Card 15 mins before evaluation.", true),
            AdmitCardItem("mbms_ac_kg", "MBMS-2027-KG-102", "মাইশা খাতুন", "Maisha Khatun", "KG", "Section A", "102", "Annual Evaluation 2026", "2026–2027", "01 Dec 2026 – 08 Dec 2026", "মেধা বিকাশ মডেল স্কুল (মোগলবাসা বাজার টাওয়ার সংলগ্ন)", "Medha Bikash Model School Campus", "পরীক্ষার ১৫ মিনিট আগে প্রবেশপত্রসহ উপস্থিত হন।", "Bring Admit Card 15 mins before evaluation.", true),
            AdmitCardItem("mbms_ac_c1", "MBMS-2027-C1-103", "তানভীর আহমেদ", "Tanvir Ahmed", "Class 1", "Section A", "103", "Annual Evaluation 2026", "2026–2027", "01 Dec 2026 – 08 Dec 2026", "মেধা বিকাশ মডেল স্কুল (মোগলবাসা বাজার টাওয়ার সংলগ্ন)", "Medha Bikash Model School Campus", "পরীক্ষার ১৫ মিনিট আগে প্রবেশপত্রসহ উপস্থিত হন।", "Bring Admit Card 15 mins before evaluation.", true),
            AdmitCardItem("mbms_ac_c3", "MBMS-2027-C3-301", "সাফওয়ান রহমান", "Safwan Rahman", "Class 3", "Section A", "301", "Annual Evaluation 2026", "2026–2027", "01 Dec 2026 – 08 Dec 2026", "মেধা বিকাশ মডেল স্কুল (মোগলবাসা বাজার টাওয়ার সংলগ্ন)", "Medha Bikash Model School Campus", "পরীক্ষার ১৫ মিনিট আগে প্রবেশপত্রসহ উপস্থিত হন।", "Bring Admit Card 15 mins before evaluation.", true),
            AdmitCardItem("mbms_ac_c5", "MBMS-2027-C5-501", "সুমাইয়া আক্তার", "Sumaiya Akter", "Class 5", "Section A", "501", "Annual Evaluation 2026", "2026–2027", "01 Dec 2026 – 08 Dec 2026", "মেধা বিকাশ মডেল স্কুল (মোগলবাসা বাজার টাওয়ার সংলগ্ন)", "Medha Bikash Model School Campus", "পরীক্ষার ১৫ মিনিট আগে প্রবেশপত্রসহ উপস্থিত হন।", "Bring Admit Card 15 mins before evaluation.", true)
        )
        val results = listOf(
            StudentResultItem(
                id = "mbms_res_kg",
                studentId = "MBMS-2027-KG-102",
                studentNameBn = "মাইশা খাতুন",
                studentNameEn = "Maisha Khatun",
                roll = "102",
                className = "KG",
                section = "Section A",
                examName = "Regular Evaluation",
                subjectMarks = listOf(
                    SubjectMark("বাংলা", "Bangla", 100, 33, 95, "A+", 5.0),
                    SubjectMark("স্পোকেন ইংলিশ", "Spoken English", 100, 33, 93, "A+", 5.0),
                    SubjectMark("আরবি ও গণিত", "Arabic & Math", 100, 33, 96, "A+", 5.0)
                ),
                totalMarks = 284,
                totalFullMarks = 300,
                gpa = "5.00",
                grade = "A+",
                position = "1st",
                remarksBn = "চমৎকার পারফরম্যান্স!",
                remarksEn = "Outstanding performance!",
                isPublished = true
            ),
            StudentResultItem(
                id = "mbms_res_c5",
                studentId = "MBMS-2027-C5-501",
                studentNameBn = "সুমাইয়া আক্তার",
                studentNameEn = "Sumaiya Akter",
                roll = "501",
                className = "Class 5",
                section = "Section A",
                examName = "Regular Evaluation",
                subjectMarks = listOf(
                    SubjectMark("বাংলা", "Bangla", 100, 33, 91, "A+", 5.0),
                    SubjectMark("ইংরেজি ও স্পোকেন", "English & Spoken", 100, 33, 92, "A+", 5.0),
                    SubjectMark("গণিত", "Mathematics", 100, 33, 96, "A+", 5.0),
                    SubjectMark("আরবি শিক্ষা", "Arabic Education", 100, 33, 94, "A+", 5.0)
                ),
                totalMarks = 373,
                totalFullMarks = 400,
                gpa = "5.00",
                grade = "A+",
                position = "1st",
                remarksBn = "৫ম শ্রেণিতে প্রথম স্থান!",
                remarksEn = "1st Position in Class 5!",
                isPublished = true
            )
        )
        val admissions = listOf(
            AdmissionTrackingRecord(
                trackingId = "MBMS-2027-001",
                studentName = "আরিয়ান ইসলাম / Aryan Islam",
                applyingClass = "Play",
                guardianName = "মো: জাহিদুল ইসলাম",
                phone = "01727-815188",
                submittedAt = "02 Dec 2026",
                statusEn = "2027 Admission Open (Deadline: 15/12/2026) • Birth Cert, 2 Photos, Parent NID & Phone Required",
                statusBn = "২০২৭ শিক্ষাবর্ষে ভর্তি চলমান (শেষ তারিখ: ১৫/১২/২০২৬) • জন্মনিবন্ধন, ২ কপি ছবি, অভিভাবকের NID ও মোবাইল নম্বর"
            )
        )
        val portalTeachers = teachers.map { t ->
            TeacherItem(
                id = t.id,
                nameBn = t.name,
                nameEn = t.name,
                subjectBn = t.subject,
                subjectEn = t.subject,
                qualification = t.qualification,
                departmentBn = "প্লে – পঞ্চম শ্রেণি",
                departmentEn = "Play – Class 5",
                phone = t.phone
            )
        }
        val portalStudents = students.map { s ->
            StudentDirectoryItem(
                id = s.id,
                studentId = s.idCardCode,
                nameBn = s.name,
                nameEn = s.name,
                className = s.className,
                classBn = s.className,
                classEn = s.className,
                section = s.section,
                roll = s.roll,
                bloodGroup = s.bloodGroup,
                gpa = "5.00",
                guardianNameBn = s.guardianName,
                guardianNameEn = s.guardianName,
                emergencyPhone = s.parentPhone,
                academicYear = "2027",
                status = "Active"
            )
        }
        return SchoolAcademicBundle(
            examRoutines = routines,
            syllabi = syllabi,
            results = results,
            admitCards = admitCards,
            admissions = admissions,
            fees = defaultFeeCatalogRecords(),
            feeReceipts = emptyList(),
            attendanceScans = emptyList(),
            academicEvents = listOf(
                AcademicEventItem("২০২৭ শিক্ষাবর্ষের ভর্তি আবেদনের শেষ তারিখ", "2027 Admission Application Deadline", "১৫ ডিসেম্বর, ২০২৬", "15 December 2026", "ভর্তি", "Admission"),
                AcademicEventItem("বার্ষিক মূল্যায়ন ও পরীক্ষা", "Annual Evaluation & Exams", "০১ ডিসেম্বর, ২০২৬", "01 December 2026", "পরীক্ষা", "Exam"),
                AcademicEventItem("সাংস্কৃতিক ও সহপাঠ্যক্রমিক উৎসব", "Cultural & Co-Curricular Fest", "১৬ ডিসেম্বর, ২০২৬", "16 December 2026", "সাংস্কৃতিক", "Cultural"),
                AcademicEventItem("২০২৭ নতুন শিক্ষাবর্ষ ও বই উৎসব", "2027 Academic Year & Book Festival", "০১ জানুয়ারি, ২০২৭", "01 January 2027", "উৎসব", "Festival")
            ),
            portalTeachers = portalTeachers,
            portalStudents = portalStudents,
            portalNotices = listOf(
                NoticeItem(
                    id = "not_mbms_adm_2027",
                    titleBn = "২০২৭ শিক্ষাবর্ষে ভর্তি চলমান: প্লে – পঞ্চম শ্রেণি (শেষ তারিখ: ১৫/১২/২০২৬)",
                    titleEn = "2027 Admissions Open: Play – Class 5 (Deadline: 15/12/2026)",
                    bodyBn = "প্রয়োজনীয় কাগজপত্র: শিক্ষার্থীর জন্মনিবন্ধন ফটোকপি, ২ কপি পাসপোর্ট সাইজ ছবি, অভিভাবকের NID ফটোকপি এবং অভিভাবকের মোবাইল নম্বর। যোগাযোগ: 01727-815188 | ওয়েবসাইট: bkabd.com",
                    bodyEn = "Required documents: Student birth certificate photocopy, 2 passport photos, guardian NID photocopy & mobile number. Contact: 01727-815188 | Website: bkabd.com",
                    dateBn = "০২ ডিসেম্বর, ২০২৬",
                    dateEn = "02 Dec, 2026",
                    categoryBn = "ভর্তি",
                    categoryEn = "Admission",
                    isUrgent = true
                ),
                NoticeItem(
                    id = "not_mbms_features",
                    titleBn = "মেধা বিকাশ মডেল স্কুল — সত্য ন্যায় শিক্ষা (বৈশিষ্ট্যসমূহ)",
                    titleEn = "Medha Bikash Model School — Key Campus Features",
                    bodyBn = "অভিজ্ঞ শিক্ষকমণ্ডলী, স্পোকেন ইংলিশ শিক্ষা, আরবি শিক্ষা, বিশাল খেলার মাঠ, নিরাপদ ও শৃঙ্খলাবদ্ধ পরিবেশ, নিয়মিত পরীক্ষা ও মূল্যায়ন এবং সাংস্কৃতিক ও সহপাঠ্যক্রমিক কার্যক্রম। স্কুল কোড: 483463 | EMIS: 00707021523 | প্রতিষ্ঠাকাল: ২০২৩।",
                    bodyEn = "Experienced teachers, Spoken English, Arabic education, spacious playground, safe & disciplined campus, regular evaluation, and cultural/co-curricular programs. School Code: 483463 | EMIS: 00707021523 | Est. 2023.",
                    dateBn = "০২ ডিসেম্বর, ২০২৬",
                    dateEn = "02 Dec, 2026",
                    categoryBn = "প্রতিষ্ঠান",
                    categoryEn = "Campus",
                    isUrgent = false
                )
            ),
            schoolConfig = cfg,
            heroBadgeBn = "সত্য ন্যায় শিক্ষা • প্রতিষ্ঠিত ২০২৩ • কোড: 483463 • EMIS: 00707021523",
            heroBadgeEn = "Truth, Justice & Education • Est. 2023 • Code: 483463 • EMIS: 00707021523",
            heroTitleBn = "স্বাগতম মেধা বিকাশ মডেল স্কুল",
            heroTitleEn = "Welcome to Medha Bikash Model School",
            heroTaglineBn = "প্লে – পঞ্চম শ্রেণি (২০২৭ ভর্তি চলমান, শেষ তারিখ: ১৫/১২/২০২৬) • স্পোকেন ইংলিশ, আরবি শিক্ষা ও নিরাপদ ক্যাম্পাস • bkabd.com",
            heroTaglineEn = "Play – Class 5 (2027 Admission Open, Deadline: 15/12/2026) • Spoken English, Arabic & Safe Campus • bkabd.com",
            heroBannerUri = SchoolVisualResources.URI_MEDHA_BIKASH_BANNER,
            principalNameBn = "প্রধান শিক্ষক ও পরিচালক",
            principalNameEn = "Head Teacher & Director",
            principalDesignationBn = "মেধা বিকাশ মডেল স্কুল • প্রতিষ্ঠাকাল: ২০২৩ • bkabd.com",
            principalDesignationEn = "Medha Bikash Model School • Est. 2023 • bkabd.com",
            principalQuoteBn = "“সত্য ন্যায় শিক্ষা — অভিজ্ঞ শিক্ষকমণ্ডলী, স্পোকেন ইংলিশ, আরবি শিক্ষা ও নিরাপদ পরিবেশে শিশুর পূর্ণাঙ্গ মেধা বিকাশ।”",
            principalQuoteEn = "“Truth, Justice & Education — Nurturing every child through experienced faculty, Spoken English, Arabic & safe discipline.”",
            principalFullMsgBn = "মেধা বিকাশ মডেল স্কুলে (মোগলবাসা বাজার টাওয়ার সংলগ্ন, কুড়িগ্রাম সদর) ২০২৭ শিক্ষাবর্ষে প্লে থেকে পঞ্চম শ্রেণি পর্যন্ত ভর্তি চলছে (শেষ তারিখ: ১৫/১২/২০২৬)। প্রয়োজনীয় কাগজপত্র: শিক্ষার্থীর জন্মনিবন্ধন ফটোকপি, ২ কপি পাসপোর্ট সাইজ ছবি, অভিভাবকের NID ফটোকপি ও মোবাইল নম্বর। বৈশিষ্ট্য: অভিজ্ঞ শিক্ষকমণ্ডলী, স্পোকেন ইংলিশ শিক্ষা, আরবি শিক্ষা, বিশাল খেলার মাঠ, নিরাপদ ও শৃঙ্খলাবদ্ধ পরিবেশ, নিয়মিত পরীক্ষা ও মূল্যায়ন এবং সাংস্কৃতিক ও সহপাঠ্যক্রমিক কার্যক্রম। যোগাযোগ: 01727-815188 | bkabd.com",
            principalFullMsgEn = "2027 Admissions open for Play to Class 5 (Deadline: 15/12/2026) at Medha Bikash Model School, Mogolbasha Bazar Tower Adjacent, Kurigram Sadar. Features: Experienced faculty, Spoken English, Arabic education, large playground, safe disciplined campus, regular tests, and cultural programs. Phone: 01727-815188 | bkabd.com",
            contactAddressBn = "মোগলবাসা বাজার টাওয়ার সংলগ্ন, কুড়িগ্রাম সদর",
            contactAddressEn = "Mogolbasha Bazar Tower Adjacent, Kurigram Sadar, Rangpur, Bangladesh",
            contactOfficePhone = "01727-815188",
            contactHotline = "01727-815188",
            contactEmergencyHelpline = "01727-815188",
            contactEmail = "info@bkabd.com",
            contactHoursBn = "শনিবার – বৃহস্পতিবার; সকাল ৮:৩০ – দুপুর ১:৩০ | ওয়েবসাইট: bkabd.com",
            contactHoursEn = "Saturday – Thursday; 8:30 AM – 1:30 PM | Website: bkabd.com",
            statStudents = "250+",
            statTeachers = "${teachers.size}+",
            statPassRate = "100%",
            statCampusAreaBn = "বিশাল খেলার মাঠ",
            statCampusAreaEn = "Spacious Playground",
            smsSenderId = "MBMS-SCHOOL"
        )
    }

    private fun defaultFeeCatalogRecords(): List<FeeRecordItem> = listOf(
        FeeRecordItem("f1", "মাসিক টিউশন ফি", "Monthly Tuition Fee", "৳ 800", "১০ তারিখ", "10th Monthly", false),
        FeeRecordItem("f2", "বার্ষিক পরীক্ষা ফি", "Annual Exam Fee", "৳ 500", "২৫ নভেম্বর", "25 Nov", false),
        FeeRecordItem("f3", "সেশন ও উন্নয়ন ফি", "Session & Development Fee", "৳ 1,500", "১৫ জানুয়ারি", "15 Jan", false),
        FeeRecordItem("f4", "ল্যাব ও লাইব্রেরি ফি", "Lab & Library Fee", "৳ 400", "২০ জানুয়ারি", "20 Jan", false)
    )

    private fun defaultEventsCatalog(): List<AcademicEventItem> = listOf(
        AcademicEventItem("বার্ষিক পরীক্ষা শুরু", "Annual Exam Begins", "০১ ডিসেম্বর", "01 December", "পরীক্ষা", "Exam"),
        AcademicEventItem("বিজয় দিবস উদযাপন ও সাংস্কৃতিক অনুষ্ঠান", "Victory Day Celebration & Cultural Fest", "১৬ ডিসেম্বর", "16 December", "জাতীয় দিবস", "National Day"),
        AcademicEventItem("বার্ষিক ফলাফল প্রকাশ ও পুরস্কার বিতরণ", "Annual Result & Prize Giving", "২৮ ডিসেম্বর", "28 December", "ফলাফল", "Result"),
        AcademicEventItem("নতুন শিক্ষাবর্ষ ও বই উৎসব", "New Academic Year & Book Festival", "০১ জানুয়ারি", "01 January", "উৎসব", "Festival")
    )

    private fun serializeAcademicBundle(b: SchoolAcademicBundle): String {
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("    \"examRoutines\": [${b.examRoutines.joinToString(", ") { er ->
            "{\"id\": ${j(er.id)}, \"examName\": ${j(er.examName)}, \"className\": ${j(er.className)}, \"section\": ${j(er.section)}, \"subjectBn\": ${j(er.subjectBn)}, \"subjectEn\": ${j(er.subjectEn)}, \"dateBn\": ${j(er.dateBn)}, \"dateEn\": ${j(er.dateEn)}, \"dayBn\": ${j(er.dayBn)}, \"dayEn\": ${j(er.dayEn)}, \"startTime\": ${j(er.startTime)}, \"endTime\": ${j(er.endTime)}, \"roomBn\": ${j(er.roomBn)}, \"roomEn\": ${j(er.roomEn)}, \"examType\": ${j(er.examType)}, \"instructions\": ${j(er.instructions)}, \"isPublished\": ${er.isPublished}}"
        }}],")
        sb.appendLine("    \"syllabi\": [${b.syllabi.joinToString(", ") { sy ->
            "{\"id\": ${j(sy.id)}, \"className\": ${j(sy.className)}, \"subjectBn\": ${j(sy.subjectBn)}, \"subjectEn\": ${j(sy.subjectEn)}, \"term\": ${j(sy.term)}, \"chaptersBn\": ${j(sy.chaptersBn)}, \"chaptersEn\": ${j(sy.chaptersEn)}, \"notesBn\": ${j(sy.notesBn)}, \"notesEn\": ${j(sy.notesEn)}, \"isPublished\": ${sy.isPublished}}"
        }}],")
        sb.appendLine("    \"results\": [${b.results.joinToString(", ") { r ->
            val subjectsJson = r.subjectMarks.joinToString(", ") { sm ->
                "{\"subjectBn\": ${j(sm.subjectBn)}, \"subjectEn\": ${j(sm.subjectEn)}, \"fullMarks\": ${sm.fullMarks}, \"passMarks\": ${sm.passMarks}, \"obtainedMarks\": ${sm.obtainedMarks}, \"grade\": ${j(sm.grade)}, \"gpa\": ${sm.gpa}}"
            }
            "{\"id\": ${j(r.id)}, \"studentId\": ${j(r.studentId)}, \"studentNameBn\": ${j(r.studentNameBn)}, \"studentNameEn\": ${j(r.studentNameEn)}, \"roll\": ${j(r.roll)}, \"className\": ${j(r.className)}, \"section\": ${j(r.section)}, \"examName\": ${j(r.examName)}, \"subjectMarks\": [$subjectsJson], \"totalMarks\": ${r.totalMarks}, \"totalFullMarks\": ${r.totalFullMarks}, \"gpa\": ${j(r.gpa)}, \"grade\": ${j(r.grade)}, \"position\": ${j(r.position)}, \"remarksBn\": ${j(r.remarksBn)}, \"remarksEn\": ${j(r.remarksEn)}, \"isPublished\": ${r.isPublished}}"
        }}],")
        sb.appendLine("    \"admitCards\": [${b.admitCards.joinToString(", ") { ac ->
            "{\"id\": ${j(ac.id)}, \"studentId\": ${j(ac.studentId)}, \"studentNameBn\": ${j(ac.studentNameBn)}, \"studentNameEn\": ${j(ac.studentNameEn)}, \"className\": ${j(ac.className)}, \"section\": ${j(ac.section)}, \"roll\": ${j(ac.roll)}, \"examName\": ${j(ac.examName)}, \"examSession\": ${j(ac.examSession)}, \"examDateRange\": ${j(ac.examDateRange)}, \"examCenterBn\": ${j(ac.examCenterBn)}, \"examCenterEn\": ${j(ac.examCenterEn)}, \"instructionsBn\": ${j(ac.instructionsBn)}, \"instructionsEn\": ${j(ac.instructionsEn)}, \"isPublished\": ${ac.isPublished}}"
        }}],")
        sb.appendLine("    \"admissions\": [${b.admissions.joinToString(", ") { ad ->
            "{\"trackingId\": ${j(ad.trackingId)}, \"studentName\": ${j(ad.studentName)}, \"applyingClass\": ${j(ad.applyingClass)}, \"groupName\": ${j(ad.groupName.orEmpty())}, \"guardianName\": ${j(ad.guardianName)}, \"phone\": ${j(ad.phone)}, \"submittedAt\": ${j(ad.submittedAt)}, \"statusEn\": ${j(ad.statusEn)}, \"statusBn\": ${j(ad.statusBn)}}"
        }}],")
        sb.appendLine("    \"fees\": [${b.fees.joinToString(", ") { f ->
            "{\"id\": ${j(f.id)}, \"titleBn\": ${j(f.titleBn)}, \"titleEn\": ${j(f.titleEn)}, \"amount\": ${j(f.amount)}, \"dueDateBn\": ${j(f.dueDateBn)}, \"dueDateEn\": ${j(f.dueDateEn)}, \"isPaid\": ${f.isPaid}}"
        }}],")
        sb.appendLine("    \"feeReceipts\": [${b.feeReceipts.joinToString(", ") { rc ->
            val itemsJson = rc.selectedFees.joinToString(", ") { sf ->
                "{\"id\": ${j(sf.id)}, \"titleEn\": ${j(sf.titleEn)}, \"titleBn\": ${j(sf.titleBn)}, \"amountBdt\": ${sf.amountBdt}, \"defaultSelected\": ${sf.defaultSelected}}"
            }
            "{\"receiptNo\": ${j(rc.receiptNo)}, \"studentNameOrRoll\": ${j(rc.studentNameOrRoll)}, \"className\": ${j(rc.className)}, \"groupName\": ${j(rc.groupName.orEmpty())}, \"selectedFees\": [$itemsJson], \"totalAmountBdt\": ${rc.totalAmountBdt}, \"paymentMethod\": ${j(rc.paymentMethod.name)}, \"transactionId\": ${j(rc.transactionId)}, \"paidAt\": ${j(rc.paidAt)}}"
        }}],")
        sb.appendLine("    \"attendanceScans\": [${b.attendanceScans.joinToString(", ") { sc ->
            "{\"id\": ${j(sc.id)}, \"dateIso\": ${j(sc.dateIso)}, \"studentId\": ${j(sc.studentId)}, \"studentNameBn\": ${j(sc.studentNameBn)}, \"studentNameEn\": ${j(sc.studentNameEn)}, \"className\": ${j(sc.className)}, \"groupName\": ${j(sc.groupName.orEmpty())}, \"roll\": ${j(sc.roll)}, \"guardianPhone\": ${j(sc.guardianPhone)}, \"status\": ${j(sc.status.name)}, \"timestampLabel\": ${j(sc.timestampLabel)}, \"scanMethod\": ${j(sc.scanMethod)}}"
        }}],")
        sb.appendLine("    \"academicEvents\": [${b.academicEvents.joinToString(", ") { ev ->
            "{\"titleBn\": ${j(ev.titleBn)}, \"titleEn\": ${j(ev.titleEn)}, \"dateBn\": ${j(ev.dateBn)}, \"dateEn\": ${j(ev.dateEn)}, \"typeBn\": ${j(ev.typeBn)}, \"typeEn\": ${j(ev.typeEn)}}"
        }}],")
        sb.appendLine("    \"portalTeachers\": [${b.portalTeachers.joinToString(", ") { pt ->
            "{\"id\": ${j(pt.id)}, \"nameBn\": ${j(pt.nameBn)}, \"nameEn\": ${j(pt.nameEn)}, \"subjectBn\": ${j(pt.subjectBn)}, \"subjectEn\": ${j(pt.subjectEn)}, \"qualification\": ${j(pt.qualification)}, \"departmentBn\": ${j(pt.departmentBn)}, \"departmentEn\": ${j(pt.departmentEn)}, \"phone\": ${j(pt.phone)}}"
        }}],")
        sb.appendLine("    \"portalStudents\": [${b.portalStudents.joinToString(", ") { ps ->
            "{\"id\": ${j(ps.id)}, \"studentId\": ${j(ps.studentId)}, \"nameBn\": ${j(ps.nameBn)}, \"nameEn\": ${j(ps.nameEn)}, \"className\": ${j(ps.className)}, \"classBn\": ${j(ps.classBn)}, \"classEn\": ${j(ps.classEn)}, \"section\": ${j(ps.section)}, \"roll\": ${j(ps.roll)}, \"bloodGroup\": ${j(ps.bloodGroup)}, \"gpa\": ${j(ps.gpa)}, \"guardianNameBn\": ${j(ps.guardianNameBn)}, \"guardianNameEn\": ${j(ps.guardianNameEn)}, \"emergencyPhone\": ${j(ps.emergencyPhone)}, \"dateOfBirth\": ${j(ps.dateOfBirth)}, \"gender\": ${j(ps.gender)}, \"fatherName\": ${j(ps.fatherName)}, \"motherName\": ${j(ps.motherName)}, \"address\": ${j(ps.address)}, \"admissionDate\": ${j(ps.admissionDate)}, \"academicYear\": ${j(ps.academicYear)}, \"photoUri\": ${j(ps.photoUri.orEmpty())}, \"status\": ${j(ps.status)}, \"userId\": ${j(ps.userId)}, \"groupName\": ${j(ps.groupName.orEmpty())}}"
        }}],")
        sb.appendLine("    \"portalNotices\": [${b.portalNotices.joinToString(", ") { pn ->
            "{\"id\": ${j(pn.id)}, \"titleBn\": ${j(pn.titleBn)}, \"titleEn\": ${j(pn.titleEn)}, \"bodyBn\": ${j(pn.bodyBn)}, \"bodyEn\": ${j(pn.bodyEn)}, \"dateBn\": ${j(pn.dateBn)}, \"dateEn\": ${j(pn.dateEn)}, \"categoryBn\": ${j(pn.categoryBn)}, \"categoryEn\": ${j(pn.categoryEn)}, \"isUrgent\": ${pn.isUrgent}}"
        }}],")
        val cfg = b.schoolConfig
        if (cfg != null) {
            val classesArray = cfg.effectiveClasses.joinToString(", ") { j(it) }
            sb.appendLine(
                "    \"schoolConfig\": {\"schoolShortNameBn\": ${j(cfg.schoolShortNameBn)}, \"schoolShortNameEn\": ${j(cfg.schoolShortNameEn)}, \"schoolFullNameBn\": ${j(cfg.schoolFullNameBn)}, \"schoolFullNameEn\": ${j(cfg.schoolFullNameEn)}, \"schoolCodePrefix\": ${j(cfg.schoolCodePrefix)}, \"locationShortBn\": ${j(cfg.locationShortBn)}, \"locationShortEn\": ${j(cfg.locationShortEn)}, \"eiinNumber\": ${j(cfg.eiinNumber)}, \"establishedYear\": ${j(cfg.establishedYear)}, \"bkashNumber\": ${j(cfg.bkashNumber)}, \"nagadNumber\": ${j(cfg.nagadNumber)}, \"rocketNumber\": ${j(cfg.rocketNumber)}, \"customLogoUri\": ${j(cfg.customLogoUri.orEmpty())}, \"supportedClasses\": [$classesArray]},"
            )
        } else {
            sb.appendLine("    \"schoolConfig\": null,")
        }
        sb.appendLine("    \"heroBadgeBn\": ${j(b.heroBadgeBn)},")
        sb.appendLine("    \"heroBadgeEn\": ${j(b.heroBadgeEn)},")
        sb.appendLine("    \"heroTitleBn\": ${j(b.heroTitleBn)},")
        sb.appendLine("    \"heroTitleEn\": ${j(b.heroTitleEn)},")
        sb.appendLine("    \"heroTaglineBn\": ${j(b.heroTaglineBn)},")
        sb.appendLine("    \"heroTaglineEn\": ${j(b.heroTaglineEn)},")
        sb.appendLine("    \"heroBannerUri\": ${j(b.heroBannerUri)},")
        sb.appendLine("    \"principalNameBn\": ${j(b.principalNameBn)},")
        sb.appendLine("    \"principalNameEn\": ${j(b.principalNameEn)},")
        sb.appendLine("    \"principalDesignationBn\": ${j(b.principalDesignationBn)},")
        sb.appendLine("    \"principalDesignationEn\": ${j(b.principalDesignationEn)},")
        sb.appendLine("    \"principalQuoteBn\": ${j(b.principalQuoteBn)},")
        sb.appendLine("    \"principalQuoteEn\": ${j(b.principalQuoteEn)},")
        sb.appendLine("    \"principalFullMsgBn\": ${j(b.principalFullMsgBn)},")
        sb.appendLine("    \"principalFullMsgEn\": ${j(b.principalFullMsgEn)},")
        sb.appendLine("    \"principalPhotoUri\": ${j(b.principalPhotoUri)},")
        sb.appendLine("    \"contactAddressBn\": ${j(b.contactAddressBn)},")
        sb.appendLine("    \"contactAddressEn\": ${j(b.contactAddressEn)},")
        sb.appendLine("    \"contactOfficePhone\": ${j(b.contactOfficePhone)},")
        sb.appendLine("    \"contactHotline\": ${j(b.contactHotline)},")
        sb.appendLine("    \"contactEmergencyHelpline\": ${j(b.contactEmergencyHelpline)},")
        sb.appendLine("    \"contactEmail\": ${j(b.contactEmail)},")
        sb.appendLine("    \"contactHoursBn\": ${j(b.contactHoursBn)},")
        sb.appendLine("    \"contactHoursEn\": ${j(b.contactHoursEn)},")
        sb.appendLine("    \"statStudents\": ${j(b.statStudents)},")
        sb.appendLine("    \"statTeachers\": ${j(b.statTeachers)},")
        sb.appendLine("    \"statPassRate\": ${j(b.statPassRate)},")
        sb.appendLine("    \"statCampusAreaBn\": ${j(b.statCampusAreaBn)},")
        sb.appendLine("    \"statCampusAreaEn\": ${j(b.statCampusAreaEn)},")
        sb.appendLine("    \"smsSenderId\": ${j(b.smsSenderId)},")
        sb.appendLine("    \"smsWebhookUrl\": ${j(b.smsWebhookUrl)},")
        sb.appendLine("    \"smsApiKey\": ${j(b.smsApiKey)}")
        sb.append("  }")
        return sb.toString()
    }

    private fun parseAcademicBundle(m: Map<*, *>): SchoolAcademicBundle {
        val routines = (m["examRoutines"] as? List<*>).orEmpty().mapNotNull { item ->
            val r = item as? Map<*, *> ?: return@mapNotNull null
            ExamRoutineItem(
                id = r.str("id"),
                examName = r.str("examName"),
                className = r.str("className"),
                section = r.str("section"),
                subjectBn = r.str("subjectBn"),
                subjectEn = r.str("subjectEn"),
                dateBn = r.str("dateBn"),
                dateEn = r.str("dateEn"),
                dayBn = r.str("dayBn"),
                dayEn = r.str("dayEn"),
                startTime = r.str("startTime"),
                endTime = r.str("endTime"),
                roomBn = r.str("roomBn"),
                roomEn = r.str("roomEn"),
                examType = r.str("examType").ifBlank { "Written" },
                instructions = r.str("instructions"),
                isPublished = r.bool("isPublished", true)
            )
        }
        val syllabi = (m["syllabi"] as? List<*>).orEmpty().mapNotNull { item ->
            val s = item as? Map<*, *> ?: return@mapNotNull null
            SyllabusItem(
                id = s.str("id"),
                className = s.str("className"),
                subjectBn = s.str("subjectBn"),
                subjectEn = s.str("subjectEn"),
                term = s.str("term"),
                chaptersBn = s.str("chaptersBn"),
                chaptersEn = s.str("chaptersEn"),
                notesBn = s.str("notesBn"),
                notesEn = s.str("notesEn"),
                isPublished = s.bool("isPublished", true)
            )
        }
        val results = (m["results"] as? List<*>).orEmpty().mapNotNull { item ->
            val r = item as? Map<*, *> ?: return@mapNotNull null
            val marks = (r["subjectMarks"] as? List<*>).orEmpty().mapNotNull { smItem ->
                val sm = smItem as? Map<*, *> ?: return@mapNotNull null
                SubjectMark(
                    subjectBn = sm.str("subjectBn"),
                    subjectEn = sm.str("subjectEn"),
                    fullMarks = sm.int("fullMarks", 100),
                    passMarks = sm.int("passMarks", 33),
                    obtainedMarks = sm.int("obtainedMarks", 0),
                    grade = sm.str("grade"),
                    gpa = sm.double("gpa", 0.0)
                )
            }
            StudentResultItem(
                id = r.str("id"),
                studentId = r.str("studentId"),
                studentNameBn = r.str("studentNameBn"),
                studentNameEn = r.str("studentNameEn"),
                roll = r.str("roll"),
                className = r.str("className"),
                section = r.str("section"),
                examName = r.str("examName"),
                subjectMarks = marks,
                totalMarks = r.int("totalMarks", 0),
                totalFullMarks = r.int("totalFullMarks", 0),
                gpa = r.str("gpa"),
                grade = r.str("grade"),
                position = r.str("position"),
                remarksBn = r.str("remarksBn"),
                remarksEn = r.str("remarksEn"),
                isPublished = r.bool("isPublished", true)
            )
        }
        val admitCards = (m["admitCards"] as? List<*>).orEmpty().mapNotNull { item ->
            val a = item as? Map<*, *> ?: return@mapNotNull null
            AdmitCardItem(
                id = a.str("id"),
                studentId = a.str("studentId"),
                studentNameBn = a.str("studentNameBn"),
                studentNameEn = a.str("studentNameEn"),
                className = a.str("className"),
                section = a.str("section"),
                roll = a.str("roll"),
                examName = a.str("examName"),
                examSession = a.str("examSession"),
                examDateRange = a.str("examDateRange"),
                examCenterBn = a.str("examCenterBn"),
                examCenterEn = a.str("examCenterEn"),
                instructionsBn = a.str("instructionsBn"),
                instructionsEn = a.str("instructionsEn"),
                isPublished = a.bool("isPublished", true)
            )
        }
        val admissions = (m["admissions"] as? List<*>).orEmpty().mapNotNull { item ->
            val a = item as? Map<*, *> ?: return@mapNotNull null
            AdmissionTrackingRecord(
                trackingId = a.str("trackingId"),
                studentName = a.str("studentName"),
                applyingClass = a.str("applyingClass"),
                groupName = a.str("groupName").takeIf { it.isNotBlank() },
                guardianName = a.str("guardianName"),
                phone = a.str("phone"),
                submittedAt = a.str("submittedAt"),
                statusEn = a.str("statusEn").ifBlank { "Under Review" },
                statusBn = a.str("statusBn").ifBlank { "পর্যালোচনাধীন" }
            )
        }
        val fees = (m["fees"] as? List<*>).orEmpty().mapNotNull { item ->
            val f = item as? Map<*, *> ?: return@mapNotNull null
            FeeRecordItem(
                id = f.str("id"),
                titleBn = f.str("titleBn"),
                titleEn = f.str("titleEn"),
                amount = f.str("amount"),
                dueDateBn = f.str("dueDateBn"),
                dueDateEn = f.str("dueDateEn"),
                isPaid = f.bool("isPaid", false)
            )
        }
        val feeReceipts = (m["feeReceipts"] as? List<*>).orEmpty().mapNotNull { item ->
            val rc = item as? Map<*, *> ?: return@mapNotNull null
            val selectedFees = (rc["selectedFees"] as? List<*>).orEmpty().mapNotNull { sfItem ->
                val sf = sfItem as? Map<*, *> ?: return@mapNotNull null
                SchoolFeeCatalogItem(
                    id = sf.str("id"),
                    titleEn = sf.str("titleEn"),
                    titleBn = sf.str("titleBn"),
                    amountBdt = sf.int("amountBdt", 0),
                    defaultSelected = sf.bool("defaultSelected", false)
                )
            }
            val methodName = rc.str("paymentMethod")
            val method = MobilePaymentMethod.entries.firstOrNull { it.name == methodName }
                ?: MobilePaymentMethod.BKASH
            FeePaymentReceipt(
                receiptNo = rc.str("receiptNo"),
                studentNameOrRoll = rc.str("studentNameOrRoll"),
                className = rc.str("className"),
                groupName = rc.str("groupName").takeIf { it.isNotBlank() },
                selectedFees = selectedFees,
                totalAmountBdt = rc.int("totalAmountBdt", 0),
                paymentMethod = method,
                transactionId = rc.str("transactionId"),
                paidAt = rc.str("paidAt")
            )
        }
        val attendanceScans = (m["attendanceScans"] as? List<*>).orEmpty().mapNotNull { item ->
            val sc = item as? Map<*, *> ?: return@mapNotNull null
            val statusName = sc.str("status")
            val status = QrAttendanceStatus.entries.firstOrNull { it.name == statusName }
                ?: QrAttendanceStatus.PRESENT
            AttendanceScanRecord(
                id = sc.str("id"),
                dateIso = sc.str("dateIso"),
                studentId = sc.str("studentId"),
                studentNameBn = sc.str("studentNameBn"),
                studentNameEn = sc.str("studentNameEn"),
                className = sc.str("className"),
                groupName = sc.str("groupName").takeIf { it.isNotBlank() },
                roll = sc.str("roll"),
                guardianPhone = sc.str("guardianPhone"),
                status = status,
                timestampLabel = sc.str("timestampLabel"),
                scanMethod = sc.str("scanMethod").ifBlank { "QR Camera" }
            )
        }
        val academicEvents = (m["academicEvents"] as? List<*>).orEmpty().mapNotNull { item ->
            val ev = item as? Map<*, *> ?: return@mapNotNull null
            AcademicEventItem(
                titleBn = ev.str("titleBn"),
                titleEn = ev.str("titleEn"),
                dateBn = ev.str("dateBn"),
                dateEn = ev.str("dateEn"),
                typeBn = ev.str("typeBn"),
                typeEn = ev.str("typeEn")
            )
        }
        val portalTeachers = (m["portalTeachers"] as? List<*>).orEmpty().mapNotNull { item ->
            val pt = item as? Map<*, *> ?: return@mapNotNull null
            TeacherItem(
                id = pt.str("id"),
                nameBn = pt.str("nameBn"),
                nameEn = pt.str("nameEn"),
                subjectBn = pt.str("subjectBn"),
                subjectEn = pt.str("subjectEn"),
                qualification = pt.str("qualification"),
                departmentBn = pt.str("departmentBn"),
                departmentEn = pt.str("departmentEn"),
                phone = pt.str("phone")
            )
        }
        val portalStudents = (m["portalStudents"] as? List<*>).orEmpty().mapNotNull { item ->
            val ps = item as? Map<*, *> ?: return@mapNotNull null
            StudentDirectoryItem(
                id = ps.str("id"),
                studentId = ps.str("studentId"),
                nameBn = ps.str("nameBn"),
                nameEn = ps.str("nameEn"),
                className = ps.str("className"),
                classBn = ps.str("classBn"),
                classEn = ps.str("classEn"),
                section = ps.str("section"),
                roll = ps.str("roll"),
                bloodGroup = ps.str("bloodGroup").ifBlank { "O+" },
                gpa = ps.str("gpa"),
                guardianNameBn = ps.str("guardianNameBn"),
                guardianNameEn = ps.str("guardianNameEn"),
                emergencyPhone = ps.str("emergencyPhone"),
                dateOfBirth = ps.str("dateOfBirth"),
                gender = ps.str("gender").ifBlank { "Male" },
                fatherName = ps.str("fatherName"),
                motherName = ps.str("motherName"),
                address = ps.str("address"),
                admissionDate = ps.str("admissionDate").ifBlank { "2026-01-01" },
                academicYear = ps.str("academicYear").ifBlank { "2026" },
                photoUri = ps.str("photoUri").takeIf { it.isNotBlank() },
                status = ps.str("status").ifBlank { "Active" },
                userId = ps.str("userId"),
                groupName = ps.str("groupName").takeIf { it.isNotBlank() }
            )
        }
        val portalNotices = (m["portalNotices"] as? List<*>).orEmpty().mapNotNull { item ->
            val pn = item as? Map<*, *> ?: return@mapNotNull null
            NoticeItem(
                id = pn.str("id"),
                titleBn = pn.str("titleBn"),
                titleEn = pn.str("titleEn"),
                bodyBn = pn.str("bodyBn"),
                bodyEn = pn.str("bodyEn"),
                dateBn = pn.str("dateBn"),
                dateEn = pn.str("dateEn"),
                categoryBn = pn.str("categoryBn"),
                categoryEn = pn.str("categoryEn"),
                isUrgent = pn.bool("isUrgent", false)
            )
        }
        val cfgMap = m["schoolConfig"] as? Map<*, *>
        val cfg = cfgMap?.let { c ->
            val parsedCfgClasses = (c["supportedClasses"] as? List<*>)
                .orEmpty()
                .mapNotNull { it as? String }
                .filter { it in ALL_SCHOOL_CLASSES }
                .ifEmpty { ALL_SCHOOL_CLASSES }
            SchoolProfileConfig(
                schoolShortNameBn = c.str("schoolShortNameBn"),
                schoolShortNameEn = c.str("schoolShortNameEn"),
                schoolFullNameBn = c.str("schoolFullNameBn"),
                schoolFullNameEn = c.str("schoolFullNameEn"),
                schoolCodePrefix = c.str("schoolCodePrefix"),
                locationShortBn = c.str("locationShortBn"),
                locationShortEn = c.str("locationShortEn"),
                eiinNumber = c.str("eiinNumber"),
                establishedYear = c.str("establishedYear"),
                bkashNumber = c.str("bkashNumber").ifBlank { MobilePaymentMethod.BKASH.merchantNumber },
                nagadNumber = c.str("nagadNumber").ifBlank { MobilePaymentMethod.NAGAD.merchantNumber },
                rocketNumber = c.str("rocketNumber").ifBlank { MobilePaymentMethod.ROCKET.merchantNumber },
                customLogoUri = c.str("customLogoUri").takeIf { it.isNotBlank() },
                supportedClasses = parsedCfgClasses
            )
        }
        return SchoolAcademicBundle(
            examRoutines = routines,
            syllabi = syllabi,
            results = results,
            admitCards = admitCards,
            admissions = admissions,
            fees = fees,
            feeReceipts = feeReceipts,
            attendanceScans = attendanceScans,
            academicEvents = academicEvents,
            portalTeachers = portalTeachers,
            portalStudents = portalStudents,
            portalNotices = portalNotices,
            schoolConfig = cfg,
            heroBadgeBn = m.str("heroBadgeBn"),
            heroBadgeEn = m.str("heroBadgeEn"),
            heroTitleBn = m.str("heroTitleBn"),
            heroTitleEn = m.str("heroTitleEn"),
            heroTaglineBn = m.str("heroTaglineBn"),
            heroTaglineEn = m.str("heroTaglineEn"),
            heroBannerUri = m.str("heroBannerUri"),
            principalNameBn = m.str("principalNameBn"),
            principalNameEn = m.str("principalNameEn"),
            principalDesignationBn = m.str("principalDesignationBn"),
            principalDesignationEn = m.str("principalDesignationEn"),
            principalQuoteBn = m.str("principalQuoteBn"),
            principalQuoteEn = m.str("principalQuoteEn"),
            principalFullMsgBn = m.str("principalFullMsgBn"),
            principalFullMsgEn = m.str("principalFullMsgEn"),
            principalPhotoUri = m.str("principalPhotoUri"),
            contactAddressBn = m.str("contactAddressBn"),
            contactAddressEn = m.str("contactAddressEn"),
            contactOfficePhone = m.str("contactOfficePhone"),
            contactHotline = m.str("contactHotline"),
            contactEmergencyHelpline = m.str("contactEmergencyHelpline"),
            contactEmail = m.str("contactEmail"),
            contactHoursBn = m.str("contactHoursBn"),
            contactHoursEn = m.str("contactHoursEn"),
            statStudents = m.str("statStudents"),
            statTeachers = m.str("statTeachers"),
            statPassRate = m.str("statPassRate"),
            statCampusAreaBn = m.str("statCampusAreaBn"),
            statCampusAreaEn = m.str("statCampusAreaEn"),
            smsSenderId = m.str("smsSenderId"),
            smsWebhookUrl = m.str("smsWebhookUrl"),
            smsApiKey = m.str("smsApiKey")
        )
    }

    // ---- Pure-Kotlin JSON helpers ----

    private fun j(raw: String): String {
        val sb = StringBuilder("\"")
        raw.forEach { ch ->
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun Map<*, *>.str(key: String): String = (this[key] as? String).orEmpty()

    private fun Map<*, *>.bool(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private fun Map<*, *>.int(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<*, *>.long(key: String, default: Long): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<*, *>.double(key: String, default: Double): Double =
        (this[key] as? Number)?.toDouble() ?: default

    companion object {
        private const val INDEX_PATH = "schools_index.json"
        const val HUB_FILE_PATH = "miraj_multiple_apps.json"
        const val HUB_TARGET_ID = "app_miraj_multiple_apps"
        const val HUB_APK_FILE_NAME = "miraj_multiple_apps_hub.apk"
        const val HUB_APPLICATION_ID = "com.aistudio.mogolbasaportal.krmqvx"
        private const val MKGHS_SCHOOL_ID = "sch_mkghs"
        private const val MKGHS_DISPLAY_NAME = "মোগলবাসা কিন্ডার গার্টেন স্কুল (Mogoal Basha K.G School)"
        private const val MOGOLBASA_VERIFIED_FLAG = "migrations/mogolbasa_kg_verified_v2.flag"
        private const val PROGOTI_SCHOOL_ID = "sch_progoti"
        private const val PROGOTI_SEED_FLAG = "migrations/progoti_model_school_seeded.flag"
        private const val MEDHA_BIKASH_SCHOOL_ID = "sch_medha_bikash"
        private const val MEDHA_BIKASH_SEED_FLAG = "migrations/medha_bikash_model_school_seeded.flag"
        private const val VISUAL_BRANDING_FLAG = "migrations/per_school_visual_branding_v1.flag"
    }
}

internal object SimpleJson {
    fun parseObject(input: String): Map<String, Any?> {
        val parser = Parser(input)
        val value = parser.readValue()
        @Suppress("UNCHECKED_CAST")
        return value as? Map<String, Any?> ?: emptyMap()
    }

    private class Parser(private val src: String) {
        private var pos = 0

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                else -> readNumber()
            }
        }

        private fun readObject(): Map<String, Any?> {
            val map = linkedMapOf<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                if (pos < src.length && src[pos] == ':') pos++
                val value = readValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list += readValue()
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun readString(): String {
            if (pos < src.length && src[pos] == '"') pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) break
                        val esc = src[pos++]
                        when (esc) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 <= src.length) {
                                    val hex = src.substring(pos, pos + 4)
                                    hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                    pos += 4
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun readBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else {
                pos += 5
                false
            }
        }

        private fun readNull(): Any? {
            pos += 4
            return null
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < src.length) {
                val c = src[pos]
                if (c.isDigit() || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++
                } else {
                    break
                }
            }
            val token = src.substring(start, pos)
            return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0L
        }
    }
}
