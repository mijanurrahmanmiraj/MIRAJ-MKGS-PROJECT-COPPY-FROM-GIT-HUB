package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.SchoolProfileConfig
import com.example.ui.theme.*

@Composable
fun AppMasterLockScreen(
    isBangla: Boolean,
    errorMessage: String?,
    onToggleLanguage: () -> Unit,
    onUnlock: (String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
    schoolConfig: SchoolProfileConfig = SchoolProfileConfig()
) {
    val ext = LocalPortalColors.current
    var passcode by remember { mutableStateOf("") }
    var passcodeVisible by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepNavy,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Language Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("lock_screen_language_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isBangla) "ENG" else "বাংলা",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // School Emblem
            val emblemModifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .border(3.dp, Color.White, CircleShape)
            if (!schoolConfig.customLogoUri.isNullOrBlank()) {
                AsyncImage(
                    model = schoolConfig.customLogoUri,
                    contentDescription = if (isBangla) "স্কুল লোগো" else "School emblem",
                    contentScale = ContentScale.Crop,
                    modifier = emblemModifier
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_school_icon_fg),
                    contentDescription = if (isBangla) "স্কুল লোগো" else "School emblem",
                    contentScale = ContentScale.Crop,
                    modifier = emblemModifier
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (isBangla) {
                    schoolConfig.schoolFullNameBn
                } else {
                    schoolConfig.schoolFullNameEn
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = ext.emeraldTint.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, ext.emerald.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = ext.emerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isBangla) "সুরক্ষিত প্রবেশাধিকার গেট" else "Protected Campus Gate",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ext.emerald
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Main Lock Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ext.softBlueCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Text(
                        text = if (isBangla) "অ্যাপ মাস্টার পাসওয়ার্ড দিন" else "Enter App Master Password",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = if (isBangla) {
                            "অ্যাপটি আনলক করতে নির্ধারিত ১০ সংখ্যার নিরাপত্তা পাসওয়ার্ড ব্যবহার করুন।"
                        } else {
                            "Enter the 10-digit Master Passcode to unlock the school portal."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = passcode,
                        onValueChange = { next ->
                            if (next.length <= 16) {
                                passcode = next
                                onClearError()
                            }
                        },
                        label = {
                            Text(if (isBangla) "১০ সংখ্যার পাসওয়ার্ড" else "10-Digit Master Passcode")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Key, contentDescription = null)
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passcodeVisible = !passcodeVisible },
                                modifier = Modifier.testTag("app_master_visibility_toggle")
                            ) {
                                Icon(
                                    imageVector = if (passcodeVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isBangla) "পাসওয়ার্ড দেখুন/লুকান" else "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (passcodeVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onUnlock(passcode) }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_master_password_input")
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.softRoseCard,
                            border = BorderStroke(1.dp, ext.roseAccent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_master_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = ext.roseAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.roseAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onUnlock(passcode) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.orangeAction,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("app_master_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBangla) "অ্যাপ আনলক করুন" else "Unlock Portal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
