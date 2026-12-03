package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AppBuildTarget
import com.example.model.AppBuildTargetKind

object SchoolAppLauncherManager {
    const val EXTRA_LAUNCH_SCHOOL_ID = "com.example.extra.LAUNCH_SCHOOL_ID"
    const val EXTRA_SINGLE_SCHOOL_LOCK = "com.example.extra.SINGLE_SCHOOL_LOCK"

    fun buildLaunchIntent(context: Context, target: AppBuildTarget): Intent {
        return Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (target.kind == AppBuildTargetKind.SCHOOL_STANDALONE && target.schoolId.isNotBlank()) {
                putExtra(EXTRA_LAUNCH_SCHOOL_ID, target.schoolId)
                putExtra(EXTRA_SINGLE_SCHOOL_LOCK, true)
            } else {
                putExtra(EXTRA_LAUNCH_SCHOOL_ID, "")
                putExtra(EXTRA_SINGLE_SCHOOL_LOCK, false)
            }
        }
    }

    fun pinAppLauncherShortcut(
        context: Context,
        target: AppBuildTarget,
        isBangla: Boolean
    ): Result<String> = runCatching {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            val unsupportedMsg = if (isBangla) {
                "এই ডিভাইসের লঞ্চার হোম স্ক্রিন অ্যাপ শর্টকাট সাপোর্ট করে না।"
            } else {
                "This launcher does not support pinning Home Screen app icons."
            }
            error(unsupportedMsg)
        }

        val shortLabel = when (target.kind) {
            AppBuildTargetKind.PLATFORM_HUB -> "Miraj Apps"
            AppBuildTargetKind.SCHOOL_STANDALONE -> target.displayName.take(24)
        }
        val longLabel = target.displayName.take(48)
        val iconCompat = if (target.kind == AppBuildTargetKind.SCHOOL_STANDALONE) {
            val bundledResId = SchoolVisualResources.resolveDrawableResId(target.logoUri)
                ?: SchoolVisualResources.defaultLogoResForSchool(target.schoolId)
            val customBitmap = if (SchoolVisualResources.resolveDrawableResId(target.logoUri) == null &&
                target.logoUri.isNotBlank()
            ) {
                SchoolVisualResources.loadBitmapFromUriOrResource(
                    context = context,
                    uriString = target.logoUri,
                    schoolId = target.schoolId
                )
            } else {
                null
            }
            when {
                customBitmap != null -> {
                    val scaled = android.graphics.Bitmap.createScaledBitmap(customBitmap, 192, 192, true)
                    IconCompat.createWithBitmap(scaled)
                }
                else -> IconCompat.createWithResource(context, bundledResId)
            }
        } else {
            IconCompat.createWithResource(context, R.mipmap.ic_launcher)
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "miraj_target_${target.targetId}")
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(iconCompat)
            .setIntent(buildLaunchIntent(context, target))
            .build()

        val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        if (!requested) {
            error(
                if (isBangla) "হোম স্ক্রিন আইকন পিন করা যায়নি।"
                else "Unable to pin Home Screen icon."
            )
        }
        if (isBangla) {
            "হোম স্ক্রিনে '${target.displayName}' আইকন যোগ করার অনুরোধ পাঠানো হয়েছে"
        } else {
            "Home Screen icon request sent for '${target.displayName}'"
        }
    }
}
