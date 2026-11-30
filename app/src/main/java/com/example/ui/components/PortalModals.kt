package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.AcademicSubTab
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalModalHost(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onPickCampusBannerPhoto: () -> Unit,
    onPickPrincipalPhoto: () -> Unit,
    onPickSchoolLogo: () -> Unit,
    onDialPhone: (String) -> Unit,
    onDownloadAdmitCardPdf: (AdmitCardItem, List<ExamRoutineItem>, Boolean) -> Unit,
    onPrintAdmitCardPdf: (AdmitCardItem, List<ExamRoutineItem>) -> Unit,
    onDownloadPortalPdf: (PortalPreviewRecord) -> Unit,
    onPrintPortalPdf: (PortalPreviewRecord) -> Unit,
    onDownloadBlankAdmissionPdf: (String?, String?) -> Unit,
    onPrintBlankAdmissionPdf: (String?, String?) -> Unit,
    onDownloadFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onPrintFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onDownloadQrIdCardPdf: (StudentDirectoryItem) -> Unit,
    onPrintQrIdCardPdf: (StudentDirectoryItem) -> Unit,
    onLaunchSmsApp: (String, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    if (uiState.activeModal == ActiveModal.NONE) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isBn = uiState.isBangla

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeModal() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.activeModal) {
                ActiveModal.LOGIN -> LoginModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.ACCOUNT_PANEL -> AccountPanelModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.SECURITY_REQUESTS -> SecurityRequestsModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.USER_MANAGEMENT -> UserManagementModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.AUDIT_LOG -> AuditLogModalContent(uiState, viewModel)
                ActiveModal.SEARCH -> SearchModalContent(uiState, viewModel, onDialPhone)
                ActiveModal.NOTIFICATIONS -> NotificationsModalContent(uiState, viewModel)
                ActiveModal.CONTROL_PANEL -> ControlPanelModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.EDIT_HERO -> EditHeroModalContent(uiState, viewModel, onPickCampusBannerPhoto, onShowMessage)
                ActiveModal.EDIT_STATS -> EditStatsModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.EDIT_PRINCIPAL -> EditPrincipalModalContent(uiState, viewModel, onPickPrincipalPhoto, onShowMessage)
                ActiveModal.EDIT_CONTACT -> EditContactModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.ADMISSION_FORM -> AdmissionFormModalContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onDownloadBlankAdmissionPdf = onDownloadBlankAdmissionPdf,
                    onPrintBlankAdmissionPdf = onPrintBlankAdmissionPdf,
                    onShowMessage = onShowMessage
                )
                ActiveModal.NOTICE_BOARD -> NoticeBoardModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.STUDENT_PROFILE -> StudentProfileModalContent(uiState, viewModel, onDialPhone, onShowMessage)
                ActiveModal.BLOOD_CARD -> BloodCardModalContent(uiState, viewModel, onDialPhone)
                ActiveModal.BLOOD_DONORS -> BloodDonorsModalContent(uiState, viewModel, onDialPhone, onShowMessage)
                ActiveModal.RESULT_SEARCH -> ResultSearchModalContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onDownloadPortalPdf = onDownloadPortalPdf,
                    onPrintPortalPdf = onPrintPortalPdf,
                    onDownloadBlankAdmissionPdf = onDownloadBlankAdmissionPdf,
                    onPrintBlankAdmissionPdf = onPrintBlankAdmissionPdf
                )
                ActiveModal.ACADEMIC_CALENDAR -> AcademicCalendarModalContent(uiState)
                ActiveModal.EXAM_ROUTINE -> ExamRoutineModalContent(uiState, viewModel)
                ActiveModal.SYLLABUS -> SyllabusQuickModalContent(uiState, viewModel)
                ActiveModal.ADMIT_CARD -> AdmitCardModalContent(uiState, viewModel, onDownloadAdmitCardPdf, onPrintAdmitCardPdf)
                ActiveModal.E_LIBRARY -> ELibraryModalContent(uiState, onShowMessage)
                ActiveModal.FEES_PAYMENT -> FeesPaymentModalContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onDownloadFeeReceiptPdf = onDownloadFeeReceiptPdf,
                    onPrintFeeReceiptPdf = onPrintFeeReceiptPdf,
                    onShowMessage = onShowMessage
                )
                ActiveModal.CLUBS -> ClubsModalContent(uiState, viewModel)
                ActiveModal.EMERGENCY_HELPDESK -> EmergencyHelpdeskModalContent(uiState, onDialPhone)
                ActiveModal.FULL_PRINCIPAL_MESSAGE -> FullPrincipalMessageContent(uiState)
                ActiveModal.INQUIRY_FORM -> InquiryFormModalContent(uiState, viewModel, onShowMessage)
                ActiveModal.QR_ATTENDANCE -> {
                    ModalHeader(
                        if (isBn) "স্মার্ট QR আইডি ও অটো উপস্থিতি" else "Smart QR ID Card & Auto Attendance"
                    ) { viewModel.closeModal() }
                    SmartQrAttendanceSection(
                        uiState = uiState,
                        viewModel = viewModel,
                        onDownloadQrIdCardPdf = onDownloadQrIdCardPdf,
                        onPrintQrIdCardPdf = onPrintQrIdCardPdf,
                        onLaunchSmsApp = onLaunchSmsApp,
                        onShowMessage = onShowMessage
                    )
                }
                ActiveModal.SCHOOL_SETUP -> SchoolSetupModalContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickSchoolLogo = onPickSchoolLogo,
                    onShowMessage = onShowMessage
                )
                ActiveModal.NONE -> Unit
            }
        }
    }
}

@Composable
private fun ModalHeader(title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
    }
}

