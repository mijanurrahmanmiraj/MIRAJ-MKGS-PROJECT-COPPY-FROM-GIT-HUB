package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.*
import com.example.ui.theme.LocalPortalColors
import com.example.viewmodel.PortalUiState

@Composable
fun PortalTopHeader(
    uiState: PortalUiState,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onThemeToggle: () -> Unit,
    onLockToggle: () -> Unit,
    onControlClick: () -> Unit,
    onLanguageToggle: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAuthClick: () -> Unit,
    onSelectPortalMode: (PortalMode) -> Unit,
    onOpenMultiSchoolCloud: (() -> Unit)? = null,
    canSwitchSchool: Boolean = false,
    onOpenSchoolPicker: (() -> Unit)? = null
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            // Primary Top Bar Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("drawer_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = if (isBn) "মেনু ড্রয়ার" else "Menu drawer",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // School emblem/logo
                val logoModifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, ext.cardBorder, CircleShape)
                com.example.util.SchoolLogoImage(
                    logoUri = uiState.schoolConfig.customLogoUri,
                    codePrefix = uiState.schoolConfig.schoolCodePrefix,
                    contentDescription = if (isBn) "স্কুল লোগো" else "School emblem",
                    contentScale = ContentScale.Crop,
                    modifier = logoModifier
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (canSwitchSchool && onOpenSchoolPicker != null) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenSchoolPicker)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("top_header_school_title_button")
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isBn) uiState.schoolConfig.schoolShortNameBn else uiState.schoolConfig.schoolShortNameEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (canSwitchSchool && onOpenSchoolPicker != null) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = if (isBn) "স্কুল পরিবর্তন করুন" else "Switch school",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = if (canSwitchSchool && onOpenSchoolPicker != null) {
                            if (isBn) "ট্যাপ করে স্কুল বদলান" else "Tap to switch school"
                        } else {
                            if (isBn) "স্মার্ট ক্যাম্পাস পোর্টাল" else "Smart Campus Portal"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (canSwitchSchool && onOpenSchoolPicker != null) MaterialTheme.colorScheme.primary else ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Search Icon
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("top_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = if (isBn) "খুঁজুন" else "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Dark / Light Theme Toggle
                IconButton(
                    onClick = onThemeToggle,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isBn) "থিম পরিবর্তন" else "Toggle theme",
                        tint = if (uiState.isDarkTheme) ext.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Notification Bell with Unread Badge
                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .size(40.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = if (isBn) "নোটিফিকেশন" else "Notifications",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (uiState.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 5.dp, end = 5.dp)
                                .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                .clip(CircleShape)
                                .background(ext.orangeAction)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = uiState.unreadCount.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // User Profile Avatar
                Image(
                    painter = painterResource(id = R.drawable.img_student_avatar),
                    contentDescription = if (isBn) "ব্যবহারকারীর প্রোফাইল" else "User profile avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape)
                        .clickable(onClick = onProfileClick)
                        .testTag("top_profile_avatar")
                )
            }

            HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.7f), thickness = 0.75.dp)

            // Action Utility Strip (Lock/Admin + কন্ট্রোল pill + Login/Account pill + ENG toggle + Portal Mode switcher)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // One-Touch App Lock Icon Button
                Surface(
                    shape = CircleShape,
                    color = ext.softRoseCard,
                    border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onLockToggle)
                        .testTag("lock_admin_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = if (isBn) "অ্যাপ লক করুন (One-Touch Lock)" else "Lock App (One-Touch Lock)",
                            tint = ext.roseAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // "কন্ট্রোল" (Control) Pill Button
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (uiState.isControlMode && uiState.isStaffOrAdmin) ext.navyAction else ext.subtleSurface,
                    border = BorderStroke(1.dp, if (uiState.isControlMode && uiState.isStaffOrAdmin) ext.navyAction else ext.cardBorder),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onControlClick)
                        .testTag("control_pill_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = if (uiState.isControlMode && uiState.isStaffOrAdmin) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isBn) "কন্ট্রোল" else "Control",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (uiState.isControlMode && uiState.isStaffOrAdmin) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (onOpenMultiSchoolCloud != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.emeraldTint,
                        border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenMultiSchoolCloud)
                            .testTag("open_multi_school_cloud_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Domain,
                                contentDescription = null,
                                tint = ext.emerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isBn) "মাল্টি-স্কুল" else "Multi-School",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ext.emerald,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (canSwitchSchool && onOpenSchoolPicker != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenSchoolPicker)
                            .testTag("top_select_school_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isBn) "স্কুল বদলান" else "Switch School",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Login / Authenticated Account Pill
                val loggedUser = uiState.currentUser
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (loggedUser != null) ext.emeraldTint else ext.orangeAction.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (loggedUser != null) ext.emerald.copy(alpha = 0.45f) else ext.orangeAction.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onAuthClick)
                        .testTag("top_login_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (loggedUser != null) Icons.Rounded.VerifiedUser else Icons.Rounded.Login,
                            contentDescription = null,
                            tint = if (loggedUser != null) ext.emerald else ext.orangeAction,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (loggedUser != null) {
                                if (isBn) loggedUser.role.labelBn else loggedUser.role.labelEn
                            } else {
                                if (isBn) "লগইন" else "Sign In"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (loggedUser != null) ext.emerald else ext.orangeAction,
                            maxLines = 1
                        )
                    }
                }

                // "ENG" / "বাংলা" Language Switcher Button
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.softBlueCard,
                    border = BorderStroke(1.dp, ext.softBlueBorder),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onLanguageToggle)
                        .testTag("language_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isBn) "ENG" else "বাংলা",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                VerticalDivider(
                    modifier = Modifier.height(20.dp),
                    thickness = 1.dp,
                    color = ext.cardBorder
                )

                // Portal Mode Switcher Label + Pills
                Text(
                    text = if (isBn) "পোর্টাল মোড:" else "Portal Mode:",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                    fontWeight = FontWeight.SemiBold
                )

                PortalMode.entries.forEach { mode ->
                    val selected = uiState.portalMode == mode
                    val isLockedMode = (mode == PortalMode.ADMIN || mode == PortalMode.TEACHER) && !uiState.isStaffOrAdmin
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) ext.navyAction else ext.subtleSurface,
                        label = "mode_bg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) Color.White else if (isLockedMode) ext.mutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "mode_fg"
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = bgColor,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ext.navyAction else ext.cardBorder
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectPortalMode(mode) }
                            .testTag("portal_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isLockedMode) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = if (isBn) "লক করা" else "Locked",
                                    tint = textColor,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = if (isBn) mode.labelBn else mode.labelEn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PortalBottomBar(
    selectedTab: BottomTab,
    isBangla: Boolean,
    onSelectTab: (BottomTab) -> Unit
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
            BottomTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val (activeIcon, inactiveIcon) = bottomTabIcons(tab)
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) ext.activeNavPill else Color.Transparent,
                    label = "nav_pill"
                )
                val tintColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else ext.mutedText,
                    label = "nav_tint"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 3.dp)
                        .testTag("bottom_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pillColor)
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) activeIcon else inactiveIcon,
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

