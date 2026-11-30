package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class UserPortalProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val portalMode: String = "STUDENT",
    val preferredLanguage: String = "BN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPortalRecordDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "NOTE",
    val details: String = "",
    val className: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudExamRoutineDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val examName: String = "",
    val className: String = "",
    val section: String = "",
    val subjectBn: String = "",
    val subjectEn: String = "",
    val dateEn: String = "",
    val dayEn: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val roomEn: String = "",
    val instructions: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ExamRoutineItem = ExamRoutineItem(
        id = id,
        examName = examName,
        className = className,
        section = section,
        subjectBn = subjectBn,
        subjectEn = subjectEn,
        dateBn = dateEn,
        dateEn = dateEn,
        dayBn = dayEn,
        dayEn = dayEn,
        startTime = startTime,
        endTime = endTime,
        roomBn = roomEn,
        roomEn = roomEn,
        examType = "Written",
        instructions = instructions,
        isPublished = published
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSyllabusDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val className: String = "",
    val subjectBn: String = "",
    val subjectEn: String = "",
    val term: String = "",
    val chaptersBn: String = "",
    val chaptersEn: String = "",
    val notesBn: String = "",
    val notesEn: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SyllabusItem = SyllabusItem(
        id = id,
        className = className,
        subjectBn = subjectBn,
        subjectEn = subjectEn,
        term = term,
        chaptersBn = chaptersBn,
        chaptersEn = chaptersEn,
        notesBn = notesBn,
        notesEn = notesEn,
        isPublished = published
    )
}

@Keep
@IgnoreExtraProperties
data class CloudNoticeDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val bodyBn: String = "",
    val bodyEn: String = "",
    val dateEn: String = "Today",
    val categoryBn: String = "",
    val categoryEn: String = "",
    val urgent: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): NoticeItem = NoticeItem(
        id = id,
        titleBn = titleBn,
        titleEn = titleEn,
        bodyBn = bodyBn,
        bodyEn = bodyEn,
        dateBn = dateEn,
        dateEn = dateEn,
        categoryBn = categoryBn,
        categoryEn = categoryEn,
        isUrgent = urgent
    )
}

@Keep
@IgnoreExtraProperties
data class CloudStudentDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val studentId: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val className: String = "Class 10",
    val section: String = "Section A",
    val roll: String = "",
    val bloodGroup: String = "A+",
    val gpa: String = "Pending",
    val dateOfBirth: String = "",
    val gender: String = "Male",
    val fatherName: String = "",
    val motherName: String = "",
    val guardianName: String = "",
    val emergencyPhone: String = "",
    val address: String = "",
    val admissionDate: String = "",
    val academicYear: String = "2026",
    val status: String = "Active",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StudentDirectoryItem = StudentDirectoryItem(
        id = id,
        studentId = studentId,
        nameBn = nameBn.ifBlank { nameEn },
        nameEn = nameEn.ifBlank { nameBn },
        className = className,
        classBn = className,
        classEn = className,
        section = section,
        roll = roll,
        bloodGroup = bloodGroup,
        gpa = gpa,
        guardianNameBn = guardianName,
        guardianNameEn = guardianName,
        emergencyPhone = emergencyPhone,
        dateOfBirth = dateOfBirth,
        gender = gender,
        fatherName = fatherName,
        motherName = motherName,
        address = address,
        admissionDate = admissionDate,
        academicYear = academicYear,
        status = status,
        userId = userId
    )
}

@Keep
@IgnoreExtraProperties
data class CloudTeacherDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val subjectBn: String = "",
    val subjectEn: String = "",
    val qualification: String = "",
    val departmentBn: String = "",
    val departmentEn: String = "",
    val phone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): TeacherItem = TeacherItem(
        id = id,
        nameBn = nameBn.ifBlank { nameEn },
        nameEn = nameEn.ifBlank { nameBn },
        subjectBn = subjectBn.ifBlank { subjectEn },
        subjectEn = subjectEn.ifBlank { subjectBn },
        qualification = qualification,
        departmentBn = departmentBn,
        departmentEn = departmentEn.ifBlank { departmentBn },
        phone = phone
    )
}

