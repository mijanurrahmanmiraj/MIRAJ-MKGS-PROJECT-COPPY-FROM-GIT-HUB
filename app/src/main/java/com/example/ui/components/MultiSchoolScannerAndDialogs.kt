package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.ALL_SCHOOL_CLASSES
import com.example.model.AppRole
import com.example.model.AttendanceScanOutcome
import com.example.model.BLOOD_GROUPS
import com.example.model.PRIMARY_KINDERGARTEN_CLASSES
import com.example.model.SchoolRecord
import com.example.model.SchoolStudentRecord
import com.example.model.SchoolTeacherRecord
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.LocalPortalColors
import com.example.util.QrCodeHelper
import com.example.util.SchoolBannerImage
import com.example.util.SchoolLogoImage
import com.example.util.SchoolVisualResources
import com.example.util.SimSmsHelper
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

@Composable
fun MultiSchoolIdCardScannerDialog(
    school: SchoolRecord,
    students: List<SchoolStudentRecord>,
    lastOutcome: AttendanceScanOutcome?,
    isProcessing: Boolean,
    isBangla: Boolean,
    onCodeDetected: (rawCode: String, status: String) -> Unit,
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
    var hasSmsPermission by remember {
        mutableStateOf(SimSmsHelper.hasSendSmsPermission(context))
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var selectedStatus by remember { mutableStateOf("Present") }
    var manualCode by remember { mutableStateOf("") }
    var lastDecodedValue by remember { mutableStateOf("") }
    var lastDecodedTimeMs by remember { mutableLongStateOf(0L) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSmsPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBangla) "আইডি কার্ড স্ক্যানার (QR / বারকোড)" else "Student ID Card Scanner (QR & Barcode)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${school.schoolName} (${school.schoolCode})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = Color.White)
                    }
                }

                // SMS Permission Banner
                if (!hasSmsPermission) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Sms,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isBangla) {
                                        "অভিভাবককে স্বয়ংক্রিয় SIM SMS পাঠাতে অনুমতি দিন"
                                    } else {
                                        "Grant SEND_SMS permission for auto parent SIM SMS"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            TextButton(
                                onClick = { smsPermissionLauncher.launch(Manifest.permission.SEND_SMS) },
                                modifier = Modifier.testTag("grant_sms_permission_scanner_button")
                            ) {
                                Text(
                                    text = if (isBangla) "অনুমতি দিন" else "Allow SMS",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Status Selector (Present / Late)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBangla) "অবস্থা:" else "Mark:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    listOf("Present", "Late").forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st) }
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    AssistChip(
                        onClick = {},
                        label = { Text(if (hasSmsPermission) "SIM SMS Ready" else "SMS Off") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (hasSmsPermission) Icons.Rounded.MarkEmailRead else Icons.Rounded.SmsFailed,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }

                // Camera Viewport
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
                                Icons.Rounded.NoPhotography,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (isBangla) {
                                    "আইডি কার্ড স্ক্যান করতে ক্যামেরা অনুমতি দিন"
                                } else {
                                    "Camera permission is required to scan student ID cards"
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("grant_camera_permission_button")
                            ) {
                                Text(if (isBangla) "ক্যামেরা অনুমতি দিন" else "Grant Camera Permission", color = Color.White)
                            }
                        }
                    } else if (cameraError != null) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                        val raw = result?.getValue(barcodeScanner)?.firstOrNull()?.rawValue?.trim()
                                        if (!raw.isNullOrEmpty()) {
                                            val now = System.currentTimeMillis()
                                            if (raw != lastDecodedValue || (now - lastDecodedTimeMs) > 2500L) {
                                                lastDecodedValue = raw
                                                lastDecodedTimeMs = now
                                                onCodeDetected(raw, selectedStatus)
                                            }
                                        }
                                    }
                                )
                                cameraController.bindToLifecycle(lifecycleOwner)
                            } catch (e: Exception) {
                                cameraError = e.message ?: "Unable to bind camera"
                            }
                            onDispose {
                                cameraController.clearImageAnalysisAnalyzer()
                                cameraController.unbind()
                                barcodeScanner.close()
                            }
                        }

                        LaunchedEffect(torchEnabled) {
                            runCatching { cameraController.enableTorch(torchEnabled) }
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

                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .border(2.5.dp, EmeraldGreen, RoundedCornerShape(18.dp))
                        )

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
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "Toggle flash",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Manual / Quick Test Code Bar + Last Scan Result
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualCode,
                            onValueChange = { manualCode = it },
                            label = {
                                Text(if (isBangla) "অথবা ID কার্ড কোড লিখুন" else "Or enter ID Card Code / Roll")
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scanner_manual_code_input")
                        )
                        Button(
                            onClick = {
                                val code = manualCode.trim()
                                if (code.isNotEmpty()) {
                                    onCodeDetected(code, selectedStatus)
                                    manualCode = ""
                                }
                            },
                            enabled = !isProcessing && manualCode.isNotBlank(),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("scanner_manual_submit_button")
                        ) {
                            Text(if (isBangla) "উপস্থিতি দিন" else "Check In")
                        }
                    }

                    if (students.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            students.take(3).forEach { st ->
                                AssistChip(
                                    onClick = { onCodeDetected(st.idCardCode, selectedStatus) },
                                    label = {
                                        Text("${st.roll}: ${st.idCardCode}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                )
                            }
                        }
                    }

                    if (lastOutcome != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (lastOutcome.smsSent) ext.emeraldTint else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (lastOutcome.smsSent) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = if (lastOutcome.smsSent) EmeraldGreen else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${lastOutcome.student.name} (Roll ${lastOutcome.student.roll}) — ${lastOutcome.attendanceRecord.status}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = lastOutcome.smsStatusNote,
                                        style = MaterialTheme.typography.bodySmall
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
fun AddSchoolDialog(
    isBangla: Boolean,
    onConfirm: (
        schoolName: String,
        schoolCode: String,
        address: String,
        directorName: String,
        directorUserId: String,
        directorPassword: String,
        directorPhone: String,
        supportedClasses: List<String>,
        logoUri: String,
        bannerUri: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalPortalColors.current
    var schoolName by remember { mutableStateOf("") }
    var schoolCode by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var primaryOnly by remember { mutableStateOf(false) }
    var assignPorichalokNow by remember { mutableStateOf(true) }
    var directorName by remember { mutableStateOf("") }
    var directorUserId by remember { mutableStateOf("") }
    var directorPassword by remember { mutableStateOf("") }
    var directorPhone by remember { mutableStateOf("") }
    var selectedLogoUri by remember { mutableStateOf(SchoolVisualResources.URI_PROGOTI_LOGO) }
    var selectedBannerUri by remember { mutableStateOf(SchoolVisualResources.URI_PROGOTI_BANNER) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedLogoUri = uri.toString()
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedBannerUri = uri.toString()
        }
    }

    val porichalokValid = !assignPorichalokNow || (
        directorName.isNotBlank() && directorUserId.isNotBlank() && directorPassword.length >= 4
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBangla) "নতুন স্কুল ও আলাদা ফাইল যোগ করুন" else "Add New School & Separate File") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Visual Preview Card: Banner + School Logo
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                        ) {
                            SchoolBannerImage(
                                bannerUri = selectedBannerUri,
                                contentDescription = if (isBangla) "স্কুল ব্যানার প্রিভিউ" else "School banner preview",
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                            SchoolLogoImage(
                                logoUri = selectedLogoUri,
                                contentDescription = if (isBangla) "স্কুল লোগো প্রিভিউ" else "School logo preview",
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, Color.White, CircleShape)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = if (isBangla) "ব্যানার ও লোগো" else "Banner & Logo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_school_pick_logo_button")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isBangla) "লোগো দিন" else "Pick Logo", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    bannerPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_school_pick_banner_button")
                            ) {
                                Icon(Icons.Rounded.Panorama, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isBangla) "ব্যানার দিন" else "Pick Banner", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SchoolVisualResources.presets.forEach { preset ->
                                val active = selectedLogoUri == preset.logoUri && selectedBannerUri == preset.bannerUri
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedLogoUri = preset.logoUri
                                        selectedBannerUri = preset.bannerUri
                                    },
                                    label = {
                                        Text(
                                            text = if (isBangla) preset.titleBn else preset.titleEn,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it },
                    label = { Text(if (isBangla) "স্কুলের নাম *" else "School Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_school_name_input")
                )
                OutlinedTextField(
                    value = schoolCode,
                    onValueChange = { schoolCode = it },
                    label = { Text(if (isBangla) "স্কুল কোড / EIIN *" else "School Code (EIIN) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_school_code_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(if (isBangla) "ঠিকানা *" else "School Address *") },
                    modifier = Modifier.fillMaxWidth().testTag("add_school_address_input")
                )

                Text(
                    text = if (isBangla) "শ্রেণি পরিসর নির্বাচন করুন" else "Supported Class Range",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !primaryOnly,
                        onClick = { primaryOnly = false },
                        label = { Text(if (isBangla) "Play – ১০ম শ্রেণি" else "Play – Class 10") },
                        modifier = Modifier.weight(1f).testTag("add_school_classes_all")
                    )
                    FilterChip(
                        selected = primaryOnly,
                        onClick = { primaryOnly = true },
                        label = { Text(if (isBangla) "Play – ৫ম শ্রেণি" else "Play – Class 5") },
                        modifier = Modifier.weight(1f).testTag("add_school_classes_primary")
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isBangla) "সাথেই পরিচালক (Porichalok) যোগ করুন" else "Create School Porichalok Now",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Switch(
                        checked = assignPorichalokNow,
                        onCheckedChange = { assignPorichalokNow = it }
                    )
                }

                if (assignPorichalokNow) {
                    OutlinedTextField(
                        value = directorName,
                        onValueChange = { directorName = it },
                        label = { Text(if (isBangla) "পরিচালকের নাম *" else "Porichalok Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_school_director_name_input")
                    )
                    OutlinedTextField(
                        value = directorUserId,
                        onValueChange = { directorUserId = it },
                        label = { Text(if (isBangla) "পরিচালক ইউজার আইডি *" else "Porichalok User ID *") },
                        placeholder = { Text("e.g. ideal_porichalok") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_school_director_userid_input")
                    )
                    OutlinedTextField(
                        value = directorPassword,
                        onValueChange = { directorPassword = it },
                        label = { Text(if (isBangla) "পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর) *" else "Password (min 4 chars) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_school_director_password_input")
                    )
                    OutlinedTextField(
                        value = directorPhone,
                        onValueChange = { directorPhone = it },
                        label = { Text(if (isBangla) "ফোন নম্বর" else "Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosenClasses = if (primaryOnly) PRIMARY_KINDERGARTEN_CLASSES else ALL_SCHOOL_CLASSES
                    if (assignPorichalokNow) {
                        onConfirm(
                            schoolName,
                            schoolCode,
                            address,
                            directorName,
                            directorUserId,
                            directorPassword,
                            directorPhone,
                            chosenClasses,
                            selectedLogoUri,
                            selectedBannerUri
                        )
                    } else {
                        onConfirm(
                            schoolName,
                            schoolCode,
                            address,
                            "",
                            "",
                            "",
                            "",
                            chosenClasses,
                            selectedLogoUri,
                            selectedBannerUri
                        )
                    }
                },
                enabled = schoolName.isNotBlank() && schoolCode.isNotBlank() && address.isNotBlank() && porichalokValid,
                modifier = Modifier.testTag("confirm_add_school_button")
            ) {
                Text(if (isBangla) "স্কুল তৈরি করুন" else "Create School")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun AssignPorichalokDialog(
    school: SchoolRecord,
    isBangla: Boolean,
    onConfirm: (name: String, userId: String, password: String, phone: String) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf(school.directorName) }
    var userId by remember { mutableStateOf(school.directorUserId) }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(school.directorPhone) }

    val isUpdatingExisting = school.directorUserId.isNotBlank() && school.directorUserId == userId.trim()
    val passwordValid = if (isUpdatingExisting) {
        password.isEmpty() || password.length >= 4
    } else {
        password.length >= 4
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isBangla) {
                    "${school.schoolName}-এর পরিচালক প্যানেল"
                } else {
                    "Porichalok Panel — ${school.schoolName}"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isBangla) {
                        "এই ইউজার আইডি ও পাসওয়ার্ড দিয়ে লগইন করলে শুধুমাত্র ${school.schoolName} এর ডেটা ও ১–২০+ শিক্ষক প্যানেল খোলা যাবে। অন্য কোনো স্কুলের অ্যাক্সেস থাকবে না।"
                    } else {
                        "This Porichalok account is strictly locked to ${school.schoolName} (${school.dataFileName}) with zero access to other schools."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(if (isBangla) "পরিচালকের পূর্ণ নাম *" else "Porichalok Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("assign_porichalok_name_input")
                )
                OutlinedTextField(
                    value = userId,
                    onValueChange = { userId = it },
                    label = { Text(if (isBangla) "পরিচালক ইউজার আইডি *" else "Porichalok User ID *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("assign_porichalok_userid_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = {
                        Text(
                            if (isUpdatingExisting) {
                                if (isBangla) "নতুন পাসওয়ার্ড (ঐচ্ছিক)" else "New Password (optional)"
                            } else {
                                if (isBangla) "পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর) *" else "Password (min 4 chars) *"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("assign_porichalok_password_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isBangla) "ফোন নম্বর" else "Contact Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fullName, userId, password, phone) },
                enabled = fullName.isNotBlank() && userId.isNotBlank() && passwordValid,
                modifier = Modifier.testTag("confirm_assign_porichalok_button")
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save Porichalok")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun UpsertSchoolTeacherDialog(
    school: SchoolRecord,
    existing: SchoolTeacherRecord?,
    nextPanelIndex: Int,
    isBangla: Boolean,
    onConfirm: (
        name: String,
        teacherUserId: String,
        teacherPassword: String,
        subject: String,
        phone: String,
        qualification: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    val suggestedPrefix = school.schoolCode.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "sch" }
    var teacherUserId by remember {
        mutableStateOf(
            existing?.userId?.ifBlank { "" } ?: "t_${suggestedPrefix}_$nextPanelIndex"
        )
    }
    var teacherPassword by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(existing?.subject.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var qualification by remember { mutableStateOf(existing?.qualification.orEmpty()) }

    val passwordValid = if (existing != null && existing.hasLoginCredential) {
        teacherPassword.isEmpty() || teacherPassword.length >= 4
    } else {
        teacherPassword.length >= 4
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) {
                    if (isBangla) "শিক্ষক প্যানেল #$nextPanelIndex যোগ করুন" else "Add Teacher Panel #$nextPanelIndex"
                } else {
                    if (isBangla) "শিক্ষক প্যানেল সম্পাদনা" else "Edit Teacher Panel #${existing.panelNumber}"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isBangla) {
                        "স্কুল লক: ${school.schoolName} (${school.schoolCode})"
                    } else {
                        "Locked to: ${school.schoolName} (${school.schoolCode})"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldGreen,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isBangla) "শিক্ষকের নাম *" else "Teacher Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_name_input")
                )
                OutlinedTextField(
                    value = teacherUserId,
                    onValueChange = { teacherUserId = it },
                    label = { Text(if (isBangla) "শিক্ষক ইউজার আইডি *" else "Teacher Login User ID *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_userid_input")
                )
                OutlinedTextField(
                    value = teacherPassword,
                    onValueChange = { teacherPassword = it },
                    label = {
                        Text(
                            if (existing != null && existing.hasLoginCredential) {
                                if (isBangla) "নতুন পাসওয়ার্ড (ঐচ্ছিক)" else "New Password (optional)"
                            } else {
                                if (isBangla) "শিক্ষক পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর) *" else "Teacher Password (min 4 chars) *"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_password_input")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(if (isBangla) "বিষয়" else "Subject / Department") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isBangla) "ফোন নম্বর" else "Contact Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = qualification,
                    onValueChange = { qualification = it },
                    label = { Text(if (isBangla) "যোগ্যতা" else "Qualification (e.g. M.Sc)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, teacherUserId, teacherPassword, subject, phone, qualification) },
                enabled = name.isNotBlank() && teacherUserId.isNotBlank() && passwordValid,
                modifier = Modifier.testTag("confirm_save_teacher_button")
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save Teacher Panel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpsertSchoolStudentDialog(
    school: SchoolRecord,
    existing: SchoolStudentRecord?,
    isBangla: Boolean,
    onConfirm: (
        name: String,
        roll: String,
        className: String,
        section: String,
        idCardCode: String,
        parentPhone: String,
        guardianName: String,
        bloodGroup: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val classOptions = school.resolvedClasses
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var roll by remember { mutableStateOf(existing?.roll.orEmpty()) }
    var className by remember(school.schoolId) {
        mutableStateOf(
            existing?.className?.takeIf { it in classOptions }
                ?: classOptions.lastOrNull()
                ?: "Class 5"
        )
    }
    var section by remember { mutableStateOf(existing?.section?.ifBlank { "A" } ?: "A") }
    var idCardCode by remember {
        mutableStateOf(
            existing?.idCardCode?.ifBlank { "" } ?: ""
        )
    }
    var parentPhone by remember { mutableStateOf(existing?.parentPhone.orEmpty()) }
    var guardianName by remember { mutableStateOf(existing?.guardianName.orEmpty()) }
    var bloodGroup by remember { mutableStateOf(existing?.bloodGroup?.ifBlank { "O+" } ?: "O+") }
    var classExpanded by remember { mutableStateOf(false) }

    val cleanPrefix = school.schoolCode.uppercase().filter { it.isLetterOrDigit() }.ifBlank { "SCH" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) {
                    if (isBangla) "শিক্ষার্থী ও আইডি কার্ড যোগ করুন" else "Add Student & ID Card"
                } else {
                    if (isBangla) "শিক্ষার্থীর তথ্য সম্পাদনা" else "Edit Student Record"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isBangla) "শিক্ষার্থীর নাম" else "Student Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roll,
                        onValueChange = { newRoll ->
                            roll = newRoll
                            if (existing == null && (idCardCode.isBlank() || idCardCode.startsWith("$cleanPrefix-"))) {
                                val r = newRoll.trim()
                                if (r.isNotEmpty()) idCardCode = "$cleanPrefix-$r"
                            }
                        },
                        label = { Text(if (isBangla) "রোল" else "Roll") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("student_roll_input")
                    )
                    OutlinedTextField(
                        value = section,
                        onValueChange = { section = it },
                        label = { Text(if (isBangla) "শাখা" else "Section") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = classExpanded,
                    onExpandedChange = { classExpanded = !classExpanded }
                ) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isBangla) "শ্রেণি" else "Class") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = classExpanded,
                        onDismissRequest = { classExpanded = false }
                    ) {
                        classOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    className = option
                                    classExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = idCardCode,
                    onValueChange = { idCardCode = it },
                    label = { Text(if (isBangla) "আইডি কার্ড কোড (QR/বারকোড)" else "ID Card Code (QR / Barcode)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_idcard_input")
                )
                OutlinedTextField(
                    value = parentPhone,
                    onValueChange = { parentPhone = it },
                    label = { Text(if (isBangla) "অভিভাবকের ফোন (SIM SMS)" else "Parent Phone (for SIM SMS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_phone_input")
                )
                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it },
                    label = { Text(if (isBangla) "অভিভাবকের নাম" else "Guardian Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BLOOD_GROUPS.take(4).forEach { bg ->
                        FilterChip(
                            selected = bloodGroup == bg,
                            onClick = { bloodGroup = bg },
                            label = { Text(bg) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalCode = idCardCode.trim().ifBlank { "$cleanPrefix-${roll.trim()}" }
                    onConfirm(name, roll, className, section, finalCode, parentPhone, guardianName, bloodGroup)
                },
                enabled = name.isNotBlank() && roll.isNotBlank() && parentPhone.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_student_button")
            ) {
                Text(if (isBangla) "সংরক্ষণ" else "Save Student")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
fun StudentQrIdCardDialog(
    school: SchoolRecord,
    student: SchoolStudentRecord,
    onDismiss: () -> Unit
) {
    val qrBitmap: Bitmap = remember(student.idCardCode) {
        QrCodeHelper.generateQrBitmap(student.idCardCode.ifBlank { student.roll }, sizePx = 420, fallbackCode = school.schoolCode)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${school.schoolName} — Student ID") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "Student QR ID Card for ${student.name}",
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(8.dp)
                )
                Text(student.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${student.className} (${student.section}) • Roll: ${student.roll}", style = MaterialTheme.typography.bodyMedium)
                AssistChip(onClick = {}, label = { Text("ID: ${student.idCardCode}") })
                Text("Guardian SMS: ${student.parentPhone}", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun UpsertSchoolNoticeDialog(
    school: SchoolRecord,
    isBangla: Boolean,
    onConfirm: (title: String, body: String, category: String, urgent: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var urgent by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBangla) "${school.schoolName} — নতুন নোটিশ" else "Publish Notice (${school.schoolName})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isBangla) "শিরোনাম" else "Notice Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("notice_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (isBangla) "বিস্তারিত" else "Notice Details") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("notice_body_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("General", "Exam", "Holiday").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBangla) "জরুরি নোটিশ" else "Mark Urgent")
                    Switch(checked = urgent, onCheckedChange = { urgent = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, body, category, urgent) },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.testTag("confirm_publish_notice_button")
            ) {
                Text(if (isBangla) "প্রকাশ করুন" else "Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBangla) "বাতিল" else "Cancel")
            }
        }
    )
}
