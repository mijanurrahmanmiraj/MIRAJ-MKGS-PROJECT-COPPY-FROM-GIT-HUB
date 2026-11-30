package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.*
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel

@Composable
fun SchoolSetupModalContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onPickSchoolLogo: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla

    if (!uiState.isMasterAdmin) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isBn) "মাস্টার অ্যাডমিন অনুমতি প্রয়োজন" else "Master Admin Required",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = { viewModel.closeModal() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Close, contentDescription = if (isBn) "বন্ধ করুন" else "Close")
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ext.softRoseCard,
            border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isBn) {
                    "শুধুমাত্র মাস্টার অ্যাডমিন স্কুলের নাম, লোগো, কোড ও হোয়াইট-লেবেল সেটিংস পরিবর্তন করতে পারবেন।"
                } else {
                    "Only Master Admin can reconfigure school name, logo, code prefix, and white-label settings."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ext.roseAccent,
                modifier = Modifier.padding(14.dp)
            )
        }
        return
    }

    val cfg = uiState.schoolConfig
    val prin = uiState.principalInfo
    val contact = uiState.contactInfo
    val hero = uiState.heroInfo

    var shortNameBn by remember(cfg) { mutableStateOf(cfg.schoolShortNameBn) }
    var shortNameEn by remember(cfg) { mutableStateOf(cfg.schoolShortNameEn) }
    var fullNameBn by remember(cfg) { mutableStateOf(cfg.schoolFullNameBn) }
    var fullNameEn by remember(cfg) { mutableStateOf(cfg.schoolFullNameEn) }
    var codePrefix by remember(cfg) { mutableStateOf(cfg.schoolCodePrefix) }
    var locationBn by remember(cfg) { mutableStateOf(cfg.locationShortBn) }
    var locationEn by remember(cfg) { mutableStateOf(cfg.locationShortEn) }
    var eiinNumber by remember(cfg) { mutableStateOf(cfg.eiinNumber) }
    var establishedYear by remember(cfg) { mutableStateOf(cfg.establishedYear) }

    var heroTaglineBn by remember(hero) { mutableStateOf(hero.taglineBn) }
    var heroTaglineEn by remember(hero) { mutableStateOf(hero.taglineEn) }
    var principalNameBn by remember(prin) { mutableStateOf(prin.nameBn) }
    var principalNameEn by remember(prin) { mutableStateOf(prin.nameEn) }
    var principalDesBn by remember(prin) { mutableStateOf(prin.designationBn) }
    var principalDesEn by remember(prin) { mutableStateOf(prin.designationEn) }

    var addressBn by remember(contact) { mutableStateOf(contact.addressBn) }
    var addressEn by remember(contact) { mutableStateOf(contact.addressEn) }
    var officePhone by remember(contact) { mutableStateOf(contact.officePhone) }
    var hotline by remember(contact) { mutableStateOf(contact.hotline) }
    var emergencyHelpline by remember(contact) { mutableStateOf(contact.emergencyHelpline) }
    var email by remember(contact) { mutableStateOf(contact.email) }
    var hoursBn by remember(contact) { mutableStateOf(contact.hoursBn) }
    var hoursEn by remember(contact) { mutableStateOf(contact.hoursEn) }

    var bkashNumber by remember(cfg) { mutableStateOf(cfg.bkashNumber) }
    var nagadNumber by remember(cfg) { mutableStateOf(cfg.nagadNumber) }
    var rocketNumber by remember(cfg) { mutableStateOf(cfg.rocketNumber) }

    var syncTemplatesAndBanner by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Header
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isBn) "যেকোনো স্কুল সেটআপ (White-Label)" else "Universal School Setup",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isBn) {
                    "নাম, লোগো, কোড, মার্চেন্ট নম্বর ও তথ্য বদলে যেকোনো প্রতিষ্ঠানের জন্য অ্যাপ প্রস্তুত করুন"
                } else {
                    "Rebrand the entire portal, PDFs, ID cards & SMS for any school"
                },
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
        }
        IconButton(
            onClick = { viewModel.closeModal() },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("school_setup_close_button")
        ) {
            Icon(Icons.Rounded.Close, contentDescription = if (isBn) "বন্ধ করুন" else "Close")
        }
    }

    // Active Identity Pill
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ext.emeraldTint,
        border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DomainVerification,
                contentDescription = null,
                tint = ext.emerald,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = if (isBn) {
                    "সক্রিয় প্রতিষ্ঠান: ${cfg.schoolFullNameBn} (${cfg.safeCodePrefix})"
                } else {
                    "Active Institution: ${cfg.schoolFullNameEn} (${cfg.safeCodePrefix})"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ext.emerald,
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Card 1: School Identity & Logo
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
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
                Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (isBn) "১. প্রতিষ্ঠানের নাম, কোড ও লোগো" else "1. School Identity, Code & Logo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // School Logo Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!cfg.customLogoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = cfg.customLogoUri,
                        contentDescription = if (isBn) "স্কুল লোগো" else "Custom school logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_school_icon_fg),
                        contentDescription = if (isBn) "ডিফল্ট লোগো" else "Default school emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.dp, ext.cardBorder, CircleShape)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickSchoolLogo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pick_school_logo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "নতুন স্কুল লোগো নির্বাচন করুন" else "Choose School Logo")
                    }
                    if (!cfg.customLogoUri.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                viewModel.updateSchoolLogoPhoto(null).onSuccess {
                                    onShowMessage(if (isBn) "ডিফল্ট লোগো ফিরিয়ে আনা হয়েছে" else "Logo reset to default")
                                }
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "ডিফল্ট লোগো ব্যবহার করুন" else "Reset to Default Emblem")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = shortNameBn,
                onValueChange = { shortNameBn = it; validationError = null },
                label = { Text(if (isBn) "সংক্ষিপ্ত নাম (বাংলা) *" else "Short Name (Bangla) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("setup_short_name_bn")
            )
            OutlinedTextField(
                value = shortNameEn,
                onValueChange = { shortNameEn = it; validationError = null },
                label = { Text(if (isBn) "সংক্ষিপ্ত নাম (English) *" else "Short Name (English) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("setup_short_name_en")
            )
            OutlinedTextField(
                value = fullNameBn,
                onValueChange = { fullNameBn = it; validationError = null },
                label = { Text(if (isBn) "পূর্ণ নাম (বাংলা) *" else "Full Name (Bangla) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("setup_full_name_bn")
            )
            OutlinedTextField(
                value = fullNameEn,
                onValueChange = { fullNameEn = it; validationError = null },
                label = { Text(if (isBn) "পূর্ণ নাম (English) *" else "Full Name (English) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("setup_full_name_en")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = codePrefix,
                    onValueChange = { codePrefix = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(10) },
                    label = { Text(if (isBn) "কোড প্রিফিক্স (যেমন: DIHS)" else "Code Prefix") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("setup_code_prefix")
                )
                OutlinedTextField(
                    value = eiinNumber,
                    onValueChange = { eiinNumber = it.take(20) },
                    label = { Text("EIIN") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = establishedYear,
                    onValueChange = { establishedYear = it.take(10) },
                    label = { Text(if (isBn) "স্থাপিত" else "Est.") },
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = locationBn,
                    onValueChange = { locationBn = it },
                    label = { Text(if (isBn) "শহর / জেলা (বাংলা)" else "City / District (Bn)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = locationEn,
                    onValueChange = { locationEn = it },
                    label = { Text(if (isBn) "শহর / জেলা (English)" else "City / District (En)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Card 2: Hero Tagline, Principal & Contact
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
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
                Icon(Icons.Rounded.ContactMail, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (isBn) "২. ব্যানার, অধ্যক্ষ ও ক্যাম্পাস যোগাযোগ" else "2. Banner, Principal & Campus Contact",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = heroTaglineBn,
                onValueChange = { heroTaglineBn = it },
                label = { Text(if (isBn) "হিরো ট্যাগলাইন (বাংলা)" else "Hero Tagline (Bangla)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = heroTaglineEn,
                onValueChange = { heroTaglineEn = it },
                label = { Text(if (isBn) "হিরো ট্যাগলাইন (English)" else "Hero Tagline (English)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = principalNameBn,
                    onValueChange = { principalNameBn = it },
                    label = { Text(if (isBn) "অধ্যক্ষের নাম (বাংলা)" else "Principal (Bn)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = principalNameEn,
                    onValueChange = { principalNameEn = it },
                    label = { Text(if (isBn) "অধ্যক্ষের নাম (English)" else "Principal (En)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = principalDesBn,
                onValueChange = { principalDesBn = it },
                label = { Text(if (isBn) "অধ্যক্ষের পদবি (বাংলা)" else "Principal Title (Bn)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = principalDesEn,
                onValueChange = { principalDesEn = it },
                label = { Text(if (isBn) "অধ্যক্ষের পদবি (English)" else "Principal Title (En)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = addressBn,
                onValueChange = { addressBn = it },
                label = { Text(if (isBn) "পূর্ণ ঠিকানা (বাংলা)" else "Address (Bangla)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = addressEn,
                onValueChange = { addressEn = it },
                label = { Text(if (isBn) "পূর্ণ ঠিকানা (English)" else "Address (English)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = officePhone,
                    onValueChange = { officePhone = it },
                    label = { Text(if (isBn) "অফিস ফোন" else "Office Phone") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hotline,
                    onValueChange = { hotline = it },
                    label = { Text(if (isBn) "হটলাইন" else "Hotline") },
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = emergencyHelpline,
                    onValueChange = { emergencyHelpline = it },
                    label = { Text(if (isBn) "জরুরি হেল্পলাইন" else "Emergency") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (isBn) "অফিশিয়াল ইমেইল" else "Official Email") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = hoursBn,
                onValueChange = { hoursBn = it },
                label = { Text(if (isBn) "অফিস সময়সূচি (বাংলা)" else "Office Hours (Bangla)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hoursEn,
                onValueChange = { hoursEn = it },
                label = { Text(if (isBn) "অফিস সময়সূচি (English)" else "Office Hours (English)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Card 3: Mobile Fee Merchant Numbers & Auto-Sync
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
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
                Icon(Icons.Rounded.Payments, contentDescription = null, tint = ext.emerald)
                Text(
                    text = if (isBn) "৩. ফি পেমেন্ট মার্চেন্ট নম্বর ও অটো-সিঙ্ক" else "3. Payment Merchant Numbers & Auto-Sync",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = bkashNumber,
                onValueChange = { bkashNumber = it },
                label = { Text("bKash Merchant / Office No") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nagadNumber,
                onValueChange = { nagadNumber = it },
                label = { Text("Nagad Merchant / Office No") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = rocketNumber,
                onValueChange = { rocketNumber = it },
                label = { Text("Rocket Merchant / Office No") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "হিরো ব্যানার ও SMS টেমপ্লেট অটো-আপডেট" else "Auto-Sync Hero Banner & SMS Templates",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isBn) "নতুন স্কুলের নাম অনুযায়ী স্বাগতম ব্যানার ও SMS বার্তা স্বয়ংক্রিয়ভাবে আপডেট হবে" else "Automatically refreshes hero welcome title, principal message, and parent SMS sender/templates",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                }
                Switch(
                    checked = syncTemplatesAndBanner,
                    onCheckedChange = { syncTemplatesAndBanner = it }
                )
            }
        }
    }

    if (!validationError.isNullOrBlank()) {
        Text(
            text = validationError!!,
            style = MaterialTheme.typography.bodySmall,
            color = ext.roseAccent,
            fontWeight = FontWeight.SemiBold
        )
    }

    Button(
        onClick = {
            viewModel.updateSchoolConfig(
                schoolShortNameBn = shortNameBn,
                schoolShortNameEn = shortNameEn,
                schoolFullNameBn = fullNameBn,
                schoolFullNameEn = fullNameEn,
                schoolCodePrefix = codePrefix,
                locationShortBn = locationBn,
                locationShortEn = locationEn,
                eiinNumber = eiinNumber,
                establishedYear = establishedYear,
                bkashNumber = bkashNumber,
                nagadNumber = nagadNumber,
                rocketNumber = rocketNumber,
                principalNameBn = principalNameBn,
                principalNameEn = principalNameEn,
                principalDesignationBn = principalDesBn,
                principalDesignationEn = principalDesEn,
                addressBn = addressBn,
                addressEn = addressEn,
                officePhone = officePhone,
                hotline = hotline,
                emergencyHelpline = emergencyHelpline,
                email = email,
                hoursBn = hoursBn,
                hoursEn = hoursEn,
                heroTaglineBn = heroTaglineBn,
                heroTaglineEn = heroTaglineEn,
                syncTemplatesAndBanner = syncTemplatesAndBanner
            ).onSuccess {
                onShowMessage(
                    if (isBn) "প্রতিষ্ঠানের তথ্য ও ব্র্যান্ডিং সফলভাবে আপডেট হয়েছে!"
                    else "School branding & configuration saved!"
                )
            }.onFailure { err ->
                validationError = err.message ?: "Failed to save school configuration"
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("save_school_setup_button")
    ) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isBn) "সেভ ও সম্পূর্ণ অ্যাপে প্রয়োগ করুন" else "Save & Apply School Setup",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}