@Keep
@IgnoreExtraProperties
data class CloudResultDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val studentId: String = "",
    val studentNameBn: String = "",
    val studentNameEn: String = "",
    val roll: String = "",
    val className: String = "",
    val section: String = "",
    val examName: String = "",
    val subjectMarksJson: String = "[]",
    val totalMarks: Int = 0,
    val totalFullMarks: Int = 100,
    val gpa: String = "0.00",
    val grade: String = "F",
    val position: String = "-",
    val remarksBn: String = "",
    val remarksEn: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StudentResultItem {
        val parsedMarks = mutableListOf<SubjectMark>()
        runCatching {
            val arr = JSONArray(subjectMarksJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                parsedMarks += SubjectMark(
                    subjectBn = obj.optString("subjectBn", ""),
                    subjectEn = obj.optString("subjectEn", ""),
                    fullMarks = obj.optInt("fullMarks", 100),
                    passMarks = obj.optInt("passMarks", 33),
                    obtainedMarks = obj.optInt("obtainedMarks", 0),
                    grade = obj.optString("grade", "F"),
                    gpa = obj.optDouble("gpa", 0.0)
                )
            }
        }
        return StudentResultItem(
            id = id,
            studentId = studentId,
            studentNameBn = studentNameBn,
            studentNameEn = studentNameEn,
            roll = roll,
            className = className,
            section = section,
            examName = examName,
            subjectMarks = parsedMarks,
            totalMarks = totalMarks,
            totalFullMarks = totalFullMarks,
            gpa = gpa,
            grade = grade,
            position = position,
            remarksBn = remarksBn,
            remarksEn = remarksEn,
            isPublished = published
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudAdmitCardDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val studentId: String = "",
    val studentNameBn: String = "",
    val studentNameEn: String = "",
    val className: String = "",
    val section: String = "",
    val roll: String = "",
    val examName: String = "",
    val examSession: String = "",
    val examDateRange: String = "",
    val examCenterEn: String = "",
    val instructionsEn: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AdmitCardItem = AdmitCardItem(
        id = id,
        studentId = studentId,
        studentNameBn = studentNameBn,
        studentNameEn = studentNameEn,
        className = className,
        section = section,
        roll = roll,
        examName = examName,
        examSession = examSession,
        examDateRange = examDateRange,
        examCenterBn = examCenterEn,
        examCenterEn = examCenterEn,
        instructionsBn = instructionsEn,
        instructionsEn = instructionsEn,
        isPublished = published
    )
}

@Keep
@IgnoreExtraProperties
data class CloudBloodDonorDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val bloodGroup: String = "A+",
    val roleBn: String = "",
    val roleEn: String = "",
    val areaBn: String = "",
    val areaEn: String = "",
    val phone: String = "",
    val available: Boolean = true,
    val consented: Boolean = true,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): BloodDonorItem = BloodDonorItem(
        id = id,
        nameBn = nameBn.ifBlank { nameEn },
        nameEn = nameEn.ifBlank { nameBn },
        bloodGroup = bloodGroup,
        roleBn = roleBn,
        roleEn = roleEn,
        areaBn = areaBn.ifBlank { areaEn },
        areaEn = areaEn.ifBlank { areaBn },
        phone = phone,
        available = available,
        consented = consented,
        verified = verified
    )
}

