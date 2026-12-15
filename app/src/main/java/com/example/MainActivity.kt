package com.example

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MultiSchoolFileStore
import com.example.data.MultiSchoolRepository
import com.example.data.PasswordHasher
import com.example.model.APP_VERSION
import com.example.model.ActiveModal
import com.example.model.AdmitCardItem
import com.example.model.BottomTab
import com.example.model.ExamRoutineItem
import com.example.model.FeePaymentReceipt
import com.example.model.PortalPreviewRecord
import com.example.model.SchoolProfileConfig
import com.example.model.StudentDirectoryItem
import com.example.model.StudentResultItem
import com.example.model.SyllabusItem
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.SchoolPortalTheme
import com.example.util.PdfDocumentManager
import com.example.util.SchoolAppLauncherManager
import com.example.viewmodel.MultiSchoolViewModel
import com.example.viewmodel.PortalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var launchedSchoolIdState by mutableStateOf("")
    private var launchedSingleSchoolLockState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseLaunchExtras(intent)
        setContent {
            AppNavigation(
                launchedSchoolId = launchedSchoolIdState,
                launchedSingleSchoolLock = launchedSingleSchoolLockState
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseLaunchExtras(intent)
    }

    private fun parseLaunchExtras(intent: Intent?) {
        launchedSchoolIdState = intent?.getStringExtra(SchoolAppLauncherManager.EXTRA_LAUNCH_SCHOOL_ID).orEmpty()
        launchedSingleSchoolLockState = intent?.getBooleanExtra(SchoolAppLauncherManager.EXTRA_SINGLE_SCHOOL_LOCK, false) ?: false
    }
}

