package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel

@Composable
fun StudentAcademicPortalCard(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDownloadPdf: (PortalPreviewRecord) -> Unit,
    onPrintPdf: (PortalPreviewRecord) -> Unit,
    onDownloadBlankAdmissionPdf: (String?, String?) -> Unit = { _, _ -> },
    onPrintBlankAdmissionPdf: (String?, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val focusManager = LocalFocusManager.current

    val subCategories = uiState.portalCategory.subCategories()
    val showGroup = uiState.portalClass == "Class 9"

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, ext.emerald.copy(alpha = 0.28f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("student_academic_portal_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.emerald),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "শিক্ষার্থী একাডেমিক পোর্টাল" else "Student Academic Portal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isBn) {
                            "Student Academic Portal • সরাসরি প্রিভিউ ও PDF"
                        } else {
                            "Instant Preview, Direct PDF & Print"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.emerald,
                        fontWeight = FontWeight.Medium
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.emeraldTint,
                    border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "2026",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ext.emerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = ext.emerald.copy(alpha = 0.16f))

            // 1. Category Dropdown
            PortalEmeraldDropdown(
                label = if (isBn) "বিভাগ / ক্যাটাগরি (Category)" else "Category",
                selectedValue = uiState.portalCategory.labelEn,
                options = PortalCategory.entries.map { it.labelEn },
                optionDisplay = { labelEn ->
                    val cat = PortalCategory.entries.first { it.labelEn == labelEn }
                    if (isBn) "${cat.labelEn} (${cat.labelBn})" else cat.labelEn
                },
                onSelect = { labelEn ->
                    val selected = PortalCategory.entries.first { it.labelEn == labelEn }
                    viewModel.selectPortalCategory(selected)
                },
                emeraldColor = ext.emerald,
                testTag = "portal_category_dropdown"
            )

            // 2. Conditional Sub-Category Dropdown (Exam Routine / Result only)
            AnimatedVisibility(
                visible = subCategories.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                PortalEmeraldDropdown(
                    label = if (isBn) "সাব-ক্যাটাগরি (Sub-Category)" else "Sub-Category",
                    selectedValue = uiState.portalSubCategory ?: subCategories.firstOrNull().orEmpty(),
                    options = subCategories,
                    optionDisplay = { it },
                    onSelect = { viewModel.selectPortalSubCategory(it) },
                    emeraldColor = ext.emerald,
                    testTag = "portal_subcategory_dropdown"
                )
            }

            // 3. Class Dropdown (School-specific classes)
            PortalEmeraldDropdown(
                label = if (isBn) "শ্রেণি (Class)" else "Class",
                selectedValue = uiState.portalClass,
                options = uiState.schoolConfig.effectiveAdmissionClasses,
                optionDisplay = { it },
                onSelect = { viewModel.selectPortalClass(it) },
                emeraldColor = ext.emerald,
                testTag = "portal_class_dropdown"
            )

            // 4. Conditional Group Dropdown (Class 9 only)
            AnimatedVisibility(
                visible = showGroup,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                PortalEmeraldDropdown(
                    label = if (isBn) "বিভাগ / গ্রুপ (Group)" else "Group",
                    selectedValue = uiState.portalGroup ?: PORTAL_CLASS9_GROUPS.first(),
                    options = PORTAL_CLASS9_GROUPS,
                    optionDisplay = { it },
                    onSelect = { viewModel.selectPortalGroup(it) },
                    emeraldColor = ext.emerald,
                    testTag = "portal_group_dropdown"
                )
            }

            // 5. Roll Number Input
            OutlinedTextField(
                value = uiState.portalRollInput,
                onValueChange = { viewModel.updatePortalRollInput(it) },
                label = { Text(if (isBn) "রোল নম্বর (Roll Number)" else "Roll Number") },
                placeholder = { Text("Enter Roll Number") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = ext.emerald
                    )
                },
                singleLine = true,
                isError = uiState.portalSearchError != null,
                supportingText = uiState.portalSearchError?.let { err ->
                    { Text(err, color = MaterialTheme.colorScheme.error) }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        viewModel.searchAcademicPortal()
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ext.emerald,
                    focusedLabelColor = ext.emerald,
                    cursorColor = ext.emerald,
                    unfocusedBorderColor = ext.cardBorder
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_roll_input")
            )

            // 6. Full-Width Green "Search Result" Button
            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.searchAcademicPortal()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.emerald,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("portal_search_result_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Search Result",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // 6b. Blank Admission Form PDF (No Roll Number Required)
            val isAdmissionSelected = uiState.portalCategory == PortalCategory.ADMISSION
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isAdmissionSelected) ext.emeraldTint else ext.subtleSurface,
                border = BorderStroke(
                    width = if (isAdmissionSelected) 1.3.dp else 1.dp,
                    color = if (isAdmissionSelected) ext.emerald.copy(alpha = 0.55f) else ext.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("blank_admission_form_box")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = ext.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "খালি ভর্তি ফরম (Blank Admission Form)" else "Blank Admission Form (PDF)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append(if (isBn) "রোল ছাড়াই ডাউনলোড • " else "No Roll Required • ")
                                    append(uiState.portalClass)
                                    if (showGroup && !uiState.portalGroup.isNullOrBlank()) {
                                        append(" (${uiState.portalGroup})")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onDownloadBlankAdmissionPdf(
                                    uiState.portalClass,
                                    if (showGroup) uiState.portalGroup else null
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.emerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("download_blank_admission_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Download Blank Admission Form (PDF)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onPrintBlankAdmissionPdf(
                                    uiState.portalClass,
                                    if (showGroup) uiState.portalGroup else null
                                )
                            },
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.2.dp, ext.emerald),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.emerald),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("print_blank_admission_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = "Print Blank Admission Form", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 7. Formatted Preview Card + Direct PDF Download & Print
            AnimatedVisibility(
                visible = uiState.portalPreview != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                uiState.portalPreview?.let { preview ->
                    PortalPreviewCard(
                        preview = preview,
                        isBn = isBn,
                        onPrintClick = { onPrintPdf(preview) },
                        onDownloadPdfClick = { onDownloadPdf(preview) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortalEmeraldDropdown(
    label: String,
    selectedValue: String,
    options: List<String>,
    optionDisplay: (String) -> String,
    onSelect: (String) -> Unit,
    emeraldColor: Color,
    testTag: String
) {
    val ext = LocalPortalColors.current
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = optionDisplay(selectedValue),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = emeraldColor,
                focusedLabelColor = emeraldColor,
                unfocusedBorderColor = ext.cardBorder
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag(testTag)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionDisplay(option),
                            fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == selectedValue) emeraldColor else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun PortalPreviewCard(
    preview: PortalPreviewRecord,
    isBn: Boolean,
    onPrintClick: () -> Unit,
    onDownloadPdfClick: () -> Unit
) {
    val ext = LocalPortalColors.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.2.dp, ext.emerald.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("portal_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Pills: Category / Sub-Category / Group / Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.emerald
                    ) {
                        Text(
                            text = preview.category.labelEn,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (!preview.subCategory.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ext.emeraldTint,
                            border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = preview.subCategory,
                                color = ext.emerald,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.emeraldTint
                ) {
                    Text(
                        text = if (isBn) preview.statusBadgeBn else preview.statusBadgeEn,
                        color = ext.emerald,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Title & Student Metadata
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isBn) preview.titleBn else preview.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isBn) preview.studentNameBn else preview.studentNameEn,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isBn) preview.subtitleBn else preview.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }

            // Summary Metrics Strip
            if (preview.metrics.isNotEmpty()) {
                val metricPairs = preview.metrics.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metricPairs.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { metric ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(
                                            text = if (isBn) metric.labelBn else metric.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = metric.value,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ext.emerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Formatted Data Table
            val headers = if (isBn) preview.tableHeadersBn else preview.tableHeadersEn
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.emerald)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        headers.forEachIndexed { idx, h ->
                            Text(
                                text = h,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(if (idx == 0) 1.5f else 1f)
                            )
                        }
                    }

                    preview.tableRows.forEachIndexed { rowIdx, row ->
                        val bgColor = if (rowIdx % 2 == 1) ext.subtleSurface else MaterialTheme.colorScheme.surface
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor)
                                .border(0.5.dp, ext.cardBorder.copy(alpha = 0.5f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEachIndexed { idx, cell ->
                                Text(
                                    text = cell,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(if (idx == 0) 1.5f else 1f)
                                )
                            }
                        }
                    }
                }
            }

            // Footer Note
            Text(
                text = if (isBn) preview.footerNoteBn else preview.footerNoteEn,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )

            // Action Buttons: Print & Download PDF
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPrintClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, ext.emerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.emerald),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("portal_preview_print_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Button(
                    onClick = onDownloadPdfClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.emerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("portal_preview_download_pdf_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
