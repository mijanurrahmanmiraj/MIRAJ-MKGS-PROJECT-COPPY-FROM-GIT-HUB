package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private enum class LoginModalMode {
    SIGN_IN,
    STUDENT_REGISTER,
    FORGOT_REQUEST
}

private enum class SignInChannel {
    GMAIL_OR_ID,
    PHONE
}

@Composable
fun LoginModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    var modalMode by remember { mutableStateOf(LoginModalMode.SIGN_IN) }
    var signInChannel by remember { mutableStateOf(SignInChannel.GMAIL_OR_ID) }

    var userId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var phoneInput by remember { mutableStateOf("") }
    var phoneGuestName by remember { mutableStateOf("") }
    var googleError by remember { mutableStateOf<String?>(null) }

    // Student Self-Registration state
    var regFullName by remember { mutableStateOf("") }
    var regStudentId by remember { mutableStateOf("") }
    var regClassName by remember { mutableStateOf("Class 10") }
    var regSection by remember { mutableStateOf("Section A") }
    var regSession by remember { mutableStateOf("2026") }
    var regRoll by remember { mutableStateOf("") }
    var regBloodGroup by remember { mutableStateOf("A+") }
    var regGuardianName by remember { mutableStateOf("") }
    var regGuardianPhone by remember { mutableStateOf("") }
    var regUserId by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }

    // Forgot / Change Request state (for Director/Teacher)
    var reqUserId by remember { mutableStateOf("") }
    var reqType by remember { mutableStateOf(SecurityRequestType.PASSWORD_RESET) }
    var reqNewUserId by remember { mutableStateOf("") }
    var reqNewPassword by remember { mutableStateOf("") }
    var reqReason by remember { mutableStateOf("") }
    var reqStatusFeedback by remember { mutableStateOf<String?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = when (modalMode) {
                LoginModalMode.SIGN_IN -> if (isBn) "প্রোফাইল ও পোর্টাল লগইন" else "Profile & Portal Sign In"
                LoginModalMode.STUDENT_REGISTER -> if (isBn) "শিক্ষার্থী নিবন্ধন (Registration)" else "Student Registration"
                LoginModalMode.FORGOT_REQUEST -> if (isBn) "পাসওয়ার্ড / আইডি পরিবর্তনের অনুরোধ" else "Request Credential Change"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = { viewModel.closeModal() }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = modalMode == LoginModalMode.SIGN_IN,
            onClick = {
                modalMode = LoginModalMode.SIGN_IN
                viewModel.clearAuthError()
            },
            label = { Text(if (isBn) "সাইন ইন" else "Sign In") },
            modifier = Modifier.testTag("mode_sign_in_chip")
        )
        FilterChip(
            selected = modalMode == LoginModalMode.STUDENT_REGISTER,
            onClick = {
                modalMode = LoginModalMode.STUDENT_REGISTER
                viewModel.clearAuthError()
            },
            label = { Text(if (isBn) "শিক্ষার্থী নিবন্ধন" else "Student Register") },
            modifier = Modifier.testTag("mode_student_register_chip")
        )
    }

    when (modalMode) {
        LoginModalMode.SIGN_IN -> {
            // Fast Login + Google / Gmail One-Tap Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.softBlueCard,
                border = BorderStroke(1.dp, ext.softBlueBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ext.orangeAction)
                        Text(
                            text = if (isBn) "গুগল / জিমেইল ও ফাস্ট লগইন" else "Google / Gmail & Fast Login",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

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
                                .onFailure { err ->
                                    googleError = err.message
                                }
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
                            .testTag("fast_login_button")
                    ) {
                        Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = ext.orangeAction)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "ফাস্ট লগইন (১ ক্লিকে শিক্ষার্থী প্রোফাইল)" else "Fast Login (1-Tap Student Portal)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Channel Switcher: Gmail/ID vs Phone Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = signInChannel == SignInChannel.GMAIL_OR_ID,
                    onClick = {
                        signInChannel = SignInChannel.GMAIL_OR_ID
                        viewModel.clearAuthError()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (isBn) "জিমেইল / আইডি" else "Gmail / ID") },
                    modifier = Modifier.weight(1f).testTag("channel_gmail_id_chip")
                )
                FilterChip(
                    selected = signInChannel == SignInChannel.PHONE,
                    onClick = {
                        signInChannel = SignInChannel.PHONE
                        viewModel.clearAuthError()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (isBn) "ফোন নম্বর" else "Phone Number") },
                    modifier = Modifier.weight(1f).testTag("channel_phone_chip")
                )
            }

            if (signInChannel == SignInChannel.GMAIL_OR_ID) {
                OutlinedTextField(
                    value = userId,
                    onValueChange = {
                        userId = it
                        viewModel.clearAuthError()
                    },
                    label = { Text(if (isBn) "জিমেইল, ফোন বা ইউজার আইডি" else "Gmail, Phone, or User ID") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_userid_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        viewModel.clearAuthError()
                    },
                    label = { Text(if (isBn) "পাসওয়ার্ড (Password)" else "Password") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_password_input")
                )

                if (!uiState.authErrorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.softRoseCard,
                        border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.authErrorMessage,
                            color = ext.roseAccent,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        viewModel.login(userId, password).onSuccess { account ->
                            onShowMessage(
                                if (isBn) "স্বাগতম, ${account.displayNameBn}!" else "Welcome, ${account.displayNameEn}!"
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("login_submit_button")
                ) {
                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "লগইন করুন" else "Sign In", fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it
                        viewModel.clearAuthError()
                    },
                    label = { Text(if (isBn) "মোবাইল নম্বর (যেমন: 017xxxxxxxx) *" else "Phone Number (e.g. 017xxxxxxxx) *") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_phone_input")
                )

                OutlinedTextField(
                    value = phoneGuestName,
                    onValueChange = { phoneGuestName = it },
                    label = { Text(if (isBn) "শিক্ষার্থী/অভিভাবকের নাম (ঐচ্ছিক)" else "Student / Guardian Name (Optional)") },
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_phone_name_input")
                )

                if (!uiState.authErrorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.softRoseCard,
                        border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.authErrorMessage,
                            color = ext.roseAccent,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        viewModel.loginWithPhoneFast(phoneInput, phoneGuestName).onSuccess { account ->
                            onShowMessage(
                                if (isBn) "ফোন লগইন সফল! স্বাগতম, ${account.displayNameBn}" else "Phone Sign-In successful! Welcome, ${account.displayNameEn}"
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("phone_fast_login_button")
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "ফোন নম্বর দিয়ে লগইন করুন" else "Sign In with Phone Number", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(
                    onClick = { modalMode = LoginModalMode.FORGOT_REQUEST },
                    modifier = Modifier.testTag("forgot_password_link")
                ) {
                    Text(
                        text = if (isBn) "পাসওয়ার্ড ভুলে গেছেন / পরিবর্তনের অনুরোধ? (মাস্টার অ্যাডমিন অনুমোদন প্রয়োজন)" else "Forgot Password / Request Change (Master Admin Approval)",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.orangeAction,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        LoginModalMode.STUDENT_REGISTER -> {
            if (!uiState.canManageStudents) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftAmberTint,
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isBn) {
                                "নিরাপত্তা নীতি (Read-Only): শিক্ষার্থীর অ্যাকাউন্ট ও ডিরেক্টরি রেকর্ড শুধুমাত্র অ্যাডমিন বা শিক্ষক প্যানেল থেকে যুক্ত করা যায়।"
                            } else {
                                "Security Policy (Read-Only): Student accounts and directory records can only be created by an Admin or authorized Teacher."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isBn) {
                                "আপনার প্রোফাইলে প্রবেশ করতে 'সাইন ইন' ট্যাবে গিয়ে গুগল, জিমেইল, ফোন নম্বর অথবা ফাস্ট লগইন ব্যবহার করুন।"
                            } else {
                                "To access your profile, switch to Sign In and use Google, Gmail, Phone Number, or Fast Login."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }
                Button(
                    onClick = { modalMode = LoginModalMode.SIGN_IN },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.navyAction),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(if (isBn) "সাইন ইন অপশনে যান" else "Go to Sign In Options", color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.emeraldTint,
                    border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBn) {
                            "অ্যাডমিন / শিক্ষক দ্বারা নতুন শিক্ষার্থী অ্যাকাউন্ট ও ডিরেক্টরি রেকর্ড যুক্ত করুন।"
                        } else {
                            "Admin / Teacher Student Provisioning: Create a verified student account and directory entry."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }

            OutlinedTextField(
                value = regFullName,
                onValueChange = { regFullName = it; viewModel.clearAuthError() },
                label = { Text(if (isBn) "শিক্ষার্থীর পূর্ণ নাম *" else "Full Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_fullname_input")
            )
            OutlinedTextField(
                value = regStudentId,
                onValueChange = { regStudentId = it; viewModel.clearAuthError() },
                label = { Text(if (isBn) "ইউনিক স্টুডেন্ট আইডি (যেমন: ${uiState.schoolConfig.safeCodePrefix}-2026-205) *" else "Unique Student ID (${uiState.schoolConfig.safeCodePrefix}-2026-205) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_studentid_input")
            )

            Text(if (isBn) "শ্রেণি নির্বাচন করুন:" else "Select Class:", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ALL_SCHOOL_CLASSES.forEach { cls ->
                    FilterChip(selected = regClassName == cls, onClick = { regClassName = cls }, label = { Text(cls) })
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = regSection,
                    onValueChange = { regSection = it },
                    label = { Text(if (isBn) "শাখা *" else "Section *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = regRoll,
                    onValueChange = { regRoll = it },
                    label = { Text(if (isBn) "রোল নম্বর *" else "Roll *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = regSession,
                onValueChange = { regSession = it },
                label = { Text(if (isBn) "শিক্ষাবর্ষ (Session)" else "Session") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(if (isBn) "রক্তের গ্রুপ:" else "Blood Group:", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BLOOD_GROUPS.forEach { bg ->
                    FilterChip(selected = regBloodGroup == bg, onClick = { regBloodGroup = bg }, label = { Text(bg) })
                }
            }

            OutlinedTextField(
                value = regGuardianName,
                onValueChange = { regGuardianName = it },
                label = { Text(if (isBn) "অভিভাবকের নাম" else "Guardian Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = regGuardianPhone,
                onValueChange = { regGuardianPhone = it },
                label = { Text(if (isBn) "অভিভাবকের মোবাইল" else "Guardian Phone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = regUserId,
                onValueChange = { regUserId = it; viewModel.clearAuthError() },
                label = { Text(if (isBn) "ইউজার আইডি / ইমেইল *" else "Login User ID / Email *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_userid_input")
            )
            OutlinedTextField(
                value = regPassword,
                onValueChange = { regPassword = it; viewModel.clearAuthError() },
                label = { Text(if (isBn) "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *" else "Password (min 6 chars) *") },
                trailingIcon = {
                    IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                        Icon(if (regPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
                    }
                },
                visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_password_input")
            )
            OutlinedTextField(
                value = regConfirmPassword,
                onValueChange = { regConfirmPassword = it; viewModel.clearAuthError() },
                label = { Text(if (isBn) "পাসওয়ার্ড নিশ্চিত করুন *" else "Confirm Password *") },
                visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_confirm_password_input")
            )

            if (!uiState.authErrorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.softRoseCard,
                    border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.authErrorMessage,
                        color = ext.roseAccent,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

                Button(
                    onClick = {
                        if (regPassword != regConfirmPassword) {
                            onShowMessage(if (isBn) "পাসওয়ার্ড দুটি মেলেনি" else "Passwords do not match")
                            return@Button
                        }
                        viewModel.registerStudentAccount(
                            fullName = regFullName,
                            studentId = regStudentId,
                            className = regClassName,
                            section = regSection,
                            session = regSession,
                            roll = regRoll,
                            userIdInput = regUserId,
                            bloodGroup = regBloodGroup,
                            guardianName = regGuardianName,
                            guardianPhone = regGuardianPhone,
                            passwordInput = regPassword
                        ).onSuccess { account ->
                            onShowMessage(if (isBn) "শিক্ষার্থী নিবন্ধন সম্পন্ন: ${account.displayNameBn}" else "Provisioned student: ${account.displayNameEn}")
                            viewModel.closeModal()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("reg_submit_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "শিক্ষার্থী নিবন্ধন সম্পন্ন করুন" else "Provision Student Account", fontWeight = FontWeight.Bold)
                }
            }
        }

        LoginModalMode.FORGOT_REQUEST -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftAmberTint,
                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isBn) {
                        "পরিচালক ও শিক্ষক সরাসরি পাসওয়ার্ড বা ইউজার আইডি পরিবর্তন করতে পারবেন না। এই অনুরোধ মাস্টার অ্যাডমিনের অনুমোদনের পর কার্যকর হবে।"
                    } else {
                        "Director & Teacher accounts require Master Admin approval before any Password Reset or User ID change takes effect."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedTextField(
                value = reqUserId,
                onValueChange = { reqUserId = it },
                label = { Text(if (isBn) "বর্তমান ইউজার আইডি *" else "Current User ID *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("forgot_userid_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecurityRequestType.entries.forEach { t ->
                    FilterChip(
                        selected = reqType == t,
                        onClick = { reqType = t },
                        label = { Text(if (isBn) t.labelBn else t.labelEn) }
                    )
                }
            }

            if (reqType == SecurityRequestType.PASSWORD_RESET) {
                OutlinedTextField(
                    value = reqNewPassword,
                    onValueChange = { reqNewPassword = it },
                    label = { Text(if (isBn) "প্রস্তাবিত নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *" else "Requested New Password (min 6 chars) *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("forgot_new_password_input")
                )
            } else {
                OutlinedTextField(
                    value = reqNewUserId,
                    onValueChange = { reqNewUserId = it },
                    label = { Text(if (isBn) "প্রস্তাবিত নতুন ইউজার আইডি *" else "Requested New User ID *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = reqReason,
                onValueChange = { reqReason = it },
                label = { Text(if (isBn) "কারণ লিখুন" else "Reason") },
                modifier = Modifier.fillMaxWidth()
            )

            reqStatusFeedback?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = ext.emerald, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { modalMode = LoginModalMode.SIGN_IN },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isBn) "ফিরে যান" else "Back")
                }
                Button(
                    onClick = {
                        val res = viewModel.submitSecurityChangeRequest(
                            userId = reqUserId,
                            requestType = reqType,
                            requestedNewUserId = reqNewUserId.takeIf { reqType == SecurityRequestType.USER_ID_CHANGE },
                            requestedNewPassword = reqNewPassword.takeIf { reqType == SecurityRequestType.PASSWORD_RESET },
                            reason = reqReason
                        )
                        res.onSuccess {
                            reqStatusFeedback = if (isBn) {
                                "অনুরোধ জমা হয়েছে (Status: Pending)। মাস্টার অ্যাডমিন অনুমোদন করলে পরিবর্তন কার্যকর হবে।"
                            } else {
                                "Request submitted (Pending Master Admin Approval)."
                            }
                            onShowMessage(reqStatusFeedback!!)
                        }.onFailure { err ->
                            reqStatusFeedback = err.message
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                    modifier = Modifier.weight(1f).testTag("submit_security_request_button")
                ) {
                    Text(if (isBn) "অনুরোধ পাঠান" else "Submit Request", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AccountPanelModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val user = uiState.currentUser

    if (user == null) {
        LoginModalContent(uiState, viewModel, onShowMessage)
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isBn) "অ্যাকাউন্ট ও নিরাপত্তা প্যানেল" else "Account & Security Panel",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = { viewModel.closeModal() }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
    }

    // Active User Banner
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.navyAction,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) user.displayNameBn else user.displayNameEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${if (isBn) user.role.labelBn else user.role.labelEn} • ID: ${user.userId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }

    if (user.role == UserRole.MASTER_ADMIN) {
        // Master Admin Shortcuts
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.openModal(ActiveModal.SECURITY_REQUESTS) },
                colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                modifier = Modifier.weight(1f).testTag("open_security_requests_button")
            ) {
                Text(
                    text = if (isBn) "অনুরোধ (${uiState.pendingSecurityRequestCount})" else "Requests (${uiState.pendingSecurityRequestCount})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = { viewModel.openModal(ActiveModal.USER_MANAGEMENT) },
                modifier = Modifier.weight(1f).testTag("open_user_management_button")
            ) {
                Text(if (isBn) "ইউজার নিয়ন্ত্রণ" else "Users & Roles", fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = { viewModel.openModal(ActiveModal.SCHOOL_SETUP) },
            colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("open_school_setup_button")
        ) {
            Icon(Icons.Rounded.Domain, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isBn) "যেকোনো স্কুল সেটআপ (White-Label Setup)" else "Any School White-Label Setup",
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = { viewModel.openModal(ActiveModal.AUDIT_LOG) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.History, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (isBn) "সিস্টেম অডিট লগ দেখুন" else "View System Audit Log")
        }

        // Master Admin Direct Password Change
        var currentPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        Text(if (isBn) "মাস্টার অ্যাডমিন পাসওয়ার্ড পরিবর্তন" else "Change Master Admin Password", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = currentPw, onValueChange = { currentPw = it }, label = { Text(if (isBn) "বর্তমান পাসওয়ার্ড" else "Current Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = newPw, onValueChange = { newPw = it }, label = { Text(if (isBn) "নতুন পাসওয়ার্ড" else "New Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                viewModel.changeOwnPassword(currentPw, newPw).onSuccess {
                    currentPw = ""
                    newPw = ""
                    onShowMessage(if (isBn) "মাস্টার পাসওয়ার্ড পরিবর্তিত হয়েছে" else "Master Admin password changed")
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Error")
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isBn) "পাসওয়ার্ড আপডেট করুন" else "Update Password")
        }
    } else if (user.role == UserRole.DIRECTOR || user.role == UserRole.TEACHER) {
        // Director/Teacher: Direct password/ID change is disabled! Must request Master Admin approval.
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SoftAmberTint,
            border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isBn) {
                    "নিরাপত্তা নীতি: পরিচালক এবং শিক্ষক নিজে সরাসরি ইউজার আইডি বা পাসওয়ার্ড পরিবর্তন করতে পারবেন না। মাস্টার অ্যাডমিনের অনুমোদনের জন্য অনুরোধ পাঠান।"
                } else {
                    "Security Policy: Direct User ID or Password changes are prohibited for Directors & Teachers. Submit a request for Master Admin approval."
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }

        var reqType by remember { mutableStateOf(SecurityRequestType.PASSWORD_RESET) }
        var newVal by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecurityRequestType.entries.forEach { t ->
                FilterChip(selected = reqType == t, onClick = { reqType = t }, label = { Text(if (isBn) t.labelBn else t.labelEn) })
            }
        }
        OutlinedTextField(
            value = newVal,
            onValueChange = { newVal = it },
            label = {
                Text(
                    if (reqType == SecurityRequestType.PASSWORD_RESET) {
                        if (isBn) "নতুন পাসওয়ার্ড প্রস্তাব" else "Requested New Password"
                    } else {
                        if (isBn) "নতুন ইউজার আইডি প্রস্তাব" else "Requested New User ID"
                    }
                )
            },
            visualTransformation = if (reqType == SecurityRequestType.PASSWORD_RESET) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(if (isBn) "অনুরোধের কারণ" else "Reason") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                val res = viewModel.submitSecurityChangeRequest(
                    userId = user.userId,
                    requestType = reqType,
                    requestedNewUserId = newVal.takeIf { reqType == SecurityRequestType.USER_ID_CHANGE },
                    requestedNewPassword = newVal.takeIf { reqType == SecurityRequestType.PASSWORD_RESET },
                    reason = reason
                )
                res.onSuccess {
                    newVal = ""
                    reason = ""
                    onShowMessage(if (isBn) "অনুরোধ পাঠানো হয়েছে (Pending Master Admin)" else "Request sent (Pending Master Admin)")
                }.onFailure { err ->
                    onShowMessage(err.message ?: "Error")
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isBn) "মাস্টার অ্যাডমিন অনুমোদনের অনুরোধ পাঠান" else "Request Master Admin Approval", color = Color.White, fontWeight = FontWeight.Bold)
        }

        if (uiState.securityRequests.isNotEmpty()) {
            Text(if (isBn) "আপনার অনুরোধের অবস্থা" else "Your Request History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            uiState.securityRequests.forEach { req ->
                SecurityRequestCard(req = req, isBn = isBn, isMasterAdmin = false, onApprove = {}, onReject = {})
            }
        }
    } else {
        // Student Quick Links
        Text(
            text = if (isBn) "শিক্ষার্থী পোর্টাল অ্যাক্সেস (${user.className} • রোল ${user.roll})" else "Student Portal Access (${user.className} • Roll ${user.roll})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    viewModel.closeModal()
                    viewModel.selectBottomTab(BottomTab.ACADEMIC)
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isBn) "রুটিন ও ফলাফল" else "Routine & Result")
            }
            FilledTonalButton(
                onClick = { viewModel.openModal(ActiveModal.ADMIT_CARD) },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isBn) "প্রবেশপত্র" else "Admit Card")
            }
        }
    }

    OutlinedButton(
        onClick = {
            viewModel.logout()
            onShowMessage(if (isBn) "লগআউট সম্পন্ন হয়েছে" else "Signed out successfully")
        },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.roseAccent),
        border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("logout_button")
    ) {
        Icon(Icons.Rounded.Logout, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (isBn) "লগআউট করুন" else "Sign Out", fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SecurityRequestsModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val isBn = uiState.isBangla
    if (!uiState.isMasterAdmin) {
        Text(if (isBn) "শুধুমাত্র মাস্টার অ্যাডমিন প্রবেশ করতে পারবেন।" else "Master Admin access required.", style = MaterialTheme.typography.bodyMedium)
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isBn) "অ্যাকাউন্ট নিরাপত্তা অনুরোধ" else "Account Security Requests",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = { viewModel.closeModal() }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
    }

    if (uiState.securityRequests.isEmpty()) {
        Text(
            text = if (isBn) "কোনো পাসওয়ার্ড বা ইউজার আইডি পরিবর্তনের অনুরোধ নেই।" else "No password or User ID change requests yet.",
            style = MaterialTheme.typography.bodyMedium
        )
    } else {
        uiState.securityRequests.forEach { req ->
            SecurityRequestCard(
                req = req,
                isBn = isBn,
                isMasterAdmin = uiState.isMasterAdmin,
                onApprove = {
                    viewModel.approveSecurityRequest(req.id).onSuccess {
                        onShowMessage(if (isBn) "অনুরোধ অনুমোদিত হয়েছে!" else "Request approved!")
                    }.onFailure { err -> onShowMessage(err.message ?: "Error") }
                },
                onReject = {
                    viewModel.rejectSecurityRequest(req.id).onSuccess {
                        onShowMessage(if (isBn) "অনুরোধ প্রত্যাখ্যাত হয়েছে" else "Request rejected")
                    }.onFailure { err -> onShowMessage(err.message ?: "Error") }
                }
            )
        }
    }
}

@Composable
private fun SecurityRequestCard(
    req: SecurityRequest,
    isBn: Boolean,
    isMasterAdmin: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val ext = LocalPortalColors.current
    val statusColor = when (req.status) {
        SecurityRequestStatus.PENDING -> AmberAccent
        SecurityRequestStatus.APPROVED -> ext.emerald
        SecurityRequestStatus.REJECTED -> ext.roseAccent
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isBn) req.requesterNameBn else req.requesterNameEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.14f)) {
                    Text(
                        text = if (isBn) req.status.labelBn else req.status.labelEn,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "${if (isBn) req.requesterRole.labelBn else req.requesterRole.labelEn} • ID: ${req.requesterUserId}",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
            Text(
                text = "${if (isBn) req.requestType.labelBn else req.requestType.labelEn}${req.requestedNewUserId?.let { " → $it" } ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text("${req.reason} • ${req.createdAt}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)

            if (isMasterAdmin && req.status == SecurityRequestStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.emerald),
                        modifier = Modifier.weight(1f).testTag("approve_req_${req.id}")
                    ) {
                        Text(if (isBn) "অনুমোদন" else "Approve", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.roseAccent),
                        modifier = Modifier.weight(1f).testTag("reject_req_${req.id}")
                    ) {
                        Text(if (isBn) "প্রত্যাখ্যান" else "Reject", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun UserManagementModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    if (!uiState.isMasterAdmin) {
        Text(if (isBn) "শুধুমাত্র মাস্টার অ্যাডমিন প্রবেশ করতে পারবেন।" else "Master Admin access required.", style = MaterialTheme.typography.bodyMedium)
        return
    }
    var resetTargetUid by remember { mutableStateOf<String?>(null) }
    var resetPasswordValue by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isBn) "ব্যবহারকারী ও ভূমিকা নিয়ন্ত্রণ" else "User & Role Management",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = { viewModel.closeModal() }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
    }

    uiState.managedAccounts.forEach { acc ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ext.subtleSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isBn) acc.displayNameBn else acc.displayNameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${if (isBn) acc.role.labelBn else acc.role.labelEn} • ID: ${acc.userId}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    if (acc.role != UserRole.MASTER_ADMIN) {
                        OutlinedButton(
                            onClick = {
                                viewModel.toggleAccountLock(acc.uid, !acc.isLocked).onSuccess {
                                    onShowMessage(if (!acc.isLocked) (if (isBn) "অ্যাকাউন্ট লক করা হয়েছে" else "Account locked") else (if (isBn) "অ্যাকাউন্ট আনলক হয়েছে" else "Account unlocked"))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(if (acc.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (acc.isLocked) (if (isBn) "আনলক" else "Unlock") else (if (isBn) "লক" else "Lock"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (acc.role != UserRole.MASTER_ADMIN) {
                    TextButton(
                        onClick = { resetTargetUid = if (resetTargetUid == acc.uid) null else acc.uid },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(if (isBn) "সরাসরি পাসওয়ার্ড রিসেট করুন" else "Reset Password Directly", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (resetTargetUid == acc.uid) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = resetPasswordValue,
                            onValueChange = { resetPasswordValue = it },
                            label = { Text(if (isBn) "নতুন পাসওয়ার্ড" else "New Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                viewModel.resetUserPasswordByMaster(acc.uid, resetPasswordValue).onSuccess {
                                    resetPasswordValue = ""
                                    resetTargetUid = null
                                    onShowMessage(if (isBn) "পাসওয়ার্ড রিসেট হয়েছে" else "Password reset successfully")
                                }.onFailure { err -> onShowMessage(err.message ?: "Error") }
                            }
                        ) {
                            Text(if (isBn) "সেভ" else "Save")
                        }
                    }
                }

                if (acc.role == UserRole.TEACHER) {
                    val p = acc.teacherPermissions
                    Text(if (isBn) "শিক্ষকের অনুমতিসমূহ:" else "Teacher Permissions:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = p.canManageRoutine,
                            onClick = { viewModel.updateTeacherPermissions(acc.uid, p.copy(canManageRoutine = !p.canManageRoutine)) },
                            label = { Text(if (isBn) "রুটিন" else "Routine", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = p.canManageSyllabus,
                            onClick = { viewModel.updateTeacherPermissions(acc.uid, p.copy(canManageSyllabus = !p.canManageSyllabus)) },
                            label = { Text(if (isBn) "সিলেবাস" else "Syllabus", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = p.canManageResult,
                            onClick = { viewModel.updateTeacherPermissions(acc.uid, p.copy(canManageResult = !p.canManageResult)) },
                            label = { Text(if (isBn) "ফলাফল" else "Result", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = p.canManageAdmitCard,
                            onClick = { viewModel.updateTeacherPermissions(acc.uid, p.copy(canManageAdmitCard = !p.canManageAdmitCard)) },
                            label = { Text(if (isBn) "প্রবেশপত্র" else "Admit", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuditLogModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    if (!uiState.isMasterAdmin) {
        Text(if (isBn) "শুধুমাত্র মাস্টার অ্যাডমিন প্রবেশ করতে পারবেন।" else "Master Admin access required.", style = MaterialTheme.typography.bodyMedium)
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isBn) "নিরাপত্তা ও অডিট লগ" else "Security & Audit Log",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = { viewModel.closeModal() }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
    }

    uiState.auditLogs.take(40).forEach { log ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ext.subtleSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(log.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(log.timestamp, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                }
                Text("${log.actorUserId} (${log.actorRole}) → ${log.target}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun ControlAdminLoginModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla

    // Default active: PANEL 1 — পরিচালক/প্রধান (UserRole.DIRECTOR)
    var selectedRole by remember { mutableStateOf(UserRole.DIRECTOR) }
    var userId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showChangeRequestForm by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }

    // Credential Change Request fields
    var reqUserId by remember { mutableStateOf("") }
    var reqType by remember { mutableStateOf(SecurityRequestType.PASSWORD_RESET) }
    var reqNewUserId by remember { mutableStateOf("") }
    var reqNewPassword by remember { mutableStateOf("") }
    var reqReason by remember { mutableStateOf("") }
    var reqFeedback by remember { mutableStateOf<String?>(null) }

    // Header
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "এডমিন ও শিক্ষক লগইন" else "Admin & Teacher Login",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isBn) "${uiState.schoolConfig.schoolShortNameBn} পোর্টাল" else "${uiState.schoolConfig.schoolShortNameEn} Portal",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = { viewModel.closeModal() },
            modifier = Modifier.testTag("control_login_close_button")
        ) {
            Icon(Icons.Rounded.Close, contentDescription = if (isBn) "বন্ধ করুন" else "Close")
        }
    }

    // 3 Selectable Role Cards
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val roleCards = listOf(
            Triple(
                UserRole.MASTER_ADMIN,
                "MASTER",
                if (isBn) "মাস্টার এডমিন" else "Master Admin"
            ) to (if (isBn) "সর্বোচ্চ নিয়ন্ত্রণ" else "Super Control"),
            Triple(
                UserRole.DIRECTOR,
                "PANEL 1",
                if (isBn) "পরিচালক/প্রধান" else "Director/Head"
            ) to (if (isBn) "প্রতিষ্ঠান ও অর্থ" else "Campus & Finance"),
            Triple(
                UserRole.TEACHER,
                "PANEL 2",
                if (isBn) "শিক্ষক প্যানেল" else "Teacher Panel"
            ) to (if (isBn) "রুটিন ও ফলাফল" else "Routine & Result")
        )

        roleCards.forEach { (triple, subtitle) ->
            val (role, badge, title) = triple
            val isSelected = selectedRole == role
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) DeepNavy else ext.subtleSurface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) DeepNavy else ext.cardBorder
                ),
                shadowElevation = if (isSelected) 3.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        selectedRole = role
                        viewModel.clearAuthError()
                    }
                    .testTag("control_role_card_${role.name.lowercase()}")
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
                            text = badge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        color = if (isSelected) Color.White.copy(alpha = 0.80f) else ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Dynamic Role Info Banner (no hardcoded Master Admin ID or password exposed)
    val (bannerTitle, bannerBody) = when (selectedRole) {
        UserRole.MASTER_ADMIN -> Pair(
            if (isBn) "MASTER — মাস্টার এডমিন (সর্বোচ্চ নিয়ন্ত্রণ)" else "MASTER — Master Admin (Super Control)",
            if (isBn) {
                "সকল প্যানেল অ্যাক্সেস, সিস্টেম সিকিউরিটি কন্ট্রোল, পরিচালক ও শিক্ষকদের অনুমোদন এবং প্রাতিষ্ঠানিক ডেটাবেজ ম্যানেজমেন্ট।"
            } else {
                "Full system authority across all panels, security approvals, user lock controls, and institutional database governance."
            }
        )
        UserRole.DIRECTOR -> Pair(
            if (isBn) "PANEL 1 — পরিচালক / প্রধান শিক্ষক" else "PANEL 1 — Director / Head Teacher",
            if (isBn) {
                "প্রতিষ্ঠান পরিচালনা, শিক্ষক ডিরেক্টরি, আর্থিক হিসাব ও ওয়েবসাইট কনটেন্ট আপডেট। আইডি/পাসওয়ার্ড পরিবর্তনে মাস্টার এডমিন অনুমোদন প্রয়োজন।"
            } else {
                "Campus operations, faculty directory, financial ledger, and website content updates. Credential changes require Master Admin approval."
            }
        )
        else -> Pair(
            if (isBn) "PANEL 2 — শিক্ষক প্যানেল" else "PANEL 2 — Teacher Portal",
            if (isBn) {
                "অ্যাকাডেমিক রুটিন, সিলেবাস, নোটিশ, উপস্থিতি ও ফলাফল পরিচালনা। আইডি বা পাসওয়ার্ড পরিবর্তন মাস্টার এডমিনের অনুমোদন সাপেক্ষ।"
            } else {
                "Manage academic routines, syllabus, notices, attendance, and grades. Credential updates are strictly gated by Master Admin approval."
            }
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ext.softBlueCard,
        border = BorderStroke(1.dp, ext.softBlueBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = bannerTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = bannerBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    // Security Notice Banner
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SoftAmberTint,
        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = BurntOrange,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isBn) {
                    "নিরাপত্তা নীতি: ইউজার আইডি ও পাসওয়ার্ড সম্পূর্ণ ব্যক্তিগত ও সুরক্ষিত।"
                } else {
                    "Security Policy: User IDs and passwords are strictly private and protected."
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary
            )
        }
    }

    if (!showChangeRequestForm) {
        OutlinedTextField(
            value = userId,
            onValueChange = {
                userId = it
                viewModel.clearAuthError()
            },
            label = { Text(if (isBn) "ইউজার আইডি (User ID) *" else "User ID *") },
            placeholder = { Text(if (isBn) "আপনার ইউজার আইডি লিখুন" else "Enter your User ID") },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("control_login_userid_input")
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                viewModel.clearAuthError()
            },
            label = { Text(if (isBn) "পাসওয়ার্ড দিন *" else "Enter Password *") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (isBn) "পাসওয়ার্ড দেখুন/লুকান" else "Toggle password visibility"
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("control_login_password_input")
        )

        if (!uiState.authErrorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.softRoseCard,
                border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.authErrorMessage,
                    color = ext.roseAccent,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Quick Links Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isBn) "পাসওয়ার্ড বা আইডি পরিবর্তন করতে চান?" else "Need to change ID or password?",
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    reqUserId = userId
                    reqFeedback = null
                    showChangeRequestForm = true
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("control_master_approval_link")
            ) {
                Text(
                    text = if (isBn) "মাস্টার এডমিন অনুমোদন অনুরোধ" else "Request Master Admin Approval",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.orangeAction,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val roleLoginLabel = when (selectedRole) {
            UserRole.MASTER_ADMIN -> if (isBn) "মাস্টার এডমিন হিসেবে লগইন করুন" else "Login as Master Admin"
            UserRole.DIRECTOR -> if (isBn) "পরিচালক/প্রধান হিসেবে লগইন করুন" else "Login as Director / Head"
            else -> if (isBn) "শিক্ষক প্যানেল হিসেবে লগইন করুন" else "Login as Teacher Panel"
        }

        Button(
            onClick = {
                viewModel.loginForAdminPanel(selectedRole, userId, password)
                    .onSuccess { acc ->
                        onShowMessage(
                            if (isBn) "স্বাগতম, ${acc.displayNameBn}! কন্ট্রোল প্যানেল সক্রিয় হয়েছে।" else "Welcome, ${acc.displayNameEn}! Control Panel active."
                        )
                    }
            },
            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("control_login_submit_button")
        ) {
            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = roleLoginLabel, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(color = ext.cardBorder)

        GoogleSignInButton(
            onAuthSuccess = {
                googleError = null
                val fbUser = Firebase.auth.currentUser
                viewModel.completeGoogleSignInLogin(fbUser?.email, fbUser?.displayName)
                    .onSuccess { acc ->
                        onShowMessage(
                            if (isBn) "Google অ্যাকাউন্ট দিয়ে প্রবেশ সফল: ${acc.displayNameBn}" else "Signed in with Google: ${acc.displayNameEn}"
                        )
                    }
                    .onFailure { err ->
                        googleError = err.message
                    }
            },
            onAuthError = { msg -> googleError = msg },
            labelText = if (isBn) "Google অ্যাকাউন্ট দিয়ে সরাসরি প্রবেশ করুন" else "Sign in directly with Google Account",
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
    } else {
        // Inline Master Admin Approval Request View
        OutlinedTextField(
            value = reqUserId,
            onValueChange = { reqUserId = it },
            label = { Text(if (isBn) "বর্তমান ইউজার আইডি *" else "Current User ID *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecurityRequestType.entries.forEach { t ->
                FilterChip(
                    selected = reqType == t,
                    onClick = { reqType = t },
                    label = { Text(if (isBn) t.labelBn else t.labelEn) }
                )
            }
        }
        if (reqType == SecurityRequestType.PASSWORD_RESET) {
            OutlinedTextField(
                value = reqNewPassword,
                onValueChange = { reqNewPassword = it },
                label = { Text(if (isBn) "প্রস্তাবিত নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *" else "Requested New Password (min 6 chars) *") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = reqNewUserId,
                onValueChange = { reqNewUserId = it },
                label = { Text(if (isBn) "প্রস্তাবিত নতুন ইউজার আইডি *" else "Requested New User ID *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = reqReason,
            onValueChange = { reqReason = it },
            label = { Text(if (isBn) "কারণ লিখুন" else "Reason") },
            modifier = Modifier.fillMaxWidth()
        )

        reqFeedback?.let { msg ->
            Text(msg, style = MaterialTheme.typography.bodySmall, color = ext.emerald, fontWeight = FontWeight.Bold)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showChangeRequestForm = false },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isBn) "লগইনে ফিরে যান" else "Back to Login")
            }
            Button(
                onClick = {
                    viewModel.submitSecurityChangeRequest(
                        userId = reqUserId,
                        requestType = reqType,
                        requestedNewUserId = reqNewUserId.takeIf { reqType == SecurityRequestType.USER_ID_CHANGE },
                        requestedNewPassword = reqNewPassword.takeIf { reqType == SecurityRequestType.PASSWORD_RESET },
                        reason = reqReason
                    ).onSuccess {
                        reqFeedback = if (isBn) {
                            "অনুরোধ জমা হয়েছে (Pending)। মাস্টার এডমিন অনুমোদন করলে কার্যকর হবে।"
                        } else {
                            "Request submitted (Pending Master Admin approval)."
                        }
                        onShowMessage(reqFeedback!!)
                    }.onFailure { err ->
                        reqFeedback = err.message
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isBn) "অনুরোধ পাঠান" else "Submit Request", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