@Composable
fun AppNavigation(
    launchedSchoolId: String = "",
    launchedSingleSchoolLock: Boolean = false
) {
    var isAppUnlocked by rememberSaveable { mutableStateOf(false) }
    var lockScreenBangla by rememberSaveable { mutableStateOf(false) }
    var lockErrorMessage by remember { mutableStateOf<String?>(null) }
    var showMultiSchoolWorkspace by rememberSaveable { mutableStateOf(true) }
    var showCampusSchoolPicker by rememberSaveable { mutableStateOf(false) }

    if (!isAppUnlocked) {
        SchoolPortalTheme(darkTheme = false, isBangla = lockScreenBangla) {
            AppMasterLockScreen(
                isBangla = lockScreenBangla,
                errorMessage = lockErrorMessage,
                onToggleLanguage = { lockScreenBangla = !lockScreenBangla },
                onUnlock = { passcode ->
                    val clean = passcode.trim()
                    if (clean.isEmpty()) {
                        lockErrorMessage = if (lockScreenBangla) {
                            "অ্যাপ আনলক করতে ১০ সংখ্যার পাসওয়ার্ড দিন"
                        } else {
                            "Enter the 10-digit App Master Password to unlock"
                        }
                    } else if (PasswordHasher.verifyAppMasterPassword(clean)) {
                        lockErrorMessage = null
                        isAppUnlocked = true
                    } else {
                        lockErrorMessage = if (lockScreenBangla) {
                            "ভুল অ্যাপ পাসওয়ার্ড। অনুগ্রহ করে সঠিক ১০ সংখ্যার পাসওয়ার্ড দিন।"
                        } else {
                            "Incorrect App Master Password. Please try again."
                        }
                    }
                },
                onClearError = { lockErrorMessage = null },
                schoolConfig = SchoolProfileConfig(
                    schoolFullNameBn = "miraj cse multiple apps project",
                    schoolFullNameEn = "miraj cse multiple apps project",
                    customLogoUri = com.example.util.SchoolVisualResources.URI_MIRAJ_HUB_LOGO
                )
            )
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val activeFirebaseUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val activeUid = activeFirebaseUser?.uid
    if (activeUid.isNullOrBlank()) {
        SchoolPortalTheme(darkTheme = false, isBangla = lockScreenBangla) {
            GoogleAuthGateScreen(
                onAuthSuccess = {},
                onLockApp = {
                    lockErrorMessage = null
                    isAppUnlocked = false
                },
                onBackToApp = null,
                schoolConfig = SchoolProfileConfig(
                    schoolFullNameBn = "miraj cse multiple apps project",
                    schoolFullNameEn = "miraj cse multiple apps project",
                    customLogoUri = com.example.util.SchoolVisualResources.URI_MIRAJ_HUB_LOGO
                )
            )
        }
        return
    }

    key(activeUid) {
        val multiSchoolViewModel: MultiSchoolViewModel = viewModel(
            key = "multi_school_vm_$activeUid",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(
                        app.getString(R.string.firestore_database_id)
                    )
                    MultiSchoolViewModel(
                        fileStore = MultiSchoolFileStore(db = db, userId = activeUid),
                        repository = MultiSchoolRepository(db = db),
                        firebaseUser = activeFirebaseUser
                    )
                }
            }
        )
        val portalViewModel: PortalViewModel = viewModel(
            key = "portal_vm_$activeUid",
            factory = viewModelFactory {
                initializer {
                    PortalViewModel(
                        currentGoogleUid = activeUid,
                        currentGoogleEmail = activeFirebaseUser?.email
                    )
                }
            }
        )
        val msState by multiSchoolViewModel.uiState.collectAsStateWithLifecycle()
        val portalUiState by portalViewModel.uiState.collectAsStateWithLifecycle()

        val performGoogleSignOut: () -> Unit = {
            multiSchoolViewModel.pauseCloudSync()
            signOutFromGoogle(
                credentialManager = credentialManager,
                scope = scope,
                onSignOutComplete = {
                    multiSchoolViewModel.signOutRoleSession()
                    portalViewModel.logout()
                }
            )
        }

        LaunchedEffect(activeUid) {
            multiSchoolViewModel.ensureCloudSessionActive()
        }

        LaunchedEffect(launchedSchoolId, launchedSingleSchoolLock) {
            if (launchedSchoolId.isNotBlank()) {
                multiSchoolViewModel.applyLaunchedSchoolIntent(
                    schoolId = launchedSchoolId,
                    singleSchoolLock = launchedSingleSchoolLock
                )
                if (launchedSingleSchoolLock) {
                    showMultiSchoolWorkspace = false
                }
            }
        }

        val activeWorkspace = msState.activeWorkspace
        LaunchedEffect(
            activeWorkspace?.school?.schoolId,
            msState.workspaceVersion,
            msState.currentUser?.userId,
            msState.role
        ) {
            if (activeWorkspace != null) {
                portalViewModel.bindToIsolatedSchool(
                    workspace = activeWorkspace,
                    sessionUser = msState.currentUser,
                    effectiveRole = msState.role,
                    isBangla = msState.isBangla,
                    isDarkTheme = msState.isDarkTheme,
                    onPersist = { schoolId, bundle ->
                        multiSchoolViewModel.persistActiveSchoolAcademicBundle(schoolId, bundle)
                    }
                )
            }
        }

        LaunchedEffect(msState.isBangla, msState.isDarkTheme) {
            portalViewModel.syncExternalPreferences(msState.isBangla, msState.isDarkTheme)
        }

        if (showMultiSchoolWorkspace) {
            SchoolPortalTheme(
                darkTheme = msState.isDarkTheme,
                isBangla = msState.isBangla
            ) {
                MultiSchoolPortalShell(
                    uiState = msState,
                    viewModel = multiSchoolViewModel,
                    portalUiState = portalUiState,
                    portalViewModel = portalViewModel,
                    onLockApp = {
                        lockErrorMessage = null
                        isAppUnlocked = false
                    },
                    onSignOut = {
                        multiSchoolViewModel.signOutRoleSession()
                        portalViewModel.logout()
                    },
                    onSwitchToCampusPortal = {
                        showMultiSchoolWorkspace = false
                    },
                    onGoogleSignOut = performGoogleSignOut
                )
            }
        } else {
            val availableSwitchSchools = if (msState.isMasterAdmin) msState.schools else msState.publicSchools
            val canSwitchCampusSchool = msState.canUserSelectSchool &&
                msState.lockedShortcutSchoolId.isNullOrBlank() &&
                availableSwitchSchools.isNotEmpty()
            SchoolPortalApp(
                viewModel = portalViewModel,
                skipInnerLockGate = true,
                onLockApp = {
                    lockErrorMessage = null
                    isAppUnlocked = false
                },
                onOpenMultiSchoolCloud = {
                    showMultiSchoolWorkspace = true
                },
                canSwitchSchool = canSwitchCampusSchool,
                onOpenSchoolPicker = {
                    showCampusSchoolPicker = true
                },
                onGoogleSignOut = performGoogleSignOut
            )

            if (showCampusSchoolPicker && canSwitchCampusSchool) {
                SchoolPortalTheme(
                    darkTheme = msState.isDarkTheme,
                    isBangla = msState.isBangla
                ) {
                    PublicSchoolPickerDialog(
                        schools = availableSwitchSchools,
                        selectedSchoolId = msState.selectedSchoolId,
                        isBangla = msState.isBangla,
                        onSelectSchool = { chosenId ->
                            if (msState.isMasterAdmin) {
                                multiSchoolViewModel.selectSchoolAsMasterAdmin(chosenId)
                            } else {
                                multiSchoolViewModel.selectSchoolAsPublicUser(
                                    schoolId = chosenId,
                                    enterUserDashboard = msState.currentUser?.role == com.example.model.AppRole.USER
                                )
                            }
                            showCampusSchoolPicker = false
                        },
                        onDismiss = { showCampusSchoolPicker = false }
                    )
                }
            }
        }
    }
}