private fun bottomTabIcons(tab: BottomTab): Pair<ImageVector, ImageVector> = when (tab) {
    BottomTab.HOME -> Icons.Rounded.Home to Icons.Outlined.Home
    BottomTab.ACADEMIC -> Icons.Rounded.MenuBook to Icons.Outlined.MenuBook
    BottomTab.TEACHERS -> Icons.Rounded.School to Icons.Outlined.School
    BottomTab.STUDENTS -> Icons.Rounded.Groups to Icons.Outlined.Groups
    BottomTab.ADMISSION_FEES -> Icons.Rounded.Payments to Icons.Outlined.Payments
    BottomTab.NOTICE -> Icons.Rounded.Campaign to Icons.Outlined.Campaign
}

@Composable
fun PortalNavigationDrawerContent(
    uiState: PortalUiState,
    onSelectTab: (BottomTab) -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    onAuthClick: () -> Unit,
    onLogout: () -> Unit,
    onLockApp: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onShareApp: () -> Unit,
    onShowMessage: (String) -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenMultiSchoolCloud: (() -> Unit)? = null,
    canSwitchSchool: Boolean = false,
    onOpenSchoolPicker: (() -> Unit)? = null
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val loggedUser = uiState.currentUser
    val profile = uiState.studentProfile

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.widthIn(max = 310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Drawer Header with Avatar + Blood Group Badge + Identity Pills
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.navyAction,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(54.dp)) {
                            if (!profile.photoUri.isNullOrBlank() && loggedUser != null) {
                                coil.compose.AsyncImage(
                                    model = profile.photoUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                            } else if (loggedUser?.role == UserRole.STUDENT) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_student_avatar),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                            } else {
                                com.example.util.SchoolLogoImage(
                                    logoUri = uiState.schoolConfig.customLogoUri,
                                    codePrefix = uiState.schoolConfig.schoolCodePrefix,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ext.roseAccent,
                                border = BorderStroke(1.dp, Color.White),
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text(
                                    text = profile.bloodGroup,
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (loggedUser != null) {
                                    if (isBn) loggedUser.displayNameBn else loggedUser.displayNameEn
                                } else {
                                    if (isBn) "${uiState.schoolConfig.schoolShortNameBn} পোর্টাল" else "${uiState.schoolConfig.schoolShortNameEn} Portal"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (loggedUser != null) {
                                    "${if (isBn) loggedUser.role.labelBn else loggedUser.role.labelEn} • ${loggedUser.userId}"
                                } else {
                                    uiState.googleUserEmail ?: if (isBn) "অতিথি মোড • লগইন করুন" else "Guest Mode • Sign In"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (loggedUser?.role == UserRole.STUDENT) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "ID: ${profile.studentId}",
                                loggedUser.className ?: "Class 10",
                                "Roll: ${profile.roll}",
                                "Blood: ${profile.bloodGroup}"
                            ).forEach { tagText ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = tagText,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onCloseDrawer()
                                onAuthClick()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.orangeAction),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (loggedUser != null) {
                                    if (isBn) "অ্যাকাউন্ট / সেটিংস" else "Account / Settings"
                                } else {
                                    if (isBn) "লগইন / নিবন্ধন" else "Login / Register"
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (loggedUser != null) {
                            OutlinedButton(
                                onClick = {
                                    onCloseDrawer()
                                    onLogout()
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isBn) "লগআউট" else "Logout",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isBn) "প্রধান নেভিগেশন" else "Main Navigation",
                style = MaterialTheme.typography.labelMedium,
                color = ext.mutedText,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            BottomTab.entries.forEach { tab ->
                val icon = bottomTabIcons(tab).first
                NavigationDrawerItem(
                    label = { Text(if (isBn) tab.labelBn else tab.labelEn) },
                    selected = uiState.selectedTab == tab,
                    onClick = {
                        onSelectTab(tab)
                        onCloseDrawer()
                    },
                    icon = { Icon(icon, contentDescription = null) },
                    modifier = Modifier.height(48.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ext.cardBorder)

            Text(
                text = if (isBn) "প্রোফাইল, ব্লাড ও সেবা" else "Profile, Blood & Services",
                style = MaterialTheme.typography.labelMedium,
                color = ext.mutedText,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            NavigationDrawerItem(
                label = { Text(if (isBn) "ডিজিটাল আইডি ও প্রোফাইল" else "Profile & Digital ID Card") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenModal(ActiveModal.STUDENT_PROFILE)
                },
                icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                modifier = Modifier.height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text(if (isBn) "ব্লাড কার্ড ও মেডিক্যাল (${profile.bloodGroup})" else "Blood Card & Medical (${profile.bloodGroup})") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenModal(ActiveModal.BLOOD_CARD)
                },
                icon = { Icon(Icons.Rounded.Favorite, contentDescription = null, tint = ext.roseAccent) },
                modifier = Modifier.height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text(if (isBn) "রক্তদাতা ও রক্তের আবেদন" else "Blood Donors & Requests") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenModal(ActiveModal.BLOOD_DONORS)
                },
                icon = { Icon(Icons.Rounded.Bloodtype, contentDescription = null, tint = ext.roseAccent) },
                modifier = Modifier.height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text(if (isBn) "প্রবেশপত্র (Admit Card)" else "Admit Card") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenModal(ActiveModal.ADMIT_CARD)
                },
                icon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                modifier = Modifier.height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text(if (isBn) "অনলাইন ভর্তি আবেদন (Play–৯ম)" else "Online Admission (Play–9)") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenModal(ActiveModal.ADMISSION_FORM)
                },
                icon = { Icon(Icons.Rounded.AppRegistration, contentDescription = null) },
                modifier = Modifier.height(48.dp)
            )

            if (canSwitchSchool && onOpenSchoolPicker != null) {
                NavigationDrawerItem(
                    label = { Text(if (isBn) "স্কুল নির্বাচন / পরিবর্তন করুন" else "Select / Switch School") },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenSchoolPicker()
                    },
                    icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("drawer_select_school_button")
                )
            }

            if (onOpenMultiSchoolCloud != null) {
                NavigationDrawerItem(
                    label = { Text(if (isBn) "মাল্টি-স্কুল পোর্টাল" else "Multi-School Platform") },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenMultiSchoolCloud()
                    },
                    icon = { Icon(Icons.Rounded.Domain, contentDescription = null, tint = ext.emerald) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("drawer_multi_school_button")
                )
            }

            if (uiState.isMasterAdmin) {
                NavigationDrawerItem(
                    label = { Text(if (isBn) "যেকোনো স্কুল সেটআপ (হোয়াইট-লেবেল)" else "Any School Setup (White-Label)") },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenModal(ActiveModal.SCHOOL_SETUP)
                    },
                    icon = { Icon(Icons.Rounded.Domain, contentDescription = null) },
                    modifier = Modifier.height(48.dp)
                )
                NavigationDrawerItem(
                    label = { Text(if (isBn) "নিরাপত্তা অনুরোধ (${uiState.pendingSecurityRequestCount})" else "Security Requests (${uiState.pendingSecurityRequestCount})") },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenModal(ActiveModal.SECURITY_REQUESTS)
                    },
                    icon = { Icon(Icons.Rounded.Security, contentDescription = null) },
                    modifier = Modifier.height(48.dp)
                )
                NavigationDrawerItem(
                    label = { Text(if (isBn) "অডিট লগ" else "Audit Log") },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenModal(ActiveModal.AUDIT_LOG)
                    },
                    icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                    modifier = Modifier.height(48.dp)
                )
            }
            if (uiState.isStaffOrAdmin) {
                NavigationDrawerItem(
                    label = { Text(if (isBn) "কন্ট্রোল ও এডিট প্যানেল" else "Control & Edit Panel") },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onOpenModal(ActiveModal.CONTROL_PANEL)
                    },
                    icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                    modifier = Modifier.height(48.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ext.cardBorder)

            Text(
                text = if (isBn) "অ্যাপ ও সহায়তা" else "App & Support",
                style = MaterialTheme.typography.labelMedium,
                color = ext.mutedText,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            NavigationDrawerItem(
                label = { Text(if (isBn) "জরুরি হেল্পলাইন ও সহায়তা" else "Help & Emergency Helpline") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onOpenModal(ActiveModal.EMERGENCY_HELPDESK)
                },
                icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null) },
                modifier = Modifier.height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text(if (isBn) "অ্যাপ শেয়ার করুন" else "Share App") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onShareApp()
                },
                icon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                modifier = Modifier.height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text(if (isBn) "অ্যাপ আপডেট ($APP_VERSION)" else "App Update ($APP_VERSION)") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onShowMessage(
                        if (isBn) "অ্যাপটি সর্বশেষ ভার্সনে ($APP_VERSION) আপডেট আছে।" else "App is up to date ($APP_VERSION)."
                    )
                },
                icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null) },
                modifier = Modifier.height(48.dp)
            )
            NavigationDrawerItem(
                label = { Text(if (isBn) "স্কুল ও পোর্টাল সম্পর্কে" else "About School & Portal") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onShowMessage(
                        if (isBn) "${uiState.schoolConfig.schoolFullNameBn} পোর্টাল • $APP_VERSION" else "${uiState.schoolConfig.schoolFullNameEn} Portal • $APP_VERSION"
                    )
                },
                icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                modifier = Modifier.height(48.dp)
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ext.cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isBn) "ENG" else "বাংলা")
                }
                OutlinedButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isDarkThemeIcon(uiState.isDarkTheme)) "Light" else "Dark")
                }
            }

            NavigationDrawerItem(
                label = {
                    Text(
                        text = if (isBn) "অ্যাপ লক করুন (One-Touch Lock)" else "Lock App (One-Touch Lock)",
                        color = ext.roseAccent,
                        fontWeight = FontWeight.Bold
                    )
                },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onLockApp()
                },
                icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = ext.roseAccent) },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("drawer_one_touch_lock_button")
            )
        }
    }
}

private fun isDarkThemeIcon(isDark: Boolean): Boolean = isDark
