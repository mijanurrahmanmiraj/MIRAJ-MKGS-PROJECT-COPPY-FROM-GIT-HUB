package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel

@Composable
fun HomeDashboardContent(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    services: List<ServiceCardModel>,
    onOpenModal: (ActiveModal) -> Unit,
    onOpenService: (ServiceAction) -> Unit,
    onSelectTab: (BottomTab) -> Unit,
    onUploadPrincipalPhoto: () -> Unit,
    onOpenMap: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    onSendEmail: (String) -> Unit,
    onDownloadPortalPdf: (PortalPreviewRecord) -> Unit,
    onPrintPortalPdf: (PortalPreviewRecord) -> Unit,
    onDownloadBlankAdmissionPdf: (String?, String?) -> Unit,
    onPrintBlankAdmissionPdf: (String?, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Active Portal Mode Contextual Banner
            PortalModeContextPill(
                mode = uiState.portalMode,
                isBangla = uiState.isBangla,
                isControlMode = uiState.isControlMode,
                onActionClick = {
                    when (uiState.portalMode) {
                        PortalMode.STUDENT -> onOpenModal(ActiveModal.STUDENT_PROFILE)
                        PortalMode.TEACHER -> onSelectTab(BottomTab.TEACHERS)
                        PortalMode.ADMIN -> onOpenModal(ActiveModal.CONTROL_PANEL)
                        PortalMode.GUARDIAN -> onOpenModal(ActiveModal.FEES_PAYMENT)
                    }
                }
            )

            // 2. Hero School Banner Card
            HeroSchoolBannerCard(
                hero = uiState.heroInfo,
                isBangla = uiState.isBangla,
                canEdit = uiState.canEditWebsiteAndFinancials,
                onEditClick = { onOpenModal(ActiveModal.EDIT_HERO) },
                onAdmissionClick = { onOpenModal(ActiveModal.ADMISSION_FORM) },
                onNoticeBoardClick = { onOpenModal(ActiveModal.NOTICE_BOARD) }
            )

            // 3. Key Statistics Grid
            KeyStatisticsSection(
                stats = uiState.stats,
                isBangla = uiState.isBangla,
                isWide = isWide,
                canEdit = uiState.canEditWebsiteAndFinancials,
                onEditNumbersClick = { onOpenModal(ActiveModal.EDIT_STATS) }
            )

            // 4. Student Profile & Blood Donor Section
            StudentAndBloodSection(
                profile = uiState.studentProfile,
                isBangla = uiState.isBangla,
                onProfileClick = { onOpenModal(ActiveModal.STUDENT_PROFILE) },
                onBloodCardClick = { onOpenModal(ActiveModal.BLOOD_CARD) },
                onFindDonorClick = { onOpenModal(ActiveModal.BLOOD_DONORS) }
            )

            // 4b. Student Academic Portal Section
            StudentAcademicPortalCard(
                uiState = uiState,
                viewModel = viewModel,
                onDownloadPdf = onDownloadPortalPdf,
                onPrintPdf = onPrintPortalPdf,
                onDownloadBlankAdmissionPdf = onDownloadBlankAdmissionPdf,
                onPrintBlankAdmissionPdf = onPrintBlankAdmissionPdf
            )

            // 5. Essential Services & Links Grid
            EssentialServicesSection(
                services = services,
                isBangla = uiState.isBangla,
                isWide = isWide,
                onServiceClick = onOpenService
            )

            // 6. Principal's Message Card
            PrincipalsMessageCard(
                principal = uiState.principalInfo,
                isBangla = uiState.isBangla,
                canEdit = uiState.canEditWebsiteAndFinancials,
                onUploadPhotoClick = onUploadPrincipalPhoto,
                onEditClick = { onOpenModal(ActiveModal.EDIT_PRINCIPAL) },
                onReadFullClick = { onOpenModal(ActiveModal.FULL_PRINCIPAL_MESSAGE) }
            )

            // 7. Campus Contact Card (full-width)
            CampusContactCard(
                contact = uiState.contactInfo,
                isBangla = uiState.isBangla,
                canEdit = uiState.canEditWebsiteAndFinancials,
                onEditClick = { onOpenModal(ActiveModal.EDIT_CONTACT) },
                onOpenMap = { onOpenMap(if (uiState.isBangla) uiState.contactInfo.addressBn else uiState.contactInfo.addressEn) },
                onDialPhone = onDialPhone,
                onSendEmail = { onSendEmail(uiState.contactInfo.email) },
                onInquiryClick = { onOpenModal(ActiveModal.INQUIRY_FORM) }
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PortalModeContextPill(
    mode: PortalMode,
    isBangla: Boolean,
    isControlMode: Boolean,
    onActionClick: () -> Unit
) {
    val ext = LocalPortalColors.current
    val (title, cta, icon) = when (mode) {
        PortalMode.STUDENT -> Triple(
            if (isBangla) "শিক্ষার্থী ড্যাশবোর্ড • রুটিন, সিলেবাস, ফলাফল ও প্রবেশপত্র" else "Student Dashboard • Routine, Syllabus, Result & Admit Card",
            if (isBangla) "আইডি কার্ড" else "ID Card",
            Icons.Rounded.Badge
        )
        PortalMode.TEACHER -> Triple(
            if (isBangla) "শিক্ষক পোর্টাল সক্রিয় • ক্লাস রুটিন, সিলেবাস ও ফলাফল" else "Teacher Portal Active • Routine, Syllabus & Grades",
            if (isBangla) "শিক্ষক তালিকা" else "Faculty",
            Icons.Rounded.School
        )
        PortalMode.ADMIN -> Triple(
            if (isBangla) "প্রশাসন মোড • ${if (isControlMode) "এডিট আনলকড" else "কন্ট্রোল প্যানেল"}" else "Admin Mode • ${if (isControlMode) "Editing Unlocked" else "Control Panel"}",
            if (isBangla) "কন্ট্রোল" else "Control",
            Icons.Rounded.AdminPanelSettings
        )
        PortalMode.GUARDIAN -> Triple(
            if (isBangla) "অভিভাবক মোড • সন্তানের উপস্থিতি (৯৬%) ও ফি" else "Guardian Mode • Child Attendance (96%) & Fees",
            if (isBangla) "ফি দেখুন" else "View Fees",
            Icons.Rounded.FamilyRestroom
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ext.softBlueCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = ext.softBlueCard,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onActionClick)
                    .testTag("mode_context_cta")
            ) {
                Text(
                    text = cta,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun HeroSchoolBannerCard(
    hero: HeroBannerInfo,
    isBangla: Boolean,
    canEdit: Boolean,
    onEditClick: () -> Unit,
    onAdmissionClick: () -> Unit,
    onNoticeBoardClick: () -> Unit
) {
    val ext = LocalPortalColors.current

    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        color = DeepNavy,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 276.dp)
        ) {
            // Campus photo background
            if (hero.customBannerUri != null) {
                AsyncImage(
                    model = hero.customBannerUri,
                    contentDescription = if (isBangla) "ক্যাম্পাস ছবি" else "Campus banner photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_campus_banner),
                    contentDescription = if (isBangla) "ক্যাম্পাস ছবি" else "Campus banner photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }

            // Rich deep-navy readability gradient scrim
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x990A192F),
                                Color(0x770F2744),
                                Color(0xEA0B192C)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Green Status Pill + Top-right Edit Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldGreen.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isBangla) hero.statusBadgeBn else hero.statusBadgeEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (canEdit) {
                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(38.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onEditClick)
                                .testTag("edit_hero_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = if (isBangla) "ব্যানার এডিট করুন" else "Edit hero banner",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(34.dp))

                // Title & Tagline
                Text(
                    text = if (isBangla) hero.titleBn else hero.titleEn,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isBangla) hero.taglineBn else hero.taglineEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.90f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Two Prominent Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAdmissionClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.orangeAction,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("hero_admission_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AppRegistration,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBangla) "ভর্তি আবেদন" else "Admission",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onNoticeBoardClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepNavy,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("hero_notice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBangla) "নোটিশ বোর্ড" else "Notice Board",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KeyStatisticsSection(
    stats: SchoolStats,
    isBangla: Boolean,
    isWide: Boolean,
    canEdit: Boolean,
    onEditNumbersClick: () -> Unit
) {
    val ext = LocalPortalColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isBangla) "প্রতিষ্ঠানের পরিসংখ্যান" else "Campus Key Statistics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (canEdit) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onEditNumbersClick)
                        .testTag("edit_stats_link")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isBangla) "সংখ্যা এডিট" else "Edit Numbers",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        val items = listOf(
            StatCardSpec(
                metric = stats.students,
                label = if (isBangla) "মোট শিক্ষার্থী" else "Total Students",
                icon = Icons.Rounded.Groups,
                iconBg = SoftBlueTint,
                iconTint = DeepNavy
            ),
            StatCardSpec(
                metric = stats.teachers,
                label = if (isBangla) "নিবেদিত শিক্ষকবৃন্দ" else "Dedicated Teachers",
                icon = Icons.Rounded.School,
                iconBg = BurntOrangeLight,
                iconTint = BurntOrange
            ),
            StatCardSpec(
                metric = stats.passRate,
                label = if (isBangla) "বোর্ড পাশের হার" else "Board Pass Rate",
                icon = Icons.Rounded.WorkspacePremium,
                iconBg = EmeraldTint,
                iconTint = EmeraldGreen
            ),
            StatCardSpec(
                metric = if (isBangla) stats.campusAreaBn else stats.campusAreaEn,
                label = if (isBangla) "ক্যাম্পাস আয়তন" else "Campus Area",
                icon = Icons.Rounded.Apartment,
                iconBg = SoftPurpleTint,
                iconTint = PurpleAccent
            )
        )

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { item ->
                    StatCard(item = item, modifier = Modifier.weight(1f))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(item = items[0], modifier = Modifier.weight(1f))
                    StatCard(item = items[1], modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(item = items[2], modifier = Modifier.weight(1f))
                    StatCard(item = items[3], modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private data class StatCardSpec(
    val metric: String,
    val label: String,
    val icon: ImageVector,
    val iconBg: Color,
    val iconTint: Color
)

@Composable
private fun StatCard(item: StatCardSpec, modifier: Modifier = Modifier) {
    val ext = LocalPortalColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.metric,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StudentAndBloodSection(
    profile: StudentProfileInfo,
    isBangla: Boolean,
    onProfileClick: () -> Unit,
    onBloodCardClick: () -> Unit,
    onFindDonorClick: () -> Unit
) {
    val ext = LocalPortalColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Horizontal Light-Blue / Slate Student Profile Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.softBlueCard,
            border = BorderStroke(1.dp, ext.softBlueBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_student_avatar),
                    contentDescription = if (isBangla) "শিক্ষার্থীর ছবি" else "Student avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBangla) "শিক্ষার্থী প্রোফাইল ও আইডি কার্ড" else "Student Profile & ID Card",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isBangla) {
                            "নাম: ${profile.nameBn} • শ্রেণি: ${profile.classBn}"
                        } else {
                            "Name: ${profile.nameEn} • ${profile.classEn}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onProfileClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.goldAccent,
                        contentColor = DeepNavy
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("student_profile_button")
                ) {
                    Text(
                        text = if (isBangla) "প্রোফাইল" else "Profile",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Two side-by-side soft-tinted cards below
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Soft Rose/Pink Blood Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.softRoseCard,
                border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.25f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onBloodCardClick)
                    .testTag("blood_card_button")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.roseAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.bloodGroup,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBangla) "ব্লাড কার্ড" else "Blood Card",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isBangla) "মেডিক্যাল তথ্য" else "Medical Info",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.roseAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Right: Find Blood Donor Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onFindDonorClick)
                    .testTag("find_blood_donor_button")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.softRoseCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bloodtype,
                            contentDescription = null,
                            tint = ext.roseAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBangla) "রক্তদাতা খুঁজুন" else "Find Blood Donor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isBangla) "রক্ত প্রয়োজন / দিন" else "Need / Donate Blood",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EssentialServicesSection(
    services: List<ServiceCardModel>,
    isBangla: Boolean,
    isWide: Boolean,
    onServiceClick: (ServiceAction) -> Unit
) {
    val ext = LocalPortalColors.current
    val columns = if (isWide) 3 else 2

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(
                text = if (isBangla) "প্রয়োজনীয় সেবা ও লিংক" else "Essential Services & Links",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (isBangla) "ভর্তি, ফলাফল, রুটিন ও ফি পোর্টাল" else "Admission, results, routines & fee portal",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
        }

        val chunked = services.chunked(columns)
        chunked.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { service ->
                    ServiceTileCard(
                        service = service,
                        isBangla = isBangla,
                        onClick = { onServiceClick(service.action) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size < columns) {
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceTileCard(
    service: ServiceCardModel,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalPortalColors.current
    val icon = serviceIcon(service.action)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("service_card_${service.action.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(service.iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = service.iconTintColor,
                        modifier = Modifier.size(21.dp)
                    )
                }

                if (service.badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = service.badgeColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = service.badgeText,
                            color = service.badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isBangla) service.titleBn else service.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBangla) service.subtitleBn else service.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun serviceIcon(action: ServiceAction): ImageVector = when (action) {
    ServiceAction.ONLINE_ADMISSION -> Icons.Rounded.AppRegistration
    ServiceAction.RESULT_SEARCH -> Icons.Rounded.FactCheck
    ServiceAction.ACADEMIC_CALENDAR -> Icons.Rounded.CalendarMonth
    ServiceAction.EXAM_ROUTINE -> Icons.Rounded.EventNote
    ServiceAction.SYLLABUS -> Icons.Rounded.MenuBook
    ServiceAction.ADMIT_CARD -> Icons.Rounded.Badge
    ServiceAction.E_LIBRARY -> Icons.Rounded.AutoStories
    ServiceAction.FEES_PAYMENT -> Icons.Rounded.ReceiptLong
    ServiceAction.CLUBS -> Icons.Rounded.Interests
    ServiceAction.BLOOD_DONOR -> Icons.Rounded.Bloodtype
    ServiceAction.EMERGENCY_HELPDESK -> Icons.Rounded.SupportAgent
}

@Composable
fun PrincipalsMessageCard(
    principal: PrincipalInfo,
    isBangla: Boolean,
    canEdit: Boolean,
    onUploadPhotoClick: () -> Unit,
    onEditClick: () -> Unit,
    onReadFullClick: () -> Unit
) {
    val ext = LocalPortalColors.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Badge + Upload/Edit icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.softBlueCard,
                    border = BorderStroke(1.dp, ext.softBlueBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isBangla) "পরিচালক মহোদয়ের বাণী" else "Principal's Message",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (canEdit) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = ext.subtleSurface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onUploadPhotoClick)
                                .testTag("principal_photo_upload_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = if (isBangla) "ছবি আপলোড" else "Upload photo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = ext.subtleSurface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onEditClick)
                                .testTag("principal_edit_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = if (isBangla) "বাণী এডিট" else "Edit message",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Portrait + Name + Designation
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(modifier = Modifier.size(68.dp)) {
                    if (principal.customPhotoUri != null) {
                        AsyncImage(
                            model = principal.customPhotoUri,
                            contentDescription = if (isBangla) "অধ্যক্ষের ছবি" else "Principal portrait",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.dp, ext.softBlueBorder, CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_principal_portrait),
                            contentDescription = if (isBangla) "অধ্যক্ষের ছবি" else "Principal portrait",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.dp, ext.softBlueBorder, CircleShape)
                        )
                    }

                    if (canEdit) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(ext.navyAction)
                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .clickable(onClick = onUploadPhotoClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBangla) principal.nameBn else principal.nameEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isBangla) principal.designationBn else principal.designationEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            }

            // Quoted message block
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp)) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ext.orangeAction)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isBangla) principal.quoteBn else principal.quoteEn,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Full-width dark navy button
            Button(
                onClick = onReadFullClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.navyAction,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("read_full_principal_message_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBangla) "সম্পূর্ণ বাণী পড়ুন" else "Read Full Message",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CampusContactCard(
    contact: ContactInfo,
    isBangla: Boolean,
    canEdit: Boolean,
    onEditClick: () -> Unit,
    onOpenMap: () -> Unit,
    onDialPhone: (String) -> Unit,
    onSendEmail: () -> Unit,
    onInquiryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalPortalColors.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isBangla) "ক্যাম্পাস যোগাযোগ ও অবস্থান" else "Campus Contact & Location",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (canEdit) {
                    Surface(
                        shape = CircleShape,
                        color = ext.subtleSurface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEditClick)
                            .testTag("edit_contact_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = if (isBangla) "যোগাযোগ এডিট" else "Edit contact",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Address + Map Action
            ContactInfoRow(
                icon = Icons.Rounded.LocationOn,
                label = if (isBangla) contact.addressBn else contact.addressEn,
                actionLabel = if (isBangla) "ম্যাপে দেখুন" else "View Map",
                onActionClick = onOpenMap
            )

            // Office Phone + Call Action
            ContactInfoRow(
                icon = Icons.Rounded.Phone,
                label = contact.officePhone,
                actionLabel = if (isBangla) "কল করুন" else "Call",
                onActionClick = { onDialPhone(contact.officePhone) }
            )

            // Hotline & Emergency Helpline Side-by-Side Boxes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.softBlueCard,
                    border = BorderStroke(1.dp, ext.softBlueBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onDialPhone(contact.hotline) }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isBangla) "হটলাইন" else "Hotline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = contact.hotline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.softRoseCard,
                    border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onDialPhone(contact.emergencyHelpline) }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isBangla) "জরুরি হেল্পলাইন" else "Emergency Helpline",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.roseAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = contact.emergencyHelpline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Email + Send Email Action
            ContactInfoRow(
                icon = Icons.Rounded.Email,
                label = contact.email,
                actionLabel = if (isBangla) "ইমেইল পাঠান" else "Send Email",
                onActionClick = onSendEmail
            )

            // Office Hours
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = ext.mutedText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isBangla) contact.hoursBn else contact.hoursEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canEdit) {
                Button(
                    onClick = onInquiryClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.orangeAction,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("send_inquiry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBangla) "বার্তা / তথ্য জিজ্ঞাসা পাঠান" else "Send Message / Inquiry",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactInfoRow(
    icon: ImageVector,
    label: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val ext = LocalPortalColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = ext.subtleSurface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onActionClick)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