@Composable
private fun SearchModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDialPhone: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val q = uiState.searchQuery.trim().lowercase()

    ModalHeader(if (isBn) "পোর্টাল অনুসন্ধান" else "Search Campus Portal") { viewModel.closeModal() }

    OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = { viewModel.updateSearchQuery(it) },
        placeholder = { Text(if (isBn) "নোটিশ, শিক্ষক, সেবা বা বই খুঁজুন..." else "Search notices, teachers, services, books...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_input_field")
    )

    val matchedServices = viewModel.essentialServices.filter {
        q.isEmpty() || it.titleBn.lowercase().contains(q) || it.titleEn.lowercase().contains(q)
    }.take(4)

    val matchedNotices = uiState.notices.filter {
        q.isEmpty() || it.titleBn.lowercase().contains(q) || it.titleEn.lowercase().contains(q)
    }.take(3)

    val matchedTeachers = uiState.teachers.filter {
        q.isEmpty() || it.nameBn.lowercase().contains(q) || it.nameEn.lowercase().contains(q) || it.subjectBn.lowercase().contains(q)
    }.take(3)

    Text(if (isBn) "সেবাসমূহ" else "Services", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
    matchedServices.forEach { svc ->
        ListItem(
            headlineContent = { Text(if (isBn) svc.titleBn else svc.titleEn, fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text(if (isBn) svc.subtitleBn else svc.subtitleEn) },
            leadingContent = { Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { viewModel.openService(svc.action) }
        )
    }

    if (matchedNotices.isNotEmpty()) {
        Text(if (isBn) "নোটিশ" else "Notices", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
        matchedNotices.forEach { n ->
            ListItem(
                headlineContent = { Text(if (isBn) n.titleBn else n.titleEn, fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(if (isBn) n.dateBn else n.dateEn) },
                leadingContent = { Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ext.orangeAction) },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { viewModel.openModal(ActiveModal.NOTICE_BOARD) }
            )
        }
    }

    if (matchedTeachers.isNotEmpty()) {
        Text(if (isBn) "শিক্ষকমণ্ডলী" else "Teachers", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
        matchedTeachers.forEach { t ->
            ListItem(
                headlineContent = { Text(if (isBn) t.nameBn else t.nameEn, fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(if (isBn) t.subjectBn else t.subjectEn) },
                trailingContent = {
                    IconButton(onClick = { onDialPhone(t.phone) }) {
                        Icon(Icons.Rounded.Phone, contentDescription = "Call")
                    }
                }
            )
        }
    }
}

@Composable
private fun NotificationsModalContent(uiState: PortalUiState, viewModel: PortalViewModel) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    ModalHeader(if (isBn) "নোটিফিকেশন (${uiState.unreadCount} অপঠিত)" else "Notifications (${uiState.unreadCount} unread)") {
        viewModel.closeModal()
    }

    if (uiState.unreadCount > 0) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (isBn) "সব পঠিত হিসেবে চিহ্নিত করুন" else "Mark all as read")
            }
        }
    }

    uiState.notifications.forEach { item ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (item.isUnread) ext.softBlueCard else ext.subtleSurface,
            border = BorderStroke(1.dp, if (item.isUnread) ext.softBlueBorder else ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (item.isUnread) ext.orangeAction else ext.mutedText.copy(alpha = 0.4f))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) item.titleBn else item.titleEn,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (item.isUnread) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = if (isBn) item.timeBn else item.timeEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlPanelModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val user = uiState.currentUser

    if (user == null || !uiState.isStaffOrAdmin) {
        ControlAdminLoginModalContent(
            uiState = uiState,
            viewModel = viewModel,
            onShowMessage = onShowMessage
        )
        return
    }

    ModalHeader(if (isBn) "পোর্টাল কন্ট্রোল ও এডিট প্যানেল" else "Portal Control & Edit Panel") {
        viewModel.closeModal()
    }

    // Active 3-Tier Admin Role Banner
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ext.navyAction,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = Color.White)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) user.role.tierLabelBn else user.role.tierLabelEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (isBn) user.displayNameBn else user.displayNameEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
        }
    }

    // One-Touch App Lock Button inside Admin Panel
    Button(
        onClick = { viewModel.lockApp() },
        colors = ButtonDefaults.buttonColors(containerColor = ext.roseAccent, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("admin_one_touch_lock_button")
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isBn) "অ্যাপ লক করুন (One-Touch Lock)" else "Lock App Immediately (One-Touch Lock)",
            fontWeight = FontWeight.Bold
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (uiState.isControlMode) ext.emeraldTint else ext.subtleSurface,
        border = BorderStroke(1.dp, if (uiState.isControlMode) ext.emerald else ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "অ্যাডমিন এডিট মোড (${user.role.labelBn})" else "Admin Edit Mode (${user.role.labelEn})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (uiState.isControlMode) {
                        if (isBn) "সক্রিয় — রুটিন, সিলেবাস, ফলাফল ও প্রবেশপত্র এডিট করা যাবে" else "Active — Academic records editable"
                    } else {
                        if (isBn) "নিরাপদ মোড — পরিবর্তন করতে আনলক করুন" else "Locked — Unlock to modify portal info"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
            Switch(
                checked = uiState.isControlMode,
                onCheckedChange = {
                    viewModel.toggleControlMode()
                    onShowMessage(
                        if (!uiState.isControlMode) {
                            if (isBn) "কন্ট্রোল মোড আনলক করা হয়েছে" else "Control mode unlocked"
                        } else {
                            if (isBn) "কন্ট্রোল মোড লক করা হয়েছে" else "Control mode locked"
                        }
                    )
                }
            )
        }
    }

    if (uiState.isMasterAdmin) {
        ControlActionItem(
            icon = Icons.Rounded.Domain,
            title = if (isBn) "যেকোনো স্কুল সেটআপ (নাম, লোগো ও ব্র্যান্ডিং)" else "Any School Setup (Name, Logo & White-Label)",
            onClick = { viewModel.openModal(ActiveModal.SCHOOL_SETUP) }
        )
        ControlActionItem(
            icon = Icons.Rounded.Security,
            title = if (isBn) "নিরাপত্তা অনুরোধ অনুমোদন (${uiState.pendingSecurityRequestCount})" else "Security Requests (${uiState.pendingSecurityRequestCount} Pending)",
            onClick = { viewModel.openModal(ActiveModal.SECURITY_REQUESTS) }
        )
        ControlActionItem(
            icon = Icons.Rounded.ManageAccounts,
            title = if (isBn) "ইউজার, লক ও শিক্ষক অনুমতি নিয়ন্ত্রণ" else "Users, Account Lock & Teacher Permissions",
            onClick = { viewModel.openModal(ActiveModal.USER_MANAGEMENT) }
        )
        ControlActionItem(
            icon = Icons.Rounded.History,
            title = if (isBn) "সিস্টেম অডিট লগ" else "System Audit Log",
            onClick = { viewModel.openModal(ActiveModal.AUDIT_LOG) }
        )
    }

    ControlActionItem(
        icon = Icons.Rounded.EventNote,
        title = if (isBn) "রুটিন, সিলেবাস ও ফলাফল পরিচালনা" else "Manage Exam Routine, Syllabus & Results",
        onClick = {
            viewModel.closeModal()
            viewModel.selectBottomTab(BottomTab.ACADEMIC)
        }
    )
    ControlActionItem(
        icon = Icons.Rounded.Campaign,
        title = if (isBn) "নোটিশ বোর্ড ও বিজ্ঞপ্তি প্রকাশ" else "Manage Notices & Announcements",
        onClick = { viewModel.openModal(ActiveModal.NOTICE_BOARD) }
    )
    ControlActionItem(
        icon = Icons.Rounded.QrCodeScanner,
        title = if (isBn) "স্মার্ট QR আইডি কার্ড ও অটো উপস্থিতি / SMS" else "Smart QR ID Card & Auto Attendance / SMS",
        onClick = { viewModel.openModal(ActiveModal.QR_ATTENDANCE) }
    )
    ControlActionItem(
        icon = Icons.Rounded.Badge,
        title = if (isBn) "প্রবেশপত্র (Admit Card) পরিচালনা" else "Manage Admit Cards",
        onClick = {
            viewModel.closeModal()
            viewModel.selectBottomTab(BottomTab.STUDENTS)
        }
    )

    if (uiState.canEditWebsiteAndFinancials) {
        ControlActionItem(
            icon = Icons.Rounded.Image,
            title = if (isBn) "হিরো ব্যানার ও শিরোনাম এডিট" else "Edit Hero Banner & Title",
            onClick = { viewModel.openModal(ActiveModal.EDIT_HERO) }
        )
        ControlActionItem(
            icon = Icons.Rounded.Analytics,
            title = if (isBn) "মূল পরিসংখ্যান সংখ্যা এডিট" else "Edit Key Statistics Numbers",
            onClick = { viewModel.openModal(ActiveModal.EDIT_STATS) }
        )
        ControlActionItem(
            icon = Icons.Rounded.RecordVoiceOver,
            title = if (isBn) "পরিচালক মহোদয়ের বাণী ও ছবি এডিট" else "Edit Principal Message & Photo",
            onClick = { viewModel.openModal(ActiveModal.EDIT_PRINCIPAL) }
        )
        ControlActionItem(
            icon = Icons.Rounded.LocationOn,
            title = if (isBn) "ক্যাম্পাস যোগাযোগ ও ঠিকানা এডিট" else "Edit Campus Contact & Hours",
            onClick = { viewModel.openModal(ActiveModal.EDIT_CONTACT) }
        )
    }
}

