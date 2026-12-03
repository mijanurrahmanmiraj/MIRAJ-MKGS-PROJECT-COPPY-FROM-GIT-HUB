package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.AppBuildTarget
import com.example.model.AppBuildTargetKind
import com.example.model.SchoolAttendanceRecord
import com.example.model.SchoolRecord
import com.example.model.SchoolStudentRecord
import com.example.model.SchoolTeacherRecord
import com.example.model.SchoolWorkspaceData
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SchoolDataExporter {

    fun safeFileStem(schoolName: String): String {
        val cleaned = schoolName.trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
        return cleaned.ifBlank { "school" }
    }

    private fun jsonStr(raw: String): String {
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

    /**
     * Generates an isolated JSON backup strictly for [school], filtering out any record
     * whose schoolId does not equal [school.schoolId].
     */
    fun buildSchoolJson(
        school: SchoolRecord,
        teachers: List<SchoolTeacherRecord>,
        students: List<SchoolStudentRecord>,
        attendance: List<SchoolAttendanceRecord>
    ): String {
        val sid = school.schoolId
        val scopedTeachers = teachers.filter { it.schoolId == sid }
        val scopedStudents = students.filter { it.schoolId == sid }
        val scopedAttendance = attendance.filter { it.schoolId == sid }

        val exportedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"exportedAt\": ${jsonStr(exportedAt)},")
        sb.appendLine("  \"school\": {")
        sb.appendLine("    \"schoolId\": ${jsonStr(school.schoolId)},")
        sb.appendLine("    \"schoolName\": ${jsonStr(school.schoolName)},")
        sb.appendLine("    \"schoolCode\": ${jsonStr(school.schoolCode)},")
        sb.appendLine("    \"address\": ${jsonStr(school.address)},")
        sb.appendLine("    \"directorName\": ${jsonStr(school.directorName)},")
        sb.appendLine("    \"directorEmail\": ${jsonStr(school.directorEmail)},")
        sb.appendLine("    \"isActive\": ${school.isActive}")
        sb.appendLine("  },")

        sb.appendLine("  \"teachers\": [")
        scopedTeachers.forEachIndexed { idx, t ->
            val comma = if (idx < scopedTeachers.lastIndex) "," else ""
            sb.appendLine(
                "    {\"teacherId\": ${jsonStr(t.id)}, \"schoolId\": ${jsonStr(t.schoolId)}, \"name\": ${jsonStr(t.name)}, \"emailOrPhone\": ${jsonStr(t.emailOrPhone)}, \"subject\": ${jsonStr(t.subject)}, \"phone\": ${jsonStr(t.phone)}, \"isActive\": ${t.isActive}}$comma"
            )
        }
        sb.appendLine("  ],")

        sb.appendLine("  \"students\": [")
        scopedStudents.forEachIndexed { idx, s ->
            val comma = if (idx < scopedStudents.lastIndex) "," else ""
            sb.appendLine(
                "    {\"studentId\": ${jsonStr(s.id)}, \"schoolId\": ${jsonStr(s.schoolId)}, \"name\": ${jsonStr(s.name)}, \"roll\": ${jsonStr(s.roll)}, \"className\": ${jsonStr(s.className)}, \"section\": ${jsonStr(s.section)}, \"idCardCode\": ${jsonStr(s.idCardCode)}, \"parentPhone\": ${jsonStr(s.parentPhone)}, \"guardianName\": ${jsonStr(s.guardianName)}, \"bloodGroup\": ${jsonStr(s.bloodGroup)}, \"isActive\": ${s.isActive}}$comma"
            )
        }
        sb.appendLine("  ],")

        sb.appendLine("  \"attendance\": [")
        scopedAttendance.forEachIndexed { idx, a ->
            val comma = if (idx < scopedAttendance.lastIndex) "," else ""
            sb.appendLine(
                "    {\"recordId\": ${jsonStr(a.id)}, \"schoolId\": ${jsonStr(a.schoolId)}, \"studentId\": ${jsonStr(a.studentId)}, \"studentName\": ${jsonStr(a.studentName)}, \"roll\": ${jsonStr(a.roll)}, \"className\": ${jsonStr(a.className)}, \"idCardCode\": ${jsonStr(a.idCardCode)}, \"parentPhone\": ${jsonStr(a.parentPhone)}, \"date\": ${jsonStr(a.date)}, \"time\": ${jsonStr(a.time)}, \"status\": ${jsonStr(a.status)}, \"scannedBy\": ${jsonStr(a.scannedBy)}, \"scannedByName\": ${jsonStr(a.scannedByName)}, \"smsSent\": ${a.smsSent}, \"smsStatusNote\": ${jsonStr(a.smsStatusNote)}}$comma"
            )
        }
        sb.appendLine("  ]")
        sb.append("}")
        return sb.toString()
    }

    /**
     * Generates an isolated CSV dataset strictly for [school], containing its students and attendance.
     */
    fun buildSchoolCsv(
        school: SchoolRecord,
        students: List<SchoolStudentRecord>,
        attendance: List<SchoolAttendanceRecord>
    ): String {
        val sid = school.schoolId
        val scopedStudents = students.filter { it.schoolId == sid }
        val scopedAttendance = attendance.filter { it.schoolId == sid }

        val sb = StringBuilder()
        sb.appendLine("# School Name,${csvCell(school.schoolName)},School Code,${csvCell(school.schoolCode)},School ID,${csvCell(sid)}")
        sb.appendLine("# STUDENTS (${scopedStudents.size})")
        sb.appendLine("studentId,name,roll,className,section,idCardCode,parentPhone,guardianName,bloodGroup,isActive")
        scopedStudents.forEach { s ->
            sb.appendLine(
                listOf(
                    s.id, s.name, s.roll, s.className, s.section,
                    s.idCardCode, s.parentPhone, s.guardianName, s.bloodGroup, s.isActive.toString()
                ).joinToString(",") { csvCell(it) }
            )
        }
        sb.appendLine()
        sb.appendLine("# ATTENDANCE (${scopedAttendance.size})")
        sb.appendLine("recordId,studentId,studentName,roll,className,date,time,status,parentPhone,scannedBy,smsSent,smsStatusNote")
        scopedAttendance.forEach { a ->
            sb.appendLine(
                listOf(
                    a.id, a.studentId, a.studentName, a.roll, a.className,
                    a.date, a.time, a.status, a.parentPhone, a.scannedBy,
                    a.smsSent.toString(), a.smsStatusNote
                ).joinToString(",") { csvCell(it) }
            )
        }
        return sb.toString()
    }

    /**
     * Generates an Android Studio Gradle build configuration spec for compiling a standalone
     * APK for [target] (either the Miraj Multiple Apps hub or a specific isolated school).
     */
    fun buildStandaloneApkBuildConfig(
        target: AppBuildTarget,
        school: SchoolRecord?,
        workspace: SchoolWorkspaceData?
    ): Pair<String, String> {
        val stem = target.apkFileName.removeSuffix(".apk")
        val fileName = "${stem}_standalone_build.gradle.kts"
        val classesCsv = school?.resolvedClasses?.joinToString(",") ?: target.supportedClassesLabel
        val escapedName = target.displayName.replace("\"", "\\\"")
        val lockedId = if (target.kind == AppBuildTargetKind.SCHOOL_STANDALONE) target.schoolId else ""
        val teacherTotal = workspace?.teachers?.size ?: target.teacherCount
        val studentTotal = workspace?.students?.size ?: target.studentCount
        val noticeTotal = workspace?.notices?.size ?: target.noticeCount

        val logoAsset = target.logoUri.ifBlank { school?.logoUri.orEmpty() }
        val bannerAsset = target.bannerUri.ifBlank { school?.bannerUri.orEmpty() }
        val escapedLogo = logoAsset.replace("\"", "\\\"")
        val escapedBanner = bannerAsset.replace("\"", "\\\"")

        val content = buildString {
            appendLine("// ===========================================================================")
            appendLine("// Standalone Android APK Build Config — Miraj CSE Multiple Apps Project")
            appendLine("// Target App Name  : ${target.displayName}")
            appendLine("// Target Type      : ${target.kind.wireValue}")
            appendLine("// Paired Data File : ${target.dataFileName}")
            appendLine("// Output APK Name  : ${target.apkFileName}")
            appendLine("// Application ID   : ${target.applicationId}")
            appendLine("// Supported Classes: ${target.supportedClassesLabel}")
            appendLine("// School Logo Asset: $logoAsset")
            appendLine("// Banner Asset     : $bannerAsset")
            appendLine("// Scoped Records   : Teachers=$teacherTotal, Students=$studentTotal, Notices=$noticeTotal")
            appendLine("//")
            appendLine("// Build Instructions (Android Studio / Gradle CLI):")
            appendLine("//   1. Apply these defaultConfig overrides in your standalone APK module.")
            appendLine("//   2. Bundle '${target.dataFileName}' inside app/src/main/assets/${target.dataFileName}.")
            appendLine("//   3. Run: gradle assembleRelease  -> outputs ${target.apkFileName}")
            appendLine("// ===========================================================================")
            appendLine()
            appendLine("android {")
            appendLine("    namespace = \"com.example\"")
            appendLine("    compileSdk = 36")
            appendLine()
            appendLine("    defaultConfig {")
            appendLine("        applicationId = \"${target.applicationId}\"")
            appendLine("        minSdk = 24")
            appendLine("        targetSdk = 36")
            appendLine("        versionCode = 1")
            appendLine("        versionName = \"1.0.0\"")
            appendLine()
            appendLine("        resValue(\"string\", \"app_name\", \"$escapedName\")")
            appendLine("        buildConfigField(\"String\", \"TARGET_KIND\", \"\\\"${target.kind.wireValue}\\\"\")")
            appendLine("        buildConfigField(\"String\", \"LOCKED_SCHOOL_ID\", \"\\\"$lockedId\\\"\")")
            appendLine("        buildConfigField(\"String\", \"SCHOOL_DATA_FILE\", \"\\\"${target.dataFileName}\\\"\")")
            appendLine("        buildConfigField(\"String\", \"SCHOOL_LOGO_ASSET\", \"\\\"$escapedLogo\\\"\")")
            appendLine("        buildConfigField(\"String\", \"SCHOOL_BANNER_ASSET\", \"\\\"$escapedBanner\\\"\")")
            appendLine("        buildConfigField(\"String\", \"SUPPORTED_CLASSES_CSV\", \"\\\"${classesCsv.replace("\"", "\\\"")}\\\"\")")
            appendLine("    }")
            appendLine("}")
        }
        return fileName to content
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun saveTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("Unable to open destination file stream")
    }

    fun saveToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        schoolFolder: String
    ): Result<String> = runCatching {
        val bytes = content.toByteArray(Charsets.UTF_8)
        val safeSubFolder = "MirajSchoolCSE/${safeFileStem(schoolFolder)}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$safeSubFolder")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create export file in Downloads")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Unable to write export stream")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/$safeSubFolder/$fileName"
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val dir = File(baseDir, safeSubFolder).apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            file.absolutePath
        }
    }
}
