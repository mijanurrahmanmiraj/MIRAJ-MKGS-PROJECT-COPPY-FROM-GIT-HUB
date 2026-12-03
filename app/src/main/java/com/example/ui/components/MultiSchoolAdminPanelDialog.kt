package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AdminPanelTier
import com.example.model.AppRole
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.LocalPortalColors

@Composable
fun MultiSchoolAdminPanelDialog(
    isBangla: Boolean,
    firebaseRole: AppRole,
    activePanelTier: AdminPanelTier?,
    panelOverrideRole: AppRole?,
    verifiedCredentialUserId: String?,
    authError: String?,
    onSelectPanelLogin: (tier: AdminPanelTier, userId: String, password: String) -> Boolean,
    onResetPanelOverride: () -> Unit,
    onLockApp: () -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalPortalColors.current
    var selectedTier by remember(activePanelTier) {
        mutableStateOf(activePanelTier ?: AdminPanelTier.MASTER_ADMIN)
    }
    var userId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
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
                                text = if (isBangla) "৩-স্তর অ্যাডমিন প্যানেল" else "3-Tier Admin Control Panels",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBangla) {
                                    "Master Admin, Panel 1 ও Panel 2 প্রবেশাধিকার"
                                } else {
                                    "Switch or verify Master Admin, Panel 1 & Panel 2"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_panel_dialog_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // Active Verified Session Badge
                if (activePanelTier != null && !verifiedCredentialUserId.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ext.emeraldTint,
                        border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) {
                                        "সক্রিয়: ${activePanelTier.titleBn} ($verifiedCredentialUserId)"
                                    } else {
                                        "Active: ${activePanelTier.titleEn} ($verifiedCredentialUserId)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldGreen
                                )
                                Text(
                                    text = if (isBangla) {
                                        "স্কুল-ভিত্তিক আলাদা ফাইল ও রোল সুরক্ষা সক্রিয়"
                                    } else {
                                        "Per-school separate file & role isolation active"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                        }
                    }
                }

                // 3 Selectable Panel Cards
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
                            shadowElevation = if (isSelected) 3.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedTier = tier
                                    onClearError()
                                }
                                .testTag("admin_tier_card_${tier.name.lowercase()}")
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

                // Selected Panel Description Banner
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
                            text = "${selectedTier.badge} — ${if (isBangla) selectedTier.titleBn else selectedTier.titleEn}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = when (selectedTier) {
                                AdminPanelTier.MASTER_ADMIN -> if (isBangla) {
                                    "সব স্কুল যোগ ও পরিচালনা, পরিচালক নিয়োগ এবং যেকোনো প্যানেলে প্রবেশাধিকার।"
                                } else {
                                    "Create & manage all schools, assign Porichalok directors, and unlock all admin panels."
                                }
                                AdminPanelTier.PANEL_1_DIRECTOR -> if (isBangla) {
                                    "পরিচালক / প্রধান শিক্ষক প্যানেল: ১৫–২০+ শিক্ষক অ্যাডমিন ও স্কুলের সকল তথ্য ও এক্সপোর্ট নিয়ন্ত্রণ।"
                                } else {
                                    "Director / Head Teacher panel: manage 15–20+ Teacher Admins, students, attendance & per-school exports."
                                }
                                AdminPanelTier.PANEL_2_TEACHER -> if (isBangla) {
                                    "শিক্ষক প্যানেল: ক্যামেরা আইডি কার্ড স্ক্যান, উপস্থিতি ও অটোমেটিক প্যারেন্ট SIM SMS পরিচালনা।"
                                } else {
                                    "Teacher portal: scan student ID cards with camera, log attendance, and send auto SIM SMS to parents."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // User ID Input
                OutlinedTextField(
                    value = userId,
                    onValueChange = {
                        userId = it
                        onClearError()
                    },
                    label = { Text(if (isBangla) "ইউজার আইডি (User ID) *" else "User ID *") },
                    placeholder = { Text(if (isBangla) "আপনার ইউজার আইডি দিন" else "Enter panel User ID") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_panel_userid_input")
                )

                // Password Input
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
                        onDone = {
                            if (onSelectPanelLogin(selectedTier, userId, password)) {
                                onDismiss()
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_panel_password_input")
                )

                if (!authError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.softRoseCard,
                        border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_panel_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = ext.roseAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = authError,
                                color = ext.roseAccent,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (onSelectPanelLogin(selectedTier, userId, password)) {
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("admin_panel_login_button")
                ) {
                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBangla) {
                            "${selectedTier.titleBn} প্যানেলে প্রবেশ করুন"
                        } else {
                            "Unlock ${selectedTier.titleEn}"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (panelOverrideRole != null) {
                    OutlinedButton(
                        onClick = {
                            onResetPanelOverride()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("reset_panel_override_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBangla) {
                                "ডিফল্ট রোলে ফিরে যান (${firebaseRole.labelBn})"
                            } else {
                                "Return to Default Role (${firebaseRole.labelEn})"
                            }
                        )
                    }
                }

                HorizontalDivider(color = ext.cardBorder)

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onLockApp()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.roseAccent),
                    border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dialog_lock_app_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBangla) "অ্যাপ লক করুন (মাস্টার পাসকোড)" else "Lock App (Master Passcode Gate)",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
