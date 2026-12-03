package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AppRole
import com.example.model.MultiSchoolUser
import com.example.model.RoleAssignmentItem
import com.example.model.SchoolAttendanceRecord
import com.example.model.SchoolNoticeRecord
import com.example.model.SchoolRecord
import com.example.model.SchoolStudentRecord
import com.example.model.SchoolTeacherRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MultiSchoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google sign-in is required before accessing school data.")
    }

    private fun cleanDocId(raw: String, prefix: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(96)
        return if (cleaned.isNotBlank()) cleaned else "${prefix}_${UUID.randomUUID().toString().take(12)}"
    }

    private fun isBootstrappedMasterAdmin(user: FirebaseUser?): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email.equals(BOOTSTRAPPED_MASTER_ADMIN_EMAIL, ignoreCase = true)
    }

    companion object {
        const val BOOTSTRAPPED_MASTER_ADMIN_EMAIL = "mijanurrahmanmiraj2006@gmail.com"
    }

    private fun DocumentSnapshot.toMultiSchoolUser(): MultiSchoolUser? {
        if (!exists()) return null
        return MultiSchoolUser(
            userId = getString("userId").orEmpty().ifBlank { id },
            name = getString("name").orEmpty(),
            emailOrPhone = getString("emailOrPhone").orEmpty(),
            emailLower = getString("emailLower").orEmpty(),
            role = AppRole.fromWire(getString("role")),
            schoolId = getString("schoolId").orEmpty(),
            schoolName = getString("schoolName").orEmpty(),
            assignmentId = getString("assignmentId").orEmpty(),
            createdBy = getString("createdBy").orEmpty(),
            isActive = getBoolean("isActive") ?: true
        )
    }

    private fun DocumentSnapshot.toRoleAssignment(): RoleAssignmentItem {
        return RoleAssignmentItem(
            id = id,
            name = getString("name").orEmpty(),
            emailLower = getString("emailLower").orEmpty(),
            emailOrPhone = getString("emailOrPhone").orEmpty(),
            role = AppRole.fromWire(getString("role")),
            schoolId = getString("schoolId").orEmpty(),
            schoolName = getString("schoolName").orEmpty(),
            teacherDocId = getString("teacherDocId").orEmpty(),
            claimedUid = getString("claimedUid").orEmpty(),
            createdBy = getString("createdBy").orEmpty(),
            isActive = getBoolean("isActive") ?: true
        )
    }

    private fun DocumentSnapshot.toSchoolRecord(): SchoolRecord {
        val ts = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return SchoolRecord(
            schoolId = id,
            schoolName = getString("schoolName").orEmpty(),
            schoolCode = getString("schoolCode").orEmpty(),
            address = getString("address").orEmpty(),
            directorUid = getString("directorUid").orEmpty(),
            directorName = getString("directorName").orEmpty(),
            directorEmail = getString("directorEmail").orEmpty(),
            isActive = getBoolean("isActive") ?: true,
            createdBy = getString("createdBy").orEmpty(),
            createdAtMillis = ts?.toDate()?.time ?: 0L
        )
    }

    private fun DocumentSnapshot.toSchoolTeacher(schoolId: String): SchoolTeacherRecord {
        return SchoolTeacherRecord(
            id = id,
            schoolId = getString("schoolId").orEmpty().ifBlank { schoolId },
            userId = getString("userId").orEmpty(),
            assignmentId = getString("assignmentId").orEmpty(),
            name = getString("name").orEmpty(),
            emailOrPhone = getString("emailOrPhone").orEmpty(),
            subject = getString("subject").orEmpty(),
            phone = getString("phone").orEmpty(),
            qualification = getString("qualification").orEmpty(),
            isActive = getBoolean("isActive") ?: true,
            createdBy = getString("createdBy").orEmpty()
        )
    }

    private fun DocumentSnapshot.toSchoolStudent(schoolId: String): SchoolStudentRecord {
        return SchoolStudentRecord(
            id = id,
            schoolId = getString("schoolId").orEmpty().ifBlank { schoolId },
            name = getString("name").orEmpty(),
            roll = getString("roll").orEmpty(),
            className = getString("className").orEmpty(),
            section = getString("section").orEmpty(),
            idCardCode = getString("idCardCode").orEmpty(),
            parentPhone = getString("parentPhone").orEmpty(),
            guardianName = getString("guardianName").orEmpty(),
            bloodGroup = getString("bloodGroup").orEmpty().ifBlank { "O+" },
            isActive = getBoolean("isActive") ?: true
        )
    }

    private fun DocumentSnapshot.toSchoolAttendance(schoolId: String): SchoolAttendanceRecord {
        return SchoolAttendanceRecord(
            id = id,
            schoolId = getString("schoolId").orEmpty().ifBlank { schoolId },
            studentId = getString("studentId").orEmpty(),
            studentName = getString("studentName").orEmpty(),
            roll = getString("roll").orEmpty(),
            className = getString("className").orEmpty(),
            idCardCode = getString("idCardCode").orEmpty(),
            parentPhone = getString("parentPhone").orEmpty(),
            date = getString("date").orEmpty(),
            time = getString("time").orEmpty(),
            status = getString("status").orEmpty().ifBlank { "Present" },
            scannedBy = getString("scannedBy").orEmpty(),
            scannedByName = getString("scannedByName").orEmpty(),
            smsSent = getBoolean("smsSent") ?: false,
            smsStatusNote = getString("smsStatusNote").orEmpty()
        )
    }

    private fun DocumentSnapshot.toSchoolNotice(schoolId: String): SchoolNoticeRecord {
        return SchoolNoticeRecord(
            id = id,
            schoolId = getString("schoolId").orEmpty().ifBlank { schoolId },
            title = getString("title").orEmpty(),
            body = getString("body").orEmpty(),
            category = getString("category").orEmpty().ifBlank { "General" },
            dateLabel = getString("dateLabel").orEmpty(),
            urgent = getBoolean("urgent") ?: false,
            published = getBoolean("published") ?: true
        )
    }

    private fun <T> safeSnapshotFlow(
        path: String,
        opType: OperationType,
        uid: String,
        flowFactory: () -> Flow<T>
    ): Flow<T> = flow {
        emitAll(
            flowFactory().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, opType, path)
                }
                throw error
            }
        )
    }

    /**
     * Resolves and synchronizes the authenticated user's profile from `users/{uid}` and any
     * verified email role assignment in `role_assignments`.
     */
    suspend fun ensureUserAndResolveRole(firebaseUser: FirebaseUser): Result<MultiSchoolUser> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val emailRaw = firebaseUser.email?.trim().orEmpty().take(120)
            val emailLower = emailRaw.lowercase()
            val displayName = (firebaseUser.displayName ?: emailRaw.substringBefore("@"))
                .trim()
                .take(100)
                .ifBlank { "School User" }

            val userRef = db.collection("users").document(uid)
            val existingUserSnap = userRef.get().await()
            val existingUser = existingUserSnap.toMultiSchoolUser()

            if (isBootstrappedMasterAdmin(firebaseUser)) {
                if (existingUser == null) {
                    val payload = mapOf(
                        "userId" to uid,
                        "name" to displayName,
                        "emailOrPhone" to emailRaw,
                        "emailLower" to emailLower,
                        "role" to AppRole.MASTER_ADMIN.wireValue,
                        "schoolId" to "ALL",
                        "schoolName" to "All Schools (Platform)",
                        "assignmentId" to "",
                        "createdBy" to uid,
                        "isActive" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    userRef.set(payload).await()
                } else if (existingUser.role != AppRole.MASTER_ADMIN || existingUser.schoolId != "ALL" || !existingUser.isActive) {
                    userRef.update(
                        mapOf(
                            "name" to displayName,
                            "emailOrPhone" to emailRaw,
                            "emailLower" to emailLower,
                            "role" to AppRole.MASTER_ADMIN.wireValue,
                            "schoolId" to "ALL",
                            "schoolName" to "All Schools (Platform)",
                            "assignmentId" to "",
                            "isActive" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val resolved = userRef.get().await().toMultiSchoolUser()
                    ?: MultiSchoolUser(
                        userId = uid,
                        name = displayName,
                        emailOrPhone = emailRaw,
                        emailLower = emailLower,
                        role = AppRole.MASTER_ADMIN,
                        schoolId = "ALL",
                        schoolName = "All Schools (Platform)",
                        isActive = true
                    )
                return Result.success(resolved)
            }

            // Look up active role assignment for verified Google email
            val claimedAssignment: RoleAssignmentItem? = if (firebaseUser.isEmailVerified && emailLower.isNotBlank()) {
                runCatching {
                    db.collection("role_assignments")
                        .whereEqualTo("emailLower", emailLower)
                        .get()
                        .await()
                        .documents
                        .map { it.toRoleAssignment() }
                        .firstOrNull { it.isActive }
                }.getOrNull()
            } else {
                null
            }

            if (claimedAssignment != null) {
                val shouldUpdateFromAssignment = existingUser == null ||
                    (existingUser.isActive && (
                        existingUser.assignmentId != claimedAssignment.id ||
                            existingUser.role != claimedAssignment.role ||
                            existingUser.schoolId != claimedAssignment.schoolId ||
                            existingUser.schoolName != claimedAssignment.schoolName
                        ))

                if (existingUser == null) {
                    userRef.set(
                        mapOf(
                            "userId" to uid,
                            "name" to (claimedAssignment.name.ifBlank { displayName }),
                            "emailOrPhone" to emailRaw,
                            "emailLower" to emailLower,
                            "role" to claimedAssignment.role.wireValue,
                            "schoolId" to claimedAssignment.schoolId,
                            "schoolName" to claimedAssignment.schoolName,
                            "assignmentId" to claimedAssignment.id,
                            "createdBy" to uid,
                            "isActive" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (shouldUpdateFromAssignment) {
                    userRef.update(
                        mapOf(
                            "name" to (claimedAssignment.name.ifBlank { displayName }),
                            "emailOrPhone" to emailRaw,
                            "emailLower" to emailLower,
                            "role" to claimedAssignment.role.wireValue,
                            "schoolId" to claimedAssignment.schoolId,
                            "schoolName" to claimedAssignment.schoolName,
                            "assignmentId" to claimedAssignment.id,
                            "isActive" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                if (claimedAssignment.claimedUid != uid) {
                    runCatching {
                        db.collection("role_assignments").document(claimedAssignment.id)
                            .update(
                                mapOf(
                                    "claimedUid" to uid,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                }

                if (claimedAssignment.role == AppRole.PORICHALOK && claimedAssignment.schoolId.isNotBlank()) {
                    runCatching {
                        db.collection("schools").document(claimedAssignment.schoolId)
                            .update(
                                mapOf(
                                    "directorUid" to uid,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                }
            } else if (existingUser == null) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to displayName,
                        "emailOrPhone" to emailRaw.ifBlank { uid },
                        "emailLower" to emailLower,
                        "role" to AppRole.USER.wireValue,
                        "schoolId" to "",
                        "schoolName" to "",
                        "assignmentId" to "",
                        "createdBy" to uid,
                        "isActive" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val finalUser = userRef.get().await().toMultiSchoolUser()
                ?: throw IllegalStateException("Could not load user profile.")
            Result.success(finalUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCurrentUser(uid: String): Flow<MultiSchoolUser?> =
        safeSnapshotFlow("users/$uid", OperationType.GET, uid) {
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toMultiSchoolUser() }
        }

    fun observeAllSchools(): Flow<List<SchoolRecord>> {
        val uid = requireUid()
        return safeSnapshotFlow("schools", OperationType.LIST, uid) {
            db.collection("schools")
                .snapshots()
                .map { snap ->
                    snap.documents.map { it.toSchoolRecord() }
                        .sortedByDescending { it.createdAtMillis }
                }
        }
    }

    fun observeSchool(schoolId: String): Flow<SchoolRecord?> {
        val uid = requireUid()
        return safeSnapshotFlow("schools/$schoolId", OperationType.GET, uid) {
            db.collection("schools").document(schoolId)
                .snapshots()
                .map { snap -> if (snap.exists()) snap.toSchoolRecord() else null }
        }
    }

    fun observeSchoolTeachers(schoolId: String): Flow<List<SchoolTeacherRecord>> {
        val uid = requireUid()
        val path = "schools/$schoolId/teachers"
        return safeSnapshotFlow(path, OperationType.LIST, uid) {
            db.collection("schools").document(schoolId).collection("teachers")
                .snapshots()
                .map { snap -> snap.documents.map { it.toSchoolTeacher(schoolId) }.sortedBy { it.name.lowercase() } }
        }
    }

    fun observeSchoolStudents(schoolId: String): Flow<List<SchoolStudentRecord>> {
        val uid = requireUid()
        val path = "schools/$schoolId/students"
        return safeSnapshotFlow(path, OperationType.LIST, uid) {
            db.collection("schools").document(schoolId).collection("students")
                .snapshots()
                .map { snap -> snap.documents.map { it.toSchoolStudent(schoolId) }.sortedBy { it.roll } }
        }
    }

    fun observeSchoolAttendance(schoolId: String): Flow<List<SchoolAttendanceRecord>> {
        val uid = requireUid()
        val path = "schools/$schoolId/attendance"
        return safeSnapshotFlow(path, OperationType.LIST, uid) {
            db.collection("schools").document(schoolId).collection("attendance")
                .snapshots()
                .map { snap ->
                    snap.documents.map { it.toSchoolAttendance(schoolId) }
                        .sortedWith(compareByDescending<SchoolAttendanceRecord> { it.date }.thenByDescending { it.time })
                }
        }
    }

    fun observeSchoolNotices(schoolId: String, publishedOnly: Boolean): Flow<List<SchoolNoticeRecord>> {
        val uid = requireUid()
        val path = "schools/$schoolId/notices"
        val query = if (publishedOnly) {
            db.collection("schools").document(schoolId).collection("notices").whereEqualTo("published", true)
        } else {
            db.collection("schools").document(schoolId).collection("notices")
        }
        return safeSnapshotFlow(path, OperationType.LIST, uid) {
            query.snapshots().map { snap ->
                snap.documents.map { it.toSchoolNotice(schoolId) }
                    .sortedByDescending { it.dateLabel }
            }
        }
    }

    fun observeSchoolAssignments(schoolId: String): Flow<List<RoleAssignmentItem>> {
        val uid = requireUid()
        return safeSnapshotFlow("role_assignments", OperationType.LIST, uid) {
            db.collection("role_assignments")
                .whereEqualTo("schoolId", schoolId)
                .snapshots()
                .map { snap -> snap.documents.map { it.toRoleAssignment() }.sortedBy { it.name.lowercase() } }
        }
    }

    suspend fun createSchool(
        schoolName: String,
        schoolCode: String,
        address: String
    ): Result<SchoolRecord> {
        val cleanName = schoolName.trim().take(160)
        val cleanCode = schoolCode.trim().take(40)
        val cleanAddr = address.trim().take(250)
        require(cleanName.isNotEmpty()) { "School name is required" }
        require(cleanCode.isNotEmpty()) { "School code / EIIN is required" }
        require(cleanAddr.isNotEmpty()) { "School address is required" }

        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
        val schoolId = cleanDocId("sch_${slug}_${UUID.randomUUID().toString().take(6)}", "sch")
        val path = "schools/$schoolId"
        return try {
            val uid = requireUid()
            val payload = mapOf(
                "schoolName" to cleanName,
                "schoolCode" to cleanCode,
                "address" to cleanAddr,
                "directorUid" to "",
                "directorName" to "",
                "directorEmail" to "",
                "isActive" to true,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("schools").document(schoolId).set(payload).await()
            Result.success(
                SchoolRecord(
                    schoolId = schoolId,
                    schoolName = cleanName,
                    schoolCode = cleanCode,
                    address = cleanAddr,
                    isActive = true,
                    createdBy = uid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setSchoolActive(schoolId: String, active: Boolean): Result<Unit> {
        val path = "schools/$schoolId"
        return try {
            requireUid()
            db.collection("schools").document(schoolId)
                .update(mapOf("isActive" to active, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignUserRoleToSchool(
        name: String,
        email: String,
        role: AppRole,
        school: SchoolRecord
    ): Result<RoleAssignmentItem> {
        val cleanName = name.trim().take(100)
        val cleanEmail = email.trim().take(120)
        val emailLower = cleanEmail.lowercase()
        require(cleanName.isNotEmpty()) { "Full name is required" }
        require(emailLower.contains("@") && emailLower.length >= 5) { "Valid Google email address is required" }

        val asgId = cleanDocId("asg_${role.wireValue}_${school.schoolId.take(12)}_${UUID.randomUUID().toString().take(8)}", "asg")
        val path = "role_assignments/$asgId"
        return try {
            val uid = requireUid()
            val batch = db.batch()
            val asgRef = db.collection("role_assignments").document(asgId)
            batch.set(
                asgRef,
                mapOf(
                    "name" to cleanName,
                    "emailLower" to emailLower,
                    "emailOrPhone" to cleanEmail,
                    "role" to role.wireValue,
                    "schoolId" to school.schoolId,
                    "schoolName" to school.schoolName,
                    "teacherDocId" to "",
                    "claimedUid" to "",
                    "createdBy" to uid,
                    "isActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (role == AppRole.PORICHALOK) {
                val schoolRef = db.collection("schools").document(school.schoolId)
                batch.update(
                    schoolRef,
                    mapOf(
                        "directorName" to cleanName,
                        "directorEmail" to emailLower,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(
                RoleAssignmentItem(
                    id = asgId,
                    name = cleanName,
                    emailLower = emailLower,
                    emailOrPhone = cleanEmail,
                    role = role,
                    schoolId = school.schoolId,
                    schoolName = school.schoolName,
                    createdBy = uid,
                    isActive = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSchoolTeacher(
        school: SchoolRecord,
        existingTeacherId: String?,
        existingAssignmentId: String?,
        name: String,
        emailOrPhone: String,
        subject: String,
        phone: String,
        qualification: String,
        isActive: Boolean = true
    ): Result<SchoolTeacherRecord> {
        val cleanName = name.trim().take(100)
        val cleanLogin = emailOrPhone.trim().take(120)
        val cleanSubject = subject.trim().take(80)
        val cleanPhone = phone.trim().take(30)
        val cleanQual = qualification.trim().take(80)
        require(cleanName.isNotEmpty()) { "Teacher name is required" }
        require(cleanLogin.isNotEmpty()) { "Teacher email or phone is required" }

        val teacherId = existingTeacherId?.takeIf { it.isNotBlank() }
            ?: cleanDocId("tch_${UUID.randomUUID().toString().take(12)}", "tch")
        val hasEmail = cleanLogin.contains("@") && cleanLogin.length >= 5
        val asgId = if (hasEmail) {
            existingAssignmentId?.takeIf { it.isNotBlank() } ?: cleanDocId("asg_$teacherId", "asg")
        } else {
            ""
        }

        val path = "schools/${school.schoolId}/teachers/$teacherId"
        return try {
            val uid = requireUid()
            val teacherRef = db.collection("schools").document(school.schoolId)
                .collection("teachers").document(teacherId)
            val existingSnap = teacherRef.get().await()

            val batch = db.batch()
            if (!existingSnap.exists()) {
                batch.set(
                    teacherRef,
                    mapOf(
                        "ownerId" to uid,
                        "schoolId" to school.schoolId,
                        "userId" to "",
                        "assignmentId" to asgId,
                        "name" to cleanName,
                        "emailOrPhone" to cleanLogin,
                        "subject" to cleanSubject,
                        "phone" to cleanPhone,
                        "qualification" to cleanQual,
                        "isActive" to isActive,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    teacherRef,
                    mapOf(
                        "assignmentId" to asgId,
                        "name" to cleanName,
                        "emailOrPhone" to cleanLogin,
                        "subject" to cleanSubject,
                        "phone" to cleanPhone,
                        "qualification" to cleanQual,
                        "isActive" to isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (hasEmail && asgId.isNotBlank()) {
                val asgRef = db.collection("role_assignments").document(asgId)
                val asgSnap = asgRef.get().await()
                if (!asgSnap.exists()) {
                    batch.set(
                        asgRef,
                        mapOf(
                            "name" to cleanName,
                            "emailLower" to cleanLogin.lowercase(),
                            "emailOrPhone" to cleanLogin,
                            "role" to AppRole.TEACHER_ADMIN.wireValue,
                            "schoolId" to school.schoolId,
                            "schoolName" to school.schoolName,
                            "teacherDocId" to teacherId,
                            "claimedUid" to "",
                            "createdBy" to uid,
                            "isActive" to isActive,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        asgRef,
                        mapOf(
                            "name" to cleanName,
                            "emailLower" to cleanLogin.lowercase(),
                            "emailOrPhone" to cleanLogin,
                            "role" to AppRole.TEACHER_ADMIN.wireValue,
                            "schoolName" to school.schoolName,
                            "teacherDocId" to teacherId,
                            "isActive" to isActive,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(
                SchoolTeacherRecord(
                    id = teacherId,
                    schoolId = school.schoolId,
                    assignmentId = asgId,
                    name = cleanName,
                    emailOrPhone = cleanLogin,
                    subject = cleanSubject,
                    phone = cleanPhone,
                    qualification = cleanQual,
                    isActive = isActive,
                    createdBy = uid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setTeacherActive(
        schoolId: String,
        teacher: SchoolTeacherRecord,
        active: Boolean,
        claimedUidFromAssignment: String = ""
    ): Result<Unit> {
        val path = "schools/$schoolId/teachers/${teacher.id}"
        return try {
            requireUid()
            val batch = db.batch()
            val teacherRef = db.collection("schools").document(schoolId)
                .collection("teachers").document(teacher.id)
            batch.update(
                teacherRef,
                mapOf("isActive" to active, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (teacher.assignmentId.isNotBlank()) {
                val asgRef = db.collection("role_assignments").document(teacher.assignmentId)
                val asgSnap = asgRef.get().await()
                if (asgSnap.exists()) {
                    batch.update(
                        asgRef,
                        mapOf("isActive" to active, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            val targetUid = teacher.userId.ifBlank { claimedUidFromAssignment }
            if (targetUid.isNotBlank()) {
                val userRef = db.collection("users").document(targetUid)
                val userSnap = runCatching { userRef.get().await() }.getOrNull()
                if (userSnap != null && userSnap.exists()) {
                    batch.update(
                        userRef,
                        mapOf("isActive" to active, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(
        schoolId: String,
        teacher: SchoolTeacherRecord,
        claimedUidFromAssignment: String = ""
    ): Result<Unit> {
        val path = "schools/$schoolId/teachers/${teacher.id}"
        return try {
            requireUid()
            val batch = db.batch()
            batch.delete(db.collection("schools").document(schoolId).collection("teachers").document(teacher.id))
            if (teacher.assignmentId.isNotBlank()) {
                val asgRef = db.collection("role_assignments").document(teacher.assignmentId)
                val asgSnap = asgRef.get().await()
                if (asgSnap.exists()) {
                    batch.delete(asgRef)
                }
            }
            val targetUid = teacher.userId.ifBlank { claimedUidFromAssignment }
            if (targetUid.isNotBlank()) {
                val userRef = db.collection("users").document(targetUid)
                val userSnap = runCatching { userRef.get().await() }.getOrNull()
                if (userSnap != null && userSnap.exists()) {
                    batch.update(
                        userRef,
                        mapOf("isActive" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSchoolStudent(
        schoolId: String,
        student: SchoolStudentRecord
    ): Result<SchoolStudentRecord> {
        val cleanName = student.name.trim().take(100)
        val cleanRoll = student.roll.trim().take(30)
        val cleanClass = student.className.trim().take(40)
        val cleanSection = student.section.trim().take(40)
        val cleanCode = student.idCardCode.trim().take(120)
        val cleanPhone = student.parentPhone.trim().take(30)
        require(cleanName.isNotEmpty()) { "Student name is required" }
        require(cleanRoll.isNotEmpty()) { "Student roll is required" }
        require(cleanClass.isNotEmpty()) { "Class is required" }
        require(cleanCode.isNotEmpty()) { "ID card code is required" }
        require(cleanPhone.isNotEmpty()) { "Parent phone number is required for SMS alerts" }

        val studentId = student.id.trim().takeIf { it.isNotBlank() }
            ?: cleanDocId("stu_${cleanRoll}_${UUID.randomUUID().toString().take(8)}", "stu")
        val path = "schools/$schoolId/students/$studentId"
        return try {
            val uid = requireUid()
            val ref = db.collection("schools").document(schoolId).collection("students").document(studentId)
            val existing = ref.get().await()
            val fields = mapOf(
                "schoolId" to schoolId,
                "name" to cleanName,
                "roll" to cleanRoll,
                "className" to cleanClass,
                "section" to cleanSection,
                "idCardCode" to cleanCode,
                "parentPhone" to cleanPhone,
                "guardianName" to student.guardianName.trim().take(100),
                "bloodGroup" to student.bloodGroup.trim().take(10).ifBlank { "O+" },
                "isActive" to student.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                ref.set(fields + ("ownerId" to uid) + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "roll" to cleanRoll,
                        "className" to cleanClass,
                        "section" to cleanSection,
                        "idCardCode" to cleanCode,
                        "parentPhone" to cleanPhone,
                        "guardianName" to student.guardianName.trim().take(100),
                        "bloodGroup" to student.bloodGroup.trim().take(10).ifBlank { "O+" },
                        "isActive" to student.isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(
                student.copy(
                    id = studentId,
                    schoolId = schoolId,
                    name = cleanName,
                    roll = cleanRoll,
                    className = cleanClass,
                    section = cleanSection,
                    idCardCode = cleanCode,
                    parentPhone = cleanPhone
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSchoolStudent(schoolId: String, studentId: String): Result<Unit> {
        val path = "schools/$schoolId/students/$studentId"
        return try {
            requireUid()
            db.collection("schools").document(schoolId).collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createAttendanceRecord(
        schoolId: String,
        student: SchoolStudentRecord,
        date: String,
        time: String,
        status: String,
        scannedByName: String
    ): Result<SchoolAttendanceRecord> {
        val safeDate = date.trim().take(20)
        val recordId = cleanDocId("att_${safeDate}_${student.id}", "att")
        val path = "schools/$schoolId/attendance/$recordId"
        return try {
            val uid = requireUid()
            val ref = db.collection("schools").document(schoolId).collection("attendance").document(recordId)
            val existing = ref.get().await()
            if (existing.exists()) {
                return Result.success(existing.toSchoolAttendance(schoolId))
            }
            val safeTime = time.trim().take(30)
            val safeStatus = if (status in listOf("Present", "Late", "Absent")) status else "Present"
            val payload = mapOf(
                "ownerId" to uid,
                "schoolId" to schoolId,
                "studentId" to student.id,
                "studentName" to student.name.trim().take(100),
                "roll" to student.roll.trim().take(30),
                "className" to student.className.trim().take(40),
                "idCardCode" to student.idCardCode.trim().take(120),
                "parentPhone" to student.parentPhone.trim().take(30),
                "date" to safeDate,
                "time" to safeTime,
                "status" to safeStatus,
                "scannedBy" to uid,
                "scannedByName" to scannedByName.trim().take(100),
                "smsSent" to false,
                "smsStatusNote" to "Sending SIM SMS...",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                SchoolAttendanceRecord(
                    id = recordId,
                    schoolId = schoolId,
                    studentId = student.id,
                    studentName = student.name,
                    roll = student.roll,
                    className = student.className,
                    idCardCode = student.idCardCode,
                    parentPhone = student.parentPhone,
                    date = safeDate,
                    time = safeTime,
                    status = safeStatus,
                    scannedBy = uid,
                    scannedByName = scannedByName,
                    smsSent = false,
                    smsStatusNote = "Sending SIM SMS..."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAttendanceSmsStatus(
        schoolId: String,
        recordId: String,
        smsSent: Boolean,
        statusNote: String
    ): Result<Unit> {
        val path = "schools/$schoolId/attendance/$recordId"
        return try {
            requireUid()
            db.collection("schools").document(schoolId).collection("attendance").document(recordId)
                .update(
                    mapOf(
                        "smsSent" to smsSent,
                        "smsStatusNote" to statusNote.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSchoolNotice(
        schoolId: String,
        notice: SchoolNoticeRecord
    ): Result<Unit> {
        val cleanTitle = notice.title.trim().take(160)
        val cleanBody = notice.body.trim().take(1000)
        val cleanCategory = notice.category.trim().take(40).ifBlank { "General" }
        require(cleanTitle.isNotEmpty()) { "Notice title is required" }
        require(cleanBody.isNotEmpty()) { "Notice details are required" }

        val noticeId = notice.id.trim().takeIf { it.isNotBlank() }
            ?: cleanDocId("nt_${UUID.randomUUID().toString().take(12)}", "nt")
        val path = "schools/$schoolId/notices/$noticeId"
        return try {
            val uid = requireUid()
            val ref = db.collection("schools").document(schoolId).collection("notices").document(noticeId)
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "schoolId" to schoolId,
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "category" to cleanCategory,
                        "dateLabel" to notice.dateLabel.trim().take(40),
                        "urgent" to notice.urgent,
                        "published" to notice.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "category" to cleanCategory,
                        "dateLabel" to notice.dateLabel.trim().take(40),
                        "urgent" to notice.urgent,
                        "published" to notice.published,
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

    suspend fun deleteSchoolNotice(schoolId: String, noticeId: String): Result<Unit> {
        val path = "schools/$schoolId/notices/$noticeId"
        return try {
            requireUid()
            db.collection("schools").document(schoolId).collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