@Composable
private fun ControlActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val ext = LocalPortalColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ext.mutedText)
        }
    }
}

@Composable
private fun EditHeroModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onPickCampusBannerPhoto: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val isBn = uiState.isBangla
    if (!uiState.canEditWebsiteAndFinancials) {
        ModalHeader(if (isBn) "অনুমতি প্রয়োজন" else "Admin Required") { viewModel.closeModal() }
        return
    }
    var badgeBn by remember { mutableStateOf(uiState.heroInfo.statusBadgeBn) }
    var titleBn by remember { mutableStateOf(uiState.heroInfo.titleBn) }
    var taglineBn by remember { mutableStateOf(uiState.heroInfo.taglineBn) }

    ModalHeader(if (isBn) "হিরো ব্যানার এডিট করুন" else "Edit Hero Banner") { viewModel.closeModal() }

    OutlinedButton(
        onClick = onPickCampusBannerPhoto,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (isBn) "গ্যালারি থেকে নতুন ক্যাম্পাস ছবি নির্বাচন করুন" else "Choose Campus Photo from Gallery")
    }

    OutlinedTextField(value = badgeBn, onValueChange = { badgeBn = it }, label = { Text(if (isBn) "সবুজ ব্যাজ টেক্সট" else "Status Badge Text") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text(if (isBn) "স্কুলের শিরোনাম" else "School Title") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = taglineBn, onValueChange = { taglineBn = it }, label = { Text(if (isBn) "ট্যাগলাইন" else "Tagline") }, modifier = Modifier.fillMaxWidth())

    Button(
        onClick = {
            viewModel.updateHeroInfo(badgeBn, badgeBn, titleBn, titleBn, taglineBn, taglineBn).onSuccess {
                onShowMessage(if (isBn) "হিরো ব্যানার আপডেট করা হয়েছে" else "Hero banner updated")
            }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
        },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
    ) {
        Text(if (isBn) "সংরক্ষণ করুন" else "Save Changes", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EditStatsModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val isBn = uiState.isBangla
    if (!uiState.canEditWebsiteAndFinancials) {
        ModalHeader(if (isBn) "অনুমতি প্রয়োজন" else "Admin Required") { viewModel.closeModal() }
        return
    }
    var students by remember { mutableStateOf(uiState.stats.students) }
    var teachers by remember { mutableStateOf(uiState.stats.teachers) }
    var passRate by remember { mutableStateOf(uiState.stats.passRate) }
    var campusArea by remember { mutableStateOf(uiState.stats.campusAreaBn) }

    ModalHeader(if (isBn) "পরিসংখ্যান সংখ্যা এডিট" else "Edit Key Statistics") { viewModel.closeModal() }

    OutlinedTextField(value = students, onValueChange = { students = it }, label = { Text(if (isBn) "মোট শিক্ষার্থী" else "Total Students") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = teachers, onValueChange = { teachers = it }, label = { Text(if (isBn) "নিবেদিত শিক্ষকবৃন্দ" else "Dedicated Teachers") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = passRate, onValueChange = { passRate = it }, label = { Text(if (isBn) "বোর্ড পাশের হার" else "Board Pass Rate") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = campusArea, onValueChange = { campusArea = it }, label = { Text(if (isBn) "ক্যাম্পাস আয়তন" else "Campus Area") }, modifier = Modifier.fillMaxWidth())

    Button(
        onClick = {
            viewModel.updateStats(students, teachers, passRate, campusArea).onSuccess {
                onShowMessage(if (isBn) "পরিসংখ্যান আপডেট সম্পন্ন" else "Statistics updated")
            }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
        },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("save_stats_button")
    ) {
        Text(if (isBn) "আপডেট করুন" else "Update Numbers", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EditPrincipalModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onPickPrincipalPhoto: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val isBn = uiState.isBangla
    if (!uiState.canEditWebsiteAndFinancials) {
        ModalHeader(if (isBn) "অনুমতি প্রয়োজন" else "Admin Required") { viewModel.closeModal() }
        return
    }
    var name by remember { mutableStateOf(uiState.principalInfo.nameBn) }
    var designation by remember { mutableStateOf(uiState.principalInfo.designationBn) }
    var quote by remember { mutableStateOf(uiState.principalInfo.quoteBn) }

    ModalHeader(if (isBn) "পরিচালক মহোদয়ের তথ্য এডিট" else "Edit Principal Info") { viewModel.closeModal() }

    OutlinedButton(onClick = onPickPrincipalPhoto, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.AddAPhoto, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (isBn) "নতুন ছবি আপলোড করুন" else "Upload New Portrait")
    }

    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isBn) "নাম" else "Name") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text(if (isBn) "পদবি ও যোগ্যতা" else "Designation & Degrees") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text(if (isBn) "উদ্ধৃতি / বাণী" else "Quote") }, minLines = 3, modifier = Modifier.fillMaxWidth())

    Button(
        onClick = {
            viewModel.updatePrincipalInfo(name, designation, quote).onSuccess {
                onShowMessage(if (isBn) "বাণী আপডেট করা হয়েছে" else "Principal message updated")
            }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
        },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
    ) {
        Text(if (isBn) "সংরক্ষণ করুন" else "Save", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EditContactModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val isBn = uiState.isBangla
    if (!uiState.canEditWebsiteAndFinancials) {
        ModalHeader(if (isBn) "অনুমতি প্রয়োজন" else "Admin Required") { viewModel.closeModal() }
        return
    }
    var address by remember { mutableStateOf(uiState.contactInfo.addressBn) }
    var phone by remember { mutableStateOf(uiState.contactInfo.officePhone) }
    var hotline by remember { mutableStateOf(uiState.contactInfo.hotline) }
    var emergency by remember { mutableStateOf(uiState.contactInfo.emergencyHelpline) }
    var email by remember { mutableStateOf(uiState.contactInfo.email) }
    var hours by remember { mutableStateOf(uiState.contactInfo.hoursBn) }

    ModalHeader(if (isBn) "যোগাযোগ তথ্য এডিট" else "Edit Contact Info") { viewModel.closeModal() }

    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(if (isBn) "ঠিকানা" else "Address") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isBn) "অফিস ফোন" else "Office Phone") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = hotline, onValueChange = { hotline = it }, label = { Text(if (isBn) "হটলাইন" else "Hotline") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = emergency, onValueChange = { emergency = it }, label = { Text(if (isBn) "জরুরি হেল্পলাইন" else "Emergency Helpline") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text(if (isBn) "অফিস সময়" else "Office Hours") }, modifier = Modifier.fillMaxWidth())

    Button(
        onClick = {
            viewModel.updateContactInfo(address, phone, hotline, emergency, email, hours).onSuccess {
                onShowMessage(if (isBn) "যোগাযোগ তথ্য সংরক্ষিত হয়েছে" else "Contact info saved")
            }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
        },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
    ) {
        Text(if (isBn) "সংরক্ষণ করুন" else "Save", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AdmissionFormModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDownloadBlankAdmissionPdf: (String?, String?) -> Unit,
    onPrintBlankAdmissionPdf: (String?, String?) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    var studentName by remember { mutableStateOf("") }
    var guardianName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("Class 6") }
    var selectedGroup by remember { mutableStateOf("Science") }
    var submittedRef by remember { mutableStateOf<String?>(null) }

    ModalHeader(if (isBn) "অনলাইন ভর্তি বিজ্ঞপ্তি ও আবেদন" else "Online Admission Circular") { viewModel.closeModal() }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.softBlueCard,
        border = BorderStroke(1.dp, ext.softBlueBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (isBn) {
                "ভর্তি বিজ্ঞপ্তি ২০২৬: শুধুমাত্র প্লে (Play), কেজি (KG) এবং ১ম থেকে ৯ম শ্রেণিতে ভর্তি আবেদন গ্রহণ করা হচ্ছে। (৯ম শ্রেণির জন্য বিভাগ নির্বাচন করুন)"
            } else {
                "Admission Circular 2026: Applications accepted strictly for Play, KG, and Class 1 – Class 9. (Select stream for Class 9)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(10.dp)
        )
    }

    // Blank Printable Admission Form PDF Download + Print (open to everyone)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ext.emeraldTint,
        border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isBn) "খালি ভর্তি ফরম (অফলাইন / প্রিন্টের জন্য)" else "Blank Printable Admission Form (PDF)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onDownloadBlankAdmissionPdf(
                            selectedClass,
                            if (selectedClass == "Class 9") selectedGroup else null
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                        .testTag("modal_download_blank_admission_pdf")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "Download Blank Admission Form (PDF)" else "Download Blank Admission Form (PDF)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = {
                        onPrintBlankAdmissionPdf(
                            selectedClass,
                            if (selectedClass == "Class 9") selectedGroup else null
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 46.dp)
                        .testTag("modal_print_blank_admission_pdf")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = if (isBn) "প্রিন্ট" else "Print", modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    if (!uiState.canEditWebsiteAndFinancials) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ext.subtleSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isBn) {
                    "ভর্তি এন্ট্রি ও রেকর্ড সংরক্ষণ শুধুমাত্র অ্যাডমিন/অফিস ডেস্ক থেকে সম্পন্ন হয়। নতুন ভর্তির জন্য ক্যাম্পাস অফিস হটলাইন (${uiState.contactInfo.hotline}) অথবা অফিস নম্বরে যোগাযোগ করুন।"
                } else {
                    "Read-Only Circular: New admissions are recorded by the School Admin Office. Please contact the campus office (${uiState.contactInfo.officePhone}) or hotline (${uiState.contactInfo.hotline})."
                },
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }

    if (submittedRef != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ext.emeraldTint,
            border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.emerald)
                    Text(
                        text = if (isBn) "আবেদন সফলভাবে গৃহীত হয়েছে!" else "Application Submitted Successfully!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ext.emerald
                    )
                }
                Text(
                    text = if (isBn) "ট্র্যাকিং নম্বর: $submittedRef • শ্রেণি: $selectedClass • শীঘ্রই ভর্তি অফিস থেকে যোগাযোগ করা হবে।" else "Tracking ID: $submittedRef • Class: $selectedClass • Admissions office will contact you soon.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    OutlinedTextField(
        value = studentName,
        onValueChange = { studentName = it },
        label = { Text(if (isBn) "শিক্ষার্থীর পূর্ণ নাম *" else "Student Full Name *") },
        modifier = Modifier.fillMaxWidth().testTag("admission_student_name")
    )

    Text(if (isBn) "ভর্তিচ্ছু শ্রেণি নির্বাচন করুন (Play – ৯ম শ্রেণি):" else "Select Applying Class (Play – Class 9):", style = MaterialTheme.typography.labelMedium)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ADMISSION_ELIGIBLE_CLASSES.forEach { cls ->
            FilterChip(
                selected = selectedClass == cls,
                onClick = { selectedClass = cls },
                label = { Text(cls) },
                modifier = Modifier.testTag("admission_class_${cls.lowercase().replace(" ", "_")}")
            )
        }
    }

    if (selectedClass == "Class 9") {
        Text(if (isBn) "বিভাগ নির্বাচন করুন (৯ম শ্রেণি):" else "Select Academic Group (Class 9):", style = MaterialTheme.typography.labelMedium)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Science", "Humanities", "Business Studies").forEach { grp ->
                FilterChip(selected = selectedGroup == grp, onClick = { selectedGroup = grp }, label = { Text(grp) })
            }
        }
    }

    OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text(if (isBn) "অভিভাবকের নাম *" else "Guardian Name *") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isBn) "যোগাযোগের মোবাইল নম্বর *" else "Contact Mobile Number *") }, modifier = Modifier.fillMaxWidth())

    Button(
        onClick = {
            if (studentName.isNotBlank() && phone.isNotBlank()) {
                viewModel.submitAdmissionApplication(
                    studentName = studentName,
                    applyingClass = selectedClass,
                    groupName = if (selectedClass == "Class 9") selectedGroup else null,
                    guardianName = guardianName,
                    phone = phone
                ).onSuccess { ref ->
                    submittedRef = ref
                    onShowMessage(if (isBn) "ভর্তি আবেদন জমা হয়েছে!" else "Admission application submitted!")
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Unauthorized")
                }
            } else {
                onShowMessage(if (isBn) "অনুগ্রহ করে নাম ও মোবাইল নম্বর দিন" else "Please enter name and mobile number")
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("submit_admission_button")
    ) {
        Text(if (isBn) "আবেদন জমা দিন" else "Submit Application", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NoticeBoardModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    var showComposer by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }

    ModalHeader(if (isBn) "নোটিশ বোর্ড" else "Notice Board") { viewModel.closeModal() }

    if (uiState.isStaffOrAdmin) {
        OutlinedButton(onClick = { showComposer = !showComposer }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (isBn) "নতুন নোটিশ প্রকাশ করুন" else "Publish New Notice")
        }
    }

    if (showComposer && uiState.isStaffOrAdmin) {
        OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text(if (isBn) "শিরোনাম" else "Title") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = newBody, onValueChange = { newBody = it }, label = { Text(if (isBn) "বিস্তারিত" else "Details") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                viewModel.addNotice(newTitle, newBody, if (isBn) "প্রশাসন" else "Admin", true).onSuccess {
                    newTitle = ""
                    newBody = ""
                    showComposer = false
                    onShowMessage(if (isBn) "নতুন নোটিশ প্রকাশিত হয়েছে" else "New notice published")
                }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isBn) "প্রকাশ করুন" else "Publish")
        }
    }

    uiState.notices.forEach { notice ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ext.subtleSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isBn) notice.categoryBn else notice.categoryEn, style = MaterialTheme.typography.labelSmall, color = ext.orangeAction, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (isBn) notice.dateBn else notice.dateEn, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        if (uiState.isStaffOrAdmin) {
                            IconButton(
                                onClick = {
                                    viewModel.deleteNotice(notice.id).onSuccess {
                                        onShowMessage(if (isBn) "নোটিশ মুছে ফেলা হয়েছে" else "Notice deleted")
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = if (isBn) "নোটিশ মুছুন" else "Delete notice", tint = ext.roseAccent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Text(if (isBn) notice.titleBn else notice.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(if (isBn) notice.bodyBn else notice.bodyEn, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun StudentProfileModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDialPhone: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val p = uiState.studentProfile
    val user = uiState.currentUser
    var inlinePhone by remember { mutableStateOf("") }
    var googleError by remember { mutableStateOf<String?>(null) }

    ModalHeader(
        if (isBn) {
            if (user != null) "ডিজিটাল প্রোফাইল ও আইডি কার্ড" else "প্রোফাইল ও লগইন অপশন"
        } else {
            if (user != null) "Digital Profile & ID Card" else "Profile & Sign-In Options"
        }
    ) { viewModel.closeModal() }

    if (user == null) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.softBlueCard,
            border = BorderStroke(1.dp, ext.softBlueBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "যেকোনো মাধ্যমে প্রোফাইলে লগইন করুন" else "Sign in to your Profile",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isBn) "গুগল, জিমেইল, ফোন নম্বর অথবা ফাস্ট লগইন ব্যবহার করুন" else "Use Google, Gmail, Phone Number, or Fast Login",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText
                        )
                    }
                }

                // 1. Google / Gmail Sign-In
                GoogleSignInButton(
                    onAuthSuccess = {
                        googleError = null
                        val fbUser = Firebase.auth.currentUser
                        viewModel.completeGoogleSignInLogin(fbUser?.email, fbUser?.displayName)
                            .onSuccess { acc ->
                                onShowMessage(
                                    if (isBn) "গুগল লগইন সফল! স্বাগতম, ${acc.displayNameBn}" else "Google Sign-In successful! Welcome, ${acc.displayNameEn}"
                                )
                            }
                            .onFailure { err -> googleError = err.message }
                    },
                    onAuthError = { msg -> googleError = msg },
                    isBangla = isBn
                )

                if (!googleError.isNullOrBlank()) {
                    Text(
                        text = googleError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.roseAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // 2. Fast Login (1-Tap Student Portal)
                FilledTonalButton(
                    onClick = {
                        viewModel.fastLoginStudent().onSuccess { acc ->
                            onShowMessage(
                                if (isBn) "ফাস্ট লগইন সফল: ${acc.displayNameBn}" else "Fast login successful: ${acc.displayNameEn}"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("profile_fast_login_button")
                ) {
                    Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = ext.orangeAction)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "ফাস্ট লগইন (১ ক্লিকে প্রোফাইল)" else "Fast Login (1-Tap Student Access)",
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(color = ext.cardBorder)

                // 3. Phone Number Quick Login
                OutlinedTextField(
                    value = inlinePhone,
                    onValueChange = {
                        inlinePhone = it
                        viewModel.clearAuthError()
                    },
                    label = { Text(if (isBn) "ফোন নম্বর (যেমন: 017xxxxxxxx)" else "Phone Number (e.g. 017xxxxxxxx)") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_phone_input")
                )

                if (!uiState.authErrorMessage.isNullOrBlank()) {
                    Text(
                        text = uiState.authErrorMessage,
                        color = ext.roseAccent,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.loginWithPhoneFast(inlinePhone).onSuccess { acc ->
                                onShowMessage(
                                    if (isBn) "ফোন লগইন সফল! স্বাগতম, ${acc.displayNameBn}" else "Phone login successful! Welcome, ${acc.displayNameEn}"
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("profile_phone_login_button")
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "ফোন লগইন" else "Phone Login", fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { viewModel.openModal(ActiveModal.LOGIN) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("profile_open_full_login_button")
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "জিমেইল / আইডি" else "Gmail / ID", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }

    Surface(shape = RoundedCornerShape(20.dp), color = ext.navyAction, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box {
                    if (!p.photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = p.photoUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(68.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_student_avatar),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(68.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.roseAccent,
                        border = BorderStroke(1.dp, Color.White),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        Text(
                            text = p.bloodGroup,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (user != null) {
                            if (isBn) user.displayNameBn else user.displayNameEn
                        } else {
                            if (isBn) p.nameBn else p.nameEn
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (user != null && user.role != UserRole.STUDENT) {
                            if (isBn) user.role.labelBn else user.role.labelEn
                        } else {
                            if (isBn) p.classBn else p.classEn
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text("ID: ${user?.studentId ?: p.studentId} • Roll: ${user?.roll ?: p.roll} • ${p.session}", style = MaterialTheme.typography.labelSmall, color = ext.goldAccent, fontWeight = FontWeight.Bold)
                    val shownEmail = uiState.googleUserEmail?.takeIf { it.isNotBlank() } ?: p.email
                    if (shownEmail.isNotBlank()) {
                        Text(shownEmail, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricPill(if (isBn) "উপস্থিতি" else "Attendance", p.attendancePercent)
                MetricPill("GPA", p.gpa)
                MetricPill(if (isBn) "রক্তের গ্রুপ" else "Blood", p.bloodGroup)
            }
        }
    }

    if (user != null) {
        if (!uiState.googleUserEmail.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.emeraldTint,
                border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isBn) "গুগল সংযুক্ত: ${uiState.googleUserEmail}" else "Google Connected: ${uiState.googleUserEmail}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.emerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            GoogleSignInButton(
                onAuthSuccess = {
                    val fbUser = Firebase.auth.currentUser
                    viewModel.completeGoogleSignInLogin(fbUser?.email, fbUser?.displayName)
                    onShowMessage(if (isBn) "গুগল অ্যাকাউন্ট সংযুক্ত হয়েছে!" else "Google account linked!")
                },
                onAuthError = { msg -> onShowMessage(msg) },
                isBangla = isBn
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { viewModel.openModal(ActiveModal.ACCOUNT_PANEL) },
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Rounded.ManageAccounts, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (isBn) "অ্যাকাউন্ট প্যানেল" else "Account Panel", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    viewModel.logout()
                    onShowMessage(if (isBn) "সফলভাবে লগআউট হয়েছে" else "Signed out successfully")
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.roseAccent),
                border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (isBn) "লগআউট" else "Sign Out", fontWeight = FontWeight.Bold)
            }
        }
    }

    Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(if (isBn) "অভিভাবক: ${p.guardianNameBn}" else "Guardian: ${p.guardianNameEn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(p.emergencyPhone, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
            FilledTonalButton(onClick = { onDialPhone(p.emergencyPhone) }) {
                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (isBn) "কল" else "Call")
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
    }
}

@Composable
private fun AdmitCardModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDownloadAdmitCardPdf: (AdmitCardItem, List<ExamRoutineItem>, Boolean) -> Unit,
    onPrintAdmitCardPdf: (AdmitCardItem, List<ExamRoutineItem>) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    ModalHeader(if (isBn) "অফিশিয়াল প্রবেশপত্র (Admit Card)" else "Official Admit Card") { viewModel.closeModal() }

    if (uiState.admitCards.isEmpty()) {
        Text(if (isBn) "কোনো প্রকাশিত প্রবেশপত্র পাওয়া যায়নি।" else "No Admit Card available.", style = MaterialTheme.typography.bodyMedium)
    } else {
        uiState.admitCards.forEach { card ->
            val linkedRoutines = uiState.examRoutines.filter { it.className == card.className && it.isPublished }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_student_avatar),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(CircleShape)
                        )
                        Column {
                            Text(if (isBn) card.studentNameBn else card.studentNameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("ID: ${card.studentId} • Roll: ${card.roll}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("${card.className} (${card.section}) • ${card.examName}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("${if (isBn) "কেন্দ্র" else "Center"}: ${if (isBn) card.examCenterBn else card.examCenterEn}", style = MaterialTheme.typography.bodySmall)
                    if (linkedRoutines.isNotEmpty()) {
                        Text(if (isBn) "পরীক্ষার সূচি:" else "Exam Schedule:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        linkedRoutines.forEach { rt ->
                            Text("• ${rt.dateEn} — ${if (isBn) rt.subjectBn else rt.subjectEn} (${rt.timeEn})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(if (isBn) card.instructionsBn else card.instructionsEn, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onDownloadAdmitCardPdf(card, linkedRoutines, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "PDF সেভ" else "Download PDF", color = Color.White)
                        }
                        OutlinedButton(onClick = { onDownloadAdmitCardPdf(card, linkedRoutines, true) }) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = "Save As", modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(onClick = { onPrintAdmitCardPdf(card, linkedRoutines) }) {
                            Icon(Icons.Rounded.Print, contentDescription = "Print", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BloodCardModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDialPhone: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val p = uiState.studentProfile

    ModalHeader(if (isBn) "শিক্ষার্থী ব্লাড ও মেডিক্যাল কার্ড" else "Student Blood & Medical Card") { viewModel.closeModal() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.softRoseCard,
        border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(ext.roseAccent), contentAlignment = Alignment.Center) {
                    Text(p.bloodGroup, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column {
                    Text(if (isBn) p.nameBn else p.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (isBn) "মেডিক্যাল ফিটনেস: স্বাভাবিক • অ্যালার্জি: নেই" else "Medical Status: Fit • Allergies: None", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(if (isBn) "জরুরি অভিভাবক যোগাযোগ: ${p.emergencyPhone}" else "Emergency Guardian Contact: ${p.emergencyPhone}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)

            if (uiState.canEditWebsiteAndFinancials) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isBn) "আমি রক্তদানে আগ্রহী" else "Willing to Donate Blood", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(if (isBn) "সম্মতি দিলে রক্তদাতা তালিকায় যুক্ত হবে" else "Opt in to appear in the school donor directory", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                        Switch(
                            checked = p.isBloodDonorConsented,
                            onCheckedChange = { viewModel.toggleBloodDonorConsent(it) },
                            modifier = Modifier.testTag("blood_donor_consent_switch")
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onDialPhone(p.emergencyPhone) }, colors = ButtonDefaults.buttonColors(containerColor = ext.roseAccent), modifier = Modifier.weight(1f)) {
                    Text(if (isBn) "জরুরি কল" else "Emergency Call", color = Color.White)
                }
                OutlinedButton(onClick = { viewModel.openModal(ActiveModal.BLOOD_DONORS) }, modifier = Modifier.weight(1f)) {
                    Text(if (isBn) "রক্তদাতা দেখুন" else "View Donors")
                }
            }
        }
    }
}

@Composable
private fun BloodDonorsModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDialPhone: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val groups = listOf("ALL") + BLOOD_GROUPS
    var showRegisterForm by remember { mutableStateOf(false) }
    var showRequestForm by remember { mutableStateOf(false) }

    var donorName by remember { mutableStateOf("") }
    var donorPhone by remember { mutableStateOf("") }
    var donorArea by remember { mutableStateOf("") }
    var donorGroup by remember { mutableStateOf("A+") }

    var reqPatientName by remember { mutableStateOf("") }
    var reqGroup by remember { mutableStateOf("O+") }
    var reqUnits by remember { mutableStateOf("1 Bag") }
    var reqHospital by remember { mutableStateOf("") }
    var reqPhone by remember { mutableStateOf("") }
    var reqUrgency by remember { mutableStateOf("Urgent") }

    ModalHeader(if (isBn) "রক্তদাতা ও রক্তের আবেদন (২৪/৭)" else "Blood Donor & Request Portal (24/7)") { viewModel.closeModal() }

    OutlinedTextField(
        value = uiState.bloodDonorAreaQuery,
        onValueChange = { viewModel.updateBloodDonorAreaQuery(it) },
        placeholder = { Text(if (isBn) "এলাকা বা নাম দিয়ে খুঁজুন..." else "Search by area or donor name...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("blood_area_search_input")
    )

    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.forEach { grp ->
            FilterChip(
                selected = uiState.selectedBloodGroupFilter == grp,
                onClick = { viewModel.updateBloodGroupFilter(grp) },
                label = { Text(if (grp == "ALL") (if (isBn) "সকল গ্রুপ" else "All") else grp) }
            )
        }
    }

    if (uiState.canEditWebsiteAndFinancials) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    showRegisterForm = !showRegisterForm
                    if (showRegisterForm) showRequestForm = false
                },
                modifier = Modifier.weight(1f).testTag("toggle_donate_blood_form")
            ) {
                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "রক্তদাতা যোগ" else "Add Donor", maxLines = 1)
            }
            Button(
                onClick = {
                    showRequestForm = !showRequestForm
                    if (showRequestForm) showRegisterForm = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.roseAccent),
                modifier = Modifier.weight(1f).testTag("toggle_need_blood_form")
            ) {
                Icon(Icons.Rounded.Bloodtype, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "রক্তের আবেদন" else "Post Request", color = Color.White, maxLines = 1)
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ext.subtleSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isBn) {
                    "পঠনযোগ্য ব্লাড ব্যাংক: জরুরি প্রয়োজনে সরাসরি তালিকাভুক্ত দাতাদের নম্বরে কল করুন। নতুন দাতা বা আবেদন শুধুমাত্র অ্যাডমিন যুক্ত করতে পারবেন।"
                } else {
                    "Read-Only Blood Bank: Call verified donors directly in emergencies. Only Admin can register new entries."
                },
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    if (showRegisterForm && uiState.canEditWebsiteAndFinancials) {
        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isBn) "নতুন রক্তদাতা নিবন্ধন" else "Register Volunteer Blood Donor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = donorName, onValueChange = { donorName = it }, label = { Text(if (isBn) "নাম *" else "Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = donorPhone, onValueChange = { donorPhone = it }, label = { Text(if (isBn) "মোবাইল নম্বর *" else "Phone Number *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = donorArea, onValueChange = { donorArea = it }, label = { Text(if (isBn) "এলাকা / ঠিকানা" else "Area / Location") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BLOOD_GROUPS.forEach { g -> FilterChip(selected = donorGroup == g, onClick = { donorGroup = g }, label = { Text(g) }) }
                }
                Button(
                    onClick = {
                        if (donorName.isNotBlank() && donorPhone.isNotBlank()) {
                            viewModel.registerBloodDonor(donorName, donorGroup, donorPhone, donorArea).onSuccess {
                                donorName = ""
                                donorPhone = ""
                                donorArea = ""
                                showRegisterForm = false
                                onShowMessage(if (isBn) "রক্তদাতা তালিকায় যুক্ত হয়েছে!" else "Added to Blood Donor directory!")
                            }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                        } else {
                            onShowMessage(if (isBn) "নাম ও মোবাইল নম্বর দিন" else "Enter name and phone")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBn) "নিবন্ধন সম্পন্ন করুন" else "Complete Registration", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showRequestForm && uiState.canEditWebsiteAndFinancials) {
        Surface(shape = RoundedCornerShape(14.dp), color = ext.softRoseCard, border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.35f)), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isBn) "জরুরি রক্তের আবেদন পোস্ট করুন" else "Post Urgent Blood Request", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ext.roseAccent)
                OutlinedTextField(value = reqPatientName, onValueChange = { reqPatientName = it }, label = { Text(if (isBn) "রোগীর নাম *" else "Patient Name *") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BLOOD_GROUPS.forEach { g -> FilterChip(selected = reqGroup == g, onClick = { reqGroup = g }, label = { Text(g) }) }
                }
                OutlinedTextField(value = reqUnits, onValueChange = { reqUnits = it }, label = { Text(if (isBn) "প্রয়োজনীয় ব্যাগ (যেমন: 1 Bag)" else "Units Needed (e.g., 1 Bag)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reqHospital, onValueChange = { reqHospital = it }, label = { Text(if (isBn) "হাসপাতাল / এলাকা *" else "Hospital / Area *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reqPhone, onValueChange = { reqPhone = it }, label = { Text(if (isBn) "যোগাযোগের মোবাইল নম্বর *" else "Contact Phone *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Emergency", "Urgent", "Scheduled").forEach { u ->
                        FilterChip(selected = reqUrgency == u, onClick = { reqUrgency = u }, label = { Text(u) })
                    }
                }
                Button(
                    onClick = {
                        if (reqPatientName.isNotBlank() && reqPhone.isNotBlank()) {
                            viewModel.postBloodRequest(reqPatientName, reqGroup, reqUnits, reqHospital, reqPhone, reqUrgency).onSuccess {
                                reqPatientName = ""
                                reqHospital = ""
                                reqPhone = ""
                                showRequestForm = false
                                onShowMessage(if (isBn) "রক্তের জরুরি আবেদন প্রকাশিত হয়েছে!" else "Blood request posted!")
                            }.onFailure { err -> onShowMessage(err.message ?: "Unauthorized") }
                        } else {
                            onShowMessage(if (isBn) "রোগীর নাম ও যোগাযোগ নম্বর দিন" else "Enter patient name and phone")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.roseAccent),
                    modifier = Modifier.fillMaxWidth().testTag("submit_blood_request_button")
                ) {
                    Text(if (isBn) "আবেদন প্রকাশ করুন" else "Post Blood Request", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (uiState.bloodRequests.isNotEmpty()) {
        Text(
            text = if (isBn) "জরুরি রক্তের আবেদন (${uiState.bloodRequests.size})" else "Active Blood Requests (${uiState.bloodRequests.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = ext.roseAccent
        )
        uiState.bloodRequests.filter {
            uiState.selectedBloodGroupFilter == "ALL" || it.bloodGroup == uiState.selectedBloodGroupFilter
        }.forEach { req ->
            Surface(shape = RoundedCornerShape(14.dp), color = ext.softRoseCard, border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.35f)), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(ext.roseAccent), contentAlignment = Alignment.Center) {
                        Text(req.bloodGroup, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${req.patientName} • ${req.unitsNeeded}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${req.area} • ${req.urgency} • ${req.createdAt}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    IconButton(onClick = { onDialPhone(req.contactPhone) }, modifier = Modifier.size(40.dp).clip(CircleShape).background(ext.emeraldTint)) {
                        Icon(Icons.Rounded.Phone, contentDescription = "Call", tint = ext.emerald, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    val areaQ = uiState.bloodDonorAreaQuery.trim().lowercase()
    val donors = uiState.bloodDonors.filter { donor ->
        val matchesGroup = uiState.selectedBloodGroupFilter == "ALL" || donor.bloodGroup == uiState.selectedBloodGroupFilter
        val matchesArea = areaQ.isEmpty() ||
            donor.areaBn.lowercase().contains(areaQ) ||
            donor.areaEn.lowercase().contains(areaQ) ||
            donor.nameBn.lowercase().contains(areaQ) ||
            donor.nameEn.lowercase().contains(areaQ)
        matchesGroup && matchesArea
    }

    Text(
        text = if (isBn) "নিবন্ধিত রক্তদাতা (${donors.size})" else "Registered Blood Donors (${donors.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )

    donors.forEach { donor ->
        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(ext.softRoseCard), contentAlignment = Alignment.Center) {
                    Text(donor.bloodGroup, color = ext.roseAccent, fontWeight = FontWeight.ExtraBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isBn) donor.nameBn else donor.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${if (isBn) donor.roleBn else donor.roleEn} • ${if (isBn) donor.areaBn else donor.areaEn}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                IconButton(onClick = { onDialPhone(donor.phone) }, modifier = Modifier.size(40.dp).clip(CircleShape).background(ext.emeraldTint)) {
                    Icon(Icons.Rounded.Phone, contentDescription = "Call", tint = ext.emerald, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ResultSearchModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDownloadPortalPdf: (PortalPreviewRecord) -> Unit,
    onPrintPortalPdf: (PortalPreviewRecord) -> Unit,
    onDownloadBlankAdmissionPdf: (String?, String?) -> Unit,
    onPrintBlankAdmissionPdf: (String?, String?) -> Unit
) {
    val isBn = uiState.isBangla
    ModalHeader(if (isBn) "শিক্ষার্থী একাডেমিক পোর্টাল" else "Student Academic Portal") { viewModel.closeModal() }

    StudentAcademicPortalCard(
        uiState = uiState,
        viewModel = viewModel,
        onDownloadPdf = onDownloadPortalPdf,
        onPrintPdf = onPrintPortalPdf,
        onDownloadBlankAdmissionPdf = onDownloadBlankAdmissionPdf,
        onPrintBlankAdmissionPdf = onPrintBlankAdmissionPdf
    )
}

@Composable
private fun AcademicCalendarModalContent(uiState: PortalUiState) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    Text(if (isBn) "একাডেমিক ক্যালেন্ডার ২০২৬" else "Academic Calendar 2026", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    uiState.academicEvents.forEach { ev ->
        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(8.dp), color = SoftTealTint) {
                    Text(if (isBn) ev.dateBn else ev.dateEn, color = TealAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                }
                Column {
                    Text(if (isBn) ev.titleBn else ev.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(if (isBn) ev.typeBn else ev.typeEn, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
            }
        }
    }
}

@Composable
private fun ExamRoutineModalContent(uiState: PortalUiState, viewModel: PortalViewModel) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    ModalHeader(if (isBn) "পরীক্ষার রুটিন" else "Exam Routine") { viewModel.closeModal() }
    uiState.examRoutines.take(6).forEach { ex ->
        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${if (isBn) ex.subjectBn else ex.subjectEn} (${ex.className})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${ex.dateEn} • ${ex.timeEn}", style = MaterialTheme.typography.bodySmall)
                Text(if (isBn) ex.roomBn else ex.roomEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    Button(
        onClick = {
            viewModel.closeModal()
            viewModel.selectBottomTab(BottomTab.ACADEMIC)
            viewModel.selectAcademicSubTab(AcademicSubTab.ROUTINE)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (isBn) "পূর্ণ রুটিন, PDF ও প্রিন্ট দেখুন" else "Open Full Routine & PDF")
    }
}

@Composable
private fun SyllabusQuickModalContent(uiState: PortalUiState, viewModel: PortalViewModel) {
    val isBn = uiState.isBangla
    ModalHeader(if (isBn) "পাঠ্যসূচি ও সিলেবাস" else "Syllabus Portal") { viewModel.closeModal() }
    Button(
        onClick = {
            viewModel.closeModal()
            viewModel.selectBottomTab(BottomTab.ACADEMIC)
            viewModel.selectAcademicSubTab(AcademicSubTab.SYLLABUS)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (isBn) "সিলেবাস পোর্টালে যান" else "Open Syllabus Portal")
    }
}

@Composable
private fun ELibraryModalContent(uiState: PortalUiState, onShowMessage: (String) -> Unit) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    Text(if (isBn) "ই-লাইব্রেরি পোর্টাল" else "E-Library Portal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    uiState.libraryBooks.forEach { book ->
        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = PurpleAccent)
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isBn) book.titleBn else book.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${if (isBn) book.authorBn else book.authorEn} • ${if (isBn) book.categoryBn else book.categoryEn}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                TextButton(onClick = { onShowMessage(if (isBn) "বইটি রিডারে খোলা হচ্ছে..." else "Opening e-book...") }) {
                    Text(if (isBn) "পড়ুন" else "Read")
                }
            }
        }
    }
}

@Composable
private fun FeesPaymentModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDownloadFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onPrintFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    ModalHeader(if (isBn) "ফি ও বেতন বিবরণী" else "Fees & Payment") { viewModel.closeModal() }

    StudentFeePaymentSectionCard(
        uiState = uiState,
        viewModel = viewModel,
        onDownloadFeeReceiptPdf = onDownloadFeeReceiptPdf,
        onPrintFeeReceiptPdf = onPrintFeeReceiptPdf,
        onShowMessage = onShowMessage
    )

    Text(
        text = if (isBn) "পূর্বনির্ধারিত ফি বিবরণী" else "Account Fee Ledger",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )

    uiState.feeRecords.forEach { fee ->
        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isBn) fee.titleBn else fee.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${fee.amount} • ${if (isBn) fee.dueDateBn else fee.dueDateEn}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                if (fee.isPaid) {
                    Text(if (isBn) "পরিশোধিত" else "Paid", color = ext.emerald, fontWeight = FontWeight.Bold)
                } else if (uiState.canEditWebsiteAndFinancials) {
                    Button(
                        onClick = {
                            viewModel.payFee(fee.id).onSuccess {
                                onShowMessage(if (isBn) "ফি পরিশোধ সফল হয়েছে!" else "Fee payment successful!")
                            }.onFailure { err ->
                                onShowMessage(err.message ?: "Unauthorized")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction)
                    ) {
                        Text(if (isBn) "পরিশোধ" else "Pay", color = Color.White)
                    }
                } else {
                    Text(if (isBn) "বকেয়া" else "Due", color = BurntOrange, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ClubsModalContent(uiState: PortalUiState, viewModel: PortalViewModel) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    ModalHeader(if (isBn) "ক্লাব ও সহশিক্ষা (১২টি সক্রিয়)" else "Clubs & Co-curricular (12 Active)") { viewModel.closeModal() }

    uiState.clubs.forEach { club ->
        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isBn) club.nameBn else club.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${if (isBn) club.scheduleBn else club.scheduleEn} • ${club.membersCount}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                if (uiState.canEditWebsiteAndFinancials) {
                    OutlinedButton(onClick = { viewModel.toggleClubMembership(club.id) }) {
                        Text(if (club.joined) (if (isBn) "যুক্ত" else "Joined") else (if (isBn) "যোগ দিন" else "Join"))
                    }
                } else {
                    Text(
                        text = if (club.joined) (if (isBn) "সক্রিয়" else "Active") else (if (isBn) "তালিকা" else "Listed"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (club.joined) ext.emerald else ext.mutedText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmergencyHelpdeskModalContent(uiState: PortalUiState, onDialPhone: (String) -> Unit) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val c = uiState.contactInfo
    Text(if (isBn) "জরুরি হেল্পডেস্ক (২৪/৭)" else "Emergency Helpdesk (24/7)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

    listOf(
        Triple(if (isBn) "ক্যাম্পাস জরুরি হেল্পলাইন" else "Campus Emergency Helpline", c.emergencyHelpline, ext.roseAccent),
        Triple(if (isBn) "স্কুল হটলাইন" else "School Hotline", c.hotline, MaterialTheme.colorScheme.primary),
        Triple(if (isBn) "অফিস ডেস্ক" else "Main Office Desk", c.officePhone, ext.emerald)
    ).forEach { (label, number, color) ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ext.subtleSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onDialPhone(number) }
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(number, style = MaterialTheme.typography.bodyMedium, color = color, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Rounded.PhoneInTalk, contentDescription = "Call", tint = color)
            }
        }
    }
}

@Composable
private fun FullPrincipalMessageContent(uiState: PortalUiState) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val p = uiState.principalInfo

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (p.customPhotoUri != null) {
            AsyncImage(model = p.customPhotoUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(60.dp).clip(CircleShape))
        } else {
            Image(painter = painterResource(id = R.drawable.img_principal_portrait), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(60.dp).clip(CircleShape))
        }
        Column {
            Text(if (isBn) p.nameBn else p.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(if (isBn) p.designationBn else p.designationEn, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
        }
    }
    HorizontalDivider(color = ext.cardBorder)
    Text(text = if (isBn) p.fullMessageBn else p.fullMessageEn, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun InquiryFormModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    var senderName by remember { mutableStateOf("") }
    var senderPhone by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    ModalHeader(if (isBn) "বার্তা / তথ্য জিজ্ঞাসা" else "Campus Inquiry Desk") { viewModel.closeModal() }

    if (!uiState.canEditWebsiteAndFinancials) {
        Text(
            text = if (isBn) {
                "যোগাযোগের জন্য সরাসরি অফিস ফোন (${uiState.contactInfo.officePhone}) অথবা ইমেইল (${uiState.contactInfo.email}) ব্যবহার করুন।"
            } else {
                "Read-Only: Please reach the school desk via Office Phone (${uiState.contactInfo.officePhone}) or Email (${uiState.contactInfo.email})."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText
        )
        return
    }

    OutlinedTextField(value = senderName, onValueChange = { senderName = it }, label = { Text(if (isBn) "আপনার নাম *" else "Your Name *") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = senderPhone, onValueChange = { senderPhone = it }, label = { Text(if (isBn) "মোবাইল / ইমেইল" else "Mobile / Email") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text(if (isBn) "আপনার বার্তা বা প্রশ্ন *" else "Your Message or Question *") }, minLines = 3, modifier = Modifier.fillMaxWidth())

    Button(
        onClick = {
            if (senderName.isNotBlank() && message.isNotBlank()) {
                viewModel.submitInquiry(senderName, message).onSuccess {
                    onShowMessage(if (isBn) "আপনার বার্তা সফলভাবে পাঠানো হয়েছে!" else "Your inquiry has been sent!")
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Unauthorized")
                }
            } else {
                onShowMessage(if (isBn) "নাম ও বার্তা পূরণ করুন" else "Please fill in name and message")
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
    ) {
        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (isBn) "বার্তা পাঠান" else "Send Inquiry", fontWeight = FontWeight.Bold)
    }
}
