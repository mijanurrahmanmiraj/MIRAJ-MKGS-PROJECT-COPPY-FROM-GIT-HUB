package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

data class SimSmsDispatchResult(
    val smsSent: Boolean,
    val statusNote: String,
    val formattedMessage: String
)

object SimSmsHelper {

    fun hasSendSmsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasTelephonyFeature(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    }

    fun isSimReady(context: Context): Boolean {
        if (!hasTelephonyFeature(context)) return false
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return false
        return tm.simState != TelephonyManager.SIM_STATE_ABSENT &&
            tm.simState != TelephonyManager.SIM_STATE_UNKNOWN
    }

    fun normalizePhoneNumber(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        if (trimmed.isEmpty()) return ""
        val keepPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (keepPlus) "+$digits" else digits
    }

    fun buildAttendanceSmsMessage(
        schoolName: String,
        studentName: String,
        roll: String,
        className: String,
        status: String,
        date: String,
        time: String
    ): String {
        val clsPart = if (className.isNotBlank()) "$className, " else ""
        return "[$schoolName] Attendance Update: $studentName ($clsPart" +
            "Roll: $roll) marked $status on $date at $time."
    }

    @Suppress("DEPRECATION")
    fun sendAttendanceSms(
        context: Context,
        rawPhone: String,
        schoolName: String,
        studentName: String,
        roll: String,
        className: String,
        status: String,
        date: String,
        time: String
    ): SimSmsDispatchResult {
        val message = buildAttendanceSmsMessage(
            schoolName = schoolName,
            studentName = studentName,
            roll = roll,
            className = className,
            status = status,
            date = date,
            time = time
        )
        val cleanPhone = normalizePhoneNumber(rawPhone)
        if (cleanPhone.length < 6) {
            return SimSmsDispatchResult(
                smsSent = false,
                statusNote = "Invalid or missing guardian phone number",
                formattedMessage = message
            )
        }
        if (!hasSendSmsPermission(context)) {
            return SimSmsDispatchResult(
                smsSent = false,
                statusNote = "SEND_SMS permission required to auto-send via SIM",
                formattedMessage = message
            )
        }
        if (!hasTelephonyFeature(context)) {
            return SimSmsDispatchResult(
                smsSent = false,
                statusNote = "Device does not support SIM SMS telephony",
                formattedMessage = message
            )
        }

        return try {
            val smsManager: SmsManager? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
            } else {
                SmsManager.getDefault()
            }
            if (smsManager == null) {
                return SimSmsDispatchResult(
                    smsSent = false,
                    statusNote = "SIM SmsManager unavailable on device",
                    formattedMessage = message
                )
            }
            val parts = smsManager.divideMessage(message)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(cleanPhone, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(cleanPhone, null, message, null, null)
            }
            SimSmsDispatchResult(
                smsSent = true,
                statusNote = "SIM SMS sent to $cleanPhone at $time",
                formattedMessage = message
            )
        } catch (se: SecurityException) {
            SimSmsDispatchResult(
                smsSent = false,
                statusNote = se.message ?: "SEND_SMS permission denied",
                formattedMessage = message
            )
        } catch (e: Exception) {
            SimSmsDispatchResult(
                smsSent = false,
                statusNote = e.localizedMessage ?: "Failed to queue SIM SMS",
                formattedMessage = message
            )
        }
    }
}
