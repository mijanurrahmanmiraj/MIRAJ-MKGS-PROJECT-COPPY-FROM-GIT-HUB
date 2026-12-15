package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.AdminPanelTier
import com.example.model.AdmitCardItem
import com.example.model.AppBuildTarget
import com.example.model.AppBuildTargetKind
import com.example.model.AppRole
import com.example.model.ExamRoutineItem
import com.example.model.FeePaymentReceipt
import com.example.model.PortalPreviewRecord
import com.example.model.SchoolAttendanceRecord
import com.example.model.SchoolFileSummary
import com.example.model.SchoolNoticeRecord
import com.example.model.SchoolRecord
import com.example.model.SchoolStudentRecord
import com.example.model.SchoolTeacherRecord
import com.example.model.ServiceAction
import com.example.model.StudentDirectoryItem
import com.example.model.StudentResultItem
import com.example.model.SyllabusItem
import com.example.ui.components.*
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.LocalPortalColors
import com.example.util.PdfDocumentManager
import com.example.util.SchoolAppLauncherManager
import com.example.util.SchoolBannerImage
import com.example.util.SchoolDataExporter
import com.example.util.SchoolLogoImage
import com.example.util.SchoolVisualResources
import com.example.util.SimSmsHelper
import com.example.viewmodel.AcademicSubTab
import com.example.viewmodel.MultiSchoolUiState
import com.example.viewmodel.MultiSchoolViewModel
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun matchesSchoolSearch(school: SchoolRecord, rawQuery: String): Boolean {
    val q = rawQuery.trim()
    if (q.isEmpty()) return true
    if (school.schoolName.contains(q, ignoreCase = true) ||
        school.schoolCode.contains(q, ignoreCase = true) ||
        school.address.contains(q, ignoreCase = true) ||
        school.schoolId.contains(q, ignoreCase = true)
    ) {
        return true
    }
    val aliases = when (school.schoolId) {
        "sch_mkghs" -> "mogoal basha kg k.g kindergarten shool school mogolbasha mogolbasa mkghs মোগলবাসা কিন্ডার গার্টেন"
        "sch_progoti" -> "progoti model school pms প্রগতি মডেল স্কুল"
        "sch_medha_bikash" -> "medha bikash model school mbms 00707021523 bkabd মেধা বিকাশ মডেল স্কুল"
        else -> ""
    }
    return aliases.contains(q, ignoreCase = true)
}

private enum class AdminSectionTab(val labelEn: String, val labelBn: String, val icon: ImageVector) {
    OVERVIEW("Overview", "সারাংশ", Icons.Rounded.Dashboard),
    ACADEMIC("Academic", "একাডেমিক", Icons.Rounded.MenuBook),
    TEACHERS("Teachers", "শিক্ষক", Icons.Rounded.Badge),
    STUDENTS("Students", "শিক্ষার্থী", Icons.Rounded.Groups),
    SCANNER("Scan & SMS", "স্ক্যান ও SMS", Icons.Rounded.QrCodeScanner),
    NOTICES("Notices", "নোটিশ", Icons.Rounded.Campaign)
}

