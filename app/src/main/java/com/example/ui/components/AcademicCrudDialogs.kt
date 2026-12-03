package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.SchoolRepository
import com.example.model.*
import com.example.ui.theme.LocalPortalColors

@Composable
fun AddEditExamRoutineDialog(
    initial: ExamRoutineItem?,
    defaultClass: String,
    isBangla: Boolean,
    allowedClasses: List<String> = ALL_SCHOOL_CLASSES,
    onDismiss: () -> Unit,
    onSave: (ExamRoutineItem) -> Unit
) {
    val ext = LocalPortalColors.current
    val classOptions = allowedClasses.ifEmpty { ALL_SCHOOL_CLASSES }
    var className by remember {
        mutableStateOf(
            initial?.className?.takeIf { it in classOptions }
                ?: defaultClass.takeIf { it in classOptions }
                ?: classOptions.last()
        )
    }
    var section by remember { mutableStateOf(initial?.section ?: "Section A") }
    var examName by remember { mutableStateOf(initial?.examName ?: "Annual Examination 2026") }
    var subjectBn by remember { mutableStateOf(initial?.subjectBn ?: "") }
    var subjectEn by remember { mutableStateOf(initial?.subjectEn ?: "") }
    var dateEn by remember { mutableStateOf(initial?.dateEn ?: "12 Dec 2026") }
    var dayEn by remember { mutableStateOf(initial?.dayEn ?: "Saturday") }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "10:00 AM") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "1:00 PM") }
    var roomEn by remember { mutableStateOf(initial?.roomEn ?: "Room 101") }
    var examType by remember { mutableStateOf(initial?.examType ?: "Written") }
    var instructions by remember { mutableStateOf(initial?.instructions ?: "Bring Admit Card and school ID 15 minutes before exam.") }
    var isPublished by remember { mutableStateOf(initial?.isPublished ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isBangla) "নতুন পরীক্ষার রুটিন যোগ করুন" else "Add Exam Routine"
                } else {
                    if (isBangla) "পরীক্ষার রুটিন সম্পাদনা" else "Edit Exam Routine"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (isBangla) "শ্রেণি নির্বাচন:" else "Class:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    classOptions.forEach { cls ->
                        FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                    }
                }
                OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text(if (isBangla) "শাখা (Section)" else "Section") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text(if (isBangla) "পরীক্ষার নাম *" else "Exam Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subjectBn, onValueChange = { subjectBn = it }, label = { Text(if (isBangla) "বিষয় (বাংলা) *" else "Subject (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subjectEn, onValueChange = { subjectEn = it }, label = { Text(if (isBangla) "বিষয় (ইংরেজি) *" else "Subject (English) *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateEn, onValueChange = { dateEn = it }, label = { Text(if (isBangla) "তারিখ" else "Exam Date") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dayEn, onValueChange = { dayEn = it }, label = { Text(if (isBangla) "বার" else "Day") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text(if (isBangla) "শুরু" else "Start Time") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text(if (isBn(isBangla)) "শেষ" else "End Time") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roomEn, onValueChange = { roomEn = it }, label = { Text(if (isBangla) "কক্ষ" else "Room") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = examType, onValueChange = { examType = it }, label = { Text(if (isBangla) "ধরন" else "Exam Type") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text(if (isBangla) "নির্দেশনা" else "Instructions / Notes") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isBangla) "প্রকাশিত (Published)" else "Published", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val subEn = subjectEn.ifBlank { subjectBn }
                    val subBn = subjectBn.ifBlank { subjectEn }
                    if (subEn.isNotBlank() && examName.isNotBlank()) {
                        onSave(
                            ExamRoutineItem(
                                id = initial?.id ?: "",
                                examName = examName.trim(),
                                className = className,
                                section = section.ifBlank { "Section A" },
                                subjectBn = subBn.trim(),
                                subjectEn = subEn.trim(),
                                dateBn = dateEn.trim(),
                                dateEn = dateEn.trim(),
                                dayBn = dayEn.trim(),
                                dayEn = dayEn.trim(),
                                startTime = startTime.trim(),
                                endTime = endTime.trim(),
                                roomBn = roomEn.trim(),
                                roomEn = roomEn.trim(),
                                examType = examType.trim(),
                                instructions = instructions.trim(),
                                isPublished = isPublished
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun AddEditSyllabusDialog(
    initial: SyllabusItem?,
    defaultClass: String,
    isBangla: Boolean,
    allowedClasses: List<String> = ALL_SCHOOL_CLASSES,
    onDismiss: () -> Unit,
    onSave: (SyllabusItem) -> Unit
) {
    val ext = LocalPortalColors.current
    val classOptions = allowedClasses.ifEmpty { ALL_SCHOOL_CLASSES }
    var className by remember {
        mutableStateOf(
            initial?.className?.takeIf { it in classOptions }
                ?: defaultClass.takeIf { it in classOptions }
                ?: classOptions.last()
        )
    }
    var subjectBn by remember { mutableStateOf(initial?.subjectBn ?: "") }
    var subjectEn by remember { mutableStateOf(initial?.subjectEn ?: "") }
    var term by remember { mutableStateOf(initial?.term ?: "Annual 2026") }
    var chaptersBn by remember { mutableStateOf(initial?.chaptersBn ?: "") }
    var chaptersEn by remember { mutableStateOf(initial?.chaptersEn ?: "") }
    var notesBn by remember { mutableStateOf(initial?.notesBn ?: "") }
    var isPublished by remember { mutableStateOf(initial?.isPublished ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isBangla) "নতুন সিলেবাস যোগ করুন" else "Add Syllabus"
                } else {
                    if (isBangla) "সিলেবাস সম্পাদনা" else "Edit Syllabus"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (isBangla) "শ্রেণি:" else "Class:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    classOptions.forEach { cls ->
                        FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                    }
                }
                OutlinedTextField(value = subjectBn, onValueChange = { subjectBn = it }, label = { Text(if (isBangla) "বিষয় (বাংলা) *" else "Subject (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subjectEn, onValueChange = { subjectEn = it }, label = { Text(if (isBangla) "বিষয় (ইংরেজি) *" else "Subject (English) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = term, onValueChange = { term = it }, label = { Text(if (isBangla) "টার্ম / সেশন" else "Term / Session") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = chaptersBn, onValueChange = { chaptersBn = it }, label = { Text(if (isBangla) "অধ্যায়সমূহ (বাংলা) *" else "Chapters (Bangla)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = chaptersEn, onValueChange = { chaptersEn = it }, label = { Text(if (isBangla) "অধ্যায়সমূহ (ইংরেজি)" else "Chapters (English)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notesBn, onValueChange = { notesBn = it }, label = { Text(if (isBangla) "বিশেষ নির্দেশনা" else "Notes") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isBangla) "প্রকাশিত (Published)" else "Published")
                    Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sEn = subjectEn.ifBlank { subjectBn }
                    val sBn = subjectBn.ifBlank { subjectEn }
                    val cBn = chaptersBn.ifBlank { chaptersEn }
                    val cEn = chaptersEn.ifBlank { chaptersBn }
                    if (sEn.isNotBlank() && cBn.isNotBlank()) {
                        onSave(
                            SyllabusItem(
                                id = initial?.id ?: "",
                                className = className,
                                subjectBn = sBn.trim(),
                                subjectEn = sEn.trim(),
                                term = term.trim(),
                                chaptersBn = cBn.trim(),
                                chaptersEn = cEn.trim(),
                                notesBn = notesBn.ifBlank { "নিয়মিত অনুশীলন" },
                                notesEn = notesBn.ifBlank { "Regular practice" },
                                isPublished = isPublished
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun AddEditResultDialog(
    initial: StudentResultItem?,
    isBangla: Boolean,
    schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
    onDismiss: () -> Unit,
    onSave: (StudentResultItem) -> Unit
) {
    val ext = LocalPortalColors.current
    val classOptions = schoolConfig.effectiveClasses
    var studentId by remember { mutableStateOf(initial?.studentId ?: "${schoolConfig.safeCodePrefix}-2026-104") }
    var studentNameBn by remember { mutableStateOf(initial?.studentNameBn ?: "") }
    var studentNameEn by remember { mutableStateOf(initial?.studentNameEn ?: "") }
    var roll by remember { mutableStateOf(initial?.roll ?: "") }
    var className by remember {
        mutableStateOf(
            initial?.className?.takeIf { it in classOptions }
                ?: classOptions.lastOrNull()
                ?: "Class 5"
        )
    }
    var section by remember { mutableStateOf(initial?.section ?: "Section A") }
    var examName by remember { mutableStateOf(initial?.examName ?: "Annual Examination 2026") }
    var position by remember { mutableStateOf(initial?.position ?: "1st") }
    var remarksBn by remember { mutableStateOf(initial?.remarksBn ?: "উত্তীর্ণ") }
    var isPublished by remember { mutableStateOf(initial?.isPublished ?: true) }

    val subjectRows = remember {
        mutableStateListOf<Triple<String, String, String>>().apply {
            if (initial != null && initial.subjectMarks.isNotEmpty()) {
                initial.subjectMarks.forEach { add(Triple(it.subjectEn, it.fullMarks.toString(), it.obtainedMarks.toString())) }
            } else {
                add(Triple("Bangla", "100", "85"))
                add(Triple("English", "100", "82"))
                add(Triple("Mathematics", "100", "90"))
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isBangla) "নতুন ফলাফল যোগ করুন" else "Add Student Result"
                } else {
                    if (isBangla) "ফলাফল সম্পাদনা করুন" else "Edit Student Result"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    classOptions.forEach { cls ->
                        FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                    }
                }
                OutlinedTextField(value = studentId, onValueChange = { studentId = it }, label = { Text("Student ID *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = studentNameBn, onValueChange = { studentNameBn = it }, label = { Text(if (isBangla) "শিক্ষার্থীর নাম (বাংলা) *" else "Student Name (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = studentNameEn, onValueChange = { studentNameEn = it }, label = { Text(if (isBangla) "শিক্ষার্থীর নাম (ইংরেজি) *" else "Student Name (English) *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll *") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Exam Name") }, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text("Position") }, modifier = Modifier.weight(0.8f))
                }

                Text(if (isBangla) "বিষয়ভিত্তিক নম্বর:" else "Subject Marks:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                subjectRows.forEachIndexed { idx, row ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = row.first,
                            onValueChange = { subjectRows[idx] = row.copy(first = it) },
                            label = { Text("Subject") },
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = row.second,
                            onValueChange = { subjectRows[idx] = row.copy(second = it) },
                            label = { Text("Full") },
                            modifier = Modifier.weight(0.65f)
                        )
                        OutlinedTextField(
                            value = row.third,
                            onValueChange = { subjectRows[idx] = row.copy(third = it) },
                            label = { Text("Obt.") },
                            modifier = Modifier.weight(0.65f)
                        )
                        if (subjectRows.size > 1) {
                            IconButton(onClick = { subjectRows.removeAt(idx) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove subject")
                            }
                        }
                    }
                }
                TextButton(onClick = { subjectRows.add(Triple("Science", "100", "80")) }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBangla) "বিষয় যোগ করুন" else "Add Subject")
                }

                OutlinedTextField(value = remarksBn, onValueChange = { remarksBn = it }, label = { Text(if (isBangla) "মন্তব্য" else "Remarks") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isBangla) "প্রকাশিত (Published)" else "Published")
                    Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val marks = subjectRows.mapNotNull { (sub, fullStr, obtStr) ->
                        val full = fullStr.toIntOrNull() ?: 100
                        val obt = obtStr.toIntOrNull() ?: 0
                        val pass = (full * 0.33).toInt()
                        if (sub.isBlank()) null else {
                            val (g, gp) = SchoolRepository.calculateGradeAndGpa(obt, full, pass)
                            SubjectMark(sub.trim(), sub.trim(), full, pass, obt, g, gp)
                        }
                    }
                    if (studentId.isNotBlank() && roll.isNotBlank() && marks.isNotEmpty()) {
                        val totalObt = marks.sumOf { it.obtainedMarks }
                        val totalFull = marks.sumOf { it.fullMarks }
                        val hasFail = marks.any { it.grade == "F" }
                        val avgGpa = if (hasFail) 0.0 else marks.map { it.gpa }.average()
                        val overallGrade = when {
                            hasFail -> "F"
                            avgGpa >= 5.0 -> "A+"
                            avgGpa >= 4.0 -> "A"
                            avgGpa >= 3.5 -> "A-"
                            avgGpa >= 3.0 -> "B"
                            avgGpa >= 2.0 -> "C"
                            else -> "D"
                        }
                        onSave(
                            StudentResultItem(
                                id = initial?.id ?: "",
                                studentId = studentId.trim(),
                                studentNameBn = studentNameBn.ifBlank { studentNameEn.ifBlank { studentId } },
                                studentNameEn = studentNameEn.ifBlank { studentNameBn.ifBlank { studentId } },
                                roll = roll.trim(),
                                className = className,
                                section = section.ifBlank { "Section A" },
                                examName = examName.trim(),
                                subjectMarks = marks,
                                totalMarks = totalObt,
                                totalFullMarks = totalFull,
                                gpa = String.format("%.2f", avgGpa),
                                grade = overallGrade,
                                position = position.ifBlank { "-" },
                                remarksBn = remarksBn.ifBlank { "উত্তীর্ণ" },
                                remarksEn = remarksBn.ifBlank { "Passed" },
                                isPublished = isPublished
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun AddEditAdmitCardDialog(
    initial: AdmitCardItem?,
    isBangla: Boolean,
    schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
    onDismiss: () -> Unit,
    onSave: (AdmitCardItem) -> Unit
) {
    val ext = LocalPortalColors.current
    val classOptions = schoolConfig.effectiveClasses
    var studentId by remember { mutableStateOf(initial?.studentId ?: "${schoolConfig.safeCodePrefix}-2026-104") }
    var studentNameBn by remember { mutableStateOf(initial?.studentNameBn ?: "") }
    var studentNameEn by remember { mutableStateOf(initial?.studentNameEn ?: "") }
    var className by remember {
        mutableStateOf(
            initial?.className?.takeIf { it in classOptions }
                ?: classOptions.lastOrNull()
                ?: "Class 5"
        )
    }
    var section by remember { mutableStateOf(initial?.section ?: "Section A") }
    var roll by remember { mutableStateOf(initial?.roll ?: "") }
    var examName by remember { mutableStateOf(initial?.examName ?: "Annual Examination 2026") }
    var examSession by remember { mutableStateOf(initial?.examSession ?: "2026") }
    var examDateRange by remember { mutableStateOf(initial?.examDateRange ?: "01 Dec 2026 – 10 Dec 2026") }
    var examCenter by remember { mutableStateOf(initial?.examCenterEn ?: "${schoolConfig.schoolFullNameEn} (Main Campus)") }
    var instructions by remember { mutableStateOf(initial?.instructionsEn ?: "Bring Admit Card and School ID 15 minutes before exam.") }
    var isPublished by remember { mutableStateOf(initial?.isPublished ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isBangla) "নতুন প্রবেশপত্র তৈরি করুন" else "Add Admit Card"
                } else {
                    if (isBangla) "প্রবেশপত্র সম্পাদনা" else "Edit Admit Card"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    classOptions.forEach { cls ->
                        FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                    }
                }
                OutlinedTextField(value = studentId, onValueChange = { studentId = it }, label = { Text("Student ID *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = studentNameBn, onValueChange = { studentNameBn = it }, label = { Text(if (isBangla) "শিক্ষার্থীর নাম (বাংলা)" else "Student Name (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = studentNameEn, onValueChange = { studentNameEn = it }, label = { Text(if (isBangla) "শিক্ষার্থীর নাম (ইংরেজি) *" else "Student Name (English) *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll *") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Exam Name") }, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(value = examSession, onValueChange = { examSession = it }, label = { Text("Session") }, modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(value = examDateRange, onValueChange = { examDateRange = it }, label = { Text("Exam Dates") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = examCenter, onValueChange = { examCenter = it }, label = { Text("Exam Center") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isBangla) "প্রকাশিত (Published)" else "Published")
                    Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (studentId.isNotBlank() && roll.isNotBlank()) {
                        onSave(
                            AdmitCardItem(
                                id = initial?.id ?: "",
                                studentId = studentId.trim(),
                                studentNameBn = studentNameBn.ifBlank { studentNameEn.ifBlank { studentId } },
                                studentNameEn = studentNameEn.ifBlank { studentNameBn.ifBlank { studentId } },
                                className = className,
                                section = section.ifBlank { "Section A" },
                                roll = roll.trim(),
                                examName = examName.trim(),
                                examSession = examSession.trim(),
                                examDateRange = examDateRange.trim(),
                                examCenterBn = examCenter.trim(),
                                examCenterEn = examCenter.trim(),
                                instructionsBn = instructions.trim(),
                                instructionsEn = instructions.trim(),
                                isPublished = isPublished
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") }
        }
    )
}

private fun isBn(flag: Boolean) = flag

@Composable
fun AddEditStudentDialog(
    initial: StudentDirectoryItem?,
    isBangla: Boolean,
    schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
    onDismiss: () -> Unit,
    onSave: (StudentDirectoryItem) -> Unit
) {
    val ext = LocalPortalColors.current
    val classOptions = schoolConfig.effectiveClasses
    var nameBn by remember { mutableStateOf(initial?.nameBn ?: "") }
    var nameEn by remember { mutableStateOf(initial?.nameEn ?: "") }
    var studentId by remember { mutableStateOf(initial?.studentId ?: "${schoolConfig.safeCodePrefix}-2026-") }
    var roll by remember { mutableStateOf(initial?.roll ?: "") }
    var className by remember {
        mutableStateOf(
            initial?.className?.takeIf { it in classOptions }
                ?: classOptions.lastOrNull()
                ?: "Class 5"
        )
    }
    var section by remember { mutableStateOf(initial?.section ?: "Section A") }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup ?: "A+") }
    var gpa by remember { mutableStateOf(initial?.gpa ?: "Pending") }
    var dob by remember { mutableStateOf(initial?.dateOfBirth ?: "") }
    var gender by remember { mutableStateOf(initial?.gender ?: "Male") }
    var fatherName by remember { mutableStateOf(initial?.fatherName ?: "") }
    var motherName by remember { mutableStateOf(initial?.motherName ?: "") }
    var guardianName by remember { mutableStateOf(initial?.guardianNameEn ?: "") }
    var phone by remember { mutableStateOf(initial?.emergencyPhone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var admissionDate by remember { mutableStateOf(initial?.admissionDate ?: "") }
    var academicYear by remember { mutableStateOf(initial?.academicYear ?: "2026") }
    var status by remember { mutableStateOf(initial?.status ?: "Active") }
    var userId by remember { mutableStateOf(initial?.userId ?: "") }
    var photoUri by remember { mutableStateOf(initial?.photoUri) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isBangla) "নতুন শিক্ষার্থী যোগ করুন" else "Add New Student"
                } else {
                    if (isBangla) "শিক্ষার্থীর তথ্য সম্পাদনা" else "Edit Student Details"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Student photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(CircleShape)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBangla) "ছবি নির্বাচন (ঐচ্ছিক)" else "Pick Photo (Optional)")
                    }
                }

                Text(if (isBangla) "শ্রেণি নির্বাচন *:" else "Class *:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    classOptions.forEach { cls ->
                        FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                    }
                }

                OutlinedTextField(value = studentId, onValueChange = { studentId = it }, label = { Text("Student ID *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(if (isBangla) "শিক্ষার্থীর নাম (বাংলা) *" else "Full Name (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (isBangla) "শিক্ষার্থীর নাম (ইংরেজি) *" else "Full Name (English) *") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll *") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section / Group") }, modifier = Modifier.weight(1.2f))
                }

                Text(if (isBangla) "রক্তের গ্রুপ (Blood Group):" else "Blood Group:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BLOOD_GROUPS.forEach { bg ->
                        FilterChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(bg) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gender") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father's Name") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = motherName, onValueChange = { motherName = it }, label = { Text("Mother's Name") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text("Guardian Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Guardian Phone") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("Academic Year") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = admissionDate, onValueChange = { admissionDate = it }, label = { Text("Admission Date") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gpa, onValueChange = { gpa = it }, label = { Text("GPA") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = userId, onValueChange = { userId = it }, label = { Text("Linked User ID") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nEn = nameEn.ifBlank { nameBn }
                    val nBn = nameBn.ifBlank { nameEn }
                    if (nEn.isNotBlank() && studentId.isNotBlank() && roll.isNotBlank()) {
                        onSave(
                            StudentDirectoryItem(
                                id = initial?.id ?: "",
                                studentId = studentId.trim(),
                                nameBn = nBn.trim(),
                                nameEn = nEn.trim(),
                                className = className,
                                classBn = className,
                                classEn = className,
                                section = section.ifBlank { "Section A" },
                                roll = roll.trim(),
                                bloodGroup = bloodGroup,
                                gpa = gpa.ifBlank { "Pending" },
                                guardianNameBn = guardianName.ifBlank { fatherName }.trim(),
                                guardianNameEn = guardianName.ifBlank { fatherName }.trim(),
                                emergencyPhone = phone.trim(),
                                dateOfBirth = dob.trim(),
                                gender = gender.ifBlank { "Male" },
                                fatherName = fatherName.trim(),
                                motherName = motherName.trim(),
                                address = address.trim(),
                                admissionDate = admissionDate.trim(),
                                academicYear = academicYear.ifBlank { "2026" },
                                photoUri = photoUri,
                                status = status.ifBlank { "Active" },
                                userId = userId.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
fun ViewStudentDetailsDialog(
    student: StudentDirectoryItem,
    isBangla: Boolean,
    onDismiss: () -> Unit
) {
    val ext = LocalPortalColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isBangla) student.nameBn else student.nameEn, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(50), color = ext.softRoseCard) {
                    Text(student.bloodGroup, color = ext.roseAccent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Student ID: ${student.studentId}", fontWeight = FontWeight.SemiBold)
                Text("Class: ${student.className} (${student.section}) • Roll: ${student.roll}")
                Text("Academic Year: ${student.academicYear} • Status: ${student.status}")
                if (student.dateOfBirth.isNotBlank()) Text("DOB: ${student.dateOfBirth} • Gender: ${student.gender}")
                if (student.fatherName.isNotBlank()) Text("Father: ${student.fatherName}")
                if (student.motherName.isNotBlank()) Text("Mother: ${student.motherName}")
                if (student.guardianNameEn.isNotBlank()) Text("Guardian: ${student.guardianNameEn}")
                if (student.emergencyPhone.isNotBlank()) Text("Phone: ${student.emergencyPhone}")
                if (student.address.isNotBlank()) Text("Address: ${student.address}")
                if (student.admissionDate.isNotBlank()) Text("Admission Date: ${student.admissionDate}")
                Text("GPA: ${student.gpa}")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বন্ধ করুন" else "Close") }
        }
    )
}

@Composable
fun AddEditTeacherDialog(
    initial: TeacherItem?,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (TeacherItem) -> Unit
) {
    val ext = LocalPortalColors.current
    val departments = listOf("প্রশাসন" to "Admin", "বিজ্ঞান" to "Science", "ভাষা" to "Language", "প্রযুক্তি" to "Tech", "প্রাথমিক" to "Primary")
    var nameBn by remember { mutableStateOf(initial?.nameBn ?: "") }
    var nameEn by remember { mutableStateOf(initial?.nameEn ?: "") }
    var subjectBn by remember { mutableStateOf(initial?.subjectBn ?: "") }
    var subjectEn by remember { mutableStateOf(initial?.subjectEn ?: "") }
    var qualification by remember { mutableStateOf(initial?.qualification ?: "M.A, B.Ed") }
    var deptPair by remember {
        mutableStateOf(departments.find { it.first == initial?.departmentBn } ?: departments.first())
    }
    var phone by remember { mutableStateOf(initial?.phone ?: "+880 17") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isBangla) "নতুন শিক্ষক যোগ করুন" else "Add New Teacher"
                } else {
                    if (isBangla) "শিক্ষকের তথ্য সম্পাদনা" else "Edit Teacher"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(if (isBangla) "শিক্ষকের নাম (বাংলা) *" else "Teacher Name (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (isBangla) "শিক্ষকের নাম (ইংরেজি) *" else "Teacher Name (English) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subjectBn, onValueChange = { subjectBn = it }, label = { Text(if (isBangla) "বিষয় (বাংলা)" else "Subject (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subjectEn, onValueChange = { subjectEn = it }, label = { Text(if (isBangla) "বিষয় (ইংরেজি) *" else "Subject (English) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = qualification, onValueChange = { qualification = it }, label = { Text("Qualification") }, modifier = Modifier.fillMaxWidth())
                Text(if (isBangla) "বিভাগ (Department):" else "Department:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    departments.forEach { dp ->
                        FilterChip(
                            selected = deptPair.first == dp.first,
                            onClick = { deptPair = dp },
                            label = { Text(if (isBangla) dp.first else dp.second) }
                        )
                    }
                }
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Phone") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nEn = nameEn.ifBlank { nameBn }
                    val nBn = nameBn.ifBlank { nameEn }
                    if (nEn.isNotBlank()) {
                        onSave(
                            TeacherItem(
                                id = initial?.id ?: "",
                                nameBn = nBn.trim(),
                                nameEn = nEn.trim(),
                                subjectBn = subjectBn.ifBlank { subjectEn }.trim(),
                                subjectEn = subjectEn.ifBlank { subjectBn }.trim(),
                                qualification = qualification.trim(),
                                departmentBn = deptPair.first,
                                departmentEn = deptPair.second,
                                phone = phone.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction)
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") }
        }
    )
}