@Composable
fun SchoolPortalApp(
    viewModel: PortalViewModel = viewModel(),
    skipInnerLockGate: Boolean = false,
    onLockApp: (() -> Unit)? = null,
    onOpenMultiSchoolCloud: (() -> Unit)? = null,
    canSwitchSchool: Boolean = false,
    onOpenSchoolPicker: (() -> Unit)? = null,
    onGoogleSignOut: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }

    fun showToastMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(uiState.cloudErrorMessage) {
        val err = uiState.cloudErrorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                if (uiState.isBangla) "ক্লাউড সিঙ্ক ত্রুটি: $err" else "Cloud sync notice: $err"
            )
        }
    }

    // SAF Save-As PDF launcher (zero storage permissions needed)
    val savePdfAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingPdfBytes
        pendingPdfBytes = null
        if (uri != null && bytes != null) {
            PdfDocumentManager.savePdfToUri(context, uri, bytes).onSuccess {
                showToastMessage(
                    if (uiState.isBangla) "নির্বাচিত স্থানে PDF সেভ হয়েছে!" else "PDF saved to selected location!"
                )
            }.onFailure { err ->
                showToastMessage(err.message ?: "PDF save failed")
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
                folderName = uiState.schoolConfig.downloadFolderName
            ).onSuccess { savedPath ->
                showToastMessage(
                    if (uiState.isBangla) "PDF সংরক্ষিত হয়েছে: $savedPath" else "Saved PDF: $savedPath"
                )
            }.onFailure { err ->
                showToastMessage(err.message ?: "PDF save failed")
            }
        }
    }

    fun handlePdfPrint(jobName: String, bytes: ByteArray) {
        PdfDocumentManager.printPdfBytes(context, jobName, bytes).onFailure { err ->
            showToastMessage(err.message ?: "Print failed")
        }
    }

    fun downloadPortalPreviewPdf(preview: PortalPreviewRecord) {
        val bytes = PdfDocumentManager.generatePortalPreviewPdf(context, preview, uiState.schoolConfig, uiState.principalInfo)
        val safeCategory = preview.category.labelEn.replace(" ", "_")
        val safeClass = preview.className.replace(" ", "_")
        val safeRoll = preview.rollNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        handlePdfDownload("${safeCategory}_${safeClass}_Roll_${safeRoll}.pdf", bytes, chooseLocation = false)
    }

    fun printPortalPreviewPdf(preview: PortalPreviewRecord) {
        val bytes = PdfDocumentManager.generatePortalPreviewPdf(context, preview, uiState.schoolConfig, uiState.principalInfo)
        val safeCategory = preview.category.labelEn.replace(" ", "_")
        val safeClass = preview.className.replace(" ", "_")
        handlePdfPrint("${safeCategory}_${safeClass}_Roll_${preview.rollNumber}", bytes)
    }

    fun downloadBlankAdmissionPdf(selectedClass: String?, selectedGroup: String?) {
        val bytes = PdfDocumentManager.generateBlankAdmissionFormPdf(context, selectedClass, selectedGroup, uiState.schoolConfig, uiState.principalInfo)
        val clsTag = (selectedClass ?: "General").replace(" ", "_")
        handlePdfDownload("Blank_Admission_Form_${clsTag}.pdf", bytes, chooseLocation = false)
    }

    fun printBlankAdmissionPdf(selectedClass: String?, selectedGroup: String?) {
        val bytes = PdfDocumentManager.generateBlankAdmissionFormPdf(context, selectedClass, selectedGroup, uiState.schoolConfig, uiState.principalInfo)
        handlePdfPrint("Blank_Admission_Form", bytes)
    }

    fun downloadFeeReceiptPdf(receipt: FeePaymentReceipt) {
        val bytes = PdfDocumentManager.generateFeeReceiptPdf(context, receipt, uiState.schoolConfig, uiState.principalInfo)
        val safeId = receipt.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
        handlePdfDownload("Fee_Receipt_${safeId}.pdf", bytes, chooseLocation = false)
    }

    fun printFeeReceiptPdf(receipt: FeePaymentReceipt) {
        val bytes = PdfDocumentManager.generateFeeReceiptPdf(context, receipt, uiState.schoolConfig, uiState.principalInfo)
        handlePdfPrint("Fee_Receipt_${receipt.receiptNo}", bytes)
    }

    fun downloadStudentQrIdCardPdf(student: StudentDirectoryItem) {
        val bytes = PdfDocumentManager.generateStudentQrIdCardPdf(context, student, uiState.schoolConfig, uiState.principalInfo)
        val safeId = student.studentId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        handlePdfDownload("QR_ID_Card_${safeId}.pdf", bytes, chooseLocation = false)
    }

    fun printStudentQrIdCardPdf(student: StudentDirectoryItem) {
        val bytes = PdfDocumentManager.generateStudentQrIdCardPdf(context, student, uiState.schoolConfig, uiState.principalInfo)
        handlePdfPrint("QR_ID_Card_${student.studentId}", bytes)
    }

    fun launchDefaultSmsApp(phonesCsv: String, messageBody: String) {
        val cleanPhones = phonesCsv.trim()
        if (cleanPhones.isEmpty()) {
            showToastMessage(if (uiState.isBangla) "কোনো ফোন নম্বর পাওয়া যায়নি" else "No phone numbers available")
            return
        }
        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanPhones")).apply {
            putExtra("sms_body", messageBody)
        }
        try {
            context.startActivity(smsIntent)
        } catch (_: ActivityNotFoundException) {
            showToastMessage(if (uiState.isBangla) "ডিভাইসে SMS অ্যাপ পাওয়া যায়নি" else "Default SMS app unavailable on device")
        }
    }

    // Photo Pickers (Zero-permission Android Photo Picker)
    val principalPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updatePrincipalPhoto(uri)
            showToastMessage(
                if (uiState.isBangla) "পরিচালকের ছবি আপডেট করা হয়েছে" else "Principal photo updated"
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
            viewModel.updateCampusBannerPhoto(uri).onSuccess {
                showToastMessage(
                    if (uiState.isBangla) "ক্যাম্পাস ব্যানার ছবি আপডেট করা হয়েছে" else "Campus banner photo updated"
                )
            }.onFailure { err ->
                showToastMessage(err.message ?: "Admin access required")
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
            viewModel.updateSchoolLogoPhoto(uri).onSuccess {
                showToastMessage(
                    if (uiState.isBangla) "স্কুল লোগো আপডেট করা হয়েছে" else "School logo updated"
                )
            }.onFailure { err ->
                showToastMessage(err.message ?: "Master Admin access required")
            }
        }
    }

    BackHandler(enabled = uiState.selectedTab != BottomTab.HOME) {
        viewModel.selectBottomTab(BottomTab.HOME)
    }

    fun dialPhone(phone: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}"))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showToastMessage(if (uiState.isBangla) "কল ডায়ালার পাওয়া যায়নি" else "Phone dialer unavailable")
        }
    }

    fun openMap(address: String) {
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(address)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://maps.google.com/?q=${Uri.encode(address)}")
            )
            try {
                context.startActivity(webIntent)
            } catch (_: ActivityNotFoundException) {
                showToastMessage(if (uiState.isBangla) "ম্যাপ অ্যাপ পাওয়া যায়নি" else "Maps app unavailable")
            }
        }
    }

    fun sendEmail(email: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
            putExtra(Intent.EXTRA_SUBJECT, "School Portal Inquiry - ${uiState.schoolConfig.schoolFullNameEn}")
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showToastMessage(if (uiState.isBangla) "ইমেইল অ্যাপ পাওয়া যায়নি" else "Email app unavailable")
        }
    }

    fun shareApp() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${uiState.schoolConfig.schoolFullNameEn} Portal")
            putExtra(
                Intent.EXTRA_TEXT,
                if (uiState.isBangla) {
                    "${uiState.schoolConfig.schoolFullNameBn} স্মার্ট পোর্টাল অ্যাপ ($APP_VERSION)"
                } else {
                    "${uiState.schoolConfig.schoolFullNameEn} Smart Portal App ($APP_VERSION)"
                }
            )
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, if (uiState.isBangla) "অ্যাপ শেয়ার করুন" else "Share App"))
        } catch (_: ActivityNotFoundException) {
            showToastMessage(if (uiState.isBangla) "শেয়ার অপশন পাওয়া যায়নি" else "Share unavailable")
        }
    }

    SchoolPortalTheme(
        darkTheme = uiState.isDarkTheme,
        isBangla = uiState.isBangla
    ) {
        Crossfade(
            targetState = skipInnerLockGate || uiState.isAppUnlocked,
            label = "app_master_lock_gate"
        ) { isUnlocked ->
            if (!isUnlocked) {
                AppMasterLockScreen(
                    isBangla = uiState.isBangla,
                    errorMessage = uiState.authErrorMessage,
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onUnlock = { password ->
                        viewModel.unlockApp(password)
                    },
                    onClearError = { viewModel.clearAuthError() },
                    schoolConfig = uiState.schoolConfig
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            PortalNavigationDrawerContent(
                                uiState = uiState,
                                onSelectTab = { viewModel.selectBottomTab(it) },
                                onOpenModal = { viewModel.openModal(it) },
                                onAuthClick = {
                                    viewModel.openModal(if (uiState.isLoggedIn) ActiveModal.ACCOUNT_PANEL else ActiveModal.LOGIN)
                                },
                                onLogout = {
                                    viewModel.logout()
                                    showToastMessage(if (uiState.isBangla) "সফলভাবে লগআউট হয়েছে" else "Logged out successfully")
                                },
                                onLockApp = {
                                    viewModel.lockApp()
                                    onLockApp?.invoke()
                                },
                                onGoogleSignOut = onGoogleSignOut,
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onToggleTheme = { viewModel.toggleTheme() },
                                onShareApp = { shareApp() },
                                onShowMessage = { showToastMessage(it) },
                                onCloseDrawer = { scope.launch { drawerState.close() } },
                                onOpenMultiSchoolCloud = onOpenMultiSchoolCloud,
                                canSwitchSchool = canSwitchSchool,
                                onOpenSchoolPicker = onOpenSchoolPicker
                            )
                        }
                    ) {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            topBar = {
                                PortalTopHeader(
                                    uiState = uiState,
                                    onMenuClick = { scope.launch { drawerState.open() } },
                                    onProfileClick = {
                                        viewModel.openModal(ActiveModal.STUDENT_PROFILE)
                                    },
                                    onSearchClick = { viewModel.openModal(ActiveModal.SEARCH) },
                                    onThemeToggle = { viewModel.toggleTheme() },
                                    onLockToggle = {
                                        viewModel.lockApp()
                                        onLockApp?.invoke()
                                    },
                                    onControlClick = { viewModel.openModal(ActiveModal.CONTROL_PANEL) },
                                    onLanguageToggle = { viewModel.toggleLanguage() },
                                    onNotificationsClick = { viewModel.openModal(ActiveModal.NOTIFICATIONS) },
                                    onAuthClick = {
                                        viewModel.openModal(if (uiState.isLoggedIn) ActiveModal.ACCOUNT_PANEL else ActiveModal.LOGIN)
                                    },
                                    onSelectPortalMode = { mode ->
                                        viewModel.selectPortalMode(mode).onFailure { err ->
                                            showToastMessage(
                                                err.message ?: if (uiState.isBangla) {
                                                    "অ্যাডমিন বা শিক্ষক লগইন প্রয়োজন।"
                                                } else {
                                                    "Admin or Teacher login required."
                                                }
                                            )
                                            viewModel.openModal(ActiveModal.CONTROL_PANEL)
                                        }
                                    },
                                    onOpenMultiSchoolCloud = onOpenMultiSchoolCloud,
                                    canSwitchSchool = canSwitchSchool,
                                    onOpenSchoolPicker = onOpenSchoolPicker
                                )
                            },
                bottomBar = {
                    PortalBottomBar(
                        selectedTab = uiState.selectedTab,
                        isBangla = uiState.isBangla,
                        onSelectTab = { viewModel.selectBottomTab(it) }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(innerPadding)
                ) {
                    Crossfade(
                        targetState = uiState.selectedTab,
                        label = "tab_crossfade"
                    ) { tab ->
                        val scrollState = rememberScrollState()
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when (tab) {
                                BottomTab.HOME -> HomeDashboardContent(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    services = viewModel.essentialServices,
                                    onOpenModal = { viewModel.openModal(it) },
                                    onOpenService = { viewModel.openService(it) },
                                    onSelectTab = { viewModel.selectBottomTab(it) },
                                    onUploadPrincipalPhoto = {
                                        principalPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onOpenMap = { openMap(it) },
                                    onDialPhone = { dialPhone(it) },
                                    onSendEmail = { sendEmail(it) },
                                    onDownloadPortalPdf = { preview -> downloadPortalPreviewPdf(preview) },
                                    onPrintPortalPdf = { preview -> printPortalPreviewPdf(preview) },
                                    onDownloadBlankAdmissionPdf = { cls, grp -> downloadBlankAdmissionPdf(cls, grp) },
                                    onPrintBlankAdmissionPdf = { cls, grp -> printBlankAdmissionPdf(cls, grp) }
                                )

                                BottomTab.ACADEMIC -> AcademicTabScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenModal = { viewModel.openModal(it) },
                                    onDownloadRoutinePdf = { className: String, items: List<ExamRoutineItem>, chooseLoc: Boolean ->
                                        val bytes = PdfDocumentManager.generateExamRoutinePdf(context, className, items, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfDownload("Exam_Routine_${className.replace(" ", "_")}.pdf", bytes, chooseLoc)
                                    },
                                    onPrintRoutinePdf = { className: String, items: List<ExamRoutineItem> ->
                                        val bytes = PdfDocumentManager.generateExamRoutinePdf(context, className, items, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfPrint("Exam_Routine_$className", bytes)
                                    },
                                    onDownloadSyllabusPdf = { className: String, subject: String, items: List<SyllabusItem>, chooseLoc: Boolean ->
                                        val bytes = PdfDocumentManager.generateSyllabusPdf(context, className, subject, items, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfDownload("Syllabus_${className.replace(" ", "_")}_${subject.replace(" ", "_")}.pdf", bytes, chooseLoc)
                                    },
                                    onPrintSyllabusPdf = { className: String, subject: String, items: List<SyllabusItem> ->
                                        val bytes = PdfDocumentManager.generateSyllabusPdf(context, className, subject, items, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfPrint("Syllabus_${className}_$subject", bytes)
                                    },
                                    onDownloadResultPdf = { result: StudentResultItem, chooseLoc: Boolean ->
                                        val bytes = PdfDocumentManager.generateResultPdf(context, result, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfDownload("Result_${result.studentId}_${result.roll}.pdf", bytes, chooseLoc)
                                    },
                                    onPrintResultPdf = { result: StudentResultItem ->
                                        val bytes = PdfDocumentManager.generateResultPdf(context, result, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfPrint("Result_${result.studentId}", bytes)
                                    },
                                    onDownloadPortalPdf = { preview -> downloadPortalPreviewPdf(preview) },
                                    onPrintPortalPdf = { preview -> printPortalPreviewPdf(preview) },
                                    onDownloadBlankAdmissionPdf = { cls, grp -> downloadBlankAdmissionPdf(cls, grp) },
                                    onPrintBlankAdmissionPdf = { cls, grp -> printBlankAdmissionPdf(cls, grp) },
                                    onDownloadQrIdCardPdf = { stu -> downloadStudentQrIdCardPdf(stu) },
                                    onPrintQrIdCardPdf = { stu -> printStudentQrIdCardPdf(stu) },
                                    onLaunchSmsApp = { phones, body -> launchDefaultSmsApp(phones, body) },
                                    onShowMessage = { showToastMessage(it) }
                                )

                                BottomTab.TEACHERS -> TeachersTabScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onSelectDept = { viewModel.updateTeacherDept(it) },
                                    onDialPhone = { dialPhone(it) },
                                    onShowMessage = { showToastMessage(it) }
                                )

                                BottomTab.STUDENTS -> StudentsTabScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenModal = { viewModel.openModal(it) },
                                    onToggleClub = { viewModel.toggleClubMembership(it) },
                                    onDownloadAdmitCardPdf = { card: AdmitCardItem, routines: List<ExamRoutineItem>, chooseLoc: Boolean ->
                                        val bytes = PdfDocumentManager.generateAdmitCardPdf(context, card, routines, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfDownload("AdmitCard_${card.studentId}_${card.roll}.pdf", bytes, chooseLoc)
                                    },
                                    onPrintAdmitCardPdf = { card: AdmitCardItem, routines: List<ExamRoutineItem> ->
                                        val bytes = PdfDocumentManager.generateAdmitCardPdf(context, card, routines, uiState.schoolConfig, uiState.principalInfo)
                                        handlePdfPrint("AdmitCard_${card.studentId}", bytes)
                                    },
                                    onShowMessage = { showToastMessage(it) }
                                )

                                BottomTab.ADMISSION_FEES -> AdmissionFeesTabScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenModal = { viewModel.openModal(it) },
                                    onPayFee = { feeId ->
                                        viewModel.payFee(feeId).onSuccess {
                                            showToastMessage(
                                                if (uiState.isBangla) "ফি পরিশোধ সফল হয়েছে!" else "Fee payment successful!"
                                            )
                                        }.onFailure { err ->
                                            showToastMessage(err.message ?: "Admin access required")
                                        }
                                    },
                                    onDownloadBlankAdmissionPdf = { cls, grp -> downloadBlankAdmissionPdf(cls, grp) },
                                    onPrintBlankAdmissionPdf = { cls, grp -> printBlankAdmissionPdf(cls, grp) },
                                    onDownloadFeeReceiptPdf = { receipt -> downloadFeeReceiptPdf(receipt) },
                                    onPrintFeeReceiptPdf = { receipt -> printFeeReceiptPdf(receipt) },
                                    onShowMessage = { showToastMessage(it) }
                                )

                                BottomTab.NOTICE -> NoticeTabScreen(
                                    uiState = uiState,
                                    onFilterSelect = { viewModel.updateNoticeFilter(it) },
                                    onAddNoticeClick = { viewModel.openModal(ActiveModal.NOTICE_BOARD) }
                                )
                            }
                        }
                    }
                }
            }
        }

                    PortalModalHost(
                        uiState = uiState,
                        viewModel = viewModel,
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
                            val bytes = PdfDocumentManager.generateAdmitCardPdf(context, card, routines, uiState.schoolConfig, uiState.principalInfo)
                            handlePdfDownload("AdmitCard_${card.studentId}_${card.roll}.pdf", bytes, chooseLoc)
                        },
                        onPrintAdmitCardPdf = { card: AdmitCardItem, routines: List<ExamRoutineItem> ->
                            val bytes = PdfDocumentManager.generateAdmitCardPdf(context, card, routines, uiState.schoolConfig, uiState.principalInfo)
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
                        onShowMessage = { showToastMessage(it) },
                        onLockApp = {
                            viewModel.lockApp()
                            onLockApp?.invoke()
                        }
                    )
                }
            }
        }
    }
}
