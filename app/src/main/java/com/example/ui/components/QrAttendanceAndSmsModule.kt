package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.*
import com.example.ui.theme.*
import com.example.util.QrCodeHelper
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmartQrAttendanceSection(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDownloadQrIdCardPdf: (StudentDirectoryItem) -> Unit,
    onPrintQrIdCardPdf: (StudentDirectoryItem) -> Unit,
    onLaunchSmsApp: (phonesCsv: String, messageBody: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla

    if (!uiState.isStaffOrAdmin) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.softBlueCard,
            border = BorderStroke(1.dp, ext.softBlueBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qr_attendance_readonly_notice")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = if (isBn) {
                        "স্মার্ট QR উপস্থিতি ও অটো SMS (শুধুমাত্র শিক্ষক/অ্যাডমিন)"
                    } else {
                        "Smart QR Attendance & Auto SMS (Authorized Staff Only)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBn) {
                        "QR আইডি কার্ড তৈরি, ক্যামেরা স্ক্যান এবং অভিভাবক SMS পাঠানো শুধুমাত্র মাস্টার অ্যাডমিন, পরিচালক এবং শিক্ষকদের জন্য সীমাবদ্ধ। শিক্ষার্থীরা উপরে 'Student Academic Portal'-এ 'Attendance' বেছে নিজের উপস্থিতির তথ্য দেখতে পারবেন।"
                    } else {
                        "QR ID card generation, camera scanning, and parent SMS dispatch are restricted to Master Admin, Director, and Teachers. Students have read-only access to their own attendance via the Student Academic Portal above."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
                if (uiState.isStudent) {
                    val ownRecord = viewModel.getScanRecordForStudentToday(
                        uiState.studentProfile.studentId,
                        uiState
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ownRecord != null) ext.emeraldTint else ext.subtleSurface,
                        border = BorderStroke(
                            1.dp,
                            if (ownRecord != null) ext.emerald else ext.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (ownRecord != null) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (ownRecord != null) ext.emerald else ext.mutedText
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${uiState.studentProfile.nameBn} (${uiState.studentProfile.studentId})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (ownRecord != null) {
                                        if (isBn) "আজ (${uiState.qrAttendanceDateIso}) উপস্থিত • সময়: ${ownRecord.timestampLabel}"
                                        else "Marked Present today (${uiState.qrAttendanceDateIso}) at ${ownRecord.timestampLabel}"
                                    } else {
                                        if (isBn) "আজ (${uiState.qrAttendanceDateIso}) এখনো স্ক্যান করা হয়নি (${uiState.studentProfile.attendancePercent} গড় উপস্থিতি)"
                                        else "No QR scan recorded yet today (${uiState.qrAttendanceDateIso}) • Overall: ${uiState.studentProfile.attendancePercent}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ownRecord != null) ext.emerald else ext.mutedText
                                )
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = { viewModel.openModal(ActiveModal.CONTROL_PANEL) },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "শিক্ষক / অ্যাডমিন লগইন করুন" else "Teacher / Admin Sign In",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        return
    }

    // Staff/Admin Interactive State
    var showScannerDialog by remember { mutableStateOf(false) }
    var showGatewayConfig by remember { mutableStateOf(false) }
    var selectedStudentId by remember(uiState.studentsDirectory) {
        mutableStateOf(uiState.studentsDirectory.firstOrNull()?.studentId ?: "")
    }
    var listTabIndex by remember { mutableIntStateOf(0) } // 0 = Absent, 1 = Present
    var smsTemplateLangBn by remember(isBn) { mutableStateOf(isBn) }

    val filteredStudents = remember(uiState.studentsDirectory, uiState.qrAttendanceClassFilter) {
        viewModel.getFilteredDirectoryStudents(uiState)
    }
    val presentStudents = remember(
        uiState.studentsDirectory,
        uiState.qrAttendanceClassFilter,
        uiState.qrAttendanceDateIso,
        uiState.attendanceScanRecords
    ) {
        viewModel.getPresentStudentsForFilter(uiState)
    }
    val absentStudents = remember(
        uiState.studentsDirectory,
        uiState.qrAttendanceClassFilter,
        uiState.qrAttendanceDateIso,
        uiState.attendanceScanRecords
    ) {
        viewModel.getAbsentStudentsForFilter(uiState)
    }

    val selectedStudent = remember(uiState.studentsDirectory, filteredStudents, selectedStudentId) {
        uiState.studentsDirectory.firstOrNull { it.studentId == selectedStudentId }
            ?: filteredStudents.firstOrNull()
            ?: uiState.studentsDirectory.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_qr_attendance_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Attendance Summary & Camera Scanner Launch Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, ext.emerald.copy(alpha = 0.4f)),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.emeraldTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = ext.emerald)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "স্মার্ট QR আইডি ও অটো উপস্থিতি" else "Smart QR ID & Auto-Attendance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isBn) "ক্যামেরা স্ক্যান ও তাৎক্ষণিক অভিভাবক SMS" else "Real-time camera scan & instant parent SMS alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }

                // Class Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("ALL") + uiState.schoolConfig.effectiveClasses).forEach { cls ->
                        FilterChip(
                            selected = uiState.qrAttendanceClassFilter == cls,
                            onClick = { viewModel.setQrAttendanceClassFilter(cls) },
                            label = {
                                Text(
                                    if (cls == "ALL") (if (isBn) "সকল শ্রেণি" else "All Classes") else cls,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                    }
                }

                // Date Picker / Field Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.qrAttendanceDateIso,
                        onValueChange = { viewModel.setQrAttendanceDate(it) },
                        label = { Text(if (isBn) "তারিখ (YYYY-MM-DD)" else "Date (YYYY-MM-DD)") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val today = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
                            viewModel.setQrAttendanceDate(today)
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(if (isBn) "আজ" else "Today", fontWeight = FontWeight.Bold)
                    }
                }

                // Live Present / Absent / Total Counters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendanceCountChip(
                        label = if (isBn) "উপস্থিত" else "Present",
                        count = presentStudents.size,
                        containerColor = ext.emeraldTint,
                        contentColor = ext.emerald,
                        modifier = Modifier.weight(1f)
                    )
                    AttendanceCountChip(
                        label = if (isBn) "অনুপস্থিত" else "Absent",
                        count = absentStudents.size,
                        containerColor = ext.softRoseCard,
                        contentColor = ext.roseAccent,
                        modifier = Modifier.weight(1f)
                    )
                    AttendanceCountChip(
                        label = if (isBn) "মোট" else "Total",
                        count = filteredStudents.size,
                        containerColor = ext.softBlueCard,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Scan ID Card with Camera CTA
                Button(
                    onClick = { showScannerDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.emerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("scan_qr_camera_button")
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "ক্যামেরা দিয়ে আইডি কার্ড স্ক্যান করুন" else "Scan ID Card with Camera",
                        fontWeight = FontWeight.Bold
                    )
                }

                // Green Confirmation Card for Latest Scan
                uiState.lastQrScanBanner?.let { banner ->
                    val isDup = banner.isDuplicateToday
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDup) SoftAmberTint else ext.emeraldTint,
                        border = BorderStroke(1.5.dp, if (isDup) AmberAccent else ext.emerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_scan_confirmation_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isDup) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isDup) AmberAccent else ext.emerald,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isDup) {
                                        if (isBn) "আজ ইতিমধ্যে উপস্থিত চিহ্নিত (${banner.timestampLabel})"
                                        else "Already Marked Present Today (${banner.timestampLabel})"
                                    } else {
                                        if (isBn) "উপস্থিতি সফলভাবে রেকর্ড হয়েছে!" else "Attendance Marked Present!"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDup) AmberAccent else ext.emerald
                                )
                                val clsLabel = if (!banner.groupName.isNullOrBlank()) {
                                    "${banner.className} (${banner.groupName})"
                                } else banner.className
                                Text(
                                    text = "${if (isBn) banner.studentNameBn else banner.studentNameEn} • $clsLabel • Roll ${banner.roll}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "ID: ${banner.studentId} • ${if (isBn) "সময়" else "Time"}: ${banner.timestampLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                            IconButton(onClick = { viewModel.clearLastQrScanBanner() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                            }
                        }
                    }
                }
            }
        }

        // 2. Student QR ID Card Generator & Download / Print
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isBn) "শিক্ষার্থী স্মার্ট QR আইডি কার্ড জেনারেটর" else "Student QR ID Card Generator",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Student Selector Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredStudents.forEach { stu ->
                        FilterChip(
                            selected = selectedStudent?.studentId == stu.studentId,
                            onClick = { selectedStudentId = stu.studentId },
                            label = {
                                Text(
                                    text = "${stu.roll} • ${if (isBn) stu.nameBn else stu.nameEn}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                if (selectedStudent == null) {
                    QrEmptyNoticeBox(
                        message = if (isBn) "এই শ্রেণিতে কোনো শিক্ষার্থী পাওয়া যায়নি।" else "No students found in selected class filter."
                    )
                } else {
                    val qrPayload = remember(selectedStudent, uiState.schoolConfig.safeCodePrefix) {
                        QrCodeHelper.encodeStudentQrPayload(selectedStudent, uiState.schoolConfig.safeCodePrefix)
                    }
                    val qrBitmap = remember(qrPayload, uiState.schoolConfig.safeCodePrefix) {
                        QrCodeHelper.generateQrBitmap(qrPayload, 380, uiState.schoolConfig.safeCodePrefix)
                    }
                    val groupLabel = selectedStudent.resolvedGroupName()
                    val classDisplay = if (!groupLabel.isNullOrBlank()) {
                        "${selectedStudent.className} ($groupLabel)"
                    } else selectedStudent.className

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.subtleSurface,
                        border = BorderStroke(1.5.dp, ext.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_id_card_preview")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${if (isBn) uiState.schoolConfig.schoolShortNameBn else uiState.schoolConfig.schoolShortNameEn} • SMART ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.emerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isBn) selectedStudent.nameBn else selectedStudent.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "ID: ${selectedStudent.studentId}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$classDisplay • Roll: ${selectedStudent.roll}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "${if (isBn) "অভিভাবক" else "Guardian"}: ${selectedStudent.emergencyPhone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, ext.cardBorder)
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "QR code for ${selectedStudent.studentId}",
                                        modifier = Modifier
                                            .size(116.dp)
                                            .padding(6.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onDownloadQrIdCardPdf(selectedStudent) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.navyAction,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("download_qr_id_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "QR আইডি PDF" else "Download QR PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onPrintQrIdCardPdf(selectedStudent) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("print_qr_id_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = if (isBn) "প্রিন্ট আইডি কার্ড" else "Print QR ID Card")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Live Present / Absent Student Lists
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isBn) "উপস্থিত ও অনুপস্থিত তালিকা (${uiState.qrAttendanceDateIso})"
                    else "Live Present & Absent List (${uiState.qrAttendanceDateIso})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = listTabIndex == 0,
                        onClick = { listTabIndex = 0 },
                        label = {
                            Text(
                                text = if (isBn) "অনুপস্থিত (${absentStudents.size})" else "Absent (${absentStudents.size})",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = listTabIndex == 1,
                        onClick = { listTabIndex = 1 },
                        label = {
                            Text(
                                text = if (isBn) "উপস্থিত (${presentStudents.size})" else "Present (${presentStudents.size})",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                val shownList = if (listTabIndex == 0) absentStudents else presentStudents
                if (shownList.isEmpty()) {
                    QrEmptyNoticeBox(
                        message = if (listTabIndex == 0) {
                            if (isBn) "আজ সকল শিক্ষার্থী উপস্থিত রয়েছে!" else "All students are marked Present today!"
                        } else {
                            if (isBn) "এখনো কোনো শিক্ষার্থী স্ক্যান করা হয়নি।" else "No students marked Present yet."
                        }
                    )
                } else {
                    shownList.forEach { stu ->
                        val record = viewModel.getScanRecordForStudentToday(stu.studentId, uiState)
                        val isPresent = record != null
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPresent) ext.emeraldTint.copy(alpha = 0.55f) else ext.softRoseCard.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, if (isPresent) ext.emerald.copy(alpha = 0.35f) else ext.roseAccent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${stu.roll}. ${if (isBn) stu.nameBn else stu.nameEn}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${stu.className} • ID: ${stu.studentId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText
                                    )
                                    Text(
                                        text = if (isPresent) {
                                            "${if (isBn) "স্ক্যান সময়" else "Scanned"}: ${record?.timestampLabel} • ${stu.emergencyPhone}"
                                        } else {
                                            "${if (isBn) "অভিভাবক" else "Parent"}: ${stu.emergencyPhone}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPresent) ext.emerald else ext.roseAccent
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val statusType = if (isPresent) QrAttendanceStatus.PRESENT else QrAttendanceStatus.ABSENT
                                        viewModel.buildDefaultSmsAppPayload(statusType, smsTemplateLangBn, stu.studentId)
                                            .onSuccess { (phones, body) -> onLaunchSmsApp(phones, body) }
                                            .onFailure { err -> onShowMessage(err.message ?: "SMS error") }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sms,
                                        contentDescription = "Send SMS to ${stu.nameEn}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        viewModel.markStudentManualAttendance(stu.studentId, !isPresent)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = if (isPresent) {
                                            if (isBn) "অনুপস্থিত" else "Mark Absent"
                                        } else {
                                            if (isBn) "উপস্থিত" else "Mark Present"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Auto Parent SMS & Gateway / SIM Bridge Console
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SendToMobile, contentDescription = null, tint = ext.orangeAction)
                        Text(
                            text = if (isBn) "অটো অভিভাবক SMS ও গেটওয়ে" else "Auto Parent SMS & Gateway",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = { smsTemplateLangBn = !smsTemplateLangBn }) {
                        Text(
                            text = if (smsTemplateLangBn) "SMS: বাংলা" else "SMS: English",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Primary Bulk Dispatch Buttons
                Button(
                    onClick = {
                        viewModel.dispatchBulkParentSms(QrAttendanceStatus.ABSENT, smsTemplateLangBn)
                            .onSuccess { logs ->
                                val msg = if (uiState.smsGatewayConfig.webhookUrl.isBlank()) {
                                    if (isBn) "${logs.size} জন অনুপস্থিত অভিভাবকের SMS প্রস্তুত (গেটওয়ে URL নেই — নিচের Default SMS App বাটন ব্যবহার করুন)"
                                    else "Queued ${logs.size} absent parent SMS logs (configure Webhook or use Default SMS App below)"
                                } else {
                                    if (isBn) "অনুপস্থিত অভিভাবকদের SMS পাঠানো হচ্ছে..." else "Dispatching Absent parent SMS via Webhook..."
                                }
                                onShowMessage(msg)
                            }
                            .onFailure { err -> onShowMessage(err.message ?: "Dispatch failed") }
                    },
                    enabled = !uiState.isDispatchingSms && absentStudents.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.roseAccent, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("send_sms_absent_button")
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "সকল অনুপস্থিত অভিভাবককে SMS পাঠান (${absentStudents.size})"
                        else "Send SMS to All Absent Parents (${absentStudents.size})",
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        viewModel.dispatchBulkParentSms(QrAttendanceStatus.PRESENT, smsTemplateLangBn)
                            .onSuccess { logs ->
                                val msg = if (uiState.smsGatewayConfig.webhookUrl.isBlank()) {
                                    if (isBn) "${logs.size} জন উপস্থিত অভিভাবকের SMS প্রস্তুত"
                                    else "Queued ${logs.size} present parent SMS logs"
                                } else {
                                    if (isBn) "উপস্থিত অভিভাবকদের SMS পাঠানো হচ্ছে..." else "Dispatching Present parent SMS via Webhook..."
                                }
                                onShowMessage(msg)
                            }
                            .onFailure { err -> onShowMessage(err.message ?: "Dispatch failed") }
                    },
                    enabled = !uiState.isDispatchingSms && presentStudents.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("send_sms_present_button")
                ) {
                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "উপস্থিত অভিভাবকদের SMS পাঠান (${presentStudents.size})"
                        else "Send SMS to Present Parents (${presentStudents.size})",
                        fontWeight = FontWeight.Bold
                    )
                }

                // Fallback: Open Phone's Default SMS App
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.buildDefaultSmsAppPayload(QrAttendanceStatus.ABSENT, smsTemplateLangBn)
                                .onSuccess { (phones, body) -> onLaunchSmsApp(phones, body) }
                                .onFailure { err -> onShowMessage(err.message ?: "No recipients") }
                        },
                        enabled = absentStudents.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("fallback_sms_app_absent_button")
                    ) {
                        Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isBn) "SMS অ্যাপ (অনুপস্থিত)" else "SMS App (Absent)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.buildDefaultSmsAppPayload(QrAttendanceStatus.PRESENT, smsTemplateLangBn)
                                .onSuccess { (phones, body) -> onLaunchSmsApp(phones, body) }
                                .onFailure { err -> onShowMessage(err.message ?: "No recipients") }
                        },
                        enabled = presentStudents.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("fallback_sms_app_present_button")
                    ) {
                        Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isBn) "SMS অ্যাপ (উপস্থিত)" else "SMS App (Present)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // Expandable Webhook & Template Configuration
                OutlinedButton(
                    onClick = { showGatewayConfig = !showGatewayConfig },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Rounded.SettingsInputAntenna, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (showGatewayConfig) {
                            if (isBn) "SMS গেটওয়ে ও টেমপ্লেট সেটিংস লুকান" else "Hide SMS Gateway & Templates"
                        } else {
                            if (isBn) "SMS গেটওয়ে / SIM ব্রিজ ও টেমপ্লেট সেটিংস" else "Configure SMS Gateway / SIM Bridge & Templates"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (showGatewayConfig) {
                    SmsGatewayConfigEditor(
                        config = uiState.smsGatewayConfig,
                        defaultSenderId = "${uiState.schoolConfig.safeCodePrefix}-SCHOOL",
                        isBangla = isBn,
                        onSave = { updated ->
                            viewModel.updateSmsGatewayConfig(updated)
                                .onSuccess {
                                    onShowMessage(if (isBn) "SMS গেটওয়ে ও টেমপ্লেট সংরক্ষিত হয়েছে" else "SMS gateway & templates saved")
                                    showGatewayConfig = false
                                }
                                .onFailure { err -> onShowMessage(err.message ?: "Invalid configuration") }
                        }
                    )
                }

                // Delivery Status Logs
                if (uiState.smsDispatchLogs.isNotEmpty()) {
                    HorizontalDivider(color = ext.cardBorder)
                    Text(
                        text = if (isBn) "SMS ডেলিভারি লগ (${uiState.smsDispatchLogs.size})"
                        else "SMS Delivery Status Logs (${uiState.smsDispatchLogs.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    uiState.smsDispatchLogs.take(10).forEach { log ->
                        val (bg, fg) = when (log.status) {
                            SmsDeliveryStatus.SENT -> ext.emeraldTint to ext.emerald
                            SmsDeliveryStatus.PENDING -> SoftAmberTint to AmberAccent
                            SmsDeliveryStatus.FAILED -> ext.softRoseCard to ext.roseAccent
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.subtleSurface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${log.studentName} • ${log.recipientPhone}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(shape = RoundedCornerShape(50), color = bg) {
                                        Text(
                                            text = if (isBn) log.status.labelBn else log.status.labelEn,
                                            color = fg,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = log.messagePreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${log.channel} • ${log.timestamp}" + (log.errorNote?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScannerDialog) {
        CameraQrScannerDialog(
            isBangla = isBn,
            lastScanBanner = uiState.lastQrScanBanner,
            onQrDetected = { raw ->
                viewModel.recordQrAttendanceScan(raw, method = "QR Camera")
                    .onFailure { err -> onShowMessage(err.message ?: "Scan failed") }
            },
            onDismiss = { showScannerDialog = false }
        )
    }
}

@Composable
private fun QrEmptyNoticeBox(message: String) {
    val ext = LocalPortalColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun AttendanceCountChip(
    label: String,
    count: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SmsGatewayConfigEditor(
    config: SmsGatewayConfig,
    defaultSenderId: String,
    isBangla: Boolean,
    onSave: (SmsGatewayConfig) -> Unit
) {
    var webhookUrl by remember(config) { mutableStateOf(config.webhookUrl) }
    var apiKey by remember(config) { mutableStateOf(config.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var senderId by remember(config) { mutableStateOf(config.senderId) }
    var absBn by remember(config) { mutableStateOf(config.templateAbsentBn) }
    var absEn by remember(config) { mutableStateOf(config.templateAbsentEn) }
    var presBn by remember(config) { mutableStateOf(config.templatePresentBn) }
    var presEn by remember(config) { mutableStateOf(config.templatePresentEn) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = webhookUrl,
            onValueChange = { webhookUrl = it },
            label = { Text(if (isBangla) "SMS গেটওয়ে / SIM ব্রিজ Webhook URL (HTTPS)" else "SMS Gateway / SIM Bridge Webhook URL") },
            placeholder = { Text("https://sms.example.com/api/send") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text(if (isBangla) "API Key / Bearer Token (ঐচ্ছিক)" else "API Key / Bearer Token (Optional)") },
            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showApiKey = !showApiKey }) {
                    Icon(
                        imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showApiKey) "Hide API key" else "Show API key"
                    )
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = senderId,
            onValueChange = { senderId = it },
            label = { Text("Sender ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (isBangla) "প্লেসহোল্ডার: {name}, {class}, {roll}, {date}, {time}" else "Placeholders: {name}, {class}, {roll}, {date}, {time}",
            style = MaterialTheme.typography.labelSmall,
            color = LocalPortalColors.current.mutedText
        )
        OutlinedTextField(
            value = absBn,
            onValueChange = { absBn = it },
            label = { Text(if (isBangla) "অনুপস্থিত SMS টেমপ্লেট (বাংলা)" else "Absent Template (Bangla)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = absEn,
            onValueChange = { absEn = it },
            label = { Text(if (isBangla) "অনুপস্থিত SMS টেমপ্লেট (English)" else "Absent Template (English)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = presBn,
            onValueChange = { presBn = it },
            label = { Text(if (isBangla) "উপস্থিত SMS টেমপ্লেট (বাংলা)" else "Present Template (Bangla)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = presEn,
            onValueChange = { presEn = it },
            label = { Text(if (isBangla) "উপস্থিত SMS টেমপ্লেট (English)" else "Present Template (English)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onSave(
                    SmsGatewayConfig(
                        webhookUrl = webhookUrl.trim(),
                        apiKey = apiKey.trim(),
                        senderId = senderId.trim().ifBlank { defaultSenderId },
                        templateAbsentBn = absBn,
                        templateAbsentEn = absEn,
                        templatePresentBn = presBn,
                        templatePresentEn = presEn
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("save_sms_gateway_button")
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (isBangla) "গেটওয়ে ও টেমপ্লেট সংরক্ষণ করুন" else "Save Gateway & Templates", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CameraQrScannerDialog(
    isBangla: Boolean,
    lastScanBanner: QrScanResultBanner?,
    onQrDetected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalPortalColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var lastDecodedValue by remember { mutableStateOf("") }
    var lastDecodedTimeMs by remember { mutableLongStateOf(0L) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.navyAction)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = Color.White)
                        Text(
                            text = if (isBangla) "QR আইডি কার্ড স্ক্যানার" else "QR ID Card Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (!hasCameraPermission) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NoPhotography,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (isBangla) "QR স্ক্যান করতে ক্যামেরা অনুমতি প্রয়োজন" else "Camera permission is required to scan Student QR ID cards",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(if (isBangla) "ক্যামেরা অনুমতি দিন" else "Grant Camera Permission", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (cameraError != null) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp))
                            Text(
                                text = cameraError ?: "Camera unavailable",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        val cameraController = remember(context) {
                            LifecycleCameraController(context).apply {
                                cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                                setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
                            }
                        }
                        val barcodeScanner = remember {
                            val options = BarcodeScannerOptions.Builder()
                                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                                .build()
                            BarcodeScanning.getClient(options)
                        }
                        val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

                        DisposableEffect(lifecycleOwner, cameraController) {
                            try {
                                cameraController.setImageAnalysisAnalyzer(
                                    mainExecutor,
                                    MlKitAnalyzer(
                                        listOf(barcodeScanner),
                                        CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                                        mainExecutor
                                    ) { result ->
                                        val barcodes = result?.getValue(barcodeScanner)
                                        val raw = barcodes?.firstOrNull()?.rawValue?.trim()
                                        if (!raw.isNullOrEmpty()) {
                                            val now = System.currentTimeMillis()
                                            if (raw != lastDecodedValue || (now - lastDecodedTimeMs) > 2200L) {
                                                lastDecodedValue = raw
                                                lastDecodedTimeMs = now
                                                onQrDetected(raw)
                                            }
                                        }
                                    }
                                )
                                cameraController.bindToLifecycle(lifecycleOwner)
                            } catch (e: Exception) {
                                cameraError = e.message ?: "Unable to start camera"
                            }
                            onDispose {
                                cameraController.clearImageAnalysisAnalyzer()
                                cameraController.unbind()
                                barcodeScanner.close()
                            }
                        }

                        LaunchedEffect(torchEnabled) {
                            try {
                                cameraController.enableTorch(torchEnabled)
                            } catch (_: Exception) { }
                        }

                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    controller = cameraController
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Targeting Reticle
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .border(2.5.dp, ext.emerald, RoundedCornerShape(18.dp))
                        )

                        // Torch Toggle Button
                        IconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = "Toggle flashlight",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Status Strip inside Scanner Dialog
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (lastScanBanner != null) {
                        val isDup = lastScanBanner.isDuplicateToday
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDup) SoftAmberTint else ext.emeraldTint,
                            border = BorderStroke(1.dp, if (isDup) AmberAccent else ext.emerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDup) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDup) AmberAccent else ext.emerald
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (isBangla) lastScanBanner.studentNameBn else lastScanBanner.studentNameEn} (${lastScanBanner.studentId})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isDup) {
                                            if (isBangla) "আজ ইতিমধ্যে স্ক্যান করা হয়েছে (${lastScanBanner.timestampLabel})"
                                            else "Duplicate scan blocked — Already Present (${lastScanBanner.timestampLabel})"
                                        } else {
                                            if (isBangla) "উপস্থিত চিহ্নিত • ${lastScanBanner.timestampLabel}"
                                            else "Marked Present • ${lastScanBanner.timestampLabel}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDup) AmberAccent else ext.emerald
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (isBangla) "শিক্ষার্থীর QR আইডি কার্ডটি ফ্রেমের ভেতর ধরুন" else "Point the camera at the Student QR ID card inside the green frame",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(if (isBangla) "সম্পন্ন" else "Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