@Composable
fun MultiSchoolPortalShell(
    uiState: MultiSchoolUiState,
    viewModel: MultiSchoolViewModel,
    portalUiState: PortalUiState,
    portalViewModel: PortalViewModel,
    onLockApp: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchToCampusPortal: (() -> Unit)? = null,
    onGoogleSignOut: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isBangla = uiState.isBangla

    var showScannerDialog by remember { mutableStateOf(false) }
    var showAddSchoolDialog by remember { mutableStateOf(false) }
    var showAdminPanelsDialog by remember { mutableStateOf(false) }
    var showAssignPorichalokDialog by remember { mutableStateOf(false) }
    var pendingDeleteSchool by remember { mutableStateOf<SchoolRecord?>(null) }
    var editingTeacher by remember { mutableStateOf<Pair<Boolean, SchoolTeacherRecord?>?>(null) }
    var editingStudent by remember { mutableStateOf<Pair<Boolean, SchoolStudentRecord?>?>(null) }
    var qrPreviewStudent by remember { mutableStateOf<SchoolStudentRecord?>(null) }
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showUserSchoolPicker by remember { mutableStateOf(false) }
    var selectedAdminTab by remember { mutableStateOf(AdminSectionTab.OVERVIEW) }
    var pendingSafExport by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }

    fun showPortalMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    var hasSmsPermission by remember { mutableStateOf(SimSmsHelper.hasSendSmsPermission(context)) }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSmsPermission = granted
    }

    var safExportToast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(safExportToast) {
        val msg = safExportToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            safExportToast = null
        }
    }

    val safCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingSafExport
        pendingSafExport = null
        if (uri != null && pending != null) {
            SchoolDataExporter.saveTextToUri(context, uri, pending.second)
                .onSuccess {
                    safExportToast = if (isBangla) {
                        "এক্সপোর্ট সম্পন্ন: ${pending.first}"
                    } else {
                        "Exported ${pending.first}"
                    }
                }
                .onFailure { err ->
                    safExportToast = err.localizedMessage ?: "Export failed"
                }
        }
    }

    fun exportSchoolFile(isJson: Boolean, chooseLocation: Boolean) {
        val payload = if (isJson) {
            viewModel.buildSelectedSchoolJsonExport()
        } else {
            viewModel.buildSelectedSchoolCsvExport()
        } ?: return
        val schoolName = uiState.activeSchool?.schoolName ?: "school"
        if (chooseLocation) {
            pendingSafExport = payload
            safCreateDocLauncher.launch(payload.first)
        } else {
            val mime = if (isJson) "application/json" else "text/csv"
            SchoolDataExporter.saveToDownloads(
                context = context,
                fileName = payload.first,
                mimeType = mime,
                content = payload.second,
                schoolFolder = schoolName
            ).onSuccess { savedPath ->
                safExportToast = if (isBangla) {
                    "সংরক্ষিত হয়েছে: $savedPath"
                } else {
                    "Saved isolated school export: $savedPath"
                }
            }.onFailure { err ->
                safExportToast = err.localizedMessage ?: "Export failed"
            }
        }
    }

    fun exportNamedTextPayload(payload: Pair<String, String>?, mimeType: String, folderName: String) {
        if (payload == null) return
        SchoolDataExporter.saveToDownloads(
            context = context,
            fileName = payload.first,
            mimeType = mimeType,
            content = payload.second,
            schoolFolder = folderName
        ).onSuccess { savedPath ->
            safExportToast = if (isBangla) {
                "ফাইল সংরক্ষিত হয়েছে: $savedPath"
            } else {
                "Saved file: $savedPath"
            }
        }.onFailure { err ->
            safExportToast = err.localizedMessage ?: "Export failed"
        }
    }

    fun pinTargetShortcutIcon(target: AppBuildTarget) {
        SchoolAppLauncherManager.pinAppLauncherShortcut(
            context = context,
            target = target,
            isBangla = isBangla
        ).onSuccess { msg ->
            safExportToast = msg
        }.onFailure { err ->
            safExportToast = err.localizedMessage ?: "Unable to pin app icon"
        }
    }

    val savePdfAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingPdfBytes
        pendingPdfBytes = null
        if (uri != null && bytes != null) {
            PdfDocumentManager.savePdfToUri(context, uri, bytes).onSuccess {
                showPortalMessage(
                    if (isBangla) "নির্বাচিত স্থানে PDF সেভ হয়েছে!" else "PDF saved to selected location!"
                )
            }.onFailure { err ->
                showPortalMessage(err.message ?: "PDF save failed")
            }
        }
    }

    fun handlePdfDownload(fileName: String, bytes: ByteArray, chooseLocation: Boolean) {
        if (chooseLocation) {
            pendingPdfBytes = bytes
            savePdfAsLauncher.launch(fileName)
        } else {
            PdfDocumentManager.savePdfToDownloads(
                context = context,
                fileName = fileName,
                pdfBytes = bytes,
                folderName = portalUiState.schoolConfig.downloadFolderName
            ).onSuccess { savedPath ->
                showPortalMessage(
                    if (isBangla) "PDF সংরক্ষিত হয়েছে: $savedPath" else "Saved PDF: $savedPath"
                )
            }.onFailure { err ->
                showPortalMessage(err.message ?: "PDF save failed")
            }
        }
    }

    fun handlePdfPrint(jobName: String, bytes: ByteArray) {
        PdfDocumentManager.printPdfBytes(context, jobName, bytes).onFailure { err ->
            showPortalMessage(err.message ?: "Print failed")
        }
    }

    fun downloadPortalPreviewPdf(preview: PortalPreviewRecord) {
        val bytes = PdfDocumentManager.generatePortalPreviewPdf(
            context, preview, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        val safeCategory = preview.category.labelEn.replace(" ", "_")
        val safeClass = preview.className.replace(" ", "_")
        val safeRoll = preview.rollNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        handlePdfDownload("${safeCategory}_${safeClass}_Roll_${safeRoll}.pdf", bytes, chooseLocation = false)
    }

    fun printPortalPreviewPdf(preview: PortalPreviewRecord) {
        val bytes = PdfDocumentManager.generatePortalPreviewPdf(
            context, preview, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        val safeCategory = preview.category.labelEn.replace(" ", "_")
        val safeClass = preview.className.replace(" ", "_")
        handlePdfPrint("${safeCategory}_${safeClass}_Roll_${preview.rollNumber}", bytes)
    }

    fun downloadBlankAdmissionPdf(selectedClass: String?, selectedGroup: String?) {
        val bytes = PdfDocumentManager.generateBlankAdmissionFormPdf(
            context, selectedClass, selectedGroup, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        val clsTag = (selectedClass ?: "General").replace(" ", "_")
        handlePdfDownload("Blank_Admission_Form_${clsTag}.pdf", bytes, chooseLocation = false)
    }

    fun printBlankAdmissionPdf(selectedClass: String?, selectedGroup: String?) {
        val bytes = PdfDocumentManager.generateBlankAdmissionFormPdf(
            context, selectedClass, selectedGroup, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        handlePdfPrint("Blank_Admission_Form", bytes)
    }

    fun downloadFeeReceiptPdf(receipt: FeePaymentReceipt) {
        val bytes = PdfDocumentManager.generateFeeReceiptPdf(
            context, receipt, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        val safeId = receipt.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
        handlePdfDownload("Fee_Receipt_${safeId}.pdf", bytes, chooseLocation = false)
    }

    fun printFeeReceiptPdf(receipt: FeePaymentReceipt) {
        val bytes = PdfDocumentManager.generateFeeReceiptPdf(
            context, receipt, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        handlePdfPrint("Fee_Receipt_${receipt.receiptNo}", bytes)
    }

    fun downloadStudentQrIdCardPdf(student: StudentDirectoryItem) {
        val bytes = PdfDocumentManager.generateStudentQrIdCardPdf(
            context, student, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        val safeId = student.studentId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        handlePdfDownload("QR_ID_Card_${safeId}.pdf", bytes, chooseLocation = false)
    }

    fun printStudentQrIdCardPdf(student: StudentDirectoryItem) {
        val bytes = PdfDocumentManager.generateStudentQrIdCardPdf(
            context, student, portalUiState.schoolConfig, portalUiState.principalInfo
        )
        handlePdfPrint("QR_ID_Card_${student.studentId}", bytes)
    }

    fun launchDefaultSmsApp(phonesCsv: String, messageBody: String) {
        val cleanPhones = phonesCsv.trim()
        if (cleanPhones.isEmpty()) {
            showPortalMessage(if (isBangla) "কোনো ফোন নম্বর পাওয়া যায়নি" else "No phone numbers available")
            return
        }
        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanPhones")).apply {
            putExtra("sms_body", messageBody)
        }
        try {
            context.startActivity(smsIntent)
        } catch (_: ActivityNotFoundException) {
            showPortalMessage(if (isBangla) "ডিভাইসে SMS অ্যাপ পাওয়া যায়নি" else "Default SMS app unavailable on device")
        }
    }

    fun dialPhone(phone: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}"))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showPortalMessage(if (isBangla) "কল ডায়ালার পাওয়া যায়নি" else "Phone dialer unavailable")
        }
    }

    val principalPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            portalViewModel.updatePrincipalPhoto(uri)
            showPortalMessage(
                if (isBangla) "পরিচালকের ছবি আপডেট করা হয়েছে" else "Principal photo updated"
            )
        }
    }

    val campusBannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            portalViewModel.updateCampusBannerPhoto(uri).onSuccess {
                showPortalMessage(
                    if (isBangla) "ক্যাম্পাস ব্যানার ছবি আপডেট করা হয়েছে" else "Campus banner photo updated"
                )
            }.onFailure { err ->
                showPortalMessage(err.message ?: "Admin access required")
            }
        }
    }

    val schoolLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            portalViewModel.updateSchoolLogoPhoto(uri).onSuccess {
                showPortalMessage(
                    if (isBangla) "স্কুল লোগো আপডেট করা হয়েছে" else "School logo updated"
                )
            }.onFailure { err ->
                showPortalMessage(err.message ?: "Admin access required")
            }
        }
    }

    LaunchedEffect(uiState.errorMessage, uiState.statusMessage) {
        val msg = uiState.errorMessage ?: uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.role) {
        selectedAdminTab = when (uiState.role) {
            AppRole.TEACHER_ADMIN -> AdminSectionTab.SCANNER
            else -> AdminSectionTab.OVERVIEW
        }
    }

    val currentUser = uiState.currentUser
    if (currentUser == null) {
        if (uiState.isResolvingUser) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .systemBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.testTag("cloud_loading_indicator"))
                    Text(
                        text = if (isBangla) {
                            "Firebase থেকে স্কুলের ডেটা লোড হচ্ছে..."
                        } else {
                            "Loading school data from Firebase..."
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            return
        }
        MultiSchoolRoleLoginScreen(
            uiState = uiState,
            onToggleLanguage = { viewModel.toggleLanguage() },
            onToggleTheme = { viewModel.toggleTheme() },
            onClearError = { viewModel.clearPanelAuthError() },
            onClearSyncError = { viewModel.clearMessages() },
            onSelectSchoolForUserPortal = { schoolId ->
                viewModel.selectSchoolAsPublicUser(schoolId, enterUserDashboard = true)
            },
            onSelectSchoolForCampusView = { schoolId ->
                viewModel.selectSchoolAsPublicUser(schoolId, enterUserDashboard = true)
                onSwitchToCampusPortal?.invoke()
            },
            onAuthenticate = { tier, userId, password ->
                viewModel.authenticateAdminPanel(tier, userId, password)
            },
            onLockApp = onLockApp,
            onSwitchToCampusPortal = onSwitchToCampusPortal,
            onGoogleSignOut = onGoogleSignOut
        )
        return
    }

    if (!currentUser.isActive) {
        AccountDeactivatedScreen(
            userName = currentUser.name,
            email = currentUser.emailOrPhone,
            schoolName = currentUser.schoolName,
            isBangla = isBangla,
            onSignOut = onSignOut
        )
        return
    }

    val visibleTabs = remember(uiState.role) {
        when (uiState.role) {
            AppRole.MASTER_ADMIN, AppRole.PORICHALOK -> AdminSectionTab.entries
            AppRole.TEACHER_ADMIN -> listOf(
                AdminSectionTab.ACADEMIC,
                AdminSectionTab.SCANNER,
                AdminSectionTab.STUDENTS,
                AdminSectionTab.NOTICES
            )
            AppRole.USER -> listOf(
                AdminSectionTab.OVERVIEW,
                AdminSectionTab.ACADEMIC,
                AdminSectionTab.NOTICES
            )
        }
    }

    val safeTab = if (selectedAdminTab in visibleTabs) selectedAdminTab else visibleTabs.first()

    BackHandler(enabled = safeTab != visibleTabs.first()) {
        selectedAdminTab = visibleTabs.first()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MultiSchoolTopAppBar(
                uiState = uiState,
                onToggleLanguage = { viewModel.toggleLanguage() },
                onToggleTheme = { viewModel.toggleTheme() },
                onOpenAdminPanels = {
                    viewModel.clearPanelAuthError()
                    showAdminPanelsDialog = true
                },
                onSwitchToCampusPortal = onSwitchToCampusPortal,
                onLockApp = onLockApp,
                onSignOut = onSignOut
            )
        },
        bottomBar = {
            if (uiState.activeSchool != null || uiState.isMasterAdmin) {
                MultiSchoolBottomBar(
                    tabs = visibleTabs,
                    selectedTab = safeTab,
                    isBangla = isBangla,
                    onSelectTab = { selectedAdminTab = it }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                // Role-based Dashboard Routing
                when (uiState.role) {
                    AppRole.MASTER_ADMIN -> MasterAdminSchoolSelectorHeader(
                        schools = uiState.schools,
                        selectedSchoolId = uiState.selectedSchoolId,
                        activeSchool = uiState.activeSchool,
                        isBangla = isBangla,
                        onSelectSchool = { viewModel.selectSchoolAsMasterAdmin(it) },
                        onAddSchool = { showAddSchoolDialog = true },
                        onToggleActive = { viewModel.toggleSchoolActive(it) },
                        onAssignPorichalok = { showAssignPorichalokDialog = true },
                        onDeleteSchool = { pendingDeleteSchool = it }
                    )

                    AppRole.PORICHALOK, AppRole.TEACHER_ADMIN -> {
                        val activeSchool = uiState.activeSchool
                        if (activeSchool != null) {
                            LockedSchoolBanner(
                                school = activeSchool,
                                role = uiState.role,
                                isBangla = isBangla
                            )
                        }
                    }

                    AppRole.USER -> {
                        val activeSchool = uiState.activeSchool
                        if (activeSchool != null) {
                            UserSelectedSchoolBanner(
                                school = activeSchool,
                                totalSchools = uiState.publicSchools.size,
                                isBangla = isBangla,
                                onChangeSchool = { showUserSchoolPicker = true },
                                onOpenCampusView = onSwitchToCampusPortal
                            )
                        }
                    }
                }

                if (uiState.panelOverrideRole != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBangla) {
                                    "প্যানেল মোড: ${uiState.activePanelTier?.titleBn ?: uiState.role.labelBn} (${uiState.verifiedPanelUserId.orEmpty()})"
                                } else {
                                    "Panel Mode: ${uiState.activePanelTier?.titleEn ?: uiState.role.labelEn} (${uiState.verifiedPanelUserId.orEmpty()})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.resetPanelOverride() },
                                modifier = Modifier.testTag("banner_reset_panel_button")
                            ) {
                                Text(if (isBangla) "মাস্টার মোড" else "Master View")
                            }
                        }
                    }
                }

                if (uiState.firebaseRole == AppRole.MASTER_ADMIN && uiState.schools.isEmpty()) {
                    EmptyPlatformSchoolsCard(
                        isBangla = isBangla,
                        onAddSchool = { showAddSchoolDialog = true }
                    )
                } else {
                    val school = uiState.activeSchool
                    if (school == null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        if ((uiState.isTeacherAdmin || uiState.isPorichalok) && !hasSmsPermission) {
                            SmsPermissionBanner(
                                isBangla = isBangla,
                                onRequestPermission = {
                                    smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                                }
                            )
                        }

                        when (safeTab) {
                            AdminSectionTab.OVERVIEW -> SchoolOverviewAndExportPane(
                                uiState = uiState,
                                school = school,
                                isBangla = isBangla,
                                onChangeBanner = {
                                    campusBannerPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onChangeLogo = {
                                    schoolLogoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onOpenScanner = { showScannerDialog = true },
                                onManageTeachers = { selectedAdminTab = AdminSectionTab.TEACHERS },
                                onOpenAcademicTab = { selectedAdminTab = AdminSectionTab.ACADEMIC },
                                onOpenPortalService = { action -> portalViewModel.openService(action) },
                                onSwitchToCampusPortal = onSwitchToCampusPortal,
                                onSelectSchoolFile = { schoolId ->
                                    if (uiState.isMasterAdmin && schoolId.isNotBlank()) {
                                        viewModel.selectSchoolAsMasterAdmin(schoolId)
                                    }
                                },
                                onExportTargetFile = { target ->
                                    val payload = viewModel.buildTargetFileExport(target)
                                    exportNamedTextPayload(
                                        payload = payload,
                                        mimeType = "application/json",
                                        folderName = target.displayName
                                    )
                                },
                                onExportTargetGradleConfig = { target ->
                                    val payload = viewModel.buildTargetGradleConfigExport(target)
                                    exportNamedTextPayload(
                                        payload = payload,
                                        mimeType = "text/plain",
                                        folderName = target.displayName
                                    )
                                },
                                onPinTargetIcon = { target ->
                                    pinTargetShortcutIcon(target)
                                },
                                onExportJson = { choose -> exportSchoolFile(isJson = true, chooseLocation = choose) },
                                onExportCsv = { choose -> exportSchoolFile(isJson = false, chooseLocation = choose) }
                            )

                            AdminSectionTab.ACADEMIC -> SchoolIsolatedAcademicSection(
                                school = school,
                                isBangla = isBangla,
                                canManageSetup = uiState.isMasterAdmin || uiState.isPorichalok,
                                portalUiState = portalUiState,
                                portalViewModel = portalViewModel,
                                onSwitchToCampusPortal = onSwitchToCampusPortal,
                                onDownloadRoutinePdf = { className, items, chooseLoc ->
                                    val bytes = PdfDocumentManager.generateExamRoutinePdf(
                                        context, className, items, portalUiState.schoolConfig, portalUiState.principalInfo
                                    )
                                    handlePdfDownload("Exam_Routine_${className.replace(" ", "_")}.pdf", bytes, chooseLoc)
                                },
                                onPrintRoutinePdf = { className, items ->
                                    val bytes = PdfDocumentManager.generateExamRoutinePdf(
                                        context, className, items, portalUiState.schoolConfig, portalUiState.principalInfo
                                    )
                                    handlePdfPrint("Exam_Routine_$className", bytes)
                                },
                                onDownloadSyllabusPdf = { className, subject, items, chooseLoc ->
                                    val bytes = PdfDocumentManager.generateSyllabusPdf(
                                        context, className, subject, items, portalUiState.schoolConfig, portalUiState.principalInfo
                                    )
                                    handlePdfDownload("Syllabus_${className.replace(" ", "_")}_${subject.replace(" ", "_")}.pdf", bytes, chooseLoc)
                                },
                                onPrintSyllabusPdf = { className, subject, items ->
                                    val bytes = PdfDocumentManager.generateSyllabusPdf(
                                        context, className, subject, items, portalUiState.schoolConfig, portalUiState.principalInfo
                                    )
                                    handlePdfPrint("Syllabus_${className}_$subject", bytes)
                                },
                                onDownloadResultPdf = { result, chooseLoc ->
                                    val bytes = PdfDocumentManager.generateResultPdf(
                                        context, result, portalUiState.schoolConfig, portalUiState.principalInfo
                                    )
                                    handlePdfDownload("Result_${result.studentId}_${result.roll}.pdf", bytes, chooseLoc)
                                },
                                onPrintResultPdf = { result ->
                                    val bytes = PdfDocumentManager.generateResultPdf(
                                        context, result, portalUiState.schoolConfig, portalUiState.principalInfo
                                    )
                                    handlePdfPrint("Result_${result.studentId}", bytes)
                                },
                                onDownloadPortalPdf = { preview -> downloadPortalPreviewPdf(preview) },
                                onPrintPortalPdf = { preview -> printPortalPreviewPdf(preview) },
                                onDownloadBlankAdmissionPdf = { cls, grp -> downloadBlankAdmissionPdf(cls, grp) },
                                onPrintBlankAdmissionPdf = { cls, grp -> printBlankAdmissionPdf(cls, grp) },
                                onDownloadQrIdCardPdf = { stu -> downloadStudentQrIdCardPdf(stu) },
                                onPrintQrIdCardPdf = { stu -> printStudentQrIdCardPdf(stu) },
                                onLaunchSmsApp = { phones, body -> launchDefaultSmsApp(phones, body) },
                                onShowMessage = { showPortalMessage(it) }
                            )

                            AdminSectionTab.TEACHERS -> SchoolTeachersPane(
                                schoolName = school.schoolName,
                                teachers = uiState.teachers,
                                canManage = uiState.isMasterAdmin || uiState.isPorichalok,
                                isBangla = isBangla,
                                onAddTeacher = { editingTeacher = true to null },
                                onEditTeacher = { t -> editingTeacher = true to t },
                                onToggleActive = { t -> viewModel.toggleTeacherActive(t) },
                                onDeleteTeacher = { t -> viewModel.deleteSchoolTeacher(t) }
                            )

                            AdminSectionTab.STUDENTS -> SchoolStudentsPane(
                                students = uiState.students,
                                canAddEdit = uiState.isMasterAdmin || uiState.isPorichalok || uiState.isTeacherAdmin,
                                canDelete = uiState.isMasterAdmin || uiState.isPorichalok,
                                isBangla = isBangla,
                                onAddStudent = { editingStudent = true to null },
                                onEditStudent = { s -> editingStudent = true to s },
                                onDeleteStudent = { s -> viewModel.deleteStudent(s) },
                                onShowQrCard = { s -> qrPreviewStudent = s }
                            )

                            AdminSectionTab.SCANNER -> SchoolScannerAndAttendancePane(
                                school = school,
                                attendanceRecords = uiState.attendanceRecords,
                                isBangla = isBangla,
                                hasSmsPermission = hasSmsPermission,
                                onOpenScanner = { showScannerDialog = true },
                                onRequestSmsPermission = {
                                    smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                                },
                                onRetrySms = { rec ->
                                    viewModel.retrySimSmsForAttendance(context, rec)
                                }
                            )

                            AdminSectionTab.NOTICES -> SchoolNoticesPane(
                                notices = uiState.notices,
                                canManage = uiState.isMasterAdmin || uiState.isPorichalok || uiState.isTeacherAdmin,
                                canDelete = uiState.isMasterAdmin || uiState.isPorichalok,
                                isBangla = isBangla,
                                onAddNotice = { showNoticeDialog = true },
                                onDeleteNotice = { n -> viewModel.deleteNotice(n) }
                            )
                        }
                    }
                }
            }
        }
    }

    // ---- Modal Dialogs ----
    val activeSchool = uiState.activeSchool
    if (showScannerDialog && activeSchool != null) {
        MultiSchoolIdCardScannerDialog(
            school = activeSchool,
            students = uiState.students,
            lastOutcome = uiState.lastScanOutcome,
            isProcessing = uiState.isProcessingAction,
            isBangla = isBangla,
            onCodeDetected = { raw, status ->
                viewModel.processScannedIdCard(context, raw, status)
                hasSmsPermission = SimSmsHelper.hasSendSmsPermission(context)
            },
            onDismiss = { showScannerDialog = false }
        )
    }

    if (showAddSchoolDialog) {
        AddSchoolDialog(
            isBangla = isBangla,
            onConfirm = { name, code, addr, dirName, dirUserId, dirPassword, dirPhone, supportedClasses, logoUri, bannerUri ->
                viewModel.createSchool(
                    schoolName = name,
                    schoolCode = code,
                    address = addr,
                    directorName = dirName,
                    directorUserId = dirUserId,
                    directorPassword = dirPassword,
                    directorPhone = dirPhone,
                    supportedClasses = supportedClasses,
                    logoUri = logoUri,
                    bannerUri = bannerUri
                )
                showAddSchoolDialog = false
            },
            onDismiss = { showAddSchoolDialog = false }
        )
    }

    if (showAssignPorichalokDialog && activeSchool != null) {
        AssignPorichalokDialog(
            school = activeSchool,
            isBangla = isBangla,
            onConfirm = { name, userId, password, phone ->
                viewModel.assignPorichalokToActiveSchool(
                    name = name,
                    userId = userId,
                    password = password,
                    phone = phone
                )
                showAssignPorichalokDialog = false
            },
            onDismiss = { showAssignPorichalokDialog = false }
        )
    }

    val deleteTarget = pendingDeleteSchool
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteSchool = null },
            title = { Text(if (isBangla) "স্কুল ও আলাদা ফাইল মুছুন?" else "Delete School & Separate File?") },
            text = {
                Text(
                    if (isBangla) {
                        "${deleteTarget.schoolName} এবং এর আলাদা ডেটা ফাইল (${deleteTarget.dataFileName}), পরিচালক ও শিক্ষক অ্যাকাউন্টগুলো স্থায়ীভাবে মুছে ফেলা হবে।"
                    } else {
                        "This permanently deletes ${deleteTarget.schoolName}, its isolated file (${deleteTarget.dataFileName}), its Porichalok account, and all Teacher Panels for this school."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSchool(deleteTarget)
                        pendingDeleteSchool = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_school_button")
                ) {
                    Text(if (isBangla) "মুছে ফেলুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSchool = null }) {
                    Text(if (isBangla) "বাতিল" else "Cancel")
                }
            }
        )
    }

    val teacherEdit = editingTeacher
    if (teacherEdit != null && teacherEdit.first && activeSchool != null) {
        val nextNum = (uiState.teachers.maxOfOrNull { it.panelNumber } ?: uiState.teachers.size) + 1
        UpsertSchoolTeacherDialog(
            school = activeSchool,
            existing = teacherEdit.second,
            nextPanelIndex = nextNum,
            isBangla = isBangla,
            onConfirm = { name, teacherUserId, teacherPassword, subject, phone, qual ->
                viewModel.saveSchoolTeacher(
                    existingTeacher = teacherEdit.second,
                    name = name,
                    teacherUserId = teacherUserId,
                    teacherPassword = teacherPassword,
                    subject = subject,
                    phone = phone,
                    qualification = qual
                )
                editingTeacher = null
            },
            onDismiss = { editingTeacher = null }
        )
    }

    val studentEdit = editingStudent
    if (studentEdit != null && studentEdit.first && activeSchool != null) {
        UpsertSchoolStudentDialog(
            school = activeSchool,
            existing = studentEdit.second,
            isBangla = isBangla,
            onConfirm = { name, roll, cls, sec, code, phone, guardian, blood ->
                viewModel.saveStudent(studentEdit.second, name, roll, cls, sec, code, phone, guardian, blood)
                editingStudent = null
            },
            onDismiss = { editingStudent = null }
        )
    }

    val qrStu = qrPreviewStudent
    if (qrStu != null && activeSchool != null) {
        StudentQrIdCardDialog(
            school = activeSchool,
            student = qrStu,
            onDismiss = { qrPreviewStudent = null }
        )
    }

    if (showNoticeDialog && activeSchool != null) {
        UpsertSchoolNoticeDialog(
            school = activeSchool,
            isBangla = isBangla,
            onConfirm = { title, body, category, urgent ->
                viewModel.saveNotice(title, body, category, urgent, published = true)
                showNoticeDialog = false
            },
            onDismiss = { showNoticeDialog = false }
        )
    }

    if (showAdminPanelsDialog) {
        MultiSchoolAdminPanelDialog(
            isBangla = isBangla,
            firebaseRole = uiState.firebaseRole,
            activePanelTier = uiState.activePanelTier,
            panelOverrideRole = uiState.panelOverrideRole,
            verifiedCredentialUserId = uiState.verifiedPanelUserId,
            authError = uiState.panelAuthError,
            onSelectPanelLogin = { tier, userId, password ->
                viewModel.authenticateAdminPanel(tier, userId, password).isSuccess
            },
            onResetPanelOverride = { viewModel.resetPanelOverride() },
            onLockApp = onLockApp,
            onClearError = { viewModel.clearPanelAuthError() },
            onDismiss = {
                viewModel.clearPanelAuthError()
                showAdminPanelsDialog = false
            }
        )
    }

    if (showUserSchoolPicker && uiState.canUserSelectSchool) {
        val availableList = if (uiState.isMasterAdmin) uiState.schools else uiState.publicSchools
        PublicSchoolPickerDialog(
            schools = availableList,
            selectedSchoolId = uiState.selectedSchoolId,
            isBangla = isBangla,
            onSelectSchool = { chosenId ->
                if (uiState.isMasterAdmin) {
                    viewModel.selectSchoolAsMasterAdmin(chosenId)
                } else {
                    viewModel.selectSchoolAsPublicUser(chosenId, enterUserDashboard = true)
                }
                showUserSchoolPicker = false
            },
            onDismiss = { showUserSchoolPicker = false }
        )
    }

    PortalModalHost(
        uiState = portalUiState,
        viewModel = portalViewModel,
        onPickCampusBannerPhoto = {
            campusBannerPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPickPrincipalPhoto = {
            principalPhotoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPickSchoolLogo = {
            schoolLogoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onDialPhone = { dialPhone(it) },
        onDownloadAdmitCardPdf = { card: AdmitCardItem, routines: List<ExamRoutineItem>, chooseLoc: Boolean ->
            val bytes = PdfDocumentManager.generateAdmitCardPdf(
                context, card, routines, portalUiState.schoolConfig, portalUiState.principalInfo
            )
            handlePdfDownload("AdmitCard_${card.studentId}_${card.roll}.pdf", bytes, chooseLoc)
        },
        onPrintAdmitCardPdf = { card: AdmitCardItem, routines: List<ExamRoutineItem> ->
            val bytes = PdfDocumentManager.generateAdmitCardPdf(
                context, card, routines, portalUiState.schoolConfig, portalUiState.principalInfo
            )
            handlePdfPrint("AdmitCard_${card.studentId}", bytes)
        },
        onDownloadPortalPdf = { preview -> downloadPortalPreviewPdf(preview) },
        onPrintPortalPdf = { preview -> printPortalPreviewPdf(preview) },
        onDownloadBlankAdmissionPdf = { cls, grp -> downloadBlankAdmissionPdf(cls, grp) },
        onPrintBlankAdmissionPdf = { cls, grp -> printBlankAdmissionPdf(cls, grp) },
        onDownloadFeeReceiptPdf = { receipt -> downloadFeeReceiptPdf(receipt) },
        onPrintFeeReceiptPdf = { receipt -> printFeeReceiptPdf(receipt) },
        onDownloadQrIdCardPdf = { stu -> downloadStudentQrIdCardPdf(stu) },
        onPrintQrIdCardPdf = { stu -> printStudentQrIdCardPdf(stu) },
        onLaunchSmsApp = { phones, body -> launchDefaultSmsApp(phones, body) },
        onShowMessage = { showPortalMessage(it) },
        onLockApp = onLockApp
    )
}

@Composable
private fun MultiSchoolBottomBar(
    tabs: List<AdminSectionTab>,
    selectedTab: AdminSectionTab,
    isBangla: Boolean,
    onSelectTab: (AdminSectionTab) -> Unit
) {
    val ext = LocalPortalColors.current
    Surface(
        color = ext.navBarBackground,
        shadowElevation = 10.dp,
        border = BorderStroke(0.75.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selectedTab
                val pillColor = if (isSelected) ext.activeNavPill else Color.Transparent
                val tintColor = if (isSelected) MaterialTheme.colorScheme.primary else ext.mutedText

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 3.dp)
                        .testTag("admin_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pillColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = if (isBangla) tab.labelBn else tab.labelEn,
                            tint = tintColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isBangla) tab.labelBn else tab.labelEn,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = tintColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SchoolIsolatedAcademicSection(
    school: SchoolRecord,
    isBangla: Boolean,
    canManageSetup: Boolean,
    portalUiState: PortalUiState,
    portalViewModel: PortalViewModel,
    onSwitchToCampusPortal: (() -> Unit)?,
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.softBlueCard,
            border = BorderStroke(1.dp, ext.softBlueBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = school.schoolName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isBangla) {
                                "এই স্কুলের নিজস্ব ভর্তি, প্রবেশপত্র, রুটিন, ফলাফল, ফি ও হাজিরা (${school.dataFileName})"
                            } else {
                                "Dedicated Admission, Admit Card, Routine, Results, Fees & Attendance (${school.dataFileName})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText
                        )
                    }
                    if (onSwitchToCampusPortal != null) {
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onSwitchToCampusPortal,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("academic_open_campus_view_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBangla) "ক্যাম্পাস ভিউ" else "Campus View", fontSize = 11.sp)
                        }
                    }
                }

                // Quick-Launch Chips for All School Services Scoped to Active School
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.ONLINE_ADMISSION) },
                        label = { Text(if (isBangla) "অনলাইন ভর্তি" else "Admission") },
                        leadingIcon = { Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("school_academic_admission_chip")
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.ADMIT_CARD) },
                        label = { Text(if (isBangla) "প্রবেশপত্র" else "Admit Card") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("school_academic_admit_card_chip")
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.RESULT_SEARCH) },
                        label = { Text(if (isBangla) "ফলাফল অনুসন্ধান" else "Result Search") },
                        leadingIcon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("school_academic_result_chip")
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.FEES_PAYMENT) },
                        label = { Text(if (isBangla) "ফি ও পেমেন্ট" else "Fees & Pay") },
                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("school_academic_fees_chip")
                    )
                    AssistChip(
                        onClick = { portalViewModel.selectAcademicSubTab(AcademicSubTab.ATTENDANCE) },
                        label = { Text(if (isBangla) "হাজিরা ও QR" else "Attendance & QR") },
                        leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("school_academic_attendance_chip")
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.ACADEMIC_CALENDAR) },
                        label = { Text(if (isBangla) "ক্যালেন্ডার" else "Calendar") },
                        leadingIcon = { Icon(Icons.Rounded.EventNote, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.E_LIBRARY) },
                        label = { Text(if (isBangla) "ই-লাইব্রেরি" else "E-Library") },
                        leadingIcon = { Icon(Icons.Rounded.LocalLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.CLUBS) },
                        label = { Text(if (isBangla) "ক্লাবসমূহ" else "Clubs") },
                        leadingIcon = { Icon(Icons.Rounded.Diversity3, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.BLOOD_DONOR) },
                        label = { Text(if (isBangla) "ব্লাড ব্যাংক" else "Blood Donors") },
                        leadingIcon = { Icon(Icons.Rounded.Bloodtype, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { portalViewModel.openService(ServiceAction.EMERGENCY_HELPDESK) },
                        label = { Text(if (isBangla) "হেল্পডেস্ক" else "Helpdesk") },
                        leadingIcon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    if (canManageSetup) {
                        AssistChip(
                            onClick = { portalViewModel.openModal(ActiveModal.SCHOOL_SETUP) },
                            label = { Text(if (isBangla) "স্কুল সেটআপ" else "School Setup") },
                            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }

        AcademicTabScreen(
            uiState = portalUiState,
            viewModel = portalViewModel,
            onOpenModal = { portalViewModel.openModal(it) },
            onDownloadRoutinePdf = onDownloadRoutinePdf,
            onPrintRoutinePdf = onPrintRoutinePdf,
            onDownloadSyllabusPdf = onDownloadSyllabusPdf,
            onPrintSyllabusPdf = onPrintSyllabusPdf,
            onDownloadResultPdf = onDownloadResultPdf,
            onPrintResultPdf = onPrintResultPdf,
            onDownloadPortalPdf = onDownloadPortalPdf,
            onPrintPortalPdf = onPrintPortalPdf,
            onDownloadBlankAdmissionPdf = onDownloadBlankAdmissionPdf,
            onPrintBlankAdmissionPdf = onPrintBlankAdmissionPdf,
            onDownloadQrIdCardPdf = onDownloadQrIdCardPdf,
            onPrintQrIdCardPdf = onPrintQrIdCardPdf,
            onLaunchSmsApp = onLaunchSmsApp,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun MultiSchoolRoleLoginScreen(
    uiState: MultiSchoolUiState,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onClearError: () -> Unit,
    onClearSyncError: () -> Unit = {},
    onSelectSchoolForUserPortal: (String) -> Unit,
    onSelectSchoolForCampusView: (String) -> Unit,
    onAuthenticate: (AdminPanelTier, String, String) -> Result<*>,
    onLockApp: () -> Unit,
    onSwitchToCampusPortal: (() -> Unit)?,
    onGoogleSignOut: (() -> Unit)? = null
) {
    val ext = LocalPortalColors.current
    val isBangla = uiState.isBangla
    val loginSnackbarHostState = remember { SnackbarHostState() }
    var showStaffLoginTab by remember { mutableStateOf(false) }
    var schoolSearchQuery by remember { mutableStateOf("") }
    var highlightedSchoolId by remember(uiState.selectedSchoolId, uiState.publicSchools) {
        mutableStateOf(
            uiState.selectedSchoolId.takeIf { id -> uiState.publicSchools.any { it.schoolId == id } }
                ?: uiState.publicSchools.firstOrNull()?.schoolId.orEmpty()
        )
    }

    var selectedTier by remember { mutableStateOf(AdminPanelTier.MASTER_ADMIN) }
    var userId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            loginSnackbarHostState.showSnackbar(msg)
            onClearSyncError()
        }
    }

    val filteredPublicSchools = remember(uiState.publicSchools, schoolSearchQuery) {
        val q = schoolSearchQuery.trim()
        if (q.isEmpty()) {
            uiState.publicSchools
        } else {
            uiState.publicSchools.filter { matchesSchoolSearch(it, q) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(loginSnackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            DeepNavy,
                            DeepNavy.copy(alpha = 0.90f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onSwitchToCampusPortal != null) {
                    OutlinedButton(
                        onClick = {
                            if (highlightedSchoolId.isNotBlank()) {
                                onSelectSchoolForCampusView(highlightedSchoolId)
                            } else {
                                onSwitchToCampusPortal()
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("login_open_campus_portal_button")
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBangla) "ক্যাম্পাস ভিউ" else "Campus View")
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("login_toggle_language_button")
                    ) {
                        Text(
                            text = if (isBangla) "ENG" else "বাংলা",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onLockApp,
                        modifier = Modifier.testTag("login_lock_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock App",
                            tint = Color.White
                        )
                    }
                    if (onGoogleSignOut != null) {
                        IconButton(
                            onClick = onGoogleSignOut,
                            modifier = Modifier.testTag("login_google_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = if (isBangla) "গুগল সাইন আউট" else "Sign out of Google",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Platform Identity Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SchoolLogoImage(
                    logoUri = SchoolVisualResources.URI_MIRAJ_HUB_LOGO,
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, Color.White, CircleShape)
                )

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isBangla) {
                            "${uiState.publicSchools.size}টি সক্রিয় স্কুল • আপনার স্কুল নির্বাচন করুন"
                        } else {
                            "${uiState.publicSchools.size} Active School(s) • Select Your School Portal"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Mode Switcher: Browse Schools (General User / Student / Guardian) vs Staff Panel Login
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (!showStaffLoginTab) EmeraldGreen else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showStaffLoginTab = false }
                            .testTag("entry_mode_user_schools")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isBangla) "স্কুল নির্বাচন (ইউজার)" else "Select School (User)",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (showStaffLoginTab) EmeraldGreen else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showStaffLoginTab = true }
                            .testTag("entry_mode_staff_login")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isBangla) "অ্যাডমিন / শিক্ষক লগইন" else "Admin / Teacher",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!showStaffLoginTab) {
                // Public / General User School Selection Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.emeraldTint
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apartment,
                                    contentDescription = null,
                                    tint = EmeraldGreen,
                                    modifier = Modifier.padding(10.dp).size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "আপনার স্কুল নির্বাচন করুন" else "Choose Your School",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBangla) {
                                        "যেকোনো সক্রিয় স্কুল সিলেক্ট করে ভর্তি, প্রবেশপত্র, রুটিন, ফলাফল ও নোটিশ দেখুন"
                                    } else {
                                        "Pick any active school to view admission, admit card, routine, results & notices"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                            }
                        }

                        if (uiState.publicSchools.isNotEmpty()) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.publicSchools.forEach { quickSchool ->
                                    val quickSelected = quickSchool.schoolId == highlightedSchoolId
                                    val quickTitle = when (quickSchool.schoolId) {
                                        "sch_mkghs" -> if (isBangla) "মোগলবাসা কিন্ডার গার্টেন" else "Mogoal Basha K.G"
                                        "sch_progoti" -> if (isBangla) "প্রগতি মডেল স্কুল" else "Progoti Model"
                                        "sch_medha_bikash" -> if (isBangla) "মেধা বিকাশ মডেল" else "Medha Bikash"
                                        else -> quickSchool.schoolName
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (quickSelected) EmeraldGreen else ext.subtleSurface,
                                        border = BorderStroke(1.dp, if (quickSelected) EmeraldGreen else ext.cardBorder),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                highlightedSchoolId = quickSchool.schoolId
                                                schoolSearchQuery = ""
                                            }
                                            .testTag("quick_school_chip_${quickSchool.schoolCode}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SchoolLogoImage(
                                                logoUri = quickSchool.logoUri,
                                                schoolId = quickSchool.schoolId,
                                                contentDescription = "${quickSchool.schoolName} logo",
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                            )
                                            Text(
                                                text = quickTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (quickSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = schoolSearchQuery,
                            onValueChange = { schoolSearchQuery = it },
                            label = { Text(if (isBangla) "স্কুলের নাম বা EIIN কোড খুঁজুন" else "Search school name, EIIN code or address") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (schoolSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { schoolSearchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_school_search_input")
                        )

                        if (filteredPublicSchools.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ext.subtleSurface,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SearchOff,
                                        contentDescription = null,
                                        tint = ext.mutedText,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Text(
                                        text = if (isBangla) "কোনো স্কুল পাওয়া যায়নি" else "No matching schools found",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (schoolSearchQuery.isNotBlank()) {
                                        TextButton(onClick = { schoolSearchQuery = "" }) {
                                            Text(if (isBangla) "সকল স্কুল দেখুন" else "Show all schools")
                                        }
                                    }
                                }
                            }
                        } else {
                            filteredPublicSchools.forEach { school ->
                                val isSelected = school.schoolId == highlightedSchoolId
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) ext.emeraldTint else ext.subtleSurface,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.75.dp else 1.dp,
                                        color = if (isSelected) EmeraldGreen else ext.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { highlightedSchoolId = school.schoolId }
                                        .testTag("user_school_card_${school.schoolCode}")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        // Per-School Campus Banner Header Strip
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(58.dp)
                                        ) {
                                            SchoolBannerImage(
                                                bannerUri = school.bannerUri,
                                                schoolId = school.schoolId,
                                                contentDescription = "${school.schoolName} banner",
                                                modifier = Modifier.matchParentSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(
                                                                Color(0x22000000),
                                                                Color(0x990A192F)
                                                            )
                                                        )
                                                    )
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isSelected) EmeraldGreen else Color.Black.copy(alpha = 0.52f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = "EIIN: ${school.schoolCode}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                SchoolLogoImage(
                                                    logoUri = school.logoUri,
                                                    schoolId = school.schoolId,
                                                    contentDescription = "${school.schoolName} logo",
                                                    modifier = Modifier
                                                        .size(46.dp)
                                                        .clip(CircleShape)
                                                        .border(
                                                            width = 2.dp,
                                                            color = if (isSelected) EmeraldGreen else ext.cardBorder,
                                                            shape = CircleShape
                                                        )
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = school.schoolName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "EIIN / Code: ${school.schoolCode}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSelected) EmeraldGreen else MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    if (school.address.isNotBlank()) {
                                                        Text(
                                                            text = school.address,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = ext.mutedText,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = if (isSelected) "Selected" else "Select school",
                                                    tint = if (isSelected) EmeraldGreen else ext.mutedText
                                                )
                                            }

                                        if (isSelected) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { onSelectSchoolForUserPortal(school.schoolId) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = EmeraldGreen,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .testTag("open_selected_school_portal_${school.schoolCode}")
                                                ) {
                                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(17.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = if (isBangla) "স্কুল দেখুন" else "View School",
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                                if (onSwitchToCampusPortal != null) {
                                                    OutlinedButton(
                                                        onClick = { onSelectSchoolForCampusView(school.schoolId) },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .defaultMinSize(minHeight = 48.dp)
                                                            .testTag("open_selected_campus_view_${school.schoolCode}")
                                                    ) {
                                                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (isBangla) "ক্যাম্পাস" else "Campus", maxLines = 1)
                                                    }
                                                }
                                            }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Staff / Admin Login Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isBangla) "অ্যাডমিন / পরিচালক / শিক্ষক প্যানেল লগইন" else "Role Panel Login",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminPanelTier.entries.forEach { tier ->
                                val isSelected = selectedTier == tier
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) DeepNavy else ext.subtleSurface,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) DeepNavy else ext.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedTier = tier
                                            onClearError()
                                        }
                                        .testTag("role_login_tier_${tier.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isSelected) Color.White.copy(alpha = 0.16f) else ext.softBlueCard
                                        ) {
                                            Text(
                                                text = tier.badge,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = if (isBangla) tier.titleBn else tier.titleEn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isBangla) tier.subtitleBn else tier.subtitleEn,
                                            fontSize = 10.sp,
                                            color = if (isSelected) Color.White.copy(alpha = 0.80f) else ext.mutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = userId,
                            onValueChange = {
                                userId = it
                                onClearError()
                            },
                            label = { Text(if (isBangla) "ইউজার আইডি (User ID) *" else "User ID *") },
                            placeholder = {
                                Text(
                                    when (selectedTier) {
                                        AdminPanelTier.MASTER_ADMIN -> if (isBangla) "মাস্টার ইউজার আইডি" else "Master Admin User ID"
                                        AdminPanelTier.PANEL_1_DIRECTOR -> if (isBangla) "স্কুল পরিচালকের ইউজার আইডি" else "School Porichalok User ID"
                                        AdminPanelTier.PANEL_2_TEACHER -> if (isBangla) "শিক্ষকের ইউজার আইডি" else "Teacher Panel User ID"
                                    }
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("role_login_userid_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                onClearError()
                            },
                            label = { Text(if (isBangla) "পাসওয়ার্ড *" else "Password *") },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (isBangla) "পাসওয়ার্ড দেখুন" else "Toggle password visibility"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { onAuthenticate(selectedTier, userId, password) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("role_login_password_input")
                        )

                        if (!uiState.panelAuthError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.softRoseCard,
                                border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("role_login_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ext.roseAccent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = uiState.panelAuthError,
                                        color = ext.roseAccent,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onAuthenticate(selectedTier, userId, password) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("role_login_submit_button")
                        ) {
                            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isBangla) {
                                    "${selectedTier.titleBn}-এ প্রবেশ করুন"
                                } else {
                                    "Sign In to ${selectedTier.titleEn}"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.softBlueCard,
                            border = BorderStroke(1.dp, ext.softBlueBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isBangla) {
                                        "প্রতিটি স্কুলের জন্য আলাদা পরিচালক, ১–২০+ শিক্ষক প্যানেল এবং আলাদা ডেটা ফাইল সংরক্ষিত। এক স্কুলের শিক্ষক বা পরিচালক অন্য কোনো স্কুলের তথ্য দেখতে পারবে না।"
                                    } else {
                                        "Every school has its own Porichalok, 1–20+ Teacher Panels, and separate data file. Porichaloks & Teachers have zero access to other schools."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiSchoolTopAppBar(
    uiState: MultiSchoolUiState,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAdminPanels: () -> Unit,
    onSwitchToCampusPortal: (() -> Unit)?,
    onLockApp: () -> Unit,
    onSignOut: () -> Unit
) {
    val user = uiState.currentUser
    val isBangla = uiState.isBangla
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = DeepNavy,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        ),
        navigationIcon = {
            if (onSwitchToCampusPortal != null) {
                IconButton(
                    onClick = onSwitchToCampusPortal,
                    modifier = Modifier.testTag("switch_to_campus_portal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Campus View",
                        tint = Color.White
                    )
                }
            }
        },
        title = {
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (user != null) {
                    val activeRole = uiState.role
                    val roleLabel = if (isBangla) activeRole.labelBn else activeRole.labelEn
                    val scopeLabel = if (activeRole == AppRole.MASTER_ADMIN) {
                        if (isBangla) "সকল স্কুল (${uiState.schools.size})" else "ALL SCHOOLS (${uiState.schools.size})"
                    } else {
                        uiState.activeSchool?.schoolName?.ifBlank { user.schoolName } ?: user.schoolName
                    }
                    Text(
                        text = "$roleLabel • $scopeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            IconButton(
                onClick = onOpenAdminPanels,
                modifier = Modifier.testTag("open_admin_panels_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "3-Tier Admin Panels"
                )
            }
            IconButton(
                onClick = onLockApp,
                modifier = Modifier.testTag("lock_app_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Lock App"
                )
            }
            TextButton(
                onClick = onToggleLanguage,
                modifier = Modifier.testTag("toggle_language_button")
            ) {
                Text(
                    text = if (isBangla) "EN" else "বাং",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle theme"
                )
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Sign out"
                )
            }
        }
    )
}

@Composable
private fun MasterAdminSchoolSelectorHeader(
    schools: List<SchoolRecord>,
    selectedSchoolId: String,
    activeSchool: SchoolRecord?,
    isBangla: Boolean,
    onSelectSchool: (String) -> Unit,
    onAddSchool: () -> Unit,
    onToggleActive: (SchoolRecord) -> Unit,
    onAssignPorichalok: () -> Unit,
    onDeleteSchool: (SchoolRecord) -> Unit
) {
    val ext = LocalPortalColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBangla) "সকল স্কুল নিয়ন্ত্রণ (${schools.size})" else "All Schools Control (${schools.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (activeSchool != null) {
                        OutlinedButton(
                            onClick = onAssignPorichalok,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("assign_porichalok_button")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBangla) "পরিচালক" else "Porichalok")
                        }
                    }
                    Button(
                        onClick = onAddSchool,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        modifier = Modifier.testTag("add_school_button")
                    ) {
                        Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBangla) "নতুন স্কুল" else "Add School", color = Color.White)
                    }
                }
            }

            if (schools.isNotEmpty()) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    schools.forEach { school ->
                        val isSelected = school.schoolId == selectedSchoolId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) ext.navyAction else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSelected) ext.navyAction else ext.cardBorder),
                            modifier = Modifier
                                .clickable { onSelectSchool(school.schoolId) }
                                .testTag("school_chip_${school.schoolCode}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SchoolLogoImage(
                                    logoUri = school.logoUri,
                                    schoolId = school.schoolId,
                                    contentDescription = "${school.schoolName} logo",
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) Color.White else ext.cardBorder,
                                            shape = CircleShape
                                        )
                                )
                                Column {
                                    Text(
                                        text = school.schoolName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Code: ${school.schoolCode} • ${if (school.isActive) "Active" else "Paused"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else ext.mutedText
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeSchool != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeSchool.directorUserId.isNotBlank()) {
                                    "Porichalok: ${activeSchool.directorName} (ID: ${activeSchool.directorUserId})"
                                } else {
                                    if (isBangla) "এখনো কোনো পরিচালক নির্ধারিত হয়নি" else "No Porichalok assigned yet"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "File: ${activeSchool.dataFileName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onToggleActive(activeSchool) }) {
                                Text(if (activeSchool.isActive) "Pause" else "Activate")
                            }
                            if (schools.size > 1) {
                                IconButton(
                                    onClick = { onDeleteSchool(activeSchool) },
                                    modifier = Modifier.testTag("delete_school_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete School",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedSchoolBanner(
    school: SchoolRecord,
    role: AppRole,
    isBangla: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SchoolLogoImage(
                logoUri = school.logoUri,
                schoolId = school.schoolId,
                contentDescription = "${school.schoolName} logo",
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, EmeraldGreen, CircleShape)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = school.schoolName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "EIIN / Code: ${school.schoolCode} • ${school.address}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = if (isBangla) {
                        "আলাদা ফাইল: ${school.dataFileName} • শুধু এই স্কুলে সীমাবদ্ধ"
                    } else {
                        "Separate File: ${school.dataFileName} • Locked to This School Only"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
            AssistChip(
                onClick = {},
                label = { Text(if (isBangla) role.labelBn else role.labelEn) }
            )
        }
    }
}

@Composable
private fun UserSelectedSchoolBanner(
    school: SchoolRecord,
    totalSchools: Int,
    isBangla: Boolean,
    onChangeSchool: () -> Unit,
    onOpenCampusView: (() -> Unit)?
) {
    val ext = LocalPortalColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(16.dp),
        color = ext.softBlueCard,
        border = BorderStroke(1.dp, ext.softBlueBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SchoolLogoImage(
                    logoUri = school.logoUri,
                    schoolId = school.schoolId,
                    contentDescription = "${school.schoolName} logo",
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, EmeraldGreen, CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = school.schoolName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "EIIN / Code: ${school.schoolCode} • ${school.address}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onChangeSchool,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("user_change_school_button")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBangla) "স্কুল বদলান ($totalSchools)" else "Change School ($totalSchools)",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (onOpenCampusView != null) {
                    OutlinedButton(
                        onClick = onOpenCampusView,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("user_banner_campus_view_button")
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBangla) "ক্যাম্পাস ভিউ" else "Campus View", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun PublicSchoolPickerDialog(
    schools: List<SchoolRecord>,
    selectedSchoolId: String,
    isBangla: Boolean,
    onSelectSchool: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalPortalColors.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(schools, query) {
        val q = query.trim()
        if (q.isEmpty()) schools
        else schools.filter { matchesSchoolSearch(it, q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isBangla) "স্কুল নির্বাচন করুন (${schools.size})" else "Select School (${schools.size})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(if (isBangla) "নাম বা EIIN দিয়ে খুঁজুন" else "Search name or EIIN") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("picker_school_search_input")
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = if (isBangla) "কোনো সক্রিয় স্কুল পাওয়া যায়নি।" else "No active schools found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filtered.forEach { school ->
                            val isSelected = school.schoolId == selectedSchoolId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) ext.emeraldTint else ext.subtleSurface,
                                border = BorderStroke(1.dp, if (isSelected) EmeraldGreen else ext.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectSchool(school.schoolId) }
                                    .testTag("picker_school_option_${school.schoolCode}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SchoolLogoImage(
                                        logoUri = school.logoUri,
                                        schoolId = school.schoolId,
                                        contentDescription = "${school.schoolName} logo",
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isSelected) EmeraldGreen else ext.cardBorder,
                                                shape = CircleShape
                                            )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = school.schoolName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "EIIN: ${school.schoolCode} • ${school.address}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = EmeraldGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বন্ধ করুন" else "Close")
            }
        }
    )
}

@Composable
private fun SmsPermissionBanner(
    isBangla: Boolean,
    onRequestPermission: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    text = if (isBangla) {
                        "অটোমেটিক প্যারেন্ট SIM SMS চালু করতে অনুমতি দিন"
                    } else {
                        "Enable SIM SMS permission for automatic parent attendance alerts"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.testTag("enable_sim_sms_button")
            ) {
                Text(if (isBangla) "চালু করুন" else "Enable SMS")
            }
        }
    }
}

