package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.*
import com.example.ui.components.AddEditAdmitCardDialog
import com.example.ui.components.AddEditExamRoutineDialog
import com.example.ui.components.AddEditResultDialog
import com.example.ui.components.AddEditStudentDialog
import com.example.ui.components.AddEditSyllabusDialog
import com.example.ui.components.AddEditTeacherDialog
import com.example.ui.components.FeeReceiptPreviewCard
import com.example.ui.components.SmartQrAttendanceSection
import com.example.ui.components.StudentAcademicPortalCard
import com.example.ui.components.StudentFeePaymentSectionCard
import com.example.ui.components.ViewStudentDetailsDialog
import com.example.ui.theme.*
import com.example.viewmodel.AcademicSubTab
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel

@Composable
fun AcademicTabScreen(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onOpenModal: (ActiveModal) -> Unit,
    onDownloadRoutinePdf: (String, List<ExamRoutineItem>, Boolean) -> Unit,
    onPrintRoutinePdf: (String, List<ExamRoutineItem>) -> Unit,
    onDownloadSyllabusPdf: (String, String, List<SyllabusItem>, Boolean) -> Unit,
    onPrintSyllabusPdf: (String, String, List<SyllabusItem>) -> Unit,
    onDownloadResultPdf: (StudentResultItem, Boolean) -> Unit,
    onPrintResultPdf: (StudentResultItem) -> Unit,
    onDownloadPortalPdf: (PortalPreviewRecord) -> Unit,
    onPrintPortalPdf: (PortalPreviewRecord) -> Unit,
    onDownloadBlankAdmissionPdf: (String?, String?) -> Unit,
    onPrintBlankAdmissionPdf: (String?, String?) -> Unit,
    onDownloadQrIdCardPdf: (StudentDirectoryItem) -> Unit,
    onPrintQrIdCardPdf: (StudentDirectoryItem) -> Unit,
    onLaunchSmsApp: (String, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla

    var editingRoutine by remember { mutableStateOf<ExamRoutineItem?>(null) }
    var showRoutineDialog by remember { mutableStateOf(false) }
    var deleteRoutineConfirmId by remember { mutableStateOf<String?>(null) }

    var editingSyllabus by remember { mutableStateOf<SyllabusItem?>(null) }
    var showSyllabusDialog by remember { mutableStateOf(false) }
    var deleteSyllabusConfirmId by remember { mutableStateOf<String?>(null) }

    var editingResult by remember { mutableStateOf<StudentResultItem?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var deleteResultConfirmId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isBn) "একাডেমিক পোর্টাল" else "Academic Portal",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        StudentAcademicPortalCard(
            uiState = uiState,
            viewModel = viewModel,
            onDownloadPdf = onDownloadPortalPdf,
            onPrintPdf = onPrintPortalPdf,
            onDownloadBlankAdmissionPdf = onDownloadBlankAdmissionPdf,
            onPrintBlankAdmissionPdf = onPrintBlankAdmissionPdf
        )

        // Sub-Tabs: Exam Routine | Syllabus | Results | Calendar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AcademicSubTab.entries.forEach { sub ->
                val selected = uiState.selectedAcademicSubTab == sub
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.selectAcademicSubTab(sub) },
                    label = {
                        Text(
                            text = if (isBn) sub.labelBn else sub.labelEn,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("academic_subtab_${sub.name.lowercase()}")
                )
            }
        }

        when (uiState.selectedAcademicSubTab) {
            AcademicSubTab.ROUTINE -> {
                val availableClasses = if (uiState.isStudent && uiState.currentUser?.className != null) {
                    listOf(uiState.currentUser.className)
                } else {
                    uiState.schoolConfig.effectiveClasses
                }
                val activeClass = if (uiState.selectedClassFilter in availableClasses) {
                    uiState.selectedClassFilter
                } else availableClasses.first()

                val filteredRoutines = uiState.examRoutines.filter { it.className == activeClass }

                ClassFilterStrip(
                    classes = availableClasses,
                    selectedClass = activeClass,
                    onSelect = { viewModel.updateClassFilter(it) }
                )

                // Admin Add + Student/Staff Download & Print Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.canManageRoutine) {
                        Button(
                            onClick = {
                                editingRoutine = null
                                showRoutineDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_routine_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "রুটিন যোগ" else "Add Routine", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    FilledTonalButton(
                        onClick = { onDownloadRoutinePdf(activeClass, filteredRoutines, false) },
                        enabled = filteredRoutines.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("download_routine_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "PDF সেভ" else "Save PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onDownloadRoutinePdf(activeClass, filteredRoutines, true) },
                        enabled = filteredRoutines.isNotEmpty()
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = if (isBn) "ফোল্ডার বেছে সেভ" else "Save As", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = { onPrintRoutinePdf(activeClass, filteredRoutines) },
                        enabled = filteredRoutines.isNotEmpty(),
                        modifier = Modifier.testTag("print_routine_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = if (isBn) "প্রিন্ট PDF" else "Print PDF", modifier = Modifier.size(16.dp))
                    }
                }

                if (filteredRoutines.isEmpty()) {
                    EmptySectionCard(
                        message = if (isBn) "$activeClass-এর জন্য কোনো প্রকাশিত পরীক্ষার রুটিন পাওয়া যায়নি।" else "No exam routine published for $activeClass yet."
                    )
                } else {
                    filteredRoutines.forEach { exam ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (exam.isPublished) ext.cardBorder else AmberAccent.copy(alpha = 0.5f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(SoftAmberTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.EventNote, contentDescription = null, tint = AmberAccent)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isBn) exam.subjectBn else exam.subjectEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${exam.examName} • ${exam.className} (${exam.section})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${exam.dateEn} (${if (isBn) exam.dayBn else exam.dayEn}) • ${exam.timeEn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Surface(shape = RoundedCornerShape(50), color = ext.softBlueCard) {
                                            Text(
                                                text = if (isBn) exam.roomBn else exam.roomEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (!exam.isPublished) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = if (isBn) "অপ্রকাশিত" else "Unpublished",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                if (exam.instructions.isNotBlank()) {
                                    Text(
                                        text = exam.instructions,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }

                                if (uiState.canManageRoutine) {
                                    AdminItemActionRow(
                                        isPublished = exam.isPublished,
                                        isBangla = isBn,
                                        onTogglePublish = {
                                            viewModel.toggleRoutinePublish(exam.id).onSuccess {
                                                onShowMessage(if (it.isPublished) (if (isBn) "রুটিন প্রকাশিত হয়েছে" else "Routine published") else (if (isBn) "রুটিন অপ্রকাশিত করা হয়েছে" else "Routine unpublished"))
                                            }
                                        },
                                        onEdit = {
                                            editingRoutine = exam
                                            showRoutineDialog = true
                                        },
                                        onDelete = { deleteRoutineConfirmId = exam.id }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AcademicSubTab.SYLLABUS -> {
                val availableClasses = if (uiState.isStudent && uiState.currentUser?.className != null) {
                    listOf(uiState.currentUser.className)
                } else {
                    uiState.schoolConfig.effectiveClasses
                }
                val activeClass = if (uiState.selectedClassFilter in availableClasses) {
                    uiState.selectedClassFilter
                } else availableClasses.first()

                val classSyllabi = uiState.syllabi.filter { it.className == activeClass }
                val subjects = listOf("ALL") + classSyllabi.map { it.subjectEn }.distinct()
                val activeSubject = if (uiState.selectedSyllabusSubjectFilter in subjects) {
                    uiState.selectedSyllabusSubjectFilter
                } else "ALL"

                val visibleSyllabi = if (activeSubject == "ALL") {
                    classSyllabi
                } else {
                    classSyllabi.filter { it.subjectEn == activeSubject }
                }

                ClassFilterStrip(
                    classes = availableClasses,
                    selectedClass = activeClass,
                    onSelect = { viewModel.updateClassFilter(it) }
                )

                // Subject Filter Strip with "All Subjects"
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjects.forEach { subj ->
                        FilterChip(
                            selected = activeSubject == subj,
                            onClick = { viewModel.updateSyllabusSubjectFilter(subj) },
                            label = {
                                Text(
                                    if (subj == "ALL") {
                                        if (isBn) "সব বিষয় (All Subjects)" else "All Subjects"
                                    } else subj
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.canManageSyllabus) {
                        Button(
                            onClick = {
                                editingSyllabus = null
                                showSyllabusDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_syllabus_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "সিলেবাস যোগ" else "Add Syllabus", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    FilledTonalButton(
                        onClick = { onDownloadSyllabusPdf(activeClass, activeSubject, visibleSyllabi, false) },
                        enabled = visibleSyllabi.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("download_syllabus_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "PDF সেভ" else "Save PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onDownloadSyllabusPdf(activeClass, activeSubject, visibleSyllabi, true) },
                        enabled = visibleSyllabi.isNotEmpty()
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = "Save As", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = { onPrintSyllabusPdf(activeClass, activeSubject, visibleSyllabi) },
                        enabled = visibleSyllabi.isNotEmpty(),
                        modifier = Modifier.testTag("print_syllabus_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = "Print PDF", modifier = Modifier.size(16.dp))
                    }
                }

                if (visibleSyllabi.isEmpty()) {
                    EmptySectionCard(
                        message = if (isBn) "$activeClass-এর জন্য সিলেবাস শীঘ্রই যুক্ত হবে।" else "No syllabus items found for $activeClass."
                    )
                } else {
                    visibleSyllabi.forEach { sy ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (sy.isPublished) ext.cardBorder else AmberAccent.copy(alpha = 0.5f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${if (isBn) sy.subjectBn else sy.subjectEn} • ${sy.className}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(shape = RoundedCornerShape(50), color = SoftTealTint) {
                                        Text(
                                            text = sy.term,
                                            color = TealAccent,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (isBn) sy.chaptersBn else sy.chaptersEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isBn) sy.notesBn else sy.notesEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                                if (!sy.isPublished) {
                                    Text(
                                        text = if (isBn) "অপ্রকাশিত" else "Unpublished",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (uiState.canManageSyllabus) {
                                    AdminItemActionRow(
                                        isPublished = sy.isPublished,
                                        isBangla = isBn,
                                        onTogglePublish = {
                                            viewModel.toggleSyllabusPublish(sy.id)
                                        },
                                        onEdit = {
                                            editingSyllabus = sy
                                            showSyllabusDialog = true
                                        },
                                        onDelete = { deleteSyllabusConfirmId = sy.id }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AcademicSubTab.RESULT -> {
                if (!uiState.isLoggedIn) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.softBlueCard,
                        border = BorderStroke(1.dp, ext.softBlueBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Text(
                                text = if (isBn) "ফলাফল দেখতে অনুগ্রহ করে লগইন করুন" else "Sign in required to view academic results",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) "নিরাপত্তার স্বার্থে শিক্ষার্থীরা শুধুমাত্র নিজ নিজ অ্যাকাউন্ট থেকে নিজের ফলাফল দেখতে পারবেন।" else "For student privacy, students can only view their own published results after signing in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                            Button(
                                onClick = { onOpenModal(ActiveModal.LOGIN) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
                            ) {
                                Text(if (isBn) "পোর্টালে লগইন করুন" else "Sign In to Portal", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    if (uiState.canManageResult) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (listOf("ALL") + uiState.schoolConfig.effectiveClasses).forEach { cls ->
                                    FilterChip(
                                        selected = uiState.selectedResultClassFilter == cls,
                                        onClick = { viewModel.updateResultClassFilter(cls) },
                                        label = { Text(if (cls == "ALL") (if (isBn) "সব শ্রেণি" else "All") else cls) }
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    editingResult = null
                                    showResultDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                                modifier = Modifier.testTag("add_result_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isBn) "ফলাফল যোগ" else "Add Result", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    val shownResults = if (uiState.isStudent) {
                        uiState.studentResults
                    } else if (uiState.selectedResultClassFilter == "ALL") {
                        uiState.studentResults
                    } else {
                        uiState.studentResults.filter { it.className == uiState.selectedResultClassFilter }
                    }

                    if (shownResults.isEmpty()) {
                        EmptySectionCard(
                            message = if (isBn) "কোনো প্রকাশিত ফলাফল পাওয়া যায়নি।" else "No published results available."
                        )
                    } else {
                        shownResults.forEach { res ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (res.isPublished) ext.cardBorder else AmberAccent.copy(alpha = 0.5f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isBn) res.studentNameBn else res.studentNameEn,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "ID: ${res.studentId} • Roll: ${res.roll} • ${res.className} (${res.section})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.mutedText
                                            )
                                            Text(
                                                text = res.examName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Surface(shape = RoundedCornerShape(12.dp), color = ext.emeraldTint) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("GPA ${res.gpa}", color = ext.emerald, fontWeight = FontWeight.ExtraBold)
                                                Text("${res.grade} • ${res.position}", style = MaterialTheme.typography.labelSmall, color = ext.emerald)
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = ext.cardBorder)

                                    res.subjectMarks.forEach { sm ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isBn) sm.subjectBn else sm.subjectEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1.4f)
                                            )
                                            Text(
                                                text = "${sm.obtainedMarks}/${sm.fullMarks}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(0.8f)
                                            )
                                            Text(
                                                text = "${sm.grade} (${sm.gpa})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface) {
                                        Text(
                                            text = "${if (isBn) "মোট নম্বর" else "Total"}: ${res.totalMarks}/${res.totalFullMarks} • ${if (isBn) res.remarksBn else res.remarksEn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.fillMaxWidth().padding(9.dp)
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = { onDownloadResultPdf(res, false) },
                                            modifier = Modifier.weight(1f).testTag("download_result_pdf_${res.studentId}")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isBn) "PDF ডাউনলোড" else "Download PDF", maxLines = 1)
                                        }
                                        OutlinedButton(onClick = { onDownloadResultPdf(res, true) }) {
                                            Icon(Icons.Rounded.FolderOpen, contentDescription = "Save As", modifier = Modifier.size(16.dp))
                                        }
                                        OutlinedButton(
                                            onClick = { onPrintResultPdf(res) },
                                            modifier = Modifier.testTag("print_result_pdf_${res.studentId}")
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = "Print", modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    if (uiState.canManageResult) {
                                        AdminItemActionRow(
                                            isPublished = res.isPublished,
                                            isBangla = isBn,
                                            onTogglePublish = { viewModel.toggleResultPublish(res.id) },
                                            onEdit = {
                                                editingResult = res
                                                showResultDialog = true
                                            },
                                            onDelete = { deleteResultConfirmId = res.id }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AcademicSubTab.ATTENDANCE -> {
                SmartQrAttendanceSection(
                    uiState = uiState,
                    viewModel = viewModel,
                    onDownloadQrIdCardPdf = onDownloadQrIdCardPdf,
                    onPrintQrIdCardPdf = onPrintQrIdCardPdf,
                    onLaunchSmsApp = onLaunchSmsApp,
                    onShowMessage = onShowMessage
                )
            }

            AcademicSubTab.CALENDAR -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTabActionCard(
                        title = if (isBn) "ই-লাইব্রেরি" else "E-Library",
                        subtitle = "${uiState.libraryBooks.size} Books",
                        icon = Icons.Rounded.AutoStories,
                        tint = PurpleAccent,
                        bg = SoftPurpleTint,
                        onClick = { onOpenModal(ActiveModal.E_LIBRARY) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTabActionCard(
                        title = if (isBn) "প্রবেশপত্র" else "Admit Card",
                        subtitle = "PDF & Print",
                        icon = Icons.Rounded.Badge,
                        tint = DeepNavy,
                        bg = SoftBlueTint,
                        onClick = { onOpenModal(ActiveModal.ADMIT_CARD) },
                        modifier = Modifier.weight(1f)
                    )
                }

                uiState.academicEvents.forEach { event ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = SoftTealTint) {
                                Text(
                                    text = if (isBn) event.dateBn else event.dateEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TealAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isBn) event.titleBn else event.titleEn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(if (isBn) event.typeBn else event.typeEn, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showRoutineDialog) {
        AddEditExamRoutineDialog(
            initial = editingRoutine,
            defaultClass = uiState.selectedClassFilter,
            isBangla = isBn,
            allowedClasses = uiState.schoolConfig.effectiveClasses,
            onDismiss = { showRoutineDialog = false },
            onSave = { item ->
                viewModel.upsertExamRoutine(item).onSuccess {
                    showRoutineDialog = false
                    onShowMessage(if (isBn) "পরীক্ষার রুটিন সংরক্ষিত হয়েছে" else "Exam routine saved")
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Unauthorized")
                }
            }
        )
    }

    if (deleteRoutineConfirmId != null) {
        ConfirmDeleteDialog(
            isBangla = isBn,
            onConfirm = {
                viewModel.deleteExamRoutine(deleteRoutineConfirmId!!).onSuccess {
                    onShowMessage(if (isBn) "রুটিন মুছে ফেলা হয়েছে" else "Routine deleted")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                deleteRoutineConfirmId = null
            },
            onDismiss = { deleteRoutineConfirmId = null }
        )
    }

    if (showSyllabusDialog) {
        AddEditSyllabusDialog(
            initial = editingSyllabus,
            defaultClass = uiState.selectedClassFilter,
            isBangla = isBn,
            allowedClasses = uiState.schoolConfig.effectiveClasses,
            onDismiss = { showSyllabusDialog = false },
            onSave = { item ->
                viewModel.upsertSyllabus(item).onSuccess {
                    showSyllabusDialog = false
                    onShowMessage(if (isBn) "সিলেবাস সংরক্ষিত হয়েছে" else "Syllabus saved")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
            }
        )
    }

    if (deleteSyllabusConfirmId != null) {
        ConfirmDeleteDialog(
            isBangla = isBn,
            onConfirm = {
                viewModel.deleteSyllabus(deleteSyllabusConfirmId!!).onSuccess {
                    onShowMessage(if (isBn) "সিলেবাস মুছে ফেলা হয়েছে" else "Syllabus deleted")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                deleteSyllabusConfirmId = null
            },
            onDismiss = { deleteSyllabusConfirmId = null }
        )
    }

    if (showResultDialog) {
        AddEditResultDialog(
            initial = editingResult,
            isBangla = isBn,
            schoolConfig = uiState.schoolConfig,
            onDismiss = { showResultDialog = false },
            onSave = { item ->
                viewModel.upsertResult(item).onSuccess {
                    showResultDialog = false
                    onShowMessage(if (isBn) "ফলাফল সংরক্ষিত হয়েছে" else "Result saved")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
            }
        )
    }

    if (deleteResultConfirmId != null) {
        ConfirmDeleteDialog(
            isBangla = isBn,
            onConfirm = {
                viewModel.deleteResult(deleteResultConfirmId!!).onSuccess {
                    onShowMessage(if (isBn) "ফলাফল মুছে ফেলা হয়েছে" else "Result deleted")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                deleteResultConfirmId = null
            },
            onDismiss = { deleteResultConfirmId = null }
        )
    }
}

@Composable
fun TeachersTabScreen(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onSelectDept: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val departments = listOf("ALL", "প্রশাসন", "বিজ্ঞান", "ভাষা", "প্রযুক্তি", "প্রাথমিক")

    var editingTeacher by remember { mutableStateOf<TeacherItem?>(null) }
    var showTeacherDialog by remember { mutableStateOf(false) }
    var deleteTeacherConfirmId by remember { mutableStateOf<String?>(null) }

    val filtered = if (uiState.selectedTeacherDept == "ALL") {
        uiState.teachers
    } else {
        uiState.teachers.filter { it.departmentBn == uiState.selectedTeacherDept }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isBn) "নিবেদিত শিক্ষকমণ্ডলী" else "Dedicated Faculty Directory",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (uiState.canManageTeachers) {
                Button(
                    onClick = {
                        editingTeacher = null
                        showTeacherDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_teacher_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "শিক্ষক যোগ" else "Add Teacher", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            departments.forEach { dept ->
                val selected = uiState.selectedTeacherDept == dept
                FilterChip(
                    selected = selected,
                    onClick = { onSelectDept(dept) },
                    label = {
                        Text(
                            text = if (dept == "ALL") {
                                if (isBn) "সকল বিভাগ" else "All Depts"
                            } else dept
                        )
                    }
                )
            }
        }

        filtered.forEach { teacher ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ext.softBlueCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (if (isBn) teacher.nameBn else teacher.nameEn).take(1),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) teacher.nameBn else teacher.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) teacher.subjectBn else teacher.subjectEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${teacher.qualification} • ${if (isBn) teacher.departmentBn else teacher.departmentEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                        IconButton(
                            onClick = { onDialPhone(teacher.phone) },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ext.emeraldTint)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = if (isBn) "কল করুন" else "Call",
                                tint = ext.emerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (uiState.canManageTeachers) {
                        HorizontalDivider(color = ext.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    editingTeacher = teacher
                                    showTeacherDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("edit_teacher_${teacher.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isBn) "এডিট" else "Edit", style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { deleteTeacherConfirmId = teacher.id },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.roseAccent),
                                border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("delete_teacher_${teacher.id}")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isBn) "ডিলিট" else "Delete", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTeacherDialog) {
        AddEditTeacherDialog(
            initial = editingTeacher,
            isBangla = isBn,
            onDismiss = { showTeacherDialog = false },
            onSave = { item ->
                viewModel.upsertTeacher(item).onSuccess {
                    showTeacherDialog = false
                    onShowMessage(if (isBn) "শিক্ষকের তথ্য সংরক্ষিত হয়েছে" else "Teacher saved successfully")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
            }
        )
    }

    if (deleteTeacherConfirmId != null) {
        ConfirmDeleteDialog(
            isBangla = isBn,
            onConfirm = {
                viewModel.deleteTeacher(deleteTeacherConfirmId!!).onSuccess {
                    onShowMessage(if (isBn) "শিক্ষক তালিকা থেকে মুছে ফেলা হয়েছে" else "Teacher deleted")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                deleteTeacherConfirmId = null
            },
            onDismiss = { deleteTeacherConfirmId = null }
        )
    }
}

@Composable
fun StudentsTabScreen(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onOpenModal: (ActiveModal) -> Unit,
    onToggleClub: (String) -> Unit,
    onDownloadAdmitCardPdf: (AdmitCardItem, List<ExamRoutineItem>, Boolean) -> Unit,
    onPrintAdmitCardPdf: (AdmitCardItem, List<ExamRoutineItem>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla

    var editingAdmitCard by remember { mutableStateOf<AdmitCardItem?>(null) }
    var showAdmitDialog by remember { mutableStateOf(false) }
    var deleteAdmitConfirmId by remember { mutableStateOf<String?>(null) }

    var editingStudent by remember { mutableStateOf<StudentDirectoryItem?>(null) }
    var viewingStudent by remember { mutableStateOf<StudentDirectoryItem?>(null) }
    var showStudentDialog by remember { mutableStateOf(false) }
    var deleteStudentConfirmId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isBn) "শিক্ষার্থী ও প্রবেশপত্র পোর্টাল" else "Students & Admit Card Portal",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTabActionCard(
                title = if (isBn) "আইডি ও প্রোফাইল" else "ID & Profile",
                subtitle = if (uiState.isLoggedIn) uiState.studentProfile.studentId else (if (isBn) "লগইন করুন" else "Sign In"),
                icon = Icons.Rounded.Badge,
                tint = DeepNavy,
                bg = SoftBlueTint,
                onClick = { onOpenModal(ActiveModal.STUDENT_PROFILE) },
                modifier = Modifier.weight(1f)
            )
            QuickTabActionCard(
                title = if (isBn) "রক্তদাতা নেটওয়ার্ক" else "Blood Donors",
                subtitle = "${uiState.bloodDonors.size} Active",
                icon = Icons.Rounded.Bloodtype,
                tint = RoseAccent,
                bg = SoftRoseTint,
                onClick = { onOpenModal(ActiveModal.BLOOD_DONORS) },
                modifier = Modifier.weight(1f)
            )
        }

        if (uiState.isStaffOrAdmin) {
            QuickTabActionCard(
                title = if (isBn) "স্মার্ট QR আইডি কার্ড ও অটো উপস্থিতি" else "Smart QR ID Card & Auto Attendance",
                subtitle = if (isBn) "ক্যামেরা স্ক্যান ও অভিভাবক SMS" else "Camera Scan & Parent SMS",
                icon = Icons.Rounded.QrCodeScanner,
                tint = ext.emerald,
                bg = ext.emeraldTint,
                onClick = { onOpenModal(ActiveModal.QR_ATTENDANCE) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Admit Card Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isBn) "প্রবেশপত্র (Admit Card)" else "Official Admit Cards",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (uiState.canManageAdmitCard) {
                Button(
                    onClick = {
                        editingAdmitCard = null
                        showAdmitDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_admit_card_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "প্রবেশপত্র তৈরি" else "Add Admit Card", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!uiState.isLoggedIn) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.softBlueCard,
                border = BorderStroke(1.dp, ext.softBlueBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "নিজের প্রবেশপত্র ও তথ্য দেখতে লগইন করুন" else "Sign in to access your Admit Card & student profile",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { onOpenModal(ActiveModal.LOGIN) },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
                    ) {
                        Text(if (isBn) "লগইন করুন" else "Sign In", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Search & Class Filter Bar for Admit Cards (All, Play, KG, Class 1..10)
            if (!uiState.isStudent) {
                OutlinedTextField(
                    value = uiState.admitCardSearchQuery,
                    onValueChange = { viewModel.updateAdmitCardSearch(it) },
                    placeholder = { Text(if (isBn) "নাম, আইডি বা রোল দিয়ে প্রবেশপত্র খুঁজুন..." else "Search admit cards by name, ID, roll...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admit_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("ALL") + uiState.schoolConfig.effectiveClasses).forEach { cls ->
                        val count = if (cls == "ALL") uiState.admitCards.size else uiState.admitCards.count { it.className == cls }
                        FilterChip(
                            selected = uiState.selectedAdmitClassFilter == cls,
                            onClick = { viewModel.updateAdmitCardFilter(cls) },
                            label = {
                                Text(
                                    if (cls == "ALL") {
                                        if (isBn) "সব ($count)" else "All ($count)"
                                    } else "$cls ($count)"
                                )
                            }
                        )
                    }
                }
            }

            val admitQuery = uiState.admitCardSearchQuery.trim().lowercase()
            val shownAdmitCards = uiState.admitCards.filter { card ->
                val matchesClass = uiState.isStudent ||
                    uiState.selectedAdmitClassFilter == "ALL" ||
                    card.className == uiState.selectedAdmitClassFilter
                val matchesSearch = admitQuery.isEmpty() ||
                    card.studentNameBn.lowercase().contains(admitQuery) ||
                    card.studentNameEn.lowercase().contains(admitQuery) ||
                    card.studentId.lowercase().contains(admitQuery) ||
                    card.roll.lowercase().contains(admitQuery)
                matchesClass && matchesSearch
            }

            if (shownAdmitCards.isEmpty()) {
                EmptySectionCard(
                    message = if (isBn) "নির্বাচিত শ্রেণি বা অনুসন্ধানে কোনো প্রবেশপত্র পাওয়া যায়নি।" else "No Admit Card matching filter or search."
                )
            } else {
                shownAdmitCards.forEach { card ->
                    val linkedRoutines = uiState.examRoutines.filter {
                        it.className == card.className && it.isPublished
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (card.isPublished) ext.cardBorder else AmberAccent.copy(alpha = 0.5f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_student_avatar),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(54.dp).clip(CircleShape).border(1.5.dp, ext.softBlueBorder, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (isBn) card.studentNameBn else card.studentNameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("ID: ${card.studentId} • Roll: ${card.roll}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                    Text("${card.className} (${card.section}) • ${card.examName} (${card.examSession})", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                }
                            }
                            Text(
                                text = "${if (isBn) "কেন্দ্র" else "Center"}: ${if (isBn) card.examCenterBn else card.examCenterEn}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "${if (isBn) "সংযুক্ত রুটিন" else "Integrated Routine"}: ${linkedRoutines.size} ${if (isBn) "টি পরীক্ষা" else "exams"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.emerald,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { onDownloadAdmitCardPdf(card, linkedRoutines, false) },
                                    modifier = Modifier.weight(1f).testTag("download_admit_pdf_${card.studentId}")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "PDF ডাউনলোড" else "Download PDF", maxLines = 1)
                                }
                                OutlinedButton(onClick = { onDownloadAdmitCardPdf(card, linkedRoutines, true) }) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Save As", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = { onPrintAdmitCardPdf(card, linkedRoutines) },
                                    modifier = Modifier.testTag("print_admit_pdf_${card.studentId}")
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = "Print", modifier = Modifier.size(16.dp))
                                }
                            }
                            if (uiState.canManageAdmitCard) {
                                AdminItemActionRow(
                                    isPublished = card.isPublished,
                                    isBangla = isBn,
                                    onTogglePublish = { viewModel.toggleAdmitCardPublish(card.id) },
                                    onEdit = {
                                        editingAdmitCard = card
                                        showAdmitDialog = true
                                    },
                                    onDelete = { deleteAdmitConfirmId = card.id }
                                )
                            }
                        }
                    }
                }
            }

            // Student Management / Directory Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (uiState.isStudent) {
                        if (isBn) "আপনার নিবন্ধিত তথ্য" else "Your Registered Profile"
                    } else {
                        if (isBn) "শিক্ষার্থী ব্যবস্থাপনা ও তালিকা" else "Student Directory & Management"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.canManageStudents) {
                    Button(
                        onClick = {
                            editingStudent = null
                            showStudentDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_student_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "শিক্ষার্থী যোগ" else "Add Student", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!uiState.isStudent) {
                OutlinedTextField(
                    value = uiState.studentSearchQuery,
                    onValueChange = { viewModel.updateStudentDirSearch(it) },
                    placeholder = { Text(if (isBn) "নাম, আইডি বা রোল দিয়ে শিক্ষার্থী খুঁজুন..." else "Search students by name, ID, roll...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("student_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("ALL") + uiState.schoolConfig.effectiveClasses).forEach { cls ->
                        val count = if (cls == "ALL") uiState.studentsDirectory.size else uiState.studentsDirectory.count { it.className == cls }
                        FilterChip(
                            selected = uiState.selectedStudentDirClassFilter == cls,
                            onClick = { viewModel.updateStudentDirFilter(cls) },
                            label = {
                                Text(
                                    if (cls == "ALL") {
                                        if (isBn) "সব ($count)" else "All ($count)"
                                    } else "$cls ($count)"
                                )
                            }
                        )
                    }
                }
            }

            val stuQuery = uiState.studentSearchQuery.trim().lowercase()
            val shownStudents = uiState.studentsDirectory.filter { stu ->
                val matchesClass = uiState.isStudent ||
                    uiState.selectedStudentDirClassFilter == "ALL" ||
                    stu.className == uiState.selectedStudentDirClassFilter
                val matchesSearch = stuQuery.isEmpty() ||
                    stu.nameBn.lowercase().contains(stuQuery) ||
                    stu.nameEn.lowercase().contains(stuQuery) ||
                    stu.studentId.lowercase().contains(stuQuery) ||
                    stu.roll.lowercase().contains(stuQuery)
                matchesClass && matchesSearch
            }

            if (shownStudents.isEmpty()) {
                EmptySectionCard(
                    message = if (isBn) "কোনো শিক্ষার্থী পাওয়া যায়নি।" else "No matching students found."
                )
            } else {
                shownStudents.forEach { student ->
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!student.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = student.photoUri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(40.dp).clip(CircleShape)
                                    )
                                } else {
                                    Surface(shape = RoundedCornerShape(10.dp), color = ext.softBlueCard) {
                                        Text(
                                            text = "#${student.roll}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (isBn) student.nameBn else student.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${student.className} (${student.section}) • ID: ${student.studentId}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                }
                                Surface(shape = RoundedCornerShape(50), color = ext.softRoseCard) {
                                    Text(
                                        text = student.bloodGroup,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.roseAccent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { viewingStudent = student }) {
                                    Text(if (isBn) "বিস্তারিত" else "Details", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                if (uiState.canManageStudents) {
                                    Spacer(Modifier.width(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            editingStudent = student
                                            showStudentDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("edit_student_${student.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "এডিট" else "Edit", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    OutlinedButton(
                                        onClick = { deleteStudentConfirmId = student.id },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.roseAccent),
                                        border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("delete_student_${student.id}")
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "ডিলিট" else "Delete", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SectionHeaderWithAction(
            title = if (isBn) "ক্লাব ও সহশিক্ষা" else "Clubs & Co-curricular",
            actionLabel = if (isBn) "সব ক্লাব" else "All Clubs",
            onAction = { onOpenModal(ActiveModal.CLUBS) }
        )

        uiState.clubs.forEach { club ->
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isBn) club.nameBn else club.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${if (isBn) club.scheduleBn else club.scheduleEn} • ${club.membersCount} ${if (isBn) "সদস্য" else "members"}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    if (uiState.canEditWebsiteAndFinancials) {
                        OutlinedButton(
                            onClick = { onToggleClub(club.id) },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (club.joined) (if (isBn) "যুক্ত আছেন" else "Joined") else (if (isBn) "যোগ দিন" else "Join"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (club.joined) ext.emeraldTint else ext.subtleSurface,
                            border = BorderStroke(1.dp, if (club.joined) ext.emerald.copy(alpha = 0.35f) else ext.cardBorder)
                        ) {
                            Text(
                                text = if (club.joined) (if (isBn) "সক্রিয়" else "Active") else (if (isBn) "তালিকা" else "Listed"),
                                color = if (club.joined) ext.emerald else ext.mutedText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdmitDialog) {
        AddEditAdmitCardDialog(
            initial = editingAdmitCard,
            isBangla = isBn,
            schoolConfig = uiState.schoolConfig,
            onDismiss = { showAdmitDialog = false },
            onSave = { item ->
                viewModel.upsertAdmitCard(item).onSuccess {
                    showAdmitDialog = false
                    onShowMessage(if (isBn) "প্রবেশপত্র সংরক্ষিত হয়েছে" else "Admit card saved")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
            }
        )
    }

    if (deleteAdmitConfirmId != null) {
        ConfirmDeleteDialog(
            isBangla = isBn,
            onConfirm = {
                viewModel.deleteAdmitCard(deleteAdmitConfirmId!!).onSuccess {
                    onShowMessage(if (isBn) "প্রবেশপত্র মুছে ফেলা হয়েছে" else "Admit card deleted")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                deleteAdmitConfirmId = null
            },
            onDismiss = { deleteAdmitConfirmId = null }
        )
    }

    if (showStudentDialog) {
        AddEditStudentDialog(
            initial = editingStudent,
            isBangla = isBn,
            schoolConfig = uiState.schoolConfig,
            onDismiss = { showStudentDialog = false },
            onSave = { item ->
                viewModel.upsertStudent(item).onSuccess {
                    showStudentDialog = false
                    onShowMessage(if (isBn) "শিক্ষার্থীর তথ্য সংরক্ষিত হয়েছে" else "Student record saved")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
            }
        )
    }

    viewingStudent?.let { stu ->
        ViewStudentDetailsDialog(
            student = stu,
            isBangla = isBn,
            onDismiss = { viewingStudent = null }
        )
    }

    if (deleteStudentConfirmId != null) {
        ConfirmDeleteDialog(
            isBangla = isBn,
            onConfirm = {
                viewModel.deleteStudent(deleteStudentConfirmId!!).onSuccess {
                    onShowMessage(if (isBn) "শিক্ষার্থী মুছে ফেলা হয়েছে" else "Student deleted")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                deleteStudentConfirmId = null
            },
            onDismiss = { deleteStudentConfirmId = null }
        )
    }
}

@Composable
fun AdmissionFeesTabScreen(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onOpenModal: (ActiveModal) -> Unit,
    onPayFee: (String) -> Unit,
    onDownloadBlankAdmissionPdf: (String?, String?) -> Unit,
    onPrintBlankAdmissionPdf: (String?, String?) -> Unit,
    onDownloadFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onPrintFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla

    // Section filter chips: সব (All) | ফি ও পেমেন্ট | ভর্তি ও ট্র্যাকিং | ফি বিবরণী ও রসিদ
    var activeFilter by remember { mutableStateOf("ALL") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isBn) "ভর্তি ও ফি বিবরণী" else "Admission & Fee Portal",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to (if (isBn) "সব" else "All"),
                "FEES_PAY" to (if (isBn) "ফি ও পেমেন্ট" else "Fees & Payment"),
                "ADMISSION" to (if (isBn) "অনলাইন ভর্তি ও ট্র্যাকিং" else "Admission & Tracking"),
                "LEDGER" to (if (isBn) "বেতন, বকেয়া ও রসিদ" else "Ledger & Receipts")
            ).forEach { (key, label) ->
                FilterChip(
                    selected = activeFilter == key,
                    onClick = { activeFilter = key },
                    label = { Text(label, fontWeight = if (activeFilter == key) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("admission_fees_chip_${key.lowercase()}")
                )
            }
        }

        // 1. Dedicated Mobile Fees Payment Section (bKash / Nagad / Rocket + 8 fee items + live total + PDF Receipt)
        if (activeFilter == "ALL" || activeFilter == "FEES_PAY") {
            StudentFeePaymentSectionCard(
                uiState = uiState,
                viewModel = viewModel,
                onDownloadFeeReceiptPdf = onDownloadFeeReceiptPdf,
                onPrintFeeReceiptPdf = onPrintFeeReceiptPdf,
                onShowMessage = onShowMessage
            )
        }

        // 2. Existing Online Admission Banner + Blank Admission Form PDF + Application Tracking
        if (activeFilter == "ALL" || activeFilter == "ADMISSION") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.navyAction,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = RoundedCornerShape(50), color = EmeraldGreen) {
                        Text(
                            text = if (isBn) "ভর্তি চলছে • শিক্ষাবর্ষ ২০২৬-২৭" else "Admissions Open • Session 2026-27",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    val admissionRangeBn = if (uiState.schoolConfig.hasClass9Groups) "প্লে থেকে ৯ম শ্রেণিতে" else "প্লে থেকে ৫ম শ্রেণিতে"
                    val admissionRangeEn = if (uiState.schoolConfig.hasClass9Groups) "Play – Class 9" else "Play – Class 5"
                    Text(
                        text = if (isBn) "$admissionRangeBn অনলাইন ভর্তি ও আবেদন ট্র্যাকিং" else "Online Admission & Application Tracking ($admissionRangeEn)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Button(
                        onClick = { onOpenModal(ActiveModal.ADMISSION_FORM) },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                    ) {
                        Icon(Icons.Rounded.AppRegistration, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (uiState.canEditWebsiteAndFinancials) {
                                if (isBn) "অনলাইন ভর্তি ফরম পূরণ করুন" else "Fill Online Admission Form"
                            } else {
                                if (isBn) "ভর্তি বিজ্ঞপ্তি ও আবেদন দেখুন" else "View Admission Circular"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onDownloadBlankAdmissionPdf(null, null) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("admission_tab_blank_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Download Blank Admission Form (PDF)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { onPrintBlankAdmissionPdf(null, null) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 46.dp)
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = if (isBn) "প্রিন্ট" else "Print", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (uiState.admissionTrackingRecords.isNotEmpty()) {
                Text(
                    text = if (isBn) "ভর্তি আবেদন ট্র্যাকিং (${uiState.admissionTrackingRecords.size})" else "Admission Application Tracking (${uiState.admissionTrackingRecords.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                uiState.admissionTrackingRecords.forEach { track ->
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ext.softBlueCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${track.trackingId} • ${track.applyingClass}${track.groupName?.let { " ($it)" } ?: ""} • ${track.submittedAt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (track.statusEn == "Approved") ext.emeraldTint else SoftAmberTint
                            ) {
                                Text(
                                    text = if (isBn) track.statusBn else track.statusEn,
                                    color = if (track.statusEn == "Approved") ext.emerald else BurntOrange,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Existing Tuition & Fee Ledger + Paid Receipts
        if (activeFilter == "ALL" || activeFilter == "LEDGER") {
            Text(
                text = if (isBn) "বেতন ও বকেয়া হিসাব (ফি বিবরণী)" else "Tuition & Due Ledger (Fee Statement)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            uiState.feeRecords.forEach { fee ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (fee.isPaid) ext.emeraldTint else BurntOrangeLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (fee.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = if (fee.isPaid) ext.emerald else BurntOrange
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isBn) fee.titleBn else fee.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${fee.amount} • ${if (isBn) "শেষ তারিখ: ${fee.dueDateBn}" else "Due: ${fee.dueDateEn}"}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        if (fee.isPaid) {
                            Surface(shape = RoundedCornerShape(50), color = ext.emeraldTint) {
                                Text(
                                    text = if (isBn) "পরিশোধিত" else "Paid",
                                    color = ext.emerald,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (uiState.canEditWebsiteAndFinancials) {
                            Button(
                                onClick = { onPayFee(fee.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("pay_fee_button_${fee.id}")
                            ) {
                                Text(if (isBn) "পরিশোধ" else "Pay Now", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(50), color = BurntOrangeLight) {
                                Text(
                                    text = if (isBn) "বকেয়া" else "Due",
                                    color = BurntOrange,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.feePaymentReceipts.isNotEmpty()) {
                Text(
                    text = if (isBn) "পরিশোধিত রসিদ (${uiState.feePaymentReceipts.size})" else "Paid Fee Receipts (${uiState.feePaymentReceipts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                uiState.feePaymentReceipts.forEach { receipt ->
                    FeeReceiptPreviewCard(
                        receipt = receipt,
                        isBn = isBn,
                        onDownloadPdf = { onDownloadFeeReceiptPdf(receipt) },
                        onPrintPdf = { onPrintFeeReceiptPdf(receipt) }
                    )
                }
            }
        }
    }
}

@Composable
fun NoticeTabScreen(
    uiState: PortalUiState,
    onFilterSelect: (String) -> Unit,
    onAddNoticeClick: () -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val categories = listOf("ALL", "পরীক্ষা", "ভর্তি", "সহশিক্ষা", "প্রশাসন")
    val filtered = if (uiState.selectedNoticeFilter == "ALL") {
        uiState.notices
    } else {
        uiState.notices.filter { it.categoryBn == uiState.selectedNoticeFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(if (isBn) "অফিশিয়াল নোটিশ বোর্ড" else "Official Notice Board", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (uiState.isStaffOrAdmin) {
                FilledTonalButton(onClick = onAddNoticeClick) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "নতুন নোটিশ" else "New Notice")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = uiState.selectedNoticeFilter == cat,
                    onClick = { onFilterSelect(cat) },
                    label = { Text(if (cat == "ALL") (if (isBn) "সকল নোটিশ" else "All Notices") else cat) }
                )
            }
        }

        filtered.forEach { notice ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (notice.isUrgent) ext.orangeAction.copy(alpha = 0.45f) else ext.cardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(50), color = if (notice.isUrgent) BurntOrangeLight else ext.softBlueCard) {
                            Text(
                                text = if (isBn) notice.categoryBn else notice.categoryEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (notice.isUrgent) ext.orangeAction else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Text(if (isBn) notice.dateBn else notice.dateEn, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                    Text(if (isBn) notice.titleBn else notice.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(if (isBn) notice.bodyBn else notice.bodyEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ClassFilterStrip(
    classes: List<String>,
    selectedClass: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        classes.forEach { cls ->
            FilterChip(
                selected = selectedClass == cls,
                onClick = { onSelect(cls) },
                label = { Text(cls) },
                modifier = Modifier.testTag("class_chip_${cls.replace(" ", "_").lowercase()}")
            )
        }
    }
}

@Composable
private fun AdminItemActionRow(
    isPublished: Boolean,
    isBangla: Boolean,
    onTogglePublish: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalPortalColors.current
    HorizontalDivider(color = ext.cardBorder)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onTogglePublish) {
            Icon(
                imageVector = if (isPublished) Icons.Rounded.VisibilityOff else Icons.Rounded.Publish,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (isPublished) (if (isBangla) "আনপাবলিশ" else "Unpublish") else (if (isBangla) "পাবলিশ" else "Publish"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(
            onClick = onEdit,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isBangla) "এডিট" else "Edit", style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = onDelete,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.roseAccent),
            border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isBangla) "ডিলিট" else "Delete", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    isBangla: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalPortalColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBangla) "নিশ্চিত করুন" else "Confirm Delete", fontWeight = FontWeight.Bold) },
        text = { Text(if (isBangla) "আপনি কি নিশ্চিত যে এই তথ্যটি স্থায়ীভাবে মুছে ফেলতে চান?" else "Are you sure you want to delete this item?") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ext.roseAccent)
            ) {
                Text(if (isBangla) "হ্যাঁ, মুছে ফেলুন" else "Delete", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
private fun EmptySectionCard(message: String) {
    val ext = LocalPortalColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
private fun QuickTabActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalPortalColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SectionHeaderWithAction(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        TextButton(onClick = onAction) {
            Text(actionLabel, fontWeight = FontWeight.Bold)
        }
    }
}