@Keep
@IgnoreExtraProperties
data class CloudBloodRequestDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val patientName: String = "",
    val bloodGroup: String = "A+",
    val unitsNeeded: String = "1 Bag",
    val hospitalOrArea: String = "",
    val contactPhone: String = "",
    val urgency: String = "Urgent",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): BloodRequestItem = BloodRequestItem(
        id = id,
        patientName = patientName,
        bloodGroup = bloodGroup,
        unitsNeeded = unitsNeeded,
        area = hospitalOrArea,
        contactPhone = contactPhone,
        urgency = urgency,
        createdAt = "Synced",
        status = status
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSchoolConfigDto(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val schoolShortNameBn: String = "",
    val schoolShortNameEn: String = "",
    val schoolFullNameBn: String = "",
    val schoolFullNameEn: String = "",
    val schoolCodePrefix: String = "SCH",
    val locationShortBn: String = "",
    val locationShortEn: String = "",
    val eiinNumber: String = "",
    val establishedYear: String = "",
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val rocketNumber: String = "",
    val heroTitleBn: String = "",
    val heroTitleEn: String = "",
    val heroTaglineBn: String = "",
    val heroTaglineEn: String = "",
    val heroBadgeBn: String = "",
    val heroBadgeEn: String = "",
    val principalNameBn: String = "",
    val principalNameEn: String = "",
    val principalDesignationBn: String = "",
    val principalDesignationEn: String = "",
    val principalQuoteBn: String = "",
    val principalQuoteEn: String = "",
    val addressBn: String = "",
    val addressEn: String = "",
    val officePhone: String = "",
    val hotline: String = "",
    val emergencyHelpline: String = "",
    val email: String = "",
    val hoursBn: String = "",
    val hoursEn: String = "",
    val smsSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun isBootstrappedMasterAdmin(user: FirebaseUser?): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email.equals(MASTER_ADMIN_EMAIL, ignoreCase = false)
    }

    suspend fun ensureUserProfile(
        portalMode: PortalMode,
        language: Language
    ): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Google sign-in required"))
        val uid = currentUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = (currentUser.displayName ?: currentUser.email ?: "Portal User")
                .trim()
                .take(80)
                .ifBlank { "Portal User" }
            val safeEmail = (currentUser.email ?: "").trim().take(120)

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "portalMode" to portalMode.name,
                    "preferredLanguage" to language.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "portalMode" to portalMode.name,
                        "preferredLanguage" to language.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSavedRecords(userId: String): Flow<List<SavedPortalRecordDto>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user read" }
        val path = "users/$uid/saved_records"
        emitAll(
            db.collection("users").document(uid).collection("saved_records")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedPortalRecordDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addSavedRecord(
        userId: String,
        title: String,
        category: String,
        details: String,
        className: String? = null
    ): Result<Unit> {
        var path = "users/$userId/saved_records"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write" }
            val cleanTitle = title.trim().take(120)
            val cleanDetails = details.trim().take(1000)
            require(cleanTitle.isNotEmpty()) { "Title cannot be blank" }
            require(cleanDetails.isNotEmpty()) { "Details cannot be blank" }
            val safeCategory = if (category in listOf("NOTE", "ADMISSION", "BOOKMARK", "FEEDBACK")) category else "NOTE"

            val docRef = db.collection("users").document(uid).collection("saved_records").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to safeCategory,
                "details" to cleanDetails,
                "className" to className?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedRecord(userId: String, recordId: String): Result<Unit> {
        val path = "users/$userId/saved_records/$recordId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user delete" }
            require(recordId.isNotBlank()) { "Record ID cannot be blank" }
            db.collection("users").document(uid).collection("saved_records").document(recordId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeExamRoutines(): Flow<List<ExamRoutineItem>> = flow {
        val user = auth.currentUser ?: error("User must be signed in")
        val path = "exam_routines"
        val query = if (isBootstrappedMasterAdmin(user)) db.collection(path) else db.collection(path).whereEqualTo("published", true)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.toObjects(CloudExamRoutineDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertExamRoutine(item: ExamRoutineItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "exam_routines/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("exam_routines").document(safeId)
            val existing = docRef.get().await()
            val fields = mapOf(
                "examName" to item.examName.trim().take(100).ifBlank { "Annual Examination" },
                "className" to item.className.trim().take(40).ifBlank { "Class 10" },
                "section" to item.section.trim().take(40).ifBlank { "Section A" },
                "subjectBn" to item.subjectBn.trim().take(80).ifBlank { item.subjectEn.trim().take(80) },
                "subjectEn" to item.subjectEn.trim().take(80).ifBlank { item.subjectBn.trim().take(80) },
                "dateEn" to item.dateEn.trim().take(40).ifBlank { "TBD" },
                "dayEn" to item.dayEn.trim().take(30).ifBlank { "Sunday" },
                "startTime" to item.startTime.trim().take(20).ifBlank { "10:00 AM" },
                "endTime" to item.endTime.trim().take(20).ifBlank { "1:00 PM" },
                "roomEn" to item.roomEn.trim().take(40).ifBlank { "Room 101" },
                "instructions" to item.instructions.trim().take(300),
                "published" to item.isPublished,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExamRoutine(routineId: String): Result<Unit> =
        deleteById("exam_routines", routineId)

    fun observeSyllabi(): Flow<List<SyllabusItem>> = flow {
        val user = auth.currentUser ?: error("User must be signed in")
        val path = "syllabi"
        val query = if (isBootstrappedMasterAdmin(user)) db.collection(path) else db.collection(path).whereEqualTo("published", true)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.toObjects(CloudSyllabusDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertSyllabus(item: SyllabusItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "syllabi/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("syllabi").document(safeId)
            val existing = docRef.get().await()
            val fields = mapOf(
                "className" to item.className.trim().take(40).ifBlank { "Class 10" },
                "subjectBn" to item.subjectBn.trim().take(80).ifBlank { item.subjectEn.trim().take(80) },
                "subjectEn" to item.subjectEn.trim().take(80).ifBlank { item.subjectBn.trim().take(80) },
                "term" to item.term.trim().take(60).ifBlank { "Annual 2026" },
                "chaptersBn" to item.chaptersBn.trim().take(500).ifBlank { "-" },
                "chaptersEn" to item.chaptersEn.trim().take(500).ifBlank { "-" },
                "notesBn" to item.notesBn.trim().take(300),
                "notesEn" to item.notesEn.trim().take(300),
                "published" to item.isPublished,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSyllabus(syllabusId: String): Result<Unit> =
        deleteById("syllabi", syllabusId)

    fun observeNotices(): Flow<List<NoticeItem>> = flow {
        val user = auth.currentUser ?: error("User must be signed in")
        val path = "notices"
        val query = if (isBootstrappedMasterAdmin(user)) db.collection(path) else db.collection(path).whereEqualTo("published", true)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.toObjects(CloudNoticeDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertNotice(item: NoticeItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "notices/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("notices").document(safeId)
            val existing = docRef.get().await()
            val fields = mapOf(
                "titleBn" to item.titleBn.trim().take(160),
                "titleEn" to item.titleEn.trim().take(160),
                "bodyBn" to item.bodyBn.trim().take(1000),
                "bodyEn" to item.bodyEn.trim().take(1000),
                "dateEn" to item.dateEn.trim().take(40).ifBlank { "Today" },
                "categoryBn" to item.categoryBn.trim().take(40).ifBlank { "Admin" },
                "categoryEn" to item.categoryEn.trim().take(40).ifBlank { "Admin" },
                "urgent" to item.isUrgent,
                "published" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> =
        deleteById("notices", noticeId)

    fun observeStudents(): Flow<List<StudentDirectoryItem>> = flow {
        val user = auth.currentUser ?: error("User must be signed in")
        val path = "students"
        val query = if (isBootstrappedMasterAdmin(user)) db.collection(path) else db.collection(path).whereEqualTo("ownerId", user.uid)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.toObjects(CloudStudentDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertStudent(item: StudentDirectoryItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "students/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("students").document(safeId)
            val existing = docRef.get().await()
            val fields = mapOf(
                "studentId" to item.studentId.trim().take(60),
                "nameBn" to item.nameBn.trim().take(100),
                "nameEn" to item.nameEn.trim().take(100),
                "className" to item.className.trim().take(40),
                "section" to item.section.trim().take(40),
                "roll" to item.roll.trim().take(30),
                "bloodGroup" to item.bloodGroup.trim().take(10),
                "gpa" to item.gpa.trim().take(20),
                "dateOfBirth" to item.dateOfBirth.trim().take(30),
                "gender" to item.gender.trim().take(20),
                "fatherName" to item.fatherName.trim().take(100),
                "motherName" to item.motherName.trim().take(100),
                "guardianName" to item.guardianNameEn.trim().take(100),
                "emergencyPhone" to item.emergencyPhone.trim().take(30),
                "address" to item.address.trim().take(200),
                "admissionDate" to item.admissionDate.trim().take(30),
                "academicYear" to item.academicYear.trim().take(20),
                "status" to item.status.trim().take(20),
                "userId" to item.userId.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentDocId: String): Result<Unit> =
        deleteById("students", studentDocId)

    fun observeTeachers(): Flow<List<TeacherItem>> = flow {
        auth.currentUser ?: error("User must be signed in")
        emitAll(
            db.collection("teachers").snapshots().map { snapshot ->
                snapshot.toObjects(CloudTeacherDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertTeacher(item: TeacherItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "teachers/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("teachers").document(safeId)
            val existing = docRef.get().await()
            val fields = mapOf(
                "nameBn" to item.nameBn.trim().take(100),
                "nameEn" to item.nameEn.trim().take(100),
                "subjectBn" to item.subjectBn.trim().take(80),
                "subjectEn" to item.subjectEn.trim().take(80),
                "qualification" to item.qualification.trim().take(80),
                "departmentBn" to item.departmentBn.trim().take(60),
                "departmentEn" to item.departmentEn.trim().take(60),
                "phone" to item.phone.trim().take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(teacherId: String): Result<Unit> =
        deleteById("teachers", teacherId)

    fun observeResults(): Flow<List<StudentResultItem>> = flow {
        val user = auth.currentUser ?: error("User must be signed in")
        val path = "results"
        val query = if (isBootstrappedMasterAdmin(user)) db.collection(path) else db.collection(path).whereEqualTo("ownerId", user.uid)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.toObjects(CloudResultDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertResult(item: StudentResultItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "results/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("results").document(safeId)
            val existing = docRef.get().await()
            val arr = JSONArray()
            item.subjectMarks.forEach { sm ->
                arr.put(JSONObject().apply {
                    put("subjectBn", sm.subjectBn)
                    put("subjectEn", sm.subjectEn)
                    put("fullMarks", sm.fullMarks)
                    put("passMarks", sm.passMarks)
                    put("obtainedMarks", sm.obtainedMarks)
                    put("grade", sm.grade)
                    put("gpa", sm.gpa)
                })
            }
            val fields = mapOf(
                "studentId" to item.studentId.trim().take(60),
                "studentNameBn" to item.studentNameBn.trim().take(100),
                "studentNameEn" to item.studentNameEn.trim().take(100),
                "roll" to item.roll.trim().take(30),
                "className" to item.className.trim().take(40),
                "section" to item.section.trim().take(40),
                "examName" to item.examName.trim().take(100),
                "subjectMarksJson" to arr.toString(),
                "totalMarks" to item.totalMarks,
                "totalFullMarks" to item.totalFullMarks,
                "gpa" to item.gpa.trim().take(20),
                "grade" to item.grade.trim().take(10),
                "position" to item.position.trim().take(20),
                "remarksBn" to item.remarksBn.trim().take(250),
                "remarksEn" to item.remarksEn.trim().take(250),
                "published" to item.isPublished,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteResult(resultId: String): Result<Unit> =
        deleteById("results", resultId)

    fun observeAdmitCards(): Flow<List<AdmitCardItem>> = flow {
        val user = auth.currentUser ?: error("User must be signed in")
        val path = "admit_cards"
        val query = if (isBootstrappedMasterAdmin(user)) db.collection(path) else db.collection(path).whereEqualTo("ownerId", user.uid)
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.toObjects(CloudAdmitCardDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertAdmitCard(item: AdmitCardItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "admit_cards/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("admit_cards").document(safeId)
            val existing = docRef.get().await()
            val fields = mapOf(
                "studentId" to item.studentId.trim().take(60),
                "studentNameBn" to item.studentNameBn.trim().take(100),
                "studentNameEn" to item.studentNameEn.trim().take(100),
                "className" to item.className.trim().take(40),
                "section" to item.section.trim().take(40),
                "roll" to item.roll.trim().take(30),
                "examName" to item.examName.trim().take(100),
                "examSession" to item.examSession.trim().take(30),
                "examDateRange" to item.examDateRange.trim().take(60),
                "examCenterEn" to item.examCenterEn.trim().take(150),
                "instructionsEn" to item.instructionsEn.trim().take(400),
                "published" to item.isPublished,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdmitCard(cardId: String): Result<Unit> =
        deleteById("admit_cards", cardId)

    fun observeBloodDonors(): Flow<List<BloodDonorItem>> = flow {
        auth.currentUser ?: error("User must be signed in")
        emitAll(
            db.collection("blood_donors").whereEqualTo("available", true).snapshots().map { snapshot ->
                snapshot.toObjects(CloudBloodDonorDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun upsertBloodDonor(item: BloodDonorItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "blood_donors/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("blood_donors").document(safeId)
            val existing = docRef.get().await()
            val fields = mapOf(
                "nameBn" to item.nameBn.trim().take(100),
                "nameEn" to item.nameEn.trim().take(100),
                "bloodGroup" to item.bloodGroup.trim().take(10),
                "roleBn" to item.roleBn.trim().take(60),
                "roleEn" to item.roleEn.trim().take(60),
                "areaBn" to item.areaBn.trim().take(100),
                "areaEn" to item.areaEn.trim().take(100),
                "phone" to item.phone.trim().take(30),
                "available" to item.available,
                "consented" to item.consented,
                "verified" to item.verified,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeBloodRequests(): Flow<List<BloodRequestItem>> = flow {
        auth.currentUser ?: error("User must be signed in")
        emitAll(
            db.collection("blood_requests").whereEqualTo("status", "OPEN").snapshots().map { snapshot ->
                snapshot.toObjects(CloudBloodRequestDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toDomain() }
            }
        )
    }

    suspend fun addBloodRequest(item: BloodRequestItem): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(item.id)
        val path = "blood_requests/$safeId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "patientName" to item.patientName.trim().take(100),
                "bloodGroup" to item.bloodGroup.trim().take(10),
                "unitsNeeded" to item.unitsNeeded.trim().take(30),
                "hospitalOrArea" to item.area.trim().take(140),
                "contactPhone" to item.contactPhone.trim().take(30),
                "urgency" to item.urgency.trim().take(30),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("blood_requests").document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeSchoolConfig(): Flow<CloudSchoolConfigDto?> = flow {
        auth.currentUser ?: error("User must be signed in")
        emitAll(
            db.collection("school_config").document(INSTITUTION_CONFIG_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        CloudSchoolConfigDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    suspend fun upsertSchoolConfig(
        schoolConfig: SchoolProfileConfig,
        heroInfo: HeroBannerInfo,
        principalInfo: PrincipalInfo,
        contactInfo: ContactInfo,
        smsSenderId: String
    ): Result<Unit> {
        val path = "school_config/$INSTITUTION_CONFIG_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("school_config").document(INSTITUTION_CONFIG_DOC_ID)
            val existing = docRef.get().await()
            val fields = mapOf(
                "schoolShortNameBn" to schoolConfig.schoolShortNameBn.trim().take(80).ifBlank { "স্কুল" },
                "schoolShortNameEn" to schoolConfig.schoolShortNameEn.trim().take(80).ifBlank { "School" },
                "schoolFullNameBn" to schoolConfig.schoolFullNameBn.trim().take(160).ifBlank { "শিক্ষা প্রতিষ্ঠান" },
                "schoolFullNameEn" to schoolConfig.schoolFullNameEn.trim().take(160).ifBlank { "Academic Institution" },
                "schoolCodePrefix" to schoolConfig.safeCodePrefix.take(20),
                "locationShortBn" to schoolConfig.locationShortBn.trim().take(80),
                "locationShortEn" to schoolConfig.locationShortEn.trim().take(80),
                "eiinNumber" to schoolConfig.eiinNumber.trim().take(40),
                "establishedYear" to schoolConfig.establishedYear.trim().take(20),
                "bkashNumber" to schoolConfig.bkashNumber.trim().take(30),
                "nagadNumber" to schoolConfig.nagadNumber.trim().take(30),
                "rocketNumber" to schoolConfig.rocketNumber.trim().take(30),
                "heroTitleBn" to heroInfo.titleBn.trim().take(200),
                "heroTitleEn" to heroInfo.titleEn.trim().take(200),
                "heroTaglineBn" to heroInfo.taglineBn.trim().take(400),
                "heroTaglineEn" to heroInfo.taglineEn.trim().take(400),
                "heroBadgeBn" to heroInfo.statusBadgeBn.trim().take(200),
                "heroBadgeEn" to heroInfo.statusBadgeEn.trim().take(200),
                "principalNameBn" to principalInfo.nameBn.trim().take(100),
                "principalNameEn" to principalInfo.nameEn.trim().take(100),
                "principalDesignationBn" to principalInfo.designationBn.trim().take(160),
                "principalDesignationEn" to principalInfo.designationEn.trim().take(160),
                "principalQuoteBn" to principalInfo.quoteBn.trim().take(500),
                "principalQuoteEn" to principalInfo.quoteEn.trim().take(500),
                "addressBn" to contactInfo.addressBn.trim().take(200),
                "addressEn" to contactInfo.addressEn.trim().take(200),
                "officePhone" to contactInfo.officePhone.trim().take(30),
                "hotline" to contactInfo.hotline.trim().take(30),
                "emergencyHelpline" to contactInfo.emergencyHelpline.trim().take(30),
                "email" to contactInfo.email.trim().take(120),
                "hoursBn" to contactInfo.hoursBn.trim().take(120),
                "hoursEn" to contactInfo.hoursEn.trim().take(120),
                "smsSenderId" to smsSenderId.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                docRef.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteById(collection: String, docId: String): Result<Unit> {
        val safeId = sanitizeFirestoreDocId(docId)
        val path = "$collection/$safeId"
        return try {
            requireUserId()
            db.collection(collection).document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeFirestoreDocId(rawId: String): String {
        val cleaned = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }.take(120)
    }

    companion object {
        private const val MASTER_ADMIN_EMAIL = "mijanurrahmanmiraj2006@gmail.com"
        private const val INSTITUTION_CONFIG_DOC_ID = "institution"
    }
}