@Composable
private fun SchoolOverviewAndExportPane(
    uiState: MultiSchoolUiState,
    school: SchoolRecord,
    isBangla: Boolean,
    onChangeBanner: () -> Unit,
    onChangeLogo: () -> Unit,
    onOpenScanner: () -> Unit,
    onManageTeachers: () -> Unit,
    onOpenAcademicTab: () -> Unit,
    onOpenPortalService: (ServiceAction) -> Unit,
    onSwitchToCampusPortal: (() -> Unit)?,
    onSelectSchoolFile: (String) -> Unit,
    onExportTargetFile: (AppBuildTarget) -> Unit,
    onExportTargetGradleConfig: (AppBuildTarget) -> Unit,
    onPinTargetIcon: (AppBuildTarget) -> Unit,
    onExportJson: (chooseLocation: Boolean) -> Unit,
    onExportCsv: (chooseLocation: Boolean) -> Unit
) {
    val ext = LocalPortalColors.current
    val todayDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayAttendance = remember(uiState.attendanceRecords, todayDate) {
        uiState.attendanceRecords.filter { it.date == todayDate }
    }
    val smsSentCount = remember(todayAttendance) { todayAttendance.count { it.smsSent } }
    val activeTeachersCount = remember(uiState.teachers) { uiState.teachers.count { it.isActive } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dedicated Per-School Campus Banner & School Logo Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                    ) {
                        SchoolBannerImage(
                            bannerUri = school.bannerUri,
                            schoolId = school.schoolId,
                            contentDescription = "${school.schoolName} campus banner",
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0x330A192F),
                                            Color(0xCC0A192F)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SchoolLogoImage(
                                logoUri = school.logoUri,
                                schoolId = school.schoolId,
                                contentDescription = "${school.schoolName} logo",
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, Color.White, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = school.schoolName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "EIIN: ${school.schoolCode} • ${school.address}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (uiState.isMasterAdmin || uiState.isPorichalok) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onChangeBanner,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("overview_change_banner_button")
                            ) {
                                Icon(Icons.Rounded.Panorama, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBangla) "ব্যানার বদলান" else "Edit Banner", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onChangeLogo,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("overview_change_logo_button")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBangla) "লোগো বদলান" else "Edit Logo", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        if (uiState.isGeneralUser) {
            val bundle = uiState.activeWorkspace?.academicBundle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = if (isBangla) "শিক্ষার্থী" else "Students",
                        value = bundle?.statStudents?.ifBlank { "${bundle.portalStudents.size}" } ?: "0",
                        icon = Icons.Rounded.Groups,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = if (isBangla) "শিক্ষকমণ্ডলী" else "Faculty",
                        value = activeTeachersCount.toString(),
                        icon = Icons.Rounded.Badge,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = if (isBangla) "প্রকাশিত রুটিন" else "Exam Routines",
                        value = (bundle?.examRoutines?.size ?: 0).toString(),
                        icon = Icons.Rounded.EventNote,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = if (isBangla) "নোটিশ বোর্ড" else "Notices",
                        value = uiState.notices.size.toString(),
                        icon = Icons.Rounded.Campaign,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = if (isBangla) "শিক্ষার্থী" else "Students",
                        value = uiState.students.size.toString(),
                        icon = Icons.Rounded.Groups,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = if (isBangla) "শিক্ষক প্যানেল" else "Teacher Panels",
                        value = activeTeachersCount.toString(),
                        icon = Icons.Rounded.Badge,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = if (isBangla) "আজকের উপস্থিতি" else "Present Today",
                        value = todayAttendance.size.toString(),
                        icon = Icons.Rounded.HowToReg,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = if (isBangla) "SIM SMS পাঠানো" else "SIM SMS Sent",
                        value = smsSentCount.toString(),
                        icon = Icons.Rounded.MarkEmailRead,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // School Academic & Portal Shortcuts (strictly scoped to active school)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBangla) "এই স্কুলের একাডেমিক ও ক্যাম্পাস অপশন" else "School Academic & Campus Services",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBangla) {
                                    "${school.schoolName}-এর ভর্তি, প্রবেশপত্র, ফলাফল, রুটিন ও ফি আলাদা ফাইলে সংরক্ষিত"
                                } else {
                                    "Admission, Admit Card, Results, Routine & Fees saved strictly inside ${school.schoolName}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                        if (onSwitchToCampusPortal != null) {
                            TextButton(
                                onClick = onSwitchToCampusPortal,
                                modifier = Modifier.testTag("overview_campus_view_button")
                            ) {
                                Text(if (isBangla) "ক্যাম্পাস ভিউ" else "Campus View", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenAcademicTab,
                            modifier = Modifier.testTag("overview_open_academic_button")
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBangla) "সম্পূর্ণ একাডেমিক" else "Academic Portal")
                        }
                        OutlinedButton(
                            onClick = { onOpenPortalService(ServiceAction.ONLINE_ADMISSION) },
                            modifier = Modifier.testTag("overview_admission_button")
                        ) {
                            Text(if (isBangla) "ভর্তি আবেদন" else "Admission")
                        }
                        OutlinedButton(
                            onClick = { onOpenPortalService(ServiceAction.ADMIT_CARD) },
                            modifier = Modifier.testTag("overview_admit_card_button")
                        ) {
                            Text(if (isBangla) "প্রবেশপত্র" else "Admit Card")
                        }
                        OutlinedButton(
                            onClick = { onOpenPortalService(ServiceAction.RESULT_SEARCH) },
                            modifier = Modifier.testTag("overview_result_button")
                        ) {
                            Text(if (isBangla) "ফলাফল" else "Results")
                        }
                        OutlinedButton(
                            onClick = { onOpenPortalService(ServiceAction.FEES_PAYMENT) },
                            modifier = Modifier.testTag("overview_fees_button")
                        ) {
                            Text(if (isBangla) "ফি ও পেমেন্ট" else "Fees & Pay")
                        }
                    }
                }
            }
        }

        if (uiState.isMasterAdmin || uiState.isPorichalok || uiState.isTeacherAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepNavy)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBangla) "আইডি কার্ড স্ক্যান ও অটো SMS" else "Camera ID Scan & Auto SIM SMS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isBangla) {
                                    "স্ক্যান করার সাথে সাথে হাজিরা সংরক্ষণ ও অভিভাবককে SMS যাবে"
                                } else {
                                    "Scan QR/Barcode ID to log attendance & auto-send SIM SMS"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = onOpenScanner,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("overview_open_scanner_button")
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBangla) "স্ক্যান" else "Scan", color = Color.White)
                        }
                    }
                }
            }
        }

        if (uiState.isMasterAdmin || uiState.isPorichalok) {
            item {
                OutlinedCard(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBangla) "১–২০+ শিক্ষক প্যানেল পরিচালনা" else "1–20+ Teacher Panels Under Porichalok",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBangla) {
                                    "${school.schoolName}-এ বর্তমানে ${uiState.teachers.size}টি শিক্ষক প্যানেল আছে। প্রতিটি শিক্ষকের জন্য আলাদা ইউজার আইডি ও পাসওয়ার্ড দিন।"
                                } else {
                                    "${uiState.teachers.size} teacher panel(s) registered in ${school.schoolName}. Create dedicated teacher login IDs locked to this school."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onManageTeachers,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            modifier = Modifier.testTag("overview_manage_teachers_button")
                        ) {
                            Text(if (isBangla) "শিক্ষক প্যানেল" else "Teachers", color = Color.White)
                        }
                    }
                }
            }

            // Isolated Multi-App Files & Standalone APK Targets Card
            item {
                IsolatedSchoolFilesCard(
                    targets = uiState.apkTargets,
                    activeSchoolId = school.schoolId,
                    isMasterAdmin = uiState.isMasterAdmin,
                    canExportRawFiles = uiState.isMasterAdmin || uiState.isPorichalok,
                    canExportGradleConfig = uiState.isMasterAdmin || uiState.isPorichalok || uiState.isTeacherAdmin,
                    isBangla = isBangla,
                    onSelectSchool = onSelectSchoolFile,
                    onExportTargetFile = onExportTargetFile,
                    onExportTargetGradleConfig = onExportTargetGradleConfig,
                    onPinTargetIcon = onPinTargetIcon
                )
            }

            // Export Utility
            item {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, tint = EmeraldGreen)
                            Text(
                                text = if (isBangla) "স্কুল-ভিত্তিক আলাদা ডেটা এক্সপোর্ট" else "Isolated Per-School Data Export",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isBangla) {
                                "শুধুমাত্র ${school.schoolName}-এর শিক্ষার্থী ও হাজিরার আলাদা JSON এবং CSV ফাইল এক্সপোর্ট করুন (অন্য স্কুলের কোনো তথ্য মিশবে না)।"
                            } else {
                                "Exports ONLY ${school.schoolName}'s teachers, students & attendance into dedicated JSON or CSV files with zero cross-school mixing."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onExportJson(false) },
                                modifier = Modifier.weight(1f).testTag("export_school_json_button")
                            ) {
                                Text("Export JSON")
                            }
                            Button(
                                onClick = { onExportCsv(false) },
                                modifier = Modifier.weight(1f).testTag("export_school_csv_button")
                            ) {
                                Text("Export CSV")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onExportJson(true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save JSON As...")
                            }
                            OutlinedButton(
                                onClick = { onExportCsv(true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save CSV As...")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedSchoolFilesCard(
    targets: List<AppBuildTarget>,
    activeSchoolId: String,
    isMasterAdmin: Boolean,
    canExportRawFiles: Boolean,
    canExportGradleConfig: Boolean,
    isBangla: Boolean,
    onSelectSchool: (String) -> Unit,
    onExportTargetFile: (AppBuildTarget) -> Unit,
    onExportTargetGradleConfig: (AppBuildTarget) -> Unit,
    onPinTargetIcon: (AppBuildTarget) -> Unit
) {
    val ext = LocalPortalColors.current
    Card(shape = RoundedCornerShape(18.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.FolderCopy, contentDescription = null, tint = EmeraldGreen)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBangla) {
                            if (isMasterAdmin) {
                                "প্রতিটি ফাইলের আলাদা অ্যাপ ও APK টার্গেট (${targets.size})"
                            } else {
                                "নির্ধারিত স্কুলের আলাদা ফাইল ও অ্যাপ টার্গেট"
                            }
                        } else {
                            if (isMasterAdmin) {
                                "Separate Files & APK Targets (${targets.size} Files • ${targets.size} APKs)"
                            } else {
                                "Dedicated School File & App Target"
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isBangla) {
                            "Miraj Multiple Apps সহ প্রতিটি স্কুলের আলাদা JSON ফাইল, APK বিল্ড কনফিগ এবং হোম স্ক্রিন অ্যাপ শর্টকাট"
                        } else {
                            "1-to-1 isolated data file + standalone APK Gradle target for Miraj Hub and each school; grows automatically when schools are added"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isBangla) {
                            "এই অ্যাপের মূল APK/AAB ফাইলের জন্য AI Studio সেটিংস মেনু থেকে Export/Build APK ব্যবহার করুন। প্রতিটি স্কুলের আলাদা ডেটা ফাইল ও APK বিল্ড কনফিগ এখান থেকে এক্সপোর্ট করা যাবে এবং 'অ্যাপ আইকন পিন' দিয়ে ওই স্কুলের নিজস্ব লোগোসহ শর্টকাট হোম স্ক্রিনে রাখা যাবে।"
                        } else {
                            "Download the main Miraj Multiple Apps APK/AAB from the AI Studio settings menu. Use 'APK Config' here to export each school's standalone Android Studio Gradle build spec, or tap 'Pin App Icon' to add each school's own logo to the Home Screen."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            targets.forEach { target ->
                val isHub = target.kind == AppBuildTargetKind.PLATFORM_HUB
                val isSelected = !isHub && target.schoolId == activeSchoolId
                val sizeLabel = if (target.sizeBytes >= 1024L) {
                    "${(target.sizeBytes / 1024.0).let { String.format(Locale.US, "%.1f", it) }} KB"
                } else {
                    "${target.sizeBytes} B"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isHub -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        isSelected -> ext.emeraldTint
                        else -> ext.subtleSurface
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = when {
                            isHub -> MaterialTheme.colorScheme.primary
                            isSelected -> EmeraldGreen
                            else -> ext.cardBorder
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (isMasterAdmin && !isHub) {
                                Modifier.clickable { onSelectSchool(target.schoolId) }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("app_target_row_${target.targetId}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isHub) {
                                    SchoolLogoImage(
                                        logoUri = target.logoUri.ifBlank { SchoolVisualResources.URI_MIRAJ_HUB_LOGO },
                                        contentDescription = target.displayName,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    )
                                } else {
                                    SchoolLogoImage(
                                        logoUri = target.logoUri,
                                        schoolId = target.schoolId,
                                        contentDescription = "${target.displayName} logo",
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, EmeraldGreen, CircleShape)
                                    )
                                }
                                Text(
                                    text = target.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = sizeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isHub) MaterialTheme.colorScheme.primary else EmeraldGreen
                            )
                        }

                        Text(
                            text = "File: ${target.dataFileName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "APK Target: ${target.apkFileName}  •  ${target.supportedClassesLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText
                        )
                        Text(
                            text = "Package ID: ${target.applicationId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isHub && (isMasterAdmin || canExportRawFiles)) {
                            Text(
                                text = "Porichalok: ${target.directorUserId.ifBlank { "Unassigned" }} • Teachers: ${target.teacherCount} • Students: ${target.studentCount} • Attendance: ${target.attendanceCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canExportRawFiles && (!isHub || isMasterAdmin)) {
                                OutlinedButton(
                                    onClick = { onExportTargetFile(target) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("export_target_file_${target.targetId}")
                                ) {
                                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBangla) "ফাইল" else "Export File", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (canExportGradleConfig && (!isHub || isMasterAdmin)) {
                                OutlinedButton(
                                    onClick = { onExportTargetGradleConfig(target) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("export_target_apk_cfg_${target.targetId}")
                                ) {
                                    Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBangla) "APK কনফিগ" else "APK Config", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (!isHub || isMasterAdmin) {
                                FilledTonalButton(
                                    onClick = { onPinTargetIcon(target) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("pin_target_icon_${target.targetId}")
                                ) {
                                    Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBangla) "অ্যাপ আইকন পিন" else "Pin App Icon", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(28.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SchoolTeachersPane(
    schoolName: String,
    teachers: List<SchoolTeacherRecord>,
    canManage: Boolean,
    isBangla: Boolean,
    onAddTeacher: () -> Unit,
    onEditTeacher: (SchoolTeacherRecord) -> Unit,
    onToggleActive: (SchoolTeacherRecord) -> Unit,
    onDeleteTeacher: (SchoolTeacherRecord) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(teachers, search) {
        val q = search.trim()
        if (q.isEmpty()) teachers
        else teachers.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.userId.contains(q, ignoreCase = true) ||
                it.subject.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(if (isBangla) "শিক্ষক প্যানেল খুঁজুন (${teachers.size})" else "Search Teacher Panels (${teachers.size})") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (canManage) {
                Button(
                    onClick = onAddTeacher,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("add_teacher_admin_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBangla) "যোগ করুন" else "Add", color = Color.White)
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = if (isBangla) {
                    "$schoolName • পরিচালকের অধীনে ১–২০+ শিক্ষক প্যানেল (${teachers.size}টি সক্রিয়/সংরক্ষিত)"
                } else {
                    "$schoolName • 1–20+ Teacher Panels under Porichalok (${teachers.size} registered)"
                },
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyListStateCard(
                        icon = Icons.Rounded.Badge,
                        text = if (isBangla) "এখনো কোনো শিক্ষক প্যানেল যোগ করা হয়নি। ১–২০+ শিক্ষক প্যানেল তৈরি করতে Add চাপুন।" else "No Teacher Panels added yet. Tap Add to create 1–20+ teacher logins for this school."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { teacher ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = DeepNavy
                                        ) {
                                            Text(
                                                text = "Panel #${teacher.panelNumber.coerceAtLeast(1)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = teacher.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Login ID: ${teacher.userId}${if (teacher.phone.isNotBlank()) " • ${teacher.phone}" else ""}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (canManage) {
                                    Switch(
                                        checked = teacher.isActive,
                                        onCheckedChange = { onToggleActive(teacher) },
                                        modifier = Modifier.testTag("toggle_teacher_${teacher.id}")
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (teacher.subject.isNotBlank()) {
                                    AssistChip(onClick = {}, label = { Text(teacher.subject) })
                                }
                                if (teacher.qualification.isNotBlank()) {
                                    AssistChip(onClick = {}, label = { Text(teacher.qualification) })
                                }
                                AssistChip(
                                    onClick = {},
                                    label = {
                                        Text(if (teacher.isActive) "Active Panel" else "Paused")
                                    }
                                )
                            }
                            if (canManage) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { onEditTeacher(teacher) }) {
                                        Text(if (isBangla) "সম্পাদনা" else "Edit")
                                    }
                                    TextButton(
                                        onClick = { onDeleteTeacher(teacher) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text(if (isBangla) "মুছুন" else "Remove")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolStudentsPane(
    students: List<SchoolStudentRecord>,
    canAddEdit: Boolean,
    canDelete: Boolean,
    isBangla: Boolean,
    onAddStudent: () -> Unit,
    onEditStudent: (SchoolStudentRecord) -> Unit,
    onDeleteStudent: (SchoolStudentRecord) -> Unit,
    onShowQrCard: (SchoolStudentRecord) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(students, search) {
        val q = search.trim()
        if (q.isEmpty()) students
        else students.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.roll.contains(q, ignoreCase = true) ||
                it.idCardCode.contains(q, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(if (isBangla) "শিক্ষার্থী খুঁজুন (${students.size})" else "Search Students (${students.size})") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (canAddEdit) {
                Button(
                    onClick = onAddStudent,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("add_student_button")
                ) {
                    Icon(Icons.Rounded.PersonAddAlt1, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBangla) "নতুন" else "Add", color = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyListStateCard(
                        icon = Icons.Rounded.Groups,
                        text = if (isBangla) "এই স্কুলে এখনো শিক্ষার্থী যোগ করা হয়নি।" else "No students registered in this school yet."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { student ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${student.className} (${student.section}) • Roll: ${student.roll}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                IconButton(
                                    onClick = { onShowQrCard(student) },
                                    modifier = Modifier.testTag("student_qr_${student.roll}")
                                ) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = "Show QR ID Card")
                                }
                            }
                            Text(
                                text = "ID Card: ${student.idCardCode} • Parent SMS: ${student.parentPhone}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (canAddEdit || canDelete) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (canAddEdit) {
                                        TextButton(onClick = { onEditStudent(student) }) {
                                            Text(if (isBangla) "সম্পাদনা" else "Edit")
                                        }
                                    }
                                    if (canDelete) {
                                        TextButton(
                                            onClick = { onDeleteStudent(student) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Text(if (isBangla) "মুছুন" else "Delete")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolScannerAndAttendancePane(
    school: SchoolRecord,
    attendanceRecords: List<SchoolAttendanceRecord>,
    isBangla: Boolean,
    hasSmsPermission: Boolean,
    onOpenScanner: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onRetrySms: (SchoolAttendanceRecord) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DeepNavy)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isBangla) "ক্যামেরা স্টুডেন্ট আইডি কার্ড স্ক্যানার" else "Camera ID Card Scanner & Auto Parent SMS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isBangla) {
                            "${school.schoolName}-এর শিক্ষার্থীর QR বা বারকোড আইডি কার্ড স্ক্যান করলেই হাজিরা ও SIM SMS পাঠানো হবে।"
                        } else {
                            "Scan any ${school.schoolName} student's QR or Barcode ID card to mark attendance and auto-dispatch a SIM SMS to their guardian."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenScanner,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("launch_id_scanner_button")
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBangla) "ক্যামেরা স্ক্যানার খুলুন" else "Open Camera Scanner", color = Color.White)
                        }
                        if (!hasSmsPermission) {
                            OutlinedButton(
                                onClick = onRequestSmsPermission,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                            ) {
                                Text(if (isBangla) "SMS অনুমতি" else "Allow SIM SMS")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (isBangla) "উপস্থিতি ও SIM SMS লগ (${attendanceRecords.size})" else "Attendance & SIM SMS Logs (${attendanceRecords.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (attendanceRecords.isEmpty()) {
            item {
                EmptyListStateCard(
                    icon = Icons.Rounded.FactCheck,
                    text = if (isBangla) "এখনো কোনো উপস্থিতি স্ক্যান করা হয়নি।" else "No attendance records scanned yet."
                )
            }
        } else {
            items(attendanceRecords, key = { it.id }) { rec ->
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${rec.className} • Roll: ${rec.roll} • ${rec.date} ${rec.time}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            AssistChip(
                                onClick = {},
                                label = { Text(if (rec.smsSent) "SMS Sent" else "SMS Pending") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (rec.smsSent) Icons.Rounded.MarkEmailRead else Icons.Rounded.ScheduleSend,
                                        contentDescription = null,
                                        tint = if (rec.smsSent) EmeraldGreen else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        Text(
                            text = "${rec.status} • Parent: ${rec.parentPhone} • ${rec.smsStatusNote}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (!rec.smsSent && rec.parentPhone.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onRetrySms(rec) }) {
                                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBangla) "আবার SIM SMS পাঠান" else "Retry SIM SMS")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolNoticesPane(
    notices: List<SchoolNoticeRecord>,
    canManage: Boolean,
    canDelete: Boolean,
    isBangla: Boolean,
    onAddNotice: () -> Unit,
    onDeleteNotice: (SchoolNoticeRecord) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (canManage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onAddNotice,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    modifier = Modifier.testTag("add_notice_button")
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBangla) "নতুন নোটিশ প্রকাশ" else "Publish Notice", color = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notices.isEmpty()) {
                item {
                    EmptyListStateCard(
                        icon = Icons.Rounded.Campaign,
                        text = if (isBangla) "এই স্কুলের কোনো নোটিশ নেই।" else "No notices published for this school yet."
                    )
                }
            } else {
                items(notices, key = { it.id }) { notice ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                AssistChip(onClick = {}, label = { Text(if (notice.urgent) "Urgent" else notice.category) })
                            }
                            Text(notice.body, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(notice.dateLabel, style = MaterialTheme.typography.labelSmall)
                                if (canDelete) {
                                    TextButton(
                                        onClick = { onDeleteNotice(notice) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text(if (isBangla) "মুছুন" else "Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyListStateCard(icon: ImageVector, text: String) {
    OutlinedCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp), tint = EmeraldGreen)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EmptyPlatformSchoolsCard(
    isBangla: Boolean,
    onAddSchool: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.DomainAdd, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(48.dp))
                Text(
                    text = if (isBangla) "প্রথম স্কুল যোগ করুন" else "Create Your First School",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBangla) {
                        "মাস্টার অ্যাডমিন হিসেবে একটি অ্যাপের মধ্যেই একাধিক আলাদা স্কুল তৈরি করুন এবং প্রতিটি স্কুলের জন্য আলাদা পরিচালক নিয়োগ দিন।"
                    } else {
                        "As Master Admin, dynamically create multiple isolated schools inside this single app and assign a dedicated Porichalok to each."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onAddSchool,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    modifier = Modifier.testTag("empty_add_school_button")
                ) {
                    Text(if (isBangla) "স্কুল তৈরি করুন" else "Add School", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun AccountDeactivatedScreen(
    userName: String,
    email: String,
    schoolName: String,
    isBangla: Boolean,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(DeepNavy, MaterialTheme.colorScheme.background))
            )
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                Text(
                    text = if (isBangla) "অ্যাকাউন্ট নিষ্ক্রিয় করা হয়েছে" else "Account Deactivated",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$userName ($email)${if (schoolName.isNotBlank()) " — $schoolName" else ""} has been deactivated by your School Administrator.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = onSignOut) {
                    Text(if (isBangla) "সাইন আউট" else "Sign Out")
                }
            }
        }
    }
}
