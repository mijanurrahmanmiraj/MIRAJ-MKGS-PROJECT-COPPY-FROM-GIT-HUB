package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.PortalUiState
import com.example.viewmodel.PortalViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentFeePaymentSectionCard(
    uiState: PortalUiState,
    viewModel: PortalViewModel,
    onDownloadFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onPrintFeeReceiptPdf: (FeePaymentReceipt) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalPortalColors.current
    val isBn = uiState.isBangla
    val showGroup = uiState.feePortalClass == "Class 9"
    val selectedFees = remember(uiState.feeSelectedIds) {
        DEFAULT_SCHOOL_FEE_CATALOG.filter { it.id in uiState.feeSelectedIds }
    }
    val totalPayable = remember(selectedFees) { selectedFees.sumOf { it.amountBdt } }

    var showPaymentDialog by remember { mutableStateOf(false) }
    var trxIdInput by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, ext.emerald.copy(alpha = 0.28f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dedicated_fees_payment_card")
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
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "ফি ও মোবাইল পেমেন্ট (bKash / Nagad / Rocket)" else "School Fees & Mobile Payment",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isBn) "বিকাশ, নগদ ও রকেট পেমেন্ট এবং তাৎক্ষণিক PDF রসিদ" else "Pay via bKash, Nagad, or Rocket with instant PDF receipt",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.emerald,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider(color = ext.emerald.copy(alpha = 0.16f))

            // Class Dropdown (School-specific classes)
            FeeDropdownField(
                label = if (isBn) "শ্রেণি নির্বাচন করুন (Class)" else "Select Class",
                selectedValue = uiState.feePortalClass,
                options = uiState.schoolConfig.effectiveAdmissionClasses,
                onSelect = { viewModel.selectFeePortalClass(it) },
                emeraldColor = ext.emerald,
                testTag = "fee_class_dropdown"
            )

            // Conditional Group Dropdown (Class 9 only)
            AnimatedVisibility(
                visible = showGroup,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                FeeDropdownField(
                    label = if (isBn) "বিভাগ / গ্রুপ (Group)" else "Group",
                    selectedValue = uiState.feePortalGroup ?: PORTAL_CLASS9_GROUPS.first(),
                    options = PORTAL_CLASS9_GROUPS,
                    onSelect = { viewModel.selectFeePortalGroup(it) },
                    emeraldColor = ext.emerald,
                    testTag = "fee_group_dropdown"
                )
            }

            // Roll Number / Student Name Input
            OutlinedTextField(
                value = uiState.feeRollOrNameInput,
                onValueChange = { viewModel.updateFeeRollOrNameInput(it) },
                label = { Text(if (isBn) "রোল নম্বর বা শিক্ষার্থীর নাম *" else "Roll Number or Student Name *") },
                placeholder = { Text(if (isBn) "যেমন: 104 বা তাহমিদুর রহমান" else "e.g. 104 or Student Name") },
                leadingIcon = {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = ext.emerald)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ext.emerald,
                    focusedLabelColor = ext.emerald,
                    cursorColor = ext.emerald,
                    unfocusedBorderColor = ext.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fee_roll_or_name_input")
            )

            // Checkable 8 Fee Items
            Text(
                text = if (isBn) "পরিশোধযোগ্য ফি নির্বাচন করুন:" else "Select Applicable School Fees:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DEFAULT_SCHOOL_FEE_CATALOG.forEach { item ->
                    val checked = item.id in uiState.feeSelectedIds
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = if (checked) ext.emeraldTint else ext.subtleSurface,
                        border = BorderStroke(
                            width = if (checked) 1.3.dp else 1.dp,
                            color = if (checked) ext.emerald.copy(alpha = 0.55f) else ext.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .clickable { viewModel.toggleFeeCatalogItem(item.id) }
                            .testTag("fee_item_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { viewModel.toggleFeeCatalogItem(item.id) },
                                colors = CheckboxDefaults.colors(checkedColor = ext.emerald)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) item.titleBn else item.titleEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isBn) item.titleEn else item.titleBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (checked) ext.emerald else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (checked) ext.emerald else ext.cardBorder)
                            ) {
                                Text(
                                    text = "৳ ${item.amountBdt}",
                                    color = if (checked) Color.White else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Total Payable Amount Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.navyAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("total_payable_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isBn) "মোট প্রদেয় ফি (Total Payable Amount)" else "Total Payable Amount",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = if (isBn) "${selectedFees.size}টি খাত নির্বাচিত" else "${selectedFees.size} fee item(s) selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    Text(
                        text = "৳ $totalPayable",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.testTag("total_payable_amount_text")
                    )
                }
            }

            if (!uiState.canEditWebsiteAndFinancials) {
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
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = BurntOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isBn) {
                                "শুধুমাত্র দেখার জন্য (Read-Only): আপনি ফি হিসাব দেখতে পারবেন। পেমেন্ট নিশ্চিত ও অফিসিয়াল রসিদ ইস্যু কেবল মাস্টার অ্যাডমিন / পরিচালক অফিসে সীমাবদ্ধ।"
                            } else {
                                "Read-Only Estimator: Fee payment confirmation and official receipt issuance are strictly restricted to Master Admin / Director Office."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Mobile Payment Method Selector: bKash | Nagad | Rocket
            Text(
                text = if (isBn) "পেমেন্ট মাধ্যম নির্বাচন করুন:" else "Choose Payment Method:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MobilePaymentMethod.entries.forEach { method ->
                    val active = uiState.selectedPaymentMethod == method
                    val brandColor = Color(method.brandColorHex)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) brandColor.copy(alpha = 0.14f) else ext.subtleSurface,
                        border = BorderStroke(
                            width = if (active) 1.8.dp else 1.dp,
                            color = if (active) brandColor else ext.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.selectPaymentMethod(method)
                                if (uiState.canEditWebsiteAndFinancials) {
                                    showPaymentDialog = true
                                } else {
                                    onShowMessage(
                                        if (isBn) {
                                            "পেমেন্ট নিশ্চিত করতে মাস্টার অ্যাডমিন বা পরিচালক অ্যাকাউন্ট দিয়ে লগইন করুন।"
                                        } else {
                                            "Only Master Admin or Director can confirm fee payments."
                                        }
                                    )
                                }
                            }
                            .testTag("payment_method_${method.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(brandColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = method.labelEn.take(1),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = method.labelEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) brandColor else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = method.labelBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                    }
                }
            }

            if (!uiState.feePaymentError.isNullOrBlank()) {
                Text(
                    text = uiState.feePaymentError,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.roseAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Proceed to Payment Button
            Button(
                onClick = {
                    if (!uiState.canEditWebsiteAndFinancials) {
                        onShowMessage(
                            if (isBn) {
                                "শুধুমাত্র মাস্টার অ্যাডমিন বা পরিচালক ফি পেমেন্ট অনুমোদন করতে পারবেন।"
                            } else {
                                "Only Master Admin or Director can confirm fee payments."
                            }
                        )
                    } else if (uiState.feeRollOrNameInput.isBlank()) {
                        onShowMessage(
                            if (isBn) "অনুগ্রহ করে শিক্ষার্থীর রোল নম্বর বা নাম লিখুন।" else "Please enter Roll Number or Student Name."
                        )
                    } else if (totalPayable <= 0) {
                        onShowMessage(
                            if (isBn) "অনুগ্রহ করে অন্তত একটি ফি নির্বাচন করুন।" else "Please select at least one fee item."
                        )
                    } else {
                        viewModel.clearFeePaymentError()
                        showPaymentDialog = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(uiState.selectedPaymentMethod.brandColorHex),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("open_mobile_payment_button")
            ) {
                Icon(Icons.Rounded.Payment, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isBn) {
                        "${uiState.selectedPaymentMethod.labelBn} দিয়ে ৳ $totalPayable পরিশোধ করুন"
                    } else {
                        "Pay ৳ $totalPayable with ${uiState.selectedPaymentMethod.labelEn}"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            // Latest Payment Receipt Card (with Direct Download PDF & Print)
            AnimatedVisibility(
                visible = uiState.latestFeeReceipt != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                uiState.latestFeeReceipt?.let { receipt ->
                    FeeReceiptPreviewCard(
                        receipt = receipt,
                        isBn = isBn,
                        onDownloadPdf = { onDownloadFeeReceiptPdf(receipt) },
                        onPrintPdf = { onPrintFeeReceiptPdf(receipt) }
                    )
                }
            }
        }
    }

    // Mobile Payment Panel / Dialog (strictly Master Admin / Director only)
    if (showPaymentDialog && uiState.canEditWebsiteAndFinancials) {
        val method = uiState.selectedPaymentMethod
        val brandColor = Color(method.brandColorHex)
        Dialog(onDismissRequest = { showPaymentDialog = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, brandColor.copy(alpha = 0.45f)),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(brandColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = method.labelEn.take(1),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "${method.labelEn} (${method.labelBn}) Payment",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${uiState.feePortalClass} • ${uiState.feeRollOrNameInput.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                        }
                        IconButton(onClick = { showPaymentDialog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }

                    val activeMerchantNumber = uiState.schoolConfig.merchantNumberFor(method)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = brandColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, brandColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isBn) "প্রদেয় পরিমাণ: ৳ $totalPayable" else "Payable Amount: ৳ $totalPayable",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = brandColor
                            )
                            Text(
                                text = if (isBn) {
                                    "মার্চেন্ট / অফিস নম্বর: $activeMerchantNumber (USSD: ${method.ussdCode})"
                                } else {
                                    "School Merchant / Office No: $activeMerchantNumber (USSD: ${method.ussdCode})"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Instructions
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.subtleSurface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isBn) "পেমেন্ট নির্দেশনা:" else "Payment Instructions:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBn) {
                                    "১. আপনার ${method.labelBn} অ্যাপ খুলুন অথবা ${method.ussdCode} ডায়াল করুন।\n" +
                                        "২. 'Payment' / 'Send Money' অপশনে $activeMerchantNumber নম্বরে ৳ $totalPayable পাঠান।\n" +
                                        "৩. রেফারেন্সে শিক্ষার্থীর রোল/নাম লিখুন এবং প্রাপ্ত Transaction ID (TrxID) নিচে দিয়ে নিশ্চিত করুন।"
                                } else {
                                    "1. Open your ${method.labelEn} app or dial ${method.ussdCode}.\n" +
                                        "2. Send ৳ $totalPayable to school number $activeMerchantNumber.\n" +
                                        "3. Enter the Transaction ID (TrxID) below to generate your official PDF receipt."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }

                    OutlinedTextField(
                        value = trxIdInput,
                        onValueChange = {
                            trxIdInput = it.uppercase()
                            viewModel.clearFeePaymentError()
                        },
                        label = { Text(if (isBn) "ট্রানজেকশন আইডি (Transaction ID / TrxID) *" else "Transaction ID (TrxID) *") },
                        placeholder = { Text("e.g. 8N7K5P2Q9M") },
                        leadingIcon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = brandColor) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_trxid_input")
                    )

                    if (!uiState.feePaymentError.isNullOrBlank()) {
                        Text(
                            text = uiState.feePaymentError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.roseAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.confirmMobileFeePayment(trxIdInput).onSuccess { receipt ->
                                trxIdInput = ""
                                showPaymentDialog = false
                                onShowMessage(
                                    if (isBn) {
                                        "পেমেন্ট সফল! রসিদ ${receipt.receiptNo} তৈরি হয়েছে।"
                                    } else {
                                        "Payment confirmed! Receipt ${receipt.receiptNo} generated."
                                    }
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("confirm_mobile_payment_button")
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "পেমেন্ট নিশ্চিত করুন ও রসিদ পান" else "Confirm Payment & Get Receipt",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeeReceiptPreviewCard(
    receipt: FeePaymentReceipt,
    isBn: Boolean,
    onDownloadPdf: () -> Unit,
    onPrintPdf: () -> Unit
) {
    val ext = LocalPortalColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.emeraldTint,
        border = BorderStroke(1.3.dp, ext.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fee_receipt_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isBn) "পরিশোধ রসিদ • ${receipt.receiptNo}" else "Paid Receipt • ${receipt.receiptNo}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ext.emerald
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(receipt.paymentMethod.brandColorHex)
                ) {
                    Text(
                        text = receipt.paymentMethod.labelEn,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${if (isBn) "শিক্ষার্থী/রোল:" else "Student/Roll:"} ${receipt.studentNameOrRoll}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val classGroup = if (!receipt.groupName.isNullOrBlank()) "${receipt.className} (${receipt.groupName})" else receipt.className
                Text(
                    text = "$classGroup • TrxID: ${receipt.transactionId} • ${receipt.paidAt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    receipt.selectedFees.forEach { fee ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBn) fee.titleBn else fee.titleEn,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "৳ ${fee.amountBdt}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    HorizontalDivider(color = ext.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isBn) "মোট পরিশোধিত" else "Total Paid",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "৳ ${receipt.totalAmountBdt}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.emerald
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPrintPdf,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, ext.emerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.emerald),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                        .testTag("fee_receipt_print_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onDownloadPdf,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1.25f)
                        .defaultMinSize(minHeight = 46.dp)
                        .testTag("fee_receipt_download_pdf_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download PDF", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeeDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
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
            value = selectedValue,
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
                            text = option,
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
