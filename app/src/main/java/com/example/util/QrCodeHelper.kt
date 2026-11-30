package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.StudentDirectoryItem
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject

data class ParsedStudentQr(
    val studentId: String,
    val name: String = "",
    val className: String = "",
    val groupName: String? = null,
    val roll: String = "",
    val guardianPhone: String = ""
)

object QrCodeHelper {

    fun encodeStudentQrPayload(
        student: StudentDirectoryItem,
        codePrefix: String = "MKGS"
    ): String {
        val group = student.resolvedGroupName()
        val safePrefix = codePrefix.uppercase().filter { it.isLetterOrDigit() }.ifBlank { "SCH" }
        return JSONObject().apply {
            put("type", "${safePrefix}_STUDENT_ID")
            put("studentId", student.studentId)
            put("name", student.nameEn)
            put("className", student.className)
            if (!group.isNullOrBlank()) {
                put("group", group)
            }
            put("roll", student.roll)
            put("guardianPhone", student.emergencyPhone)
        }.toString()
    }

    fun decodeStudentQrPayload(raw: String): ParsedStudentQr? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith("{")) {
            return try {
                val obj = JSONObject(trimmed)
                val studentId = obj.optString("studentId").trim()
                val roll = obj.optString("roll").trim()
                val className = obj.optString("className").trim()
                if (studentId.isEmpty() && roll.isEmpty()) {
                    null
                } else {
                    ParsedStudentQr(
                        studentId = studentId,
                        name = obj.optString("name").trim(),
                        className = className,
                        groupName = obj.optString("group").trim().takeIf { it.isNotEmpty() },
                        roll = roll,
                        guardianPhone = obj.optString("guardianPhone").trim()
                    )
                }
            } catch (_: Exception) {
                null
            }
        }

        if (trimmed.contains("|")) {
            val parts = trimmed.split("|").map { it.trim() }
            if (parts.isNotEmpty() && parts[0].isNotEmpty()) {
                return ParsedStudentQr(
                    studentId = parts[0],
                    className = parts.getOrNull(1).orEmpty(),
                    groupName = parts.getOrNull(2)?.takeIf { it.isNotEmpty() },
                    roll = parts.getOrNull(3).orEmpty(),
                    guardianPhone = parts.getOrNull(4).orEmpty()
                )
            }
        }

        return ParsedStudentQr(studentId = trimmed)
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512, fallbackCode: String = "SCHOOL"): Bitmap {
        val safeContent = content.ifBlank { fallbackCode.ifBlank { "SCHOOL" } }
        val safeSize = sizePx.coerceIn(128, 1024)
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val bitMatrix = QRCodeWriter().encode(
            safeContent,
            BarcodeFormat.QR_CODE,
            safeSize,
            safeSize,
            hints
        )
        val pixels = IntArray(safeSize * safeSize)
        for (y in 0 until safeSize) {
            val offset = y * safeSize
            for (x in 0 until safeSize) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, safeSize, 0, 0, safeSize, safeSize)
        }
    }
}
